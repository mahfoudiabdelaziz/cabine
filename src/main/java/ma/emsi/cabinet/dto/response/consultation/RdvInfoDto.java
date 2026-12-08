package ma.emsi.cabinet.dto.response.consultation;

/** État d'un rendez-vous lu dans le module Rendez-vous : dossier du patient, médecin prévu, statut. */
public record RdvInfoDto(Long id, Long dossierId, Long medecinId, String statut) {
}
