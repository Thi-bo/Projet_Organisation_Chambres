package fr.univpariscite.chambres.graphique;

import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;

import javax.swing.JPanel;

/**
 * Panneau au fond en dégradé horizontal, utilisé pour le bandeau d'en-tête.
 */
public class PanneauDegrade extends JPanel {

    /** Identifiant de sérialisation (exigé pour les composants Swing). */
    private static final long serialVersionUID = 1L;

    /**
     * @param disposition gestionnaire de placement des composants du bandeau
     */
    public PanneauDegrade(LayoutManager disposition) {
        super(disposition);
        setOpaque(false);
    }

    /**
     * Dessine le dégradé du bandeau.
     *
     * @param g contexte graphique fourni par Swing
     */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setPaint(new GradientPaint(0, 0, Theme.BANDEAU_HAUT, getWidth(), 0, Theme.BANDEAU_BAS));
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
    }
}
