package ma.emsi.cabinet.dto.response;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/** État lu à l'heure du serveur MySQL. L'ordre des patients ne dépend pas de l'heure prévue. */
public record SalleAttenteDto(LocalDateTime heureServeur, List<Passage> passages) {
    public enum Etat { ATTENTE, EN_COURS, TERMINE, A_VERIFIER }

    public record Passage(long idRdv, long idMedecin, String patient, String medecin,
                          LocalDateTime debut, LocalDateTime arrivee, LocalDateTime cloture,
                          String statut, Boolean sansRdv, Long dossierId, Long consultationId) {
        public Etat etat(LocalDateTime maintenant) {
            return switch (statut) {
                case "EN_COURS" -> Etat.EN_COURS;
                case "TERMINE" -> Etat.TERMINE;
                case "ARRIVE" -> arrivee != null && !arrivee.isAfter(maintenant)
                        && arrivee.toLocalDate().equals(maintenant.toLocalDate())
                        ? Etat.ATTENTE : Etat.A_VERIFIER;
                default -> throw new IllegalArgumentException("Statut hors salle d’attente");
            };
        }

        public long minutesAttente(LocalDateTime maintenant) {
            return arrivee == null ? 0 : Math.max(0, Duration.between(arrivee, maintenant).toMinutes());
        }

        public String typePassage() {
            if (sansRdv == null) return "Non précisé";
            return sansRdv ? "Sans RDV" : "Avec RDV";
        }
    }

    public SalleAttenteDto {
        passages = passages.stream().sorted(Comparator
                .comparing(Passage::arrivee, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparingLong(Passage::idRdv)).toList();
    }

    /** Le filtre de la secrétaire porte uniquement sur les lignes déjà autorisées par le service. */
    public List<Passage> liste(Etat etat, long medecin) {
        return passages.stream().filter(p -> medecin == 0 || p.idMedecin() == medecin)
                .filter(p -> p.etat(heureServeur) == etat).toList();
    }

    public Passage suivant(long medecin) {
        if (medecin <= 0 || !liste(Etat.EN_COURS, medecin).isEmpty()) return null;
        return liste(Etat.ATTENTE, medecin).stream().findFirst().orElse(null);
    }
}
