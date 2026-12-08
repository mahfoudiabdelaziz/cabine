package ma.emsi.cabinet.support;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import ma.emsi.cabinet.repository.api.DashboardRepository;

/** Faux repository du tableau de bord : renvoie des chiffres fixes et mémorise la période demandée. */
public class FakeDashboardRepository implements DashboardRepository {

    public LocalDateTime dernierDebut;
    public LocalDateTime derniereFin;

    public FakeDashboardRepository() {
    }

    @Override
    public Statistiques lire(LocalDateTime debut, LocalDateTime fin) {
        dernierDebut = debut;
        derniereFin = fin;
        Ligne arrive = new Ligne(1, 10, "El Amrani Karim", debut.plusHours(9), "ARRIVE");
        Ligne prevu = new Ligne(2, 11, "Tazi Nadia", debut.plusHours(10), "CONFIRME");
        return new Statistiques(42, 2, 1, 3, new BigDecimal("850.00"), List.of(arrive, prevu), List.of(arrive));
    }
}
