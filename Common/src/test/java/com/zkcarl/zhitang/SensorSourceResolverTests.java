package com.zkcarl.zhitang;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import org.junit.Test;

public class SensorSourceResolverTests {
    @Test
    public void resolvesKnownFallbackKindsWithoutSnapshot() {
        assertEquals("Libre2", SensorSourceResolver.resolveSourceInfo(null, SensorSourceResolver.SENSOR_KIND_LIBRE2));
        assertEquals("Libre3", SensorSourceResolver.resolveSourceInfo(null, SensorSourceResolver.SENSOR_KIND_LIBRE3));
        assertEquals("Sibionics", SensorSourceResolver.resolveSourceInfo(null, SensorSourceResolver.SENSOR_KIND_SIBIONICS));
        assertEquals("Sibionics", SensorSourceResolver.resolveSourceInfo(null, SensorSourceResolver.SENSOR_KIND_SIBIONICS_GS3));
        assertEquals("AccuChek", SensorSourceResolver.resolveSourceInfo(null, SensorSourceResolver.SENSOR_KIND_ACCUCHEK));
        assertEquals("G7", SensorSourceResolver.resolveSourceInfo(null, SensorSourceResolver.SENSOR_KIND_DEXCOM));
    }

    @Test
    public void unresolvedFallbackDoesNotLie() {
        assertEquals("Unknown", SensorSourceResolver.resolveSourceInfo(null, 0));
        assertEquals("Unknown", SensorSourceResolver.resolveSourceInfo(null, -1));
    }

    @Test
    public void genericFamilyHasNoKindOfItsOwn() {
        assertEquals(SensorSourceResolver.SENSOR_KIND_UNKNOWN,
                SensorSourceResolver.kindForManagedFamily(com.zkcarl.zhitang.drivers.ManagedSensorUiFamily.GENERIC));
        assertEquals(SensorSourceResolver.SENSOR_KIND_NIGHTSCOUT,
                SensorSourceResolver.kindForManagedFamily(com.zkcarl.zhitang.drivers.ManagedSensorUiFamily.NIGHTSCOUT));
        assertEquals(SensorSourceResolver.SENSOR_KIND_MEDTRUM,
                SensorSourceResolver.kindForManagedFamily(com.zkcarl.zhitang.drivers.ManagedSensorUiFamily.MEDTRUM));
    }

    @Test
    public void stampedManagedFamilyOutranksLibreByElimination() {
        // Codes are ManagedSensorUiFamily.nativeCode; native says Libre 2 for all of these shells.
        final int libre2 = SensorSourceResolver.SENSOR_KIND_LIBRE2;
        assertEquals(SensorSourceResolver.SENSOR_KIND_MQ, SensorSourceResolver.kindForSnapshot(libre2, 1));
        assertEquals(SensorSourceResolver.SENSOR_KIND_AIDEX, SensorSourceResolver.kindForSnapshot(libre2, 2));
        assertEquals(SensorSourceResolver.SENSOR_KIND_ICAN, SensorSourceResolver.kindForSnapshot(libre2, 3));
        assertEquals(SensorSourceResolver.SENSOR_KIND_ANYTIME, SensorSourceResolver.kindForSnapshot(libre2, 4));
        assertEquals(SensorSourceResolver.SENSOR_KIND_OTTAI, SensorSourceResolver.kindForSnapshot(libre2, 5));
        assertEquals(SensorSourceResolver.SENSOR_KIND_SIBIONICS, SensorSourceResolver.kindForSnapshot(libre2, 6));
        assertEquals(SensorSourceResolver.SENSOR_KIND_NIGHTSCOUT, SensorSourceResolver.kindForSnapshot(libre2, 7));
        // Codes above 7 use the fourth family bit (the formerly reserved one).
        assertEquals(SensorSourceResolver.SENSOR_KIND_MEDTRUM, SensorSourceResolver.kindForSnapshot(libre2, 8));
        assertEquals(SensorSourceResolver.SENSOR_KIND_LIBRE3, SensorSourceResolver.kindForSnapshot(libre2, 9));
        assertFalse(SensorSourceResolver.isLibreKind(SensorSourceResolver.kindForSnapshot(libre2, 5)));
    }

    @Test
    public void unstampedShellKeepsItsNativeKind() {
        assertEquals(SensorSourceResolver.SENSOR_KIND_LIBRE2,
                SensorSourceResolver.kindForSnapshot(SensorSourceResolver.SENSOR_KIND_LIBRE2, 0));
        assertEquals(SensorSourceResolver.SENSOR_KIND_DEXCOM,
                SensorSourceResolver.kindForSnapshot(SensorSourceResolver.SENSOR_KIND_DEXCOM, 0));
    }
}
