package com.noillicedert.uroven;

/**
 * Необязательная поправка небольшого постоянного наклона корпуса или чехла.
 * Эталон, снятый на горизонтали, поворачивается к ближайшей стороне экрана:
 * вверх к +Z, вниз к -Z. Матрица поворота сохраняет длину и углы.
 */
final class TiltCalibration {
    static final float MAX_REFERENCE_TILT_DEG = 15f;
    private static final float MIN_REFERENCE_Z =
            (float) Math.cos(Math.toRadians(MAX_REFERENCE_TILT_DEG));

    private final float[] matrix = new float[9];
    private boolean active;

    TiltCalibration() {
        reset();
    }

    void reset() {
        setIdentity();
        active = false;
    }

    boolean isActive() {
        return active;
    }

    /** @return false, если телефон не лежит плашмя или показание ещё не получено. */
    boolean setReference(float gx, float gy, float gz) {
        float length = (float) Math.sqrt(gx * gx + gy * gy + gz * gz);
        if (length < 0.1f) {
            return false;
        }
        float rx = gx / length;
        float ry = gy / length;
        float rz = gz / length;
        float c = Math.abs(rz);
        if (c < MIN_REFERENCE_Z) {
            return false;
        }

        float s = rz >= 0f ? 1f : -1f;
        // Вектор поворота v = r × (0,0,s); угол задан cos = |rz|.
        float a = s * ry;
        float b = -s * rx;
        float denominator = 1f + c;
        float aa = a * a / denominator;
        float bb = b * b / denominator;
        float ab = a * b / denominator;

        // R = c*I + v*v^T/(1+c) + [v]× — минимальный поворот r к стороне экрана.
        matrix[0] = c + aa;
        matrix[1] = ab;
        matrix[2] = b;
        matrix[3] = ab;
        matrix[4] = c + bb;
        matrix[5] = -a;
        matrix[6] = -b;
        matrix[7] = a;
        matrix[8] = c;
        active = true;
        return true;
    }

    float x(float gx, float gy, float gz) {
        return matrix[0] * gx + matrix[1] * gy + matrix[2] * gz;
    }

    float y(float gx, float gy, float gz) {
        return matrix[3] * gx + matrix[4] * gy + matrix[5] * gz;
    }

    float z(float gx, float gy, float gz) {
        return matrix[6] * gx + matrix[7] * gy + matrix[8] * gz;
    }

    private void setIdentity() {
        matrix[0] = 1f;
        matrix[1] = 0f;
        matrix[2] = 0f;
        matrix[3] = 0f;
        matrix[4] = 1f;
        matrix[5] = 0f;
        matrix[6] = 0f;
        matrix[7] = 0f;
        matrix[8] = 1f;
    }
}
