package fr.univpariscite.chambres;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Représente un groupe de voyageurs, le graphe « ne s'aiment pas » et les préférences de chambres.
 */
public class Groupe {

    private final int nombrePersonnes;
    private final char[] noms;
    /** Matrice symétrique : true si les deux personnes ne s'aiment pas. */
    private final boolean[][] conflits;
    /**
     * Pour chaque personne, rang de préférence par numéro de chambre (1..n).
     * {@code null} si les préférences ne sont pas encore définies.
     */
    private final int[][] rangChambreParPersonne;
    /** Chambres préférées de la plus à la moins désirée (rempli quand les préférences sont définies). */
    private final int[][] ordreChambresParPersonne;

    /**
     * @param nombrePersonnes nombre de personnes et de chambres (1 à 26)
     */
    public Groupe(int nombrePersonnes) {
        if (nombrePersonnes < 1 || nombrePersonnes > 26) {
            throw new IllegalArgumentException("Le nombre de personnes doit être entre 1 et 26.");
        }
        this.nombrePersonnes = nombrePersonnes;
        this.noms = new char[nombrePersonnes];
        for (int i = 0; i < nombrePersonnes; i++) {
            noms[i] = (char) ('A' + i);
        }
        this.conflits = new boolean[nombrePersonnes][nombrePersonnes];
        this.rangChambreParPersonne = new int[nombrePersonnes][];
        this.ordreChambresParPersonne = new int[nombrePersonnes][];
    }

    public int getNombrePersonnes() {
        return nombrePersonnes;
    }

    public char nomPersonne(int index) {
        return noms[index];
    }

    /**
     * @return l'index de la personne, ou -1 si le nom est invalide
     */
    public int indexPersonne(char nom) {
        char maj = Character.toUpperCase(nom);
        if (maj < 'A' || maj > 'A' + nombrePersonnes - 1) {
            return -1;
        }
        return maj - 'A';
    }

    public boolean personneExiste(char nom) {
        return indexPersonne(nom) >= 0;
    }

    /**
     * Ajoute une arête « ne s'aiment pas » (relation symétrique).
     */
    public void ajouterRelation(char personne1, char personne2) {
        int i = indexPersonne(personne1);
        int j = indexPersonne(personne2);
        if (i < 0 || j < 0) {
            throw new IllegalArgumentException("Une ou les deux personnes n'existent pas dans le groupe.");
        }
        if (i == j) {
            throw new IllegalArgumentException("Une personne ne peut pas être en conflit avec elle-même.");
        }
        conflits[i][j] = true;
        conflits[j][i] = true;
    }

    /**
     * Enregistre la liste ordonnée des chambres préférées (numéros de 1 à n, tous distincts).
     *
     * @param ordreChambres chambre la plus préférée en premier
     */
    public void definirPreferences(char personne, int[] ordreChambres) {
        int index = indexPersonne(personne);
        if (index < 0) {
            throw new IllegalArgumentException("La personne " + personne + " n'existe pas dans le groupe.");
        }
        if (ordreChambres.length != nombrePersonnes) {
            throw new IllegalArgumentException(
                    "Les préférences doivent porter sur exactement " + nombrePersonnes + " chambres.");
        }

        Set<Integer> chambresVues = new HashSet<>();
        for (int chambre : ordreChambres) {
            if (chambre < 1 || chambre > nombrePersonnes) {
                throw new IllegalArgumentException(
                        "Numéro de chambre invalide : " + chambre + " (attendu entre 1 et " + nombrePersonnes + ").");
            }
            if (!chambresVues.add(chambre)) {
                throw new IllegalArgumentException("Chaque chambre ne doit apparaître qu'une seule fois dans les préférences.");
            }
        }

        int[] rang = new int[nombrePersonnes + 1];
        for (int rangPref = 0; rangPref < ordreChambres.length; rangPref++) {
            rang[ordreChambres[rangPref]] = rangPref;
        }
        rangChambreParPersonne[index] = rang;
        ordreChambresParPersonne[index] = ordreChambres.clone();
    }

    /**
     * @return noms des personnes dont les préférences sont absentes ou incomplètes
     */
    public List<Character> personnesAvecPreferencesInvalides() {
        List<Character> problemes = new ArrayList<>();
        for (int i = 0; i < nombrePersonnes; i++) {
            if (rangChambreParPersonne[i] == null) {
                problemes.add(noms[i]);
            }
        }
        return problemes;
    }

    public boolean preferencesCompletes() {
        return personnesAvecPreferencesInvalides().isEmpty();
    }

    /**
     * La personne {@code index} préfère-t-elle la chambre {@code chambreA} à {@code chambreB} ?
     */
    public boolean prefere(int indexPersonne, int chambreA, int chambreB) {
        int[] rang = rangChambreParPersonne[indexPersonne];
        return rang[chambreA] < rang[chambreB];
    }

    public boolean enConflit(int index1, int index2) {
        return conflits[index1][index2];
    }

    /**
     * Affectation naïve : pour chaque personne (ordre alphabétique), première chambre préférée encore libre.
     *
     * @return tableau {@code chambreParPersonne[i]} = numéro de chambre de la personne i
     */
    public int[] affectationNaive() {
        if (!preferencesCompletes()) {
            throw new IllegalStateException("Les préférences de toutes les personnes doivent être définies.");
        }
        int[] chambreParPersonne = new int[nombrePersonnes];
        boolean[] chambreOccupee = new boolean[nombrePersonnes + 1];

        for (int i = 0; i < nombrePersonnes; i++) {
            int[] ordre = ordreChambresParPersonne[i];
            int attribuee = -1;
            for (int chambre : ordre) {
                if (!chambreOccupee[chambre]) {
                    attribuee = chambre;
                    chambreOccupee[chambre] = true;
                    break;
                }
            }
            chambreParPersonne[i] = attribuee;
        }
        return chambreParPersonne;
    }

    /**
     * @param chambreParPersonne affectation courante
     * @return nombre de personnes jalouses (chaque personne compte au plus une fois)
     */
    public int compterJaloux(int[] chambreParPersonne) {
        int total = 0;
        for (int i = 0; i < nombrePersonnes; i++) {
            if (estJaloux(i, chambreParPersonne)) {
                total++;
            }
        }
        return total;
    }

    /**
     * Une personne est jalouse si un adversaire occupe une chambre qu'elle préférerait à la sienne.
     */
    public boolean estJaloux(int indexPersonne, int[] chambreParPersonne) {
        int maChambre = chambreParPersonne[indexPersonne];
        for (int j = 0; j < nombrePersonnes; j++) {
            if (j == indexPersonne || !enConflit(indexPersonne, j)) {
                continue;
            }
            int chambreAdversaire = chambreParPersonne[j];
            if (prefere(indexPersonne, chambreAdversaire, maChambre)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Échange les chambres de deux personnes dans l'affectation.
     */
    public void echangerChambres(int[] chambreParPersonne, char personne1, char personne2) {
        int i = indexPersonne(personne1);
        int j = indexPersonne(personne2);
        if (i < 0 || j < 0) {
            throw new IllegalArgumentException("Une ou les deux personnes n'existent pas dans le groupe.");
        }
        int temp = chambreParPersonne[i];
        chambreParPersonne[i] = chambreParPersonne[j];
        chambreParPersonne[j] = temp;
    }

    @Override
    public String toString() {
        return "Groupe{n=" + nombrePersonnes + ", personnes=" + Arrays.toString(noms) + "}";
    }
}
