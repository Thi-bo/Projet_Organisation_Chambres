package fr.univpariscite.chambres.interfaceutilisateur;

import java.io.File;
import java.io.IOException;
import java.io.PrintStream;

import fr.univpariscite.chambres.algorithme.Solveur;
import fr.univpariscite.chambres.fichier.EcrivainSolution;
import fr.univpariscite.chambres.modele.Affectation;
import fr.univpariscite.chambres.modele.Groupe;

/**
 * Mode utilisé quand un fichier de description est donné au lancement (partie 2 du projet) :
 * menu d'affichage, de résolution automatique et de sauvegarde de l'affectation.
 */
public class ModeFichier {

    /** Lecture des réponses de l'utilisateur. */
    private final Saisie saisie;
    /** Destination des affichages. */
    private final PrintStream sortie;
    /** Algorithme de résolution automatique. */
    private final Solveur solveur;
    /** Fichier décrivant le groupe (il ne doit pas être écrasé par une sauvegarde). */
    private final File fichierSource;
    /** Affectation actuelle, initialement la solution naïve. */
    private Affectation affectation;

    /**
     * @param groupe        groupe lu dans le fichier (préférences complètes)
     * @param fichierSource fichier décrivant le groupe
     * @param solveur       algorithme de résolution automatique
     * @param saisie        lecture des réponses de l'utilisateur
     * @param sortie        destination des affichages
     */
    public ModeFichier(Groupe groupe, File fichierSource, Solveur solveur, Saisie saisie, PrintStream sortie) {
        this.fichierSource = fichierSource;
        this.solveur = solveur;
        this.saisie = saisie;
        this.sortie = sortie;
        this.affectation = Affectation.naive(groupe);
    }

    /**
     * Affiche le menu principal jusqu'à ce que l'utilisateur choisisse de quitter.
     */
    public void executer() {
        Groupe groupe = affectation.getGroupe();
        sortie.println("Fichier chargé : " + groupe.getNombrePersonnes() + " personne(s), "
                + groupe.getNombreRelations() + " relation(s) « deteste ».");
        sortie.println("Une première affectation a été calculée (chaque personne prend sa chambre préférée encore libre).");
        while (true) {
            Affichage.afficherMenu(sortie, "Menu principal",
                    "Afficher l'affectation actuelle",
                    "Résolution automatique",
                    "Sauvegarder la solution actuelle",
                    "Fin");
            switch (saisie.lireEntier("Votre choix : ", 1, 4)) {
                case 1 -> afficher();
                case 2 -> resoudre();
                case 3 -> sauvegarder();
                default -> {
                    sortie.println("Fin du programme.");
                    return;
                }
            }
        }
    }

    /**
     * Option 1 : affiche l'affectation actuelle et son coût.
     */
    private void afficher() {
        sortie.println("Affectation actuelle :");
        Affichage.afficherAffectation(sortie, affectation);
        Affichage.afficherCout(sortie, affectation);
    }

    /**
     * Option 2 : lance l'algorithme de résolution et garde son résultat.
     */
    private void resoudre() {
        int coutAvant = affectation.cout();
        sortie.println("Recherche d'une meilleure affectation en cours...");
        long debut = System.currentTimeMillis();
        affectation = solveur.resoudre(affectation);
        long duree = System.currentTimeMillis() - debut;
        sortie.println("Algorithme utilisé : " + solveur.getNom() + " (" + duree + " ms).");
        sortie.println("Personnes jalouses : " + coutAvant + " avant, " + affectation.cout() + " après.");
        afficher();
    }

    /**
     * Option 3 : demande un nom de fichier et y enregistre le groupe et l'affectation actuelle.
     */
    private void sauvegarder() {
        String nom = saisie.lireLigne("Nom du fichier de sauvegarde : ");
        if (nom.isEmpty()) {
            sortie.println("Sauvegarde annulée : aucun nom de fichier saisi.");
            return;
        }
        File destination = new File(nom);
        if (estLeFichierSource(destination)) {
            sortie.println("Sauvegarde refusée : ce fichier est celui qui décrit le groupe. Choisissez un autre nom.");
            return;
        }
        if (destination.isDirectory()) {
            sortie.println("Sauvegarde impossible : « " + nom + " » est un dossier.");
            return;
        }
        if (destination.exists() && !saisie.lireOuiNon("Le fichier « " + nom + " » existe déjà. Le remplacer ?")) {
            sortie.println("Sauvegarde annulée.");
            return;
        }
        try {
            EcrivainSolution.sauvegarder(affectation, nom);
            sortie.println("Solution enregistrée dans « " + destination.getAbsolutePath() + " ».");
        } catch (IOException e) {
            sortie.println("Sauvegarde impossible : le fichier « " + nom
                    + " » n'a pas pu être écrit (dossier inexistant, nom invalide ou accès refusé).");
        }
    }

    /**
     * @param destination fichier choisi pour la sauvegarde
     * @return {@code true} s'il désigne le fichier de description du groupe
     */
    private boolean estLeFichierSource(File destination) {
        try {
            return destination.getCanonicalFile().equals(fichierSource.getCanonicalFile());
        } catch (IOException e) {
            return destination.getAbsoluteFile().equals(fichierSource.getAbsoluteFile());
        }
    }
}
