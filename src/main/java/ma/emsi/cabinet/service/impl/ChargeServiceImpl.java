package ma.emsi.cabinet.service.impl;

import java.util.List;

import ma.emsi.cabinet.dto.request.ChargeCreateRequest;
import ma.emsi.cabinet.dto.request.PeriodeRequest;
import ma.emsi.cabinet.dto.response.ChargeDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.Charge;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.ChargeRepository;
import ma.emsi.cabinet.service.api.ChargeService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.util.Validation;

/** Charges du cabinet (module d'Aya) : création et historique, médecin uniquement. */
public class ChargeServiceImpl implements ChargeService {

    private final ChargeRepository repository;
    private final SessionService session;

    public ChargeServiceImpl(ChargeRepository repository, SessionService session) {
        this.repository = repository;
        this.session = session;
    }

    @Override
    public ChargeDto ajouter(ChargeCreateRequest r) {
        UtilisateurDetailsDto medecin = session.exigerRole(Role.MEDECIN);
        if (r == null) {
            throw new ValidationException("Aucune donnée saisie.");
        }
        String titre = Validation.texteObligatoire(r.titre(), "Le titre", 150);
        String description = Validation.texteFacultatif(r.description(), "La description", 255);
        Charge charge = new Charge(medecin.id(), titre, description, Validation.montant(r.montant()),
                Validation.dateObligatoire(r.date()).atStartOfDay());
        repository.save(charge);
        return Mapper.versDto(charge);
    }

    @Override
    public List<ChargeDto> lister(PeriodeRequest periode) {
        session.exigerRole(Role.MEDECIN);
        PeriodeRequest p = Validation.periode(periode);
        return repository.findByPeriode(p.debut().atStartOfDay(), p.fin().plusDays(1).atStartOfDay())
                .stream().map(Mapper::versDto).toList();
    }
}
