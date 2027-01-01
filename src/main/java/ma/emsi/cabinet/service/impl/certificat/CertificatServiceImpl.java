package ma.emsi.cabinet.service.impl.certificat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

import ma.emsi.cabinet.dto.request.PeriodeRequest;
import ma.emsi.cabinet.dto.request.certificat.CertificatCreateRequest;
import ma.emsi.cabinet.dto.request.certificat.CertificatFiltreRequest;
import ma.emsi.cabinet.dto.response.certificat.CertificatDto;
import ma.emsi.cabinet.dto.response.certificat.ConsultationOptionDto;
import ma.emsi.cabinet.dto.response.certificat.PatientOptionDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.exception.CabinetException;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.certificat.Certificat;
import ma.emsi.cabinet.model.entity.certificat.CertificatDetaille;
import ma.emsi.cabinet.model.entity.certificat.ConsultationReference;
import ma.emsi.cabinet.model.entity.certificat.PatientReference;
import ma.emsi.cabinet.model.entity.certificat.TypeCertificat;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.certificat.CertificatReferenceRepository;
import ma.emsi.cabinet.repository.api.certificat.CertificatRepository;
import ma.emsi.cabinet.service.api.certificat.CertificatService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.util.Validation;

/**
 * Règles du module Certificats (Abdelaziz).
 * <ul>
 *   <li>Médecin uniquement ; le certificat est signé par le médecin connecté et daté du jour (pas d'antidatage).</li>
 *   <li>Repos et dispense : date de début et durée de 1 à {@value #JOURS_MAX} jours ; la date de début peut précéder
 *       le certificat de {@value #JOURS_AVANT_MAX} jours au plus et le suivre de {@value #JOURS_APRES_MAX} jours au plus.</li>
 *   <li>La consultation éventuelle doit être une consultation du même patient.</li>
 *   <li>Jamais de suppression : annulation avec motif, par le médecin qui a rédigé le certificat.</li>
 * </ul>
 */
public class CertificatServiceImpl implements CertificatService {

    public static final int JOURS_MAX = 90;
    public static final int JOURS_AVANT_MAX = 7;
    public static final int JOURS_APRES_MAX = 30;
    private static final int PATIENTS_PROPOSES = 50;
    private static final DateTimeFormatter JOUR = DateTimeFormatter.ofPattern("yyyyMMdd");

    private final CertificatRepository certificats;
    private final CertificatReferenceRepository references;
    private final SessionService session;

    public CertificatServiceImpl(CertificatRepository certificats, CertificatReferenceRepository references,
                                 SessionService session) {
        this.certificats = certificats;
        this.references = references;
        this.session = session;
    }

    @Override
    public CertificatDto creer(CertificatCreateRequest r) {
        UtilisateurDetailsDto medecin = session.exigerRole(Role.MEDECIN);
        if (r == null) {
            throw new ValidationException("Aucune donnée saisie.");
        }
        if (r.type() == null) {
            throw new ValidationException("Choisissez le type de certificat.");
        }
        PatientReference patient = references.findPatient(r.idPatient())
                .orElseThrow(() -> new ValidationException("Choisissez un patient existant."));
        LocalDateTime dateConsultation = null;
        if (r.idConsultation() != null) {
            ConsultationReference consultation = references.findConsultation(r.idConsultation())
                    .orElseThrow(() -> new ValidationException("Consultation introuvable."));
            if (consultation.idPatient() != patient.id()) {
                throw new ValidationException("Cette consultation ne concerne pas ce patient.");
            }
            dateConsultation = consultation.date();
        }

        LocalDate aujourdhui = LocalDate.now();
        LocalDate debut = null;
        Integer jours = null;
        if (r.type().aDuree()) {
            debut = r.dateDebut();
            jours = r.nombreJours();
            verifierPeriode(debut, jours, aujourdhui);
        }
        String observations = Validation.texteFacultatif(r.observations(), "Les observations", 1000);

        Certificat c = new Certificat(nouveauNumero(aujourdhui), r.type(), patient.id(), medecin.id(),
                r.idConsultation(), aujourdhui, debut, jours, observations);
        certificats.save(c);
        return CertificatMapper.versDto(new CertificatDetaille(c, patient, medecin.nomComplet(), dateConsultation));
    }

    private static void verifierPeriode(LocalDate debut, Integer jours, LocalDate aujourdhui) {
        if (debut == null) {
            throw new ValidationException("La date de début est obligatoire pour ce certificat.");
        }
        if (jours == null || jours < 1 || jours > JOURS_MAX) {
            throw new ValidationException("La durée doit être comprise entre 1 et " + JOURS_MAX + " jours.");
        }
        if (debut.isBefore(aujourdhui.minusDays(JOURS_AVANT_MAX))) {
            throw new ValidationException("La date de début ne peut pas précéder le certificat de plus de "
                    + JOURS_AVANT_MAX + " jours.");
        }
        if (debut.isAfter(aujourdhui.plusDays(JOURS_APRES_MAX))) {
            throw new ValidationException("La date de début ne peut pas dépasser " + JOURS_APRES_MAX
                    + " jours après aujourd'hui.");
        }
    }

    /** Numéro lisible et unique : CERT-AAAAMMJJ-XXXX. */
    private String nouveauNumero(LocalDate jour) {
        for (int essai = 0; essai < 10; essai++) {
            String numero = "CERT-" + jour.format(JOUR) + "-"
                    + UUID.randomUUID().toString().substring(0, 4).toUpperCase();
            if (!certificats.existsByNumero(numero)) {
                return numero;
            }
        }
        throw new CabinetException("Impossible d'attribuer un numéro de certificat, réessayez.");
    }

    @Override
    public CertificatDto annuler(long idCertificat, String motif) {
        UtilisateurDetailsDto medecin = session.exigerRole(Role.MEDECIN);
        String raison = Validation.texteObligatoire(motif, "Le motif d'annulation", 255);
        CertificatDetaille d = charger(idCertificat);
        Certificat c = d.certificat();
        if (c.getIdMedecin() != medecin.id()) {
            throw new AccessDeniedException("Seul le médecin qui a rédigé ce certificat peut l'annuler.");
        }
        if (c.estAnnule() || !certificats.annuler(idCertificat, raison)) {
            throw new ValidationException("Ce certificat est déjà annulé.");
        }
        c.setStatut(Certificat.ANNULE);
        c.setMotifAnnulation(raison);
        return CertificatMapper.versDto(d);
    }

    @Override
    public CertificatDto trouver(long idCertificat) {
        session.exigerRole(Role.MEDECIN);
        return CertificatMapper.versDto(charger(idCertificat));
    }

    private CertificatDetaille charger(long idCertificat) {
        return certificats.findById(idCertificat)
                .orElseThrow(() -> new ValidationException("Certificat introuvable."));
    }

    @Override
    public List<CertificatDto> lister(CertificatFiltreRequest f) {
        session.exigerRole(Role.MEDECIN);
        if (f == null) {
            throw new ValidationException("Choisissez une période.");
        }
        PeriodeRequest p = Validation.periode(new PeriodeRequest(f.debut(), f.fin()));
        String recherche = Validation.texteFacultatif(f.recherche(), "La recherche", 100);
        return certificats.findByPeriode(p.debut(), p.fin(), recherche).stream()
                .map(CertificatMapper::versDto).toList();
    }

    @Override
    public List<PatientOptionDto> rechercherPatients(String texte) {
        session.exigerRole(Role.MEDECIN);
        String t = Validation.texteFacultatif(texte, "La recherche", 100);
        return references.rechercherPatients(t, PATIENTS_PROPOSES).stream()
                .map(CertificatMapper::versOption).toList();
    }

    @Override
    public List<ConsultationOptionDto> consultationsDuPatient(long idPatient) {
        session.exigerRole(Role.MEDECIN);
        return references.consultationsDuPatient(idPatient).stream()
                .map(CertificatMapper::versOption).toList();
    }
}
