package com.alphaStS;

import com.alphaStS.card.Card;
import com.alphaStS.card.CardColorless2;
import com.alphaStS.enemy.EnemyExordium;
import com.alphaStS.entity.Potion2;
import com.alphaStS.entity.Relic2;
import com.alphaStS.player.Player;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class Relic2ChangedEffectsTest {
    private GameState stateWithRelic(com.alphaStS.entity.Relic relic, Card... cards) {
        var builder = new GameStateBuilder();
        builder.setPlayer(new Player(40, 60));
        if (relic != null) {
            builder.addRelic(relic);
        }
        for (Card card : cards) {
            builder.addCard(card, 1);
        }
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100));
        return new GameState(builder);
    }

    @Test public void braceletLeavesExistingEnchantmentAndEnchantOtherCards() {
        Card alreadyEnchanted = new Card.Strike().enchantSwift(1);
        var state = stateWithRelic(new Relic2.BeautifulBracelet(), alreadyEnchanted, new Card.Defend());
        for (var handler : state.properties.startOfBattleHandlers) {
            handler.handle(state);
        }

        assertEquals(1, GameStateUtils.getCardCount(state.getDeckArrForRead(), state.deckArrLen,
                state.properties.findCardIndex(alreadyEnchanted)));
        assertEquals(1, GameStateUtils.getCardCount(state.getDeckArrForRead(), state.deckArrLen,
                state.properties.findCardIndex(new Card.Defend().enchantSwift(2))));
    }

    @Test public void diamondDiademRetainsBlockOnlyAfterFirstTurn() {
        var state = stateWithRelic(new Relic2.DiamondDiadem(), new Card.Strike());
        for (var handler : state.properties.startOfBattleHandlers) {
            handler.handle(state);
        }
        assertEquals(20, state.getPlayerForRead().getBlock());

        state.turnNum = 1;
        state.getPlayerForWrite().endTurn(state);
        assertEquals(20, state.getPlayerForRead().getBlock());
        state.turnNum = 2;
        state.getPlayerForWrite().endTurn(state);
        assertEquals(0, state.getPlayerForRead().getBlock());
    }

    @Test public void ambergrisHealsAndGrantsAnotherTurn() {
        var state = stateWithRelic(null, new Card.Strike());
        new Potion2.Ambergris().use(state, -1);

        assertEquals(60, state.getPlayerForRead().getHealth());
        assertTrue(state.hasBuff(PlayerBuff.TAKE_ANOTHER_TURN));
    }

    @Test public void byrdineReplacesSwoopsWithOneGodByrd() {
        var state = stateWithRelic(new Relic2.Byrdine(), new CardColorless2.ByrdSwoop(),
                new CardColorless2.ByrdSwoop());
        for (var handler : state.properties.startOfBattleHandlers) {
            handler.handle(state);
        }

        assertEquals(0, GameStateUtils.getCardCount(state.getDeckArrForRead(), state.deckArrLen,
                state.properties.findCardIndex(new CardColorless2.ByrdSwoop())));
        assertEquals(1, GameStateUtils.getCardCount(state.getDeckArrForRead(), state.deckArrLen,
                state.properties.findCardIndex(new CardColorless2.GodByrd())));
    }

    @Test public void mightyWingsTriggersAtThirtyDamage() {
        var state = stateWithRelic(new Relic2.MightyWings(), new Card.Strike());
        var enemy = state.getEnemiesForWrite().getForWrite(0);
        state.playerDoDamageToEnemy(enemy, 29, new Card.Strike());
        assertEquals(0, state.getPlayerForRead().getStrength());
        state.playerDoDamageToEnemy(enemy, 30, new Card.Strike());
        assertEquals(2, state.getPlayerForRead().getStrength());
    }
}
