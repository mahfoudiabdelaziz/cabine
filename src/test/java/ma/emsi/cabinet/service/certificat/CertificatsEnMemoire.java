package ma.emsi.cabinet.service.certificat;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import ma.emsi.cabinet.model.entity.certificat.Certificat;
import ma.emsi.cabinet.model.entity.certificat.CertificatDetaille;
import ma.emsi.cabinet.model.entity.certificat.ConsultationReference;
import ma.emsi.cabinet.model.entity.certificat.PatientReference;
import ma.emsi.cabinet.repository.api.certificat.CertificatReferenceRepository;
import ma.emsi.cabinet.repository.api.certificat.CertificatRepository;

/** Faux repositories du module Certificats : tout est gardé en mémoire, sans MySQL. */
class CertificatsEnMemoire implements CertificatRepository, CertificatReferenceRepository {

    final Map<Long, Certificat> certificats = new LinkedHashMap<>();
    final Map<Long, PatientReference> patients = new LinkedHashMap<>();
    final Map<Long, ConsultationReference> consultations = new LinkedHashMap<>();
    /** Numéros à déclarer « déjà pris » pour tester la nouvelle tentative. */
    final Set<String> numerosPris = new HashSet<>();
    int verificationsDeNumero;
    private long prochainId = 1;

    CertificatsEnMemoire() {
        patients.put(1L, new PatientReference(1, "Alami", "Sara", "PA001001", LocalDate.of(2006, 4, 12), "Femme"));
        patients.put(2L, new PatientReference(2, "Badri", "Youssef", "PA001002", LocalDate.of(1990, 1, 5), "Homme"));
        consultations.put(10L, new ConsultationReference(10, 1, LocalDateTime.now().minusHours(2), "VALIDEE"));
        consultations.put(20L, new ConsultationReference(20, 2, LocalDateTime.now().minusDays(3), "VALIDEE"));
    }

    @Override
    public void save(Certificat c) {
        c.setId(prochainId++);
        certificats.put(c.getId(), c);
        numerosPris.add(c.getNumero());
    }

    @Override
    public Optional<CertificatDetaille> findById(long id) {
        return Optional.ofNullable(certificats.get(id)).map(this::detailler);
    }

    @Override
    public List<CertificatDetaille> findByPeriode(LocalDate debut, LocalDate fin, String recherche) {
        List<CertificatDetaille> liste = new ArrayList<>();
        for (Certificat c : certificats.values()) {
            if (c.getDateEmission().isBefore(debut) || c.getDateEmission().isAfter(fin)) {
                continue;
            }
            CertificatDetaille d = detailler(c);
            if (recherche == null || (c.getNumero() + " " + d.patient().nomComplet() + " " + d.patient().cin())
                    .toLowerCase().contains(recherche.toLowerCase())) {
                liste.add(d);
            }
        }
        liste.sort(Comparator.comparing((CertificatDetaille d) -> d.certificat().getId()).reversed());
        return liste;
    }

    @Override
    public boolean existsByNumero(String numero) {
        verificationsDeNumero++;
        return numerosPris.remove("*") || numerosPris.contains(numero);
    }

    @Override
    public boolean annuler(long id, String motif) {
        Certificat c = certificats.get(id);
        if (c == null || c.estAnnule()) {
            return false;
        }
        c.setStatut(Certificat.ANNULE);
        c.setMotifAnnulation(motif);
        return true;
    }

    private CertificatDetaille detailler(Certificat c) {
        ConsultationReference co = c.getIdConsultation() == null ? null : consultations.get(c.getIdConsultation());
        return new CertificatDetaille(c, patients.get(c.getIdPatient()), "Dr Test " + c.getIdMedecin(),
                co == null ? null : co.date());
    }

    @Override
    public Optional<PatientReference> findPatient(long idPatient) {
        return Optional.ofNullable(patients.get(idPatient));
    }

    @Override
    public List<PatientReference> rechercherPatients(String texte, int limite) {
        return patients.values().stream()
                .filter(p -> texte == null || p.nomComplet().toLowerCase().contains(texte.toLowerCase()))
                .limit(limite).toList();
    }

    @Override
    public Optional<ConsultationReference> findConsultation(long idConsultation) {
        return Optional.ofNullable(consultations.get(idConsultation));
    }

    @Override
    public List<ConsultationReference> consultationsDuPatient(long idPatient) {
        return consultations.values().stream().filter(c -> c.idPatient() == idPatient).toList();
    }
}
