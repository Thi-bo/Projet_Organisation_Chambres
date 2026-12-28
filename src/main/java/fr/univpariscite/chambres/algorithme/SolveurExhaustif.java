package fr.univpariscite.chambres.algorithme;

import fr.univpariscite.chambres.modele.Affectation;
import fr.univpariscite.chambres.modele.Groupe;

/**
 * Recherche exacte : essaie toutes les affectations possibles (n! permutations) et
 * garde la meilleure. La solution trouvée est donc optimale, mais la méthode n'est
 * utilisable que pour de petits groupes.
 */
public class SolveurExhaustif implements Solveur {

    /** Taille maximale de groupe acceptée (10! = 3 628 800 affectations). */
    public static final int TAILLE_MAX = 10;

    /** Meilleure affectation trouvée pendant la recherche en cours. */
    private Affectation meilleure;
    /** Coût de la meilleure affectation trouvée. */
    private int meilleurCout;

    /**
     * {@inheritDoc}
     *
     * @throws IllegalArgumentException si le groupe dépasse {@link #TAILLE_MAX} personnes
     */
    @Override
    public Affectation resoudre(Affectation depart) {
        int n = depart.getGroupe().getNombrePersonnes();
        if (n > TAILLE_MAX) {
            throw new IllegalArgumentException("La recherche exhaustive est limitée à " + TAILLE_MAX + " personnes.");
        }
        meilleure = depart.copie();
        meilleurCout = meilleure.cout();
        Affectation courante = depart.copie();
        permuter(courante, 0);
        return meilleure;
    }

    /**
     * Énumère récursivement les affectations : les personnes d'indice inférieur à {@code position}
     * sont fixées, la personne {@code position} essaie successivement chaque chambre restante.
     *
     * @param courante affectation en cours de construction (modifiée puis restaurée)
     * @param position indice de la personne dont on choisit la chambre
     */
    private void permuter(Affectation courante, int position) {
        if (meilleurCout == 0) {
            return; // impossible de faire mieux
        }
        Groupe groupe = courante.getGroupe();
        int n = groupe.getNombrePersonnes();
        if (position == n - 1) {
            int cout = courante.cout();
            if (cout < meilleurCout) {
                meilleurCout = cout;
                meilleure = courante.copie();
            }
            return;
        }
        for (int autre = position; autre < n; autre++) {
            courante.echanger(position, autre);
            permuter(courante, position + 1);
            courante.echanger(position, autre);
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getNom() {
        return "recherche exhaustive (solution optimale)";
    }
}
