package ma.emsi.cabinet.service.impl.patient;

import java.util.Comparator;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import java.util.List;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import ma.emsi.cabinet.dto.mapper.patient.PatientDtoMapper;
import ma.emsi.cabinet.dto.request.patient.PatientGroupField;
import ma.emsi.cabinet.dto.request.patient.PatientSortField;
import ma.emsi.cabinet.dto.request.patient.PatientUpdateRequest;
import ma.emsi.cabinet.dto.request.patient.SortDirection;
import ma.emsi.cabinet.dto.response.patient.PatientDetailsDto;
import ma.emsi.cabinet.dto.response.patient.PatientPageDto;
import ma.emsi.cabinet.dto.response.patient.PatientSummaryDto;
import ma.emsi.cabinet.model.entity.patient.Patient;
import ma.emsi.cabinet.repository.api.patient.PatientRepo;
import ma.emsi.cabinet.service.api.patient.AntecedentService;
import ma.emsi.cabinet.service.api.patient.PatientFormValidator;
import ma.emsi.cabinet.service.api.patient.PatientService;
import ma.emsi.cabinet.service.shared.exception.ServiceException;
import ma.emsi.cabinet.service.shared.transaction.JdbcTransactionManager;

/** Cas d'utilisation propres à la consultation et la gestion du patient. */
public class PatientServiceImpl implements PatientService {

    private final PatientRepo patientRepo;
    private final AntecedentService antecedentService;
    private final PatientFormValidator formValidator;
    private final JdbcTransactionManager transactionManager;
    private final SessionService session;

    public PatientServiceImpl(PatientRepo patientRepo,
            AntecedentService antecedentService,
            PatientFormValidator formValidator,
            JdbcTransactionManager transactionManager,
            SessionService session) {
        this.patientRepo = patientRepo;
        this.antecedentService = antecedentService;
        this.formValidator = formValidator;
        this.transactionManager = transactionManager;
        this.session = session;
    }

    @Override public List<PatientSummaryDto> findAll() {
        autoriser();
        return patientRepo.findAll().stream().map(PatientDtoMapper::toSummary).toList();
    }

    @Override public List<PatientSummaryDto> getPatientsSortedByName() {
        autoriser();
        return patientRepo.findAll().stream()
                .sorted(Comparator.comparing(Patient::getNomComplet, String.CASE_INSENSITIVE_ORDER))
                .map(PatientDtoMapper::toSummary).toList();
    }

    @Override public PatientDetailsDto findById(Long patientId) {
        autoriser();
        return PatientDtoMapper.toDetails(requireExistingPatient(patientId));
    }

    @Override public PatientDetailsDto update(PatientUpdateRequest request) {
        autoriser();
        requireValid(formValidator.validate(request));

        return transactionManager.execute(() -> {
            var patient = requireExistingPatient(request.idPatient());
            var antecedents = antecedentService.resolveActive(request.antecedentIds());
            PatientDtoMapper.apply(request, patient, antecedents);
            if (!patientRepo.update(patient)) {
                throw new ServiceException("Patient introuvable : " + request.idPatient());
            }
            antecedentService.replaceForPatient(patient.getIdPatient(), antecedents);
            return PatientDtoMapper.toDetails(patient);
        });
    }

    @Override public boolean deleteById(Long patientId) {
        autoriser();
        requireId(patientId, "L'identifiant du patient est obligatoire");
        return patientRepo.deleteById(patientId);
    }

    @Override public List<PatientSummaryDto> findByNomLike(String nom) {
        autoriser();
        return patientRepo.findByNomLike(nom == null ? "" : nom.trim()).stream()
                .map(PatientDtoMapper::toSummary).toList();
    }

    @Override public PatientPageDto findPage(int page, int pageSize, String recherche) {
        autoriser();
        return findPage(page, pageSize, recherche, PatientSortField.NOM,
                SortDirection.ASCENDANT, PatientGroupField.AUCUN);
    }

    @Override public PatientPageDto findPage(int page, int pageSize, String recherche,
                                              PatientSortField sortField, SortDirection direction,
                                              PatientGroupField groupField) {
        autoriser();
        var safePage = Math.max(0, page);
        var safeSize = pageSize <= 0 ? 10 : Math.min(pageSize, 100);
        var source = recherche == null || recherche.isBlank()
                ? patientRepo.findAll()
                : patientRepo.findByNomLike(recherche.trim());
        var comparator = comparatorFor(sortField == null ? PatientSortField.NOM : sortField);
        if (direction == SortDirection.DESCENDANT) comparator = comparator.reversed();
        var effectiveGroup = groupField == null ? PatientGroupField.AUCUN : groupField;
        List<Patient> sorted;
        if (effectiveGroup == PatientGroupField.AUCUN) {
            sorted = source.stream().sorted(comparator).toList();
        } else {
            Function<Patient, String> classifier = effectiveGroup == PatientGroupField.SEXE
                    ? patient -> patient.getSexe() == null ? "Non renseigné" : patient.getSexe().name()
                    : patient -> city(patient.getAdresse());
            var grouped = source.stream().collect(Collectors.groupingBy(
                    classifier, TreeMap::new, Collectors.toList()));
            var finalComparator = comparator;
            sorted = grouped.values().stream()
                    .flatMap(group -> group.stream().sorted(finalComparator))
                    .toList();
        }
        var total = sorted.size();
        var totalPages = total == 0 ? 1 : (int) Math.ceil((double) total / safeSize);
        var effectivePage = Math.min(safePage, totalPages - 1);
        var content = sorted.stream()
                .skip((long) effectivePage * safeSize)
                .limit(safeSize)
                .map(PatientDtoMapper::toSummary)
                .toList();
        return new PatientPageDto(content, effectivePage, safeSize, total, totalPages);
    }

    private Comparator<Patient> comparatorFor(PatientSortField field) {
        return switch (field) {
            case AGE -> Comparator.comparing(Patient::getAge,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            case SEXE -> Comparator.comparing(
                    patient -> patient.getSexe() == null ? "" : patient.getSexe().name(),
                    String.CASE_INSENSITIVE_ORDER);
            case VILLE -> Comparator.comparing(patient -> city(patient.getAdresse()),
                    String.CASE_INSENSITIVE_ORDER);
            case EMAIL -> Comparator.comparing(Patient::getEmail,
                    Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            case NOM -> Comparator.comparing(Patient::getNomComplet, String.CASE_INSENSITIVE_ORDER);
        };
    }

    private String city(String address) {
        if (address == null || address.isBlank()) return "Non renseignée";
        var parts = address.split(",");
        return parts[parts.length - 1].trim();
    }

    private Patient requireExistingPatient(Long patientId) {
        requireId(patientId, "L'identifiant du patient est obligatoire");
        var patient = patientRepo.findById(patientId);
        if (patient == null) throw new ServiceException("Patient introuvable : " + patientId);
        return patient;
    }

    private void requireValid(java.util.Map<String, String> errors) {
        if (!errors.isEmpty()) throw new ServiceException(String.join(" | ", errors.values()));
    }

    private void requireId(Long id, String message) {
        if (id == null || id <= 0) throw new ServiceException(message);
    }

    /** Le module Patient est réservé au personnel du cabinet (médecin, secrétaire) : l'administrateur n'en est pas acteur. */
    private void autoriser() {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
    }
}
