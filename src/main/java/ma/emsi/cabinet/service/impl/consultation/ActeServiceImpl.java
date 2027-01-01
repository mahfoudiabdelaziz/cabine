package ma.emsi.cabinet.service.impl.consultation;

import java.math.RoundingMode;
import java.util.List;
import java.util.Map;

import ma.emsi.cabinet.dto.mapper.consultation.ConsultationDtoMapper;
import ma.emsi.cabinet.dto.request.consultation.ActeRequest;
import ma.emsi.cabinet.dto.response.consultation.ActeDto;
import ma.emsi.cabinet.exception.DuplicateEntryException;
import ma.emsi.cabinet.model.entity.consultation.Acte;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.consultation.ActeRepo;
import ma.emsi.cabinet.service.api.consultation.ActeService;
import ma.emsi.cabinet.service.api.consultation.ConsultationValidator;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.service.shared.exception.ChampsInvalidesException;
import ma.emsi.cabinet.service.shared.exception.ServiceException;

/** Catalogue des actes et tarifs (BF-22). Toutes les opérations sont réservées au médecin. */
public class ActeServiceImpl implements ActeService {

    private final ActeRepo acteRepo;
    private final ConsultationValidator validator;
    private final SessionService session;

    public ActeServiceImpl(ActeRepo acteRepo, ConsultationValidator validator, SessionService session) {
        this.acteRepo = acteRepo;
        this.validator = validator;
        this.session = session;
    }

    @Override
    public List<ActeDto> listerTous() {
        session.exigerRole(Role.MEDECIN);
        return acteRepo.findAll().stream().map(ConsultationDtoMapper::toDto).toList();
    }

    @Override
    public List<ActeDto> listerActifs() {
        session.exigerRole(Role.MEDECIN);
        return acteRepo.findActifs().stream().map(ConsultationDtoMapper::toDto).toList();
    }

    @Override
    public ActeDto creer(ActeRequest request) {
        session.exigerRole(Role.MEDECIN);
        Acte acte = verifier(request, null);
        acte.setId(null);
        acte.setActif(true);                 // un nouvel acte est toujours actif
        return ConsultationDtoMapper.toDto(enregistrer(() -> acteRepo.save(acte)));
    }

    @Override
    public ActeDto modifier(ActeRequest request) {
        session.exigerRole(Role.MEDECIN);
        if (request == null || request.id() == null) {
            throw new ServiceException("L'acte à modifier est obligatoire");
        }
        if (acteRepo.findById(request.id()) == null) {
            throw new ServiceException("Acte introuvable");
        }
        Acte acte = verifier(request, request.id());
        enregistrer(() -> {
            acteRepo.update(acte);
            return acte;
        });
        return ConsultationDtoMapper.toDto(acte);
    }

    @Override
    public ActeDto changerActivation(Long acteId, boolean actif) {
        session.exigerRole(Role.MEDECIN);
        Acte acte = acteId == null ? null : acteRepo.findById(acteId);
        if (acte == null) {
            throw new ServiceException("Acte introuvable");
        }
        acte.setActif(actif);
        acteRepo.update(acte);
        return ConsultationDtoMapper.toDto(acte);
    }

    private Acte verifier(ActeRequest request, Long idExclu) {
        Map<String, String> erreurs = validator.validerActe(request);
        if (erreurs.isEmpty() && acteRepo.existsByLibelle(request.libelle().trim(), idExclu)) {
            erreurs.put("libelle", "Un acte porte déjà ce libellé");
        }
        if (!erreurs.isEmpty()) {
            throw new ChampsInvalidesException(erreurs);
        }
        Acte acte = ConsultationDtoMapper.toEntity(request);
        acte.setPrixBase(acte.getPrixBase().setScale(2, RoundingMode.HALF_UP));
        return acte;
    }

    /** Doublon détecté par la base (deux postes au même instant) : même message que la vérification. */
    private static Acte enregistrer(java.util.function.Supplier<Acte> ecriture) {
        try {
            return ecriture.get();
        } catch (DuplicateEntryException e) {
            throw ChampsInvalidesException.sur("libelle", e.getMessage());
        }
    }
}
