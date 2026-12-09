package ma.emsi.cabinet.service.api;

import java.util.List;

import ma.emsi.cabinet.dto.request.ChargeCreateRequest;
import ma.emsi.cabinet.dto.request.PeriodeRequest;
import ma.emsi.cabinet.dto.response.ChargeDto;

/** Charges (dépenses) du cabinet, réservées au médecin (BF-32, module d'Aya). */
public interface ChargeService {

    ChargeDto ajouter(ChargeCreateRequest requete);

    List<ChargeDto> lister(PeriodeRequest periode);
}
