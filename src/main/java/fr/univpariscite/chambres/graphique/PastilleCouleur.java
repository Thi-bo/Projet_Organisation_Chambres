package fr.univpariscite.chambres.graphique;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

import javax.swing.Icon;

/**
 * Petite icône pour la légende du graphe : un disque coloré ou un trait coloré.
 */
public class PastilleCouleur implements Icon {

    /** Taille de l'icône, en pixels. */
    private static final int TAILLE = 14;

    /** Couleur de la pastille. */
    private final Color couleur;
    /** {@code true} pour un trait (relation), {@code false} pour un disque (personne). */
    private final boolean trait;

    /**
     * @param couleur couleur de la pastille
     * @param trait   {@code true} pour dessiner un trait, {@code false} pour un disque
     */
    public PastilleCouleur(Color couleur, boolean trait) {
        this.couleur = couleur;
        this.trait = trait;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void paintIcon(Component composant, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(couleur);
        if (trait) {
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.drawLine(x + 1, y + TAILLE / 2, x + TAILLE - 1, y + TAILLE / 2);
        } else {
            g2.fillOval(x + 1, y + 1, TAILLE - 2, TAILLE - 2);
        }
        g2.dispose();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getIconWidth() {
        return TAILLE;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getIconHeight() {
        return TAILLE;
    }
}
