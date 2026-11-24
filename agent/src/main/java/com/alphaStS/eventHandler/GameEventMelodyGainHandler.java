package com.alphaStS.eventHandler;

import com.alphaStS.GameState;
import com.alphaStS.PlayerBuff;

public abstract class GameEventMelodyGainHandler implements Comparable<GameEventMelodyGainHandler> {
    private final int priority;

    protected GameEventMelodyGainHandler(int priority) {
        this.priority = priority;
    }

    protected GameEventMelodyGainHandler() {
        this(0);
    }

    public abstract void handle(GameState state, PlayerBuff melody);

    @Override public int compareTo(GameEventMelodyGainHandler other) {
        return Integer.compare(priority, other.priority);
    }
}
