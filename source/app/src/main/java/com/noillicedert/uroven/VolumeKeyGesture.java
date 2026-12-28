package com.noillicedert.uroven;

/**
 * Короткое нажатие клавиши громкости меняет громкость, удержание — просит
 * назвать текущий наклон. Логика без Android-зависимостей, чтобы проверять
 * границы удержания модульными тестами.
 */
final class VolumeKeyGesture {
    static final long HOLD_MS = 650L;
    static final int DIRECTION_UP = 1;
    static final int DIRECTION_DOWN = -1;

    enum Action { NONE, VOLUME_UP, VOLUME_DOWN, SPEAK }

    private boolean held;
    private boolean longFired;
    private int direction;
    private long downAt;

    void press(int direction, long nowMs) {
        if (held) {
            return;
        }
        this.direction = direction;
        downAt = nowMs;
        held = true;
        longFired = false;
    }

    /** Вызывается по таймеру после HOLD_MS. */
    Action fire(long nowMs) {
        if (!held || longFired || nowMs - downAt < HOLD_MS) {
            return Action.NONE;
        }
        longFired = true;
        return Action.SPEAK;
    }

    Action release() {
        if (!held) {
            return Action.NONE;
        }
        held = false;
        if (longFired) {
            return Action.NONE;
        }
        return direction == DIRECTION_UP ? Action.VOLUME_UP : Action.VOLUME_DOWN;
    }

    void cancel() {
        held = false;
        longFired = false;
        direction = 0;
    }
}
