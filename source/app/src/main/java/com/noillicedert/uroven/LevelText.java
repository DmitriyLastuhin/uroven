package com.noillicedert.uroven;

import java.util.Locale;

/** Видимые и произносимые формулировки результатов измерения. */
public final class LevelText {
    public static final String LEVEL = "Ровно";

    private LevelText() {
    }

    /** Число с запятой и не более чем одним знаком после неё: 3,4 или 12. */
    public static String number(float angleDeg) {
        if (Float.isNaN(angleDeg)) {
            return "—";
        }
        double rounded = Math.round(angleDeg * 10.0) / 10.0;
        String text = String.format(Locale.US, "%.1f", rounded);
        if (text.endsWith(".0")) {
            text = text.substring(0, text.length() - 2);
        }
        return text.replace('.', ',');
    }

    public static String wordForDegrees(String formattedNumber) {
        if (formattedNumber.indexOf(',') >= 0) {
            return "градуса";
        }
        try {
            int value = Integer.parseInt(formattedNumber);
            int mod100 = value % 100;
            int mod10 = value % 10;
            if (mod100 >= 11 && mod100 <= 14) {
                return "градусов";
            }
            if (mod10 == 1) {
                return "градус";
            }
            if (mod10 >= 2 && mod10 <= 4) {
                return "градуса";
            }
            return "градусов";
        } catch (NumberFormatException e) {
            return "градусов";
        }
    }

    public static String degrees(float angleDeg) {
        String number = number(angleDeg);
        return number + " " + wordForDegrees(number);
    }

    public static String readout(float angleDeg) {
        return "Наклон: " + number(angleDeg) + "°";
    }

    /** Короткая подсказка, которая всё время видна под показанием угла. */
    public static String hint(LevelMath.Reading reading, boolean isLevel) {
        if (reading == null || !reading.hasAngle()) {
            return "Ожидаю показания датчика.";
        }
        if (isLevel) {
            return LEVEL;
        }
        switch (reading.hint) {
            case HORIZONTAL_RAISE_TOP:
                return "Поднимите сторону разговорного динамика.";
            case HORIZONTAL_RAISE_BOTTOM:
                return "Поднимите сторону разъёма зарядки.";
            case HORIZONTAL_RAISE_BUTTONS:
                return "Поднимите сторону кнопок.";
            case HORIZONTAL_RAISE_NO_BUTTONS:
                return "Поднимите сторону без кнопок.";
            case HORIZONTAL_SCREEN_DOWN:
                return "Экран смотрит вниз. Переверните телефон экраном вверх.";
            case HORIZONTAL_STEEP:
                return "Сильный наклон. Положите телефон плашмя экраном вверх.";
            case VERTICAL_INVERTED:
                return "Телефон перевёрнут. Держите его разговорным динамиком вверх.";
            case VERTICAL_NOT_UPRIGHT:
                return "Поднимите телефон вертикально, динамиком вверх.";
            case VERTICAL_TILT_TOWARD_BUTTONS:
                return "Наклоните верх телефона в сторону кнопок.";
            case VERTICAL_TILT_AWAY_FROM_BUTTONS:
                return "Наклоните верх телефона в сторону без кнопок.";
            case VERTICAL_TILT_TOWARD_SELF:
                return "Наклоните верх телефона к себе.";
            case VERTICAL_TILT_AWAY_FROM_SELF:
                return "Наклоните верх телефона от себя.";
            case SIDE_NOT_ON_EDGE:
                return "Поставьте телефон на левую или правую боковую грань экраном к себе.";
            case SIDE_RAISE_TOP:
                return "Поднимите верх телефона.";
            case SIDE_LOWER_TOP:
                return "Опустите верх телефона.";
            case SIDE_TILT_BUTTONS_TOWARD_SELF:
                return "Наклоните сторону кнопок к себе.";
            case SIDE_TILT_BUTTONS_AWAY_FROM_SELF:
                return "Наклоните сторону кнопок от себя.";
            case SIDE_TILT_NO_BUTTONS_TOWARD_SELF:
                return "Наклоните сторону без кнопок к себе.";
            case SIDE_TILT_NO_BUTTONS_AWAY_FROM_SELF:
                return "Наклоните сторону без кнопок от себя.";
            default:
                return "Ожидаю показания датчика.";
        }
    }

    /** Полное сообщение для кнопки «Назвать наклон» и объявления TalkBack. */
    public static String spoken(LevelMath.Reading reading, boolean isLevel) {
        if (reading == null || !reading.hasAngle()) {
            return "Показания датчика ещё не получены.";
        }
        String deviation;
        if (reading.mode == LevelMath.Mode.HORIZONTAL) {
            deviation = "Отклонение от горизонтали: ";
        } else if (reading.mode == LevelMath.Mode.VERTICAL) {
            deviation = "Отклонение от вертикали: ";
        } else {
            deviation = "Отклонение от положения на боку: ";
        }
        if (isLevel) {
            return LEVEL + ". " + deviation + degrees(reading.angleDeg) + ".";
        }
        switch (reading.hint) {
            case HORIZONTAL_RAISE_TOP:
            case HORIZONTAL_RAISE_BOTTOM:
            case HORIZONTAL_RAISE_BUTTONS:
            case HORIZONTAL_RAISE_NO_BUTTONS:
            case VERTICAL_TILT_TOWARD_BUTTONS:
            case VERTICAL_TILT_AWAY_FROM_BUTTONS:
            case VERTICAL_TILT_TOWARD_SELF:
            case VERTICAL_TILT_AWAY_FROM_SELF:
            case SIDE_RAISE_TOP:
            case SIDE_LOWER_TOP:
            case SIDE_TILT_BUTTONS_TOWARD_SELF:
            case SIDE_TILT_BUTTONS_AWAY_FROM_SELF:
            case SIDE_TILT_NO_BUTTONS_TOWARD_SELF:
            case SIDE_TILT_NO_BUTTONS_AWAY_FROM_SELF:
                return deviation + degrees(reading.angleDeg) + ". " + hint(reading, false);
            case HORIZONTAL_SCREEN_DOWN:
                return "Экран смотрит вниз. Переверните телефон экраном вверх.";
            case HORIZONTAL_STEEP:
                return deviation + degrees(reading.angleDeg)
                        + ". Положите телефон плашмя экраном вверх.";
            case VERTICAL_INVERTED:
                return "Телефон перевёрнут. Держите его разговорным динамиком вверх.";
            case VERTICAL_NOT_UPRIGHT:
                return deviation + degrees(reading.angleDeg)
                        + ". Поднимите телефон вертикально, динамиком вверх.";
            case SIDE_NOT_ON_EDGE:
                return deviation + degrees(reading.angleDeg) + ". "
                        + hint(reading, false);
            default:
                return "Показания датчика ещё не получены.";
        }
    }
}
