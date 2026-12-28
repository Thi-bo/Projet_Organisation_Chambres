package fr.univpariscite.chambres.algorithme;

import java.util.Random;

import fr.univpariscite.chambres.modele.Affectation;
import fr.univpariscite.chambres.modele.Groupe;

/**
 * Algorithme approximatif naïf du sujet (Algorithme 1) : k fois, on choisit au hasard
 * une personne p et un de ses voisins q, et on garde l'échange de leurs chambres
 * s'il diminue le nombre de personnes jalouses.
 */
public class SolveurNaif implements Solveur {

    /** Nombre de tentatives d'échange (k dans le sujet). */
    private final int nombreTentatives;
    /** Générateur aléatoire. */
    private final Random hasard;

    /**
     * @param nombreTentatives nombre de tentatives d'échange (k), positif
     * @param hasard           générateur aléatoire (fixer la graine permet des résultats reproductibles)
     */
    public SolveurNaif(int nombreTentatives, Random hasard) {
        if (nombreTentatives < 0) {
            throw new IllegalArgumentException("Le nombre de tentatives doit être positif.");
        }
        this.nombreTentatives = nombreTentatives;
        this.hasard = hasard;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Affectation resoudre(Affectation depart) {
        Affectation solution = depart.copie();
        Groupe groupe = solution.getGroupe();
        int n = groupe.getNombrePersonnes();
        for (int i = 0; i < nombreTentatives; i++) {
            int p = hasard.nextInt(n);
            int nombreVoisins = groupe.getNombreVoisins(p);
            if (nombreVoisins == 0) {
                continue; // p n'a pas de voisin : la tentative est perdue
            }
            int q = groupe.getVoisin(p, hasard.nextInt(nombreVoisins));
            if (solution.variationCoutEchange(p, q) < 0) {
                solution.echanger(p, q);
            }
        }
        return solution;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getNom() {
        return "algorithme naïf (" + nombreTentatives + " tentatives)";
    }
}
