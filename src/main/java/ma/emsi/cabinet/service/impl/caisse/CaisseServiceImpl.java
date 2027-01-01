package ma.emsi.cabinet.service.impl.caisse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import ma.emsi.cabinet.dto.response.caisse.JournalCaisseDto;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.caisse.Encaissement;
import ma.emsi.cabinet.model.entity.facturation.ModePaiement;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.caisse.CaisseRepository;
import ma.emsi.cabinet.service.api.caisse.CaisseService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;

/**
 * Règles de la caisse (Abdelaziz) :
 * <ul>
 *   <li>médecin ou secrétaire ;</li>
 *   <li>la caisse est calculée depuis les paiements : elle ne peut pas être en désaccord avec les factures ;</li>
 *   <li>les dépenses et le solde ne sont montrés qu'au médecin (module Charges).</li>
 * </ul>
 */
public class CaisseServiceImpl implements CaisseService {

    private final CaisseRepository caisse;
    private final SessionService session;

    public CaisseServiceImpl(CaisseRepository caisse, SessionService session) {
        this.caisse = caisse;
        this.session = session;
    }

    @Override
    public JournalCaisseDto journal(LocalDate jour) {
        Role role = session.exigerRole(Role.MEDECIN, Role.SECRETAIRE).role();
        LocalDate j = jour == null ? LocalDate.now() : jour;
        if (j.isAfter(LocalDate.now())) {
            throw new ValidationException("Choisissez aujourd'hui ou une date passée.");
        }
        List<Encaissement> encaissements = caisse.encaissements(j);
        Map<ModePaiement, BigDecimal> parMode = new EnumMap<>(ModePaiement.class);
        for (ModePaiement mode : ModePaiement.values()) {
            parMode.put(mode, BigDecimal.ZERO);
        }
        encaissements.forEach(e -> parMode.merge(e.mode(), e.montant(), BigDecimal::add));
        BigDecimal total = parMode.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return new JournalCaisseDto(j,
                encaissements.stream().map(e -> new JournalCaisseDto.Ligne(e.heure(), e.numeroFacture(), e.nomPatient(),
                        e.mode(), e.montant())).toList(),
                parMode, total, caisse.totalEncaisse(j.withDayOfMonth(1), j),
                role == Role.MEDECIN ? caisse.totalCharges(j) : null);
    }

    @Override
    public BigDecimal totalDuJour() {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        LocalDate aujourdhui = LocalDate.now();
        return caisse.totalEncaisse(aujourdhui, aujourdhui);
    }
}
