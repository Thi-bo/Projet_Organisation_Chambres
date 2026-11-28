package fr.univpariscite.chambres;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

/**
 * Programme interactif, partie 1 : configuration du groupe et simulation d'affectation des chambres.
 */
public class Main {

    private static final Scanner ENTREE = new Scanner(System.in);

    public static void main(String[] args) {
        try {
            executer();
        } catch (NoSuchElementException e) {
            System.out.println("\nFin de l'entrée : arrêt du programme.");
        }
    }

    private static void executer() {
        System.out.println("=== Organisation des chambres pour un voyage de groupe ===");

        Groupe groupe = null;
        while (groupe == null) {
            System.out.print("Nombre de personnes (et de chambres) : ");
            Integer n = lireEntier();
            if (n == null) {
                System.out.println("Erreur : veuillez saisir un nombre entier.");
                continue;
            }
            try {
                groupe = new Groupe(n);
            } catch (IllegalArgumentException e) {
                System.out.println("Erreur : " + e.getMessage());
            }
        }

        menuConfiguration(groupe);

        int[] affectation = groupe.affectationNaive();
        System.out.println("\nAffectation initiale proposée (première chambre libre selon les préférences) :");
        afficherAffectation(groupe, affectation);

        menuSimulation(groupe, affectation);
    }

    /**
     * Boucle jusqu'à ce que la configuration soit valide.
     */
    private static void menuConfiguration(Groupe groupe) {
        while (true) {
            afficherMenuConfiguration();
            switch (lireChoixMenu(1, 3)) {
                case 1 -> ajouterRelation(groupe);
                case 2 -> ajouterPreferences(groupe);
                default -> {
                    List<Character> invalides = groupe.personnesAvecPreferencesInvalides();
                    if (invalides.isEmpty()) {
                        return;
                    }
                    System.out.println("Impossible de terminer la configuration : préférences manquantes ou incorrectes pour :");
                    for (char nom : invalides) {
                        System.out.println("  - " + nom);
                    }
                }
            }
        }
    }

    private static void menuSimulation(Groupe groupe, int[] affectation) {
        while (true) {
            afficherMenuSimulation();
            switch (lireChoixMenu(1, 3)) {
                case 1 -> echangerChambres(groupe, affectation);
                case 2 -> System.out.println(
                        "Nombre de personnes jalouses : " + groupe.compterJaloux(affectation));
                default -> {
                    System.out.println("Fin du programme.");
                    return;
                }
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

    /**
     * Lit une ligne et la convertit en entier.
     *
     * @return l'entier lu, ou {@code null} si la saisie n'est pas un entier
     */
    private static Integer lireEntier() {
        String ligne = ENTREE.nextLine().trim();
        try {
            return Integer.parseInt(ligne);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Redemande la saisie tant que le choix n'est pas un entier entre {@code min} et {@code max}.
     */
    private static int lireChoixMenu(int min, int max) {
        while (true) {
            Integer choix = lireEntier();
            if (choix != null && choix >= min && choix <= max) {
                return choix;
            }
            System.out.println("Réponse incorrecte : veuillez choisir un nombre entre " + min + " et " + max + ".");
            System.out.print("Votre choix : ");
        }
    }

    /**
     * Lit un nom de personne (une seule lettre), converti en majuscule.
     *
     * @return la lettre lue, ou {@code null} si la saisie est invalide
     */
    private static Character lirePersonne(String invite) {
        System.out.print(invite);
        String ligne = ENTREE.nextLine().trim();
        if (ligne.length() != 1) {
            return null;
        }
        return Character.toUpperCase(ligne.charAt(0));
    }

    private static void ajouterRelation(Groupe groupe) {
        Character p1 = lirePersonne("Première personne : ");
        Character p2 = lirePersonne("Deuxième personne : ");
        if (p1 == null || p2 == null) {
            System.out.println("Erreur : indiquez une lettre par personne.");
            return;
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
        char personne = Character.toUpperCase(parties[0].charAt(0));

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
        Character p1 = lirePersonne("Première personne : ");
        Character p2 = lirePersonne("Deuxième personne : ");
        if (p1 == null || p2 == null) {
            System.out.println("Erreur : indiquez une lettre par personne.");
            return;
        }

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
