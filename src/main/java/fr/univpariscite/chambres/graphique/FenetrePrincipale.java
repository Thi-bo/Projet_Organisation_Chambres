package fr.univpariscite.chambres.graphique;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Image;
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
import javax.swing.ImageIcon;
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
import javax.swing.plaf.basic.BasicSplitPaneDivider;
import javax.swing.plaf.basic.BasicSplitPaneUI;
import javax.swing.table.JTableHeader;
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
    /** Grand chiffre du bandeau : nombre de personnes jalouses. */
    private final JLabel scoreValeur;
    /** Texte sous le score (« sur n personnes », « Aucune jalousie »…). */
    private final JLabel scoreDetail;
    /** Sous-titre du bandeau : nom du fichier ou du groupe chargé. */
    private final JLabel sousTitre;
    /** Barre d'état (messages d'information). */
    private final JLabel barreEtat;
    /** Bouton principal : lance notre algorithme, ou ramène à la solution naïve une fois l'optimisation faite. */
    private final BoutonPlat boutonResoudre;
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
        scoreValeur = new JLabel("–");
        scoreValeur.setFont(Theme.police(Font.BOLD, 30f));
        scoreDetail = new JLabel(" ");
        scoreDetail.setFont(Theme.police(Font.PLAIN, 12f));
        scoreDetail.setForeground(Theme.TEXTE_DOUX);
        sousTitre = new JLabel("Aucun groupe chargé");
        sousTitre.setFont(Theme.police(Font.PLAIN, 13f));
        sousTitre.setForeground(new Color(205, 220, 240));
        sousTitre.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 12));
        barreEtat = new JLabel(" ");
        barreEtat.setFont(Theme.police(Font.PLAIN, 12f));
        barreEtat.setForeground(Theme.TEXTE_DOUX);
        boutonResoudre = new BoutonPlat(LIBELLE_RESOUDRE, BoutonPlat.Variante.PRINCIPAL);
        boutonSauvegarder = new BoutonPlat("Enregistrer la solution", BoutonPlat.Variante.SECONDAIRE);
        boutonSauvegarder.setToolTipText("Enregistre le groupe et la répartition actuelle dans un fichier texte");
        menuResolution = new JMenu("Résolution");
        itemSauvegarder = new JMenuItem("Enregistrer la solution…");
        selecteur = new JFileChooser(new File("."));
        selecteur.setFileFilter(new FileNameExtensionFilter("Fichiers texte (*.txt)", "txt"));

        onglets = new JTabbedPane();
        onglets.setFont(Theme.police(Font.BOLD, 13f));
        onglets.addTab("Affectation", creerOngletAffectation());
        onglets.addTab("Description du groupe", creerOngletDescription());
        JPanel centre = new JPanel(new BorderLayout());
        centre.setBackground(Theme.FOND);
        centre.setBorder(BorderFactory.createEmptyBorder(6, 12, 0, 12));
        centre.add(creerBarreOutils(), BorderLayout.NORTH);
        centre.add(onglets, BorderLayout.CENTER);

        fenetre.setJMenuBar(creerMenus());
        fenetre.getContentPane().setBackground(Theme.FOND);
        fenetre.add(creerBandeau(logo), BorderLayout.NORTH);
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

        JMenuBar barre = new JMenuBar();
        barre.add(menuFichier);
        barre.add(menuResolution);
        barre.add(menuAide);
        return barre;
    }

    /**
     * @param logo logo de l'application, ou {@code null}
     * @return le bandeau d'en-tête : logo, titre, groupe chargé et carte du score
     */
    private JPanel creerBandeau(BufferedImage logo) {
        JLabel titre = new JLabel("Organisation des chambres");
        titre.setFont(Theme.police(Font.BOLD, 22f));
        titre.setForeground(Color.WHITE);
        JPanel textes = new JPanel(new GridLayout(2, 1));
        textes.setOpaque(false);
        textes.add(titre);
        textes.add(sousTitre);

        JPanel gauche = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        gauche.setOpaque(false);
        if (logo != null) {
            gauche.add(new JLabel(new ImageIcon(logo.getScaledInstance(52, 52, Image.SCALE_SMOOTH))));
        }
        gauche.add(textes);

        JLabel intitule = new JLabel("Personnes jalouses");
        intitule.setFont(Theme.police(Font.BOLD, 12f));
        intitule.setForeground(Theme.TEXTE_DOUX);
        JPanel score = new JPanel(new BorderLayout());
        score.setOpaque(false);
        score.add(intitule, BorderLayout.NORTH);
        score.add(scoreValeur, BorderLayout.CENTER);
        score.add(scoreDetail, BorderLayout.SOUTH);
        PanneauCarte carteScore = new PanneauCarte(null, score);
        carteScore.setPreferredSize(new Dimension(220, 98));
        JPanel droite = new JPanel(new GridBagLayout());
        droite.setOpaque(false);
        droite.add(carteScore);

        PanneauDegrade bandeau = new PanneauDegrade(new BorderLayout());
        bandeau.setBorder(BorderFactory.createEmptyBorder(14, 18, 14, 18));
        bandeau.add(gauche, BorderLayout.WEST);
        bandeau.add(droite, BorderLayout.EAST);
        return bandeau;
    }

    /**
     * @return la barre d'actions : ouvrir, enregistrer, et l'action principale (résoudre)
     */
    private JPanel creerBarreOutils() {
        BoutonPlat boutonOuvrir = new BoutonPlat("Ouvrir un fichier", BoutonPlat.Variante.SECONDAIRE);
        boutonOuvrir.setToolTipText("Charge un fichier de description de groupe (.txt)");
        boutonOuvrir.addActionListener(e -> choisirEtOuvrir());
        boutonResoudre.addActionListener(e -> actionPrincipale());
        boutonSauvegarder.addActionListener(e -> sauvegarder());

        JPanel fichier = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        fichier.setOpaque(false);
        fichier.add(boutonOuvrir);
        fichier.add(boutonSauvegarder);
        JPanel action = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        action.setOpaque(false);
        action.add(boutonResoudre);

        JPanel barre = new JPanel(new BorderLayout());
        barre.setOpaque(false);
        barre.setBorder(BorderFactory.createEmptyBorder(6, 0, 10, 0));
        barre.add(fichier, BorderLayout.WEST);
        barre.add(action, BorderLayout.EAST);
        return barre;
    }

    /**
     * @param modele modèle du tableau
     * @return le tableau de l'affectation, mis en forme
     */
    private static JTable creerTable(ModeleTableAffectation modele) {
        JTable tableau = new JTable(modele);
        tableau.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        tableau.setDefaultRenderer(Object.class, new RenduCelluleAffectation(modele));
        tableau.setRowHeight(30);
        tableau.setShowVerticalLines(false);
        tableau.setGridColor(Theme.BORDURE);
        tableau.setIntercellSpacing(new Dimension(0, 1));
        tableau.setFillsViewportHeight(true);
        tableau.setBackground(Theme.CARTE);
        JTableHeader entete = tableau.getTableHeader();
        entete.setFont(Theme.police(Font.BOLD, 12f));
        entete.setForeground(Theme.TEXTE_DOUX);
        entete.setBackground(Theme.FOND);
        entete.setReorderingAllowed(false);
        entete.setPreferredSize(new Dimension(0, 32));
        return tableau;
    }

    /**
     * @return l'onglet montrant le graphe et le tableau de l'affectation, chacun dans une carte
     */
    private JPanel creerOngletAffectation() {
        JScrollPane defilement = new JScrollPane(table);
        defilement.setBorder(BorderFactory.createLineBorder(Theme.BORDURE));
        defilement.getViewport().setBackground(Theme.CARTE);
        JPanel contenuTable = new JPanel(new BorderLayout());
        contenuTable.setOpaque(false);
        contenuTable.add(defilement, BorderLayout.CENTER);

        JPanel legende = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        legende.setOpaque(false);
        legende.add(elementLegende(new PastilleCouleur(Theme.SEREINE, false), "pas jalouse"));
        legende.add(elementLegende(new PastilleCouleur(Theme.JALOUSE, false), "jalouse"));
        legende.add(elementLegende(new PastilleCouleur(Theme.RELATION, true), "ne s'aiment pas"));
        legende.add(elementLegende(new PastilleCouleur(Theme.JALOUSE, true), "est jalouse de (flèche)"));
        JLabel aide = new JLabel("Cliquez sur deux personnes pour échanger leurs chambres · survolez pour voir les préférences");
        aide.setFont(Theme.police(Font.PLAIN, 12f));
        aide.setForeground(Theme.TEXTE_DOUX);
        aide.setBorder(BorderFactory.createEmptyBorder(6, 14, 0, 0));
        JPanel bas = new JPanel(new BorderLayout());
        bas.setOpaque(false);
        bas.add(legende, BorderLayout.NORTH);
        bas.add(aide, BorderLayout.SOUTH);
        JPanel contenuGraphe = new JPanel(new BorderLayout());
        contenuGraphe.setOpaque(false);
        contenuGraphe.add(graphe, BorderLayout.CENTER);
        contenuGraphe.add(bas, BorderLayout.SOUTH);

        JSplitPane separation = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
                new PanneauCarte("Graphe des relations", contenuGraphe),
                new PanneauCarte("Qui a quelle chambre ?", contenuTable));
        separation.setResizeWeight(0.62);
        separation.setBorder(BorderFactory.createEmptyBorder());
        separation.setDividerSize(10);
        separation.setOpaque(false);
        if (separation.getUI() instanceof BasicSplitPaneUI) {
            BasicSplitPaneDivider separateur = ((BasicSplitPaneUI) separation.getUI()).getDivider();
            separateur.setBorder(BorderFactory.createEmptyBorder());
            separateur.setBackground(Theme.FOND);
        }
        JPanel onglet = new JPanel(new BorderLayout());
        onglet.setBackground(Theme.FOND);
        onglet.setBorder(BorderFactory.createEmptyBorder(10, 0, 4, 0));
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
        element.setFont(Theme.police(Font.PLAIN, 12f));
        element.setForeground(Theme.TEXTE);
        element.setIconTextGap(6);
        return element;
    }

    /**
     * @return l'onglet d'édition de la description du groupe, avec numéros de ligne
     */
    private JPanel creerOngletDescription() {
        BoutonPlat valider = new BoutonPlat("Charger ce groupe", BoutonPlat.Variante.PRINCIPAL);
        valider.setToolTipText("Vérifie la description ; en cas d'erreur, la ligne fautive est surlignée");
        valider.addActionListener(e -> chargerDepuisEditeur());
        JLabel explication = new JLabel("<html>Ordre : <b>personne(...)</b>, puis <b>chambre(...)</b>, puis "
                + "<b>deteste(p1,p2)</b>, puis <b>preferences(personne,ch1,ch2,...)</b>. "
                + "Une ligne par élément, terminée par un point.</html>");
        explication.setFont(Theme.police(Font.PLAIN, 13f));
        explication.setForeground(Theme.TEXTE_DOUX);

        JScrollPane defilement = new JScrollPane(editeur);
        defilement.getViewport().setBackground(Theme.CARTE);
        defilement.setRowHeaderView(new NumerosLignes(editeur));
        defilement.setBorder(BorderFactory.createLineBorder(Theme.BORDURE));
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        boutons.setOpaque(false);
        boutons.add(valider);
        JPanel contenu = new JPanel(new BorderLayout(0, 10));
        contenu.setOpaque(false);
        contenu.add(explication, BorderLayout.NORTH);
        contenu.add(defilement, BorderLayout.CENTER);
        contenu.add(boutons, BorderLayout.SOUTH);

        JPanel onglet = new JPanel(new BorderLayout());
        onglet.setBackground(Theme.FOND);
        onglet.setBorder(BorderFactory.createEmptyBorder(10, 0, 4, 0));
        onglet.add(new PanneauCarte("Description du groupe", contenu), BorderLayout.CENTER);
        return onglet;
    }

    /**
     * @return la barre d'état en bas de la fenêtre
     */
    private JPanel creerBarreBas() {
        JPanel barre = new JPanel(new BorderLayout());
        barre.setBackground(Theme.FOND);
        barre.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDURE),
                BorderFactory.createEmptyBorder(6, 16, 6, 16)));
        barre.add(barreEtat, BorderLayout.WEST);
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
            fenetre.setTitle("Organisation des chambres - " + fichier.getName());
            sousTitre.setText("Fichier : " + fichier.getName() + "  ·  " + descriptionGroupe());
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
            fenetre.setTitle("Organisation des chambres - groupe saisi");
            sousTitre.setText("Groupe saisi dans l'éditeur  ·  " + descriptionGroupe());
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
                + "prend sa chambre préférée encore libre.<br><br>" + resultat + "</body></html>",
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
                            + affectation.cout() + " personne(s) jalouse(s), en "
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
            boutonResoudre.setVariante(BoutonPlat.Variante.SECONDAIRE);
            boutonResoudre.setToolTipText("Affiche de nouveau la solution naïve, pour comparer");
        } else {
            boutonResoudre.setText(LIBELLE_RESOUDRE);
            boutonResoudre.setVariante(BoutonPlat.Variante.PRINCIPAL);
            boutonResoudre.setToolTipText("Cherche la répartition avec le moins de personnes jalouses");
        }
        if (affectation == null) {
            scoreValeur.setText("–");
            scoreValeur.setForeground(Theme.TEXTE_DOUX);
            scoreDetail.setText("aucun groupe chargé");
        } else {
            int cout = affectation.cout();
            int n = affectation.getGroupe().getNombrePersonnes();
            scoreValeur.setText(cout + " / " + n);
            scoreValeur.setForeground(cout == 0 ? Theme.SEREINE : Theme.JALOUSE);
            scoreDetail.setText("Rang moyen des chambres : " + Affichage.formaterRang(affectation.rangMoyen()));
            scoreDetail.setToolTipText("1 = chaque personne a sa chambre préférée ; plus c'est bas, mieux c'est");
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
     * Affiche un message d'erreur.
     *
     * @param titre   titre de la boîte de dialogue
     * @param message explication destinée à l'utilisateur
     */
    private void erreur(String titre, String message) {
        JOptionPane.showMessageDialog(fenetre, message, titre, JOptionPane.ERROR_MESSAGE);
    }
}
