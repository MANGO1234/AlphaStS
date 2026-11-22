package com.alphaStS;

import com.alphaStS.card.Card;
import com.alphaStS.card.CardColorless2;
import com.alphaStS.card.CardManager;
import com.alphaStS.enemy.EnemyExordium;
import com.alphaStS.player.Player;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CardColorless2GoldTest {
    private GameState stateWithGold(int gold, Card card) {
        var builder = new GameStateBuilder();
        builder.setPlayer(new Player(60, 60));
        if (gold >= 0) {
            builder.setStartOfCombatGold(gold);
        }
        builder.addCard(card, 1);
        builder.addCard(new Card.Strike(), 9);
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100));
        var state = new GameState(builder);
        for (var handler : state.properties.startOfBattleHandlers) {
            handler.handle(state);
        }
        return state;
    }

    @Test public void myShiniesTracksGoldWithoutCombatReward() {
        var card = new CardColorless2.MyShinies();
        var state = stateWithGold(100, card);
        assertTrue(card.entityProperty.possibleCombatRewards.isEmpty());
        assertEquals(-1, state.properties.goldRewardVExtraIdx);
        card.play(state, 0, 0, 0);
        assertEquals(95, state.getEnemiesForRead().get(0).getHealth());
    }

    @Test public void generatedMyShiniesCanStartWithoutGoldConfiguration() {
        var card = new CardColorless2.MyShiniesP();
        var state = stateWithGold(-1, card);
        assertTrue(CardManager.getColorless2Cards(CardManager.ColorlessCard2Pool.CARD_GENERATION)
                .contains(new CardColorless2.MyShinies()));
        assertEquals(0, state.getCounterForRead()[state.properties.currentGoldCounterIdx]);
        card.play(state, 0, 0, 0);
        assertEquals(100, state.getEnemiesForRead().get(0).getHealth());

        state = stateWithGold(100, card);
        card.play(state, 0, 0, 0);
        assertEquals(90, state.getEnemiesForRead().get(0).getHealth());
    }
}
