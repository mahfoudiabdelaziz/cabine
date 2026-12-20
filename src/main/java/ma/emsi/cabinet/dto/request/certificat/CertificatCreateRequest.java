package ma.emsi.cabinet.dto.request.certificat;

import java.time.LocalDate;

import ma.emsi.cabinet.model.entity.certificat.TypeCertificat;

/**
 * Saisie d'un nouveau certificat. Le médecin est l'utilisateur connecté et la date du certificat est celle du jour :
 * ni l'un ni l'autre ne se saisit.
 *
 * @param idConsultation consultation à l'origine du certificat, ou null
 * @param dateDebut      premier jour couvert (repos, dispense), sinon null
 * @param nombreJours    durée en jours (repos, dispense), sinon null
 */
public record CertificatCreateRequest(long idPatient, Long idConsultation, TypeCertificat type,
                                      LocalDate dateDebut, Integer nombreJours, String observations) {
}
