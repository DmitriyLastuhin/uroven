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
    public void largeGravityStepUsesFastResponse() {
        GravityFilter filter = new GravityFilter();
        filter.add(0f, G, 0f, false);

        filter.add(G, 0f, 0f, false);
        assertEquals(0.80f * G, filter.x(), 0.001f);
        assertEquals(0.20f * G, filter.y(), 0.001f);

        filter.add(G, 0f, 0f, false);
        assertEquals(0.96f * G, filter.x(), 0.001f);
        assertEquals(0.04f * G, filter.y(), 0.001f);
    }

    @Test
    public void tinyGravityNoiseIsSmoothedMoreThanBefore() {
        GravityFilter filter = new GravityFilter();
        filter.add(0f, G, 0f, false);
        filter.add(0.02f, G, 0f, false);

        assertEquals("шум 0,02 м/с² получает вес 0,35, а не 0,60",
                0.007f, filter.x(), 0.0001f);
        assertEquals(GravityFilter.GRAVITY_SMALL_ALPHA,
                GravityFilter.alphaFor(0.02f, false), 0.0001f);
    }

    @Test
    public void gravityWeightGrowsSmoothlyWithDelta() {
        assertEquals(0.35f, GravityFilter.alphaFor(0f, false), 0.0001f);
        assertEquals(0.35f, GravityFilter.alphaFor(0.03f, false), 0.0001f);
        assertEquals(0.575f, GravityFilter.alphaFor(0.055f, false), 0.0001f);
        assertEquals(0.80f, GravityFilter.alphaFor(0.08f, false), 0.0001f);
        assertEquals(0.80f, GravityFilter.alphaFor(1f, false), 0.0001f);
    }

    @Test
    public void largeAccelerometerStepAlsoRespondsFaster() {
        GravityFilter filter = new GravityFilter();
        filter.add(0f, G, 0f, true);
        filter.add(G, 0f, 0f, true);
        assertEquals(0.65f * G, filter.x(), 0.001f);

        filter.add(G, 0f, 0f, true);
        assertTrue("после двух отсчётов ещё меньше 90%",
                filter.x() / G < 0.90f);
        filter.add(G, 0f, 0f, true);
        assertEquals(0.9571f, filter.x() / G, 0.001f);
        assertTrue("трёх отсчётов достаточно для 90%",
                filter.x() / G >= 0.90f);
    }

    @Test
    public void accelerometerKeepsStrongerSmoothingAtSmallDelta() {
        assertEquals(0.20f, GravityFilter.alphaFor(0.04f, true), 0.0001f);
        assertEquals(0.65f, GravityFilter.alphaFor(0.40f, true), 0.0001f);
        GravityFilter filter = new GravityFilter();
        filter.add(0f, G, 0f, true);
        filter.add(0.04f, G, 0f, true);
        assertEquals(0.008f, filter.x(), 0.0001f);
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
