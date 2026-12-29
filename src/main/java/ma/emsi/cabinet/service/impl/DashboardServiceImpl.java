package ma.emsi.cabinet.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import ma.emsi.cabinet.dto.request.PeriodeRequest;
import ma.emsi.cabinet.dto.response.DashboardDto;
import ma.emsi.cabinet.dto.response.RendezVousLigneDto;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.ChargeRepository;
import ma.emsi.cabinet.repository.api.DashboardRepository;
import ma.emsi.cabinet.service.api.DashboardService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.util.Validation;

/**
 * Tableau de bord (module d'Aya). RG-12 : recettes = somme des paiements ; solde = recettes - charges.
 * Les charges et le solde ne sont calculés que pour le médecin.
 */
public class DashboardServiceImpl implements DashboardService {

    private final DashboardRepository dashboardRepository;
    private final ChargeRepository chargeRepository;
    private final SessionService session;

    public DashboardServiceImpl(DashboardRepository dashboardRepository, ChargeRepository chargeRepository,
                                SessionService session) {
        this.dashboardRepository = dashboardRepository;
        this.chargeRepository = chargeRepository;
        this.session = session;
    }

    @Override
    public DashboardDto charger(PeriodeRequest periode) {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
        PeriodeRequest p = Validation.periode(periode);
        LocalDateTime debut = p.debut().atStartOfDay();
        LocalDateTime fin = p.fin().plusDays(1).atStartOfDay();      // fin exclue = lendemain à 0 h

        DashboardRepository.Statistiques s = dashboardRepository.lire(debut, fin);
        BigDecimal charges = null;
        BigDecimal solde = null;
        if (session.aRole(Role.MEDECIN)) {
            charges = chargeRepository.total(debut, fin);
            solde = s.recettes().subtract(charges);
        }
        return new DashboardDto(s.patientsActifs(), s.rendezVous(), s.patientsRecus(), s.consultations(),
                s.recettes(), charges, solde, versDto(s.listeRendezVous()), versDto(s.fileAttente()));
    }

    private static List<RendezVousLigneDto> versDto(List<DashboardRepository.Ligne> lignes) {
        return lignes.stream()
                .map(l -> new RendezVousLigneDto(l.id(), l.patientId(), l.patient(), l.heure(), l.statut()))
                .toList();
    }
}
