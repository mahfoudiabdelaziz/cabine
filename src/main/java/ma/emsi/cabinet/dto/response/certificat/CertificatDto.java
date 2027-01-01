package ma.emsi.cabinet.dto.response.certificat;

import java.time.LocalDate;
import java.time.LocalDateTime;

import ma.emsi.cabinet.model.entity.certificat.TypeCertificat;

/** Certificat tel qu'affiché et imprimé. */
public record CertificatDto(long id, String numero, TypeCertificat type, String typeLibelle,
                            long idPatient, String nomPatient, String cinPatient, LocalDate dateNaissancePatient,
                            String sexePatient, String nomMedecin, Long idConsultation, LocalDateTime dateConsultation,
                            LocalDate dateEmission, LocalDate dateDebut, LocalDate dateFin, Integer nombreJours,
                            String observations, String statut, String motifAnnulation) {

    public boolean annule() {
        return "ANNULE".equals(statut);
    }
}
