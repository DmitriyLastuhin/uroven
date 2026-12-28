package com.noillicedert.uroven;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class TiltCalibrationTest {
    private static final float G = 9.81f;

    private static float rad(float degrees) {
        return (float) Math.toRadians(degrees);
    }

    @Test
    public void resetMeansNoCorrection() {
        TiltCalibration calibration = new TiltCalibration();
        assertFalse(calibration.isActive());
        assertEquals(2f, calibration.x(2f, 3f, 4f), 0.0001f);
        assertEquals(3f, calibration.y(2f, 3f, 4f), 0.0001f);
        assertEquals(4f, calibration.z(2f, 3f, 4f), 0.0001f);
    }

    @Test
    public void faceUpReferenceBecomesCanonicalHorizontal() {
        float tilt = rad(5f);
        float gx = 0f;
        float gy = (float) Math.sin(tilt) * G;
        float gz = (float) Math.cos(tilt) * G;
        TiltCalibration calibration = new TiltCalibration();
        assertTrue(calibration.setReference(gx, gy, gz));
        assertTrue(calibration.isActive());
        assertEquals(0f, calibration.x(gx, gy, gz), 0.001f);
        assertEquals(0f, calibration.y(gx, gy, gz), 0.001f);
        assertEquals(G, calibration.z(gx, gy, gz), 0.001f);
    }

    @Test
    public void faceDownReferenceBecomesCanonicalScreenDown() {
        float tilt = rad(4f);
        float gx = (float) Math.sin(tilt) * G;
        float gy = 0f;
        float gz = -(float) Math.cos(tilt) * G;
        TiltCalibration calibration = new TiltCalibration();
        assertTrue(calibration.setReference(gx, gy, gz));
        assertEquals(0f, calibration.x(gx, gy, gz), 0.001f);
        assertEquals(0f, calibration.y(gx, gy, gz), 0.001f);
        assertEquals(-G, calibration.z(gx, gy, gz), 0.001f);
    }

    @Test
    public void rotationKeepsLengthAndRelativeAngles() {
        float tilt = rad(8f);
        float refX = (float) Math.sin(tilt) * G;
        float refZ = (float) Math.cos(tilt) * G;
        TiltCalibration calibration = new TiltCalibration();
        assertTrue(calibration.setReference(refX, 0f, refZ));

        float gx = 1.2f;
        float gy = 4.3f;
        float gz = -7.5f;
        float x = calibration.x(gx, gy, gz);
        float y = calibration.y(gx, gy, gz);
        float z = calibration.z(gx, gy, gz);
        assertEquals((float) Math.sqrt(gx * gx + gy * gy + gz * gz),
                (float) Math.sqrt(x * x + y * y + z * z), 0.001f);
        float beforeDot = refX * gx + refZ * gz;
        float afterDot = G * z;
        assertEquals(beforeDot, afterDot, 0.01f);
        calibration.reset();
        assertFalse(calibration.isActive());
        assertEquals(gx, calibration.x(gx, gy, gz), 0.0001f);
    }

    @Test
    public void steepOrZeroReferenceIsRejectedWithoutDamagingExisting() {
        float tilt = rad(5f);
        float refY = (float) Math.sin(tilt) * G;
        float refZ = (float) Math.cos(tilt) * G;
        TiltCalibration calibration = new TiltCalibration();
        assertTrue(calibration.setReference(0f, refY, refZ));

        assertFalse(calibration.setReference(0f, 0f, 0f));
        assertFalse(calibration.setReference(0f, G, 0f));
        assertTrue(calibration.isActive());
        assertEquals(0f, calibration.y(0f, refY, refZ), 0.001f);
        assertEquals(G, calibration.z(0f, refY, refZ), 0.001f);
    }
}
