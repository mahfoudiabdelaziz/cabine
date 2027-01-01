package ma.emsi.cabinet.service.impl.dentaire;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import ma.emsi.cabinet.config.TransactionManager;
import ma.emsi.cabinet.dto.request.dentaire.EtatDentRequest;
import ma.emsi.cabinet.dto.request.dentaire.EtatFaceRequest;
import ma.emsi.cabinet.dto.response.dentaire.ActeDentDto;
import ma.emsi.cabinet.dto.response.dentaire.DentDto;
import ma.emsi.cabinet.dto.response.dentaire.PatientDentaireDto;
import ma.emsi.cabinet.dto.response.dentaire.SchemaDentaireDto;
import ma.emsi.cabinet.dto.response.utilisateur.UtilisateurDetailsDto;
import ma.emsi.cabinet.exception.ValidationException;
import ma.emsi.cabinet.model.entity.dentaire.ActeSurDent;
import ma.emsi.cabinet.model.entity.dentaire.Dent;
import ma.emsi.cabinet.model.entity.dentaire.EtatDentPatient;
import ma.emsi.cabinet.model.entity.dentaire.EtatFacePatient;
import ma.emsi.cabinet.model.entity.dentaire.Face;
import ma.emsi.cabinet.model.entity.dentaire.PatientDentaire;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.repository.api.dentaire.SchemaDentaireRepository;
import ma.emsi.cabinet.repository.api.dentaire.SchemaReferenceRepository;
import ma.emsi.cabinet.service.api.dentaire.SchemaDentaireService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.util.Validation;

/**
 * Règles du schéma dentaire (Abdelaziz).
 * <ul>
 *   <li>Médecin uniquement (secret médical), y compris pour la lecture.</li>
 *   <li>Dents permanentes en numérotation FDI : 11 à 18, 21 à 28, 31 à 38, 41 à 48.</li>
 *   <li>Chaque modification est datée et signée par le médecin connecté.</li>
 *   <li>Une dent marquée absente perd ses constats de faces (dans la même transaction) ;
 *       on ne peut pas noter une face sur une dent absente.</li>
 *   <li>Remarque facultative de {@value #REMARQUE_MAX} caractères au plus.</li>
 *   <li>L'historique des actes vient des consultations : il est en lecture seule ici.</li>
 * </ul>
 */
public class SchemaDentaireServiceImpl implements SchemaDentaireService {

    public static final int REMARQUE_MAX = 255;
    private static final int PATIENTS_PROPOSES = 50;

    private final SchemaDentaireRepository schemas;
    private final SchemaReferenceRepository references;
    private final SessionService session;
    private final TransactionManager transactions;

    public SchemaDentaireServiceImpl(SchemaDentaireRepository schemas, SchemaReferenceRepository references,
                                     SessionService session, TransactionManager transactions) {
        this.schemas = schemas;
        this.references = references;
        this.session = session;
        this.transactions = transactions;
    }

    @Override
    public List<PatientDentaireDto> rechercherPatients(String texte) {
        session.exigerRole(Role.MEDECIN);
        String filtre = texte == null ? null : texte.strip();
        return references.rechercherPatients(filtre, PATIENTS_PROPOSES).stream()
                .map(SchemaDentaireMapper::patient).toList();
    }

    @Override
    public SchemaDentaireDto schema(long idPatient) {
        session.exigerRole(Role.MEDECIN);
        PatientDentaire patient = patient(idPatient);
        return new SchemaDentaireDto(SchemaDentaireMapper.patient(patient), dents(idPatient));
    }

    @Override
    public SchemaDentaireDto schemaDuDossier(long idDossier) {
        session.exigerRole(Role.MEDECIN);
        long idPatient = references.patientDuDossier(idDossier)
                .orElseThrow(() -> new ValidationException("Dossier médical introuvable."));
        return schema(idPatient);
    }

    @Override
    public DentDto changerEtatDent(EtatDentRequest r) {
        UtilisateurDetailsDto medecin = session.exigerRole(Role.MEDECIN);
        if (r == null) {
            throw new ValidationException("Aucune donnée saisie.");
        }
        Dent dent = dent(r.dent());
        if (r.etat() == null) {
            throw new ValidationException("Choisissez l'état de la dent.");
        }
        patient(r.idPatient());
        String remarque = Validation.texteFacultatif(r.remarque(), "La remarque", REMARQUE_MAX);
        EtatDentPatient etat = new EtatDentPatient(r.idPatient(), dent.numero(), r.etat(), remarque, maintenant(),
                medecin.id(), medecin.nomComplet());
        transactions.executer(() -> {
            schemas.enregistrerEtatDent(etat);
            if (!r.etat().aDesFaces()) {
                schemas.effacerFaces(r.idPatient(), dent.numero());
            }
            return null;
        });
        return dentDuPatient(r.idPatient(), dent.numero());
    }

    @Override
    public DentDto changerEtatFace(EtatFaceRequest r) {
        UtilisateurDetailsDto medecin = session.exigerRole(Role.MEDECIN);
        if (r == null) {
            throw new ValidationException("Aucune donnée saisie.");
        }
        Dent dent = dent(r.dent());
        if (r.face() == null) {
            throw new ValidationException("Choisissez la face de la dent.");
        }
        if (r.etat() == null) {
            throw new ValidationException("Choisissez l'état de la face.");
        }
        patient(r.idPatient());
        boolean absente = schemas.etatsDents(r.idPatient()).stream()
                .anyMatch(e -> e.dent() == dent.numero() && !e.etat().aDesFaces());
        if (absente) {
            throw new ValidationException("La dent " + dent.numero()
                    + " est marquée absente : changez d'abord l'état de la dent.");
        }
        String remarque = Validation.texteFacultatif(r.remarque(), "La remarque", REMARQUE_MAX);
        schemas.enregistrerEtatFace(new EtatFacePatient(r.idPatient(), dent.numero(), r.face(), r.etat(), remarque,
                maintenant(), medecin.id(), medecin.nomComplet()));
        return dentDuPatient(r.idPatient(), dent.numero());
    }

    @Override
    public List<ActeDentDto> historique(long idPatient, int numero) {
        session.exigerRole(Role.MEDECIN);
        Dent dent = dent(numero);
        patient(idPatient);
        return references.actesDuPatient(idPatient).stream()
                .filter(a -> a.dent() == dent.numero())
                .map(SchemaDentaireMapper::acte).toList();
    }

    /** Assemble les 32 dents : état enregistré (ou présente), faces enregistrées (ou saines), nombre d'actes. */
    private List<DentDto> dents(long idPatient) {
        Map<Integer, EtatDentPatient> etats = new HashMap<>();
        for (EtatDentPatient e : schemas.etatsDents(idPatient)) {
            etats.put(e.dent(), e);
        }
        Map<Integer, Map<Face, EtatFacePatient>> faces = new HashMap<>();
        for (EtatFacePatient f : schemas.etatsFaces(idPatient)) {
            faces.computeIfAbsent(f.dent(), k -> new EnumMap<>(Face.class)).put(f.face(), f);
        }
        Map<Integer, Integer> actes = new HashMap<>();
        for (ActeSurDent a : references.actesDuPatient(idPatient)) {
            actes.merge(a.dent(), 1, Integer::sum);
        }
        List<DentDto> liste = new ArrayList<>(32);
        for (Dent d : Dent.toutes()) {
            liste.add(SchemaDentaireMapper.dent(d, etats.get(d.numero()),
                    faces.getOrDefault(d.numero(), Map.of()), actes.getOrDefault(d.numero(), 0)));
        }
        return liste;
    }

    private DentDto dentDuPatient(long idPatient, int numero) {
        return dents(idPatient).stream().filter(d -> d.numero() == numero).findFirst().orElseThrow();
    }

    private PatientDentaire patient(long idPatient) {
        return references.findPatient(idPatient)
                .orElseThrow(() -> new ValidationException("Choisissez un patient existant."));
    }

    private static Dent dent(int numero) {
        if (!Dent.valide(numero)) {
            throw new ValidationException("Numéro de dent invalide : " + numero
                    + " (attendu : 11 à 18, 21 à 28, 31 à 38 ou 41 à 48).");
        }
        return new Dent(numero);
    }

    private static LocalDateTime maintenant() {
        return LocalDateTime.now().truncatedTo(ChronoUnit.SECONDS);
    }
}
