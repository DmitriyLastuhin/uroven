package com.noillicedert.uroven;

/**
 * Вибрация включается только при входе в подтверждённый нуль и выключается
 * при первом же выходе из него или при принудительной остановке.
 */
final class LevelVibrationController {
    enum Action { NONE, START, STOP }

    private boolean active;

    Action update(boolean isLevel) {
        if (active == isLevel) {
            return Action.NONE;
        }
        active = isLevel;
        return isLevel ? Action.START : Action.STOP;
    }

    /** Пауза, смена режима, сброс, потеря показаний или уход с экрана. */
    Action stop() {
        if (!active) {
            return Action.NONE;
        }
        active = false;
        return Action.STOP;
    }

    boolean isActive() {
        return active;
    }
}
