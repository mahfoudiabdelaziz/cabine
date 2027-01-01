package ma.emsi.cabinet.service.patient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.dto.request.patient.PatientCreateRequest;
import ma.emsi.cabinet.exception.AccessDeniedException;
import ma.emsi.cabinet.model.entity.patient.Antecedent;
import ma.emsi.cabinet.model.entity.patient.DossierMedical;
import ma.emsi.cabinet.model.entity.patient.Patient;
import ma.emsi.cabinet.model.entity.utilisateur.Role;
import ma.emsi.cabinet.model.enums.GroupeSanguin;
import ma.emsi.cabinet.model.enums.Sexe;
import ma.emsi.cabinet.repository.api.patient.PatientRepo;
import ma.emsi.cabinet.service.api.patient.AntecedentService;
import ma.emsi.cabinet.service.api.patient.DossierMedicalService;
import ma.emsi.cabinet.service.api.utilisateur.SessionService;
import ma.emsi.cabinet.service.impl.patient.PatientFormValidatorImpl;
import ma.emsi.cabinet.service.impl.patient.PatientRegistrationServiceImpl;
import ma.emsi.cabinet.service.shared.exception.ServiceException;
import ma.emsi.cabinet.service.shared.transaction.JdbcTransactionManager;
import ma.emsi.cabinet.support.ConnexionEspion;
import ma.emsi.cabinet.support.Sessions;

/**
 * Inscription d'un patient : patient + dossier initial + antécédents dans une seule transaction.
 * Les dépendances sont de faux objets (pas de base) : on vérifie le commit, le rollback et les droits.
 */
class PatientRegistrationServiceImplTest {

    private final ConnexionEspion espion = new ConnexionEspion();
    private final List<Patient> patientsEnregistres = new ArrayList<>();
    private boolean dossierEnErreur;

    private PatientRegistrationServiceImpl service(SessionService session) {
        PatientRepo repo = faux(PatientRepo.class, (nom, args) -> {
            if (nom.equals("save")) {
                Patient p = (Patient) args[0];
                p.setIdPatient((long) patientsEnregistres.size() + 1);   // identifiant donné par MySQL
                patientsEnregistres.add(p);
                return p;
            }
            throw new UnsupportedOperationException(nom);
        });
        AntecedentService antecedents = faux(AntecedentService.class, (nom, args) -> switch (nom) {
            case "resolveActive" -> List.<Antecedent>of();
            case "replaceForPatient" -> null;
            default -> throw new UnsupportedOperationException(nom);
        });
        DossierMedicalService dossiers = faux(DossierMedicalService.class, (nom, args) -> {
            if (nom.equals("createInitialDossier")) {
                if (dossierEnErreur) {
                    throw new ServiceException("Erreur simulée pendant la création du dossier");
                }
                Patient p = (Patient) args[0];
                DossierMedical d = p.getDossierMedical();
                d.setIdDossier(10L);
                return d;
            }
            throw new UnsupportedOperationException(nom);
        });
        return new PatientRegistrationServiceImpl(repo, antecedents, dossiers, new PatientFormValidatorImpl(),
                new JdbcTransactionManager(espion.connexion()), session);
    }

    private static PatientCreateRequest demande(String nom, String email) {
        return new PatientCreateRequest(nom, "Sara", 20, LocalDate.of(2006, 4, 12), Sexe.Femme, "PA999001",
                "0611000001", email, "Rabat", "Étudiante", GroupeSanguin.A_POSITIF, "CNSS", "ASS-1",
                "Khadija Alami", "0621000001", null, List.of());
    }

    @Test
    void uneSecretaireInscritUnPatientEtLaTransactionEstValidee() {
        var resultat = service(Sessions.avec(3, Role.SECRETAIRE)).register(demande("Alami", "sara@example.ma"));

        assertNotNull(resultat.id());
        assertEquals("Sara Alami", resultat.nomComplet());
        assertEquals(1, patientsEnregistres.size());
        assertEquals(1, espion.commits());
        assertEquals(0, espion.rollbacks());
    }

    @Test
    void siLaCreationDuDossierEchoueToutEstAnnule() {
        dossierEnErreur = true;
        var service = service(Sessions.avec(2, Role.MEDECIN));

        assertThrows(ServiceException.class, () -> service.register(demande("Alami", "sara@example.ma")));
        assertEquals(1, espion.rollbacks(), "la transaction doit être annulée");
        assertEquals(0, espion.commits(), "rien ne doit être validé");
    }

    @Test
    void unFormulaireInvalideEstRefuseAvantToutAccesALaBase() {
        var service = service(Sessions.avec(3, Role.SECRETAIRE));

        var erreur = assertThrows(ServiceException.class, () -> service.register(demande("  ", "pas-un-email")));
        assertTrue(erreur.getMessage().contains("Le nom est obligatoire"));
        assertTrue(erreur.getMessage().contains("Adresse email invalide"));
        assertFalse(espion.transactionOuverte(), "aucune transaction ne doit être ouverte");
        assertTrue(patientsEnregistres.isEmpty());
    }

    @Test
    void lAdministrateurNEstPasActeurDuModulePatient() {
        var service = service(Sessions.avec(1, Role.ADMIN));

        assertThrows(AccessDeniedException.class, () -> service.register(demande("Alami", "sara@example.ma")));
        assertTrue(patientsEnregistres.isEmpty());
    }

    // ------------------------------------------------------------------ faux objets

    interface Reponse {
        Object appel(String methode, Object[] args);
    }

    @SuppressWarnings("unchecked")
    private static <T> T faux(Class<T> type, Reponse reponse) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, (proxy, m, args) -> {
            if (m.getDeclaringClass() == Object.class) {
                return switch (m.getName()) {
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> "Faux " + type.getSimpleName();
                };
            }
            return reponse.appel(m.getName(), args);
        });
    }
}
