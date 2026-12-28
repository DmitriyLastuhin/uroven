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
                vibration.update(true, 1000L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 1499L));
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 1500L));
        assertTrue(vibration.isActive());
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 1600L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 5000L));
    }

    @Test
    public void deviationStopsVibrationImmediately() {
        LevelVibrationController vibration = new LevelVibrationController();
        vibration.update(true, 0L);
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 500L));
        assertEquals(LevelVibrationController.Action.STOP,
                vibration.update(false, 510L));
        assertFalse(vibration.isActive());
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(false, 520L));
    }

    @Test
    public void forcedStopWorksAndNextEntryStartsAgain() {
        LevelVibrationController vibration = new LevelVibrationController();
        assertEquals(LevelVibrationController.Action.NONE, vibration.stop());
        vibration.update(true, 0L);
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 500L));
        assertEquals(LevelVibrationController.Action.STOP, vibration.stop());
        assertFalse(vibration.isActive());
        assertEquals(LevelVibrationController.Action.NONE, vibration.stop());
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 1000L));
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 1500L));
        assertTrue(vibration.isActive());
    }

    @Test
    public void levelAgainAfterExitStartsFreshWithoutStaleState() {
        LevelVibrationController vibration = new LevelVibrationController();
        vibration.update(true, 0L);
        vibration.update(true, 500L);
        vibration.update(false, 520L);
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 600L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 1099L));
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 1100L));
    }

    @Test
    public void confirmedLevelWithHysteresisStillArmsAfterHold() {
        LevelVibrationController vibration = new LevelVibrationController();
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 300L));
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 500L));
        assertTrue(vibration.isActive());
    }

    @Test
    public void noisyLimitThatBreaksLevelConfirmationResetsHold() {
        LevelVibrationController vibration = new LevelVibrationController();
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(false, 400L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 410L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 800L));
        assertFalse(vibration.isActive());
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 910L));
    }

    @Test
    public void shortBurstsWhileAdjustingNeverStartVibration() {
        LevelVibrationController vibration = new LevelVibrationController();
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 200L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(false, 220L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 240L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 700L));
        assertFalse("непрерывная вибрация ещё не запускалась",
                vibration.isActive());
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 740L));
    }
}
