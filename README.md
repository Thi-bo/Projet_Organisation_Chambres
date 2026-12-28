# Organisation des chambres pour un voyage de groupe

**Projet Licence 3 Informatique (Programmation avancée et application)**
*Université Paris Cité, année 2026-2027. Parties 1 et 2.*

## Membres de l'équipe

- Thibaut
- Pierrick
- zinsou Beryl

---

## 1. Classe à exécuter

La méthode `main` se trouve dans la classe **`fr.univpariscite.chambres.Main`**
(fichier `src/main/java/fr/univpariscite/chambres/Main.java`).

- **Avec un argument** : chemin (relatif ou absolu) du fichier qui décrit le groupe.
  Le programme vérifie le fichier puis ouvre le menu de la partie 2.
- **Sans argument** : saisie manuelle du groupe et échanges manuels (partie 1).
- **Avec l'option `--gui`** : interface graphique, suivie éventuellement du fichier à ouvrir.

### Compilation et exécution

Avec Maven (Java 17) :

```bash
mvn package                                   # compile, lance les tests, crée le jar
java -jar target/organisation-chambres-1.0-SNAPSHOT.jar exemples/groupe_figure1.txt
java -jar target/organisation-chambres-1.0-SNAPSHOT.jar   # mode manuel (partie 1)
java -jar target/organisation-chambres-1.0-SNAPSHOT.jar --gui exemples/groupe_figure1.txt
```

Sans Maven :

```bash
javac -encoding UTF-8 -d out $(find src/main/java -name "*.java")
cp -r src/main/resources/* out/        # logo de l'interface graphique
java -cp out fr.univpariscite.chambres.Main exemples/groupe_figure1.txt
```

Sous Windows, si les accents s'affichent mal dans la console, tapez d'abord `chcp 65001`.

### Fichiers d'exemple (dossier `exemples/`)

| Fichier | Contenu |
|---|---|
| `groupe_figure1.txt` | Groupe de la Figure 1 du sujet (4 personnes) |
| `grand_groupe_60.txt` | 60 personnes, 212 relations, préférences aléatoires |
| `erreur_ordre.txt` | Une chambre déclarée après un `deteste` : erreur signalée |
| `erreur_preferences.txt` | Une chambre non déclarée dans des préférences : erreur signalée |

`test_input.txt` contient une saisie complète pour le mode manuel :
`java -jar target/organisation-chambres-1.0-SNAPSHOT.jar < test_input.txt`.

---

## 2. Architecture

```
fr.univpariscite.chambres
├── Main                        point d'entrée : choisit le mode selon les arguments
├── modele
│   ├── Groupe                  personnes, chambres, graphe « deteste », préférences
│   └── Affectation             une chambre par personne, calcul du coût (jalousie)
├── algorithme
│   ├── Solveur                 interface commune des algorithmes
│   ├── SolveurNaif             algorithme 1 du sujet
│   ├── SolveurExhaustif        recherche exacte pour les petits groupes
│   ├── SolveurRecuitSimule     algorithme amélioré pour les grands groupes
│   └── ResolutionAutomatique   choisit l'algorithme selon la taille du groupe
├── fichier
│   ├── LecteurGroupe           lecture et vérification du fichier texte
│   ├── EcrivainSolution        sauvegarde du groupe et de l'affectation
│   └── FormatFichierException  erreur de contenu, avec le numéro de ligne
└── interfaceutilisateur
    ├── Saisie                  lecture clavier robuste (InputMismatchException)
    ├── Affichage               menus et affichage des affectations
    ├── ModeManuel              menus de la partie 1
    └── ModeFichier             menu à 4 options de la partie 2
└── graphique                   interface graphique Swing (bonus)
    ├── FenetrePrincipale       fenêtre, menus, actions, résolution en arrière-plan
    ├── PanneauGraphe           dessin du graphe, échange par clic
    └── ModeleTableAffectation  tableau de l'affectation
```

Les deux interfaces (texte et graphique) utilisent les mêmes classes des packages
`modele`, `algorithme` et `fichier` : aucune règle du problème n'est dupliquée.

Choix de structures de données :
- personnes et chambres sont désignées en interne par leur indice (0 à n-1) ;
  les noms ne servent qu'aux entrées-sorties ;
- le graphe « deteste » est stocké deux fois : une **matrice d'adjacence** (test en O(1)
  d'une relation et détection des doublons) et des **listes de voisins** (parcours rapide
  pour le calcul de la jalousie) ;
- pour chaque personne, un **tableau de rangs** `rang[chambre]` donne la position de la
  chambre dans ses préférences : comparer deux chambres se fait en O(1).

---

## 3. Algorithme de résolution automatique

Oui, nous avons implémenté un algorithme plus efficace que celui du sujet.
L'algorithme naïf (`SolveurNaif`) est aussi présent, fidèle à l'algorithme 1.
L'option « résolution automatique » utilise `ResolutionAutomatique`, qui choisit selon
la taille du groupe :

**Jusqu'à 9 personnes : recherche exhaustive** (`SolveurExhaustif`).
Toutes les affectations possibles (n! ≤ 362 880) sont essayées. La solution est donc
**optimale**, en moins d'une seconde. La recherche s'arrête dès qu'un coût de 0 est trouvé.

**Au-delà : recuit simulé** (`SolveurRecuitSimule`). Il part de l'affectation actuelle et
corrige les faiblesses de l'algorithme naïf :

1. **Calcul local du coût d'un échange.** Échanger les chambres de p et q ne peut changer
   la jalousie que de p, q et de leurs voisins. Seules ces personnes sont réévaluées
   (`Affectation.variationCoutEchange`), au lieu de tout le groupe. Cela permet des
   centaines de milliers d'essais par seconde.
2. **Meilleurs candidats à l'échange.** p est tiré parmi les personnes qui ont au moins un
   voisin (les autres ne sont jamais jalouses). q est, une fois sur deux, un voisin de p,
   sinon n'importe quelle autre personne. L'algorithme naïf ne pouvait pas donner à p la
   chambre d'une personne qui n'est pas son voisin, ce qui est pourtant souvent utile.
3. **Sortie des minimums locaux.** L'algorithme naïf n'accepte que les échanges qui
   améliorent, et reste bloqué dès qu'aucun échange ne le fait. Ici, un échange qui ne
   change pas le coût est toujours accepté. Un échange qui l'augmente de d est accepté avec
   la probabilité exp(-d/T). La « température » T baisse de 1,5 à 0,05 au cours d'un cycle :
   on explore beaucoup au début, puis on se stabilise sur une bonne solution.
4. **Plusieurs cycles.** Les cycles (200 000 itérations chacun) repartent de la meilleure
   solution connue. Ils s'enchaînent jusqu'à 2 secondes au maximum, ou jusqu'à un coût de 0.
5. **Descente finale.** Tous les échanges de deux personnes sont essayés, et ceux qui
   améliorent sont appliqués, jusqu'à ce qu'aucun n'améliore plus.

Le résultat n'est jamais moins bon que l'affectation de départ.

**Résultats mesurés** (voir `SolveurTest`) :
- sur 15 groupes aléatoires de 7 personnes, le recuit trouve à chaque fois le coût optimal
  calculé par la recherche exhaustive ;
- sur `exemples/grand_groupe_60.txt`, l'affectation initiale a 11 personnes jalouses ;
  le recuit trouve une affectation sans aucune personne jalouse en environ 0,1 s.

---

## 4. Fonctionnalités

### Correctement implémentées

**Partie 1 (sans argument)**
- saisie du nombre de personnes (1 à 26), personnes A, B, C..., chambres 1 à n ;
- menu de configuration : ajout de relations, ajout de préférences (`A 1 2 3`), fin ;
- à la fin, liste des personnes dont les préférences sont absentes ;
- solution naïve automatique, puis menu : échange de chambres, nombre de jaloux, fin ;
- affichage de l'affectation au format `A:2` après chaque action.

**Partie 2 (avec un fichier en argument)**
- lecture du fichier passé sur la ligne de commande (`String[] args`) ;
- vérifications, avec arrêt et message clair indiquant la ligne fautive :
  point final manquant, syntaxe `motclé(...)` incorrecte, élément inconnu, ordre des
  sections non respecté, nombre de paramètres incorrect, nom vide ou avec des caractères
  interdits, personne ou chambre non déclarée, doublons (personne, chambre, relation dans
  un sens ou dans l'autre, préférences, chambre répétée), relation d'une personne avec
  elle-même, nombres de personnes et de chambres différents, préférences manquantes,
  fichier vide ;
- menu à 4 options : afficher l'affectation et son coût, résolution automatique,
  sauvegarde, fin ;
- sauvegarde au format du sujet, suivie des lignes `affectation(personne,chambre).` ;
  refus d'écraser le fichier du groupe ; confirmation avant de remplacer un fichier existant ;
- robustesse : option hors du menu, saisie non entière (`1.5`, `abc`) via
  `InputMismatchException`, fichier introuvable (`FileNotFoundException`), erreurs
  d'écriture (`IOException`), fin de l'entrée standard.

**Interface graphique (bonus, option `--gui`)**
- ouverture d'un fichier (sélecteur de fichiers) ou saisie de la description dans un
  éditeur intégré ; en cas d'erreur, message clair et ligne fautive surlignée ;
- dessin du graphe : personnes en vert (pas jalouse) ou en rouge (jalouse), relations en
  rouge quand il y a de la jalousie ; infobulle avec les préférences de chaque personne ;
- échange des chambres en cliquant sur deux personnes du graphe, ou en sélectionnant deux
  lignes du tableau ;
- tableau : chambre, rang de la chambre dans les préférences, personnes enviées ;
- solution naïve, résolution automatique (algorithme amélioré ou naïf au choix), lancée en
  arrière-plan (la fenêtre reste utilisable) ;
- sauvegarde au même format que l'interface texte, avec les mêmes protections.

**Qualité**
- Javadoc complète (classes, attributs et méthodes, y compris privés) ;
- compilation sans warning (`-Xlint:all`) ;
- 37 tests unitaires JUnit 5 (`mvn test`) : modèle, coût et exemples du sujet,
  algorithmes, lecture de fichiers valides et invalides, sauvegarde.

### Limites connues
- En mode manuel, les personnes restent nommées par une lettre (26 au plus), comme
  demandé dans la partie 1. Le mode fichier accepte des noms quelconques et n'a pas de
  limite de taille.
- Le recuit simulé est un algorithme approché : pour plus de 9 personnes, l'optimalité
  n'est pas garantie et deux lancements peuvent donner des résultats différents.
- Le fichier de sauvegarde n'est pas relu par le programme (ce n'est pas demandé).
- Dans l'interface graphique, au-delà de 24 personnes, le nom et la chambre ne
  s'affichent sur le graphe qu'au survol ou à la sélection (sinon ils se chevauchent) ;
  le tableau reste la référence.
