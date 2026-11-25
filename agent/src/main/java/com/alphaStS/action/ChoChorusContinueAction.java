package com.alphaStS.action;

import com.alphaStS.GameState;
import com.alphaStS.card.CardFool;

public class ChoChorusContinueAction implements GameEnvironmentAction {
    @Override public void doAction(GameState state) {
        int counterIdx = state.properties.choChorusCounterIdx;
        if (counterIdx < 0 || state.getCounterForRead()[counterIdx] == 0) return;
        for (int i = 0; i < state.handArrLen; i++) {
            int cardIdx = state.getHandArrForRead()[i];
            if (CardFool.isWahOrKi(state.properties.cardDict[cardIdx])) {
                state.addGameActionToEndOfDeque(new PlayCardAction(cardIdx, state, null));
                state.addGameActionToEndOfDeque(new ChoChorusContinueAction());
                return;
            }
        }
        state.getCounterForWrite()[counterIdx] = 0;
    }

    @Override public boolean equals(Object other) {
        return other instanceof ChoChorusContinueAction;
    }

    @Override public int hashCode() {
        return ChoChorusContinueAction.class.hashCode();
    }

    @Override public String toString() {
        return "ChoChorusContinueAction";
    }
}
