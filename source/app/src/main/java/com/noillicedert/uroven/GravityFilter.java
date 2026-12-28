package com.noillicedert.uroven;

/**
 * Сглаживает вектор силы тяжести. Первый отсчёт после сброса принимается
 * целиком, чтобы экран не ждал сходимости фильтра после запуска или смены режима.
 * Мелкий шум успокаивается сильнее, а заметное изменение проходит быстрее.
 */
final class GravityFilter {
    /** TYPE_GRAVITY: маленькое изменение почти целиком считается шумом. */
    static final float GRAVITY_SMALL_ALPHA = 0.35f;
    /** TYPE_GRAVITY: заметный наклон пропускается быстро. */
    static final float GRAVITY_FAST_ALPHA = 0.80f;
    /** Границы изменения вектора в м/с²: около 0,18° и 0,47°. */
    static final float GRAVITY_SMALL_DELTA = 0.03f;
    static final float GRAVITY_FAST_DELTA = 0.08f;
    /** Сырой акселерометр содержит линейное ускорение, поэтому фильтр сильнее. */
    static final float ACCELEROMETER_SMALL_ALPHA = 0.20f;
    static final float ACCELEROMETER_FAST_ALPHA = 0.65f;
    /** Границы изменения вектора в м/с²: около 0,47° и 2,3°. */
    static final float ACCELEROMETER_SMALL_DELTA = 0.08f;
    static final float ACCELEROMETER_FAST_DELTA = 0.40f;

    private final float[] value = new float[3];
    private boolean initialized;

    void reset() {
        initialized = false;
    }

    void add(float x, float y, float z, boolean rawAccelerometer) {
        if (!initialized) {
            value[0] = x;
            value[1] = y;
            value[2] = z;
            initialized = true;
            return;
        }
        float dx = x - value[0];
        float dy = y - value[1];
        float dz = z - value[2];
        float alpha = alphaFor((float) Math.sqrt(dx * dx + dy * dy + dz * dz),
                rawAccelerometer);
        value[0] += dx * alpha;
        value[1] += dy * alpha;
        value[2] += dz * alpha;
    }

    /** Вес нового отсчёта растёт от почти неподвижного до заметного наклона. */
    static float alphaFor(float delta, boolean rawAccelerometer) {
        float smallAlpha = rawAccelerometer
                ? ACCELEROMETER_SMALL_ALPHA : GRAVITY_SMALL_ALPHA;
        float fastAlpha = rawAccelerometer
                ? ACCELEROMETER_FAST_ALPHA : GRAVITY_FAST_ALPHA;
        float smallDelta = rawAccelerometer
                ? ACCELEROMETER_SMALL_DELTA : GRAVITY_SMALL_DELTA;
        float fastDelta = rawAccelerometer
                ? ACCELEROMETER_FAST_DELTA : GRAVITY_FAST_DELTA;
        float fraction = (delta - smallDelta) / (fastDelta - smallDelta);
        fraction = Math.max(0f, Math.min(1f, fraction));
        return smallAlpha + (fastAlpha - smallAlpha) * fraction;
    }

    float x() {
        return value[0];
    }

    float y() {
        return value[1];
    }

    float z() {
        return value[2];
    }
}
