package fr.univpariscite.chambres.fichier;

import java.io.BufferedReader;
import java.io.FileNotFoundException;
import java.io.FileReader;
import java.io.IOException;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import fr.univpariscite.chambres.modele.Groupe;

/**
 * Lit la description d'un groupe dans un fichier texte et vérifie qu'elle est correcte.
 *
 * <p>Format attendu, dans cet ordre (les lignes vides sont ignorées) :</p>
 * <pre>
 * personne(nom).                       une ligne par personne
 * chambre(nom).                        une ligne par chambre
 * deteste(personne1,personne2).        une ligne par relation (facultatif)
 * preferences(personne,ch1,ch2,...).   une ligne par personne
 * </pre>
 * <p>Au premier problème rencontré, la lecture s'arrête et une
 * {@link FormatFichierException} indique la ligne et la cause.</p>
 */
public class LecteurGroupe {

    /** Noms autorisés pour les personnes et les chambres : lettres non accentuées et chiffres. */
    private static final Pattern NOM_VALIDE = Pattern.compile("[A-Za-z0-9]+");
    /** Rappel de l'ordre attendu, inclus dans les messages d'erreur. */
    private static final String RAPPEL_ORDRE =
            "l'ordre attendu est : personnes, puis chambres, puis « deteste », puis « preferences »";

    /**
     * Les quatre sortes de lignes, dans l'ordre où elles doivent apparaître.
     */
    private enum Section {
        /** Déclaration d'une personne. */
        PERSONNE("personne", 1),
        /** Déclaration d'une chambre. */
        CHAMBRE("chambre", 1),
        /** Relation « ne s'aiment pas ». */
        DETESTE("deteste", 2),
        /** Préférences d'une personne (le nombre de paramètres dépend du groupe). */
        PREFERENCES("preferences", -1);

        /** Mot clé en début de ligne. */
        private final String motCle;
        /** Nombre de paramètres attendus, ou -1 s'il dépend du nombre de personnes. */
        private final int nombreParametres;

        /**
         * @param motCle           mot clé en début de ligne
         * @param nombreParametres nombre de paramètres attendus, ou -1 s'il dépend du nombre de personnes
         */
        Section(String motCle, int nombreParametres) {
            this.motCle = motCle;
            this.nombreParametres = nombreParametres;
        }

        /**
         * @param motCle mot lu en début de ligne
         * @return la section correspondante, ou {@code null} si le mot n'est pas reconnu
         */
        static Section depuisMotCle(String motCle) {
            for (Section section : values()) {
                if (section.motCle.equals(motCle)) {
                    return section;
                }
            }
            return null;
        }
    }

    /** Noms des personnes lues. */
    private final List<String> personnes = new ArrayList<>();
    /** Noms des chambres lues. */
    private final List<String> chambres = new ArrayList<>();
    /** Groupe construit dès que personnes et chambres sont connues ({@code null} avant). */
    private Groupe groupe;
    /** Section de la dernière ligne lue ({@code null} avant la première). */
    private Section sectionCourante;
    /** Numéro de la ligne en cours de lecture. */
    private int numeroLigne;

    /**
     * Constructeur privé : utiliser les méthodes statiques {@code lire}.
     */
    private LecteurGroupe() {
    }

    /**
     * Lit et vérifie un fichier de description de groupe.
     *
     * @param chemin chemin (relatif ou absolu) du fichier
     * @return le groupe décrit, avec relations et préférences complètes
     * @throws FileNotFoundException  si le fichier n'existe pas ou ne peut pas être ouvert
     * @throws IOException            en cas d'erreur de lecture
     * @throws FormatFichierException si le contenu ne respecte pas le format
     */
    public static Groupe lire(String chemin) throws IOException, FormatFichierException {
        try (Reader lecteur = new FileReader(chemin, StandardCharsets.UTF_8)) {
            return lire(lecteur);
        }
    }

    /**
     * Lit et vérifie une description de groupe depuis un flux de caractères.
     *
     * @param source flux à lire (il n'est pas fermé)
     * @return le groupe décrit, avec relations et préférences complètes
     * @throws IOException            en cas d'erreur de lecture
     * @throws FormatFichierException si le contenu ne respecte pas le format
     */
    public static Groupe lire(Reader source) throws IOException, FormatFichierException {
        LecteurGroupe lecteur = new LecteurGroupe();
        BufferedReader tampon = new BufferedReader(source);
        String ligne = tampon.readLine();
        while (ligne != null) {
            lecteur.numeroLigne++;
            lecteur.traiterLigne(ligne);
            ligne = tampon.readLine();
        }
        return lecteur.terminer();
    }

    /**
     * Analyse une ligne : syntaxe, ordre des sections puis contenu.
     *
     * @param brute ligne telle que lue dans le fichier
     * @throws FormatFichierException si la ligne est incorrecte
     */
    private void traiterLigne(String brute) throws FormatFichierException {
        String ligne = brute.strip();
        if (ligne.isEmpty()) {
            return;
        }
        if (!ligne.endsWith(".")) {
            throw erreur("il manque le point « . » à la fin de la ligne.");
        }
        String contenu = ligne.substring(0, ligne.length() - 1).strip();
        int ouvrante = contenu.indexOf('(');
        if (ouvrante < 0 || !contenu.endsWith(")")) {
            throw erreur("la ligne doit avoir la forme  motclé(...).  par exemple  personne(Alice).");
        }
        String motCle = contenu.substring(0, ouvrante).strip();
        Section section = Section.depuisMotCle(motCle);
        if (section == null) {
            throw erreur("« " + motCle + " » n'est pas un élément reconnu. "
                    + "Les seuls éléments possibles sont : personne, chambre, deteste, preferences.");
        }
        String[] parametres = lireParametres(contenu.substring(ouvrante + 1, contenu.length() - 1));
        verifierOrdre(section);
        switch (section) {
            case PERSONNE -> ajouterNom(personnes, parametres, "personne");
            case CHAMBRE -> ajouterNom(chambres, parametres, "chambre");
            case DETESTE -> ajouterRelation(parametres);
            case PREFERENCES -> ajouterPreferences(parametres);
            default -> throw new IllegalStateException("Section inconnue : " + section);
        }
    }

    /**
     * Découpe et vérifie la liste des paramètres situés entre les parenthèses.
     *
     * @param texte texte entre les parenthèses
     * @return les paramètres, sans espaces autour
     * @throws FormatFichierException si un paramètre est vide ou contient des caractères interdits
     */
    private String[] lireParametres(String texte) throws FormatFichierException {
        String[] parametres = texte.split(",", -1);
        for (int i = 0; i < parametres.length; i++) {
            parametres[i] = parametres[i].strip();
            if (parametres[i].isEmpty()) {
                throw erreur("un nom est manquant entre les parenthèses (nom vide ou virgule en trop).");
            }
            if (!NOM_VALIDE.matcher(parametres[i]).matches()) {
                throw erreur("le nom « " + parametres[i] + " » est invalide : un nom ne doit contenir "
                        + "que des lettres sans accent et des chiffres (pas d'espace ni de symbole).");
            }
        }
        return parametres;
    }

    /**
     * Vérifie que la section de la ligne respecte l'ordre imposé, et construit le groupe
     * au moment où l'on quitte la déclaration des personnes et des chambres.
     *
     * @param section section de la ligne courante
     * @throws FormatFichierException si l'ordre n'est pas respecté ou si le groupe est incohérent
     */
    private void verifierOrdre(Section section) throws FormatFichierException {
        if (sectionCourante != null && section.ordinal() < sectionCourante.ordinal()) {
            throw erreur("la ligne « " + section.motCle + " » arrive trop tard : " + RAPPEL_ORDRE + ".");
        }
        if (section == Section.CHAMBRE && personnes.isEmpty()) {
            throw erreur("une chambre est déclarée avant toute personne : " + RAPPEL_ORDRE + ".");
        }
        if (section.ordinal() >= Section.DETESTE.ordinal() && groupe == null) {
            construireGroupe(numeroLigne);
        }
        sectionCourante = section;
    }

    /**
     * Crée le groupe une fois toutes les personnes et chambres lues.
     *
     * @param ligne numéro de ligne à indiquer en cas d'erreur (0 pour la fin du fichier)
     * @throws FormatFichierException s'il manque des personnes ou des chambres, ou si leurs nombres diffèrent
     */
    private void construireGroupe(int ligne) throws FormatFichierException {
        if (personnes.isEmpty()) {
            throw new FormatFichierException(ligne, "aucune personne n'a été déclarée avant cette ligne : "
                    + RAPPEL_ORDRE + ".");
        }
        if (chambres.isEmpty()) {
            throw new FormatFichierException(ligne, "aucune chambre n'a été déclarée avant cette ligne : "
                    + RAPPEL_ORDRE + ".");
        }
        if (personnes.size() != chambres.size()) {
            throw new FormatFichierException(ligne, "il doit y avoir autant de chambres que de personnes, "
                    + "or le fichier déclare " + personnes.size() + " personne(s) et "
                    + chambres.size() + " chambre(s) (rappel : " + RAPPEL_ORDRE + ").");
        }
        groupe = new Groupe(personnes, chambres);
    }

    /**
     * Traite une ligne {@code personne(...)} ou {@code chambre(...)}.
     *
     * @param noms       liste où ajouter le nom
     * @param parametres paramètres de la ligne
     * @param genre      « personne » ou « chambre », pour les messages
     * @throws FormatFichierException si le nombre de paramètres est faux ou si le nom est déjà déclaré
     */
    private void ajouterNom(List<String> noms, String[] parametres, String genre) throws FormatFichierException {
        verifierNombreParametres(parametres, 1, "le nom de la " + genre);
        String nom = parametres[0];
        if (noms.contains(nom)) {
            throw erreur("la " + genre + " « " + nom + " » est déclarée une deuxième fois.");
        }
        noms.add(nom);
    }

    /**
     * Traite une ligne {@code deteste(p1,p2)}.
     *
     * @param parametres paramètres de la ligne
     * @throws FormatFichierException si une personne est inconnue, si p1 = p2 ou si la relation existe déjà
     */
    private void ajouterRelation(String[] parametres) throws FormatFichierException {
        verifierNombreParametres(parametres, 2, "les noms des deux personnes qui se détestent");
        int p1 = personneConnue(parametres[0]);
        int p2 = personneConnue(parametres[1]);
        if (p1 == p2) {
            throw erreur("une personne ne peut pas se détester elle-même (« " + parametres[0] + " »).");
        }
        if (groupe.enConflit(p1, p2)) {
            throw erreur("la relation entre « " + parametres[0] + " » et « " + parametres[1]
                    + " » est déjà indiquée plus haut (deteste(A,B) et deteste(B,A) sont équivalents).");
        }
        groupe.ajouterConflit(p1, p2);
    }

    /**
     * Traite une ligne {@code preferences(p,c1,...,cn)}.
     *
     * @param parametres paramètres de la ligne
     * @throws FormatFichierException si la personne ou une chambre est inconnue, si une chambre est
     *                                répétée ou si les préférences de la personne sont déjà données
     */
    private void ajouterPreferences(String[] parametres) throws FormatFichierException {
        int n = groupe.getNombrePersonnes();
        verifierNombreParametres(parametres, n + 1, "le nom de la personne puis les " + n + " chambres");
        int personne = personneConnue(parametres[0]);
        if (groupe.aDesPreferences(personne)) {
            throw erreur("les préférences de « " + parametres[0] + " » sont données une deuxième fois.");
        }
        int[] ordre = new int[n];
        boolean[] dejaCitee = new boolean[n];
        for (int i = 0; i < n; i++) {
            String nomChambre = parametres[i + 1];
            int chambre = groupe.indexChambre(nomChambre);
            if (chambre < 0) {
                throw erreur("la chambre « " + nomChambre + " » n'a pas été déclarée avec chambre(" + nomChambre + ").");
            }
            if (dejaCitee[chambre]) {
                throw erreur("la chambre « " + nomChambre + " » apparaît plusieurs fois dans les préférences de « "
                        + parametres[0] + " ».");
            }
            dejaCitee[chambre] = true;
            ordre[i] = chambre;
        }
        groupe.definirPreferences(personne, ordre);
    }

    /**
     * @param parametres paramètres lus
     * @param attendu    nombre de paramètres attendus
     * @param description ce qui est attendu entre les parenthèses, pour le message
     * @throws FormatFichierException si le nombre de paramètres est différent de celui attendu
     */
    private void verifierNombreParametres(String[] parametres, int attendu, String description)
            throws FormatFichierException {
        if (parametres.length != attendu) {
            throw erreur("il faut indiquer entre les parenthèses " + description + ", soit " + attendu
                    + " nom(s) séparé(s) par des virgules, mais la ligne en contient " + parametres.length + ".");
        }
    }

    /**
     * @param nom nom de personne lu
     * @return l'indice de la personne
     * @throws FormatFichierException si aucune personne ne porte ce nom
     */
    private int personneConnue(String nom) throws FormatFichierException {
        int index = groupe.indexPersonne(nom);
        if (index < 0) {
            throw erreur("la personne « " + nom + " » n'a pas été déclarée avec personne(" + nom + ").");
        }
        return index;
    }

    /**
     * Vérifications finales, une fois tout le fichier lu.
     *
     * @return le groupe complet
     * @throws FormatFichierException si le fichier est vide ou si des préférences manquent
     */
    private Groupe terminer() throws FormatFichierException {
        if (sectionCourante == null) {
            throw new FormatFichierException(0, "le fichier est vide.");
        }
        if (groupe == null) {
            construireGroupe(0);
        }
        List<String> manquantes = groupe.personnesSansPreferences();
        if (!manquantes.isEmpty()) {
            throw new FormatFichierException(0, "les préférences de " + String.join(", ", manquantes)
                    + " ne sont pas indiquées (il faut une ligne preferences(...) par personne).");
        }
        return groupe;
    }

    /**
     * @param explication description du problème
     * @return une exception portant le numéro de la ligne courante
     */
    private FormatFichierException erreur(String explication) {
        return new FormatFichierException(numeroLigne, explication);
    }
}
