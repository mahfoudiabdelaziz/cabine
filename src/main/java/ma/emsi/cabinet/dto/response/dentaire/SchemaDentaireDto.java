package ma.emsi.cabinet.dto.response.dentaire;

import java.util.List;

import ma.emsi.cabinet.model.entity.dentaire.EtatDent;
import ma.emsi.cabinet.model.entity.dentaire.EtatFace;

/** Schéma dentaire complet d'un patient : ses 32 dents, dans l'ordre du schéma (haut puis bas). */
public record SchemaDentaireDto(PatientDentaireDto patient, List<DentDto> dents) {

    public SchemaDentaireDto {
        dents = List.copyOf(dents);
    }

    public DentDto dent(int numero) {
        return dents.stream().filter(d -> d.numero() == numero).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Dent absente du schéma : " + numero));
    }

    /** Nombre de faces dans cet état, toutes dents confondues. */
    public long nombreDeFaces(EtatFace etat) {
        return dents.stream().flatMap(d -> d.faces().stream()).filter(f -> f.etat() == etat).count();
    }

    public long nombreDeDents(EtatDent etat) {
        return dents.stream().filter(d -> d.etat() == etat).count();
    }
}
