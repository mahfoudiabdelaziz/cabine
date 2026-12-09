package ma.emsi.cabinet.repository.api;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Lectures du tableau de bord (module d'Aya).
 * Les requêtes portent sur les tables des autres modules (patient, dossier_medical, rdv, consultation, paiement) :
 * voir le « contrat SQL » du README.
 */
public interface DashboardRepository {

    Statistiques lire(LocalDateTime debutInclus, LocalDateTime finExclue);

    record Statistiques(long patientsActifs, long rendezVous, long patientsRecus, long consultations,
                        BigDecimal recettes, List<Ligne> listeRendezVous, List<Ligne> fileAttente) {
    }

    record Ligne(long id, long patientId, String patient, LocalDateTime heure, String statut) {
    }
}
