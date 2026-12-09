package ma.emsi.cabinet.service.api;

import ma.emsi.cabinet.dto.request.PeriodeRequest;
import ma.emsi.cabinet.dto.response.DashboardDto;

/**
 * Tableau de bord (BF-33, BF-34, module d'Aya).
 * Médecin : tout ; secrétaire : sans charges ni solde ; administrateur : pas d'accès.
 */
public interface DashboardService {

    DashboardDto charger(PeriodeRequest periode);
}
