package com.noillicedert.uroven;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LevelVibrationControllerTest {
    @Test
    public void startsOnlyAfterLongEnoughStableZero() {
        LevelVibrationController vibration = new LevelVibrationController();
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 1000L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 2199L));
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 2200L));
        assertTrue(vibration.isActive());
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 2300L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 6000L));
    }

    @Test
    public void deviationStopsVibrationImmediately() {
        LevelVibrationController vibration = new LevelVibrationController();
        vibration.update(true, 0L);
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 1200L));
        assertEquals(LevelVibrationController.Action.STOP,
                vibration.update(false, 1210L));
        assertFalse(vibration.isActive());
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(false, 1220L));
    }

    @Test
    public void forcedStopWorksAndNextEntryStartsAgain() {
        LevelVibrationController vibration = new LevelVibrationController();
        assertEquals(LevelVibrationController.Action.NONE, vibration.stop());
        vibration.update(true, 0L);
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 1200L));
        assertEquals(LevelVibrationController.Action.STOP, vibration.stop());
        assertFalse(vibration.isActive());
        assertEquals(LevelVibrationController.Action.NONE, vibration.stop());
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 2000L));
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 3200L));
        assertTrue(vibration.isActive());
    }

    @Test
    public void levelAgainAfterExitStartsFreshWithoutStaleState() {
        LevelVibrationController vibration = new LevelVibrationController();
        vibration.update(true, 0L);
        vibration.update(true, 1200L);
        vibration.update(false, 1220L);
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 1300L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 2499L));
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 2500L));
    }

    @Test
    public void confirmedLevelWithHysteresisStillArmsAfterHold() {
        LevelVibrationController vibration = new LevelVibrationController();
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 0L));
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 1199L));
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 1200L));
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
                vibration.update(true, 1600L));
        assertFalse(vibration.isActive());
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 1610L));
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
        assertEquals(LevelVibrationController.Action.NONE,
                vibration.update(true, 1400L));
        assertFalse("непрерывная вибрация ещё не запускалась",
                vibration.isActive());
        assertEquals(LevelVibrationController.Action.START,
                vibration.update(true, 1440L));
    }
}
