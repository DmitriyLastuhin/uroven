package com.noillicedert.uroven;

/**
 * Вибрация включается только при входе в подтверждённый нуль и выключается
 * при первом же выходе из него или при принудительной остановке. Перед
 * запуском нуль должен продержаться START_HOLD_MS, чтобы подстройка у границы
 * допуска не давала коротких серий вибрации.
 */
final class LevelVibrationController {
    static final long START_HOLD_MS = 500L;
    enum Action { NONE, START, STOP }

    private boolean active;
    private long stableSinceMs = -1L;

    Action update(boolean isLevel, float angleDeg, long nowMs) {
        if (active) {
            if (isLevel) {
                return Action.NONE;
            }
            active = false;
            stableSinceMs = -1L;
            return Action.STOP;
        }
        if (!isLevel || angleDeg > LevelMath.ENTER_LEVEL_DEG) {
            stableSinceMs = -1L;
            return Action.NONE;
        }
        if (stableSinceMs < 0L) {
            stableSinceMs = nowMs;
        }
        if (nowMs - stableSinceMs < START_HOLD_MS) {
            return Action.NONE;
        }
        active = true;
        return Action.START;
    }

    /** Пауза, смена режима, сброс, потеря показаний или уход с экрана. */
    Action stop() {
        boolean wasActive = active;
        active = false;
        stableSinceMs = -1L;
        return wasActive ? Action.STOP : Action.NONE;
    }

    boolean isActive() {
        return active;
    }
}
