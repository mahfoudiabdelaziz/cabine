package ma.emsi.cabinet.view.facturation;

import java.awt.Window;

import ma.emsi.cabinet.dto.response.cabinet.EnteteCabinetDto;
import ma.emsi.cabinet.dto.response.facturation.FactureDetailsDto;
import ma.emsi.cabinet.view.impression.ApercuDocumentDialog;

/** Aperçu de la facture, à imprimer ou à enregistrer en PDF. */
public class FactureApercuDialog extends ApercuDocumentDialog {

    private static final long serialVersionUID = 1L;

    public FactureApercuDialog(Window parent, FactureDetailsDto facture, EnteteCabinetDto cabinet) {
        super(parent, "Facture " + facture.numero(), facture.numero(), FactureHtml.rendre(facture, cabinet));
    }
}
