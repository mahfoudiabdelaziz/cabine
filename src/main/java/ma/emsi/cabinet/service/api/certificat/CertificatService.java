package ma.emsi.cabinet.service.api.certificat;

import java.util.List;

import ma.emsi.cabinet.dto.request.certificat.CertificatCreateRequest;
import ma.emsi.cabinet.dto.request.certificat.CertificatFiltreRequest;
import ma.emsi.cabinet.dto.response.certificat.CertificatDto;
import ma.emsi.cabinet.dto.response.certificat.ConsultationOptionDto;
import ma.emsi.cabinet.dto.response.certificat.PatientOptionDto;

/** Certificats médicaux : réservés au médecin (secret médical). */
public interface CertificatService {

    /** Rédige un certificat daté du jour, au nom du médecin connecté. */
    CertificatDto creer(CertificatCreateRequest demande);

    /** Annule un certificat (seul le médecin qui l'a rédigé le peut). Le certificat reste visible, marqué annulé. */
    CertificatDto annuler(long idCertificat, String motif);

    CertificatDto trouver(long idCertificat);

    List<CertificatDto> lister(CertificatFiltreRequest filtre);

    /** Patients proposés dans le formulaire (50 au plus). */
    List<PatientOptionDto> rechercherPatients(String texte);

    /** Consultations du patient, pour relier le certificat à l'une d'elles. */
    List<ConsultationOptionDto> consultationsDuPatient(long idPatient);
}
