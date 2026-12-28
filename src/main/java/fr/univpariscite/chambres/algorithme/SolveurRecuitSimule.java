package fr.univpariscite.chambres.algorithme;

import java.util.Random;

import fr.univpariscite.chambres.modele.Affectation;
import fr.univpariscite.chambres.modele.Groupe;

/**
 * Amélioration de l'algorithme naïf par recuit simulé, suivi d'une descente complète.
 *
 * <p>Différences avec l'algorithme naïf :</p>
 * <ul>
 *   <li>la personne p est tirée parmi celles qui ont au moins un voisin (les autres ne
 *       peuvent jamais être jalouses), et q est soit un voisin de p, soit n'importe quelle
 *       autre personne : on peut ainsi récupérer la chambre de quelqu'un qui n'est pas un voisin ;</li>
 *   <li>un échange qui ne change pas le coût est toujours accepté, et un échange qui
 *       l'augmente de d est accepté avec la probabilité exp(-d / T). La « température » T
 *       diminue au fil des itérations : on explore beaucoup au début, puis on se stabilise.
 *       Cela évite de rester bloqué dans un minimum local ;</li>
 *   <li>le coût d'un échange est calculé localement (seuls p, q et leurs voisins sont
 *       réévalués), ce qui permet des centaines de milliers d'essais par seconde ;</li>
 *   <li>plusieurs cycles de refroidissement sont enchaînés, chacun repartant de la
 *       meilleure solution connue, jusqu'à épuisement du temps alloué ou coût nul ;</li>
 *   <li>une descente finale essaie tous les échanges de deux personnes et applique ceux
 *       qui améliorent, jusqu'à ce qu'aucun n'améliore plus.</li>
 * </ul>
 */
public class SolveurRecuitSimule implements Solveur {

    /** Température au début de chaque cycle de refroidissement. */
    private static final double TEMPERATURE_INITIALE = 1.5;
    /** Température à la fin de chaque cycle de refroidissement. */
    private static final double TEMPERATURE_FINALE = 0.05;
    /** Taille maximale de groupe pour laquelle la descente finale complète est effectuée. */
    private static final int TAILLE_MAX_DESCENTE = 3000;
    /** Le temps écoulé n'est vérifié que toutes les 1024 itérations (masque binaire). */
    private static final int MASQUE_VERIFICATION_TEMPS = 1023;

    /** Nombre d'itérations d'un cycle de refroidissement. */
    private final int iterationsParCycle;
    /** Durée maximale de la recherche, en millisecondes. */
    private final long dureeMaxMillis;
    /** Générateur aléatoire. */
    private final Random hasard;

    /**
     * @param iterationsParCycle nombre d'itérations d'un cycle de refroidissement (strictement positif)
     * @param dureeMaxMillis     durée maximale de la recherche, en millisecondes (au moins un cycle est effectué)
     * @param hasard             générateur aléatoire (fixer la graine permet des résultats reproductibles)
     */
    public SolveurRecuitSimule(int iterationsParCycle, long dureeMaxMillis, Random hasard) {
        if (iterationsParCycle <= 0) {
            throw new IllegalArgumentException("Le nombre d'itérations doit être strictement positif.");
        }
        this.iterationsParCycle = iterationsParCycle;
        this.dureeMaxMillis = dureeMaxMillis;
        this.hasard = hasard;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Affectation resoudre(Affectation depart) {
        Groupe groupe = depart.getGroupe();
        int[] candidats = personnesAvecVoisins(groupe);
        Affectation meilleure = depart.copie();
        int meilleurCout = meilleure.cout();
        if (candidats.length == 0 || groupe.getNombrePersonnes() < 2) {
            return meilleure; // personne ne peut être jaloux
        }
        long fin = System.currentTimeMillis() + dureeMaxMillis;
        boolean tempsEcoule = false;
        while (meilleurCout > 0 && !tempsEcoule) {
            Affectation courante = meilleure.copie();
            int coutCourant = meilleurCout;
            for (int i = 0; i < iterationsParCycle && meilleurCout > 0; i++) {
                if ((i & MASQUE_VERIFICATION_TEMPS) == 0 && System.currentTimeMillis() > fin) {
                    tempsEcoule = true;
                    break;
                }
                double temperature = temperature(i);
                int p = candidats[hasard.nextInt(candidats.length)];
                int q = choisirPartenaire(groupe, p);
                int variation = courante.variationCoutEchange(p, q);
                if (variation <= 0 || hasard.nextDouble() < Math.exp(-variation / temperature)) {
                    courante.echanger(p, q);
                    coutCourant += variation;
                    if (coutCourant < meilleurCout) {
                        meilleurCout = coutCourant;
                        meilleure = courante.copie();
                    }
                }
            }
        }
        if (groupe.getNombrePersonnes() <= TAILLE_MAX_DESCENTE) {
            descenteComplete(meilleure);
        }
        return meilleure;
    }

    /**
     * Décroissance géométrique de la température au cours d'un cycle.
     *
     * @param iteration numéro de l'itération dans le cycle
     * @return la température à cette itération
     */
    private double temperature(int iteration) {
        double avancement = (double) iteration / iterationsParCycle;
        return TEMPERATURE_INITIALE * Math.pow(TEMPERATURE_FINALE / TEMPERATURE_INITIALE, avancement);
    }

    /**
     * Choisit la personne avec qui p va tenter d'échanger : un de ses voisins une fois
     * sur deux, sinon n'importe quelle autre personne.
     *
     * @param groupe groupe concerné
     * @param p      indice de la première personne (elle a au moins un voisin)
     * @return l'indice d'une autre personne
     */
    private int choisirPartenaire(Groupe groupe, int p) {
        if (hasard.nextBoolean()) {
            return groupe.getVoisin(p, hasard.nextInt(groupe.getNombreVoisins(p)));
        }
        int q = hasard.nextInt(groupe.getNombrePersonnes() - 1);
        return q >= p ? q + 1 : q;
    }

    /**
     * Applique des échanges améliorants entre deux personnes quelconques jusqu'à ce
     * qu'aucun échange n'améliore plus le coût (minimum local).
     *
     * @param affectation affectation à améliorer (modifiée)
     */
    private static void descenteComplete(Affectation affectation) {
        int n = affectation.getGroupe().getNombrePersonnes();
        boolean amelioration = true;
        while (amelioration) {
            amelioration = false;
            for (int p = 0; p < n; p++) {
                for (int q = p + 1; q < n; q++) {
                    if (affectation.variationCoutEchange(p, q) < 0) {
                        affectation.echanger(p, q);
                        amelioration = true;
                    }
                }
            }
        }
    }

    /**
     * @param groupe groupe concerné
     * @return les indices des personnes ayant au moins un voisin
     */
    private static int[] personnesAvecVoisins(Groupe groupe) {
        int n = groupe.getNombrePersonnes();
        int compte = 0;
        int[] resultat = new int[n];
        for (int p = 0; p < n; p++) {
            if (groupe.getNombreVoisins(p) > 0) {
                resultat[compte++] = p;
            }
        }
        int[] candidats = new int[compte];
        System.arraycopy(resultat, 0, candidats, 0, compte);
        return candidats;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getNom() {
        return "recuit simulé";
    }
}
