package ma.emsi.cabinet.model.dentaire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import ma.emsi.cabinet.model.entity.dentaire.Dent;
import ma.emsi.cabinet.model.entity.dentaire.Face;
import ma.emsi.cabinet.model.entity.dentaire.TypeDent;

class DentTest {

    @ParameterizedTest
    @ValueSource(ints = {11, 18, 21, 28, 31, 38, 41, 48})
    void lesNumerosFdiDesDentsPermanentesSontValides(int numero) {
        assertTrue(Dent.valide(numero));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 9, 10, 19, 20, 29, 30, 39, 40, 49, 51, 85, 99, -11})
    void lesAutresNumerosSontRefuses(int numero) {
        assertFalse(Dent.valide(numero));
        assertThrows(IllegalArgumentException.class, () -> new Dent(numero));
    }

    @Test
    void laPositionDonneLeTypeDeDent() {
        assertEquals(TypeDent.INCISIVE, new Dent(11).type());
        assertEquals(TypeDent.INCISIVE, new Dent(42).type());
        assertEquals(TypeDent.CANINE, new Dent(33).type());
        assertEquals(TypeDent.PREMOLAIRE, new Dent(24).type());
        assertEquals(TypeDent.PREMOLAIRE, new Dent(45).type());
        assertEquals(TypeDent.MOLAIRE, new Dent(16).type());
        assertEquals(TypeDent.MOLAIRE, new Dent(38).type());
    }

    @Test
    void leQuadrantDonneLArcadeEtLeCote() {
        Dent d = new Dent(36);
        assertEquals(3, d.quadrant());
        assertEquals(6, d.position());
        assertFalse(d.maxillaire());
        assertFalse(d.coteDroit());
        assertTrue(new Dent(14).maxillaire());
        assertTrue(new Dent(14).coteDroit());
        assertTrue(new Dent(47).coteDroit());
    }

    @Test
    void leNomEstLisibleEnFrancais() {
        assertEquals("Première molaire inférieure gauche", new Dent(36).nom());
        assertEquals("Incisive centrale supérieure droite", new Dent(11).nom());
        assertEquals("Canine inférieure droite", new Dent(43).nom());
        assertEquals("Troisième molaire supérieure gauche", new Dent(28).nom());
    }

    @Test
    void leSchemaSuitLOrdreDuPraticienFaceAuPatient() {
        List<Dent> haut = Dent.arcadeSuperieure();
        assertEquals(16, haut.size());
        assertEquals(18, haut.get(0).numero());
        assertEquals(11, haut.get(7).numero());
        assertEquals(21, haut.get(8).numero());
        assertEquals(28, haut.get(15).numero());
        List<Dent> bas = Dent.arcadeInferieure();
        assertEquals(48, bas.get(0).numero());
        assertEquals(41, bas.get(7).numero());
        assertEquals(31, bas.get(8).numero());
        assertEquals(38, bas.get(15).numero());
        assertEquals(32, new HashSet<>(Dent.toutes()).size());
    }

    @Test
    void lesFacesPrennentLeNomAdapteALaDent() {
        assertEquals("Palatine", Face.LINGUALE.libelle(new Dent(16)));
        assertEquals("P", Face.LINGUALE.code(new Dent(16)));
        assertEquals("Linguale", Face.LINGUALE.libelle(new Dent(46)));
        assertEquals("L", Face.LINGUALE.code(new Dent(46)));
        assertEquals("Bord incisif", Face.OCCLUSALE.libelle(new Dent(13)));
        assertEquals("I", Face.OCCLUSALE.code(new Dent(13)));
        assertEquals("Occlusale", Face.OCCLUSALE.libelle(new Dent(36)));
        assertEquals("O", Face.OCCLUSALE.code(new Dent(36)));
        assertEquals("V", Face.VESTIBULAIRE.code(new Dent(21)));
    }

    @Test
    void lesMolairesDuHautOntTroisRacinesEtCellesDuBasDeux() {
        assertEquals(3, TypeDent.MOLAIRE.racines(true));
        assertEquals(2, TypeDent.MOLAIRE.racines(false));
        assertEquals(1, TypeDent.CANINE.racines(true));
    }
}
