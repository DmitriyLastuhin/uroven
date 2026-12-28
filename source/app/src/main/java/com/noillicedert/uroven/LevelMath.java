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
        HORIZONTAL_RAISE_LEFT,
        HORIZONTAL_RAISE_RIGHT,
        HORIZONTAL_RAISE_TOP_LEFT,
        HORIZONTAL_RAISE_TOP_RIGHT,
        HORIZONTAL_RAISE_BOTTOM_LEFT,
        HORIZONTAL_RAISE_BOTTOM_RIGHT,
        HORIZONTAL_STEEP,
        VERTICAL_INVERTED,
        VERTICAL_NOT_UPRIGHT,
        VERTICAL_TILT_TOWARD_SELF,
        VERTICAL_TILT_AWAY_FROM_SELF,
        SIDE_NOT_ON_EDGE,
        SIDE_RAISE_TOP,
        SIDE_RAISE_BOTTOM
    }

    public static final float ENTER_LEVEL_DEG = 0.20f;
    public static final float EXIT_LEVEL_DEG = 0.30f;
    public static final float DIRECTION_LIMIT_DEG = 60f;
    public static final int MIN_CLICK_INTERVAL_MS = 80;
    public static final int MAX_CLICK_INTERVAL_MS = 1200;
    public static final float CLICK_RANGE_DEG = 15f;
    /** Минимальная вертикальная составляющая оси X, чтобы считать положение боковым. */
    private static final float SIDE_MIN_AXIS_VERTICAL = 0.10f;
    /** Минимальная направленная вверх составляющая оси Y для вертикального положения. */
    private static final float VERTICAL_MIN_AXIS_UP = 0.10f;
    /** Вторая ось важна, если её вклад не меньше порога входа в ровное положение. */
    private static final float HORIZONTAL_MIN_COMPONENT =
            (float) Math.sin(Math.toRadians(ENTER_LEVEL_DEG));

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
            // Обе стороны телефона — равноправный нуль. Экран вниз позволяет
            // измерять по передней поверхности, если блок камер мешает спинке.
            float angle = (float) Math.toDegrees(Math.acos(clamp(Math.abs(uz))));
            if (angle > DIRECTION_LIMIT_DEG) {
                return new Reading(mode, angle, Hint.HORIZONTAL_STEEP);
            }
            // Вектор «вверх» показывает, какие края сейчас выше. Всегда
            // советуем поднять низкую сторону или самый низкий угол.
            float ax = Math.abs(ux);
            float ay = Math.abs(uy);
            boolean xImportant = ax >= HORIZONTAL_MIN_COMPONENT;
            boolean yImportant = ay >= HORIZONTAL_MIN_COMPONENT;
            // При перевороте экраном вниз через длинную ось стороны корпуса
            // слева и справа меняются местами для пользователя. Верх и низ
            // при этом остаются на своих местах.
            boolean rightHigh = uz > 0f ? ux > 0f : ux < 0f;
            Hint hint;
            if (xImportant && yImportant) {
                boolean topHigh = uy > 0f;
                if (topHigh) {
                    hint = rightHigh ? Hint.HORIZONTAL_RAISE_BOTTOM_LEFT
                            : Hint.HORIZONTAL_RAISE_BOTTOM_RIGHT;
                } else {
                    hint = rightHigh ? Hint.HORIZONTAL_RAISE_TOP_LEFT
                            : Hint.HORIZONTAL_RAISE_TOP_RIGHT;
                }
            } else if (yImportant || ay >= ax) {
                hint = uy > 0f ? Hint.HORIZONTAL_RAISE_BOTTOM : Hint.HORIZONTAL_RAISE_TOP;
            } else {
                hint = rightHigh ? Hint.HORIZONTAL_RAISE_LEFT : Hint.HORIZONTAL_RAISE_RIGHT;
            }
            return new Reading(mode, angle, hint);
        }

        if (mode == Mode.VERTICAL) {
            if (uy < -VERTICAL_MIN_AXIS_UP) {
                return new Reading(mode, 180f, Hint.VERTICAL_INVERTED);
            }
            if (uy < VERTICAL_MIN_AXIS_UP) {
                // Телефон лежит плашмя или почти лёг на бок: вертикально его не удержать.
                return new Reading(mode, 90f, Hint.VERTICAL_NOT_UPRIGHT);
            }
            // Наклон вбок поворачивает телефон вокруг нормали к экрану и не меняет
            // uz. Учитываем только наклон верха к себе или от себя.
            float angle = (float) Math.toDegrees(Math.asin(clamp(Math.abs(uz))));
            if (angle > DIRECTION_LIMIT_DEG) {
                return new Reading(mode, angle, Hint.VERTICAL_NOT_UPRIGHT);
            }
            // При uz < 0 верх телефона наклонён к пользователю.
            Hint hint = uz < 0f ? Hint.VERTICAL_TILT_AWAY_FROM_SELF
                    : Hint.VERTICAL_TILT_TOWARD_SELF;
            return new Reading(mode, angle, hint);
        }

        // «На боку»: измеряем наклон длинной боковой грани (оси Y) относительно
        // горизонтали. Наклон экрана к себе или от себя поворачивает телефон
        // вокруг этой грани, поэтому в угол не входит.
        float angle = (float) Math.toDegrees(Math.asin(clamp(Math.abs(uy))));
        if (Math.abs(ux) < SIDE_MIN_AXIS_VERTICAL) {
            // Телефон лежит плашмя или почти плашмя: боковой грани под ним нет.
            return new Reading(mode, 90f, Hint.SIDE_NOT_ON_EDGE);
        }
        if (angle > DIRECTION_LIMIT_DEG) {
            return new Reading(mode, angle, Hint.SIDE_NOT_ON_EDGE);
        }
        // Приподнимаем более низкий конец: тогда не нужно опускать тот,
        // который может опираться на опору.
        Hint hint = uy > 0f ? Hint.SIDE_RAISE_BOTTOM : Hint.SIDE_RAISE_TOP;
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
