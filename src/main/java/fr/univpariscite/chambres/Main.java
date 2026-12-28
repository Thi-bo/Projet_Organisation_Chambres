package fr.univpariscite.chambres;

import java.awt.GraphicsEnvironment;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Scanner;

import fr.univpariscite.chambres.algorithme.ResolutionAutomatique;
import fr.univpariscite.chambres.fichier.FormatFichierException;
import fr.univpariscite.chambres.fichier.LecteurGroupe;
import fr.univpariscite.chambres.graphique.FenetrePrincipale;
import fr.univpariscite.chambres.interfaceutilisateur.ModeFichier;
import fr.univpariscite.chambres.interfaceutilisateur.ModeManuel;
import fr.univpariscite.chambres.interfaceutilisateur.Saisie;
import fr.univpariscite.chambres.modele.Groupe;

/**
 * Point d'entrée de l'application d'organisation des chambres.
 *
 * <ul>
 *   <li>sans argument : saisie manuelle du groupe et échanges manuels (partie 1) ;</li>
 *   <li>avec un argument : chemin du fichier décrivant le groupe, puis menu de
 *       résolution automatique et de sauvegarde (partie 2) ;</li>
 *   <li>avec l'option {@code --gui} : interface graphique, éventuellement suivie du
 *       chemin d'un fichier de groupe à ouvrir au démarrage.</li>
 * </ul>
 */
public final class Main {

    /** Code de sortie en cas d'erreur sur le fichier d'entrée. */
    private static final int CODE_ERREUR = 1;
    /** Option de la ligne de commande qui ouvre l'interface graphique. */
    private static final String OPTION_GRAPHIQUE = "--gui";

    /**
     * Classe de lancement : pas d'instance.
     */
    private Main() {
    }

    /**
     * Lance l'application.
     *
     * @param args éventuellement {@code --gui}, et éventuellement le chemin (relatif ou absolu)
     *             du fichier décrivant le groupe
     */
    public static void main(String[] args) {
        List<String> arguments = new ArrayList<>(Arrays.asList(args));
        if (arguments.remove(OPTION_GRAPHIQUE)) {
            lancerInterfaceGraphique(arguments);
            return;
        }
        lancerInterfaceTexte(args);
    }

    /**
     * Ouvre l'interface graphique, en chargeant le fichier éventuellement indiqué.
     *
     * @param arguments arguments restants une fois l'option {@code --gui} retirée
     */
    private static void lancerInterfaceGraphique(List<String> arguments) {
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("Aucun écran n'est disponible : lancez le programme sans l'option "
                    + OPTION_GRAPHIQUE + " pour utiliser l'interface texte.");
            System.exit(CODE_ERREUR);
        }
        FenetrePrincipale.lancer(arguments.isEmpty() ? null : arguments.get(0));
    }

    /**
     * Lance l'interface texte : mode manuel sans argument, mode fichier sinon.
     *
     * @param args arguments de la ligne de commande
     */
    private static void lancerInterfaceTexte(String[] args) {
        try (Scanner clavier = new Scanner(System.in)) {
            Saisie saisie = new Saisie(clavier, System.out);
            if (args.length == 0) {
                new ModeManuel(saisie, System.out).executer();
            } else {
                if (args.length > 1) {
                    System.out.println("Attention : seul le premier argument (« " + args[0] + " ») est utilisé.");
                }
                if (!lancerModeFichier(args[0], saisie)) {
                    System.exit(CODE_ERREUR);
                }
            }
        } catch (NoSuchElementException e) {
            System.out.println();
            System.out.println("Fin de la saisie : arrêt du programme.");
        }
    }

    /**
     * Lit le fichier du groupe puis ouvre le menu principal.
     *
     * @param chemin chemin du fichier décrivant le groupe
     * @param saisie lecture des réponses de l'utilisateur
     * @return {@code false} si le fichier n'a pas pu être chargé
     */
    private static boolean lancerModeFichier(String chemin, Saisie saisie) {
        File fichier = new File(chemin);
        Groupe groupe;
        try {
            groupe = LecteurGroupe.lire(chemin);
        } catch (FileNotFoundException e) {
            System.out.println("Impossible d'ouvrir le fichier « " + chemin + " » : il n'existe pas, "
                    + "c'est un dossier, ou son accès est refusé.");
            System.out.println("(Chemin complet recherché : " + fichier.getAbsolutePath() + ")");
            return false;
        } catch (IOException e) {
            System.out.println("Erreur pendant la lecture du fichier « " + chemin + " » : " + e.getMessage());
            return false;
        } catch (FormatFichierException e) {
            System.out.println("Le fichier « " + chemin + " » contient une erreur, le programme s'arrête.");
            System.out.println(e.getMessage());
            return false;
        }
        new ModeFichier(groupe, fichier, new ResolutionAutomatique(), saisie, System.out).executer();
        return true;
    }
}
