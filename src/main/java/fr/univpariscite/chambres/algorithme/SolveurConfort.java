package fr.univpariscite.chambres.algorithme;

import java.util.Random;

import fr.univpariscite.chambres.modele.Affectation;

/**
 * Seconde étape de la résolution : rapproche les personnes de leurs chambres préférées
 * <b>sans jamais ajouter de personne jalouse</b>.
 *
 * <p>Réduire la jalousie peut obliger à donner à certaines personnes des chambres mal
 * classées dans leurs préférences. Parmi toutes les affectations ayant le même nombre de
 * personnes jalouses, on cherche donc celle dont la somme des rangs (1 = chambre préférée)
 * est la plus petite. L'ordre des critères est strict : d'abord le nombre de personnes
 * jalouses (le coût du sujet), ensuite seulement le confort.</p>
 *
 * <p>Méthode : recuit simulé sur la somme des rangs, où tout échange qui ajouterait une
 * personne jalouse est refusé, suivi d'une descente complète.</p>
 */
public class SolveurConfort implements Solveur {

    /** Température au début de la recherche (en points de rang). */
    private static final double TEMPERATURE_INITIALE = 3.0;
    /** Température à la fin de la recherche. */
    private static final double TEMPERATURE_FINALE = 0.05;
    /** Taille maximale de groupe pour laquelle la descente finale complète est effectuée. */
    private static final int TAILLE_MAX_DESCENTE = 3000;
    /** Le temps écoulé n'est vérifié que toutes les 1024 itérations (masque binaire). */
    private static final int MASQUE_VERIFICATION_TEMPS = 1023;

    /** Nombre maximal d'itérations du recuit. */
    private final int iterations;
    /** Durée maximale du recuit, en millisecondes. */
    private final long dureeMaxMillis;
    /** Générateur aléatoire. */
    private final Random hasard;

    /**
     * @param iterations     nombre maximal d'itérations du recuit (strictement positif)
     * @param dureeMaxMillis durée maximale du recuit, en millisecondes
     * @param hasard         générateur aléatoire (fixer la graine permet des résultats reproductibles)
     */
    public SolveurConfort(int iterations, long dureeMaxMillis, Random hasard) {
        if (iterations <= 0) {
            throw new IllegalArgumentException("Le nombre d'itérations doit être strictement positif.");
        }
        this.iterations = iterations;
        this.dureeMaxMillis = dureeMaxMillis;
        this.hasard = hasard;
    }

    /**
     * {@inheritDoc}
     *
     * <p>Le résultat a au plus autant de personnes jalouses que le départ, et, à nombre égal,
     * une somme des rangs inférieure ou égale.</p>
     */
    @Override
    public Affectation resoudre(Affectation depart) {
        int n = depart.getGroupe().getNombrePersonnes();
        Affectation courante = depart.copie();
        if (n < 2) {
            return courante;
        }
        int jaloux = courante.cout();
        long rangs = courante.sommeRangs();
        Affectation meilleure = courante.copie();
        int meilleursJaloux = jaloux;
        long meilleursRangs = rangs;

        long fin = System.currentTimeMillis() + dureeMaxMillis;
        for (int i = 0; i < iterations; i++) {
            if ((i & MASQUE_VERIFICATION_TEMPS) == 0 && System.currentTimeMillis() > fin) {
                break;
            }
            int p = hasard.nextInt(n);
            int q = hasard.nextInt(n - 1);
            if (q >= p) {
                q++;
            }
            int variationRangs = courante.variationRangsEchange(p, q);
            if (variationRangs > 0 && hasard.nextDouble() >= Math.exp(-variationRangs / temperature(i))) {
                continue; // échange refusé sans avoir à calculer la jalousie (calcul plus coûteux)
            }
            int variationJaloux = courante.variationCoutEchange(p, q);
            if (variationJaloux > 0) {
                continue; // règle absolue : on n'ajoute jamais de personne jalouse
            }
            courante.echanger(p, q);
            jaloux += variationJaloux;
            rangs += variationRangs;
            if (jaloux < meilleursJaloux || (jaloux == meilleursJaloux && rangs < meilleursRangs)) {
                meilleursJaloux = jaloux;
                meilleursRangs = rangs;
                meilleure = courante.copie();
            }
        }
        if (n <= TAILLE_MAX_DESCENTE) {
            descenteComplete(meilleure);
        }
        return meilleure;
    }

    /**
     * Décroissance géométrique de la température au cours de la recherche.
     *
     * @param iteration numéro de l'itération
     * @return la température à cette itération
     */
    private double temperature(int iteration) {
        double avancement = (double) iteration / iterations;
        return TEMPERATURE_INITIALE * Math.pow(TEMPERATURE_FINALE / TEMPERATURE_INITIALE, avancement);
    }

    /**
     * Applique tout échange qui n'ajoute aucune personne jalouse et qui améliore
     * (moins de jaloux, ou autant de jaloux et une plus petite somme des rangs),
     * jusqu'à ce qu'il n'y en ait plus.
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
                    int variationRangs = affectation.variationRangsEchange(p, q);
                    int variationJaloux = affectation.variationCoutEchange(p, q);
                    if (variationJaloux < 0 || (variationJaloux == 0 && variationRangs < 0)) {
                        affectation.echanger(p, q);
                        amelioration = true;
                    }
                }
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getNom() {
        return "amélioration du confort";
    }
}
