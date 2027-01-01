package ma.emsi.cabinet.controller.dentaire;

import java.util.List;

import ma.emsi.cabinet.dto.request.dentaire.EtatDentRequest;
import ma.emsi.cabinet.dto.request.dentaire.EtatFaceRequest;
import ma.emsi.cabinet.dto.response.dentaire.ActeDentDto;
import ma.emsi.cabinet.dto.response.dentaire.DentDto;
import ma.emsi.cabinet.dto.response.dentaire.PatientDentaireDto;
import ma.emsi.cabinet.dto.response.dentaire.SchemaDentaireDto;
import ma.emsi.cabinet.model.entity.dentaire.EtatDent;
import ma.emsi.cabinet.model.entity.dentaire.EtatFace;
import ma.emsi.cabinet.model.entity.dentaire.Face;
import ma.emsi.cabinet.service.api.dentaire.SchemaDentaireService;

/** Contrôleur de l'écran « Schéma dentaire » (Abdelaziz) : traduit les actions de la vue en requêtes au service. */
public class SchemaDentaireController {

    private final SchemaDentaireService service;

    public SchemaDentaireController(SchemaDentaireService service) {
        this.service = service;
    }

    public List<PatientDentaireDto> patients(String recherche) {
        return service.rechercherPatients(recherche);
    }

    public SchemaDentaireDto schema(long idPatient) {
        return service.schema(idPatient);
    }

    public SchemaDentaireDto schemaDuDossier(long idDossier) {
        return service.schemaDuDossier(idDossier);
    }

    public DentDto changerEtatDent(long idPatient, int dent, EtatDent etat, String remarque) {
        return service.changerEtatDent(new EtatDentRequest(idPatient, dent, etat, remarque));
    }

    public DentDto changerEtatFace(long idPatient, int dent, Face face, EtatFace etat, String remarque) {
        return service.changerEtatFace(new EtatFaceRequest(idPatient, dent, face, etat, remarque));
    }

    public List<ActeDentDto> historique(long idPatient, int dent) {
        return service.historique(idPatient, dent);
    }
}
