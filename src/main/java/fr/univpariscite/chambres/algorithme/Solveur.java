package fr.univpariscite.chambres.algorithme;

import fr.univpariscite.chambres.modele.Affectation;

/**
 * Algorithme de recherche d'une affectation de coût minimal (le moins de personnes jalouses possible).
 */
public interface Solveur {

    /**
     * Cherche une affectation meilleure (ou au moins aussi bonne) que celle de départ.
     * L'affectation de départ n'est pas modifiée.
     *
     * @param depart affectation à partir de laquelle commencer la recherche
     * @return une nouvelle affectation, de coût inférieur ou égal à celui du départ
     */
    Affectation resoudre(Affectation depart);

    /**
     * @return le nom de l'algorithme, pour l'affichage
     */
    String getNom();
}
