package com.alphaStS;

import com.alphaStS.card.Card;
import com.alphaStS.card.CardRegent2;
import com.alphaStS.enemy.EnemyExordium;
import com.alphaStS.enums.CharacterEnum;
import com.alphaStS.player.Player;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class Regent2CardTest {
    @Test
    public void guidingStarDrawsNextTurn() {
        var builder = new GameStateBuilder();
        builder.setCharacter(CharacterEnum.REGENT);
        builder.setPlayer(new Player(60, 60));
        builder.addCard(new CardRegent2.GuidingStar(), 1);
        builder.addCard(new Card.Strike(), 5);
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100));
        var state = new GameState(builder);
        int cardIdx = state.properties.findCardIndex(new CardRegent2.GuidingStar());
        int handSize = state.getNumCardsInHand();

        assertEquals(1, state.properties.cardDict[cardIdx].starCost);
        assertEquals(1, new CardRegent2.GuidingStarP().starCost);

        state.properties.cardDict[cardIdx].play(state, 0, 0, 0);
        assertEquals(handSize, state.getNumCardsInHand());
        assertEquals(2, state.getCounterForRead()[state.properties.drawNextTurnCounterIdx]);

        for (var handler : state.properties.startOfTurnHandlers) {
            handler.handle(state);
        }
        assertEquals(handSize + 2, state.getNumCardsInHand());
        assertEquals(0, state.getCounterForRead()[state.properties.drawNextTurnCounterIdx]);
    }
}
