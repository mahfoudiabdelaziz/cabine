package ma.emsi.cabinet.view.dentaire;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import ma.emsi.cabinet.model.entity.dentaire.Dent;
import ma.emsi.cabinet.model.entity.dentaire.Face;
import ma.emsi.cabinet.view.dentaire.GeometrieDent.Zone;

class GeometrieDentTest {

    private static final double T = 100;

    @Test
    void leCarreEstDecoupeEnCinqZones() {
        assertEquals(Zone.CENTRE, GeometrieDent.zoneA(50, 50, T));
        assertEquals(Zone.HAUT, GeometrieDent.zoneA(50, 10, T));
        assertEquals(Zone.BAS, GeometrieDent.zoneA(50, 90, T));
        assertEquals(Zone.GAUCHE, GeometrieDent.zoneA(10, 50, T));
        assertEquals(Zone.DROITE, GeometrieDent.zoneA(90, 50, T));
        assertEquals(Zone.HAUT, GeometrieDent.zoneA(20, 15, T), "au-dessus de la diagonale");
        assertEquals(Zone.GAUCHE, GeometrieDent.zoneA(15, 20, T), "sous la diagonale");
        assertNull(GeometrieDent.zoneA(-1, 50, T));
        assertNull(GeometrieDent.zoneA(50, 101, T));
    }

    @Test
    void enHautLeVestibulaireEstVersLeHautEtLeMesialVersLeMilieuDuSchema() {
        Dent d16 = new Dent(16);                 // haut, côté droit du patient : à gauche du schéma
        assertEquals(Face.VESTIBULAIRE, GeometrieDent.faceDeZone(Zone.HAUT, d16));
        assertEquals(Face.LINGUALE, GeometrieDent.faceDeZone(Zone.BAS, d16));
        assertEquals(Face.MESIALE, GeometrieDent.faceDeZone(Zone.DROITE, d16));
        assertEquals(Face.DISTALE, GeometrieDent.faceDeZone(Zone.GAUCHE, d16));
        assertEquals(Face.OCCLUSALE, GeometrieDent.faceDeZone(Zone.CENTRE, d16));
        assertEquals(Face.MESIALE, GeometrieDent.faceDeZone(Zone.GAUCHE, new Dent(26)));
    }

    @Test
    void enBasLeVestibulaireEstVersLeBas() {
        Dent d36 = new Dent(36);                 // bas, côté gauche du patient : à droite du schéma
        assertEquals(Face.LINGUALE, GeometrieDent.faceDeZone(Zone.HAUT, d36));
        assertEquals(Face.VESTIBULAIRE, GeometrieDent.faceDeZone(Zone.BAS, d36));
        assertEquals(Face.MESIALE, GeometrieDent.faceDeZone(Zone.GAUCHE, d36));
        assertEquals(Face.DISTALE, GeometrieDent.faceDeZone(Zone.DROITE, d36));
        assertEquals(Face.MESIALE, GeometrieDent.faceDeZone(Zone.DROITE, new Dent(46)));
    }

    @ParameterizedTest
    @ValueSource(ints = {11, 16, 23, 27, 31, 35, 44, 48})
    void chaqueFaceAUneSeuleZone(int numero) {
        Dent d = new Dent(numero);
        for (Face f : Face.values()) {
            assertEquals(f, GeometrieDent.faceDeZone(GeometrieDent.zoneDeFace(f, d), d));
        }
    }

    @Test
    void enTroisDimensionsLeMesialRegardeLeMilieuDeLaBouche() {
        assertTrue(GeometrieDent.mesialVersXPositif(new Dent(46)));
        assertFalse(GeometrieDent.mesialVersXPositif(new Dent(36)));
        assertFalse(GeometrieDent.mesialVersXPositif(new Dent(16)));   // retournée : x inversé
        assertTrue(GeometrieDent.mesialVersXPositif(new Dent(26)));
        assertEquals(1, GeometrieDent.coteEcranMesial(new Dent(16)));
        assertEquals(-1, GeometrieDent.coteEcranMesial(new Dent(36)));
    }

    @Test
    void laParoiDeLaCouronneEstPartageeEnQuatreSecteurs() {
        assertEquals(Face.VESTIBULAIRE, GeometrieDent.faceLaterale(0, -1, true));
        assertEquals(Face.LINGUALE, GeometrieDent.faceLaterale(0, 1, true));
        assertEquals(Face.MESIALE, GeometrieDent.faceLaterale(1, 0, true));
        assertEquals(Face.DISTALE, GeometrieDent.faceLaterale(-1, 0, true));
        assertEquals(Face.MESIALE, GeometrieDent.faceLaterale(-1, 0.2, false));
        assertEquals(Face.VESTIBULAIRE, GeometrieDent.faceLaterale(0.7, -0.72, true), "au-delà de 45°");
    }
}
