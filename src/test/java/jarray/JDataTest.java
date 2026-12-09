package jarray;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class JDataTest {
    @Test void arrayAndListShareTheJDataContract() {
        JData array = JArray.fromArray(new int[]{1, 2, 2, 5});
        JData list = JList.of(1, 2, 2, 5);
        for (JData data : new JData[]{array, list}) {
            assertEquals(4, data.count());
            assertEquals(10.0, data.sum());
            assertEquals(2.5, data.mean());
            assertEquals(2.0, data.median());
            assertEquals(2.0, data.mode());
            assertEquals(1.0, data.min());
            assertEquals(5.0, data.max());
            assertEquals(2.25, data.variance());
            assertEquals(1.5, data.std());
        }
    }

    @Test void axisReductionsRemoveTheRequestedDimension() {
        JArray matrix = JArray.fromArray(new int[]{1, 2, 3, 4, 5, 6}).reshape(2, 3);
        assertArrayEquals(new double[]{5, 7, 9}, matrix.sum(0).toDoubleArray());
        assertArrayEquals(new double[]{6, 15}, matrix.sum(1).toDoubleArray());
        assertArrayEquals(new double[]{2.5, 3.5, 4.5}, matrix.mean(0).toDoubleArray());
        assertArrayEquals(new double[]{1, 2, 3}, matrix.min(0).toDoubleArray());
        assertThrows(IllegalArgumentException.class, () -> matrix.sum(2));
    }

    @Test void listGrowthAndConversionsRetainPrimitiveValues() {
        JList list = new JList();
        list.addInt(10); list.addInt(20); list.addInt(30);
        list.insert(1, 15); list.removeAt(0);
        assertArrayEquals(new int[]{15, 20, 30}, list.toIntArray());
        assertArrayEquals(new int[]{15, 20, 30}, list.toJArray().toIntArray());
        assertArrayEquals(new int[]{15, 20, 30}, list.toJArray().toJList().toIntArray());
    }

    @Test void statisticsRejectEmptyAndNonNumericData() {
        assertThrows(IllegalStateException.class, () -> new JList().mean());
        assertThrows(IllegalStateException.class, () -> JList.of("no").sum());
        assertThrows(IllegalStateException.class, () -> JList.of(1).varianceSample());
    }
}
