package fr.univpariscite.chambres.interfaceutilisateur;

import java.io.PrintStream;
import java.util.List;
import java.util.Locale;

import fr.univpariscite.chambres.modele.Affectation;

/**
 * Affichages communs aux deux modes de l'application.
 */
public final class Affichage {

    /**
     * Classe utilitaire : pas d'instance.
     */
    private Affichage() {
    }

    /**
     * Affiche un titre de menu suivi de ses options numérotées à partir de 1.
     *
     * @param sortie  destination de l'affichage
     * @param titre   titre du menu
     * @param options libellés des options
     */
    public static void afficherMenu(PrintStream sortie, String titre, String... options) {
        sortie.println();
        sortie.println("--- " + titre + " ---");
        for (int i = 0; i < options.length; i++) {
            sortie.println((i + 1) + ") " + options[i]);
        }
    }

    /**
     * Affiche l'affectation au format « personne:chambre », une personne par ligne.
     *
     * @param sortie      destination de l'affichage
     * @param affectation affectation à afficher
     */
    public static void afficherAffectation(PrintStream sortie, Affectation affectation) {
        sortie.print(affectation);
    }

    /**
     * Affiche le nombre de personnes jalouses et leurs noms.
     *
     * @param sortie      destination de l'affichage
     * @param affectation affectation évaluée
     */
    public static void afficherCout(PrintStream sortie, Affectation affectation) {
        List<String> jalouses = affectation.personnesJalouses();
        sortie.print("Nombre de personnes jalouses : " + jalouses.size());
        if (!jalouses.isEmpty()) {
            sortie.print(" (" + String.join(", ", jalouses) + ")");
        }
        sortie.println();
        sortie.println("Confort : rang moyen des chambres attribuées = " + formaterRang(affectation.rangMoyen())
                + " (1 = chaque personne a sa chambre préférée)");
    }

    /**
     * @param rang rang moyen
     * @return le rang avec une décimale, à la française (ex. « 4,2 »)
     */
    public static String formaterRang(double rang) {
        return String.format(Locale.FRANCE, "%.1f", rang);
    }
}
