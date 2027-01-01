package ma.emsi.cabinet.dto.request.certificat;

import java.time.LocalDate;

/** Filtre de la liste : période d'émission (obligatoire) et texte facultatif (numéro, nom ou CIN du patient). */
public record CertificatFiltreRequest(LocalDate debut, LocalDate fin, String recherche) {
}
