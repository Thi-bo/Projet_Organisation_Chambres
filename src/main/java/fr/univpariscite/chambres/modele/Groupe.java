package fr.univpariscite.chambres.modele;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Représente une instance du problème : un groupe de personnes, autant de chambres,
 * le graphe non orienté des relations « ne s'aiment pas » et les préférences
 * (ordre strict) de chaque personne sur les chambres.
 *
 * <p>En interne, personnes et chambres sont désignées par leur indice (de 0 à n-1),
 * dans l'ordre de leur déclaration. Les noms ne servent qu'à l'affichage et à la
 * saisie.</p>
 */
public class Groupe {

    /** Nombre maximal de personnes en mode manuel (une lettre majuscule par personne). */
    public static final int MAX_PERSONNES_LETTRES = 26;

    /** Noms des personnes, dans l'ordre de déclaration. */
    private final List<String> personnes;
    /** Noms des chambres, dans l'ordre de déclaration. */
    private final List<String> chambres;
    /** Associe le nom d'une personne à son indice. */
    private final Map<String, Integer> indexPersonnes;
    /** Associe le nom d'une chambre à son indice. */
    private final Map<String, Integer> indexChambres;
    /** Matrice d'adjacence symétrique : {@code true} si les deux personnes ne s'aiment pas. */
    private final boolean[][] conflits;
    /** Listes d'adjacence : {@code voisins[p]} contient les personnes que p n'aime pas. */
    private final int[][] voisins;
    /** Relations « ne s'aiment pas » dans l'ordre où elles ont été ajoutées (paires d'indices). */
    private final List<int[]> relations;
    /** {@code ordrePreferences[p]} : chambres de p, de la préférée à la moins aimée ({@code null} si absent). */
    private final int[][] ordrePreferences;
    /** {@code rangPreferences[p][c]} : position de la chambre c dans les préférences de p (0 = préférée). */
    private final int[][] rangPreferences;

    /**
     * Crée un groupe sans relation ni préférence.
     *
     * @param nomsPersonnes noms des personnes (non vide, sans doublon)
     * @param nomsChambres  noms des chambres (autant que de personnes, sans doublon)
     * @throws IllegalArgumentException si les listes sont vides, de tailles différentes ou contiennent des doublons
     */
    public Groupe(List<String> nomsPersonnes, List<String> nomsChambres) {
        if (nomsPersonnes.isEmpty()) {
            throw new IllegalArgumentException("Le groupe doit contenir au moins une personne.");
        }
        if (nomsPersonnes.size() != nomsChambres.size()) {
            throw new IllegalArgumentException("Il faut autant de chambres (" + nomsChambres.size()
                    + ") que de personnes (" + nomsPersonnes.size() + ").");
        }
        this.personnes = List.copyOf(nomsPersonnes);
        this.chambres = List.copyOf(nomsChambres);
        this.indexPersonnes = indexer(personnes, "personne");
        this.indexChambres = indexer(chambres, "chambre");
        int n = personnes.size();
        this.conflits = new boolean[n][n];
        this.voisins = new int[n][0];
        this.relations = new ArrayList<>();
        this.ordrePreferences = new int[n][];
        this.rangPreferences = new int[n][];
    }

    /**
     * Crée le groupe utilisé en mode manuel (partie 1) : personnes nommées A, B, C...
     * et chambres numérotées de 1 à n.
     *
     * @param n nombre de personnes et de chambres (entre 1 et 26)
     * @return le groupe créé
     * @throws IllegalArgumentException si n n'est pas entre 1 et 26
     */
    public static Groupe avecLettres(int n) {
        if (n < 1 || n > MAX_PERSONNES_LETTRES) {
            throw new IllegalArgumentException(
                    "Le nombre de personnes doit être compris entre 1 et " + MAX_PERSONNES_LETTRES + ".");
        }
        List<String> noms = new ArrayList<>();
        List<String> numeros = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            noms.add(String.valueOf((char) ('A' + i)));
            numeros.add(String.valueOf(i + 1));
        }
        return new Groupe(noms, numeros);
    }

    /**
     * Construit la table nom vers indice en refusant les doublons.
     *
     * @param noms  noms à indexer
     * @param genre « personne » ou « chambre », pour le message d'erreur
     * @return la table d'index
     */
    private static Map<String, Integer> indexer(List<String> noms, String genre) {
        Map<String, Integer> index = new HashMap<>();
        for (int i = 0; i < noms.size(); i++) {
            if (index.put(noms.get(i), i) != null) {
                throw new IllegalArgumentException("La " + genre + " « " + noms.get(i) + " » est déclarée deux fois.");
            }
        }
        return index;
    }

    /**
     * @return le nombre de personnes (égal au nombre de chambres)
     */
    public int getNombrePersonnes() {
        return personnes.size();
    }

    /**
     * @param personne indice d'une personne
     * @return le nom de cette personne
     */
    public String getNomPersonne(int personne) {
        return personnes.get(personne);
    }

    /**
     * @param chambre indice d'une chambre
     * @return le nom de cette chambre
     */
    public String getNomChambre(int chambre) {
        return chambres.get(chambre);
    }

    /**
     * @return les noms des personnes, dans l'ordre de déclaration (liste non modifiable)
     */
    public List<String> getPersonnes() {
        return personnes;
    }

    /**
     * @return les noms des chambres, dans l'ordre de déclaration (liste non modifiable)
     */
    public List<String> getChambres() {
        return chambres;
    }

    /**
     * @param nom nom d'une personne
     * @return son indice, ou -1 si aucune personne ne porte ce nom
     */
    public int indexPersonne(String nom) {
        return indexPersonnes.getOrDefault(nom, -1);
    }

    /**
     * @param nom nom d'une chambre
     * @return son indice, ou -1 si aucune chambre ne porte ce nom
     */
    public int indexChambre(String nom) {
        return indexChambres.getOrDefault(nom, -1);
    }

    /**
     * Ajoute une relation « ne s'aiment pas » entre deux personnes (relation symétrique).
     *
     * @param p1 indice de la première personne
     * @param p2 indice de la seconde personne
     * @throws IllegalArgumentException si les deux personnes sont identiques ou si la relation existe déjà
     */
    public void ajouterConflit(int p1, int p2) {
        verifierPersonne(p1);
        verifierPersonne(p2);
        if (p1 == p2) {
            throw new IllegalArgumentException("Une personne ne peut pas se détester elle-même.");
        }
        if (conflits[p1][p2]) {
            throw new IllegalArgumentException("La relation entre " + getNomPersonne(p1) + " et "
                    + getNomPersonne(p2) + " est déjà enregistrée.");
        }
        conflits[p1][p2] = true;
        conflits[p2][p1] = true;
        voisins[p1] = ajouterA(voisins[p1], p2);
        voisins[p2] = ajouterA(voisins[p2], p1);
        relations.add(new int[] {p1, p2});
    }

    /**
     * @param tableau tableau d'origine
     * @param valeur  valeur à ajouter à la fin
     * @return un nouveau tableau contenant les éléments d'origine suivis de la valeur
     */
    private static int[] ajouterA(int[] tableau, int valeur) {
        int[] resultat = Arrays.copyOf(tableau, tableau.length + 1);
        resultat[tableau.length] = valeur;
        return resultat;
    }

    /**
     * @param p1 indice d'une personne
     * @param p2 indice d'une autre personne
     * @return {@code true} si ces deux personnes ne s'aiment pas
     */
    public boolean enConflit(int p1, int p2) {
        return conflits[p1][p2];
    }

    /**
     * @param personne indice d'une personne
     * @return le nombre de personnes qu'elle n'aime pas
     */
    public int getNombreVoisins(int personne) {
        return voisins[personne].length;
    }

    /**
     * Accès sans copie aux voisins, utilisé par les algorithmes de résolution.
     *
     * @param personne indice d'une personne
     * @param k        position du voisin (de 0 à {@code getNombreVoisins(personne) - 1})
     * @return l'indice du k-ième voisin de la personne
     */
    public int getVoisin(int personne, int k) {
        return voisins[personne][k];
    }

    /**
     * @return le nombre de relations « ne s'aiment pas »
     */
    public int getNombreRelations() {
        return relations.size();
    }

    /**
     * @return les relations dans leur ordre d'ajout, chacune sous forme d'une paire d'indices (copie)
     */
    public List<int[]> getRelations() {
        List<int[]> copie = new ArrayList<>();
        for (int[] relation : relations) {
            copie.add(relation.clone());
        }
        return Collections.unmodifiableList(copie);
    }

    /**
     * Enregistre (ou remplace) les préférences d'une personne.
     *
     * @param personne indice de la personne
     * @param ordre    indices des chambres, de la préférée à la moins aimée ; chaque chambre exactement une fois
     * @throws IllegalArgumentException si l'ordre ne porte pas sur toutes les chambres, une seule fois chacune
     */
    public void definirPreferences(int personne, int[] ordre) {
        verifierPersonne(personne);
        int n = getNombrePersonnes();
        if (ordre.length != n) {
            throw new IllegalArgumentException("Les préférences doivent porter sur exactement " + n
                    + " chambre(s), et non " + ordre.length + ".");
        }
        int[] rang = new int[n];
        Arrays.fill(rang, -1);
        for (int position = 0; position < n; position++) {
            int chambre = ordre[position];
            if (chambre < 0 || chambre >= n) {
                throw new IllegalArgumentException("Chambre inexistante dans les préférences.");
            }
            if (rang[chambre] != -1) {
                throw new IllegalArgumentException(
                        "La chambre " + getNomChambre(chambre) + " apparaît plusieurs fois dans les préférences.");
            }
            rang[chambre] = position;
        }
        ordrePreferences[personne] = ordre.clone();
        rangPreferences[personne] = rang;
    }

    /**
     * @param personne indice d'une personne
     * @return {@code true} si ses préférences ont été définies
     */
    public boolean aDesPreferences(int personne) {
        return ordrePreferences[personne] != null;
    }

    /**
     * @param personne indice d'une personne ayant des préférences
     * @return ses chambres, de la préférée à la moins aimée (copie)
     */
    public int[] getOrdrePreferences(int personne) {
        return ordrePreferences[personne].clone();
    }

    /**
     * @param personne indice d'une personne ayant des préférences
     * @param chambreA indice d'une chambre
     * @param chambreB indice d'une autre chambre
     * @return {@code true} si la personne préfère strictement la chambre A à la chambre B
     */
    public boolean prefere(int personne, int chambreA, int chambreB) {
        int[] rang = rangPreferences[personne];
        return rang[chambreA] < rang[chambreB];
    }

    /**
     * @param personne indice d'une personne ayant des préférences
     * @param chambre  indice d'une chambre
     * @return la position de la chambre dans les préférences de la personne (1 = chambre préférée)
     */
    public int getRang(int personne, int chambre) {
        return rangPreferences[personne][chambre] + 1;
    }

    /**
     * @return les noms des personnes dont les préférences n'ont pas été définies
     */
    public List<String> personnesSansPreferences() {
        List<String> manquantes = new ArrayList<>();
        for (int p = 0; p < getNombrePersonnes(); p++) {
            if (!aDesPreferences(p)) {
                manquantes.add(getNomPersonne(p));
            }
        }
        return manquantes;
    }

    /**
     * @return {@code true} si toutes les personnes ont des préférences
     */
    public boolean estComplet() {
        return personnesSansPreferences().isEmpty();
    }

    /**
     * @param personne indice à vérifier
     * @throws IndexOutOfBoundsException si l'indice ne désigne aucune personne
     */
    private void verifierPersonne(int personne) {
        if (personne < 0 || personne >= getNombrePersonnes()) {
            throw new IndexOutOfBoundsException("Personne inexistante : indice " + personne + ".");
        }
    }

    /**
     * @return une description courte du groupe
     */
    @Override
    public String toString() {
        return "Groupe de " + getNombrePersonnes() + " personne(s) et " + getNombreRelations() + " relation(s)";
    }
}
