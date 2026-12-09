package ma.emsi.cabinet.support;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import ma.emsi.cabinet.model.entity.Charge;
import ma.emsi.cabinet.repository.api.ChargeRepository;

/** Faux repository des charges, en mémoire. */
public class FakeChargeRepository implements ChargeRepository {

    public final List<Charge> donnees = new ArrayList<>();

    public FakeChargeRepository() {
    }

    @Override
    public void save(Charge charge) {
        charge.setId(donnees.size() + 1L);
        donnees.add(charge);
    }

    @Override
    public List<Charge> findByPeriode(LocalDateTime debut, LocalDateTime fin) {
        return donnees.stream()
                .filter(c -> !c.getDateCharge().isBefore(debut) && c.getDateCharge().isBefore(fin))
                .sorted(Comparator.comparing(Charge::getDateCharge).reversed())
                .toList();
    }

    @Override
    public BigDecimal total(LocalDateTime debut, LocalDateTime fin) {
        return findByPeriode(debut, fin).stream().map(Charge::getMontant).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
