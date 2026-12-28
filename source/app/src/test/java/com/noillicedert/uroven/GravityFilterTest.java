package com.noillicedert.uroven;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class GravityFilterTest {
    private static final float G = 9.81f;

    @Test
    public void firstSampleAfterResetIsAcceptedImmediately() {
        GravityFilter filter = new GravityFilter();
        filter.add(1f, 2f, 3f, false);
        assertEquals(1f, filter.x(), 0.0001f);
        assertEquals(2f, filter.y(), 0.0001f);
        assertEquals(3f, filter.z(), 0.0001f);

        filter.add(4f, 5f, 6f, false);
        filter.reset();
        filter.add(-1f, -2f, -3f, true);
        assertEquals(-1f, filter.x(), 0.0001f);
        assertEquals(-2f, filter.y(), 0.0001f);
        assertEquals(-3f, filter.z(), 0.0001f);
    }

    @Test
    public void gravityStepReachesNinetyPercentInThreeSamples() {
        GravityFilter filter = new GravityFilter();
        filter.add(0f, G, 0f, false);

        filter.add(G, 0f, 0f, false);
        filter.add(G, 0f, 0f, false);
        assertEquals(84f, filter.x() / G * 100f, 0.01f);
        assertTrue("после двух отсчётов отклик ещё меньше 90%",
                filter.x() / G < 0.90f);

        filter.add(G, 0f, 0f, false);
        assertTrue("за три отсчёта должно прийти не меньше 90% изменения",
                filter.x() / G >= 0.90f);
        assertEquals(93.6f, filter.x() / G * 100f, 0.01f);
        assertEquals(6.4f, filter.y() / G * 100f, 0.01f);
        assertEquals(0f, filter.z(), 0.0001f);
    }

    @Test
    public void accelerometerStepReachesNinetyPercentInSevenSamples() {
        GravityFilter filter = new GravityFilter();
        filter.add(0f, G, 0f, true);

        for (int i = 0; i < 6; i++) {
            filter.add(G, 0f, 0f, true);
        }
        assertTrue("после шести отсчётов отклик ещё меньше 90%",
                filter.x() / G < 0.90f);

        filter.add(G, 0f, 0f, true);
        assertTrue("за семь отсчётов должно прийти не меньше 90% изменения",
                filter.x() / G >= 0.90f);
        assertEquals(91.7647f, filter.x() / G * 100f, 0.01f);
    }

    @Test
    public void gravitySensorRespondsFasterThanRawAccelerometer() {
        GravityFilter gravitySensor = new GravityFilter();
        GravityFilter accelerometer = new GravityFilter();
        gravitySensor.add(0f, G, 0f, false);
        accelerometer.add(0f, G, 0f, true);
        gravitySensor.add(G, 0f, 0f, false);
        accelerometer.add(G, 0f, 0f, true);
        assertTrue(gravitySensor.x() > accelerometer.x());
    }
}
