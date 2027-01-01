package ma.emsi.cabinet.controller.certificat;

import java.time.LocalDate;
import java.util.List;
import java.util.Properties;

import ma.emsi.cabinet.dto.request.certificat.CertificatCreateRequest;
import ma.emsi.cabinet.dto.request.certificat.CertificatFiltreRequest;
import ma.emsi.cabinet.dto.response.certificat.CertificatDto;
import ma.emsi.cabinet.dto.response.certificat.ConsultationOptionDto;
import ma.emsi.cabinet.dto.response.certificat.EnteteCabinetDto;
import ma.emsi.cabinet.dto.response.certificat.PatientOptionDto;
import ma.emsi.cabinet.model.entity.certificat.TypeCertificat;
import ma.emsi.cabinet.service.api.certificat.CertificatService;

/** Contrôleur de l'écran « Certificats » (Abdelaziz). */
public class CertificatController {

    private final CertificatService service;
    private final EnteteCabinetDto entete;

    public CertificatController(CertificatService service, Properties configuration) {
        this.service = service;
        this.entete = new EnteteCabinetDto(
                valeur(configuration, "cabinet.nom", "Cabinet dentaire DentalSoft"),
                valeur(configuration, "cabinet.adresse", ""),
                valeur(configuration, "cabinet.telephone", ""),
                valeur(configuration, "cabinet.ville", "Rabat"));
    }

    public CertificatDto creer(long idPatient, Long idConsultation, TypeCertificat type, LocalDate dateDebut,
                               Integer nombreJours, String observations) {
        return service.creer(new CertificatCreateRequest(idPatient, idConsultation, type, dateDebut, nombreJours,
                observations));
    }

    public CertificatDto annuler(long idCertificat, String motif) {
        return service.annuler(idCertificat, motif);
    }

    public CertificatDto detail(long idCertificat) {
        return service.trouver(idCertificat);
    }

    public List<CertificatDto> lister(LocalDate debut, LocalDate fin, String recherche) {
        return service.lister(new CertificatFiltreRequest(debut, fin, recherche));
    }

    public List<PatientOptionDto> patients(String recherche) {
        return service.rechercherPatients(recherche);
    }

    public List<ConsultationOptionDto> consultations(long idPatient) {
        return service.consultationsDuPatient(idPatient);
    }

    /** En-tête imprimé : nom, adresse, téléphone et ville du cabinet (application.properties). */
    public EnteteCabinetDto entete() {
        return entete;
    }

    private static String valeur(Properties p, String cle, String defaut) {
        String v = p == null ? null : p.getProperty(cle);
        return v == null || v.isBlank() ? defaut : v.strip();
    }
}
