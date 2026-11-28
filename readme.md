# Organisation des chambres pour un voyage de groupe — Partie 1

**Projet Licence 3 Informatique (Programmation Avancée)**  
*Université Paris Cité — Année universitaire 2026-2027*

---

##  Membres de l'équipe

- Thibaut
- Pierrick
- zinsou Beryl

---

##  Présentation du projet

Ce projet a pour objectif de développer une application interactive en console permettant d'optimiser l'attribution des chambres lors d'un voyage de groupe. Pour maintenir une bonne entente, l'organisateur doit tenir compte des contraintes relationnelles entre les participants ainsi que de leurs préférences personnelles concernant l'attribution des chambres.

### Fonctionnalités principales (Partie 1) :
1. **Représentation du groupe et des relations :**
   - Saisie du nombre $n$ de personnes/chambres ($1 \le n \le 26$).
   - Graphe non orienté de la relation « ne s'aiment pas » (relation symétrique).
2. **Gestion des préférences :**
   - Définition d'un ordre strict et total sur l'ensemble des $n$ chambres pour chaque personne.
   - Validation de la complétude et de l'absence de doublons dans les préférences.
3. **Simulation et évaluation d'une affectation :**
   - Génération automatique d'une affectation initiale naïve (première chambre préférée encore libre).
   - Échange manuel des chambres entre deux participants.
   - Calcul et affichage du coût de l'affectation (nombre de personnes jalouses).

---

### Structures de données :
- **Graphe des conflits (`boolean[][]`) :** Matrice d'adjacence symétrique de taille $n \times n$. Si `conflits[i][j]` vaut `true`, la relation d'aversion réciproque entre la personne `i` et la personne `j` est enregistrée.
- **Tableau de rangs inversé (`int[][]`) :** Pour chaque personne $i$, `rangChambreParPersonne[i][c]` conserve la position de la chambre $c$ dans ses préférences. Cela permet d'évaluer la jalousie sans reparcourir la liste brute de préférences.
---

##  Compilation et Exécution

```bash
cd Projet_Organisation_Chambres
mvn -q compile exec:java -Dexec.mainClass=fr.univpariscite.chambres.Main
```


### ou après packaging :
```bash
mvn -q package
java -jar target/organisation-chambres-1.0-SNAPSHOT.jar
```


---

## 🧪 Exemple de test (Figure 1 du sujet)

**Configuration ($n = 4$) :**
- **Relations de conflit :** B est en conflit avec A, C et D.
- **Préférences enregistrées :**
  - `A 1 2 3 4`
  - `B 1 3 2 4`
  - `C 3 2 1 4`
  - `D 1 4 2 3`

**Résultats de la simulation :**
1. **Affectation naïve initiale :**
   ```text
   A:1
   B:3
   C:2
   D:4
   ```
   - Nombre de personnes jalouses : **2** (seule B et D sont jalouses / coût = 2).

2. **Après échange des chambres entre A et B :**
   ```text
   A:3
   B:1
   C:2
   D:4
   ```
   - Nombre de personnes jalouses : **2** (A et D sont jalouses de B).