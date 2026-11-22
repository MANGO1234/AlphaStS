package com.alphaStS.action;

import com.alphaStS.GameState;
import com.alphaStS.GameStateUtils;
import com.alphaStS.gameAction.GameActionCtx;
import com.alphaStS.random.RandomGenCtx;

public class TheFoolAction implements GameEnvironmentAction {
    private final int remaining;

    public TheFoolAction(int remaining) {
        this.remaining = remaining;
    }

    @Override public void doAction(GameState state) {
        if (remaining == 0 || state.handArrLen == 0 || state.isTerminal() != 0) {
            return;
        }
        int handPos = GameStateUtils.getRandomCardInHand(state, null);
        int cardIdx = state.getHandArrForRead()[handPos];
        state.removeCardFromHandByPosition(handPos);
        var action = state.properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][cardIdx];
        state.playCard(action, -1, true, null, false, true, -1, -1, -1);
        while (state.actionCtx == GameActionCtx.SELECT_ENEMY && state.isTerminal() == 0) {
            int enemyIdx = GameStateUtils.getRandomEnemyIdx(state, RandomGenCtx.RandomEnemyGeneral);
            state.playCard(action, enemyIdx, true, null, false, true, -1, -1, -1);
        }
        if (remaining > 1 && state.isTerminal() == 0) {
            state.addGameActionToStartOfDeque(new TheFoolAction(remaining - 1));
        }
    }

    @Override public boolean equals(Object other) {
        return other instanceof TheFoolAction action && remaining == action.remaining;
    }

    @Override public int hashCode() {
        return remaining;
    }

    @Override public String toString() {
        return "TheFoolAction(" + remaining + ")";
    }
}
