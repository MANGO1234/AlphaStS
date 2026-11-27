package com.alphaStS;

import com.alphaStS.card.Card;
import com.alphaStS.card.CardColorless2;
import com.alphaStS.card.CardManager;
import com.alphaStS.card.CardNecrobinder2;
import com.alphaStS.card.CardOther2;
import com.alphaStS.enemy.EnemyExordium;
import com.alphaStS.entity.Potion2;
import com.alphaStS.entity.Relic;
import com.alphaStS.entity.Relic2;
import com.alphaStS.enums.CharacterEnum;
import com.alphaStS.gameAction.GameActionCtx;
import com.alphaStS.player.Player;
import org.junit.Test;

import java.util.HashSet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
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

    @Test public void heftyTabletAddsChosenRareAndInjuryBeforeFirstTurn() {
        var state = stateWithRelic(new Relic2.HeftyTablet(), new Card.Strike());
        state.beginTurn();

        assertEquals(GameActionCtx.SELECT_CARD_1_OUT_OF_MANY, state.getActionCtx());
        int chosenCardIdx = state.getAction(0).idx();
        state.doAction(0);

        assertEquals(1, GameStateUtils.getCardCount(state.getDeckArrForRead(), state.deckArrLen, chosenCardIdx)
                + GameStateUtils.getCardCount(state.getHandArrForRead(), state.handArrLen, chosenCardIdx));
        int injuryIdx = state.properties.findCardIndex(new com.alphaStS.card.CardOther2.Injury());
        assertEquals(1, GameStateUtils.getCardCount(state.getDeckArrForRead(), state.deckArrLen, injuryIdx)
                + GameStateUtils.getCardCount(state.getHandArrForRead(), state.handArrLen, injuryIdx));
    }

    @Test public void choicesParadoxOffersFiveUniqueCharacterCardsWithRetain() {
        var builder = new GameStateBuilder();
        builder.setCharacter(CharacterEnum.SILENT);
        builder.setPlayer(new Player(40, 60));
        builder.addCard(new Card.Strike(), 1);
        builder.addCard(new Card.Defend(), 1);
        builder.addRelic(new Relic2.ChoicesParadox());
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100));
        var state = new GameState(builder);
        state.beginTurn();

        assertEquals(GameActionCtx.SELECT_CARD_1_OUT_OF_MANY, state.getActionCtx());
        short[] choices = state.getSelectedCardsForRead();
        assertEquals(5, choices.length);
        var uniqueChoices = new HashSet<Short>();
        for (short cardIdx : choices) {
            uniqueChoices.add(cardIdx);
            assertTrue(CardManager.getCharacterCards(CharacterEnum.SILENT, false)
                    .contains(state.properties.cardDict[cardIdx]));
        }
        assertEquals(5, uniqueChoices.size());
        int chosenIdx = state.getAction(0).idx();
        Card chosenCard = state.properties.cardDict[chosenIdx];
        state.doAction(0);

        assertEquals(GameActionCtx.PLAY_CARD, state.getActionCtx());
        int retainedCount = 0;
        for (int i = 0; i < state.handArrLen; i++) {
            Card handCard = state.properties.cardDict[state.getHandArrForRead()[i]];
            if (handCard.getBaseCard().equals(chosenCard) && handCard.retain(state)) {
                retainedCount++;
            }
        }
        assertEquals(1, retainedCount);
    }

    @Test public void choicesParadoxFollowsToolboxAtCombatStart() {
        var builder = new GameStateBuilder();
        builder.setPlayer(new Player(40, 60));
        builder.addCard(new Card.Strike(), 1);
        builder.addRelic(new Relic.Toolbox(new Card.Strike(), new Card.Defend(), new CardOther2.Wound()));
        builder.addRelic(new Relic2.ChoicesParadox());
        builder.addEnemyEncounter(new EnemyExordium.Cultist(100));
        var state = new GameState(builder);
        state.beginTurn();

        assertEquals(GameActionCtx.SELECT_CARD_1_OUT_OF_MANY, state.getActionCtx());
        assertEquals(3, state.getSelectedCardsForRead().length);
        state.doAction(0);

        assertEquals(GameActionCtx.SELECT_CARD_1_OUT_OF_MANY, state.getActionCtx());
        assertNotNull(state.currentAction);
        assertEquals(state.properties.choicesParadox.selectionCardIdx, state.currentAction.idx());
        assertEquals(5, state.getSelectedCardsForRead().length);
        state.doAction(0);
        assertEquals(GameActionCtx.PLAY_CARD, state.getActionCtx());
    }

    @Test public void toastyMittensExhaustsChosenHandCardAndGrantsStrength() {
        var state = stateWithRelic(new Relic2.ToastyMittens(), new Card.Strike(), new Card.Defend());
        state.beginTurn();

        assertEquals(GameActionCtx.SELECT_CARD_HAND, state.getActionCtx());
        assertEquals(1, state.getPlayerForRead().getStrength());
        int cardIdx = state.getAction(0).idx();
        state.doAction(0);

        assertEquals(1, GameStateUtils.getCardCount(state.getExhaustArrForRead(), state.exhaustArrLen, cardIdx));
        assertEquals(0, GameStateUtils.getCardCount(state.getHandArrForRead(), state.handArrLen, cardIdx));
    }

    @Test public void dingyDaggerCanUpgradeRepeatedly() {
        Card dagger = new CardColorless2.DingyDagger();
        assertEquals(7, dagger.damage);
        dagger = dagger.getUpgrade();
        assertEquals(11, dagger.damage);
        dagger = dagger.getUpgrade();
        assertEquals(15, dagger.damage);
        var state = stateWithRelic(null, new CardColorless2.DingyDagger());
        assertTrue(state.properties.findCardIndex(dagger) >= 0);
    }

    @Test public void otsyAbsorbsOnlyDamagePastPlayerBlock() {
        var state = stateWithRelic(null, new CardNecrobinder2.Bodyguard());
        state.getCounterForWrite()[state.properties.otsyHPCounterIdx] = 5;
        state.getCounterForWrite()[state.properties.otsyMaxHPCounterIdx] = 5;
        state.getPlayerForWrite().gainBlock(5);

        state.enemyDoDamageToPlayer(state.getEnemiesForRead().get(0), 7, 1);

        assertEquals(3, state.getCounterForRead()[state.properties.otsyHPCounterIdx]);
        assertEquals(0, state.getPlayerForRead().getBlock());
        assertEquals(40, state.getPlayerForRead().getHealth());
    }

    @Test public void wuppyAbsorbsAttackBeforeBlockAndOtsy() {
        var state = stateWithRelic(new Relic2.Wuppy(5), new CardNecrobinder2.Bodyguard());
        for (var handler : state.properties.startOfBattleHandlers) {
            handler.handle(state);
        }
        state.getCounterForWrite()[state.properties.otsyHPCounterIdx] = 4;
        state.getCounterForWrite()[state.properties.otsyMaxHPCounterIdx] = 4;
        state.getPlayerForWrite().gainBlock(3);

        state.enemyDoDamageToPlayer(state.getEnemiesForRead().get(0), 6, 1);
        assertEquals(0, state.getCounterForRead()[state.properties.wuppyHPCounterIdx]);
        assertEquals(2, state.getPlayerForRead().getBlock());
        assertEquals(4, state.getCounterForRead()[state.properties.otsyHPCounterIdx]);

        state.enemyDoDamageToPlayer(state.getEnemiesForRead().get(0), 6, 1);
        assertEquals(0, state.getPlayerForRead().getBlock());
        assertEquals(0, state.getCounterForRead()[state.properties.otsyHPCounterIdx]);
        assertEquals(40, state.getPlayerForRead().getHealth());
    }
}
