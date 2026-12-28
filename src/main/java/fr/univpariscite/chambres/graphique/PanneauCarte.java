package fr.univpariscite.chambres.graphique;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Carte blanche aux coins arrondis, avec une ombre légère et un titre facultatif,
 * utilisée pour regrouper visuellement le contenu.
 */
public class PanneauCarte extends JPanel {

    /** Identifiant de sérialisation (exigé pour les composants Swing). */
    private static final long serialVersionUID = 1L;
    /** Rayon des coins arrondis, en pixels. */
    private static final int ARRONDI = 16;
    /** Place réservée à l'ombre, en pixels. */
    private static final int OMBRE = 3;

    /**
     * @param titre   titre affiché en haut de la carte, ou {@code null}
     * @param contenu composant placé au centre de la carte
     */
    public PanneauCarte(String titre, JComponent contenu) {
        super(new BorderLayout(0, 10));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(14, 16, 14 + OMBRE, 16 + OMBRE));
        if (titre != null) {
            JLabel etiquette = new JLabel(titre);
            etiquette.setFont(Theme.police(Font.BOLD, 15f));
            etiquette.setForeground(Theme.TEXTE);
            add(etiquette, BorderLayout.NORTH);
        }
        add(contenu, BorderLayout.CENTER);
    }

    /**
     * Dessine l'ombre puis le fond blanc arrondi de la carte.
     *
     * @param g contexte graphique fourni par Swing
     */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int largeur = getWidth() - OMBRE;
        int hauteur = getHeight() - OMBRE;
        for (int i = OMBRE; i > 0; i--) {
            g2.setColor(Theme.transparence(Theme.TEXTE, 6 * (OMBRE - i + 1)));
            g2.fillRoundRect(i, i, largeur, hauteur, ARRONDI, ARRONDI);
        }
        g2.setColor(Theme.CARTE);
        g2.fillRoundRect(0, 0, largeur, hauteur, ARRONDI, ARRONDI);
        g2.setColor(Theme.BORDURE);
        g2.drawRoundRect(0, 0, largeur - 1, hauteur - 1, ARRONDI, ARRONDI);
        g2.dispose();
    }
}
