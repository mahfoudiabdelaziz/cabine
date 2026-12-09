package ma.emsi.cabinet.dto.response;

import java.math.BigDecimal;
import java.util.List;

/**
 * Indicateurs du tableau de bord.
 * charges et solde valent null quand l'utilisateur n'a pas le droit de les voir (secrétaire).
 */
public record DashboardDto(long patientsActifs, long rendezVous, long patientsRecus, long consultations,
                           BigDecimal recettes, BigDecimal charges, BigDecimal solde,
                           List<RendezVousLigneDto> listeRendezVous, List<RendezVousLigneDto> fileAttente) {

    public DashboardDto {
        listeRendezVous = List.copyOf(listeRendezVous);
        fileAttente = List.copyOf(fileAttente);
    }

    public boolean chargesVisibles() {
        return charges != null;
    }
}
