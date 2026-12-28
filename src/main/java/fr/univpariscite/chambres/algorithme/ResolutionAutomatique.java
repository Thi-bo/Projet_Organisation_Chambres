package fr.univpariscite.chambres.algorithme;

import java.util.Random;

import fr.univpariscite.chambres.modele.Affectation;

/**
 * Algorithme utilisé par l'option « résolution automatique », en deux étapes :
 * <ol>
 *   <li>réduire au maximum le nombre de personnes jalouses : recherche exhaustive
 *       (solution optimale garantie) pour les petits groupes, recuit simulé sinon ;</li>
 *   <li>sans ajouter aucune personne jalouse, rapprocher chacun de ses chambres
 *       préférées ({@link SolveurConfort}).</li>
 * </ol>
 */
public class ResolutionAutomatique implements Solveur {

    /** Taille de groupe jusqu'à laquelle la recherche exhaustive est utilisée. */
    public static final int SEUIL_EXHAUSTIF = 9;
    /** Nombre d'itérations d'un cycle du recuit simulé. */
    private static final int ITERATIONS_PAR_CYCLE = 200_000;
    /** Durée maximale du recuit simulé, en millisecondes. */
    private static final long DUREE_MAX_MILLIS = 2_000;
    /** Nombre maximal d'itérations de l'étape de confort. */
    private static final int ITERATIONS_CONFORT = 400_000;
    /** Durée maximale de l'étape de confort, en millisecondes. */
    private static final long DUREE_CONFORT_MILLIS = 1_000;
    /** Nombre maximal de tentatives complètes (recherche puis confort) pour un grand groupe. */
    private static final int TENTATIVES_MAX = 12;
    /** Au-delà de cette durée, en millisecondes, on ne lance plus de nouvelle tentative. */
    private static final long DUREE_TENTATIVES_MILLIS = 1_500;

    /** Algorithme exact pour les petits groupes. */
    private final Solveur exact;
    /** Algorithme approché pour les grands groupes. */
    private final Solveur approche;
    /** Seconde étape : amélioration du confort sans ajouter de jalousie. */
    private final Solveur confort;
    /** Algorithme employé lors du dernier appel à {@link #resoudre(Affectation)}. */
    private Solveur dernierUtilise;

    /**
     * Crée la résolution automatique avec les réglages par défaut.
     */
    public ResolutionAutomatique() {
        this(new SolveurExhaustif(),
                new SolveurRecuitSimule(ITERATIONS_PAR_CYCLE, DUREE_MAX_MILLIS, new Random()),
                new SolveurConfort(ITERATIONS_CONFORT, DUREE_CONFORT_MILLIS, new Random()));
    }

    /**
     * @param exact    algorithme utilisé jusqu'à {@link #SEUIL_EXHAUSTIF} personnes
     * @param approche algorithme utilisé au-delà
     * @param confort  seconde étape, appliquée au résultat (elle ne doit jamais ajouter de personne jalouse)
     */
    public ResolutionAutomatique(Solveur exact, Solveur approche, Solveur confort) {
        this.exact = exact;
        this.approche = approche;
        this.confort = confort;
        this.dernierUtilise = approche;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Pour un grand groupe, le résultat dépend du hasard : l'étape de confort, qui n'a pas le
     * droit d'ajouter de personne jalouse, peut rester bloquée selon le point d'arrivée de la
     * première étape. On fait donc plusieurs tentatives complètes (au plus {@link #TENTATIVES_MAX},
     * tant que {@link #DUREE_TENTATIVES_MILLIS} ms ne sont pas écoulées) et on garde la meilleure.</p>
     *
     * <p>Le résultat n'est jamais moins bon que le départ : moins de personnes jalouses,
     * ou autant avec une somme des rangs inférieure ou égale.</p>
     */
    @Override
    public Affectation resoudre(Affectation depart) {
        boolean petitGroupe = depart.getGroupe().getNombrePersonnes() <= SEUIL_EXHAUSTIF;
        dernierUtilise = petitGroupe ? exact : approche;
        long fin = System.currentTimeMillis() + DUREE_TENTATIVES_MILLIS;
        Affectation meilleure = depart.copie();
        int tentatives = 0;
        do {
            Affectation resultat = confort.resoudre(dernierUtilise.resoudre(depart));
            if (estMeilleureOuEgale(resultat, meilleure)) {
                meilleure = resultat;
            }
            tentatives++;
        } while (!petitGroupe && tentatives < TENTATIVES_MAX && System.currentTimeMillis() < fin);
        return meilleure;
    }

    /**
     * Compare deux affectations : d'abord le nombre de personnes jalouses, puis la somme des rangs.
     *
     * @param a une affectation
     * @param b une autre affectation du même groupe
     * @return {@code true} si a est au moins aussi bonne que b
     */
    static boolean estMeilleureOuEgale(Affectation a, Affectation b) {
        int coutA = a.cout();
        int coutB = b.cout();
        return coutA < coutB || (coutA == coutB && a.sommeRangs() <= b.sommeRangs());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getNom() {
        return dernierUtilise.getNom() + " + " + confort.getNom();
    }
}
