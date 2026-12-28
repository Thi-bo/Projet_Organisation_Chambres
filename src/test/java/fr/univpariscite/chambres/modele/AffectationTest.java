package fr.univpariscite.chambres.modele;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import fr.univpariscite.chambres.Exemples;

/**
 * Tests de la classe {@link Affectation}.
 */
class AffectationTest {

    /** Solution naïve sur la Figure 1 : A c1, B c3, C c2, D c4 ; B et C sont jalouses. */
    @Test
    void solutionNaive() {
        Affectation affectation = Affectation.naive(Exemples.figure1());
        assertArrayEquals(new int[] {0, 2, 1, 3}, affectation.versTableau());
        assertEquals(2, affectation.cout());
        assertEquals(List.of("B", "C"), affectation.personnesJalouses());
    }

    /** Affectation 1 du sujet (Figure 2) : coût 1, seule B est jalouse. */
    @Test
    void affectationFigure2() {
        Affectation affectation = new Affectation(Exemples.figure1(), new int[] {0, 1, 2, 3});
        assertEquals(1, affectation.cout());
        assertEquals(List.of("B"), affectation.personnesJalouses());
    }

    /** Affectation 2 du sujet (Figure 3) : coût 2, A et D sont jalouses. */
    @Test
    void affectationFigure3() {
        Affectation affectation = new Affectation(Exemples.figure1(), new int[] {1, 0, 2, 3});
        assertEquals(2, affectation.cout());
        assertEquals(List.of("A", "D"), affectation.personnesJalouses());
    }

    /** Dans la Figure 2, B est jalouse de A (c1) et de C (c3), mais pas de D. */
    @Test
    void jalouseDe() {
        Affectation affectation = new Affectation(Exemples.figure1(), new int[] {0, 1, 2, 3});
        assertEquals(List.of("A", "C"), affectation.jalouseDe(1));
        assertEquals(List.of(), affectation.jalouseDe(3));
        assertEquals(true, affectation.estJalouseDe(1, 0));
        assertEquals(false, affectation.estJalouseDe(0, 1));
        assertEquals(false, affectation.estJalouseDe(0, 2)); // pas de relation entre A et C
    }

    /** Format d'affichage « personne:chambre ». */
    @Test
    void affichage() {
        Affectation affectation = new Affectation(Exemples.figure1(), new int[] {1, 0, 2, 3});
        String attendu = String.join(System.lineSeparator(), "A:c2", "B:c1", "C:c3", "D:c4", "");
        assertEquals(attendu, affectation.toString());
    }

    /** Un tableau qui n'est pas une permutation est refusé. */
    @Test
    void affectationInvalide() {
        Groupe groupe = Exemples.figure1();
        assertThrows(IllegalArgumentException.class, () -> new Affectation(groupe, new int[] {0, 0, 1, 2}));
        assertThrows(IllegalArgumentException.class, () -> new Affectation(groupe, new int[] {0, 1, 2}));
        assertThrows(IllegalStateException.class, () -> Affectation.naive(Groupe.avecLettres(2)));
    }

    /** Somme des rangs de la Figure 2 : A 1er choix, B 3e, C 1er, D 2e, soit 7. */
    @Test
    void sommeRangs() {
        Affectation affectation = new Affectation(Exemples.figure1(), new int[] {0, 1, 2, 3});
        assertEquals(7, affectation.sommeRangs());
        assertEquals(1.75, affectation.rangMoyen(), 1e-9);
    }

    /** La variation de la somme des rangs calculée en O(1) correspond au recalcul complet. */
    @Test
    void variationRangsEgaleRecalculComplet() {
        Random hasard = new Random(7);
        Affectation affectation = Affectation.naive(Exemples.aleatoire(25, 0.2, hasard));
        for (int essai = 0; essai < 2000; essai++) {
            int p = hasard.nextInt(25);
            int q = hasard.nextInt(25);
            long avant = affectation.sommeRangs();
            int variation = affectation.variationRangsEchange(p, q);
            affectation.echanger(p, q);
            assertEquals(affectation.sommeRangs() - avant, variation);
        }
    }

    /** La variation calculée localement correspond toujours au recalcul complet. */
    @Test
    void variationCoutEgaleRecalculComplet() {
        Random hasard = new Random(42);
        Affectation affectation = Affectation.naive(Exemples.aleatoire(30, 0.2, hasard));
        for (int essai = 0; essai < 2000; essai++) {
            int p = hasard.nextInt(30);
            int q = hasard.nextInt(30);
            int avant = affectation.cout();
            int variation = affectation.variationCoutEchange(p, q);
            affectation.echanger(p, q);
            assertEquals(affectation.cout() - avant, variation);
        }
    }
}
