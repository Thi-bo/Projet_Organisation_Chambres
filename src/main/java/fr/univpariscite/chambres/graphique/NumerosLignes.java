package fr.univpariscite.chambres.graphique;

import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import javax.swing.JComponent;
import javax.swing.JTextArea;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Colonne des numéros de ligne affichée à gauche de l'éditeur de description,
 * pour retrouver facilement la ligne citée dans un message d'erreur.
 */
public class NumerosLignes extends JComponent {

    /** Identifiant de sérialisation (exigé pour les composants Swing). */
    private static final long serialVersionUID = 1L;
    /** Marge horizontale autour des numéros, en pixels. */
    private static final int MARGE = 10;

    /** Zone de texte dont on numérote les lignes. */
    private final JTextArea editeur;

    /**
     * @param editeur zone de texte dont on numérote les lignes
     */
    public NumerosLignes(JTextArea editeur) {
        this.editeur = editeur;
        setFont(editeur.getFont().deriveFont(Font.PLAIN));
        setForeground(Theme.TEXTE_DOUX);
        setBackground(Theme.FOND);
        setOpaque(true);
        editeur.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                actualiser();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                actualiser();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                actualiser();
            }
        });
    }

    /**
     * Recalcule la largeur de la colonne et la redessine après une modification du texte.
     */
    private void actualiser() {
        revalidate();
        repaint();
    }

    /**
     * @return une largeur suffisante pour le plus grand numéro, et la hauteur de l'éditeur
     */
    @Override
    public Dimension getPreferredSize() {
        int chiffres = String.valueOf(Math.max(1, editeur.getLineCount())).length();
        int largeur = getFontMetrics(getFont()).charWidth('0') * Math.max(2, chiffres) + 2 * MARGE;
        return new Dimension(largeur, editeur.getPreferredSize().height);
    }

    /**
     * Dessine les numéros des lignes visibles, alignés à droite.
     *
     * @param g contexte graphique fourni par Swing
     */
    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        Rectangle zone = g2.getClipBounds();
        g2.setColor(getBackground());
        g2.fillRect(zone.x, zone.y, zone.width, zone.height);
        g2.setColor(getForeground());
        g2.setFont(getFont());
        FontMetrics mesures = g2.getFontMetrics();
        Insets marges = editeur.getInsets();
        int hauteurLigne = mesures.getHeight();
        int premiere = Math.max(0, (zone.y - marges.top) / hauteurLigne);
        int derniere = Math.min(editeur.getLineCount(), (zone.y + zone.height - marges.top) / hauteurLigne + 1);
        for (int ligne = premiere; ligne < derniere; ligne++) {
            String numero = String.valueOf(ligne + 1);
            int y = marges.top + ligne * hauteurLigne + mesures.getAscent();
            g2.drawString(numero, getWidth() - MARGE - mesures.stringWidth(numero), y);
        }
        g2.dispose();
    }
}
