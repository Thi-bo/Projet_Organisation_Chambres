package fr.univpariscite.chambres.graphique;

import java.awt.Color;
import java.awt.Font;

/**
 * Couleurs et polices communes à toute l'interface graphique, pour un style cohérent.
 */
public final class Theme {

    /** Fond général de la fenêtre. */
    public static final Color FOND = new Color(243, 245, 249);
    /** Fond des cartes (panneaux blancs). */
    public static final Color CARTE = Color.WHITE;
    /** Bordures discrètes. */
    public static final Color BORDURE = new Color(225, 229, 236);
    /** Couleur principale (boutons importants, sélection). */
    public static final Color PRIMAIRE = new Color(37, 99, 235);
    /** Couleur principale foncée (survol). */
    public static final Color PRIMAIRE_FONCE = new Color(29, 78, 196);
    /** Couleur principale très claire (fond de sélection). */
    public static final Color PRIMAIRE_CLAIR = new Color(219, 232, 254);
    /** Début du dégradé du bandeau d'en-tête. */
    public static final Color BANDEAU_HAUT = new Color(30, 64, 120);
    /** Fin du dégradé du bandeau d'en-tête. */
    public static final Color BANDEAU_BAS = new Color(37, 99, 170);
    /** Texte principal. */
    public static final Color TEXTE = new Color(31, 41, 55);
    /** Texte secondaire. */
    public static final Color TEXTE_DOUX = new Color(107, 114, 128);
    /** Personne jalouse. */
    public static final Color JALOUSE = new Color(229, 72, 77);
    /** Fond d'une ligne de personne jalouse. */
    public static final Color JALOUSE_CLAIR = new Color(253, 236, 236);
    /** Personne non jalouse. */
    public static final Color SEREINE = new Color(48, 164, 108);
    /** Relation sans jalousie. */
    public static final Color RELATION = new Color(203, 210, 220);

    /** Nom de la police d'interface préférée (remplacée automatiquement si absente). */
    private static final String POLICE = "Segoe UI";

    /**
     * Classe utilitaire : pas d'instance.
     */
    private Theme() {
    }

    /**
     * @param style  {@link Font#PLAIN} ou {@link Font#BOLD}
     * @param taille taille en points
     * @return la police d'interface à ce style et cette taille
     */
    public static Font police(int style, float taille) {
        return new Font(POLICE, style, 12).deriveFont(taille);
    }

    /**
     * @param couleur couleur de départ
     * @param alpha   opacité entre 0 (transparent) et 255 (opaque)
     * @return la même couleur avec l'opacité demandée
     */
    public static Color transparence(Color couleur, int alpha) {
        return new Color(couleur.getRed(), couleur.getGreen(), couleur.getBlue(), alpha);
    }
}
