package fr.univpariscite.chambres.interfaceutilisateur;

import java.io.PrintStream;
import java.util.List;

import fr.univpariscite.chambres.modele.Affectation;
import fr.univpariscite.chambres.modele.Groupe;

/**
 * Mode utilisé quand aucun fichier n'est donné au lancement (partie 1 du projet) :
 * construction du groupe au clavier puis recherche manuelle d'une meilleure affectation
 * par échanges de chambres. Les personnes sont nommées A, B, C... et les chambres
 * numérotées de 1 à n.
 */
public class ModeManuel {

    /** Lecture des réponses de l'utilisateur. */
    private final Saisie saisie;
    /** Destination des affichages. */
    private final PrintStream sortie;

    /**
     * @param saisie lecture des réponses de l'utilisateur
     * @param sortie destination des affichages
     */
    public ModeManuel(Saisie saisie, PrintStream sortie) {
        this.saisie = saisie;
        this.sortie = sortie;
    }

    /**
     * Déroule tout le mode manuel : taille du groupe, configuration, affectation naïve puis échanges.
     */
    public void executer() {
        sortie.println("=== Organisation des chambres : saisie manuelle du groupe ===");
        int n = saisie.lireEntier("Nombre de personnes (et de chambres), entre 1 et "
                + Groupe.MAX_PERSONNES_LETTRES + " : ", 1, Groupe.MAX_PERSONNES_LETTRES);
        Groupe groupe = Groupe.avecLettres(n);
        sortie.println("Personnes : de A à " + groupe.getNomPersonne(n - 1) + " ; chambres : de 1 à " + n + ".");

        configurer(groupe);

        Affectation affectation = Affectation.naive(groupe);
        sortie.println();
        sortie.println("Affectation initiale proposée (chaque personne prend sa chambre préférée encore libre) :");
        Affichage.afficherAffectation(sortie, affectation);

        simuler(affectation);
    }

    /**
     * Menu de configuration, répété jusqu'à ce que toutes les préférences soient saisies.
     *
     * @param groupe groupe à configurer
     */
    private void configurer(Groupe groupe) {
        while (true) {
            Affichage.afficherMenu(sortie, "Configuration du groupe",
                    "Ajouter une relation « ne s'aiment pas » entre deux personnes",
                    "Ajouter les préférences d'une personne",
                    "Fin de la configuration");
            switch (saisie.lireEntier("Votre choix : ", 1, 3)) {
                case 1 -> ajouterRelation(groupe);
                case 2 -> ajouterPreferences(groupe);
                default -> {
                    List<String> manquantes = groupe.personnesSansPreferences();
                    if (manquantes.isEmpty()) {
                        return;
                    }
                    sortie.println("Impossible de terminer : préférences absentes ou incomplètes pour "
                            + String.join(", ", manquantes) + ".");
                }
            }
        }
    }

    /**
     * Menu de simulation : échanges de chambres et calcul du nombre de personnes jalouses.
     *
     * @param affectation affectation de départ (modifiée par les échanges)
     */
    private void simuler(Affectation affectation) {
        while (true) {
            Affichage.afficherMenu(sortie, "Simulation de l'affectation",
                    "Échanger les chambres de deux personnes",
                    "Afficher le nombre de personnes jalouses",
                    "Fin");
            switch (saisie.lireEntier("Votre choix : ", 1, 3)) {
                case 1 -> echanger(affectation);
                case 2 -> Affichage.afficherCout(sortie, affectation);
                default -> {
                    sortie.println("Fin du programme.");
                    return;
                }
            }
            Affichage.afficherAffectation(sortie, affectation);
        }
    }

    /**
     * Demande deux personnes et enregistre qu'elles ne s'aiment pas.
     *
     * @param groupe groupe à compléter
     */
    private void ajouterRelation(Groupe groupe) {
        int p1 = lirePersonne(groupe, "Première personne : ");
        if (p1 < 0) {
            return;
        }
        int p2 = lirePersonne(groupe, "Deuxième personne : ");
        if (p2 < 0) {
            return;
        }
        try {
            groupe.ajouterConflit(p1, p2);
            sortie.println("Relation enregistrée entre " + groupe.getNomPersonne(p1)
                    + " et " + groupe.getNomPersonne(p2) + ".");
        } catch (IllegalArgumentException e) {
            sortie.println("Erreur : " + e.getMessage());
        }
    }

    /**
     * Lit une ligne « personne chambre1 chambre2 ... » et enregistre les préférences.
     *
     * @param groupe groupe à compléter
     */
    private void ajouterPreferences(Groupe groupe) {
        int n = groupe.getNombrePersonnes();
        String ligne = saisie.lireLigne("Personne puis chambres de la préférée à la moins aimée (ex. : A"
                + exempleChambres(n) + ") : ");
        String[] mots = ligne.isEmpty() ? new String[0] : ligne.split("\\s+");
        if (mots.length != n + 1) {
            sortie.println("Erreur : il faut le nom de la personne puis exactement " + n
                    + " numéro(s) de chambre, séparés par des espaces.");
            return;
        }
        int personne = groupe.indexPersonne(mots[0].toUpperCase());
        if (personne < 0) {
            sortie.println("Erreur : la personne « " + mots[0] + " » n'existe pas.");
            return;
        }
        int[] ordre = new int[n];
        for (int i = 0; i < n; i++) {
            ordre[i] = groupe.indexChambre(mots[i + 1]);
            if (ordre[i] < 0) {
                sortie.println("Erreur : la chambre « " + mots[i + 1] + " » n'existe pas (chambres de 1 à " + n + ").");
                return;
            }
        }
        try {
            groupe.definirPreferences(personne, ordre);
            sortie.println("Préférences enregistrées pour " + groupe.getNomPersonne(personne) + ".");
        } catch (IllegalArgumentException e) {
            sortie.println("Erreur : " + e.getMessage());
        }
    }

    /**
     * Demande deux personnes et échange leurs chambres.
     *
     * @param affectation affectation à modifier
     */
    private void echanger(Affectation affectation) {
        Groupe groupe = affectation.getGroupe();
        int p1 = lirePersonne(groupe, "Première personne : ");
        if (p1 < 0) {
            return;
        }
        int p2 = lirePersonne(groupe, "Deuxième personne : ");
        if (p2 < 0) {
            return;
        }
        affectation.echanger(p1, p2);
        sortie.println("Chambres échangées entre " + groupe.getNomPersonne(p1)
                + " et " + groupe.getNomPersonne(p2) + ".");
    }

    /**
     * Lit le nom d'une personne (une lettre, majuscule ou minuscule).
     *
     * @param groupe   groupe concerné
     * @param question texte affiché avant la saisie
     * @return l'indice de la personne, ou -1 (après un message d'erreur) si elle n'existe pas
     */
    private int lirePersonne(Groupe groupe, String question) {
        String nom = saisie.lireLigne(question).toUpperCase();
        int personne = groupe.indexPersonne(nom);
        if (personne < 0) {
            sortie.println("Erreur : la personne « " + nom + " » n'existe pas (personnes de A à "
                    + groupe.getNomPersonne(groupe.getNombrePersonnes() - 1) + ").");
        }
        return personne;
    }

    /**
     * @param n nombre de chambres
     * @return les numéros « 1 2 ... n » précédés d'un espace, abrégés si n est grand
     */
    private static String exempleChambres(int n) {
        StringBuilder exemple = new StringBuilder();
        for (int c = 1; c <= Math.min(n, 4); c++) {
            exemple.append(' ').append(c);
        }
        if (n > 4) {
            exemple.append(" ... ").append(n);
        }
        return exemple.toString();
    }
}
