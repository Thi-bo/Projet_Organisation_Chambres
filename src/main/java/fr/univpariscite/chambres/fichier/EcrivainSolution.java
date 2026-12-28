package fr.univpariscite.chambres.fichier;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;

import fr.univpariscite.chambres.modele.Affectation;
import fr.univpariscite.chambres.modele.Groupe;

/**
 * Enregistre un groupe et une affectation dans un fichier texte, au format lu par
 * {@link LecteurGroupe}, suivi d'une ligne {@code affectation(personne,chambre).} par personne.
 */
public final class EcrivainSolution {

    /**
     * Classe utilitaire : pas d'instance.
     */
    private EcrivainSolution() {
    }

    /**
     * Enregistre la solution dans un fichier (créé ou remplacé).
     *
     * @param affectation affectation à enregistrer
     * @param chemin      chemin du fichier de destination
     * @throws IOException si le fichier ne peut pas être créé ou écrit
     */
    public static void sauvegarder(Affectation affectation, String chemin) throws IOException {
        try (Writer sortie = new BufferedWriter(new FileWriter(chemin, StandardCharsets.UTF_8))) {
            ecrire(affectation, sortie);
        }
    }

    /**
     * Écrit la solution dans un flux de caractères.
     *
     * @param affectation affectation à écrire
     * @param sortie      flux de destination (il n'est pas fermé)
     * @throws IOException en cas d'erreur d'écriture
     */
    public static void ecrire(Affectation affectation, Writer sortie) throws IOException {
        Groupe groupe = affectation.getGroupe();
        int n = groupe.getNombrePersonnes();
        for (String personne : groupe.getPersonnes()) {
            ecrireLigne(sortie, "personne(" + personne + ").");
        }
        for (String chambre : groupe.getChambres()) {
            ecrireLigne(sortie, "chambre(" + chambre + ").");
        }
        for (int[] relation : groupe.getRelations()) {
            ecrireLigne(sortie, "deteste(" + groupe.getNomPersonne(relation[0]) + ","
                    + groupe.getNomPersonne(relation[1]) + ").");
        }
        for (int p = 0; p < n; p++) {
            StringBuilder ligne = new StringBuilder("preferences(").append(groupe.getNomPersonne(p));
            for (int chambre : groupe.getOrdrePreferences(p)) {
                ligne.append(',').append(groupe.getNomChambre(chambre));
            }
            ecrireLigne(sortie, ligne.append(").").toString());
        }
        for (int p = 0; p < n; p++) {
            ecrireLigne(sortie, "affectation(" + groupe.getNomPersonne(p) + ","
                    + groupe.getNomChambre(affectation.getChambre(p)) + ").");
        }
        sortie.flush();
    }

    /**
     * @param sortie flux de destination
     * @param ligne  texte de la ligne, sans fin de ligne
     * @throws IOException en cas d'erreur d'écriture
     */
    private static void ecrireLigne(Writer sortie, String ligne) throws IOException {
        sortie.write(ligne);
        sortie.write(System.lineSeparator());
    }
}
