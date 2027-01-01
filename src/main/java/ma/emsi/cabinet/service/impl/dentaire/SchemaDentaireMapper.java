package ma.emsi.cabinet.service.impl.dentaire;

import java.time.LocalDate;
import java.time.Period;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import ma.emsi.cabinet.dto.response.dentaire.ActeDentDto;
import ma.emsi.cabinet.dto.response.dentaire.DentDto;
import ma.emsi.cabinet.dto.response.dentaire.FaceDto;
import ma.emsi.cabinet.dto.response.dentaire.PatientDentaireDto;
import ma.emsi.cabinet.model.entity.dentaire.ActeSurDent;
import ma.emsi.cabinet.model.entity.dentaire.Dent;
import ma.emsi.cabinet.model.entity.dentaire.EtatDent;
import ma.emsi.cabinet.model.entity.dentaire.EtatDentPatient;
import ma.emsi.cabinet.model.entity.dentaire.EtatFace;
import ma.emsi.cabinet.model.entity.dentaire.EtatFacePatient;
import ma.emsi.cabinet.model.entity.dentaire.Face;
import ma.emsi.cabinet.model.entity.dentaire.PatientDentaire;

/** Conversion des entités du schéma dentaire en DTO pour l'écran. Les valeurs par défaut sont ajoutées ici. */
final class SchemaDentaireMapper {

    private SchemaDentaireMapper() {
    }

    static PatientDentaireDto patient(PatientDentaire p) {
        LocalDate naissance = p.dateNaissance();
        Integer age = naissance == null ? null : Period.between(naissance, LocalDate.now()).getYears();
        return new PatientDentaireDto(p.id(), p.nomComplet(), p.cin(), age);
    }

    /**
     * @param etat  null si la dent n'a jamais été notée : elle est alors présente
     * @param faces constats enregistrés ; une face absente de la map est saine
     */
    static DentDto dent(Dent d, EtatDentPatient etat, Map<Face, EtatFacePatient> faces, int nombreActes) {
        List<FaceDto> liste = new ArrayList<>(Face.values().length);
        for (Face f : Face.values()) {
            liste.add(face(d, f, faces.get(f)));
        }
        return new DentDto(d.numero(), d.nom(), d.type(), d.maxillaire(),
                etat == null ? EtatDent.PRESENTE : etat.etat(),
                etat == null ? null : etat.remarque(),
                etat == null ? null : etat.majLe(),
                etat == null ? null : etat.nomMedecin(),
                liste, nombreActes);
    }

    static FaceDto face(Dent d, Face f, EtatFacePatient e) {
        return new FaceDto(f, f.code(d), f.libelle(d),
                e == null ? EtatFace.SAINE : e.etat(),
                e == null ? null : e.remarque(),
                e == null ? null : e.constateLe(),
                e == null ? null : e.nomMedecin());
    }

    static ActeDentDto acte(ActeSurDent a) {
        return new ActeDentDto(a.date(), a.libelle(), a.quantite(), a.nomMedecin(), a.statutConsultation());
    }
}
