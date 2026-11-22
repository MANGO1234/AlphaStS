package com.alphaStS;

import com.alphaStS.card.Card;
import com.alphaStS.card.CardNecrobinder2;
import com.alphaStS.enemy.EnemyExordium;
import com.alphaStS.enums.CharacterEnum;
import com.alphaStS.gameAction.GameActionCtx;
import com.alphaStS.player.Player;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class Necrobinder2CardTest {
    @Test
    public void eidolonPlaysEtherealCardsFromExhaustPile() {
        var builder = new GameStateBuilder();
        builder.setCharacter(CharacterEnum.NECROBINDER);
        builder.setPlayer(new Player(60, 60));
        builder.addCard(new CardNecrobinder2.Eidolon(), 1);
        builder.addCard(new CardNecrobinder2.Defile(), 1);
        builder.addCard(new CardNecrobinder2.Defy(), 1);
        builder.addCard(new Card.Strike(), 1);
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100));
        var state = new GameState(builder);
        int eidolonIdx = state.properties.findCardIndex(new CardNecrobinder2.Eidolon());
        int defileIdx = state.properties.findCardIndex(new CardNecrobinder2.Defile());
        int defyIdx = state.properties.findCardIndex(new CardNecrobinder2.Defy());
        int strikeIdx = state.properties.findCardIndex(new Card.Strike());

        state.addCardToExhaust(defileIdx);
        state.addCardToExhaust(strikeIdx);
        state.addCardToExhaust(defyIdx);

        assertTrue(state.properties.cardDict[eidolonIdx].exhaustWhenPlayed);
        state.setActionCtx(GameActionCtx.PLAY_CARD, null, null);
        state.properties.cardDict[eidolonIdx].play(state, 0, 0, 0);
        state.runActionsInQueueIfNonEmpty();

        assertEquals(87, state.getEnemiesForRead().get(0).getHealth());
        assertEquals(6, state.getPlayerForRead().getBlock());
        assertEquals(1, state.exhaustArrLen);
        assertEquals(strikeIdx, state.getExhaustArrForRead()[0]);
    }
}
