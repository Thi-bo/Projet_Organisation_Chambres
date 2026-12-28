package fr.univpariscite.chambres.algorithme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.Test;

import fr.univpariscite.chambres.Exemples;
import fr.univpariscite.chambres.modele.Affectation;
import fr.univpariscite.chambres.modele.Groupe;

/**
 * Tests des algorithmes de résolution.
 */
class SolveurTest {

    /** Sur la Figure 1, le coût optimal est 1 (B doit avoir c1 pour ne pas être jalouse, et A l'est alors). */
    @Test
    void exhaustifTrouveOptimumFigure1() {
        Affectation depart = Affectation.naive(Exemples.figure1());
        assertEquals(1, new SolveurExhaustif().resoudre(depart).cout());
        assertEquals(2, depart.cout()); // le départ n'est pas modifié
    }

    /** Le recuit simulé trouve aussi l'optimum de la Figure 1. */
    @Test
    void recuitTrouveOptimumFigure1() {
        Affectation depart = Affectation.naive(Exemples.figure1());
        Solveur recuit = new SolveurRecuitSimule(10_000, 1_000, new Random(1));
        assertEquals(1, recuit.resoudre(depart).cout());
    }

    /** L'algorithme naïf ne dégrade jamais l'affectation de départ. */
    @Test
    void naifNeDegradePas() {
        Random hasard = new Random(7);
        for (int i = 0; i < 20; i++) {
            Affectation depart = Affectation.naive(Exemples.aleatoire(15, 0.3, hasard));
            Affectation resultat = new SolveurNaif(500, hasard).resoudre(depart);
            assertTrue(resultat.cout() <= depart.cout());
        }
    }

    /** Sur de petits groupes aléatoires, le recuit simulé atteint l'optimum calculé par la recherche exhaustive. */
    @Test
    void recuitAtteintOptimumPetitsGroupes() {
        Random hasard = new Random(2026);
        for (int i = 0; i < 15; i++) {
            Groupe groupe = Exemples.aleatoire(7, 0.5, hasard);
            Affectation depart = Affectation.naive(groupe);
            int optimum = new SolveurExhaustif().resoudre(depart).cout();
            int recuit = new SolveurRecuitSimule(20_000, 200, new Random(i)).resoudre(depart).cout();
            assertEquals(optimum, recuit, "groupe aléatoire n°" + i);
        }
    }

    /** Sur un grand groupe, le recuit simulé fait au moins aussi bien que l'algorithme naïf. */
    @Test
    void recuitAuMoinsAussiBonQueNaif() {
        Random hasard = new Random(3);
        Groupe groupe = Exemples.aleatoire(100, 0.1, hasard);
        Affectation depart = Affectation.naive(groupe);
        int naif = new SolveurNaif(200_000, new Random(4)).resoudre(depart).cout();
        int recuit = new SolveurRecuitSimule(200_000, 2_000, new Random(4)).resoudre(depart).cout();
        assertTrue(recuit <= naif, "recuit " + recuit + " > naïf " + naif);
    }

    /** Sans aucune relation, personne n'est jaloux et la solution reste valable. */
    @Test
    void groupeSansRelation() {
        Groupe groupe = Groupe.avecLettres(3);
        for (int p = 0; p < 3; p++) {
            groupe.definirPreferences(p, new int[] {0, 1, 2});
        }
        Affectation depart = Affectation.naive(groupe);
        assertEquals(0, new ResolutionAutomatique().resoudre(depart).cout());
        assertEquals(0, new SolveurRecuitSimule(100, 100, new Random(0)).resoudre(depart).cout());
    }

    /** Un groupe d'une seule personne est géré. */
    @Test
    void groupeUnePersonne() {
        Groupe groupe = Groupe.avecLettres(1);
        groupe.definirPreferences(0, new int[] {0});
        Affectation depart = Affectation.naive(groupe);
        assertEquals(0, new ResolutionAutomatique().resoudre(depart).cout());
        assertEquals(0, new SolveurNaif(10, new Random(0)).resoudre(depart).cout());
    }
}
