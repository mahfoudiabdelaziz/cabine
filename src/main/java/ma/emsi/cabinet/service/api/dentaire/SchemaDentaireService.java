package ma.emsi.cabinet.service.api.dentaire;

import java.util.List;

import ma.emsi.cabinet.dto.request.dentaire.EtatDentRequest;
import ma.emsi.cabinet.dto.request.dentaire.EtatFaceRequest;
import ma.emsi.cabinet.dto.response.dentaire.ActeDentDto;
import ma.emsi.cabinet.dto.response.dentaire.DentDto;
import ma.emsi.cabinet.dto.response.dentaire.PatientDentaireDto;
import ma.emsi.cabinet.dto.response.dentaire.SchemaDentaireDto;

/** Schéma dentaire d'un patient (Abdelaziz). Réservé au médecin. */
public interface SchemaDentaireService {

    /** Patients proposés à la recherche (nom, prénom, CIN ou téléphone). */
    List<PatientDentaireDto> rechercherPatients(String texte);

    /** Les 32 dents du patient avec leur état et l'état de chacune de leurs cinq faces. */
    SchemaDentaireDto schema(long idPatient);

    /** Schéma du patient d'un dossier médical : utilisé par l'écran Consultations. */
    SchemaDentaireDto schemaDuDossier(long idDossier);

    /** Change l'état global d'une dent ; une dent marquée absente perd ses constats de faces. */
    DentDto changerEtatDent(EtatDentRequest requete);

    /** Note l'état d'une face (carie, obturation…) ; interdit sur une dent absente. */
    DentDto changerEtatFace(EtatFaceRequest requete);

    /** Actes réalisés sur cette dent pendant les consultations, du plus récent au plus ancien. */
    List<ActeDentDto> historique(long idPatient, int dent);
}
