package ma.emsi.cabinet.view.ordonnance;

import java.awt.Window;

import ma.emsi.cabinet.dto.response.cabinet.EnteteCabinetDto;
import ma.emsi.cabinet.dto.response.ordonnance.OrdonnanceDetailsDto;
import ma.emsi.cabinet.view.impression.ApercuDocumentDialog;

/** Aperçu de l'ordonnance, à imprimer ou à enregistrer en PDF. */
public class OrdonnanceApercuDialog extends ApercuDocumentDialog {

    private static final long serialVersionUID = 1L;

    public OrdonnanceApercuDialog(Window parent, OrdonnanceDetailsDto ordonnance, EnteteCabinetDto cabinet) {
        super(parent, "Ordonnance " + ordonnance.numero(), ordonnance.numero(),
                OrdonnanceHtml.rendre(ordonnance, cabinet));
    }
}
