package fr.univpariscite.chambres;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class GroupeTest {

    private Groupe groupe;

    /** Exemple de la Figure 1 du sujet (n = 4). */
    @BeforeEach
    void creerExempleFigure1() {
        groupe = new Groupe(4);
        groupe.ajouterRelation('B', 'A');
        groupe.ajouterRelation('B', 'C');
        groupe.ajouterRelation('B', 'D');
        groupe.definirPreferences('A', new int[] {1, 2, 3, 4});
        groupe.definirPreferences('B', new int[] {1, 3, 2, 4});
        groupe.definirPreferences('C', new int[] {3, 2, 1, 4});
        groupe.definirPreferences('D', new int[] {1, 4, 2, 3});
    }

    @Test
    void affectationNaiveDeLaFigure1() {
        assertArrayEquals(new int[] {1, 3, 2, 4}, groupe.affectationNaive());
    }

    @Test
    void coutDeLAffectationNaive() {
        int[] affectation = groupe.affectationNaive();
        assertEquals(2, groupe.compterJaloux(affectation));
        assertFalse(groupe.estJaloux(0, affectation)); // A a sa chambre préférée
        assertTrue(groupe.estJaloux(1, affectation));  // B voudrait la chambre 1 de A
        assertTrue(groupe.estJaloux(2, affectation));  // C voudrait la chambre 3 de B
        assertFalse(groupe.estJaloux(3, affectation)); // D préfère 4 à la chambre 3 de B
    }

    @Test
    void echangeAEtBCommeFigure3() {
        int[] affectation = groupe.affectationNaive();
        groupe.echangerChambres(affectation, 'A', 'B');
        assertArrayEquals(new int[] {3, 1, 2, 4}, affectation);
        assertEquals(2, groupe.compterJaloux(affectation));
    }

    @Test
    void sansConflitPersonneNEstJalouse() {
        Groupe g = new Groupe(2);
        g.definirPreferences('A', new int[] {1, 2});
        g.definirPreferences('B', new int[] {1, 2});
        assertEquals(0, g.compterJaloux(g.affectationNaive()));
    }

    @Test
    void relationEstSymetrique() {
        assertTrue(groupe.enConflit(0, 1));
        assertTrue(groupe.enConflit(1, 0));
        assertFalse(groupe.enConflit(0, 2));
    }

    @Test
    void nomsEnMinusculesAcceptes() {
        assertEquals(0, groupe.indexPersonne('a'));
        assertEquals(-1, groupe.indexPersonne('E'));
    }

    @Test
    void tailleDeGroupeInvalide() {
        assertThrows(IllegalArgumentException.class, () -> new Groupe(0));
        assertThrows(IllegalArgumentException.class, () -> new Groupe(27));
    }

    @Test
    void relationInvalide() {
        assertThrows(IllegalArgumentException.class, () -> groupe.ajouterRelation('A', 'A'));
        assertThrows(IllegalArgumentException.class, () -> groupe.ajouterRelation('A', 'Z'));
    }

    @Test
    void preferencesInvalides() {
        assertThrows(IllegalArgumentException.class,
                () -> groupe.definirPreferences('A', new int[] {1, 2, 3}));       // trop courte
        assertThrows(IllegalArgumentException.class,
                () -> groupe.definirPreferences('A', new int[] {1, 2, 3, 5}));    // chambre hors bornes
        assertThrows(IllegalArgumentException.class,
                () -> groupe.definirPreferences('A', new int[] {1, 1, 2, 3}));    // doublon
        assertThrows(IllegalArgumentException.class,
                () -> groupe.definirPreferences('Z', new int[] {1, 2, 3, 4}));    // personne inconnue
    }

    @Test
    void preferencesManquantesDetectees() {
        Groupe g = new Groupe(3);
        g.definirPreferences('B', new int[] {1, 2, 3});
        assertEquals(List.of('A', 'C'), g.personnesAvecPreferencesInvalides());
        assertThrows(IllegalStateException.class, g::affectationNaive);
    }
}
