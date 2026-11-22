package com.alphaStS.action;

import com.alphaStS.GameState;
import com.alphaStS.GameStateUtils;
import com.alphaStS.gameAction.GameActionCtx;
import com.alphaStS.random.RandomGenCtx;

import java.util.Objects;

public class TheDevilAction implements GameEnvironmentAction {
    private final int remaining;
    private final boolean upgraded;

    public TheDevilAction(int remaining, boolean upgraded) {
        this.remaining = remaining;
        this.upgraded = upgraded;
    }

    @Override public void doAction(GameState state) {
        if (remaining == 0 || state.isTerminal() != 0) {
            return;
        }
        int cardIdx = state.drawOneCardSpecial();
        if (cardIdx < 0) {
            return;
        }
        if (upgraded) {
            int upgradedIdx = state.properties.upgradeIdxes[cardIdx];
            if (upgradedIdx >= 0) {
                cardIdx = upgradedIdx;
            }
        }
        var action = state.properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][cardIdx];
        state.playCard(action, -1, true, null, false, true, -1, -1, -1);
        while (state.actionCtx == GameActionCtx.SELECT_ENEMY && state.isTerminal() == 0) {
            int enemyIdx = GameStateUtils.getRandomEnemyIdx(state, RandomGenCtx.RandomEnemyGeneral);
            state.playCard(action, enemyIdx, true, null, false, true, -1, -1, -1);
        }
        if (remaining > 1 && state.isTerminal() == 0) {
            state.addGameActionToStartOfDeque(new TheDevilAction(remaining - 1, upgraded));
        }
    }

    @Override public boolean equals(Object other) {
        return other instanceof TheDevilAction action && remaining == action.remaining && upgraded == action.upgraded;
    }

    @Override public int hashCode() {
        return Objects.hash(remaining, upgraded);
    }

    @Override public String toString() {
        return "TheDevilAction(" + remaining + ", " + upgraded + ")";
    }
}
