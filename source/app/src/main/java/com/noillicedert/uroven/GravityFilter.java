package com.noillicedert.uroven;

/**
 * Сглаживает вектор силы тяжести. Первый отсчёт после сброса принимается
 * целиком, чтобы экран не ждал сходимости фильтра после запуска или смены режима.
 */
final class GravityFilter {
    /** TYPE_GRAVITY уже сглажен системой: новый отсчёт весомее прежнего. */
    static final float GRAVITY_ALPHA = 0.60f;
    /** Сырой акселерометр содержит линейное ускорение, поэтому фильтр сильнее. */
    static final float ACCELEROMETER_ALPHA = 0.30f;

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
        float alpha = rawAccelerometer ? ACCELEROMETER_ALPHA : GRAVITY_ALPHA;
        value[0] += (x - value[0]) * alpha;
        value[1] += (y - value[1]) * alpha;
        value[2] += (z - value[2]) * alpha;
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
