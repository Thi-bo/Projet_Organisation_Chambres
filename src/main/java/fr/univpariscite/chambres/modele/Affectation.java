package fr.univpariscite.chambres.modele;

import java.util.ArrayList;
import java.util.List;

/**
 * Affectation d'une chambre à chaque personne d'un {@link Groupe}.
 *
 * <p>Une personne est jalouse si une personne qu'elle n'aime pas occupe une chambre
 * qu'elle préfère à la sienne. Le coût de l'affectation est le nombre de personnes
 * jalouses (chaque personne compte au plus une fois).</p>
 */
public class Affectation {

    /** Groupe auquel s'applique l'affectation. */
    private final Groupe groupe;
    /** {@code chambreDe[p]} : indice de la chambre occupée par la personne p. */
    private final int[] chambreDe;
    /** Tampon de marquage, utilisé pour ne compter qu'une fois chaque personne concernée par un échange. */
    private final int[] marques;
    /** Valeur courante de marquage (incrémentée à chaque calcul de variation). */
    private int marqueCourante;

    /**
     * Crée une affectation à partir d'un tableau de chambres.
     *
     * @param groupe    groupe concerné (préférences complètes)
     * @param chambreDe {@code chambreDe[p]} = indice de la chambre de la personne p ; doit être une permutation
     * @throws IllegalArgumentException si le tableau n'attribue pas une chambre différente à chaque personne
     * @throws IllegalStateException    si des préférences sont manquantes dans le groupe
     */
    public Affectation(Groupe groupe, int[] chambreDe) {
        if (!groupe.estComplet()) {
            throw new IllegalStateException("Toutes les personnes doivent avoir des préférences.");
        }
        int n = groupe.getNombrePersonnes();
        if (chambreDe.length != n) {
            throw new IllegalArgumentException("Il faut une chambre pour chacune des " + n + " personnes.");
        }
        boolean[] prise = new boolean[n];
        for (int chambre : chambreDe) {
            if (chambre < 0 || chambre >= n || prise[chambre]) {
                throw new IllegalArgumentException("Chaque chambre doit être attribuée à exactement une personne.");
            }
            prise[chambre] = true;
        }
        this.groupe = groupe;
        this.chambreDe = chambreDe.clone();
        this.marques = new int[n];
        this.marqueCourante = 0;
    }

    /**
     * Construit la solution naïve : chaque personne, dans l'ordre de déclaration,
     * reçoit sa chambre préférée parmi celles encore libres.
     *
     * @param groupe groupe aux préférences complètes
     * @return l'affectation naïve
     */
    public static Affectation naive(Groupe groupe) {
        if (!groupe.estComplet()) {
            throw new IllegalStateException("Toutes les personnes doivent avoir des préférences.");
        }
        int n = groupe.getNombrePersonnes();
        int[] chambres = new int[n];
        boolean[] occupee = new boolean[n];
        for (int p = 0; p < n; p++) {
            for (int chambre : groupe.getOrdrePreferences(p)) {
                if (!occupee[chambre]) {
                    occupee[chambre] = true;
                    chambres[p] = chambre;
                    break;
                }
            }
        }
        return new Affectation(groupe, chambres);
    }

    /**
     * @return le groupe concerné
     */
    public Groupe getGroupe() {
        return groupe;
    }

    /**
     * @param personne indice d'une personne
     * @return l'indice de la chambre qu'elle occupe
     */
    public int getChambre(int personne) {
        return chambreDe[personne];
    }

    /**
     * @return une copie du tableau personne vers chambre
     */
    public int[] versTableau() {
        return chambreDe.clone();
    }

    /**
     * @return une copie indépendante de cette affectation
     */
    public Affectation copie() {
        return new Affectation(groupe, chambreDe);
    }

    /**
     * Échange les chambres de deux personnes.
     *
     * @param p1 indice de la première personne
     * @param p2 indice de la seconde personne
     */
    public void echanger(int p1, int p2) {
        int temp = chambreDe[p1];
        chambreDe[p1] = chambreDe[p2];
        chambreDe[p2] = temp;
    }

    /**
     * @param personne indice d'une personne
     * @return {@code true} si une personne qu'elle n'aime pas occupe une chambre qu'elle préfère à la sienne
     */
    public boolean estJalouse(int personne) {
        int maChambre = chambreDe[personne];
        for (int k = 0; k < groupe.getNombreVoisins(personne); k++) {
            int voisin = groupe.getVoisin(personne, k);
            if (groupe.prefere(personne, chambreDe[voisin], maChambre)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @param p1 indice d'une personne
     * @param p2 indice d'une autre personne
     * @return {@code true} si p1 n'aime pas p2 et préfère la chambre de p2 à la sienne (p1 est jalouse de p2)
     */
    public boolean estJalouseDe(int p1, int p2) {
        return groupe.enConflit(p1, p2) && groupe.prefere(p1, chambreDe[p2], chambreDe[p1]);
    }

    /**
     * @param personne indice d'une personne
     * @return les noms des personnes dont elle est jalouse
     */
    public List<String> jalouseDe(int personne) {
        List<String> enviees = new ArrayList<>();
        for (int k = 0; k < groupe.getNombreVoisins(personne); k++) {
            int voisin = groupe.getVoisin(personne, k);
            if (estJalouseDe(personne, voisin)) {
                enviees.add(groupe.getNomPersonne(voisin));
            }
        }
        return enviees;
    }

    /**
     * @return le coût de l'affectation, c'est-à-dire le nombre de personnes jalouses
     */
    public int cout() {
        int total = 0;
        for (int p = 0; p < chambreDe.length; p++) {
            if (estJalouse(p)) {
                total++;
            }
        }
        return total;
    }

    /**
     * @return les noms des personnes jalouses, dans l'ordre de déclaration
     */
    public List<String> personnesJalouses() {
        List<String> jalouses = new ArrayList<>();
        for (int p = 0; p < chambreDe.length; p++) {
            if (estJalouse(p)) {
                jalouses.add(groupe.getNomPersonne(p));
            }
        }
        return jalouses;
    }

    /**
     * Mesure secondaire de qualité : plus elle est petite, plus les personnes ont des chambres
     * proches de leurs préférences. Elle sert à départager deux affectations qui ont le même
     * nombre de personnes jalouses.
     *
     * @return la somme, sur toutes les personnes, du rang de leur chambre dans leurs préférences (1 = préférée)
     */
    public long sommeRangs() {
        long total = 0;
        for (int p = 0; p < chambreDe.length; p++) {
            total += groupe.getRang(p, chambreDe[p]);
        }
        return total;
    }

    /**
     * @return le rang moyen des chambres attribuées (1 = chaque personne a sa chambre préférée)
     */
    public double rangMoyen() {
        return (double) sommeRangs() / chambreDe.length;
    }

    /**
     * Calcule en temps constant, sans modifier l'affectation, la variation de {@link #sommeRangs()}
     * qu'entraînerait l'échange des chambres de deux personnes (seuls leurs deux rangs changent).
     *
     * @param p1 indice de la première personne
     * @param p2 indice de la seconde personne
     * @return nouvelle somme moins somme actuelle (négatif si l'échange rapproche les personnes de leurs préférences)
     */
    public int variationRangsEchange(int p1, int p2) {
        int c1 = chambreDe[p1];
        int c2 = chambreDe[p2];
        return groupe.getRang(p1, c2) + groupe.getRang(p2, c1) - groupe.getRang(p1, c1) - groupe.getRang(p2, c2);
    }

    /**
     * Calcule, sans modifier l'affectation, la variation du coût qu'entraînerait l'échange
     * des chambres de deux personnes. Seules p1, p2 et leurs voisins peuvent changer
     * d'état, ce qui rend le calcul bien plus rapide qu'un recalcul complet.
     *
     * @param p1 indice de la première personne
     * @param p2 indice de la seconde personne
     * @return nouveau coût moins coût actuel (négatif si l'échange améliore l'affectation)
     */
    public int variationCoutEchange(int p1, int p2) {
        if (p1 == p2) {
            return 0;
        }
        marqueCourante++;
        int avant = jalousesNonMarquees(p1) + jalousesNonMarquees(p2);
        echanger(p1, p2);
        marqueCourante++;
        int apres = jalousesNonMarquees(p1) + jalousesNonMarquees(p2);
        echanger(p1, p2);
        return apres - avant;
    }

    /**
     * Compte les personnes jalouses parmi une personne et ses voisins, en ignorant
     * celles déjà comptées depuis le dernier changement de marque.
     *
     * @param personne indice de la personne centrale
     * @return le nombre de personnes jalouses nouvellement comptées
     */
    private int jalousesNonMarquees(int personne) {
        int total = compterSiNonMarquee(personne);
        for (int k = 0; k < groupe.getNombreVoisins(personne); k++) {
            total += compterSiNonMarquee(groupe.getVoisin(personne, k));
        }
        return total;
    }

    /**
     * @param personne indice d'une personne
     * @return 1 si elle n'a pas encore été comptée et qu'elle est jalouse, 0 sinon
     */
    private int compterSiNonMarquee(int personne) {
        if (marques[personne] == marqueCourante) {
            return 0;
        }
        marques[personne] = marqueCourante;
        return estJalouse(personne) ? 1 : 0;
    }

    /**
     * @return une ligne « personne:chambre » par personne, dans l'ordre de déclaration
     */
    @Override
    public String toString() {
        StringBuilder texte = new StringBuilder();
        for (int p = 0; p < chambreDe.length; p++) {
            texte.append(groupe.getNomPersonne(p)).append(':')
                    .append(groupe.getNomChambre(chambreDe[p])).append(System.lineSeparator());
        }
        return texte.toString();
    }
}
