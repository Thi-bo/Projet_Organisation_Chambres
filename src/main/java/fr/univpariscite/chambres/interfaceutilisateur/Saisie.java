package fr.univpariscite.chambres.interfaceutilisateur;

import java.io.PrintStream;
import java.util.InputMismatchException;
import java.util.Scanner;

/**
 * Lecture des réponses de l'utilisateur au clavier, avec gestion des saisies invalides.
 * Une fin de l'entrée standard provoque une {@link java.util.NoSuchElementException}.
 */
public class Saisie {

    /** Source des saisies. */
    private final Scanner scanner;
    /** Destination des questions et des messages d'erreur. */
    private final PrintStream sortie;

    /**
     * @param scanner source des saisies
     * @param sortie  destination des questions et des messages d'erreur
     */
    public Saisie(Scanner scanner, PrintStream sortie) {
        this.scanner = scanner;
        this.sortie = sortie;
    }

    /**
     * Pose une question et redemande tant que la réponse n'est pas un nombre entier.
     * Le reste de la ligne après le nombre est ignoré.
     *
     * @param question texte affiché avant la saisie
     * @return l'entier saisi
     */
    public int lireEntier(String question) {
        while (true) {
            sortie.print(question);
            try {
                int valeur = scanner.nextInt();
                scanner.nextLine();
                return valeur;
            } catch (InputMismatchException e) {
                String saisie = scanner.nextLine().strip();
                sortie.println("Réponse incorrecte : « " + saisie + " » n'est pas un nombre entier.");
            }
        }
    }

    /**
     * Pose une question et redemande tant que la réponse n'est pas un entier compris entre deux bornes.
     *
     * @param question texte affiché avant la saisie
     * @param min      valeur minimale acceptée
     * @param max      valeur maximale acceptée
     * @return l'entier saisi, entre {@code min} et {@code max}
     */
    public int lireEntier(String question, int min, int max) {
        while (true) {
            int valeur = lireEntier(question);
            if (valeur >= min && valeur <= max) {
                return valeur;
            }
            sortie.println("Réponse incorrecte : choisissez un nombre entre " + min + " et " + max + ".");
        }
    }

    /**
     * Pose une question et lit la ligne entière de la réponse.
     *
     * @param question texte affiché avant la saisie
     * @return la ligne saisie, sans espaces au début ni à la fin
     */
    public String lireLigne(String question) {
        sortie.print(question);
        return scanner.nextLine().strip();
    }

    /**
     * Pose une question fermée et redemande tant que la réponse n'est pas « o » ou « n ».
     *
     * @param question texte affiché avant la saisie (sans l'indication « (o/n) »)
     * @return {@code true} pour « oui », {@code false} pour « non »
     */
    public boolean lireOuiNon(String question) {
        while (true) {
            String reponse = lireLigne(question + " (o/n) ").toLowerCase();
            if (reponse.equals("o") || reponse.equals("oui")) {
                return true;
            }
            if (reponse.equals("n") || reponse.equals("non")) {
                return false;
            }
            sortie.println("Réponse incorrecte : tapez o pour oui ou n pour non.");
        }
    }
}
