package fr.univpariscite.chambres.graphique;

import java.awt.Component;
import java.awt.Font;

import javax.swing.BorderFactory;
import javax.swing.JTable;
import javax.swing.table.DefaultTableCellRenderer;

/**
 * Rendu des cases du tableau de l'affectation : lignes des personnes jalouses teintées
 * en rouge clair, colonne « Jalouse de » en rouge, sélection en bleu clair.
 */
public class RenduCelluleAffectation extends DefaultTableCellRenderer {

    /** Identifiant de sérialisation (exigé pour les composants Swing). */
    private static final long serialVersionUID = 1L;
    /** Indice de la colonne « Jalouse de ». */
    private static final int COLONNE_JALOUSIE = 3;

    /** Modèle consulté pour savoir si une ligne correspond à une personne jalouse. */
    private final ModeleTableAffectation modele;

    /**
     * @param modele modèle du tableau
     */
    public RenduCelluleAffectation(ModeleTableAffectation modele) {
        this.modele = modele;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Component getTableCellRendererComponent(JTable table, Object valeur, boolean selectionnee,
            boolean focus, int ligne, int colonne) {
        super.getTableCellRendererComponent(table, valeur, selectionnee, false, ligne, colonne);
        boolean jalouse = modele.estJalouse(table.convertRowIndexToModel(ligne));
        setBorder(BorderFactory.createEmptyBorder(0, 10, 0, 10));
        setFont(Theme.police(colonne == 0 ? Font.BOLD : Font.PLAIN, 13f));
        if (selectionnee) {
            setBackground(Theme.PRIMAIRE_CLAIR);
        } else {
            setBackground(jalouse ? Theme.JALOUSE_CLAIR : Theme.CARTE);
        }
        setForeground(jalouse && colonne == COLONNE_JALOUSIE ? Theme.JALOUSE : Theme.TEXTE);
        return this;
    }
}
