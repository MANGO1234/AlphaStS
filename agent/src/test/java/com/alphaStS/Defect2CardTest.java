package com.alphaStS;

import com.alphaStS.card.Card;
import com.alphaStS.card.CardDefect2;
import com.alphaStS.card.CardOther;
import com.alphaStS.enemy.EnemyExordium;
import com.alphaStS.enums.CharacterEnum;
import com.alphaStS.player.Player;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class Defect2CardTest {
    @Test
    public void rocketPunchCostDropsOnePerStatusUntilPlayed() {
        var state = stateWith(new CardDefect2.RocketPunch(), new CardOther.Dazed());
        int rocketPunchIdx = state.properties.findCardIndex(new CardDefect2.RocketPunch());
        int dazedIdx = state.properties.findCardIndex(new CardOther.Dazed());

        state.addCardToHand(rocketPunchIdx);
        assertEquals(2, state.properties.cardDict[state.getHandArrForRead()[0]].energyCost);

        state.createCard(dazedIdx);
        assertEquals(1, state.properties.cardDict[state.getHandArrForRead()[0]].energyCost);

        state.createCard(dazedIdx);
        assertEquals(0, state.properties.cardDict[state.getHandArrForRead()[0]].energyCost);

        state.createCard(dazedIdx);
        assertEquals(0, state.properties.cardDict[state.getHandArrForRead()[0]].energyCost);
    }

    @Test
    public void hyperbeamRestoresTemporaryFocusLossAtEndOfTurn() {
        var state = stateWith(new CardDefect2.Hyperbeam());
        int hyperbeamIdx = state.properties.findCardIndex(new CardDefect2.Hyperbeam());
        state.gainFocus(5);

        state.properties.cardDict[hyperbeamIdx].play(state, 0, 0, 0);
        state.properties.cardDict[hyperbeamIdx].play(state, 0, 0, 0);
        assertEquals(-1, state.getFocus());

        for (var handler : state.properties.endOfTurnHandlers) {
            handler.handle(state);
        }
        assertEquals(5, state.getFocus());
    }

    private static GameState stateWith(Card... cards) {
        var builder = new GameStateBuilder();
        builder.setCharacter(CharacterEnum.DEFECT2);
        builder.setPlayer(new Player(60, 60));
        for (Card card : cards) {
            builder.addCard(card, 1);
        }
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100));
        return new GameState(builder);
    }
}
