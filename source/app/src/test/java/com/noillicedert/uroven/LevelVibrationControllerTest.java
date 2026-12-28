package com.noillicedert.uroven;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LevelVibrationControllerTest {
    @Test
    public void startsOnlyAfterHalfSecondOfStableZero() {
        LevelVibrationController vibration = new LevelVibrationController();
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0.1f, 1000L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0.15f, 1499L));
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 0.15f, 1500L));
        assertTrue(vibration.isActive());
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0.1f, 1600L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0.1f, 5000L));
    }

    @Test
    public void deviationStopsVibrationImmediately() {
        LevelVibrationController vibration = new LevelVibrationController();
        vibration.update(true, 0.1f, 0L);
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 0.1f, 500L));
        assertEquals(LevelVibrationController.Action.STOP,
                vibration.update(false, 5f, 510L));
        assertFalse(vibration.isActive());
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(false, 5f, 520L));
    }

    @Test
    public void forcedStopWorksAndNextEntryStartsAgain() {
        LevelVibrationController vibration = new LevelVibrationController();
        assertEquals(LevelVibrationController.Action.NONE, vibration.stop());
        vibration.update(true, 0.1f, 0L);
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 0.1f, 500L));
        assertEquals(LevelVibrationController.Action.STOP, vibration.stop());
        assertFalse(vibration.isActive());
        assertEquals(LevelVibrationController.Action.NONE, vibration.stop());
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0.1f, 1000L));
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 0.1f, 1500L));
        assertTrue(vibration.isActive());
    }

    @Test
    public void levelAgainAfterExitStartsFreshWithoutStaleState() {
        LevelVibrationController vibration = new LevelVibrationController();
        vibration.update(true, 0.1f, 0L);
        vibration.update(true, 0.1f, 500L);
        vibration.update(false, 5f, 520L);
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0.1f, 600L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0.1f, 1099L));
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 0.1f, 1100L));
    }

    @Test
    public void stayingNearUpperHysteresisLimitDoesNotArmVibration() {
        LevelVibrationController vibration = new LevelVibrationController();
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0.25f, 0L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0.25f, 1000L));
        assertFalse(vibration.isActive());
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0.20f, 1100L));
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 0.20f, 1600L));
    }

    @Test
    public void shortBurstsWhileAdjustingNeverStartVibration() {
        LevelVibrationController vibration = new LevelVibrationController();
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0.1f, 0L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0.1f, 200L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(false, 0.31f, 220L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0.1f, 240L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0.1f, 700L));
        assertFalse("непрерывная вибрация ещё не запускалась",
                vibration.isActive());
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 0.1f, 740L));
    }
}
