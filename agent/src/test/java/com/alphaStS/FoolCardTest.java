package com.alphaStS;

import com.alphaStS.card.Card;
import com.alphaStS.card.CardColorless2;
import com.alphaStS.card.CardFool;
import com.alphaStS.card.CardOther2;
import com.alphaStS.enemy.EnemyExordium;
import com.alphaStS.entity.Relic2;
import com.alphaStS.enums.CharacterEnum;
import com.alphaStS.eventHandler.GameEventMelodyGainHandler;
import com.alphaStS.gameAction.GameAction;
import com.alphaStS.gameAction.GameActionCtx;
import com.alphaStS.gameAction.GameActionType;
import com.alphaStS.player.Player;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;

public class FoolCardTest {
    private GameState state(Card... cards) {
        var builder = new GameStateBuilder();
        builder.setCharacter(CharacterEnum.FOOL);
        builder.setPlayer(new Player(60, 60));
        for (Card card : cards) {
            builder.addCard(card, 1);
        }
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100));
        return new GameState(builder);
    }

    @Test
    public void kiChantDoesNotReshuffleWhenDrawPileRunsOut() {
        for (int count = 0; count <= 4; count++) {
            var state = state(new CardFool.KiChantP(), new Card.Strike(), new Card.Defend());
            int chantIdx = state.properties.findCardIndex(new CardFool.KiChantP());
            int strikeIdx = state.properties.findCardIndex(new Card.Strike());
            int defendIdx = state.properties.findCardIndex(new Card.Defend());
            state.deckArrLen = 0;
            state.addCardToDiscard(chantIdx);
            for (int i = 0; i < count; i++) {
                state.addCardToDeckNonRandom(i % 2 == 0 ? strikeIdx : defendIdx);
            }

            assertEquals(count == 0 ? GameActionCtx.PLAY_CARD : GameActionCtx.SELECT_CARD_1_OUT_OF_MANY,
                    state.properties.cardDict[chantIdx].play(state, -1, 1, 0));
            assertEquals(0, state.deckArrLen);
            assertEquals(1, state.discardArrLen);
            if (count > 0) {
                assertEquals(count, state.select1OutOf3CardsIdxes.length);
                assertEquals(count, state.getSelectedCardsForRead().length);
                state.setActionCtx(GameActionCtx.SELECT_CARD_1_OUT_OF_MANY,
                        new GameAction(GameActionType.PLAY_CARD, chantIdx), null);
                assertEquals(state.properties.inputLen, state.getNNInput().length);
            }
        }
    }

    @Test
    public void kiChantChoiceKeepsOneCopyAndDiscardsTheRest() {
        var state = state(new CardFool.KiChant(), new Card.Strike());
        int chantIdx = state.properties.findCardIndex(new CardFool.KiChant());
        int strikeIdx = state.properties.findCardIndex(new Card.Strike());
        state.deckArrLen = 0;
        for (int i = 0; i < 3; i++) {
            state.addCardToDeckNonRandom(strikeIdx);
        }
        state.turnNum = 1;
        assertEquals(GameActionCtx.SELECT_CARD_1_OUT_OF_MANY,
                state.properties.cardDict[chantIdx].play(state, -1, 1, 0));
        state.setActionCtx(GameActionCtx.SELECT_CARD_1_OUT_OF_MANY,
                new GameAction(GameActionType.PLAY_CARD, chantIdx), null);

        assertArrayEquals(new short[] {(short) strikeIdx, (short) strikeIdx, (short) strikeIdx},
                state.getSelectedCardsForRead());
        assertEquals(1, state.getLegalActions().length);
        state.doAction(0);

        assertEquals(GameActionCtx.PLAY_CARD, state.getActionCtx());
        assertEquals(1, GameStateUtils.getCardCount(state.getHandArrForRead(), state.handArrLen, strikeIdx));
        assertEquals(2, GameStateUtils.getCardCount(state.getDiscardArrForRead(), state.discardArrLen, strikeIdx));
    }

    @Test
    public void choKiPreservesStretchUntilAnotherBlockCard() {
        var state = state(new CardFool.ChoKi(), new CardFool.ChoLimbs());
        int choKiIdx = state.properties.findCardIndex(new CardFool.ChoKi());
        int choLimbsIdx = state.properties.findCardIndex(new CardFool.ChoLimbs());
        int stretchIdx = state.properties.stretchCounterIdx;
        state.getCounterForWrite()[stretchIdx] = 7;

        state.currentlyPlayedCardIdx = choKiIdx;
        state.properties.cardDict[choKiIdx].play(state, -1, 1, 0);
        finishCard(state, choKiIdx);
        assertEquals(15, state.getPlayerForRead().getBlock());
        assertEquals(7, state.getCounterForRead()[stretchIdx]);
        assertEquals(0, state.getCounterForRead()[stretchIdx + 1]);

        state.currentlyPlayedCardIdx = choLimbsIdx;
        state.properties.cardDict[choLimbsIdx].play(state, -1, 2, 0);
        finishCard(state, choLimbsIdx);
        assertEquals(39, state.getPlayerForRead().getBlock());
        assertEquals(0, state.getCounterForRead()[stretchIdx]);
    }

    @Test
    public void dislikeYouBoostsShotDamageOnItsTarget() {
        var state = state(new CardFool.DislikeYou(), new CardFool.QuickShot());
        var enemy = state.getEnemiesForWrite().getForWrite(0);
        int dislikeIdx = state.properties.findCardIndex(new CardFool.DislikeYou());
        int shotIdx = state.properties.findCardIndex(new CardFool.QuickShot());
        state.properties.cardDict[dislikeIdx].play(state, 0, 1, 0);
        int healthBeforeShot = enemy.getHealth();

        state.properties.cardDict[shotIdx].play(state, 0, 0, 0);

        assertEquals(50, enemy.getDislikeYou());
        assertEquals(15, healthBeforeShot - enemy.getHealth());
        assertEquals(1, enemy.getImpaled());
    }

    @Test
    public void dislikeYouDoesNotBoostRainShotsSecondaryDamage() {
        var builder = new GameStateBuilder();
        builder.setCharacter(CharacterEnum.FOOL);
        builder.setPlayer(new Player(60, 60));
        builder.addCard(new CardFool.DislikeYou(), 1);
        builder.addCard(new CardFool.RainShot(), 1);
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100), new EnemyExordium.Cultist(100));
        var state = new GameState(builder);
        int dislikeIdx = state.properties.findCardIndex(new CardFool.DislikeYou());
        int rainIdx = state.properties.findCardIndex(new CardFool.RainShot());
        state.properties.cardDict[dislikeIdx].play(state, 1, 1, 0);
        int healthBeforeRain = state.getEnemiesForRead().get(1).getHealth();

        state.properties.cardDict[rainIdx].play(state, 0, 1, 0);

        assertEquals(12, healthBeforeRain - state.getEnemiesForRead().get(1).getHealth());
    }

    @Test
    public void omnisliceCopiesDamageWithoutApplyingStrengthAgain() {
        var builder = new GameStateBuilder();
        builder.setCharacter(CharacterEnum.FOOL);
        builder.setPlayer(new Player(60, 60));
        builder.addCard(new CardColorless2.Omnislice(), 1);
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100), new EnemyExordium.Cultist(100));
        var state = new GameState(builder);
        int omnisliceIdx = state.properties.findCardIndex(new CardColorless2.Omnislice());
        state.getPlayerForWrite().gainStrength(2);
        int primaryHealth = state.getEnemiesForRead().get(0).getHealth();
        int secondaryHealth = state.getEnemiesForRead().get(1).getHealth();

        state.properties.cardDict[omnisliceIdx].play(state, 0, 0, 0);

        assertEquals(10, primaryHealth - state.getEnemiesForRead().get(0).getHealth());
        assertEquals(10, secondaryHealth - state.getEnemiesForRead().get(1).getHealth());
    }

    @Test
    public void rapidShotUsesOneArrowForAllHits() {
        var state = state(new CardFool.RapidShot());
        int rapidIdx = state.properties.findCardIndex(new CardFool.RapidShot());
        var enemy = state.getEnemiesForWrite().getForWrite(0);
        int healthBefore = enemy.getHealth();

        state.properties.cardDict[rapidIdx].play(state, 0, 1, 0);

        assertEquals(9, healthBefore - enemy.getHealth());
        assertEquals(0, enemy.getImpaled());
        assertEquals(1, state.getCounterForRead()[state.properties.arrowCounterIdx]);
    }

    @Test
    public void twineTriggersWhenRapidShotDislodgesArrow() {
        var builder = new GameStateBuilder();
        builder.setCharacter(CharacterEnum.FOOL);
        builder.setPlayer(new Player(60, 60));
        builder.addCard(new CardFool.RapidShot(), 1);
        builder.addRelic(new Relic2.Twine());
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100));
        var state = new GameState(builder);
        int rapidIdx = state.properties.findCardIndex(new CardFool.RapidShot());

        state.properties.cardDict[rapidIdx].play(state, 0, 1, 0);

        assertEquals(4, state.getPlayerForRead().getBlock());
        assertEquals(1, state.getCounterForRead()[state.properties.arrowCounterIdx]);
    }

    @Test
    public void conductorsBatonReducesDamageWithAllMelodies() {
        var builder = new GameStateBuilder();
        builder.setCharacter(CharacterEnum.FOOL);
        builder.setPlayer(new Player(60, 60));
        builder.addRelic(new Relic2.ConductorsBaton());
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100));
        var state = new GameState(builder);
        state.addBuff(PlayerBuff.WAH_MELODY);
        state.addBuff(PlayerBuff.CHO_MELODY);
        state.addBuff(PlayerBuff.KI_MELODY);

        state.enemyDoDamageToPlayer(state.getEnemiesForRead().get(0), 20, 1);

        assertEquals(45, state.getPlayerForRead().getHealth());
    }

    @Test
    public void motifDrawsOnlyForNewMelodies() {
        var state = state(new CardFool.Motif(), new Card.Strike());
        var gainedMelodies = new ArrayList<PlayerBuff>();
        state.properties.addOnMelodyGainHandler("FoolCardTest", new GameEventMelodyGainHandler() {
            @Override public void handle(GameState state, PlayerBuff melody) {
                gainedMelodies.add(melody);
            }
        });
        int motifIdx = state.properties.findCardIndex(new CardFool.Motif());
        int strikeIdx = state.properties.findCardIndex(new Card.Strike());
        state.properties.cardDict[motifIdx].play(state, -1, 2, 0);
        state.addCardToDeckNonRandom(strikeIdx);
        state.addCardToDeckNonRandom(strikeIdx);
        int handBefore = state.getNumCardsInHand();

        state.addBuff(PlayerBuff.KI_MELODY);
        assertEquals(handBefore + 1, state.getNumCardsInHand());
        state.addBuff(PlayerBuff.KI_MELODY);
        assertEquals(handBefore + 1, state.getNumCardsInHand());
        state.addBuff(PlayerBuff.CHO_MELODY);
        assertEquals(handBefore + 2, state.getNumCardsInHand());
        assertEquals(List.of(PlayerBuff.KI_MELODY, PlayerBuff.CHO_MELODY), gainedMelodies);
    }

    @Test
    public void codaCostTracksCurrentMelodies() {
        var state = state(new CardFool.Coda());
        int cardIdx = state.properties.findCardIndex(new CardFool.Coda());
        assertEquals(6, state.properties.cardDict[cardIdx].energyCost(state));

        state.addBuff(PlayerBuff.WAH_MELODY);
        state.addBuff(PlayerBuff.KI_MELODY);
        assertEquals(2, state.properties.cardDict[cardIdx].energyCost(state));
    }

    @Test
    public void honingBoostsShotWithoutBoostingRainShotsFollowUpDamage() {
        var builder = new GameStateBuilder();
        builder.setCharacter(CharacterEnum.FOOL);
        builder.setPlayer(new Player(60, 60));
        builder.addCard(new CardFool.Honing(), 1);
        builder.addCard(new CardFool.RainShot(), 1);
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100), new EnemyExordium.Cultist(100));
        var state = new GameState(builder);
        int honingIdx = state.properties.findCardIndex(new CardFool.Honing());
        int rainIdx = state.properties.findCardIndex(new CardFool.RainShot());
        state.properties.cardDict[honingIdx].play(state, -1, 3, 0);

        state.properties.cardDict[rainIdx].play(state, 0, 1, 0);

        assertEquals(24, 100 - state.getEnemiesForRead().get(0).getHealth());
        assertEquals(24, 100 - state.getEnemiesForRead().get(1).getHealth());
    }

    @Test
    public void mythicFormRegistersBaseTarotPool() {
        var state = state(new CardFool.MythicForm());
        int cardIdx = state.properties.findCardIndex(new CardFool.MythicForm());
        assertEquals(22, state.properties.cardDict[cardIdx].generatedCardIdxes.length);
    }

    @Test
    public void upgradedFlorescenceTransformsSelectedCardIntoUpgradedShot() {
        var state = state(new CardFool.FlorescenceP(), new CardFool.ChoFirm());
        int florescenceIdx = state.properties.findCardIndex(new CardFool.FlorescenceP());
        int selectedIdx = state.properties.findCardIndex(new CardFool.ChoFirm());
        int shotIdx = state.properties.findCardIndex(new CardColorless2.TheShotP());
        state.addCardToHand(selectedIdx);
        state.setActionCtx(GameActionCtx.PLAY_CARD, null, null);

        assertEquals(GameActionCtx.SELECT_CARD_HAND, state.properties.cardDict[florescenceIdx].play(state, -1, 1, 0));
        state.setActionCtx(GameActionCtx.SELECT_CARD_HAND, null, null);
        state.properties.cardDict[florescenceIdx].play(state, selectedIdx, 1, 0);

        assertEquals(shotIdx, state.getHandArrForRead()[0]);
    }

    @Test
    public void growthCopiesItselfIntoSadness() {
        var state = state(new CardFool.Growth(), new CardOther2.Sadness());
        int growthIdx = state.properties.findCardIndex(new CardFool.Growth());
        int sadnessIdx = state.properties.findCardIndex(new CardOther2.Sadness());
        state.addCardToHand(sadnessIdx);

        state.properties.cardDict[growthIdx].play(state, -1, 1, 0);

        assertEquals(8, state.getPlayerForRead().getBlock());
        assertEquals(growthIdx, state.getHandArrForRead()[0]);
    }

    @Test
    public void upgradedTuneUpgradesTwoCardsOnKiMelodyGain() {
        var state = state(new CardFool.TuneP(), new Card.Strike());
        int tuneIdx = state.properties.findCardIndex(new CardFool.TuneP());
        int strikeIdx = state.properties.findCardIndex(new Card.Strike());
        int upgradedIdx = state.properties.upgradeIdxes[strikeIdx];
        state.addCardToHand(strikeIdx);
        state.addCardToHand(strikeIdx);
        state.properties.cardDict[tuneIdx].play(state, -1, 1, 0);

        state.addBuff(PlayerBuff.KI_MELODY);

        assertEquals(upgradedIdx, state.getHandArrForRead()[0]);
        assertEquals(upgradedIdx, state.getHandArrForRead()[1]);
    }

    private void finishCard(GameState state, int cardIdx) {
        for (var handler : state.properties.onCardPlayedHandlers) {
            handler.handle(state, cardIdx, -1, 0, 0, null, 0);
        }
        state.currentlyPlayedCardIdx = -1;
    }
}
