package ma.emsi.cabinet.repository.api.consultation;

import java.util.List;

import ma.emsi.cabinet.model.entity.consultation.Consultation;

/** Persistance des consultations. Pas de suppression physique (cahier des charges). */
public interface ConsultationRepo {

    Consultation findById(Long id);

    /** Lit et verrouille la consultation jusqu'à la fin de la transaction (SELECT ... FOR UPDATE). */
    Consultation findByIdForUpdate(Long id);

    /** Historique d'un dossier, de la plus récente à la plus ancienne. */
    List<Consultation> findByDossierId(Long dossierId);

    boolean existsByRdvId(Long rdvId);

    /** @throws ma.emsi.cabinet.exception.DuplicateEntryException si le RDV est déjà lié (UNIQUE rdv_id) */
    Consultation save(Consultation consultation);

    /** Modifie date et observation seulement si la consultation est encore en BROUILLON. */
    boolean updateBrouillon(Consultation consultation);

    /** Passe BROUILLON -> VALIDEE ; retourne false si elle était déjà validée. */
    boolean valider(Long consultationId);
}
