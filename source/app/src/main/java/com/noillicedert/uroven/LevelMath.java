package com.noillicedert.uroven;

/**
 * Расчёт наклона по вектору ускорения свободного падения (TYPE_GRAVITY или
 * сглаженный TYPE_ACCELEROMETER). Вектор направлен вверх в системе координат
 * экрана: X — вправо, Y — к верхнему краю (разговорный динамик), Z — из экрана.
 */
public final class LevelMath {
    public enum Mode { HORIZONTAL, VERTICAL, SIDE }

    public enum Hint {
        NO_SIGNAL,
        HORIZONTAL_RAISE_TOP,
        HORIZONTAL_RAISE_BOTTOM,
        HORIZONTAL_RAISE_BUTTONS,
        HORIZONTAL_RAISE_NO_BUTTONS,
        HORIZONTAL_SCREEN_DOWN,
        HORIZONTAL_STEEP,
        VERTICAL_INVERTED,
        VERTICAL_NOT_UPRIGHT,
        VERTICAL_TILT_TOWARD_BUTTONS,
        VERTICAL_TILT_AWAY_FROM_BUTTONS,
        VERTICAL_TILT_TOWARD_SELF,
        VERTICAL_TILT_AWAY_FROM_SELF,
        SIDE_NOT_ON_EDGE,
        SIDE_RAISE_TOP,
        SIDE_LOWER_TOP,
        SIDE_TILT_BUTTONS_TOWARD_SELF,
        SIDE_TILT_BUTTONS_AWAY_FROM_SELF,
        SIDE_TILT_NO_BUTTONS_TOWARD_SELF,
        SIDE_TILT_NO_BUTTONS_AWAY_FROM_SELF
    }

    public static final float ENTER_LEVEL_DEG = 0.20f;
    public static final float EXIT_LEVEL_DEG = 0.30f;
    public static final float DIRECTION_LIMIT_DEG = 60f;
    public static final int MIN_CLICK_INTERVAL_MS = 80;
    public static final int MAX_CLICK_INTERVAL_MS = 1200;
    public static final float CLICK_RANGE_DEG = 15f;

    public static final class Reading {
        public final Mode mode;
        public final float angleDeg;
        public final Hint hint;

        Reading(Mode mode, float angleDeg, Hint hint) {
            this.mode = mode;
            this.angleDeg = angleDeg;
            this.hint = hint;
        }

        public boolean hasAngle() {
            return !Float.isNaN(angleDeg);
        }
    }

    private LevelMath() {
    }

    public static Reading analyze(Mode mode, float gx, float gy, float gz) {
        float length = (float) Math.sqrt(gx * gx + gy * gy + gz * gz);
        if (length < 0.1f) {
            return new Reading(mode, Float.NaN, Hint.NO_SIGNAL);
        }
        float ux = gx / length;
        float uy = gy / length;
        float uz = gz / length;

        if (mode == Mode.HORIZONTAL) {
            float angle = (float) Math.toDegrees(Math.acos(clamp(uz)));
            if (uz < -0.02f) {
                return new Reading(mode, angle, Hint.HORIZONTAL_SCREEN_DOWN);
            }
            if (angle > DIRECTION_LIMIT_DEG) {
                return new Reading(mode, angle, Hint.HORIZONTAL_STEEP);
            }
            Hint hint;
            // Вектор «вверх» показывает, какой край сейчас выше.
            if (Math.abs(gy) >= Math.abs(gx)) {
                hint = gy > 0f ? Hint.HORIZONTAL_RAISE_BOTTOM : Hint.HORIZONTAL_RAISE_TOP;
            } else {
                hint = gx > 0f ? Hint.HORIZONTAL_RAISE_NO_BUTTONS : Hint.HORIZONTAL_RAISE_BUTTONS;
            }
            return new Reading(mode, angle, hint);
        }

        if (mode == Mode.VERTICAL) {
            float angle = (float) Math.toDegrees(Math.acos(clamp(uy)));
            if (angle > DIRECTION_LIMIT_DEG) {
                return new Reading(mode, angle,
                        uy < 0f ? Hint.VERTICAL_INVERTED : Hint.VERTICAL_NOT_UPRIGHT);
            }
            Hint hint;
            if (Math.abs(ux) >= Math.abs(uz)) {
                // Верх телефона наклонён в сторону кнопок при ux < 0.
                hint = gx < 0f ? Hint.VERTICAL_TILT_AWAY_FROM_BUTTONS
                        : Hint.VERTICAL_TILT_TOWARD_BUTTONS;
            } else {
                // При uz < 0 верх телефона наклонён к пользователю.
                hint = gz < 0f ? Hint.VERTICAL_TILT_AWAY_FROM_SELF
                        : Hint.VERTICAL_TILT_TOWARD_SELF;
            }
            return new Reading(mode, angle, hint);
        }

        // «На боку»: нуль — любая из двух длинных боковых граней внизу.
        // Ось X при этом направлена вверх или вниз, поэтому берём |ux|.
        float angle = (float) Math.toDegrees(Math.acos(clamp(Math.abs(ux))));
        if (angle > DIRECTION_LIMIT_DEG) {
            return new Reading(mode, angle, Hint.SIDE_NOT_ON_EDGE);
        }
        Hint hint;
        if (Math.abs(uy) >= Math.abs(uz)) {
            // Верх поднят над нулём — его нужно опустить, и наоборот.
            hint = uy > 0f ? Hint.SIDE_LOWER_TOP : Hint.SIDE_RAISE_TOP;
        } else if (ux > 0f) {
            // Левая грань внизу, значит сторона кнопок (правая) сверху.
            hint = gz < 0f ? Hint.SIDE_TILT_BUTTONS_AWAY_FROM_SELF
                    : Hint.SIDE_TILT_BUTTONS_TOWARD_SELF;
        } else {
            // Правая грань внизу, значит сторона без кнопок (левая) сверху.
            hint = gz < 0f ? Hint.SIDE_TILT_NO_BUTTONS_AWAY_FROM_SELF
                    : Hint.SIDE_TILT_NO_BUTTONS_TOWARD_SELF;
        }
        return new Reading(mode, angle, hint);
    }

    /**
     * Чем меньше угол, тем реже щелчки. При небольшом угле интервал максимален;
     * непрерывный тон включает отдельный детектор ровного положения.
     */
    public static int clickIntervalMs(float angleDeg) {
        if (Float.isNaN(angleDeg)) {
            return MAX_CLICK_INTERVAL_MS;
        }
        float clamped = Math.max(0f, Math.min(angleDeg, CLICK_RANGE_DEG));
        float closeness = 1f - clamped / CLICK_RANGE_DEG;
        float factor = closeness * closeness * closeness * closeness;
        return Math.round(MIN_CLICK_INTERVAL_MS
                + (MAX_CLICK_INTERVAL_MS - MIN_CLICK_INTERVAL_MS) * factor);
    }

    private static float clamp(float value) {
        return Math.max(-1f, Math.min(1f, value));
    }
}
