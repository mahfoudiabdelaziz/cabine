package ma.emsi.cabinet.repository.api;

import ma.emsi.cabinet.model.entity.RendezVous;
import java.time.LocalDateTime;
import java.util.List;

public interface IRendezVousRepository {

    void ajouter(RendezVous rdv);

    List<RendezVous> afficherTous();

    boolean confirmer(long idRdv);

    boolean annuler(long idRdv);

    boolean deplacer(
            long idRdv,
            LocalDateTime debut,
            LocalDateTime fin
    );

    boolean existeChevauchement(
            long idMedecin,
            LocalDateTime debut,
            LocalDateTime fin,
            long idExclu
    );

    // FILE D'ATTENTE

    boolean enregistrerArrivee(long idRdv);

    List<RendezVous> afficherFileAttente();

    boolean commencerConsultation(long idRdv, long medecinConnecte);

    // PATIENT ABSENT

    boolean marquerAbsent(long idRdv);

}
