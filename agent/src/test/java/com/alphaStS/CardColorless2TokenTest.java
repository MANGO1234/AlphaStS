package com.alphaStS;

import com.alphaStS.card.Card;
import com.alphaStS.card.CardColorless2;
import com.alphaStS.card.CardIronclad2;
import com.alphaStS.enemy.EnemyExordium;
import com.alphaStS.enums.CharacterEnum;
import com.alphaStS.gameAction.GameActionCtx;
import com.alphaStS.player.Player;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class CardColorless2TokenTest {
    private GameState stateWith(Card token, Card... cards) {
        var builder = new GameStateBuilder();
        builder.setCharacter(CharacterEnum.IRONCLAD2);
        builder.setPlayer(new Player(60, 60));
        builder.addCard(token, 1);
        for (Card card : cards) {
            builder.addCard(card, 1);
        }
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100));
        return new GameState(builder);
    }

    @Test public void theDevilUpgradesAndPlaysTheTopCard() {
        var devil = new CardColorless2.TheDevilP();
        var state = stateWith(devil, new CardIronclad2.Strike());
        int strikeIdx = state.properties.findCardIndex(new CardIronclad2.Strike());
        int upgradedIdx = state.properties.findCardIndex(new CardIronclad2.StrikeP());
        assertTrue(upgradedIdx >= 0);
        state.deckArrLen = 0;
        state.addCardOnTopOfDeck(strikeIdx);
        state.addCardOnTopOfDeck(strikeIdx);
        state.addCardToHand(strikeIdx);
        state.addCardToHand(strikeIdx);
        state.setActionCtx(GameActionCtx.PLAY_CARD, null, null);

        devil.play(state, -1, 0, 0);
        state.runActionsInQueueIfNonEmpty();

        assertEquals(82, state.getEnemiesForRead().get(0).getHealth());
        assertEquals(0, state.handArrLen);
        assertEquals(0, state.deckArrLen);
    }

    @Test public void theFoolPlaysTwoCardsFromTheHand() {
        var fool = new CardColorless2.TheFool();
        var state = stateWith(fool, new CardIronclad2.Strike());
        int strikeIdx = state.properties.findCardIndex(new CardIronclad2.Strike());
        state.addCardToHand(strikeIdx);
        state.addCardToHand(strikeIdx);
        state.setActionCtx(GameActionCtx.PLAY_CARD, null, null);

        fool.play(state, -1, 0, 0);
        state.runActionsInQueueIfNonEmpty();

        assertEquals(88, state.getEnemiesForRead().get(0).getHealth());
        assertEquals(0, state.handArrLen);
    }
}
