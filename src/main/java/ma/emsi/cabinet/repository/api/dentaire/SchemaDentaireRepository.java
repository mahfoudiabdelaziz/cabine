package ma.emsi.cabinet.repository.api.dentaire;

import java.util.List;

import ma.emsi.cabinet.model.entity.dentaire.EtatDentPatient;
import ma.emsi.cabinet.model.entity.dentaire.EtatFacePatient;

/**
 * États enregistrés du schéma dentaire (tables dents_patient et faces_dent).
 * Seules les dents et les faces notées par le médecin ont une ligne : les autres sont présentes et saines.
 */
public interface SchemaDentaireRepository {

    List<EtatDentPatient> etatsDents(long idPatient);

    List<EtatFacePatient> etatsFaces(long idPatient);

    /** Crée ou remplace l'état de la dent (une ligne par patient et par dent). */
    void enregistrerEtatDent(EtatDentPatient etat);

    /** Crée ou remplace le constat sur la face (une ligne par patient, dent et face). */
    void enregistrerEtatFace(EtatFacePatient etat);

    /** Efface les constats de toutes les faces d'une dent (dent marquée absente). */
    int effacerFaces(long idPatient, int dent);
}
