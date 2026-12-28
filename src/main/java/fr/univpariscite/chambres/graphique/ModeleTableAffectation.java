package fr.univpariscite.chambres.graphique;

import java.util.List;

import javax.swing.table.AbstractTableModel;

import fr.univpariscite.chambres.modele.Affectation;
import fr.univpariscite.chambres.modele.Groupe;

/**
 * Modèle du tableau de l'affectation : une ligne par personne, avec sa chambre,
 * le rang de cette chambre dans ses préférences et les personnes dont elle est jalouse.
 */
public class ModeleTableAffectation extends AbstractTableModel {

    /** Identifiant de sérialisation (exigé pour les modèles Swing). */
    private static final long serialVersionUID = 1L;

    /** Titres des colonnes. */
    private static final String[] COLONNES = {"Personne", "Chambre", "Choix n°", "Jalouse de"};

    /** Affectation affichée ({@code null} si aucun groupe n'est chargé). */
    private transient Affectation affectation;

    /**
     * Change l'affectation affichée et rafraîchit le tableau.
     *
     * @param affectation nouvelle affectation ({@code null} pour vider le tableau)
     */
    public void setAffectation(Affectation affectation) {
        this.affectation = affectation;
        fireTableDataChanged();
    }

    /**
     * @param ligne indice de ligne dans le modèle (= indice de la personne)
     * @return {@code true} si la personne de cette ligne est jalouse
     */
    public boolean estJalouse(int ligne) {
        return affectation != null && affectation.estJalouse(ligne);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getRowCount() {
        return affectation == null ? 0 : affectation.getGroupe().getNombrePersonnes();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getColumnCount() {
        return COLONNES.length;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getColumnName(int colonne) {
        return COLONNES[colonne];
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Object getValueAt(int ligne, int colonne) {
        Groupe groupe = affectation.getGroupe();
        int chambre = affectation.getChambre(ligne);
        switch (colonne) {
            case 0:
                return groupe.getNomPersonne(ligne);
            case 1:
                return groupe.getNomChambre(chambre);
            case 2:
                return groupe.getRang(ligne, chambre) + " / " + groupe.getNombrePersonnes();
            default:
                List<String> enviees = affectation.jalouseDe(ligne);
                return enviees.isEmpty() ? "—" : String.join(", ", enviees);
        }
    }
}
