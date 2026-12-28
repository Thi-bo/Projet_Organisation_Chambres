package fr.univpariscite.chambres.fichier;

/**
 * Erreur détectée dans le contenu d'un fichier de description de groupe.
 * Le message est destiné à l'utilisateur et indique la ligne fautive.
 */
public class FormatFichierException extends Exception {

    /** Identifiant de sérialisation. */
    private static final long serialVersionUID = 1L;

    /** Numéro de la ligne fautive (à partir de 1), ou 0 si l'erreur concerne le fichier entier. */
    private final int numeroLigne;

    /**
     * @param numeroLigne numéro de la ligne fautive (à partir de 1), ou 0 si l'erreur concerne le fichier entier
     * @param explication description du problème, compréhensible par un non-informaticien
     */
    public FormatFichierException(int numeroLigne, String explication) {
        super(numeroLigne > 0 ? "Ligne " + numeroLigne + " : " + explication : explication);
        this.numeroLigne = numeroLigne;
    }

    /**
     * @return le numéro de la ligne fautive, ou 0 si l'erreur concerne le fichier entier
     */
    public int getNumeroLigne() {
        return numeroLigne;
    }
}
