# Organisation des chambres, partie 1

Projet Licence 3 (Programmation avancée), Université Paris Cité.

## Compilation et exécution

```bash
cd Projet_Organisation_Chambres
mvn -q compile exec:java -Dexec.mainClass=fr.univpariscite.chambres.Main
```

Ou après packaging :

```bash
mvn -q package
java -jar target/organisation-chambres-1.0-SNAPSHOT.jar
```

## Structure

- `Groupe.java` : personnes, relations « ne s'aiment pas », préférences, affectation naïve, calcul des jaloux.
- `Main.java` : menus interactifs et saisie utilisateur.

## Exemple (Figure 1, n = 4)

Relations : B avec A, C et D (B n'aime personne).

Préférences :

- `A 1 2 3 4`
- `B 1 3 2 4`
- `C 3 2 1 4`
- `D 1 4 2 3`

L'affectation naïve donne A→1, B→3, C→2, D→4 (coût 2). L'échange A/B mène à A→3, B→1, C→2, D→4 (coût 2, comme la Figure 3).
