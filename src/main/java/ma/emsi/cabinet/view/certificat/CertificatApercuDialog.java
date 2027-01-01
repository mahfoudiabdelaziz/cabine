package ma.emsi.cabinet.view.certificat;

import java.awt.Window;

import ma.emsi.cabinet.dto.response.cabinet.EnteteCabinetDto;
import ma.emsi.cabinet.dto.response.certificat.CertificatDto;
import ma.emsi.cabinet.view.impression.ApercuDocumentDialog;

/** Aperçu du certificat, à imprimer ou à enregistrer en PDF. Un certificat annulé se consulte seulement. */
public class CertificatApercuDialog extends ApercuDocumentDialog {

    private static final long serialVersionUID = 1L;

    public CertificatApercuDialog(Window parent, CertificatDto certificat, EnteteCabinetDto cabinet) {
        super(parent, "Certificat " + certificat.numero(), certificat.numero(), CertificatHtml.rendre(certificat, cabinet));
        if (certificat.annule()) {
            interdireImpression("Un certificat annulé ne peut pas être imprimé.");
        }
    }
}
