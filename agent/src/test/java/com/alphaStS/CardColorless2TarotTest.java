package com.alphaStS;

import com.alphaStS.card.Card;
import com.alphaStS.card.CardColorless2;
import com.alphaStS.card.CardIronclad2;
import com.alphaStS.card.CardOther2;
import com.alphaStS.enemy.EnemyExordium;
import com.alphaStS.entity.Relic;
import com.alphaStS.enums.CharacterEnum;
import com.alphaStS.gameAction.GameActionCtx;
import com.alphaStS.player.Player;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class CardColorless2TarotTest {
    private GameState stateWith(Card card, Relic relic, Card... extraCards) {
        var builder = new GameStateBuilder();
        builder.setCharacter(CharacterEnum.IRONCLAD2);
        builder.setPlayer(new Player(60, 60));
        builder.addCard(card, 1);
        for (Card extraCard : extraCards) {
            builder.addCard(extraCard, 1);
        }
        if (relic != null) {
            builder.addRelic(relic);
        }
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100));
        return new GameState(builder);
    }

    @Test public void hangedManGrantsAnExtraTurnAfterHealthLoss() {
        var state = stateWith(new CardColorless2.TheHangedMan(), null);
        new CardColorless2.TheHangedMan().play(state, -1, 0, 0);
        assertEquals(54, state.getPlayerForRead().getHealth());
        assertTrue(state.hasBuff(PlayerBuff.TAKE_ANOTHER_TURN));
    }

    @Test public void hermitExhaustsChosenCurseBeforeDrawing() {
        var hermit = new CardColorless2.TheHermit();
        var state = stateWith(hermit, null, new CardOther2.Doubt(), new CardIronclad2.Strike());
        int curseIdx = state.properties.findCardIndex(new CardOther2.Doubt());
        int strikeIdx = state.properties.findCardIndex(new CardIronclad2.Strike());
        state.deckArrLen = 0;
        state.addCardOnTopOfDeck(strikeIdx);
        state.addCardOnTopOfDeck(strikeIdx);
        state.addCardToHand(curseIdx);
        state.setActionCtx(GameActionCtx.PLAY_CARD, null, null);
        assertEquals(GameActionCtx.SELECT_CARD_HAND, hermit.play(state, -1, 0, 0));
        state.setActionCtx(GameActionCtx.SELECT_CARD_HAND, null, null);
        hermit.play(state, curseIdx, 0, 0);
        assertEquals(1, state.exhaustArrLen);
        assertEquals(2, state.handArrLen);
        assertEquals(0, state.discardArrLen);
    }

    @Test public void magicianCreatesOrbSlotsForNonDefectCharacters() {
        var state = stateWith(new CardColorless2.TheMagician(), null);
        assertNull(state.getOrbs());
        new CardColorless2.TheMagician().play(state, -1, 0, 0);
        assertEquals(6, state.getOrbs().length);
        assertEquals(10, state.properties.maxNumOfOrbs);
        for (int i = 0; i < 6; i += 2) {
            assertTrue(state.getOrbs()[i] > 0);
        }
    }

    @Test public void towerUsesFloorSetAtBattleStart() {
        var state = stateWith(new CardColorless2.TheTowerP(), new Relic.SetFloor(12));
        for (var handler : state.properties.startOfBattleHandlers) {
            handler.handle(state);
        }
        int floorIdx = state.properties.currentFloorCounterIdx;
        assertEquals(12, state.getCounterForRead()[floorIdx]);
        new CardColorless2.TheTowerP().play(state, 0, 0, 0);
        assertEquals(76, state.getEnemiesForRead().get(0).getHealth());
        state.getCounterForWrite()[floorIdx] = 0;
        for (var handler : state.properties.startOfBattleHandlers) {
            handler.handle(state);
        }
        assertEquals(12, state.getCounterForRead()[floorIdx]);
    }

    @Test public void loversWithoutGenerationOptionDoesNotExpandCards() {
        var lovers = new CardColorless2.TheLovers();
        var state = stateWith(lovers, null);
        assertTrue(lovers.getPossibleGeneratedCards(state.properties, java.util.List.of()).isEmpty());
        lovers.play(state, -1, 0, 0);
        assertEquals(0, state.handArrLen);
    }

    @Test public void sunAddsTwoSootToDrawPile() {
        var state = stateWith(new CardColorless2.TheSun(), null);
        int sunIdx = state.properties.findCardIndex(new CardColorless2.TheSun());
        int sootIdx = state.properties.findCardIndex(new CardOther2.Soot());
        state.deckArrLen = 0;

        state.properties.cardDict[sunIdx].play(state, -1, 0, 0);

        assertEquals(2, state.deckArrLen);
        assertEquals(0, state.discardArrLen);
        assertEquals(sootIdx, state.getDeckArrForRead()[0]);
        assertEquals(sootIdx, state.getDeckArrForRead()[1]);
    }
}
