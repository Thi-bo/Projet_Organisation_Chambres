package fr.univpariscite.chambres.graphique;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.io.StringReader;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Random;
import java.util.concurrent.ExecutionException;

import javax.imageio.ImageIO;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTabbedPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.WindowConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.text.BadLocationException;

import fr.univpariscite.chambres.algorithme.ResolutionAutomatique;
import fr.univpariscite.chambres.algorithme.Solveur;
import fr.univpariscite.chambres.algorithme.SolveurNaif;
import fr.univpariscite.chambres.fichier.EcrivainSolution;
import fr.univpariscite.chambres.fichier.FormatFichierException;
import fr.univpariscite.chambres.fichier.LecteurGroupe;
import fr.univpariscite.chambres.interfaceutilisateur.Affichage;
import fr.univpariscite.chambres.modele.Affectation;
import fr.univpariscite.chambres.modele.Groupe;

/**
 * Fenêtre principale de l'interface graphique : ouverture et édition du fichier de
 * groupe, visualisation du graphe et de l'affectation, échanges manuels, résolution
 * automatique et sauvegarde.
 */
public class FenetrePrincipale {

    /** Emplacement du logo dans les ressources de l'application. */
    private static final String CHEMIN_LOGO = "/images/logo.png";
    /** Nombre de tentatives de l'algorithme naïf lancé depuis l'interface. */
    private static final int TENTATIVES_NAIF = 10_000;
    /** Libellé du bouton principal. */
    private static final String LIBELLE_RESOUDRE = "Trouver la meilleure répartition";
    /** Libellé du bouton principal une fois la meilleure répartition trouvée. */
    private static final String LIBELLE_RETOUR = "Revenir à la solution naïve";
    /** Membres de l'équipe, affichés dans le menu Aide. */
    private static final String[] MEMBRES = {"HOUNDJO Thibaut", "Ding Pierrick", "zinsou Beryl"};
    /** Exemple affiché quand on crée un nouveau groupe : Figure 1 du sujet. */
    private static final String EXEMPLE = String.join("\n",
            "personne(A).", "personne(B).", "personne(C).", "personne(D).",
            "chambre(c1).", "chambre(c2).", "chambre(c3).", "chambre(c4).",
            "deteste(A,B).", "deteste(B,C).", "deteste(B,D).",
            "preferences(A,c1,c2,c3,c4).", "preferences(B,c1,c3,c2,c4).",
            "preferences(C,c3,c2,c1,c4).", "preferences(D,c1,c4,c2,c3).", "");

    /** Fenêtre Swing. */
    private final JFrame fenetre;
    /** Onglets « Affectation » et « Description du groupe ». */
    private final JTabbedPane onglets;
    /** Dessin du graphe. */
    private final PanneauGraphe graphe;
    /** Modèle du tableau de l'affectation. */
    private final ModeleTableAffectation modeleTable;
    /** Tableau de l'affectation. */
    private final JTable table;
    /** Zone d'édition de la description du groupe. */
    private final JTextArea editeur;
    /** Indicateur du haut : nombre de personnes jalouses. */
    private final JLabel valeurJaloux;
    /** Indicateur du haut : rang moyen des chambres obtenues dans les préférences (1 = chambre préférée). */
    private final JLabel valeurChoix;
    /** Partie gauche de la barre d'état (messages d'information). */
    private final JLabel barreEtat;
    /** Bouton principal : lance notre algorithme, ou ramène à la solution naïve une fois l'optimisation faite. */
    private final JButton boutonResoudre;
    /** Bouton d'enregistrement de la solution. */
    private final JButton boutonSauvegarder;
    /** Menu « Résolution » (désactivé sans groupe ou pendant un calcul). */
    private final JMenu menuResolution;
    /** Entrée « Enregistrer la solution » du menu Fichier. */
    private final JMenuItem itemSauvegarder;
    /** Sélecteur de fichiers, partagé pour retrouver le dernier dossier utilisé. */
    private final JFileChooser selecteur;
    /** Affectation actuelle ({@code null} tant qu'aucun groupe n'est chargé). */
    private Affectation affectation;
    /** Fichier décrivant le groupe ({@code null} s'il a été saisi dans l'éditeur). */
    private File fichierSource;
    /** {@code true} pendant une résolution automatique. */
    private boolean calculEnCours;
    /** {@code true} si la répartition affichée vient de notre algorithme (le bouton principal propose alors le retour). */
    private boolean optimisee;

    /**
     * Construit la fenêtre (sans l'afficher). À appeler depuis le thread graphique de Swing.
     */
    public FenetrePrincipale() {
        fenetre = new JFrame("Organisation des chambres");
        fenetre.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        BufferedImage logo = chargerLogo();
        if (logo != null) {
            fenetre.setIconImage(logo);
        }

        graphe = new PanneauGraphe(this::echanger);
        modeleTable = new ModeleTableAffectation();
        table = creerTable(modeleTable);
        editeur = new JTextArea();
        editeur.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        // Toutes les couleurs sont fixées : sinon le fond suit le thème du système (noir en
        // mode sombre ou en contraste élevé) et le texte sombre devient invisible.
        editeur.setForeground(Theme.TEXTE);
        editeur.setBackground(Theme.CARTE);
        editeur.setCaretColor(Theme.TEXTE);
        editeur.setBorder(BorderFactory.createEmptyBorder(6, 8, 6, 8));
        editeur.setSelectionColor(Theme.JALOUSE_CLAIR);
        editeur.setSelectedTextColor(Theme.TEXTE);
        valeurJaloux = new JLabel("-");
        valeurChoix = new JLabel("-");
        barreEtat = new JLabel(" ");
        boutonResoudre = new JButton(LIBELLE_RESOUDRE);
        boutonSauvegarder = new JButton("Enregistrer la solution");
        boutonSauvegarder.setToolTipText("Enregistre le groupe et la répartition actuelle dans un fichier texte");
        menuResolution = new JMenu("Résolution");
        itemSauvegarder = new JMenuItem("Enregistrer la solution…");
        selecteur = new JFileChooser(new File("."));
        selecteur.setFileFilter(new FileNameExtensionFilter("Fichiers texte (*.txt)", "txt"));

        onglets = new JTabbedPane();
        onglets.addTab("Affectation", creerOngletAffectation());
        onglets.addTab("Description du groupe", creerOngletDescription());
        JPanel centre = new JPanel(new BorderLayout());
        centre.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
        centre.add(onglets, BorderLayout.CENTER);

        fenetre.setJMenuBar(creerMenus());
        fenetre.add(creerBarreOutils(), BorderLayout.NORTH);
        fenetre.add(centre, BorderLayout.CENTER);
        fenetre.add(creerBarreBas(), BorderLayout.SOUTH);
        fenetre.setMinimumSize(new Dimension(900, 600));
        fenetre.setSize(new Dimension(1200, 780));
        fenetre.setLocationRelativeTo(null);
        rafraichir();
    }

    /**
     * Ouvre l'interface graphique dans le thread graphique de Swing.
     *
     * @param cheminInitial fichier de groupe à ouvrir au démarrage, ou {@code null}
     */
    public static void lancer(String cheminInitial) {
        SwingUtilities.invokeLater(() -> {
            appliquerApparenceSysteme();
            FenetrePrincipale interfaceGraphique = new FenetrePrincipale();
            interfaceGraphique.fenetre.setVisible(true);
            if (cheminInitial != null) {
                interfaceGraphique.ouvrir(new File(cheminInitial));
            }
        });
    }

    /**
     * Charge le logo de l'application depuis les ressources ({@code src/main/resources/images/logo.png},
     * inclus dans le jar).
     *
     * @return le logo, ou {@code null} s'il est introuvable ou illisible (la fenêtre garde alors l'icône par défaut)
     */
    static BufferedImage chargerLogo() {
        URL adresse = FenetrePrincipale.class.getResource(CHEMIN_LOGO);
        if (adresse == null) {
            return null;
        }
        try {
            return ImageIO.read(adresse);
        } catch (IOException e) {
            return null;
        }
    }

    /**
     * Utilise l'apparence du système d'exploitation si elle est disponible.
     */
    private static void appliquerApparenceSysteme() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException
                | UnsupportedLookAndFeelException e) {
            // l'apparence Swing par défaut reste utilisée
        }
    }

    /**
     * @return la barre de menus (Fichier, Résolution, Aide)
     */
    private JMenuBar creerMenus() {
        JMenu menuFichier = new JMenu("Fichier");
        JMenuItem ouvrir = new JMenuItem("Ouvrir un fichier…");
        ouvrir.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_O, KeyEvent.CTRL_DOWN_MASK));
        ouvrir.addActionListener(e -> choisirEtOuvrir());
        JMenuItem nouveau = new JMenuItem("Nouveau groupe (à partir de l'exemple du sujet)");
        nouveau.addActionListener(e -> nouveauGroupe());
        itemSauvegarder.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_S, KeyEvent.CTRL_DOWN_MASK));
        itemSauvegarder.addActionListener(e -> sauvegarder());
        JMenuItem quitter = new JMenuItem("Quitter");
        quitter.addActionListener(e -> fenetre.dispose());
        menuFichier.add(ouvrir);
        menuFichier.add(nouveau);
        menuFichier.add(itemSauvegarder);
        menuFichier.addSeparator();
        menuFichier.add(quitter);

        JMenuItem ameliore = new JMenuItem(LIBELLE_RESOUDRE + " (notre algorithme)");
        ameliore.setAccelerator(KeyStroke.getKeyStroke(KeyEvent.VK_R, KeyEvent.CTRL_DOWN_MASK));
        ameliore.addActionListener(e -> resoudre(false));
        JMenuItem naif = new JMenuItem("Lancer l'algorithme naïf du sujet (pour comparer)");
        naif.addActionListener(e -> resoudre(true));
        JMenuItem depart = new JMenuItem(LIBELLE_RETOUR);
        depart.addActionListener(e -> appliquerSolutionNaive());
        menuResolution.add(ameliore);
        menuResolution.add(naif);
        menuResolution.addSeparator();
        menuResolution.add(depart);

        JMenu menuAide = new JMenu("Aide");
        JMenuItem aide = new JMenuItem("Mode d'emploi");
        aide.addActionListener(e -> afficherAide());
        menuAide.add(aide);
        JMenuItem membres = new JMenuItem("Membres de l'équipe");
        membres.addActionListener(e -> afficherMembres());
        menuAide.add(membres);

        JMenuBar barre = new JMenuBar();
        barre.add(menuFichier);
        barre.add(menuResolution);
        barre.add(menuAide);
        return barre;
    }

    /**
     * @return la barre d'actions : ouvrir, enregistrer, et l'action principale (résoudre),
     *         avec des boutons classiques bien visibles
     */
    private JPanel creerBarreOutils() {
        JButton boutonOuvrir = new JButton("Ouvrir un fichier…", UIManager.getIcon("FileView.directoryIcon"));
        boutonOuvrir.setToolTipText("Charge un fichier de description de groupe (.txt)");
        boutonOuvrir.addActionListener(e -> choisirEtOuvrir());
        boutonSauvegarder.setIcon(UIManager.getIcon("FileView.floppyDriveIcon"));
        boutonSauvegarder.addActionListener(e -> sauvegarder());
        boutonResoudre.addActionListener(e -> actionPrincipale());
        boutonResoudre.setFont(boutonResoudre.getFont().deriveFont(Font.BOLD, boutonResoudre.getFont().getSize2D() + 2f));
        for (JButton bouton : new JButton[] {boutonOuvrir, boutonSauvegarder, boutonResoudre}) {
            bouton.setMargin(new Insets(6, 14, 6, 14));
            bouton.setFocusPainted(false);
        }

        JPanel fichier = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        fichier.add(boutonOuvrir);
        fichier.add(boutonSauvegarder);
        JPanel action = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        action.add(boutonResoudre);
        JPanel indicateurs = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        indicateurs.add(creerIndicateur("Personnes jalouses", valeurJaloux,
                "Nombre de personnes jalouses : à faire baisser en priorité (0 = parfait)"));
        indicateurs.add(creerIndicateur("Choix obtenu en moyenne", valeurChoix,
                "En moyenne, chaque personne a son choix n° x : 1 = tout le monde a sa chambre préférée. "
                        + "Plus c'est bas, mieux c'est."));
        JPanel barre = new JPanel(new BorderLayout());
        barre.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, UIManager.getColor("Separator.foreground")),
                BorderFactory.createEmptyBorder(6, 4, 6, 8)));
        barre.add(fichier, BorderLayout.WEST);
        barre.add(indicateurs, BorderLayout.CENTER);
        barre.add(action, BorderLayout.EAST);
        return barre;
    }

    /**
     * @param intitule    petit texte au-dessus de la valeur
     * @param valeur      étiquette qui affichera la valeur, en grand
     * @param explication infobulle
     * @return un indicateur encadré : intitulé, puis valeur en gras
     */
    private static JPanel creerIndicateur(String intitule, JLabel valeur, String explication) {
        JLabel titre = new JLabel(intitule, SwingConstants.CENTER);
        valeur.setHorizontalAlignment(SwingConstants.CENTER);
        valeur.setFont(valeur.getFont().deriveFont(Font.BOLD, valeur.getFont().getSize2D() + 7f));
        JPanel indicateur = new JPanel(new BorderLayout());
        indicateur.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEtchedBorder(), BorderFactory.createEmptyBorder(1, 14, 2, 14)));
        indicateur.add(titre, BorderLayout.NORTH);
        indicateur.add(valeur, BorderLayout.CENTER);
        indicateur.setToolTipText(explication);
        titre.setToolTipText(explication);
        valeur.setToolTipText(explication);
        return indicateur;
    }

    /**
     * @param modele modèle du tableau
     * @return le tableau de l'affectation, mis en forme
     */
    private static JTable creerTable(ModeleTableAffectation modele) {
        JTable tableau = new JTable(modele);
        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableau.setDefaultRenderer(Object.class, new RenduCelluleAffectation(modele));
        tableau.setRowHeight(24);
        tableau.setShowVerticalLines(false);
        tableau.setGridColor(Theme.BORDURE);
        tableau.setIntercellSpacing(new Dimension(0, 1));
        tableau.setFillsViewportHeight(true);
        tableau.setBackground(Theme.CARTE);
        tableau.getTableHeader().setReorderingAllowed(false);
        return tableau;
    }

    /**
     * @return l'onglet montrant le graphe et le tableau de l'affectation, chacun dans une carte
     */
    private JPanel creerOngletAffectation() {
        JScrollPane defilement = new JScrollPane(table);
        defilement.getViewport().setBackground(Theme.CARTE);
        JPanel contenuTable = new JPanel(new BorderLayout());
        contenuTable.setBorder(BorderFactory.createTitledBorder("Qui a quelle chambre ?"));
        contenuTable.add(defilement, BorderLayout.CENTER);

        JPanel legende = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 2));
        legende.add(elementLegende(new PastilleCouleur(Theme.SEREINE, false), "pas jalouse"));
        legende.add(elementLegende(new PastilleCouleur(Theme.JALOUSE, false), "jalouse"));
        legende.add(elementLegende(new PastilleCouleur(Theme.RELATION, true), "ne s'aiment pas"));
        legende.add(elementLegende(new PastilleCouleur(Theme.JALOUSE, true), "est jalouse de (flèche)"));
        legende.add(elementLegende(new PastilleCouleur(Theme.SEREINE.darker(), false), "anneau vert : bon échange"));
        JLabel aide = new JLabel("Survolez une personne pour voir ses préférences et ses relations.");
        aide.setBorder(BorderFactory.createEmptyBorder(0, 12, 2, 0));
        JPanel bas = new JPanel(new BorderLayout());
        bas.add(legende, BorderLayout.NORTH);
        bas.add(aide, BorderLayout.SOUTH);
        JPanel cadreGraphe = new JPanel(new BorderLayout());
        cadreGraphe.setBorder(BorderFactory.createLoweredBevelBorder());
        cadreGraphe.add(graphe, BorderLayout.CENTER);
        JPanel contenuGraphe = new JPanel(new BorderLayout());
        contenuGraphe.setBorder(BorderFactory.createTitledBorder("Graphe des relations"));
        contenuGraphe.add(cadreGraphe, BorderLayout.CENTER);
        contenuGraphe.add(bas, BorderLayout.SOUTH);

        JSplitPane separation = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, contenuGraphe, contenuTable);
        separation.setResizeWeight(0.62);
        separation.setBorder(BorderFactory.createEmptyBorder());
        JPanel onglet = new JPanel(new BorderLayout());
        onglet.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        onglet.add(separation, BorderLayout.CENTER);
        return onglet;
    }

    /**
     * @param pastille icône colorée
     * @param texte    explication
     * @return un élément de légende
     */
    private static JLabel elementLegende(PastilleCouleur pastille, String texte) {
        JLabel element = new JLabel(texte, pastille, SwingConstants.LEFT);
        element.setIconTextGap(5);
        return element;
    }

    /**
     * @return l'onglet d'édition de la description du groupe, avec numéros de ligne
     */
    private JPanel creerOngletDescription() {
        JButton valider = new JButton("Charger ce groupe");
        valider.setToolTipText("Vérifie la description ; en cas d'erreur, la ligne fautive est surlignée");
        valider.addActionListener(e -> chargerDepuisEditeur());
        JLabel explication = new JLabel("<html>Ordre : <b>personne(...)</b>, puis <b>chambre(...)</b>, puis "
                + "<b>deteste(p1,p2)</b>, puis <b>preferences(personne,ch1,ch2,...)</b>. "
                + "Une ligne par élément, terminée par un point.</html>");

        JScrollPane defilement = new JScrollPane(editeur);
        defilement.getViewport().setBackground(Theme.CARTE);
        defilement.setRowHeaderView(new NumerosLignes(editeur));
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        boutons.add(valider);
        JPanel contenu = new JPanel(new BorderLayout(0, 6));
        contenu.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createTitledBorder("Description du groupe"),
                BorderFactory.createEmptyBorder(2, 4, 4, 4)));
        contenu.add(explication, BorderLayout.NORTH);
        contenu.add(defilement, BorderLayout.CENTER);
        contenu.add(boutons, BorderLayout.SOUTH);

        JPanel onglet = new JPanel(new BorderLayout());
        onglet.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        onglet.add(contenu, BorderLayout.CENTER);
        return onglet;
    }

    /**
     * @return la barre d'état en bas de la fenêtre
     */
    private JPanel creerBarreBas() {
        JPanel barre = new JPanel(new BorderLayout(8, 0));
        barreEtat.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLoweredBevelBorder(), BorderFactory.createEmptyBorder(1, 4, 1, 4)));
        barre.setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
        barre.add(barreEtat, BorderLayout.CENTER);
        return barre;
    }

    /**
     * Met l'exemple du sujet dans l'éditeur, pour servir de point de départ.
     */
    private void nouveauGroupe() {
        editeur.setText(EXEMPLE);
        editeur.setCaretPosition(0);
        onglets.setSelectedIndex(1);
        barreEtat.setText("Modifiez la description puis cliquez sur « Charger ce groupe ».");
    }

    /**
     * Demande un fichier de groupe à l'utilisateur et l'ouvre.
     */
    private void choisirEtOuvrir() {
        selecteur.setDialogTitle("Ouvrir un fichier de groupe");
        if (selecteur.showOpenDialog(fenetre) == JFileChooser.APPROVE_OPTION) {
            ouvrir(selecteur.getSelectedFile());
        }
    }

    /**
     * Lit un fichier de groupe, l'affiche dans l'éditeur et le charge s'il est correct.
     *
     * @param fichier fichier à ouvrir
     */
    private void ouvrir(File fichier) {
        String texte;
        try {
            texte = lireTexte(fichier);
        } catch (FileNotFoundException e) {
            erreur("Fichier introuvable", "Impossible d'ouvrir « " + fichier.getPath() + " » : le fichier n'existe pas, "
                    + "c'est un dossier, ou son accès est refusé.");
            return;
        } catch (IOException e) {
            erreur("Erreur de lecture", "Erreur pendant la lecture de « " + fichier.getPath() + " ».");
            return;
        }
        editeur.setText(texte);
        editeur.setCaretPosition(0);
        if (charger(texte)) {
            fichierSource = fichier;
            fenetre.setTitle("Organisation des chambres - " + fichier.getName() + " (" + descriptionGroupe() + ")");
            selecteur.setCurrentDirectory(fichier.getAbsoluteFile().getParentFile());
        }
    }

    /**
     * @param fichier fichier texte à lire
     * @return son contenu, lignes séparées par {@code \n}
     * @throws FileNotFoundException si le fichier n'existe pas ou ne peut pas être ouvert
     * @throws IOException           en cas d'erreur de lecture
     */
    private static String lireTexte(File fichier) throws IOException {
        StringBuilder texte = new StringBuilder();
        try (BufferedReader lecteur = new BufferedReader(new FileReader(fichier, StandardCharsets.UTF_8))) {
            String ligne = lecteur.readLine();
            while (ligne != null) {
                texte.append(ligne).append('\n');
                ligne = lecteur.readLine();
            }
        }
        return texte.toString();
    }

    /**
     * Charge la description saisie dans l'éditeur.
     */
    private void chargerDepuisEditeur() {
        if (charger(editeur.getText())) {
            fenetre.setTitle("Organisation des chambres - groupe saisi (" + descriptionGroupe() + ")");
        }
    }

    /**
     * Vérifie une description de groupe ; si elle est correcte, calcule la solution naïve
     * et l'affiche, sinon surligne la ligne fautive dans l'éditeur.
     *
     * @param texte description au format du sujet
     * @return {@code true} si le groupe a été chargé
     */
    private boolean charger(String texte) {
        if (calculEnCours) {
            return false;
        }
        try {
            Groupe groupe = LecteurGroupe.lire(new StringReader(texte));
            affectation = Affectation.naive(groupe);
            optimisee = false;
            rafraichir();
            onglets.setSelectedIndex(0);
            barreEtat.setText("Groupe chargé : " + groupe.getNombrePersonnes() + " personne(s), "
                    + groupe.getNombreRelations() + " relation(s). Solution naïve affichée.");
            // après l'affichage de la fenêtre, pour que le message apparaisse par-dessus le groupe chargé
            SwingUtilities.invokeLater(this::annoncerSolutionNaive);
            return true;
        } catch (FormatFichierException e) {
            onglets.setSelectedIndex(1);
            surlignerLigne(e.getNumeroLigne());
            erreur("Description incorrecte", e.getMessage());
        } catch (IOException e) {
            erreur("Erreur de lecture", "La description n'a pas pu être lue.");
        }
        return false;
    }

    /**
     * Explique, juste après le chargement, que la répartition affichée est la solution naïve.
     */
    private void annoncerSolutionNaive() {
        if (affectation == null) {
            return;
        }
        Groupe groupe = affectation.getGroupe();
        int cout = affectation.cout();
        String resultat = cout == 0
                ? "Personne n'est jaloux : c'est déjà la meilleure répartition possible."
                : "Résultat : <b>" + cout + " personne(s) jalouse(s)</b> sur " + groupe.getNombrePersonnes()
                        + ".<br><br>Cliquez sur <b>« " + LIBELLE_RESOUDRE + " »</b> pour l'améliorer.";
        JOptionPane.showMessageDialog(fenetre, "<html><body style='width:340px'>"
                + "<b>Groupe chargé :</b> " + descriptionGroupe() + ".<br><br>"
                + "La répartition affichée est la <b>solution naïve</b> : chaque personne, dans l'ordre, "
                + "prend sa chambre préférée encore libre.<br><br>" + resultat + "<br><br>"
                + "<b>Astuce :</b> vous pouvez aussi déplacer les personnes vous-même. Dans le graphe, "
                + "cliquez sur une personne puis sur une autre pour échanger leurs chambres ; "
                + "les échanges qui réduisent la jalousie sont entourés de vert.</body></html>",
                "Solution naïve", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Action du bouton principal : lance notre algorithme, ou revient à la solution naïve
     * si la répartition affichée vient déjà de notre algorithme.
     */
    private void actionPrincipale() {
        if (optimisee) {
            appliquerSolutionNaive();
        } else {
            resoudre(false);
        }
    }

    /**
     * Sélectionne une ligne de l'éditeur pour montrer une erreur.
     *
     * @param numeroLigne numéro de ligne (à partir de 1) ; 0 ne sélectionne rien
     */
    private void surlignerLigne(int numeroLigne) {
        if (numeroLigne <= 0 || numeroLigne > editeur.getLineCount()) {
            return;
        }
        try {
            int debut = editeur.getLineStartOffset(numeroLigne - 1);
            int fin = editeur.getLineEndOffset(numeroLigne - 1);
            editeur.requestFocusInWindow();
            editeur.select(debut, fin);
        } catch (BadLocationException e) {
            // ligne introuvable : rien à surligner
        }
    }

    /**
     * Remplace l'affectation actuelle par la solution naïve.
     */
    private void appliquerSolutionNaive() {
        if (affectation == null || calculEnCours) {
            return;
        }
        affectation = Affectation.naive(affectation.getGroupe());
        optimisee = false;
        rafraichir();
        barreEtat.setText("Retour à la solution naïve (chaque personne prend sa chambre préférée encore libre) : "
                + affectation.cout() + " personne(s) jalouse(s).");
    }

    /**
     * Échange les chambres de deux personnes (clic sur le graphe ou bouton du tableau).
     *
     * @param p1 indice de la première personne
     * @param p2 indice de la seconde personne
     */
    private void echanger(int p1, int p2) {
        if (affectation == null || calculEnCours) {
            return;
        }
        int avant = affectation.cout();
        affectation.echanger(p1, p2);
        optimisee = false;
        rafraichir();
        Groupe groupe = affectation.getGroupe();
        barreEtat.setText("Chambres échangées entre " + groupe.getNomPersonne(p1) + " et "
                + groupe.getNomPersonne(p2) + " : " + avant + " → " + affectation.cout() + " personne(s) jalouse(s).");
    }

    /**
     * Lance un algorithme de résolution en arrière-plan, pour que la fenêtre reste réactive.
     * Notre algorithme part de la répartition affichée (il ne peut que l'améliorer) ;
     * l'algorithme naïf, utilisé pour comparer, part toujours de la répartition de départ.
     *
     * @param naif {@code true} pour l'algorithme naïf du sujet, {@code false} pour notre algorithme
     */
    private void resoudre(boolean naif) {
        if (affectation == null || calculEnCours) {
            return;
        }
        Solveur solveur = naif ? new SolveurNaif(TENTATIVES_NAIF, new Random()) : new ResolutionAutomatique();
        Affectation depart = naif ? Affectation.naive(affectation.getGroupe()) : affectation.copie();
        String origine = naif ? " depuis la répartition de départ" : "";
        int coutAvant = depart.cout();
        double choixAvant = depart.rangMoyen();
        long debut = System.currentTimeMillis();
        calculEnCours = true;
        rafraichir();
        barreEtat.setText("Recherche en cours…");

        new SwingWorker<Affectation, Void>() {
            @Override
            protected Affectation doInBackground() {
                return solveur.resoudre(depart);
            }

            @Override
            protected void done() {
                calculEnCours = false;
                try {
                    affectation = get();
                    optimisee = !naif;
                    barreEtat.setText("Terminé (" + solveur.getNom() + origine + ") : " + coutAvant + " → "
                            + affectation.cout() + " personne(s) jalouse(s) ; choix moyen n° "
                            + Affichage.formaterRang(choixAvant) + " → n° "
                            + Affichage.formaterRang(affectation.rangMoyen()) + " ; en "
                            + (System.currentTimeMillis() - debut) + " ms.");
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    erreur("Erreur", "La résolution a échoué : " + e.getCause());
                }
                rafraichir();
            }
        }.execute();
    }

    /**
     * Demande un nom de fichier et y enregistre le groupe et l'affectation actuelle.
     */
    private void sauvegarder() {
        if (affectation == null || calculEnCours) {
            return;
        }
        selecteur.setDialogTitle("Sauvegarder la solution");
        if (selecteur.showSaveDialog(fenetre) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File destination = selecteur.getSelectedFile();
        if (!destination.getName().contains(".")) {
            destination = new File(destination.getPath() + ".txt");
        }
        if (fichierSource != null && memeFichier(destination, fichierSource)) {
            erreur("Sauvegarde refusée", "Ce fichier est celui qui décrit le groupe. Choisissez un autre nom.");
            return;
        }
        if (destination.exists() && JOptionPane.showConfirmDialog(fenetre,
                "Le fichier « " + destination.getName() + " » existe déjà. Le remplacer ?",
                "Confirmation", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            EcrivainSolution.sauvegarder(affectation, destination.getPath());
            barreEtat.setText("Solution enregistrée dans " + destination.getAbsolutePath());
        } catch (IOException e) {
            erreur("Sauvegarde impossible", "Le fichier « " + destination.getPath()
                    + " » n'a pas pu être écrit (dossier inexistant, nom invalide ou accès refusé).");
        }
    }

    /**
     * @param a un fichier
     * @param b un autre fichier
     * @return {@code true} s'ils désignent le même fichier sur le disque
     */
    private static boolean memeFichier(File a, File b) {
        try {
            return a.getCanonicalFile().equals(b.getCanonicalFile());
        } catch (IOException e) {
            return a.getAbsoluteFile().equals(b.getAbsoluteFile());
        }
    }

    /**
     * @return « n personnes, m relations » pour le groupe chargé
     */
    private String descriptionGroupe() {
        Groupe groupe = affectation.getGroupe();
        return groupe.getNombrePersonnes() + " personnes, " + groupe.getNombreRelations() + " relations";
    }

    /**
     * Met à jour le graphe, le tableau, le coût et l'état des boutons.
     */
    private void rafraichir() {
        graphe.setAffectation(affectation);
        modeleTable.setAffectation(affectation);
        boolean actif = affectation != null && !calculEnCours;
        boutonResoudre.setEnabled(actif);
        boutonSauvegarder.setEnabled(actif);
        menuResolution.setEnabled(actif);
        itemSauvegarder.setEnabled(actif);
        if (calculEnCours) {
            boutonResoudre.setText("Recherche en cours…");
        } else if (optimisee) {
            boutonResoudre.setText(LIBELLE_RETOUR);
            boutonResoudre.setToolTipText("Affiche de nouveau la solution naïve, pour comparer");
        } else {
            boutonResoudre.setText(LIBELLE_RESOUDRE);
            boutonResoudre.setToolTipText("Cherche la répartition avec le moins de personnes jalouses");
        }
        if (affectation == null) {
            valeurJaloux.setText("-");
            valeurJaloux.setForeground(UIManager.getColor("Label.foreground"));
            valeurChoix.setText("-");
        } else {
            int cout = affectation.cout();
            int n = affectation.getGroupe().getNombrePersonnes();
            valeurJaloux.setText(cout + " / " + n);
            valeurJaloux.setForeground(cout == 0 ? Theme.SEREINE.darker() : Theme.JALOUSE.darker());
            valeurChoix.setText("n° " + Affichage.formaterRang(affectation.rangMoyen()) + " / " + n);
            valeurChoix.setForeground(Theme.PRIMAIRE);
        }
    }

    /**
     * Affiche le mode d'emploi.
     */
    private void afficherAide() {
        JOptionPane.showMessageDialog(fenetre, "<html>"
                + "1. <b>Ouvrir un fichier</b> : une première répartition est calculée automatiquement.<br>"
                + "2. <b>" + LIBELLE_RESOUDRE + "</b> : le programme cherche la répartition "
                + "avec le moins de personnes jalouses.<br>"
                + "3. <b>Enregistrer la solution</b> : sauvegarde le résultat dans un fichier texte.<br><br>"
                + "Vous pouvez aussi échanger deux chambres à la main en cliquant sur deux personnes du graphe.<br>"
                + "Le menu <b>Résolution</b> permet de comparer avec l'algorithme naïf du sujet "
                + "et de revenir à la répartition de départ.<br><br>"
                + "Une personne est jalouse si quelqu'un qu'elle n'aime pas a une chambre qu'elle préfère à la sienne."
                + "</html>", "Mode d'emploi", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Affiche les membres de l'équipe et le cadre du projet.
     */
    private void afficherMembres() {
        StringBuilder texte = new StringBuilder("<html><b>Organisation des chambres pour un voyage de groupe</b><br>"
                + "Projet de Licence 3 Informatique, Programmation avancée et application<br>"
                + "Université Paris Cité, 2026-2027<br><br><b>Membres de l'équipe :</b><ul>");
        for (String membre : MEMBRES) {
            texte.append("<li>").append(membre).append("</li>");
        }
        texte.append("</ul></html>");
        JOptionPane.showMessageDialog(fenetre, texte.toString(), "Membres de l'équipe", JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Affiche un message d'erreur.
     *
     * @param titre   titre de la boîte de dialogue
     * @param message explication destinée à l'utilisateur
     */
    private void erreur(String titre, String message) {
        JOptionPane.showMessageDialog(fenetre, message, titre, JOptionPane.ERROR_MESSAGE);
    }
}
