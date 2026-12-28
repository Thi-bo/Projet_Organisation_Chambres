package fr.univpariscite.chambres;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import fr.univpariscite.chambres.modele.Groupe;

/**
 * Groupes d'exemple partagés par les tests.
 */
public final class Exemples {

    /** Description textuelle du groupe de la Figure 1 de la partie 1 du sujet. */
    public static final String FIGURE_1 = String.join("\n",
            "personne(A).",
            "personne(B).",
            "personne(C).",
            "personne(D).",
            "chambre(c1).",
            "chambre(c2).",
            "chambre(c3).",
            "chambre(c4).",
            "deteste(A,B).",
            "deteste(B,C).",
            "deteste(B,D).",
            "preferences(A,c1,c2,c3,c4).",
            "preferences(B,c1,c3,c2,c4).",
            "preferences(C,c3,c2,c1,c4).",
            "preferences(D,c1,c4,c2,c3).");

    /**
     * Classe utilitaire : pas d'instance.
     */
    private Exemples() {
    }

    /**
     * @return le groupe de la Figure 1 (personnes A à D, chambres c1 à c4)
     */
    public static Groupe figure1() {
        Groupe groupe = new Groupe(List.of("A", "B", "C", "D"), List.of("c1", "c2", "c3", "c4"));
        groupe.ajouterConflit(0, 1);
        groupe.ajouterConflit(1, 2);
        groupe.ajouterConflit(1, 3);
        groupe.definirPreferences(0, new int[] {0, 1, 2, 3});
        groupe.definirPreferences(1, new int[] {0, 2, 1, 3});
        groupe.definirPreferences(2, new int[] {2, 1, 0, 3});
        groupe.definirPreferences(3, new int[] {0, 3, 1, 2});
        return groupe;
    }

    /**
     * Construit un groupe aléatoire (graphe d'Erdős–Rényi et préférences aléatoires).
     *
     * @param n           nombre de personnes
     * @param probabilite probabilité que deux personnes se détestent
     * @param hasard      générateur aléatoire
     * @return le groupe construit
     */
    public static Groupe aleatoire(int n, double probabilite, Random hasard) {
        List<String> personnes = new ArrayList<>();
        List<String> chambres = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            personnes.add("p" + i);
            chambres.add("c" + i);
        }
        Groupe groupe = new Groupe(personnes, chambres);
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                if (hasard.nextDouble() < probabilite) {
                    groupe.ajouterConflit(i, j);
                }
            }
        }
        for (int p = 0; p < n; p++) {
            int[] ordre = new int[n];
            for (int i = 0; i < n; i++) {
                ordre[i] = i;
            }
            for (int i = n - 1; i > 0; i--) {
                int j = hasard.nextInt(i + 1);
                int temp = ordre[i];
                ordre[i] = ordre[j];
                ordre[j] = temp;
            }
            groupe.definirPreferences(p, ordre);
        }
        return groupe;
    }
}
