package ma.emsi.cabinet.service.api;

import ma.emsi.cabinet.model.entity.RendezVous;
import ma.emsi.cabinet.dto.response.RendezVousDTO;
import ma.emsi.cabinet.dto.response.RendezVousPatientDto;
import ma.emsi.cabinet.dto.response.SalleAttenteDto;

import java.time.LocalDateTime;
import java.util.List;

public interface IRendezVousService {

    boolean estDisponible(
            long idMedecin,
            LocalDateTime debut,
            LocalDateTime fin
    );

    void planifier(RendezVous rdv);

    boolean deplacer(
            long idRdv,
            LocalDateTime debut,
            LocalDateTime fin
    );

    boolean enregistrerArrivee(long idRdv);

    List<RendezVous> afficherFileAttente();

    SalleAttenteDto lireSalle();

    int compterEnAttente();

    boolean commencerConsultation(long idRdv);

    boolean confirmer(long idRdv);

    boolean annuler(long idRdv);

    void planifierDTO(RendezVousDTO dto);

    List<RendezVousDTO> listerRendezVous();

    List<RendezVousPatientDto> listerParPatient(long idPatient);

    List<RendezVousDTO> listerFileAttente();

    // PATIENT ABSENT
    boolean marquerAbsent(long idRdv);

    // TERMINER UNE CONSULTATION
    boolean terminerConsultation(long idRdv);
}
