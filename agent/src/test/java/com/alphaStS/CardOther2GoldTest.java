package com.alphaStS;

import com.alphaStS.card.Card;
import com.alphaStS.card.CardOther2;
import com.alphaStS.card.CardRegent2;
import com.alphaStS.enemy.EnemyExordium;
import com.alphaStS.player.Player;
import org.junit.Test;

import static org.junit.Assert.*;

public class CardOther2GoldTest {
    private GameState stateWithGold(int gold, Card card) {
        var builder = new GameStateBuilder();
        builder.setPlayer(new Player(60, 60));
        builder.setStartOfCombatGold(gold, 2);
        builder.addCard(card, 1);
        builder.addCard(new Card.Strike(), 9);
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100));
        var state = new GameState(builder);
        for (var handler : state.properties.startOfBattleHandlers) {
            handler.handle(state);
        }
        return state;
    }

    @Test public void debtLosesGoldWithoutGoingNegative() {
        var state = stateWithGold(15, new CardOther2.Debt());
        var debt = new CardOther2.Debt();
        debt.onDiscardEndOfTurn(state, 1);
        assertEquals(5, state.getCounterForRead()[state.properties.currentGoldCounterIdx]);
        debt.onDiscardEndOfTurn(state, 1);
        assertEquals(0, state.getCounterForRead()[state.properties.currentGoldCounterIdx]);
        assertEquals(15, state.getCounterForRead()[state.properties.startOfCombatGoldCounterIdx]);
    }

    @Test public void goldGainChangesCurrentBalance() {
        var state = stateWithGold(100, new CardRegent2.Royalties());
        new CardRegent2.Royalties().play(state, 0, 0, 0);
        assertEquals(130, state.getCounterForRead()[state.properties.currentGoldCounterIdx]);
        assertEquals(30, CombatExtraReward.getCurrentGoldReward(state));
    }

    @Test public void goldLossScalesFinalValue() {
        var state = stateWithGold(100, new CardOther2.Debt());
        new CardOther2.Debt().onDiscardEndOfTurn(state, 1);
        var value = new VArray(state.properties.v_total_len);
        for (var target : state.properties.extraTrainingTargets) {
            target.fillVArray(state, value, 1);
        }
        assertEquals(-0.1, value.getVExtra(state.properties.goldRewardVExtraIdx), 0.000001);
        value.set(GameState.V_WIN_IDX, 1);
        value.set(GameState.V_HEALTH_IDX, 1);
        assertEquals(0.975, state.calcQValue(value), 0.000001);
    }

    @Test public void missingGoldConfigurationFails() {
        var builder = new GameStateBuilder();
        builder.setPlayer(new Player(60, 60));
        builder.addCard(new CardOther2.Debt(), 1);
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100));
        try {
            new GameState(builder);
            fail("Expected missing gold configuration to fail");
        } catch (IllegalStateException expected) {
            assertTrue(expected.getMessage().contains("setStartOfCombatGold"));
        }
    }

    @Test public void amnesiaUsesTemporaryBuffAndSadnessRetains() {
        var state = stateWithGold(0, new CardOther2.Debt());
        var amnesia = new CardOther2.Amnesia();
        assertTrue(amnesia.entityProperty.hasPossibleBuff(PlayerBuff.AMNESIA));
        amnesia.play(state, 0, 0, 0);
        assertTrue(state.hasBuff(PlayerBuff.AMNESIA));
        assertTrue(new CardOther2.Sadness().retain(state));
    }

    @Test public void amnesiaReducesOnlyTheNextTurnStart() {
        var builder = new GameStateBuilder();
        builder.setPlayer(new Player(60, 60));
        builder.addCard(new CardOther2.Amnesia(), 1);
        builder.addCard(new Card.Strike(), 9);
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100));
        var state = new GameState(builder);
        new CardOther2.Amnesia().play(state, 0, 0, 0);

        state.beginTurn();

        assertEquals(2, state.energy);
        assertEquals(3, state.getNumCardsInHand());
        assertFalse(state.hasBuff(PlayerBuff.AMNESIA));
    }
}
