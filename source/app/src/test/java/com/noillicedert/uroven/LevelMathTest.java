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
    public void horizontalFlatIsZero() {
        LevelMath.Reading reading = LevelMath.analyze(LevelMath.Mode.HORIZONTAL, 0f, 0f, G);
        assertTrue(reading.hasAngle());
        assertEquals(0f, reading.angleDeg, 0.001f);
    }

    @Test
    public void verticalUprightIsZero() {
        LevelMath.Reading reading = LevelMath.analyze(LevelMath.Mode.VERTICAL, 0f, G, 0f);
        assertTrue(reading.hasAngle());
        assertEquals(0f, reading.angleDeg, 0.001f);
    }

    @Test
    public void horizontalAngleAndDirectionsFollowUpVector() {
        float tilt = rad(5f);
        LevelMath.Reading topHigh = LevelMath.analyze(
                LevelMath.Mode.HORIZONTAL, 0f, (float) Math.sin(tilt) * G,
                (float) Math.cos(tilt) * G);
        assertEquals(5f, topHigh.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.HORIZONTAL_RAISE_BOTTOM, topHigh.hint);

        LevelMath.Reading bottomHigh = LevelMath.analyze(
                LevelMath.Mode.HORIZONTAL, 0f, -(float) Math.sin(tilt) * G,
                (float) Math.cos(tilt) * G);
        assertEquals(LevelMath.Hint.HORIZONTAL_RAISE_TOP, bottomHigh.hint);

        LevelMath.Reading buttonsHigh = LevelMath.analyze(
                LevelMath.Mode.HORIZONTAL, (float) Math.sin(tilt) * G, 0f,
                (float) Math.cos(tilt) * G);
        assertEquals(LevelMath.Hint.HORIZONTAL_RAISE_NO_BUTTONS, buttonsHigh.hint);

        LevelMath.Reading noButtonsHigh = LevelMath.analyze(
                LevelMath.Mode.HORIZONTAL, -(float) Math.sin(tilt) * G, 0f,
                (float) Math.cos(tilt) * G);
        assertEquals(LevelMath.Hint.HORIZONTAL_RAISE_BUTTONS, noButtonsHigh.hint);
    }

    @Test
    public void horizontalWrongSideOrSteepTilt() {
        LevelMath.Reading screenDown = LevelMath.analyze(
                LevelMath.Mode.HORIZONTAL, 0f, 0f, -G);
        assertEquals(180f, screenDown.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.HORIZONTAL_SCREEN_DOWN, screenDown.hint);

        float tilt = rad(75f);
        LevelMath.Reading steep = LevelMath.analyze(
                LevelMath.Mode.HORIZONTAL, (float) Math.sin(tilt) * G, 0f,
                (float) Math.cos(tilt) * G);
        assertEquals(75f, steep.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.HORIZONTAL_STEEP, steep.hint);
    }

    @Test
    public void verticalDirectionsUseGravityProjection() {
        float tilt = rad(5f);
        float s = (float) Math.sin(tilt) * G;
        float c = (float) Math.cos(tilt) * G;

        LevelMath.Reading tiltedRight = LevelMath.analyze(LevelMath.Mode.VERTICAL, -s, c, 0f);
        assertEquals(5f, tiltedRight.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.VERTICAL_TILT_AWAY_FROM_BUTTONS, tiltedRight.hint);

        LevelMath.Reading tiltedLeft = LevelMath.analyze(LevelMath.Mode.VERTICAL, s, c, 0f);
        assertEquals(LevelMath.Hint.VERTICAL_TILT_TOWARD_BUTTONS, tiltedLeft.hint);

        LevelMath.Reading tiltedToSelf = LevelMath.analyze(LevelMath.Mode.VERTICAL, 0f, c, -s);
        assertEquals(LevelMath.Hint.VERTICAL_TILT_AWAY_FROM_SELF, tiltedToSelf.hint);

        LevelMath.Reading tiltedAway = LevelMath.analyze(LevelMath.Mode.VERTICAL, 0f, c, s);
        assertEquals(LevelMath.Hint.VERTICAL_TILT_TOWARD_SELF, tiltedAway.hint);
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
    public void sideModeIsZeroOnEitherSideEdge() {
        LevelMath.Reading leftEdgeDown = LevelMath.analyze(LevelMath.Mode.SIDE, G, 0f, 0f);
        assertTrue(leftEdgeDown.hasAngle());
        assertEquals(0f, leftEdgeDown.angleDeg, 0.001f);

        LevelMath.Reading rightEdgeDown = LevelMath.analyze(LevelMath.Mode.SIDE, -G, 0f, 0f);
        assertTrue(rightEdgeDown.hasAngle());
        assertEquals(0f, rightEdgeDown.angleDeg, 0.001f);
    }

    @Test
    public void sideTiltGuidesTopOrRaisedSide() {
        float tilt = rad(5f);
        float s = (float) Math.sin(tilt) * G;
        float c = (float) Math.cos(tilt) * G;

        LevelMath.Reading topUp = LevelMath.analyze(LevelMath.Mode.SIDE, c, s, 0f);
        assertEquals(5f, topUp.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.SIDE_LOWER_TOP, topUp.hint);

        LevelMath.Reading topDown = LevelMath.analyze(LevelMath.Mode.SIDE, c, -s, 0f);
        assertEquals(5f, topDown.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.SIDE_RAISE_TOP, topDown.hint);

        LevelMath.Reading buttonsSideAway = LevelMath.analyze(
                LevelMath.Mode.SIDE, c, 0f, s);
        assertEquals(5f, buttonsSideAway.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.SIDE_TILT_BUTTONS_TOWARD_SELF, buttonsSideAway.hint);

        LevelMath.Reading buttonsSideToward = LevelMath.analyze(
                LevelMath.Mode.SIDE, c, 0f, -s);
        assertEquals(LevelMath.Hint.SIDE_TILT_BUTTONS_AWAY_FROM_SELF,
                buttonsSideToward.hint);

        LevelMath.Reading noButtonsSideAway = LevelMath.analyze(
                LevelMath.Mode.SIDE, -c, 0f, s);
        assertEquals(LevelMath.Hint.SIDE_TILT_NO_BUTTONS_TOWARD_SELF,
                noButtonsSideAway.hint);

        LevelMath.Reading noButtonsSideToward = LevelMath.analyze(
                LevelMath.Mode.SIDE, -c, 0f, -s);
        assertEquals(LevelMath.Hint.SIDE_TILT_NO_BUTTONS_AWAY_FROM_SELF,
                noButtonsSideToward.hint);
    }

    @Test
    public void sideModeRejectsUprightAndFlatPositions() {
        LevelMath.Reading upright = LevelMath.analyze(LevelMath.Mode.SIDE, 0f, G, 0f);
        assertEquals(90f, upright.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.SIDE_NOT_ON_EDGE, upright.hint);

        LevelMath.Reading flat = LevelMath.analyze(LevelMath.Mode.SIDE, 0f, 0f, G);
        assertEquals(90f, flat.angleDeg, 0.01f);
        assertEquals(LevelMath.Hint.SIDE_NOT_ON_EDGE, flat.hint);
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
