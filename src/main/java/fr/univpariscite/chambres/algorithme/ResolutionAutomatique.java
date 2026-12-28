package fr.univpariscite.chambres.algorithme;

import java.util.Random;

import fr.univpariscite.chambres.modele.Affectation;

/**
 * Algorithme utilisé par l'option « résolution automatique » : recherche exhaustive
 * (solution optimale garantie) pour les petits groupes, recuit simulé sinon.
 */
public class ResolutionAutomatique implements Solveur {

    /** Taille de groupe jusqu'à laquelle la recherche exhaustive est utilisée. */
    public static final int SEUIL_EXHAUSTIF = 9;
    /** Nombre d'itérations d'un cycle du recuit simulé. */
    private static final int ITERATIONS_PAR_CYCLE = 200_000;
    /** Durée maximale du recuit simulé, en millisecondes. */
    private static final long DUREE_MAX_MILLIS = 2_000;

    /** Algorithme exact pour les petits groupes. */
    private final Solveur exact;
    /** Algorithme approché pour les grands groupes. */
    private final Solveur approche;
    /** Algorithme employé lors du dernier appel à {@link #resoudre(Affectation)}. */
    private Solveur dernierUtilise;

    /**
     * Crée la résolution automatique avec les réglages par défaut.
     */
    public ResolutionAutomatique() {
        this(new SolveurExhaustif(), new SolveurRecuitSimule(ITERATIONS_PAR_CYCLE, DUREE_MAX_MILLIS, new Random()));
    }

    /**
     * @param exact    algorithme utilisé jusqu'à {@link #SEUIL_EXHAUSTIF} personnes
     * @param approche algorithme utilisé au-delà
     */
    public ResolutionAutomatique(Solveur exact, Solveur approche) {
        this.exact = exact;
        this.approche = approche;
        this.dernierUtilise = approche;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Affectation resoudre(Affectation depart) {
        boolean petitGroupe = depart.getGroupe().getNombrePersonnes() <= SEUIL_EXHAUSTIF;
        dernierUtilise = petitGroupe ? exact : approche;
        Affectation resultat = dernierUtilise.resoudre(depart);
        return resultat.cout() <= depart.cout() ? resultat : depart.copie();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getNom() {
        return dernierUtilise.getNom();
    }
}
