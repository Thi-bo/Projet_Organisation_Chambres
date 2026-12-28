package fr.univpariscite.chambres.graphique;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JPanel;

import fr.univpariscite.chambres.modele.Affectation;
import fr.univpariscite.chambres.modele.Groupe;

/**
 * Dessine le graphe des relations « ne s'aiment pas » : chaque personne est un disque
 * (rouge si elle est jalouse, vert sinon) accompagné d'une étiquette « nom · chambre ».
 * Chaque relation est un trait gris ; quand une personne est jalouse d'une autre,
 * le trait devient une flèche rouge qui pointe vers la personne enviée.
 *
 * <p>Un clic sur une personne la sélectionne ; un clic sur une seconde personne
 * demande l'échange de leurs chambres.</p>
 */
public class PanneauGraphe extends JPanel {

    /** Identifiant de sérialisation (exigé pour les composants Swing). */
    private static final long serialVersionUID = 1L;

    /** Marge entre le bord du panneau et le cercle quand les étiquettes sont affichées, en pixels. */
    private static final int MARGE = 80;
    /** Marge entre le bord du panneau et le cercle sans étiquettes permanentes, en pixels. */
    private static final int MARGE_REDUITE = 30;
    /** Au-delà de ce nombre de personnes, seule l'étiquette de la personne survolée ou sélectionnée est affichée. */
    private static final int MAX_ETIQUETTES = 24;
    /** Rayon maximal d'un disque de personne, en pixels. */
    private static final int RAYON_MAX = 26;
    /** Rayon minimal d'un disque de personne, en pixels. */
    private static final int RAYON_MIN = 7;
    /** Longueur de la pointe des flèches, en pixels. */
    private static final double POINTE = 11;

    /**
     * Reçoit les demandes d'échange faites en cliquant sur deux personnes.
     */
    @FunctionalInterface
    public interface EcouteurEchange {
        /**
         * Appelée quand l'utilisateur a cliqué successivement sur deux personnes différentes.
         *
         * @param p1 indice de la première personne
         * @param p2 indice de la seconde personne
         */
        void echangeDemande(int p1, int p2);
    }

    /** Affectation dessinée ({@code null} tant qu'aucun groupe n'est chargé). */
    private transient Affectation affectation;
    /** Destinataire des demandes d'échange. */
    private final transient EcouteurEchange ecouteur;
    /** Indice de la personne sélectionnée, ou -1. */
    private int selection = -1;
    /** Indice de la personne survolée par la souris, ou -1. */
    private int survol = -1;
    /** Abscisses des centres des disques, calculées au dernier dessin. */
    private double[] abscisses = new double[0];
    /** Ordonnées des centres des disques, calculées au dernier dessin. */
    private double[] ordonnees = new double[0];
    /** Rayon des disques au dernier dessin. */
    private int rayon = RAYON_MAX;

    /**
     * @param ecouteur destinataire des demandes d'échange
     */
    public PanneauGraphe(EcouteurEchange ecouteur) {
        this.ecouteur = ecouteur;
        setOpaque(false);
        setToolTipText(""); // active les infobulles, dont le texte dépend de la position de la souris
        MouseAdapter souris = new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent evenement) {
                cliquer(personneSous(evenement.getX(), evenement.getY()));
            }

            @Override
            public void mouseMoved(MouseEvent evenement) {
                int personne = personneSous(evenement.getX(), evenement.getY());
                if (personne != survol) {
                    survol = personne;
                    repaint();
                }
            }
        };
        addMouseListener(souris);
        addMouseMotionListener(souris);
    }

    /**
     * Change l'affectation dessinée et annule la sélection.
     *
     * @param affectation nouvelle affectation ({@code null} pour vider le panneau)
     */
    public void setAffectation(Affectation affectation) {
        this.affectation = affectation;
        this.selection = -1;
        repaint();
    }

    /**
     * Gère un clic : sélection, désélection, ou demande d'échange.
     *
     * @param personne indice de la personne cliquée, ou -1 si le clic est hors des disques
     */
    private void cliquer(int personne) {
        if (personne < 0 || personne == selection) {
            selection = -1;
        } else if (selection < 0) {
            selection = personne;
        } else {
            int premiere = selection;
            selection = -1;
            ecouteur.echangeDemande(premiere, personne);
        }
        repaint();
    }

    /**
     * @param x abscisse dans le panneau
     * @param y ordonnée dans le panneau
     * @return l'indice de la personne dessinée à cet endroit, ou -1
     */
    private int personneSous(int x, int y) {
        for (int p = 0; p < abscisses.length; p++) {
            double dx = x - abscisses[p];
            double dy = y - ordonnees[p];
            if (dx * dx + dy * dy <= (double) (rayon + 2) * (rayon + 2)) {
                return p;
            }
        }
        return -1;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public String getToolTipText(MouseEvent evenement) {
        int p = personneSous(evenement.getX(), evenement.getY());
        if (affectation == null || p < 0) {
            return null;
        }
        Groupe groupe = affectation.getGroupe();
        List<String> preferences = new ArrayList<>();
        for (int chambre : groupe.getOrdrePreferences(p)) {
            preferences.add(groupe.getNomChambre(chambre));
        }
        List<String> enviees = affectation.jalouseDe(p);
        return "<html><b>" + groupe.getNomPersonne(p) + "</b> : chambre "
                + groupe.getNomChambre(affectation.getChambre(p))
                + " (choix n°" + groupe.getRang(p, affectation.getChambre(p)) + ")<br>"
                + "Préférences : " + String.join(" &gt; ", preferences) + "<br>"
                + (enviees.isEmpty() ? "Pas jalouse" : "Jalouse de : " + String.join(", ", enviees))
                + "</html>";
    }

    /**
     * Dessine le graphe, ou un message d'invitation si aucun groupe n'est chargé.
     *
     * @param g contexte graphique fourni par Swing
     */
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        if (affectation == null) {
            dessinerInvitation(g2);
        } else {
            calculerPositions();
            dessinerRelations(g2);
            dessinerPersonnes(g2);
        }
        g2.dispose();
    }

    /**
     * Message affiché tant qu'aucun groupe n'est chargé.
     *
     * @param g2 contexte graphique
     */
    private void dessinerInvitation(Graphics2D g2) {
        g2.setFont(Theme.police(Font.BOLD, 16f));
        g2.setColor(Theme.TEXTE);
        centrer(g2, "Aucun groupe chargé", getWidth() / 2, getHeight() / 2 - 10);
        g2.setFont(Theme.police(Font.PLAIN, 13f));
        g2.setColor(Theme.TEXTE_DOUX);
        centrer(g2, "Cliquez sur « Ouvrir » ou saisissez un groupe dans l'onglet « Description ».",
                getWidth() / 2, getHeight() / 2 + 14);
    }

    /**
     * Place les personnes régulièrement sur un cercle et choisit la taille des disques.
     */
    private void calculerPositions() {
        int n = affectation.getGroupe().getNombrePersonnes();
        int marge = n > MAX_ETIQUETTES ? MARGE_REDUITE : MARGE;
        double rayonCercle = Math.max(10, Math.min(getWidth(), getHeight()) / 2.0 - marge);
        double perimetreParPersonne = 2 * Math.PI * rayonCercle / n;
        rayon = (int) Math.max(RAYON_MIN, Math.min(RAYON_MAX, perimetreParPersonne / 2.6));
        abscisses = new double[n];
        ordonnees = new double[n];
        for (int p = 0; p < n; p++) {
            double angle = -Math.PI / 2 + 2 * Math.PI * p / n;
            abscisses[p] = getWidth() / 2.0 + rayonCercle * Math.cos(angle);
            ordonnees[p] = getHeight() / 2.0 + rayonCercle * Math.sin(angle);
        }
    }

    /**
     * Dessine les relations : traits gris, puis flèches rouges pour les jalousies (au-dessus).
     *
     * @param g2 contexte graphique
     */
    private void dessinerRelations(Graphics2D g2) {
        List<int[]> relations = affectation.getGroupe().getRelations();
        g2.setStroke(new BasicStroke(1.4f));
        g2.setColor(Theme.RELATION);
        for (int[] relation : relations) {
            g2.draw(new Line2D.Double(abscisses[relation[0]], ordonnees[relation[0]],
                    abscisses[relation[1]], ordonnees[relation[1]]));
        }
        g2.setColor(Theme.JALOUSE);
        g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int[] relation : relations) {
            if (affectation.estJalouseDe(relation[0], relation[1])) {
                dessinerFleche(g2, relation[0], relation[1]);
            }
            if (affectation.estJalouseDe(relation[1], relation[0])) {
                dessinerFleche(g2, relation[1], relation[0]);
            }
        }
    }

    /**
     * Dessine une flèche de la personne jalouse vers la personne enviée, en s'arrêtant au bord du disque.
     *
     * @param g2      contexte graphique
     * @param jalouse indice de la personne jalouse
     * @param enviee  indice de la personne enviée
     */
    private void dessinerFleche(Graphics2D g2, int jalouse, int enviee) {
        Point2D.Double depart = new Point2D.Double(abscisses[jalouse], ordonnees[jalouse]);
        double dx = abscisses[enviee] - depart.x;
        double dy = ordonnees[enviee] - depart.y;
        double longueur = Math.hypot(dx, dy);
        if (longueur < 2.0 * rayon + POINTE) {
            return;
        }
        double ux = dx / longueur;
        double uy = dy / longueur;
        double finX = abscisses[enviee] - ux * (rayon + 3);
        double finY = ordonnees[enviee] - uy * (rayon + 3);
        g2.draw(new Line2D.Double(depart.x + ux * rayon, depart.y + uy * rayon, finX - ux * POINTE * 0.6,
                finY - uy * POINTE * 0.6));
        Path2D.Double pointe = new Path2D.Double();
        pointe.moveTo(finX, finY);
        pointe.lineTo(finX - ux * POINTE - uy * POINTE * 0.55, finY - uy * POINTE + ux * POINTE * 0.55);
        pointe.lineTo(finX - ux * POINTE + uy * POINTE * 0.55, finY - uy * POINTE - ux * POINTE * 0.55);
        pointe.closePath();
        g2.fill(pointe);
    }

    /**
     * Dessine les disques des personnes (ombre, dégradé, halo de sélection) et leurs étiquettes.
     *
     * @param g2 contexte graphique
     */
    private void dessinerPersonnes(Graphics2D g2) {
        Groupe groupe = affectation.getGroupe();
        Font police = Theme.police(Font.BOLD, Math.max(10f, Math.min(13f, rayon * 0.6f)));
        for (int p = 0; p < groupe.getNombrePersonnes(); p++) {
            double x = abscisses[p];
            double y = ordonnees[p];
            Color couleur = affectation.estJalouse(p) ? Theme.JALOUSE : Theme.SEREINE;
            if (p == selection || p == survol) {
                int halo = p == selection ? 9 : 5;
                g2.setColor(Theme.transparence(p == selection ? Theme.PRIMAIRE : couleur, 70));
                g2.fill(new Ellipse2D.Double(x - rayon - halo, y - rayon - halo, 2.0 * (rayon + halo),
                        2.0 * (rayon + halo)));
            }
            g2.setColor(Theme.transparence(Color.BLACK, 35));
            g2.fill(new Ellipse2D.Double(x - rayon + 1, y - rayon + 3, 2.0 * rayon, 2.0 * rayon));
            g2.setPaint(new RadialGradientPaint(new Point2D.Double(x - rayon / 3.0, y - rayon / 3.0),
                    (float) (rayon * 1.4), new float[] {0f, 1f}, new Color[] {couleur.brighter(), couleur}));
            Ellipse2D.Double disque = new Ellipse2D.Double(x - rayon, y - rayon, 2.0 * rayon, 2.0 * rayon);
            g2.fill(disque);
            g2.setStroke(new BasicStroke(p == selection ? 3f : 2f));
            g2.setColor(p == selection ? Theme.PRIMAIRE : Color.WHITE);
            g2.draw(disque);
        }
        // étiquettes dessinées en dernier pour rester au-dessus des disques
        boolean toutes = groupe.getNombrePersonnes() <= MAX_ETIQUETTES;
        for (int p = 0; p < groupe.getNombrePersonnes(); p++) {
            if (toutes || p == selection || p == survol) {
                dessinerEtiquette(g2, p, police,
                        groupe.getNomPersonne(p) + " · " + groupe.getNomChambre(affectation.getChambre(p)));
            }
        }
    }

    /**
     * Écrit l'étiquette d'une personne dans une pastille arrondie, à l'extérieur du cercle,
     * dans le prolongement du rayon qui passe par son disque (pour éviter les chevauchements).
     *
     * @param g2        contexte graphique
     * @param personne  indice de la personne
     * @param police    police des étiquettes
     * @param etiquette texte à écrire
     */
    private void dessinerEtiquette(Graphics2D g2, int personne, Font police, String etiquette) {
        g2.setFont(police);
        FontMetrics mesures = g2.getFontMetrics();
        double dx = abscisses[personne] - getWidth() / 2.0;
        double dy = ordonnees[personne] - getHeight() / 2.0;
        double distance = Math.max(1, Math.hypot(dx, dy));
        double ux = dx / distance;
        double uy = dy / distance;
        double ecart = rayon + 8;
        double ancreX = abscisses[personne] + ux * ecart;
        double ancreY = ordonnees[personne] + uy * ecart;
        double largeur = mesures.stringWidth(etiquette) + 12.0;
        double hauteur = mesures.getHeight() + 4.0;
        // la pastille part de l'ancre vers l'extérieur : à droite du cercle elle s'étend vers la droite, etc.
        double gauche = ancreX - largeur * (1 - ux) / 2;
        double haut = ancreY - hauteur * (1 - uy) / 2;
        RoundRectangle2D.Double pastille = new RoundRectangle2D.Double(gauche, haut, largeur, hauteur, hauteur, hauteur);
        g2.setColor(Theme.transparence(Color.WHITE, 235));
        g2.fill(pastille);
        g2.setStroke(new BasicStroke(1f));
        g2.setColor(Theme.BORDURE);
        g2.draw(pastille);
        g2.setColor(Theme.TEXTE);
        g2.drawString(etiquette, (float) (gauche + 6), (float) (haut + 2 + mesures.getAscent()));
    }

    /**
     * Écrit un texte centré horizontalement autour d'un point.
     *
     * @param g2    contexte graphique
     * @param texte texte à écrire
     * @param x     abscisse du centre du texte
     * @param y     ordonnée de la ligne de base
     */
    private static void centrer(Graphics2D g2, String texte, int x, int y) {
        FontMetrics mesures = g2.getFontMetrics();
        g2.drawString(texte, x - mesures.stringWidth(texte) / 2, y);
    }
}
