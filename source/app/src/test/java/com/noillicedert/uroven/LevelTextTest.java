package com.noillicedert.uroven;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class LevelTextTest {
    @Test
    public void numbersUseCommaAndDropTrailingZero() {
        assertEquals("3,4", LevelText.number(3.44f));
        assertEquals("12", LevelText.number(12f));
        assertEquals("0,2", LevelText.number(0.24f));
        assertEquals("—", LevelText.number(Float.NaN));
    }

    @Test
    public void degreesUseRussianPlurals() {
        assertEquals("градус", LevelText.wordForDegrees("1"));
        assertEquals("градуса", LevelText.wordForDegrees("2"));
        assertEquals("градусов", LevelText.wordForDegrees("5"));
        assertEquals("градусов", LevelText.wordForDegrees("11"));
        assertEquals("градусов", LevelText.wordForDegrees("14"));
        assertEquals("градусов", LevelText.wordForDegrees("20"));
        assertEquals("градус", LevelText.wordForDegrees("21"));
        assertEquals("градуса", LevelText.wordForDegrees("24"));
        assertEquals("градусов", LevelText.wordForDegrees("25"));
        assertEquals("градуса", LevelText.wordForDegrees("3,4"));
        assertEquals("градуса", LevelText.wordForDegrees("0,5"));
    }

    @Test
    public void readoutShowsAngleWithDegreeSign() {
        assertEquals("Наклон: 5°", LevelText.readout(5f));
        assertEquals("Наклон: 3,4°", LevelText.readout(3.44f));
    }

    @Test
    public void horizontalTiltGivesAngleAndAction() {
        float tilt = (float) Math.toRadians(5f);
        float s = (float) Math.sin(tilt) * 9.81f;
        float c = (float) Math.cos(tilt) * 9.81f;
        for (float face : new float[]{1f, -1f}) {
            LevelMath.Reading reading = LevelMath.analyze(
                    LevelMath.Mode.HORIZONTAL, 0f, s, face * c);
            String message = LevelText.spoken(reading, false);
            assertEquals("Отклонение от горизонтали: 5 градусов. "
                    + "Поднимите сторону разъёма зарядки.", message);
            assertEquals("Поднимите сторону разъёма зарядки.",
                    LevelText.hint(reading, false));
        }
    }

    @Test
    public void levelMessageSaysRovnoFirst() {
        for (float face : new float[]{1f, -1f}) {
            LevelMath.Reading reading = LevelMath.analyze(
                    LevelMath.Mode.HORIZONTAL, 0f, 0f, face * 9.81f);
            assertEquals("Ровно. Отклонение от горизонтали: 0 градусов.",
                    LevelText.spoken(reading, true));
            assertEquals("Ровно", LevelText.hint(reading, true));
        }
    }

    @Test
    public void verticalMessageUsesForwardBackDeviation() {
        float tilt = (float) Math.toRadians(3f);
        float s = (float) Math.sin(tilt) * 9.81f;
        float c = (float) Math.cos(tilt) * 9.81f;
        LevelMath.Reading reading = LevelMath.analyze(LevelMath.Mode.VERTICAL, 0f, c, -s);
        String message = LevelText.spoken(reading, false);
        assertTrue(message.startsWith("Отклонение от вертикали: 3 градуса."));
        assertTrue(message.endsWith("Наклоните верх телефона от себя."));
    }

    @Test
    public void verticalSidewaysTiltDoesNotAddAngleOrButtonHint() {
        float tilt = (float) Math.toRadians(30f);
        float s = (float) Math.sin(tilt) * 9.81f;
        float c = (float) Math.cos(tilt) * 9.81f;
        LevelMath.Reading reading = LevelMath.analyze(LevelMath.Mode.VERTICAL, s, c, 0f);
        assertEquals(0f, reading.angleDeg, 0.001f);
        assertEquals("Отклонение от вертикали: 0 градусов. "
                        + "Наклоните верх телефона к себе.",
                LevelText.spoken(reading, false));
    }

    @Test
    public void sideMessageUsesSideDeviationAndHint() {
        float tilt = (float) Math.toRadians(5f);
        float s = (float) Math.sin(tilt) * 9.81f;
        float c = (float) Math.cos(tilt) * 9.81f;
        LevelMath.Reading reading = LevelMath.analyze(LevelMath.Mode.SIDE, c, s, 0f);
        assertEquals("Отклонение от положения на боку: 5 градусов. Поднимите низ телефона.",
                LevelText.spoken(reading, false));
        assertEquals("Поднимите низ телефона.", LevelText.hint(reading, false));

        LevelMath.Reading bottomHigh = LevelMath.analyze(LevelMath.Mode.SIDE, c, -s, 0f);
        assertEquals("Поднимите верх телефона.", LevelText.hint(bottomHigh, false));
    }

    @Test
    public void horizontalTextUsesScreenSidesAndLowestCorner() {
        float tilt = (float) Math.toRadians(10f);
        float half = (float) Math.sin(tilt) * 9.81f / (float) Math.sqrt(2f);
        float c = (float) Math.cos(tilt) * 9.81f;
        for (float face : new float[]{1f, -1f}) {
            LevelMath.Reading rightHigh = LevelMath.analyze(
                    LevelMath.Mode.HORIZONTAL, Math.abs(half) * 1.4f, 0f, face * c);
            assertEquals(face > 0f ? "Поднимите левую сторону." : "Поднимите правую сторону.",
                    LevelText.hint(rightHigh, false));

            LevelMath.Reading leftHigh = LevelMath.analyze(
                    LevelMath.Mode.HORIZONTAL, -Math.abs(half) * 1.4f, 0f, face * c);
            assertEquals(face > 0f ? "Поднимите правую сторону." : "Поднимите левую сторону.",
                    LevelText.hint(leftHigh, false));

            assertEquals(face > 0f ? "Поднимите нижний левый угол."
                            : "Поднимите нижний правый угол.", LevelText.hint(
                    LevelMath.analyze(LevelMath.Mode.HORIZONTAL, half, half, face * c), false));
            assertEquals(face > 0f ? "Поднимите нижний правый угол."
                            : "Поднимите нижний левый угол.", LevelText.hint(
                    LevelMath.analyze(LevelMath.Mode.HORIZONTAL, -half, half, face * c), false));
            assertEquals(face > 0f ? "Поднимите верхний левый угол."
                            : "Поднимите верхний правый угол.", LevelText.hint(
                    LevelMath.analyze(LevelMath.Mode.HORIZONTAL, half, -half, face * c), false));
            assertEquals(face > 0f ? "Поднимите верхний правый угол."
                            : "Поднимите верхний левый угол.", LevelText.hint(
                    LevelMath.analyze(LevelMath.Mode.HORIZONTAL, -half, -half, face * c), false));
        }
    }

    @Test
    public void sideLevelMessageAndWrongOrientation() {
        LevelMath.Reading level = LevelMath.analyze(LevelMath.Mode.SIDE, 9.81f, 0f, 0f);
        assertEquals("Ровно. Отклонение от положения на боку: 0 градусов.",
                LevelText.spoken(level, true));
        assertEquals("Ровно", LevelText.hint(level, true));

        LevelMath.Reading upright = LevelMath.analyze(LevelMath.Mode.SIDE, 0f, 9.81f, 0f);
        assertEquals("Отклонение от положения на боку: 90 градусов. "
                        + "Поставьте телефон на левую или правую боковую грань экраном к себе.",
                LevelText.spoken(upright, false));
    }

    @Test
    public void wrongOrientationMessagesAreSpecific() {
        LevelMath.Reading inverted = LevelMath.analyze(LevelMath.Mode.VERTICAL, 0f, -9.81f, 0f);
        assertEquals("Телефон перевёрнут. Держите его разговорным динамиком вверх.",
                LevelText.spoken(inverted, false));

        LevelMath.Reading steep = LevelMath.analyze(
                LevelMath.Mode.HORIZONTAL, 0f, 9.81f, 0f);
        assertEquals("Отклонение от горизонтали: 90 градусов. "
                        + "Положите телефон плашмя экраном вверх или вниз.",
                LevelText.spoken(steep, false));
    }

    @Test
    public void missingReadingHasSpokenExplanation() {
        assertEquals("Показания датчика ещё не получены.", LevelText.spoken(null, false));
        assertEquals("Ожидаю показания датчика.", LevelText.hint(null, false));
    }
}
