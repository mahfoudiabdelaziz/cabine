package ma.emsi.cabinet.service.dentaire;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import ma.emsi.cabinet.model.entity.dentaire.ActeSurDent;
import ma.emsi.cabinet.model.entity.dentaire.EtatDentPatient;
import ma.emsi.cabinet.model.entity.dentaire.EtatFacePatient;
import ma.emsi.cabinet.model.entity.dentaire.PatientDentaire;
import ma.emsi.cabinet.repository.api.dentaire.SchemaDentaireRepository;
import ma.emsi.cabinet.repository.api.dentaire.SchemaReferenceRepository;

/** Fausse base pour les tests du schéma dentaire : deux patients et quelques actes localisés. */
class SchemaEnMemoire implements SchemaDentaireRepository, SchemaReferenceRepository {

    final Map<String, EtatDentPatient> dents = new LinkedHashMap<>();
    final Map<String, EtatFacePatient> faces = new LinkedHashMap<>();
    final List<ActeSurDent> actes = new ArrayList<>();
    private final Map<Long, PatientDentaire> patients = new LinkedHashMap<>();

    SchemaEnMemoire() {
        patients.put(1L, new PatientDentaire(1, "Alami", "Sara", "AB123456", LocalDate.now().minusYears(30)));
        patients.put(2L, new PatientDentaire(2, "Badri", "Youssef", "PA001002", null));
        LocalDateTime avant = LocalDateTime.now().minusDays(20);
        actes.add(new ActeSurDent(36, avant.plusDays(2), "Obturation composite", 1, "Dr Youssef Alami", "VALIDEE"));
        actes.add(new ActeSurDent(36, avant, "Radiographie rétro-alvéolaire", 1, "Dr Youssef Alami", "VALIDEE"));
        actes.add(new ActeSurDent(11, avant, "Détartrage localisé", 1, "Dr Salma Bennani", "BROUILLON"));
    }

    @Override
    public List<EtatDentPatient> etatsDents(long idPatient) {
        return dents.values().stream().filter(d -> d.idPatient() == idPatient).toList();
    }

    @Override
    public List<EtatFacePatient> etatsFaces(long idPatient) {
        return faces.values().stream().filter(f -> f.idPatient() == idPatient).toList();
    }

    @Override
    public void enregistrerEtatDent(EtatDentPatient e) {
        dents.put(e.idPatient() + "/" + e.dent(), e);
    }

    @Override
    public void enregistrerEtatFace(EtatFacePatient e) {
        faces.put(e.idPatient() + "/" + e.dent() + "/" + e.face(), e);
    }

    @Override
    public int effacerFaces(long idPatient, int dent) {
        int avant = faces.size();
        faces.values().removeIf(f -> f.idPatient() == idPatient && f.dent() == dent);
        return avant - faces.size();
    }

    @Override
    public Optional<PatientDentaire> findPatient(long idPatient) {
        return Optional.ofNullable(patients.get(idPatient));
    }

    @Override
    public List<PatientDentaire> rechercherPatients(String texte, int limite) {
        return patients.values().stream()
                .filter(p -> texte == null || texte.isBlank()
                        || (p.nom() + " " + p.prenom()).toLowerCase().contains(texte.toLowerCase()))
                .limit(limite).toList();
    }

    @Override
    public Optional<Long> patientDuDossier(long idDossier) {
        // dans la fausse base, le dossier n porte le patient n
        return patients.containsKey(idDossier) ? Optional.of(idDossier) : Optional.empty();
    }

    @Override
    public List<ActeSurDent> actesDuPatient(long idPatient) {
        // les actes de la fausse base appartiennent au patient 1
        return idPatient != 1 ? List.of()
                : actes.stream().sorted(Comparator.comparing(ActeSurDent::date).reversed()).toList();
    }
}
