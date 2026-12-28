package fr.univpariscite.chambres.graphique;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.JButton;

/**
 * Bouton au style plat et arrondi, qui change de teinte au survol et au clic.
 */
public class BoutonPlat extends JButton {

    /** Identifiant de sérialisation (exigé pour les composants Swing). */
    private static final long serialVersionUID = 1L;
    /** Rayon des coins arrondis, en pixels. */
    private static final int ARRONDI = 10;

    /**
     * Les deux apparences possibles.
     */
    public enum Variante {
        /** Bouton plein, de la couleur principale : action importante. */
        PRINCIPAL,
        /** Bouton blanc bordé : action courante. */
        SECONDAIRE
    }

    /** Apparence du bouton. */
    private Variante variante;

    /**
     * @param texte    libellé du bouton
     * @param variante apparence du bouton
     */
    public BoutonPlat(String texte, Variante variante) {
        super(texte);
        this.variante = variante;
        setFont(Theme.police(Font.BOLD, 13f));
        setForeground(variante == Variante.PRINCIPAL ? Color.WHITE : Theme.TEXTE);
        setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        setContentAreaFilled(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    /**
     * Change l'apparence du bouton (par exemple quand son action change).
     *
     * @param variante nouvelle apparence
     */
    public void setVariante(Variante variante) {
        this.variante = variante;
        repaint();
    }

    /**
     * Dessine le fond arrondi selon l'état (normal, survol, enfoncé, désactivé), puis le libellé.
     *
     * @param g contexte graphique fourni par Swing
     */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        ButtonModel etat = getModel();
        Color fond;
        Color bord;
        if (!isEnabled()) {
            fond = new Color(236, 238, 242);
            bord = fond;
        } else if (variante == Variante.PRINCIPAL) {
            fond = etat.isPressed() || etat.isRollover() ? Theme.PRIMAIRE_FONCE : Theme.PRIMAIRE;
            bord = fond;
        } else {
            fond = etat.isPressed() ? Theme.PRIMAIRE_CLAIR : etat.isRollover() ? new Color(246, 248, 252) : Color.WHITE;
            bord = etat.isRollover() ? Theme.PRIMAIRE : Theme.BORDURE;
        }
        g2.setColor(fond);
        g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARRONDI, ARRONDI);
        g2.setColor(bord);
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARRONDI, ARRONDI);
        g2.dispose();
        setForeground(!isEnabled() ? Theme.TEXTE_DOUX
                : variante == Variante.PRINCIPAL ? Color.WHITE : Theme.TEXTE);
        super.paintComponent(g);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Insets getInsets() {
        return new Insets(8, 16, 8, 16);
    }
}
