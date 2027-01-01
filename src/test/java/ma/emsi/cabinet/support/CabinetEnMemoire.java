package ma.emsi.cabinet.support;

import java.util.Optional;

import ma.emsi.cabinet.model.entity.cabinet.Cabinet;
import ma.emsi.cabinet.repository.api.cabinet.CabinetRepository;

/** Table cabinet en mémoire : vide au départ, une seule fiche. */
public class CabinetEnMemoire implements CabinetRepository {

    public Cabinet fiche;

    @Override
    public Optional<Cabinet> trouver() {
        return Optional.ofNullable(fiche);
    }

    @Override
    public Cabinet enregistrer(Cabinet cabinet) {
        fiche = cabinet.id() == null ? cabinet.avecId(1) : cabinet;
        return fiche;
    }
}
