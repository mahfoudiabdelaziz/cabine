package ma.emsi.cabinet.service.impl.facturation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import ma.emsi.cabinet.config.TransactionManager;
import ma.emsi.cabinet.dto.request.facturation.FactureCreateRequest;
import ma.emsi.cabinet.dto.response.facturation.ConsultationAFacturerDto;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.dto.response.facturation.SituationFinanciereDto;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.facturation.ConsultationFacturable;
import ma.emsi.cabinet.model.entity.facturation.Facture;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.facturation.ConsultationFacturableRepository;
import ma.emsi.cabinet.repository.api.facturation.FactureRepository;
import ma.emsi.cabinet.repository.api.facturation.PaiementRepository;
import ma.emsi.cabinet.service.api.facturation.FactureService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;

/**
 * Règles des factures :
 * <ul>
 *   <li>médecin ou secrétaire uniquement ;</li>
 *   <li>une facture se génère depuis une consultation existante et clôturée ;</li>
 *   <li>une seule facture par consultation (contrôle ici, et contrainte UNIQUE en base) ;</li>
 *   <li>le montant est la somme des actes de la consultation, copiés en lignes de facture ;</li>
 *   <li>une facture qui a déjà reçu un paiement ne peut plus être supprimée.</li>
 * </ul>
 */
public class FactureServiceImpl implements FactureService {

    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final FactureRepository factures;
    private final PaiementRepository paiements;
    private final ConsultationFacturableRepository consultations;
    private final SessionService session;
    private final TransactionManager transactions;

    public FactureServiceImpl(FactureRepository factures, PaiementRepository paiements,
                              ConsultationFacturableRepository consultations, SessionService session,
                              TransactionManager transactions) {
        this.factures = factures;
        this.paiements = paiements;
        this.consultations = consultations;
        this.session = session;
        this.transactions = transactions;
    }

    @Override
    public List<ConsultationAFacturerDto> consultationsAFacturer() {
        autoriser();
        return consultations.findCloturees().stream()
                .filter(c -> !factures.existsByConsultation(c.idConsultation()))
                .map(FacturationMapper::versDto)
                .toList();
    }

    @Override
    public FactureDetailsDto genererFacture(FactureCreateRequest r) {
        autoriser();
        if (r == null || r.idConsultation() <= 0) {
            throw new ValidationException("Choisissez la consultation à facturer.");
        }
        ConsultationFacturable consultation = consultations.findById(r.idConsultation())
                .orElseThrow(() -> new ValidationException("Consultation n° " + r.idConsultation() + " introuvable."));
        if (!consultation.estCloturee()) {
            throw new ValidationException("La consultation n° " + consultation.idConsultation()
                    + " n'est pas clôturée : la facture se génère après la clôture.");
        }
        if (factures.existsByConsultation(consultation.idConsultation())) {
            throw new ValidationException("Une facture existe déjà pour la consultation n° "
                    + consultation.idConsultation() + ".");
        }
        if (consultation.montant().signum() <= 0) {
            throw new ValidationException("La consultation n° " + consultation.idConsultation()
                    + " n'a aucun acte facturable.");
        }
        return transactions.executer(() -> {
            Facture facture = new Facture(nouveauNumero(), consultation, LocalDate.now());
            factures.save(facture);
            return FacturationMapper.versDto(facture, List.of());
        });
    }

    @Override
    public List<FactureDetailsDto> lister() {
        autoriser();
        return factures.findAll().stream().map(f -> FacturationMapper.versDto(f, List.of())).toList();
    }

    @Override
    public FactureDetailsDto trouver(long idFacture) {
        autoriser();
        Facture facture = factures.findById(idFacture)
                .orElseThrow(() -> new ValidationException("Facture introuvable."));
        return FacturationMapper.versDto(facture, paiements.findByFacture(idFacture));
    }

    @Override
    public void supprimer(long idFacture) {
        autoriser();
        transactions.executer(() -> {
            if (!factures.verrouiller(idFacture)) {
                throw new ValidationException("Facture introuvable.");
            }
            if (paiements.totalPaye(idFacture).signum() > 0) {
                throw new ValidationException("Cette facture a déjà reçu un paiement : elle ne peut plus être supprimée.");
            }
            factures.deleteById(idFacture);
            return null;
        });
    }

    @Override
    public List<SituationFinanciereDto> situationsFinancieres() {
        autoriser();
        Map<Long, String> noms = new LinkedHashMap<>();
        Map<Long, List<Facture>> parPatient = new HashMap<>();
        for (Facture f : factures.findAll()) {
            noms.putIfAbsent(f.getIdPatient(), f.getNomPatient());
            parPatient.computeIfAbsent(f.getIdPatient(), id -> new ArrayList<>()).add(f);
        }
        Map<Long, BigDecimal> aFacturer = new HashMap<>();
        for (ConsultationFacturable c : consultations.findCloturees()) {
            if (!factures.existsByConsultation(c.idConsultation())) {
                noms.putIfAbsent(c.idPatient(), c.nomPatient());
                aFacturer.merge(c.idPatient(), c.montant(), BigDecimal::add);
            }
        }
        List<SituationFinanciereDto> situations = new ArrayList<>();
        noms.forEach((idPatient, nom) -> {
            List<Facture> liste = parPatient.getOrDefault(idPatient, List.of());
            situations.add(new SituationFinanciereDto(idPatient, nom, liste.size(),
                    aFacturer.getOrDefault(idPatient, BigDecimal.ZERO), somme(liste, Facture::getMontantTotal),
                    somme(liste, Facture::getMontantPaye), somme(liste, Facture::getResteDu)));
        });
        situations.sort((a, b) -> b.resteAPayer().compareTo(a.resteAPayer()));
        return situations;
    }

    private static BigDecimal somme(List<Facture> liste, Function<Facture, BigDecimal> montant) {
        return liste.stream().map(montant).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private void autoriser() {
        session.exigerRole(Role.MEDECIN, Role.SECRETAIRE);
    }

    private static String nouveauNumero() {
        return "FAC-" + LocalDate.now().format(JOUR) + "-" + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
    }
}
