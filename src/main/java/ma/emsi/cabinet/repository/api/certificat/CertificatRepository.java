package ma.emsi.cabinet.repository.api.certificat;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import ma.emsi.cabinet.model.entity.certificat.Certificat;
import ma.emsi.cabinet.model.entity.certificat.CertificatDetaille;

/** Persistance des certificats médicaux (table certificats). */
public interface CertificatRepository {

    /** Enregistre le certificat et renseigne son identifiant. */
    void save(Certificat certificat);

    Optional<CertificatDetaille> findById(long id);

    /**
     * Certificats émis entre deux dates (incluses), les plus récents d'abord.
     * @param recherche texte cherché dans le numéro, le nom, le prénom ou le CIN du patient ; null pour tout
     */
    List<CertificatDetaille> findByPeriode(LocalDate debut, LocalDate fin, String recherche);

    boolean existsByNumero(String numero);

    /** Passe un certificat VALIDE à ANNULE. Retourne false s'il n'était pas (ou plus) valide. */
    boolean annuler(long id, String motif);
}
