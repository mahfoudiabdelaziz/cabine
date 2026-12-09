package ma.emsi.cabinet.model.entity.patient;

import java.util.Objects;
import ma.emsi.cabinet.model.enums.PrioriteAntecedent;
import ma.emsi.cabinet.model.enums.TypeAntecedent;

/**
 * Élément du référentiel des antécédents (allergie, maladie, traitement...).
 *
 * <p>Repris du module Patient de DentalPro. Le code généré par Lombok dans la version d'origine
 * (getters, setters, constructeurs, builder, equals/hashCode, toString) est écrit explicitement,
 * car le projet du groupe n'utilise pas Lombok.</p>
 */
public class Antecedent {

    private Long idAntecedent;
    private String code;
    private TypeAntecedent type;
    private String libelle;
    private String description;
    private PrioriteAntecedent priorite = PrioriteAntecedent.MOYENNE; // par défaut : moyenne
    private boolean actif = true;                                    // par défaut : actif

    public Antecedent() {
    }

    public Antecedent(Long idAntecedent, String code, TypeAntecedent type, String libelle,
                      String description, PrioriteAntecedent priorite, boolean actif) {
        this.idAntecedent = idAntecedent;
        this.code = code;
        this.type = type;
        this.libelle = libelle;
        this.description = description;
        this.priorite = priorite;
        this.actif = actif;
    }

    public static Builder builder() {
        return new Builder();
    }

    public Long getIdAntecedent() {
        return idAntecedent;
    }

    public void setIdAntecedent(Long idAntecedent) {
        this.idAntecedent = idAntecedent;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public TypeAntecedent getType() {
        return type;
    }

    public void setType(TypeAntecedent type) {
        this.type = type;
    }

    public String getLibelle() {
        return libelle;
    }

    public void setLibelle(String libelle) {
        this.libelle = libelle;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public PrioriteAntecedent getPriorite() {
        return priorite;
    }

    public void setPriorite(PrioriteAntecedent priorite) {
        this.priorite = priorite;
    }

    public boolean isActif() {
        return actif;
    }

    public void setActif(boolean actif) {
        this.actif = actif;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Antecedent autre)) return false;
        return actif == autre.actif
                && Objects.equals(idAntecedent, autre.idAntecedent)
                && Objects.equals(code, autre.code)
                && type == autre.type
                && Objects.equals(libelle, autre.libelle)
                && Objects.equals(description, autre.description)
                && priorite == autre.priorite;
    }

    @Override
    public int hashCode() {
        return Objects.hash(idAntecedent, code, type, libelle, description, priorite, actif);
    }

    @Override
    public String toString() {
        return "Antecedent(idAntecedent=" + idAntecedent + ", code=" + code + ", type=" + type
                + ", libelle=" + libelle + ", priorite=" + priorite + ", actif=" + actif + ")";
    }

    /** Construction pas à pas, avec les mêmes valeurs par défaut que les champs (priorité moyenne, actif). */
    public static final class Builder {
        private Long idAntecedent;
        private String code;
        private TypeAntecedent type;
        private String libelle;
        private String description;
        private PrioriteAntecedent priorite = PrioriteAntecedent.MOYENNE;
        private boolean actif = true;

        private Builder() {
        }

        public Builder idAntecedent(Long idAntecedent) {
            this.idAntecedent = idAntecedent;
            return this;
        }

        public Builder code(String code) {
            this.code = code;
            return this;
        }

        public Builder type(TypeAntecedent type) {
            this.type = type;
            return this;
        }

        public Builder libelle(String libelle) {
            this.libelle = libelle;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder priorite(PrioriteAntecedent priorite) {
            this.priorite = priorite;
            return this;
        }

        public Builder actif(boolean actif) {
            this.actif = actif;
            return this;
        }

        public Antecedent build() {
            return new Antecedent(idAntecedent, code, type, libelle, description, priorite, actif);
        }
    }
}
