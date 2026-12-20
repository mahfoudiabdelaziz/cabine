package ma.emsi.cabinet.model.entity.certificat;

import java.time.LocalDateTime;

/** Certificat lu avec les informations du patient, du médecin et de la consultation (jointures SQL). */
public record CertificatDetaille(Certificat certificat, PatientReference patient, String nomMedecin,
                                 LocalDateTime dateConsultation) {
}
