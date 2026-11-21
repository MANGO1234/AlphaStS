package com.alphaStS;

import com.alphaStS.card.Card;
import com.alphaStS.card.CardIronclad2;
import com.alphaStS.enemy.EnemyExordium;
import com.alphaStS.enums.CharacterEnum;
import com.alphaStS.player.Player;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class Ironclad2CardChangesTest {
    @Test
    public void expectAFightReducesAttacksUntilPlayedWithoutBlockingEnergyGain() {
        var builder = new GameStateBuilder();
        builder.setCharacter(CharacterEnum.IRONCLAD2);
        builder.setPlayer(new Player(60, 60));
        builder.addCard(new CardIronclad2.ExpectAFight(), 1);
        builder.addCard(new CardIronclad2.ExpectAFightP(), 1);
        builder.addCard(new CardIronclad2.Bash(), 1);
        builder.addCard(new Card.Strike(), 1);
        builder.addEnemyEncounter(new EnemyExordium.Cultist());
        var state = new GameState(builder);
        int expectIdx = state.properties.findCardIndex(new CardIronclad2.ExpectAFight());
        int expectPIdx = state.properties.findCardIndex(new CardIronclad2.ExpectAFightP());
        int bashIdx = state.properties.findCardIndex(new CardIronclad2.Bash());
        int strikeIdx = state.properties.findCardIndex(new Card.Strike());

        state.addCardToHand(bashIdx);
        state.addCardToHand(strikeIdx);
        state.energy = 3;
        state.properties.cardDict[expectIdx].play(state, 0, 3, 0);

        assertEquals(15, state.getPlayerForRead().getBlock());
        assertEquals(1, state.properties.cardDict[state.getHandArrForRead()[0]].energyCost);
        assertEquals(0, state.properties.cardDict[state.getHandArrForRead()[1]].energyCost);
        assertEquals(3, state.energy);

        state.properties.cardDict[expectPIdx].play(state, 0, 3, 0);
        assertEquals(35, state.getPlayerForRead().getBlock());
        assertEquals(0, state.properties.cardDict[state.getHandArrForRead()[0]].energyCost);

        state.gainEnergy(1);
        assertEquals(4, state.energy);
    }

    @Test
    public void pactsEndOnlyDealsDamageAtThreeExhaustedCards() {
        var builder = new GameStateBuilder();
        builder.setCharacter(CharacterEnum.IRONCLAD2);
        builder.setPlayer(new Player(60, 60));
        builder.addCard(new CardIronclad2.PactsEnd(), 1);
        builder.addCard(new Card.Strike(), 3);
        builder.addEnemyEncounter(new EnemyExordium.Cultist());
        var state = new GameState(builder);
        int pactIdx = state.properties.findCardIndex(new CardIronclad2.PactsEnd());
        int strikeIdx = state.properties.findCardIndex(new Card.Strike());
        int initialHealth = state.getEnemiesForRead().get(0).getHealth();

        state.properties.cardDict[pactIdx].play(state, 0, 0, 0);
        assertEquals(initialHealth, state.getEnemiesForRead().get(0).getHealth());

        state.addCardToExhaust(strikeIdx);
        state.addCardToExhaust(strikeIdx);
        state.addCardToExhaust(strikeIdx);
        state.properties.cardDict[pactIdx].play(state, 0, 0, 0);
        assertEquals(initialHealth - 18, state.getEnemiesForRead().get(0).getHealth());
    }
}
