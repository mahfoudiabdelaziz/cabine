package ma.emsi.cabinet.dto.response;

import java.time.LocalDateTime;

public record IndisponibiliteDTO(long id, long idMedecin,
                                LocalDateTime debut, LocalDateTime fin,
                                String motif) {
    public boolean chevauche(LocalDateTime d, LocalDateTime f) {
        return debut.isBefore(f) && fin.isAfter(d);
    }
}
