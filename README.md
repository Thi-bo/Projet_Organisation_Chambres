# Organisation des chambres pour un voyage de groupe

**Projet Licence 3 Informatique (Programmation avancée et application)**
*Université Paris Cité, année 2026-2027. Parties 1 et 2.*

## Membres de l'équipe

- HOUNDJO Thibaut
- Ding Pierrick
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
| `groupe_sans_conflit.txt` | 5 personnes, aucun `deteste` : personne ne peut être jaloux, seul le confort compte |
| `groupe_memes_preferences.txt` | 6 personnes en cercle de conflits, toutes avec les mêmes préférences : 3 jaloux au minimum (prouvé par la recherche exhaustive) |
| `groupe_classe_8.txt` | Classe de 8 élèves, 11 relations : recherche exhaustive (5 jaloux au départ, 1 après) |
| `groupe_colonie_20.txt` | Colonie de 20 enfants, 43 relations : recuit simulé (13 jaloux au départ, 2 après) |
| `grand_groupe_120.txt` | 120 personnes, 364 relations, chambres « populaires » (60 jaloux au départ, 2 après) |
| `erreur_vide.txt` | Fichier vide |
| `erreur_syntaxe.txt` | Point final manquant (ligne 2) |
| `erreur_ordre.txt` | Une chambre déclarée après un `deteste` |
| `erreur_nombre_chambres.txt` | 3 personnes pour 2 chambres |
| `erreur_doublon.txt` | Une personne déclarée deux fois |
| `erreur_personne_inconnue.txt` | `deteste` vers une personne non déclarée |
| `erreur_deteste_soi_meme.txt` | `deteste(B,B)` |
| `erreur_preferences.txt` | Une chambre non déclarée dans des préférences |
| `erreur_preferences_incompletes.txt` | Préférences qui ne citent pas toutes les chambres |
| `erreur_preferences_manquantes.txt` | Une personne sans ligne `preferences` |

Pour chaque fichier d'erreur, le programme affiche la ligne fautive et la raison, puis s'arrête.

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
│   ├── SolveurConfort          rapproche chacun de ses préférences, sans ajouter de jalousie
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
**optimale**, en moins d'une seconde. À nombre de jaloux égal, elle garde l'affectation
la plus confortable (voir le critère secondaire plus bas).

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

**Critère secondaire : le confort** (`SolveurConfort`). Supprimer la jalousie peut obliger à
donner à certaines personnes une chambre mal classée dans leurs préférences. Après l'étape
précédente, on minimise donc la **somme des rangs** des chambres attribuées (1 = chambre
préférée), avec une règle absolue : un échange qui ajouterait une personne jalouse est
toujours refusé. Les critères sont donc, dans l'ordre : d'abord le nombre de personnes
jalouses (le coût du sujet), ensuite seulement le confort. Méthode : recuit simulé sur la
somme des rangs (variation calculée en O(1), `Affectation.variationRangsEchange`), puis
descente complète. Le rang moyen est affiché en mode texte, et dans la fenêtre sous le nom « Choix obtenu en moyenne », à côté du nombre de personnes jalouses.

Le résultat n'est jamais moins bon que l'affectation de départ.

**Résultats mesurés** (voir `SolveurTest`) :
- sur 15 groupes aléatoires de 7 personnes, le recuit trouve à chaque fois le coût optimal
  calculé par la recherche exhaustive ;
- sur `exemples/grand_groupe_60.txt`, l'affectation initiale a 11 personnes jalouses ;
  le recuit trouve une affectation sans aucune personne jalouse en environ 0,1 s ;
- sur ce même fichier, le confort change tout :

  | Affectation           | Jaloux | Rang moyen | Pire rang | Dans leur top 3 |
  |-----------------------|-------:|-----------:|----------:|----------------:|
  | initiale (naïve)      |     11 |        4,2 |     33/60 |              44 |
  | recuit seul           |      0 |        7,4 |     45/60 |              27 |
  | résolution complète   |      0 |        3,0 |     12/60 |              45 |

  Personne n'est jaloux, et chacun est en moyenne mieux logé qu'avec l'affectation initiale.
  Le confort dépend du hasard : la résolution fait donc plusieurs tentatives complètes
  (jusqu'à 12, en 1,5 s au plus) et garde la meilleure. Sur 12 lancements, le choix moyen
  obtenu va de 2,65 à 3,32 (contre 3,0 à 5,3 avec une seule tentative) ;
- sur des groupes aléatoires de 6 personnes, la recherche exhaustive donne le même résultat
  qu'une énumération indépendante sur les deux critères (`SolveurTest`).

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
- trois actions principales : **Ouvrir un fichier**, **Enregistrer la solution**,
  **Trouver la meilleure répartition** (notre algorithme) ;
- au chargement, un message explique que la répartition affichée est la solution naïve
  et donne son nombre de personnes jalouses ;
- une fois la meilleure répartition trouvée, le bouton principal devient
  **Revenir à la solution naïve**, pour comparer avant / après en un clic ;
- menu **Résolution** : lancer l'algorithme naïf du sujet pour comparer (il part toujours
  de la répartition de départ) et revenir à la répartition de départ ;
- saisie de la description dans un éditeur intégré avec numéros de ligne ; en cas
  d'erreur, message clair et ligne fautive surlignée ;
- dessin du graphe : personnes en vert (pas jalouse) ou en rouge (jalouse), flèche rouge
  vers la personne enviée ; infobulle avec les préférences de chaque personne ;
- échange manuel guidé : on clique sur une personne puis sur une autre pour échanger leurs
  chambres ; un bandeau explique l'étape en cours, les échanges qui réduiraient la jalousie
  sont entourés de vert, et le survol d'une personne montre le résultat avant de cliquer
  (« Échange : 5 → 2 jaloux ») ; Échap annule la sélection ;
- tableau : chambre, rang de la chambre dans les préférences, personnes enviées ;
- résolution lancée en arrière-plan (la fenêtre reste utilisable) ;
- sauvegarde au même format que l'interface texte, avec les mêmes protections.

**Qualité**
- Javadoc complète (classes, attributs et méthodes, y compris privés) ;
- compilation sans warning (`-Xlint:all`) ;
- 42 tests unitaires JUnit 5 (`mvn test`) : modèle, coût et exemples du sujet,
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
