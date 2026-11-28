import java.util.List;
import java.util.Scanner;

/**
 * Programme interactif — partie 1 : configuration du groupe et simulation d'affectation des chambres.
 */
public class Main {

    private static final Scanner ENTREE = new Scanner(System.in);

    public static void main(String[] args) {
        System.out.println("=== Organisation des chambres pour un voyage de groupe ===");
        System.out.print("Nombre de personnes (et de chambres) : ");
        int n = ENTREE.nextInt();
        ENTREE.nextLine();

        Groupe groupe;
        try {
            groupe = new Groupe(n);
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
            return;
        }

        if (!menuConfiguration(groupe)) {
            return;
        }

        int[] affectation = groupe.affectationNaive();
        System.out.println("\nAffectation initiale proposée (première chambre libre selon les préférences) :");
        afficherAffectation(groupe, affectation);

        menuSimulation(groupe, affectation);
    }

    /**
     * @return {@code true} si la configuration est valide et que l'on peut passer à la simulation
     */
    private static boolean menuConfiguration(Groupe groupe) {
        while (true) {
            afficherMenuConfiguration();
            int choix = lireChoixMenu(1, 3);

            if (choix < 1 || choix > 3) {
                continue;
            }

            switch (choix) {
                case 1 -> ajouterRelation(groupe);
                case 2 -> ajouterPreferences(groupe);
                case 3 -> {
                    List<Character> invalides = groupe.personnesAvecPreferencesInvalides();
                    if (!invalides.isEmpty()) {
                        System.out.println("Impossible de terminer la configuration : préférences manquantes ou incorrectes pour :");
                        for (char nom : invalides) {
                            System.out.println("  - " + nom);
                        }
                    } else {
                        return true;
                    }
                }
                default -> { }
            }
        }
    }

    private static void menuSimulation(Groupe groupe, int[] affectation) {
        while (true) {
            afficherMenuSimulation();
            int choix = lireChoixMenu(1, 3);
            if (choix < 1 || choix > 3) {
                continue;
            }

            switch (choix) {
                case 1 -> echangerChambres(groupe, affectation);
                case 2 -> System.out.println(
                        "Nombre de personnes jalouses : " + groupe.compterJaloux(affectation));
                case 3 -> {
                    System.out.println("Fin du programme.");
                    return;
                }
                default -> { }
            }
            afficherAffectation(groupe, affectation);
        }
    }

    private static void afficherMenuConfiguration() {
        System.out.println();
        System.out.println("--- Configuration du groupe ---");
        System.out.println("1) Ajouter une relation « ne s'aiment pas » entre deux personnes");
        System.out.println("2) Ajouter les préférences d'une personne");
        System.out.println("3) Fin de la configuration");
        System.out.print("Votre choix : ");
    }

    private static void afficherMenuSimulation() {
        System.out.println();
        System.out.println("--- Simulation de l'affectation ---");
        System.out.println("1) Échanger les chambres de deux personnes");
        System.out.println("2) Afficher le nombre de personnes jalouses");
        System.out.println("3) Fin");
        System.out.print("Votre choix : ");
    }

    private static int lireChoixMenu(int min, int max) {
        int choix = ENTREE.nextInt();
        ENTREE.nextLine();
        if (choix < min || choix > max) {
            System.out.println("Réponse incorrecte : veuillez choisir un nombre entre " + min + " et " + max + ".");
        }
        return choix;
    }

    private static void ajouterRelation(Groupe groupe) {
        System.out.print("Première personne : ");
        String ligne1 = ENTREE.nextLine().trim();
        System.out.print("Deuxième personne : ");
        String ligne2 = ENTREE.nextLine().trim();

        if (ligne1.isEmpty() || ligne2.isEmpty() || ligne1.length() != 1 || ligne2.length() != 1) {
            System.out.println("Erreur : indiquez une lettre par personne.");
            return;
        }

        char p1 = ligne1.charAt(0);
        char p2 = ligne2.charAt(0);
        if (Character.isLowerCase(p1) || Character.isLowerCase(p2)) {
            p1 = Character.toUpperCase(p1);
            p2 = Character.toUpperCase(p2);
        }

        try {
            groupe.ajouterRelation(p1, p2);
            System.out.println("Relation enregistrée entre " + p1 + " et " + p2 + ".");
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }

    private static void ajouterPreferences(Groupe groupe) {
        System.out.println("Saisissez la personne puis les chambres préférées (ex. : A 1 2 3 4) :");
        String ligne = ENTREE.nextLine().trim();
        if (ligne.isEmpty()) {
            System.out.println("Erreur : saisie vide.");
            return;
        }

        String[] parties = ligne.split("\\s+");
        if (parties.length != groupe.getNombrePersonnes() + 1) {
            System.out.println("Erreur : attendez une personne puis exactement "
                    + groupe.getNombrePersonnes() + " numéros de chambre.");
            return;
        }

        if (parties[0].length() != 1) {
            System.out.println("Erreur : le nom de la personne doit être une seule lettre.");
            return;
        }

        char personne = parties[0].charAt(0);
        if (Character.isLowerCase(personne)) {
            personne = Character.toUpperCase(personne);
        }

        int[] chambres = new int[parties.length - 1];
        try {
            for (int i = 1; i < parties.length; i++) {
                chambres[i - 1] = Integer.parseInt(parties[i]);
            }
        } catch (NumberFormatException e) {
            System.out.println("Erreur : les numéros de chambre doivent être des entiers.");
            return;
        }

        try {
            groupe.definirPreferences(personne, chambres);
            System.out.println("Préférences enregistrées pour " + personne + ".");
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }

    private static void echangerChambres(Groupe groupe, int[] affectation) {
        System.out.print("Première personne : ");
        String ligne1 = ENTREE.nextLine().trim();
        System.out.print("Deuxième personne : ");
        String ligne2 = ENTREE.nextLine().trim();

        if (ligne1.isEmpty() || ligne2.isEmpty() || ligne1.length() != 1 || ligne2.length() != 1) {
            System.out.println("Erreur : indiquez une lettre par personne.");
            return;
        }

        char p1 = Character.toUpperCase(ligne1.charAt(0));
        char p2 = Character.toUpperCase(ligne2.charAt(0));

        try {
            groupe.echangerChambres(affectation, p1, p2);
            System.out.println("Chambres échangées entre " + p1 + " et " + p2 + ".");
        } catch (IllegalArgumentException e) {
            System.out.println("Erreur : " + e.getMessage());
        }
    }

    private static void afficherAffectation(Groupe groupe, int[] chambreParPersonne) {
        for (int i = 0; i < groupe.getNombrePersonnes(); i++) {
            System.out.println(groupe.nomPersonne(i) + ":" + chambreParPersonne[i]);
        }
    }
}
