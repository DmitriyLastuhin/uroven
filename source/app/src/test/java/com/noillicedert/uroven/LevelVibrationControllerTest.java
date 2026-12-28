package com.noillicedert.uroven;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LevelVibrationControllerTest {
    @Test
    public void startsImmediatelyWhenLevelIsConfirmed() {
        LevelVibrationController vibration = new LevelVibrationController();
        assertEquals(LevelVibrationController.Action.NONE, vibration.update(false));
        assertEquals(LevelVibrationController.Action.START, vibration.update(true));
        assertTrue(vibration.isActive());
        assertEquals(LevelVibrationController.Action.NONE, vibration.update(true));
    }

    @Test
    public void deviationStopsVibrationImmediately() {
        LevelVibrationController vibration = new LevelVibrationController();
        vibration.update(true);
        assertEquals(LevelVibrationController.Action.STOP, vibration.update(false));
        assertFalse(vibration.isActive());
        assertEquals(LevelVibrationController.Action.NONE, vibration.update(false));
    }

    @Test
    public void forcedStopWorksAndNextEntryStartsAgain() {
        LevelVibrationController vibration = new LevelVibrationController();
        assertEquals(LevelVibrationController.Action.NONE, vibration.stop());
        vibration.update(true);
        assertEquals(LevelVibrationController.Action.STOP, vibration.stop());
        assertFalse(vibration.isActive());
        assertEquals(LevelVibrationController.Action.NONE, vibration.stop());
        assertEquals(LevelVibrationController.Action.START, vibration.update(true));
        assertTrue(vibration.isActive());
    }

    @Test
    public void levelAgainAfterExitStartsFreshWithoutStaleState() {
        LevelVibrationController vibration = new LevelVibrationController();
        vibration.update(true);
        vibration.update(false);
        assertEquals(LevelVibrationController.Action.START, vibration.update(true));
        assertTrue(vibration.isActive());
    }

    @Test
    public void startsOnEveryConfirmedLevelButNeverFromIdleFalse() {
        LevelVibrationController vibration = new LevelVibrationController();
        for (int i = 0; i < 5; i++) {
            assertEquals(LevelVibrationController.Action.NONE, vibration.update(false));
            assertEquals(LevelVibrationController.Action.START, vibration.update(true));
            assertEquals(LevelVibrationController.Action.NONE, vibration.update(true));
            assertEquals(LevelVibrationController.Action.STOP, vibration.update(false));
        }
    }
}
