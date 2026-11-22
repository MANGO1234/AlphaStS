package com.alphaStS;

import com.alphaStS.card.Card;
import com.alphaStS.card.CardSilent2;
import com.alphaStS.enemy.EnemyExordium;
import com.alphaStS.enums.CharacterEnum;
import com.alphaStS.enums.DebuffType;
import com.alphaStS.player.Player;
import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class Silent2CardTest {
    @Test
    public void changedCardsHaveExpectedCostsRaritiesAndTraits() {
        assertEquals(7, new CardSilent2.FlickFlack().damage);
        assertEquals(9, new CardSilent2.FlickFlackP().damage);
        assertEquals(19, new CardSilent2.MementoMori().damage);
        assertEquals(23, new CardSilent2.MementoMoriP().damage);
        assertEquals(Card.UNCOMMON, new CardSilent2.Accelerant().rarity);
        assertEquals(Card.UNCOMMON, new CardSilent2.EchoingSlash().rarity);
        assertEquals(Card.RARE, new CardSilent2.Outbreak().rarity);
        assertEquals(Card.SKILL, new CardSilent2.Outbreak().cardType);
        assertEquals(3, new CardSilent2.Outbreak().energyCost);
        assertEquals(Card.RARE, new CardSilent2.WellLaidPlans().rarity);
        assertEquals(2, new CardSilent2.WellLaidPlans().energyCost);
        assertEquals(1, new CardSilent2.WellLaidPlansP().energyCost);
        assertEquals(0, new CardSilent2.Sidestep().energyCost);
        assertEquals(2, new CardSilent2.Haze().energyCost);
        assertFalse(new CardSilent2.Haze().sly());
        assertTrue(new CardSilent2.MementoMori().sly());
        assertEquals(3, new CardSilent2.MementoMori().energyCost);
        assertTrue(new CardSilent2.Mirage().exhaustWhenPlayed);
        assertFalse(new CardSilent2.MirageP().exhaustWhenPlayed);
        assertEquals(1, new CardSilent2.MirageP().energyCost);
        assertTrue(new CardSilent2.SpeedsterP().innate());
    }

    @Test
    public void expertiseDrawsCardsAndRetainsHandForOneTurn() {
        var state = stateWith(new CardSilent2.Expertise());
        int cardIdx = state.properties.findCardIndex(new CardSilent2.Expertise());

        state.properties.cardDict[cardIdx].play(state, 0, 0, 0);

        assertEquals(2, state.getNumCardsInHand());
        assertEquals(1, state.getCounterForRead()[state.properties.retainHandCounterIdx]);
    }

    @Test
    public void sidestepGrantsEnergyNextTurn() {
        var state = stateWith(new CardSilent2.SidestepP());
        int cardIdx = state.properties.findCardIndex(new CardSilent2.SidestepP());
        Card card = state.properties.cardDict[cardIdx];

        card.play(state, 0, 0, 0);

        assertEquals(2, state.getCounterForRead()[card.getCounterIdx(state.properties)]);
    }

    @Test
    public void hazeAppliesPoisonAndWeakToEveryEnemy() {
        var state = stateWith(new CardSilent2.Haze());
        int cardIdx = state.properties.findCardIndex(new CardSilent2.Haze());

        state.properties.cardDict[cardIdx].play(state, 0, 0, 0);

        for (int i = 0; i < 2; i++) {
            assertEquals(4, state.getEnemiesForRead().get(i).getPoison());
            assertEquals(1, state.getEnemiesForRead().get(i).getWeak());
        }
    }

    @Test
    public void outbreakAppliesPoisonAndTriggersOneTick() {
        var state = stateWith(new CardSilent2.Outbreak());
        int cardIdx = state.properties.findCardIndex(new CardSilent2.Outbreak());

        state.properties.cardDict[cardIdx].play(state, 0, 0, 0);

        assertEquals(71, state.getEnemiesForRead().get(0).getHealth());
        assertEquals(31, state.getEnemiesForRead().get(1).getHealth());
        assertEquals(8, state.getEnemiesForRead().get(0).getPoison());
        assertEquals(8, state.getEnemiesForRead().get(1).getPoison());
    }

    @Test
    public void mementoMoriTargetsLowestHealthEnemy() {
        var state = stateWith(new CardSilent2.MementoMori());
        int cardIdx = state.properties.findCardIndex(new CardSilent2.MementoMori());

        state.properties.cardDict[cardIdx].play(state, 0, 0, 0);

        assertEquals(80, state.getEnemiesForRead().get(0).getHealth());
        assertEquals(21, state.getEnemiesForRead().get(1).getHealth());
    }

    @Test
    public void trackingAddsFiftyPercentDamageAgainstWeakEnemy() {
        var state = stateWith(new CardSilent2.Tracking());
        int cardIdx = state.properties.findCardIndex(new CardSilent2.Tracking());
        var enemy = state.getEnemiesForWrite().getForWrite(0);
        enemy.applyDebuff(state, DebuffType.WEAK, 1);

        state.properties.cardDict[cardIdx].play(state, 0, 0, 0);
        state.playerDoDamageToEnemy(enemy, 10, new Card.Strike());

        assertEquals(65, enemy.getHealth());
    }

    @Test
    public void wellLaidPlansKeepsHandAtEndOfTurn() {
        var state = stateWith(new CardSilent2.WellLaidPlans());
        int cardIdx = state.properties.findCardIndex(new CardSilent2.WellLaidPlans());
        int strikeIdx = state.properties.findCardIndex(new Card.Strike());
        state.addCardToHand(strikeIdx);

        state.properties.cardDict[cardIdx].play(state, 0, 0, 0);
        state.endTurn();

        assertEquals(1, GameStateUtils.getCardCount(state.getHandArrForRead(), state.getNumCardsInHand(), strikeIdx));
    }

    private static GameState stateWith(Card card) {
        var builder = new GameStateBuilder();
        builder.setCharacter(CharacterEnum.SILENT2);
        builder.setPlayer(new Player(60, 60));
        builder.addCard(card, 1);
        builder.addCard(new Card.Strike(), 5);
        builder.addEnemyEncounter(new EnemyExordium.Cultist(80), new EnemyExordium.Cultist(40));
        return new GameState(builder);
    }
}
