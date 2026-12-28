package fr.univpariscite.chambres.modele;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import fr.univpariscite.chambres.Exemples;

/**
 * Tests de la classe {@link Groupe}.
 */
class GroupeTest {

    /** La relation « ne s'aiment pas » est symétrique et alimente les listes de voisins. */
    @Test
    void relationSymetrique() {
        Groupe groupe = Exemples.figure1();
        assertTrue(groupe.enConflit(0, 1));
        assertTrue(groupe.enConflit(1, 0));
        assertFalse(groupe.enConflit(0, 2));
        assertEquals(3, groupe.getNombreVoisins(1));
        assertEquals(1, groupe.getNombreVoisins(0));
        assertEquals(3, groupe.getNombreRelations());
    }

    /** Une relation en double (dans un sens ou dans l'autre) ou réflexive est refusée. */
    @Test
    void relationInvalide() {
        Groupe groupe = Exemples.figure1();
        assertThrows(IllegalArgumentException.class, () -> groupe.ajouterConflit(1, 0));
        assertThrows(IllegalArgumentException.class, () -> groupe.ajouterConflit(2, 2));
        assertThrows(IndexOutOfBoundsException.class, () -> groupe.ajouterConflit(0, 9));
    }

    /** Les préférences doivent couvrir chaque chambre exactement une fois. */
    @Test
    void preferencesInvalides() {
        Groupe groupe = Exemples.figure1();
        assertThrows(IllegalArgumentException.class, () -> groupe.definirPreferences(0, new int[] {0, 1, 2}));
        assertThrows(IllegalArgumentException.class, () -> groupe.definirPreferences(0, new int[] {0, 1, 2, 4}));
        assertThrows(IllegalArgumentException.class, () -> groupe.definirPreferences(0, new int[] {0, 0, 1, 2}));
    }

    /** Lecture de l'ordre de préférence. */
    @Test
    void prefere() {
        Groupe groupe = Exemples.figure1();
        assertTrue(groupe.prefere(1, 2, 1));  // B préfère c3 à c2
        assertFalse(groupe.prefere(3, 2, 3)); // D préfère c4 à c3
    }

    /** Les personnes sans préférences sont signalées. */
    @Test
    void preferencesManquantes() {
        Groupe groupe = Groupe.avecLettres(3);
        groupe.definirPreferences(1, new int[] {0, 1, 2});
        assertEquals(List.of("A", "C"), groupe.personnesSansPreferences());
        assertFalse(groupe.estComplet());
    }

    /** Le mode manuel nomme les personnes A, B... et les chambres 1, 2... */
    @Test
    void groupeAvecLettres() {
        Groupe groupe = Groupe.avecLettres(4);
        assertEquals(3, groupe.indexPersonne("D"));
        assertEquals(-1, groupe.indexPersonne("E"));
        assertEquals(0, groupe.indexChambre("1"));
        assertEquals(-1, groupe.indexChambre("5"));
        assertThrows(IllegalArgumentException.class, () -> Groupe.avecLettres(0));
        assertThrows(IllegalArgumentException.class, () -> Groupe.avecLettres(27));
    }

    /** Un groupe doit avoir autant de chambres que de personnes, sans doublon. */
    @Test
    void constructionInvalide() {
        assertThrows(IllegalArgumentException.class, () -> new Groupe(List.of("A", "B"), List.of("1")));
        assertThrows(IllegalArgumentException.class, () -> new Groupe(List.of("A", "A"), List.of("1", "2")));
        assertThrows(IllegalArgumentException.class, () -> new Groupe(List.of(), List.of()));
    }
}
