package ma.emsi.cabinet.service.impl.patient;

import java.util.List;
import ma.emsi.cabinet.dto.mapper.patient.PatientDtoMapper;
import ma.emsi.cabinet.dto.response.patient.AntecedentDto;
import ma.emsi.cabinet.model.entity.patient.Antecedent;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.model.enums.TypeAntecedent;
import ma.emsi.cabinet.repository.api.patient.AntecedentRepo;
import ma.emsi.cabinet.service.api.patient.AntecedentService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.service.shared.exception.ServiceException;

public class AntecedentServiceImpl implements AntecedentService {

    private final AntecedentRepo antecedentRepo;
    private final SessionService session;

    public AntecedentServiceImpl(AntecedentRepo antecedentRepo,
            SessionService session) {
        this.antecedentRepo = antecedentRepo;
        this.session = session;
    }

    @Override public List<AntecedentDto> findAll() {
        autoriser();
        return antecedentRepo.findAll().stream().map(PatientDtoMapper::toAntecedent).toList();
    }

    @Override public List<AntecedentDto> findAvailable() {
        autoriser();
        return antecedentRepo.findActifs().stream().map(PatientDtoMapper::toAntecedent).toList();
    }

    @Override public List<AntecedentDto> findByType(TypeAntecedent type) {
        autoriser();
        if (type == null) throw new ServiceException("Le type d'antécédent est obligatoire");
        return antecedentRepo.findByType(type).stream().map(PatientDtoMapper::toAntecedent).toList();
    }

    @Override public AntecedentDto save(AntecedentDto dto) {
        autoriser();
        if (dto == null) throw new ServiceException("L'antécédent est obligatoire");
        var antecedent = PatientDtoMapper.toAntecedent(dto);
        antecedent.setIdAntecedent(null);
        return PatientDtoMapper.toAntecedent(antecedentRepo.save(antecedent));
    }

    @Override public boolean update(AntecedentDto dto) {
        autoriser();
        if (dto == null || dto.id() == null) {
            throw new ServiceException("L'antécédent et son identifiant sont obligatoires");
        }
        return antecedentRepo.update(PatientDtoMapper.toAntecedent(dto));
    }

    @Override public boolean deleteById(Long id) {
        autoriser();
        requireId(id, "L'identifiant de l'antécédent est obligatoire");
        return antecedentRepo.deleteById(id);
    }

    @Override public List<AntecedentDto> findByPatientId(Long patientId) {
        autoriser();
        requireId(patientId, "L'identifiant du patient est obligatoire");
        return antecedentRepo.findByPatientId(patientId).stream()
                .map(PatientDtoMapper::toAntecedent).toList();
    }

    @Override public List<Antecedent> resolveActive(List<Long> ids) {
        autoriser();
        if (ids == null || ids.isEmpty()) return List.of();
        return ids.stream().distinct().map(id -> {
            requireId(id, "Un identifiant d'antécédent est invalide");
            var antecedent = antecedentRepo.findById(id);
            if (antecedent == null || !antecedent.isActif()) {
                throw new ServiceException("Antécédent actif introuvable : " + id);
            }
            return antecedent;
        }).toList();
    }

    @Override public void replaceForPatient(Long patientId, List<Antecedent> antecedents) {
        autoriser();
        requireId(patientId, "L'identifiant du patient est obligatoire");
        antecedentRepo.replaceForPatient(patientId, antecedents == null ? List.of() : antecedents);
    }

    private void requireId(Long id, String message) {
        if (id == null || id <= 0) throw new ServiceException(message);
    }

    /** Le module Patient est réservé au personnel du cabinet (médecin, secrétaire) : l'administrateur n'en est pas acteur. */
    private void autoriser() {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
    }
}
