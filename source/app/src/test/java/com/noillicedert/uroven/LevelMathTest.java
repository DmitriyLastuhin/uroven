package com.noillicedert.uroven;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LevelMathTest {
    private static final float G = 9.81f;

    private static float rad(float degrees) {
        return (float) Math.toRadians(degrees);
    }

    @Test
    public void horizontalFlatIsZeroOnEitherFace() {
        for (float face : new float[]{1f, -1f}) {
            LevelMath.Reading reading = LevelMath.analyze(
                    LevelMath.Mode.HORIZONTAL, 0f, 0f, face * G);
            assertTrue(reading.hasAngle());
            assertEquals(0f, reading.angleDeg, 0.001f);
            assertFalse(reading.hint == LevelMath.Hint.HORIZONTAL_STEEP);
        }
    }

    @Test
    public void verticalUprightIsZero() {
        LevelMath.Reading reading = LevelMath.analyze(LevelMath.Mode.VERTICAL, 0f, G, 0f);
        assertTrue(reading.hasAngle());
        assertEquals(0f, reading.angleDeg, 0.001f);
    }

    @Test
    public void horizontalAngleAndDirectionsWorkForBothFaces() {
        float tilt = rad(5f);
        float s = (float) Math.sin(tilt) * G;
        float c = (float) Math.cos(tilt) * G;
        for (float face : new float[]{1f, -1f}) {
            LevelMath.Reading topHigh = LevelMath.analyze(
                    LevelMath.Mode.HORIZONTAL, 0f, s, face * c);
            assertEquals(5f, topHigh.angleDeg, 0.01f);
            assertEquals(LevelMath.Hint.HORIZONTAL_RAISE_BOTTOM, topHigh.hint);

            LevelMath.Reading bottomHigh = LevelMath.analyze(
                    LevelMath.Mode.HORIZONTAL, 0f, -s, face * c);
            assertEquals(5f, bottomHigh.angleDeg, 0.01f);
            assertEquals(LevelMath.Hint.HORIZONTAL_RAISE_TOP, bottomHigh.hint);

            LevelMath.Reading positiveX = LevelMath.analyze(
                    LevelMath.Mode.HORIZONTAL, s, 0f, face * c);
            assertEquals(5f, positiveX.angleDeg, 0.01f);
            assertEquals(face > 0f
                            ? LevelMath.Hint.HORIZONTAL_RAISE_LEFT
                            : LevelMath.Hint.HORIZONTAL_RAISE_RIGHT,
                    positiveX.hint);

            LevelMath.Reading negativeX = LevelMath.analyze(
                    LevelMath.Mode.HORIZONTAL, -s, 0f, face * c);
            assertEquals(5f, negativeX.angleDeg, 0.01f);
            assertEquals(face > 0f
                            ? LevelMath.Hint.HORIZONTAL_RAISE_RIGHT
                            : LevelMath.Hint.HORIZONTAL_RAISE_LEFT,
                    negativeX.hint);
        }
    }

    @Test
    public void horizontalBothAxesAdviseLowestCornerOnEitherFace() {
        float tilt = rad(10f);
        float horizontal = (float) Math.sin(tilt) * G / (float) Math.sqrt(2f);
        float c = (float) Math.cos(tilt) * G;
        for (float face : new float[]{1f, -1f}) {
            for (float topDirection : new float[]{1f, -1f}) {
                for (float gxDirection : new float[]{1f, -1f}) {
                    LevelMath.Reading reading = LevelMath.analyze(
                            LevelMath.Mode.HORIZONTAL,
                            gxDirection * horizontal, topDirection * horizontal, face * c);
                    assertEquals(10f, reading.angleDeg, 0.01f);
                    // На экране вниз положительное gx — это уже левая сторона
                    // для пользователя, поэтому лево и право зеркалятся.
                    boolean rightHigh = face > 0f ? gxDirection > 0f : gxDirection < 0f;
                    LevelMath.Hint expected;
                    if (topDirection > 0f) {
                        expected = rightHigh
                                ? LevelMath.Hint.HORIZONTAL_RAISE_BOTTOM_LEFT
                                : LevelMath.Hint.HORIZONTAL_RAISE_BOTTOM_RIGHT;
                    } else {
                        expected = rightHigh
                                ? LevelMath.Hint.HORIZONTAL_RAISE_TOP_LEFT
                                : LevelMath.Hint.HORIZONTAL_RAISE_TOP_RIGHT;
                    }
                    assertEquals(expected, reading.hint);
                }
            }
        }
    }

    @Test
    public void smallSecondaryHorizontalAxisDoesNotChangeSimpleHint() {
        float tilt = rad(5f);
        float s = (float) Math.sin(tilt) * G;
        float c = (float) Math.cos(tilt) * G;
        float tinyX = (float) Math.sin(rad(0.1f)) * G;
        for (float face : new float[]{1f, -1f}) {
            for (float tinyDirection : new float[]{1f, -1f}) {
                LevelMath.Reading reading = LevelMath.analyze(
                        LevelMath.Mode.HORIZONTAL, tinyDirection * tinyX, s, face * c);
                assertEquals(LevelMath.Hint.HORIZONTAL_RAISE_BOTTOM, reading.hint);
            }
        }
    }

    @Test
    public void horizontalSteepTiltIsRecognisedOnEitherFace() {
        float tilt = rad(75f);
        float s = (float) Math.sin(tilt) * G;
        float c = (float) Math.cos(tilt) * G;
        for (float face : new float[]{1f, -1f}) {
            LevelMath.Reading steep = LevelMath.analyze(
                    LevelMath.Mode.HORIZONTAL, s, 0f, face * c);
            assertEquals(75f, steep.angleDeg, 0.01f);
            assertEquals(LevelMath.Hint.HORIZONTAL_STEEP, steep.hint);

            LevelMath.Reading upright = LevelMath.analyze(
                    LevelMath.Mode.HORIZONTAL, 0f, G, 0f);
            assertEquals(90f, upright.angleDeg, 0.01f);
            assertEquals(LevelMath.Hint.HORIZONTAL_STEEP, upright.hint);
        }
    }

    @Test
    public void verticalModeMeasuresOnlyForwardAndBackwardTilt() {
        float tilt = rad(5f);
        float s = (float) Math.sin(tilt) * G;
        float c = (float) Math.cos(tilt) * G;

        LevelMath.Reading tiltedToSelf = LevelMath.analyze(LevelMath.Mode.VERTICAL, 0f, c, -s);
        assertEquals(5f, tiltedToSelf.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.VERTICAL_TILT_AWAY_FROM_SELF, tiltedToSelf.hint);

        LevelMath.Reading tiltedAway = LevelMath.analyze(LevelMath.Mode.VERTICAL, 0f, c, s);
        assertEquals(5f, tiltedAway.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.VERTICAL_TILT_TOWARD_SELF, tiltedAway.hint);
    }

    @Test
    public void verticalModeIgnoresSidewaysTilt() {
        for (float degrees : new float[]{5f, 30f, 60f, 80f}) {
            float tilt = rad(degrees);
            float c = (float) Math.cos(tilt) * G;
            float s = (float) Math.sin(tilt) * G;
            for (float direction : new float[]{1f, -1f}) {
                LevelMath.Reading reading = LevelMath.analyze(
                        LevelMath.Mode.VERTICAL, direction * s, c, 0f);
                assertEquals("наклон вбок не должен менять угол",
                        0f, reading.angleDeg, 0.001f);
                assertEquals(LevelMath.Hint.VERTICAL_TILT_TOWARD_SELF, reading.hint);
            }
        }
    }

    @Test
    public void verticalModeKeepsForwardBackAngleWhenAlsoTiltedSideways() {
        float forward = rad(20f);
        float sideways = rad(70f);
        float forwardSin = (float) Math.sin(forward);
        float forwardCos = (float) Math.cos(forward);
        float sidewaysSin = (float) Math.sin(sideways);
        float sidewaysCos = (float) Math.cos(sideways);

        for (float sideDirection : new float[]{1f, -1f}) {
            for (float forwardDirection : new float[]{1f, -1f}) {
                float gx = sideDirection * sidewaysSin * forwardCos * G;
                float gy = sidewaysCos * forwardCos * G;
                float gz = forwardDirection * forwardSin * G;
                LevelMath.Reading reading =
                        LevelMath.analyze(LevelMath.Mode.VERTICAL, gx, gy, gz);
                assertEquals("наклон вбок не входит в угол",
                        20f, reading.angleDeg, 0.01f);
                assertEquals(forwardDirection < 0f
                                ? LevelMath.Hint.VERTICAL_TILT_AWAY_FROM_SELF
                                : LevelMath.Hint.VERTICAL_TILT_TOWARD_SELF,
                        reading.hint);
            }
        }
    }

    @Test
    public void verticalWrongOrientationIsRecognised() {
        LevelMath.Reading inverted = LevelMath.analyze(LevelMath.Mode.VERTICAL, 0f, -G, 0f);
        assertEquals(180f, inverted.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.VERTICAL_INVERTED, inverted.hint);

        LevelMath.Reading flat = LevelMath.analyze(LevelMath.Mode.VERTICAL, 0f, 0f, G);
        assertEquals(90f, flat.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.VERTICAL_NOT_UPRIGHT, flat.hint);
    }

    @Test
    public void verticalModeRejectsFlatAndSteepPositions() {
        LevelMath.Reading flatScreenDown = LevelMath.analyze(LevelMath.Mode.VERTICAL, 0f, 0f, -G);
        assertEquals(90f, flatScreenDown.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.VERTICAL_NOT_UPRIGHT, flatScreenDown.hint);

        float almostSideways = rad(89f);
        LevelMath.Reading lyingOnSide = LevelMath.analyze(
                LevelMath.Mode.VERTICAL, (float) Math.sin(almostSideways) * G,
                (float) Math.cos(almostSideways) * G, 0f);
        assertEquals(90f, lyingOnSide.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.VERTICAL_NOT_UPRIGHT, lyingOnSide.hint);

        float steep = rad(75f);
        LevelMath.Reading tiltedAway = LevelMath.analyze(
                LevelMath.Mode.VERTICAL, 0f, (float) Math.cos(steep) * G,
                (float) Math.sin(steep) * G);
        assertEquals(75f, tiltedAway.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.VERTICAL_NOT_UPRIGHT, tiltedAway.hint);
    }

    @Test
    public void sideModeIsZeroOnEitherSideEdge() {
        LevelMath.Reading leftEdgeDown = LevelMath.analyze(LevelMath.Mode.SIDE, G, 0f, 0f);
        assertTrue(leftEdgeDown.hasAngle());
        assertEquals(0f, leftEdgeDown.angleDeg, 0.001f);

        LevelMath.Reading rightEdgeDown = LevelMath.analyze(LevelMath.Mode.SIDE, -G, 0f, 0f);
        assertTrue(rightEdgeDown.hasAngle());
        assertEquals(0f, rightEdgeDown.angleDeg, 0.001f);
    }

    @Test
    public void sideModeMeasuresOnlyTopUpOrDownOnEitherEdge() {
        float tilt = rad(5f);
        float s = (float) Math.sin(tilt) * G;
        float c = (float) Math.cos(tilt) * G;

        for (float edge : new float[]{1f, -1f}) {
            LevelMath.Reading topUp = LevelMath.analyze(LevelMath.Mode.SIDE, edge * c, s, 0f);
            assertEquals(5f, topUp.angleDeg, 0.01f);
            assertEquals(LevelMath.Hint.SIDE_RAISE_BOTTOM, topUp.hint);

            LevelMath.Reading topDown = LevelMath.analyze(LevelMath.Mode.SIDE, edge * c, -s, 0f);
            assertEquals(5f, topDown.angleDeg, 0.01f);
            assertEquals(LevelMath.Hint.SIDE_RAISE_TOP, topDown.hint);
        }
    }

    @Test
    public void sideModeIgnoresForwardAndBackwardTilt() {
        for (float degrees : new float[]{5f, 30f, 45f, 75f}) {
            float tilt = rad(degrees);
            float c = (float) Math.cos(tilt) * G;
            float s = (float) Math.sin(tilt) * G;
            for (float direction : new float[]{1f, -1f}) {
                LevelMath.Reading reading = LevelMath.analyze(
                        LevelMath.Mode.SIDE, c, 0f, direction * s);
                assertEquals("наклон к себе или от себя не должен менять угол",
                        0f, reading.angleDeg, 0.001f);
                assertEquals(LevelMath.Hint.SIDE_RAISE_TOP, reading.hint);
            }
        }
    }

    @Test
    public void sideModeKeepsSidewaysAngleWhenLeaningForwardOrBack() {
        float sideways = rad(20f);
        float lean = rad(55f);
        float sidewaysSin = (float) Math.sin(sideways);
        float sidewaysCos = (float) Math.cos(sideways);
        float leanSin = (float) Math.sin(lean);
        float leanCos = (float) Math.cos(lean);

        for (float edge : new float[]{1f, -1f}) {
            for (float leanDirection : new float[]{1f, -1f}) {
                for (float topDirection : new float[]{1f, -1f}) {
                    float gx = edge * sidewaysCos * leanCos * G;
                    float gy = topDirection * sidewaysSin * G;
                    float gz = leanDirection * sidewaysCos * leanSin * G;
                    LevelMath.Reading reading =
                            LevelMath.analyze(LevelMath.Mode.SIDE, gx, gy, gz);
                    assertEquals("наклон вокруг боковой грани не входит в угол",
                            20f, reading.angleDeg, 0.01f);
                    assertEquals(topDirection > 0f
                                    ? LevelMath.Hint.SIDE_RAISE_BOTTOM
                                    : LevelMath.Hint.SIDE_RAISE_TOP,
                            reading.hint);
                }
            }
        }
    }

    @Test
    public void sideModeRejectsUprightAndFlatPositions() {
        LevelMath.Reading upright = LevelMath.analyze(LevelMath.Mode.SIDE, 0f, G, 0f);
        assertEquals(90f, upright.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.SIDE_NOT_ON_EDGE, upright.hint);

        LevelMath.Reading flat = LevelMath.analyze(LevelMath.Mode.SIDE, 0f, 0f, G);
        assertEquals(90f, flat.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.SIDE_NOT_ON_EDGE, flat.hint);

        LevelMath.Reading flatScreenDown = LevelMath.analyze(LevelMath.Mode.SIDE, 0f, 0f, -G);
        assertEquals(90f, flatScreenDown.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.SIDE_NOT_ON_EDGE, flatScreenDown.hint);

        float steep = rad(70f);
        LevelMath.Reading sidewaysTooFar = LevelMath.analyze(
                LevelMath.Mode.SIDE, (float) Math.cos(steep) * G,
                (float) Math.sin(steep) * G, 0f);
        assertEquals(70f, sidewaysTooFar.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.SIDE_NOT_ON_EDGE, sidewaysTooFar.hint);
    }

    @Test
    public void zeroVectorGivesNoAngle() {
        LevelMath.Reading reading = LevelMath.analyze(LevelMath.Mode.HORIZONTAL, 0f, 0f, 0f);
        assertFalse(reading.hasAngle());
        assertEquals(LevelMath.Hint.NO_SIGNAL, reading.hint);
    }

    @Test
    public void clickIntervalSlowsTowardsLevel() {
        assertEquals(LevelMath.MAX_CLICK_INTERVAL_MS, LevelMath.clickIntervalMs(0f));
        assertEquals(LevelMath.MIN_CLICK_INTERVAL_MS, LevelMath.clickIntervalMs(15f));
        assertEquals(LevelMath.MIN_CLICK_INTERVAL_MS, LevelMath.clickIntervalMs(30f));
        assertEquals(LevelMath.MAX_CLICK_INTERVAL_MS, LevelMath.clickIntervalMs(Float.NaN));
        assertEquals(539, LevelMath.clickIntervalMs(3f));
        assertEquals(301, LevelMath.clickIntervalMs(5f));

        float[] angles = {0f, 0.5f, 1f, 2f, 3f, 5f, 10f, 15f, 30f};
        int previous = Integer.MAX_VALUE;
        for (float angle : angles) {
            int interval = LevelMath.clickIntervalMs(angle);
            assertTrue("interval must not grow with distance", interval <= previous);
            previous = interval;
        }
    }
}
