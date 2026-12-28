package com.noillicedert.uroven;

/**
 * Не даёт голосовой подсказке направления звучать на каждом отсчёте датчика.
 * Сначала направление должно продержаться STABLE_MS, затем выдерживается
 * минимальный интервал между разными объявлениями.
 */
final class DirectionCue {
    static final long STABLE_MS = 350L;
    static final long MIN_INTERVAL_MS = 900L;
    private static final long NEVER = Long.MIN_VALUE;

    private LevelMath.Hint candidate;
    private long candidateSince;
    private LevelMath.Hint lastAnnounced;
    private long lastAnnouncedAt = NEVER;

    void reset() {
        candidate = null;
        lastAnnounced = null;
        lastAnnouncedAt = NEVER;
    }

    /**
     * @return направление, которое пора объявить, или null.
     * @param isLevel текущее положение уже подтверждено ровным
     */
    LevelMath.Hint update(LevelMath.Hint hint, boolean isLevel, long nowMs) {
        if (isLevel || !isDirectionHint(hint)) {
            candidate = null;
            lastAnnounced = null;
            lastAnnouncedAt = NEVER;
            return null;
        }
        if (hint != candidate) {
            candidate = hint;
            candidateSince = nowMs;
            return null;
        }
        if (nowMs - candidateSince < STABLE_MS || hint == lastAnnounced) {
            return null;
        }
        if (lastAnnounced != null && nowMs - lastAnnouncedAt < MIN_INTERVAL_MS) {
            return null;
        }
        lastAnnounced = hint;
        lastAnnouncedAt = nowMs;
        return hint;
    }

    static boolean isDirectionHint(LevelMath.Hint hint) {
        if (hint == null) {
            return false;
        }
        switch (hint) {
            case HORIZONTAL_RAISE_TOP:
            case HORIZONTAL_RAISE_BOTTOM:
            case HORIZONTAL_RAISE_LEFT:
            case HORIZONTAL_RAISE_RIGHT:
            case HORIZONTAL_RAISE_TOP_LEFT:
            case HORIZONTAL_RAISE_TOP_RIGHT:
            case HORIZONTAL_RAISE_BOTTOM_LEFT:
            case HORIZONTAL_RAISE_BOTTOM_RIGHT:
            case VERTICAL_TILT_TOWARD_SELF:
            case VERTICAL_TILT_AWAY_FROM_SELF:
            case SIDE_RAISE_TOP:
            case SIDE_RAISE_BOTTOM:
                return true;
            default:
                return false;
        }
    }
}
