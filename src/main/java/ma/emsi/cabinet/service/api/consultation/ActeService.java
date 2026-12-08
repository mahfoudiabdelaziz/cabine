package ma.emsi.cabinet.service.api.consultation;

import java.util.List;

import ma.emsi.cabinet.dto.request.consultation.ActeRequest;
import ma.emsi.cabinet.dto.response.consultation.ActeDto;

/** Cas d'utilisation : gérer le référentiel des actes et leurs tarifs (BF-22). Réservé au médecin. */
public interface ActeService {

    List<ActeDto> listerTous();

    List<ActeDto> listerActifs();

    ActeDto creer(ActeRequest request);

    /** Le nouveau tarif ne change pas les interventions déjà enregistrées (prix copié, CA-22). */
    ActeDto modifier(ActeRequest request);

    ActeDto changerActivation(Long acteId, boolean actif);
}
