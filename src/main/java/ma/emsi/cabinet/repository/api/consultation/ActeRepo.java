package ma.emsi.cabinet.repository.api.consultation;

import java.util.List;

import ma.emsi.cabinet.model.entity.consultation.Acte;

/** Persistance du catalogue des actes. Pas de suppression : désactivation. */
public interface ActeRepo {

    List<Acte> findAll();

    List<Acte> findActifs();

    Acte findById(Long id);

    /** Vrai si un autre acte (id différent de idExclu) porte déjà ce libellé, sans tenir compte de la casse. */
    boolean existsByLibelle(String libelle, Long idExclu);

    Acte save(Acte acte);

    boolean update(Acte acte);
}
