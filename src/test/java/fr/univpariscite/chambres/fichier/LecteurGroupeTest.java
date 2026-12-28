package fr.univpariscite.chambres.fichier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;

import org.junit.jupiter.api.Test;

import fr.univpariscite.chambres.Exemples;
import fr.univpariscite.chambres.modele.Affectation;
import fr.univpariscite.chambres.modele.Groupe;

/**
 * Tests de la lecture des fichiers de groupe et de l'écriture des solutions.
 */
class LecteurGroupeTest {

    /**
     * @param texte contenu du fichier
     * @return le groupe lu
     * @throws Exception si la lecture échoue
     */
    private static Groupe lire(String texte) throws Exception {
        return LecteurGroupe.lire(new StringReader(texte));
    }

    /**
     * Vérifie que la lecture échoue à la ligne attendue.
     *
     * @param texte contenu du fichier
     * @param ligne numéro de ligne attendu dans l'erreur (0 = fichier entier)
     * @return l'exception levée
     */
    private static FormatFichierException erreur(String texte, int ligne) {
        FormatFichierException e = assertThrows(FormatFichierException.class, () -> lire(texte));
        assertEquals(ligne, e.getNumeroLigne(), e.getMessage());
        return e;
    }

    /** Le fichier d'exemple du sujet est lu correctement. */
    @Test
    void fichierValide() throws Exception {
        Groupe groupe = lire(Exemples.FIGURE_1);
        assertEquals(4, groupe.getNombrePersonnes());
        assertEquals(3, groupe.getNombreRelations());
        assertTrue(groupe.enConflit(groupe.indexPersonne("D"), groupe.indexPersonne("B")));
        assertEquals(2, Affectation.naive(groupe).cout());
    }

    /** Les lignes vides et les espaces autour des éléments sont tolérés. */
    @Test
    void espacesEtLignesVides() throws Exception {
        String texte = "  personne( X ) .\n\npersonne(Y).\nchambre(1).\nchambre(2).\n"
                + "preferences(X, 1, 2).\npreferences(Y,2,1).\n";
        assertEquals(2, lire(texte).getNombrePersonnes());
    }

    /** Un groupe sans aucune relation est valide. */
    @Test
    void sansRelation() throws Exception {
        assertEquals(0, lire("personne(a).\nchambre(b).\npreferences(a,b).").getNombreRelations());
    }

    /** Point final manquant. */
    @Test
    void pointManquant() {
        erreur("personne(A).\npersonne(B)\n", 2);
    }

    /** Élément inconnu. */
    @Test
    void elementInconnu() {
        erreur("personne(A).\nchambre(c).\naime(A,A).", 3);
    }

    /** Parenthèses absentes. */
    @Test
    void syntaxeIncorrecte() {
        erreur("personne A.", 1);
    }

    /** Ordre des sections non respecté. */
    @Test
    void ordreNonRespecte() {
        erreur("personne(A).\nchambre(c).\npersonne(B).", 3);
        erreur("chambre(c).\npersonne(A).", 1);
        erreur("personne(A).\nchambre(c).\npreferences(A,c).\ndeteste(A,A).", 4);
    }

    /** Nombre de personnes et de chambres différent. */
    @Test
    void nombresDifferents() {
        erreur("personne(A).\npersonne(B).\nchambre(c).\npreferences(A,c).", 4);
        erreur("personne(A).\npersonne(B).\nchambre(c).", 0);
    }

    /** Mauvais nombre de paramètres. */
    @Test
    void mauvaisNombreParametres() {
        erreur("personne(A,B).", 1);
        erreur("personne(A).\npersonne(B).\nchambre(c).\nchambre(d).\ndeteste(A).", 5);
        erreur("personne(A).\npersonne(B).\nchambre(c).\nchambre(d).\npreferences(A,c).", 5);
    }

    /** Noms vides ou avec des caractères interdits. */
    @Test
    void nomsInvalides() {
        erreur("personne().", 1);
        erreur("personne(Jean-Paul).", 1);
        erreur("personne(A).\nchambre(c,).", 2);
    }

    /** Références à des personnes ou chambres non déclarées. */
    @Test
    void elementsNonDeclares() {
        String debut = "personne(A).\npersonne(B).\nchambre(c).\nchambre(d).\n";
        erreur(debut + "deteste(A,Z).", 5);
        erreur(debut + "preferences(Z,c,d).", 5);
        erreur(debut + "preferences(A,c,z).", 5);
    }

    /** Doublons interdits. */
    @Test
    void doublons() {
        String debut = "personne(A).\npersonne(B).\nchambre(c).\nchambre(d).\n";
        erreur("personne(A).\npersonne(A).", 2);
        erreur("personne(A).\nchambre(c).\nchambre(c).", 3);
        erreur(debut + "deteste(A,B).\ndeteste(B,A).", 6);
        erreur(debut + "deteste(A,A).", 5);
        erreur(debut + "preferences(A,c,c).", 5);
        erreur(debut + "preferences(A,c,d).\npreferences(A,d,c).", 6);
    }

    /** Préférences manquantes ou fichier vide. */
    @Test
    void preferencesManquantesEtFichierVide() {
        FormatFichierException e = erreur("personne(A).\npersonne(B).\nchambre(c).\nchambre(d).\n"
                + "preferences(A,c,d).", 0);
        assertTrue(e.getMessage().contains("B"));
        erreur("", 0);
        erreur("\n\n", 0);
    }

    /** Un fichier inexistant provoque une FileNotFoundException. */
    @Test
    void fichierInexistant() {
        assertThrows(FileNotFoundException.class, () -> LecteurGroupe.lire("ce_fichier_n_existe_pas.txt"));
    }

    /** La sauvegarde reproduit le format du sujet et peut être relue (sans les lignes affectation). */
    @Test
    void sauvegarde() throws Exception {
        Groupe groupe = lire(Exemples.FIGURE_1);
        Affectation affectation = new Affectation(groupe, new int[] {0, 1, 2, 3});
        StringWriter sortie = new StringWriter();
        EcrivainSolution.ecrire(affectation, sortie);
        String attendu = String.join(System.lineSeparator(), Exemples.FIGURE_1.split("\n"))
                + System.lineSeparator()
                + String.join(System.lineSeparator(),
                        "affectation(A,c1).", "affectation(B,c2).", "affectation(C,c3).", "affectation(D,c4).")
                + System.lineSeparator();
        assertEquals(attendu, sortie.toString());
    }

    /** Écrire dans un dossier inexistant provoque une IOException. */
    @Test
    void sauvegardeImpossible() throws Exception {
        Affectation affectation = Affectation.naive(lire(Exemples.FIGURE_1));
        assertThrows(IOException.class,
                () -> EcrivainSolution.sauvegarder(affectation, "dossier_inexistant_xyz/solution.txt"));
    }
}
