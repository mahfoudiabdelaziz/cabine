package ma.emsi.cabinet.dto.response.consultation;

/** Dossier patient proposé dans la liste déroulante (données du module Patients, lecture seule). */
public record DossierOptionDto(Long id, String numero, String patient) {

    @Override
    public String toString() {
        return patient + "  [" + numero + "]";
    }
}
