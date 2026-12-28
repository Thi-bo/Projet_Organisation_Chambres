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

    /** L'étape de confort n'ajoute jamais de personne jalouse et ne dégrade jamais les rangs. */
    @Test
    void confortNAjouteJamaisDeJalousie() {
        Random hasard = new Random(11);
        for (int i = 0; i < 10; i++) {
            Groupe groupe = Exemples.aleatoire(40, 0.15, hasard);
            Affectation depart = new SolveurRecuitSimule(50_000, 300, new Random(i)).resoudre(Affectation.naive(groupe));
            Affectation resultat = new SolveurConfort(100_000, 300, new Random(i)).resoudre(depart);
            assertTrue(resultat.cout() <= depart.cout(), "jalousie ajoutée, groupe n°" + i);
            if (resultat.cout() == depart.cout()) {
                assertTrue(resultat.sommeRangs() <= depart.sommeRangs(), "rangs dégradés, groupe n°" + i);
            }
        }
    }

    /** Sur un grand groupe, le confort rapproche nettement les personnes de leurs préférences. */
    @Test
    void confortAmelioreLesRangs() {
        Groupe groupe = Exemples.aleatoire(60, 0.12, new Random(5));
        Affectation apresRecuit = new SolveurRecuitSimule(200_000, 1_000, new Random(5)).resoudre(Affectation.naive(groupe));
        Affectation apresConfort = new SolveurConfort(400_000, 1_000, new Random(5)).resoudre(apresRecuit);
        assertTrue(apresConfort.cout() <= apresRecuit.cout());
        assertTrue(apresConfort.sommeRangs() < apresRecuit.sommeRangs(),
                apresConfort.sommeRangs() + " >= " + apresRecuit.sommeRangs());
    }

    /**
     * La recherche exhaustive est optimale sur les deux critères : comparée à une énumération
     * indépendante de toutes les affectations, elle a le minimum de jaloux et, parmi celles-ci,
     * la plus petite somme des rangs.
     */
    @Test
    void exhaustifOptimalSurLesDeuxCriteres() {
        Random hasard = new Random(99);
        for (int i = 0; i < 8; i++) {
            Groupe groupe = Exemples.aleatoire(6, 0.4, hasard);
            Affectation resultat = new SolveurExhaustif().resoudre(Affectation.naive(groupe));
            long[] meilleur = {Long.MAX_VALUE, Long.MAX_VALUE};
            enumerer(groupe, new int[6], new boolean[6], 0, meilleur);
            assertEquals(meilleur[0], resultat.cout(), "jaloux, groupe n°" + i);
            assertEquals(meilleur[1], resultat.sommeRangs(), "rangs, groupe n°" + i);
        }
    }

    /**
     * Énumère toutes les affectations et retient le meilleur couple (jaloux, somme des rangs).
     *
     * @param groupe   groupe concerné
     * @param chambres affectation en construction
     * @param prises   chambres déjà attribuées
     * @param p        personne dont on choisit la chambre
     * @param meilleur meilleur couple trouvé (modifié)
     */
    private static void enumerer(Groupe groupe, int[] chambres, boolean[] prises, int p, long[] meilleur) {
        int n = chambres.length;
        if (p == n) {
            Affectation a = new Affectation(groupe, chambres);
            long cout = a.cout();
            long rangs = a.sommeRangs();
            if (cout < meilleur[0] || (cout == meilleur[0] && rangs < meilleur[1])) {
                meilleur[0] = cout;
                meilleur[1] = rangs;
            }
            return;
        }
        for (int c = 0; c < n; c++) {
            if (!prises[c]) {
                prises[c] = true;
                chambres[p] = c;
                enumerer(groupe, chambres, prises, p + 1, meilleur);
                prises[c] = false;
            }
        }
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
