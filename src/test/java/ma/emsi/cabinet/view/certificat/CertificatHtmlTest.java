package ma.emsi.cabinet.view.certificat;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

import ma.emsi.cabinet.dto.response.certificat.CertificatDto;
import ma.emsi.cabinet.dto.response.certificat.EnteteCabinetDto;
import ma.emsi.cabinet.model.entity.certificat.TypeCertificat;

class CertificatHtmlTest {

    private static final LocalDate JOUR = LocalDate.of(2026, 12, 20);
    private static final EnteteCabinetDto CABINET = new EnteteCabinetDto("Cabinet <Test>", "1 rue A", "0500", "Rabat");

    private static CertificatDto certificat(TypeCertificat type, String sexe, Integer jours, LocalDateTime consultation,
                                            String statut) {
        LocalDate debut = jours == null ? null : JOUR;
        LocalDate fin = jours == null ? null : JOUR.plusDays(jours - 1L);
        return new CertificatDto(1, "CERT-20261220-AB12", type, type.libelle(), 7, "ALAMI Sara", "PA001001",
                LocalDate.of(2006, 4, 12), sexe, "Dr Youssef Alami", consultation == null ? null : 3L, consultation,
                JOUR, debut, fin, jours, "Ligne 1\nLigne <2>", statut, "ANNULE".equals(statut) ? "Doublon" : null);
    }

    @Test
    void lesFormulesSAccordentAvecLeSexeDuPatient() {
        String femme = CertificatHtml.attestation(certificat(TypeCertificat.REPOS, "Femme", 3, null, "VALIDE"));
        assertTrue(femme.contains("certifie que Mme ALAMI Sara, née le 12/04/2006, CIN PA001001, a été examinée"), femme);
        assertTrue(femme.contains("repos de 3 jours, du 20/12/2026 au 22/12/2026 inclus."), femme);

        String homme = CertificatHtml.attestation(certificat(TypeCertificat.DISPENSE_SPORT, "Homme", 1, null, "VALIDE"));
        assertTrue(homme.contains("M. ALAMI Sara, né le") && homme.contains("doit être dispensé de"), homme);
        assertTrue(homme.contains("pendant 1 jour, du 20/12/2026 au 20/12/2026 inclus."), homme);

        String inconnu = CertificatHtml.attestation(certificat(TypeCertificat.SOINS, null, null, null, "VALIDE"));
        assertTrue(inconnu.contains("M./Mme ALAMI Sara, né(e) le"), inconnu);
    }

    @Test
    void laPresenceReprendLaDateDeLaConsultation() {
        String avec = CertificatHtml.attestation(certificat(TypeCertificat.PRESENCE, "Femme", null,
                LocalDateTime.of(2026, 12, 18, 9, 30), "VALIDE"));
        assertTrue(avec.contains("s'est présentée à mon cabinet le 18/12/2026 à 09h30"), avec);
        String sans = CertificatHtml.attestation(certificat(TypeCertificat.PRESENCE, "Femme", null, null, "VALIDE"));
        assertTrue(sans.contains("à mon cabinet le 20/12/2026 pour des soins dentaires."), sans);
    }

    @Test
    void lHtmlEchappeLesSaisiesEtSignaleLAnnulation() {
        String valide = CertificatHtml.rendre(certificat(TypeCertificat.SOINS, "Femme", null, null, "VALIDE"), CABINET);
        assertTrue(valide.contains("Cabinet &lt;Test&gt;"));
        assertTrue(valide.contains("Ligne 1<br>Ligne &lt;2&gt;"));
        assertFalse(valide.contains("ANNULÉ"));

        String annule = CertificatHtml.rendre(certificat(TypeCertificat.SOINS, "Femme", null, null, "ANNULE"), CABINET);
        assertTrue(annule.contains("CERTIFICAT ANNULÉ") && annule.contains("Motif : Doublon"));
    }
}
