package ma.emsi.cabinet.service.patient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.dto.request.patient.PatientCreateRequest;
import ma.emsi.cabinet.dto.request.patient.PatientUpdateRequest;
import ma.emsi.cabinet.model.enums.GroupeSanguin;
import ma.emsi.cabinet.service.impl.patient.PatientFormValidatorImpl;

/** Règles de saisie du formulaire patient : erreurs retournées par champ. */
class PatientFormValidatorImplTest {

    private final PatientFormValidatorImpl validateur = new PatientFormValidatorImpl();

    private static PatientCreateRequest creation(String nom, Integer age, String email, String telephone) {
        return new PatientCreateRequest(nom, null, age, null, null, null, telephone, email, null, null,
                GroupeSanguin.INCONNU, null, null, null, null, null, List.of());
    }

    @Test
    void unFormulaireCompletNeProduitAucuneErreur() {
        assertTrue(validateur.validate(creation("Alami", 20, "sara@example.ma", "0611000001")).isEmpty());
    }

    @Test
    void chaqueErreurEstRattacheeASonChamp() {
        var erreurs = validateur.validate(creation("", 150, "sara@", "12"));

        assertEquals("Le nom est obligatoire", erreurs.get("nom"));
        assertEquals("L'âge doit être entre 0 et 130", erreurs.get("age"));
        assertEquals("Adresse email invalide", erreurs.get("email"));
        assertEquals("Numéro de téléphone invalide", erreurs.get("telephone"));
    }

    @Test
    void laModificationExigeUnPatientExistant() {
        var demande = new PatientUpdateRequest(null, "Alami", null, 20, null, null, null, null, null, null,
                null, GroupeSanguin.INCONNU, null, null, null, null, List.of());

        assertEquals("Patient invalide", validateur.validate(demande).get("idPatient"));
    }
}
