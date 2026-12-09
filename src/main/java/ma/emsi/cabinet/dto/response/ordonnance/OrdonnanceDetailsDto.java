package ma.emsi.cabinet.dto.response.ordonnance;

import java.time.LocalDate;
import java.util.List;

/** Ordonnance complète renvoyée aux écrans (liste, aperçu, impression). */
public record OrdonnanceDetailsDto(long id, String numero, LocalDate dateEmission, long idConsultation,
                                   long idPatient, String nomPatient, String nomMedecin, String remarques,
                                   List<LigneOrdonnanceDto> lignes) {
}
