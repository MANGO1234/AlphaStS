package com.alphaStS.card;

import com.alphaStS.*;
import com.alphaStS.GameStateUtils;
import com.alphaStS.action.AddCardToDiscardAction;
import com.alphaStS.action.DecisionsDecisionsContinueAction;
import com.alphaStS.action.PlayCardAction;
import com.alphaStS.enemy.Enemy;
import com.alphaStS.enums.DebuffType;
import com.alphaStS.eventHandler.GameEventCardHandler;
import com.alphaStS.eventHandler.GameEventHandler;
import com.alphaStS.eventHandler.OnCardCreationHandler;
import com.alphaStS.eventHandler.OnEnergySpendHandler;
import com.alphaStS.eventHandler.OnStarChangeHandler;
import com.alphaStS.gameAction.GameActionCtx;
import com.alphaStS.random.RandomGenCtx;
import com.alphaStS.utils.Tuple;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class CardRegent2 {
    private static boolean canGenerateColorlessCards(GameProperties properties) {
        return (properties.generateCardOptions & GameProperties.GENERATE_CARD_COLORLESS) != 0;
    }

    private static boolean canGenerateUpgradedColorlessCards(GameProperties properties) {
        return (properties.generateCardOptions & GameProperties.GENERATE_CARD_UPGRADED_COLORLESS) != 0;
    }

    private static List<Card> getPossibleColorlessCards(GameProperties properties, boolean upgraded) {
        if ((!upgraded && !canGenerateColorlessCards(properties)) ||
                (upgraded && !canGenerateUpgradedColorlessCards(properties))) {
            return List.of();
        }
        var colorlessCards = CardManager.getColorless2Cards(CardManager.ColorlessCard2Pool.CARD_GENERATION);
        if (!upgraded) {
            return colorlessCards;
        }
        return colorlessCards.stream().map(Card::getUpgrade).filter(Objects::nonNull).toList();
    }

    // **************************************************************************************************
    // ********************************************* Basic  *********************************************
    // **************************************************************************************************

    // Defend (Regent) (Basic) - 1 energy, Skill
    //   Effect: Gain 5 Block.
    //   Upgraded Effect: Gain 8 Block.
    public static class Defend extends Card.Defend {
    }

    public static class DefendP extends Card.DefendP {
    }

    private static abstract class _FallingStarT extends Card {
        public _FallingStarT(String cardName, int dmg) {
            super(cardName, Card.ATTACK, 0, Card.COMMON);
            damage = dmg;
            this.starCost = 2;
            entityProperty.selectEnemy = true;
            entityProperty.weakEnemy = true;
            entityProperty.vulnEnemy = true;
            entityProperty.hasStarCost = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            enemy.applyDebuff(state, DebuffType.WEAK, 1);
            enemy.applyDebuff(state, DebuffType.VULNERABLE, 1);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Falling Star (Basic) - 0 energy, 2 star, Attack
    //   Effect: Deal 8 damage. Apply 1 Weak. Apply 1 Vulnerable.
    //   Upgraded Effect: Deal 12 damage. Apply 1 Weak. Apply 1 Vulnerable.
    public static class FallingStar extends _FallingStarT {
        public FallingStar() {
            super("Falling Star", 8);
        }
    }

    public static class FallingStarP extends _FallingStarT {
        public FallingStarP() {
            super("Falling Star+", 12);
        }
    }

    // Strike (Regent) (Basic) - 1 energy, Attack
    //   Effect: Deal 6 damage.
    //   Upgraded Effect: Deal 9 damage.
    public static class Strike extends Card.Strike {
    }

    public static class StrikeP extends Card.StrikeP {
    }

    private static abstract class _VenerateT extends Card {
        private final int n;

        public _VenerateT(String cardName, int n) {
            super(cardName, Card.SKILL, 1, Card.COMMON);
            this.n = n;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.gainStar(n);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Venerate (Basic) - 1 energy, Skill
    //   Effect: Gain 2 star.
    //   Upgraded Effect: Gain 3 star.
    public static class Venerate extends _VenerateT {
        public Venerate() {
            super("Venerate", 2);
        }
    }

    public static class VenerateP extends _VenerateT {
        public VenerateP() {
            super("Venerate+", 3);
        }
    }

    // **************************************************************************************************
    // ********************************************* Common *********************************************
    // **************************************************************************************************

    private static abstract class _AstralPulseT extends Card {
        public _AstralPulseT(String cardName, int dmg) {
            super(cardName, Card.ATTACK, 0, Card.COMMON);
            damage = dmg;
            this.starCost = 3;
            entityProperty.hasStarCost = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (int i = 0; i < 2; i++) {
                for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                    state.playerDoDamageToEnemy(enemy, damage, this);
                }
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Astral Pulse (Common) - 0 energy, 3 star, Attack
    //   Effect: Deal 6 damage to ALL enemies twice.
    //   Upgraded Effect: Deal 8 damage to ALL enemies twice.
    public static class AstralPulse extends _AstralPulseT {
        public AstralPulse() {
            super("Astral Pulse", 6);
        }
    }

    public static class AstralPulseP extends _AstralPulseT {
        public AstralPulseP() {
            super("Astral Pulse+", 8);
        }
    }

    private static abstract class _BegoneT extends Card {
        public _BegoneT(String cardName) {
            super(cardName, Card.SKILL, 1, Card.COMMON);
            entityProperty.selectFromHand = true;
            selectFromHandLater = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.actionCtx == GameActionCtx.PLAY_CARD) {
                return state.getNumCardsInHand() > 0 ? GameActionCtx.SELECT_CARD_HAND : GameActionCtx.PLAY_CARD;
            } else {
                var hand = state.getHandArrForRead();
                for (int i = 0; i < state.getNumCardsInHand(); i++) {
                    if (hand[i] == idx) {
                        state.transformCard(state.getHandArrForWrite(), i, state.createCard(generatedCardIdx));
                        break;
                    }
                }
                return GameActionCtx.PLAY_CARD;
            }
        }
    }

    // BEGONE! (Common) - 1 energy, Skill
    //   Effect: Choose a card in your Hand to Transform into Minion Strike.
    //   Upgraded Effect: Choose a card in your Hand to Transform into Minion Strike+.
    public static class Begone extends _BegoneT {
        public Begone() {
            super("BEGONE!");
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardColorless2.MinionStrike());
        }
    }

    public static class BegoneP extends _BegoneT {
        public BegoneP() {
            super("BEGONE!+");
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardColorless2.MinionStrikeP());
        }
    }

    private static abstract class _CelestialMightT extends Card {
        private final int hits;

        public _CelestialMightT(String cardName, int dmg, int hits) {
            super(cardName, Card.ATTACK, 2, Card.COMMON);
            damage = dmg;
            this.hits = hits;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            for (int i = 0; i < hits; i++) {
                state.playerDoDamageToEnemy(enemy, damage, this);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Celestial Might (Common) - 2 energy, Attack
    //   Effect: Deal 6 damage 3 times.
    //   Upgraded Effect: Deal 6 damage 4 times.
    public static class CelestialMight extends _CelestialMightT {
        public CelestialMight() {
            super("Celestial Might", 6, 3);
        }
    }

    public static class CelestialMightP extends _CelestialMightT {
        public CelestialMightP() {
            super("Celestial Might+", 6, 4);
        }
    }

    private static abstract class _CloakOfStarsT extends Card {
        private final int block;

        public _CloakOfStarsT(String cardName, int block) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.block = block;
            this.starCost = 1;
            entityProperty.hasStarCost = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Cloak of Stars (Common) - 0 energy, 1 star, Skill
    //   Effect: Gain 7 Block.
    //   Upgraded Effect: Gain 10 Block.
    public static class CloakOfStars extends _CloakOfStarsT {
        public CloakOfStars() {
            super("Cloak of Stars", 7);
        }
    }

    public static class CloakOfStarsP extends _CloakOfStarsT {
        public CloakOfStarsP() {
            super("Cloak of Stars+", 10);
        }
    }

    private static abstract class _CollisionCourseT extends Card {
        public _CollisionCourseT(String cardName, int dmg) {
            super(cardName, Card.ATTACK, 0, Card.COMMON);
            damage = dmg;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            state.addCardToHand(state.createCard(generatedCardIdx));
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardOther2.Debris());
        }
    }

    // Collision Course (Common) - 0 energy, Attack
    //   Effect: Deal 11 damage. Add a Debris into your Hand.
    //   Upgraded Effect: Deal 15 damage. Add a Debris into your Hand.
    // TODO CHANGED: Collision Course (Common) - 0 energy, Attack
    //   Effect: Deal 10 damage. Add a Debris into your Hand.
    //   Upgraded Effect: Deal 14 damage. Add a Debris into your Hand.
    public static class CollisionCourse extends _CollisionCourseT {
        public CollisionCourse() {
            super("Collision Course", 11);
        }
    }

    public static class CollisionCourseP extends _CollisionCourseT {
        public CollisionCourseP() {
            super("Collision Course+", 15);
        }
    }

    private static abstract class _CosmicIndifferenceT extends Card {
        private final int block;

        public _CosmicIndifferenceT(String cardName, int block) {
            super(cardName, Card.SKILL, 1, Card.COMMON);
            this.block = block;
            entityProperty.selectFromDiscard = true;
            entityProperty.putCardOnTopDeck = true;
            selectFromDiscardLater = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.actionCtx == GameActionCtx.PLAY_CARD) {
                state.playerGainBlock(block);
                return state.getNumCardsInDiscard() > 0 ? GameActionCtx.SELECT_CARD_DISCARD : GameActionCtx.PLAY_CARD;
            } else {
                state.removeCardFromDiscard(idx);
                state.addCardOnTopOfDeck(idx);
                return GameActionCtx.PLAY_CARD;
            }
        }
    }

    // Cosmic Indifference (Common) - 1 energy, Skill
    //   Effect: Gain 6 Block. Put a card from your Discard Pile on top of your Draw Pile.
    //   Upgraded Effect: Gain 9 Block. Put a card from your Discard Pile on top of your Draw Pile.
    public static class CosmicIndifference extends _CosmicIndifferenceT {
        public CosmicIndifference() {
            super("Cosmic Indifference", 6);
        }
    }

    public static class CosmicIndifferenceP extends _CosmicIndifferenceT {
        public CosmicIndifferenceP() {
            super("Cosmic Indifference+", 9);
        }
    }

    private static abstract class _CrescentSpearT extends Card {
        private final int bonusDmg;

        public _CrescentSpearT(String cardName, int baseDmg, int bonusDmg) {
            super(cardName, Card.ATTACK, 1, Card.COMMON);
            damage = baseDmg;
            this.bonusDmg = bonusDmg;
            this.starCost = 1;
            entityProperty.selectEnemy = true;
            entityProperty.hasStarCost = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), getBaseAttackDamage(state), this);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public int getBaseAttackDamage(GameState state) {
            int count = 0;
            var hand = state.getHandArrForRead();
            for (int i = 0; i < state.getNumCardsInHand(); i++) {
                if (state.properties.cardDict[hand[i]].starCost > 0) count++;
            }
            var deck = state.getDeckArrForRead();
            for (int i = 0; i < state.getNumCardsInDeck(); i++) {
                if (state.properties.cardDict[deck[i]].starCost > 0) count++;
            }
            var discard = state.getDiscardArrForRead();
            for (int i = 0; i < state.getNumCardsInDiscard(); i++) {
                if (state.properties.cardDict[discard[i]].starCost > 0) count++;
            }
            return damage + bonusDmg * count;
        }
    }

    // Crescent Spear (Common) - 1 energy, 1 star, Attack
    //   Effect: Deal 8 damage. Deals 2 additional damage for ALL your cards that have a star cost.
    //   Upgraded Effect: Deal 8 damage. Deals 3 additional damage for ALL your cards that have a star cost.
    public static class CrescentSpear extends _CrescentSpearT {
        public CrescentSpear() {
            super("Crescent Spear", 8, 2);
        }
    }

    public static class CrescentSpearP extends _CrescentSpearT {
        public CrescentSpearP() {
            super("Crescent Spear+", 8, 3);
        }
    }

    private static abstract class _CrushUnderT extends Card {
        private final int strengthLoss;

        public _CrushUnderT(String cardName, int dmg, int strengthLoss) {
            super(cardName, Card.ATTACK, 1, Card.COMMON);
            damage = dmg;
            this.strengthLoss = strengthLoss;
            entityProperty.affectEnemyStrength = true;
            entityProperty.affectEnemyStrengthEot = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                state.playerDoDamageToEnemy(enemy, damage, this);
                enemy.applyDebuff(state, DebuffType.LOSE_STRENGTH_EOT, strengthLoss);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Crush Under (Common) - 1 energy, Attack
    //   Effect: Deal 7 damage to ALL enemies. All enemies lose 1 Strength this turn.
    //   Upgraded Effect: Deal 8 damage to ALL enemies. All enemies lose 2 Strength this turn.
    // TODO CHANGED: Crush Under (Common) - 1 energy, Attack
    //   Effect: Deal 8 damage to ALL enemies. All enemies lose 1 Strength this turn.
    //   Upgraded Effect: Deal 9 damage to ALL enemies. All enemies lose 2 Strength this turn.
    public static class CrushUnder extends _CrushUnderT {
        public CrushUnder() {
            super("Crush Under", 7, 1);
        }
    }

    public static class CrushUnderP extends _CrushUnderT {
        public CrushUnderP() {
            super("Crush Under+", 8, 2);
        }
    }

    private static abstract class _GatherLightT extends Card {
        private final int block;

        public _GatherLightT(String cardName, int block) {
            super(cardName, Card.SKILL, 1, Card.COMMON);
            this.block = block;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.gainStar(1);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Gather Light (Common) - 1 energy, Skill
    //   Effect: Gain 8 Block. Gain star.
    //   Upgraded Effect: Gain 11 Block. Gain star.
    public static class GatherLight extends _GatherLightT {
        public GatherLight() {
            super("Gather Light", 8);
        }
    }

    public static class GatherLightP extends _GatherLightT {
        public GatherLightP() {
            super("Gather Light+", 11);
        }
    }

    private static abstract class _GlitterstreamT extends Card {
        private final int block;
        private final int nextBlock;

        public _GlitterstreamT(String cardName, int block, int nextBlock) {
            super(cardName, Card.SKILL, 2, Card.COMMON);
            this.block = block;
            this.nextBlock = nextBlock;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.playerGainBlockNextTurn(nextBlock);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerBlockNextTurnCounter(this);
        }
    }

    // Glitterstream (Common) - 2 energy, Skill
    //   Effect: Gain 11 Block. Next turn, gain 5 Block.
    //   Upgraded Effect: Gain 13 Block. Next turn, gain 7 Block.
    public static class Glitterstream extends _GlitterstreamT {
        public Glitterstream() {
            super("Glitterstream", 11, 5);
        }
    }

    public static class GlitterstreamP extends _GlitterstreamT {
        public GlitterstreamP() {
            super("Glitterstream+", 13, 7);
        }
    }

    private static abstract class _GlowT extends Card {
        private final int stars;

        public _GlowT(String cardName, int stars) {
            super(cardName, Card.SKILL, 1, Card.COMMON);
            this.stars = stars;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.gainStar(stars);
            state.draw(1);
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerDrawNextTurnCounter(this);
        }
    }

    // Glow (Common) - 1 energy, Skill
    //   Effect: Gain star. Draw 1 card. Next turn, draw 1 card
    //   Upgraded Effect: Gain 2 star. Draw 1 card. Next turn, draw 1 card
    // TODO CHANGED: Glow (Common) - 1 energy, Skill
    //   Effect: Gain star. Draw 1 card. Next turn, draw 1 card.
    //   Upgraded Effect: Gain 2 star. Draw 1 card. Next turn, draw 1 card.
    public static class Glow extends _GlowT {
        public Glow() {
            super("Glow", 1);
        }
    }

    public static class GlowP extends _GlowT {
        public GlowP() {
            super("Glow+", 2);
        }
    }

    private static abstract class _GuidingStarT extends Card {
        private final int drawCount;

        public _GuidingStarT(String cardName, int dmg, int drawCount) {
            super(cardName, Card.ATTACK, 1, Card.COMMON);
            damage = dmg;
            this.drawCount = drawCount;
            this.starCost = 2;
            entityProperty.selectEnemy = true;
            entityProperty.hasStarCost = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            state.draw(drawCount);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Guiding Star (Common) - 1 energy, 2 star, Attack
    //   Effect: Deal 12 damage. Draw 2 cards.
    //   Upgraded Effect: Deal 13 damage. Draw 3 cards.
    // TODO CHANGED: Guiding Star (Common) - 1 energy, 1 star, Attack
    //   Effect: Deal 12 damage. Next turn, draw 2 cards.
    //   Upgraded Effect: Deal 13 damage. Next turn, draw 3 cards.
    public static class GuidingStar extends _GuidingStarT {
        public GuidingStar() {
            super("Guiding Star", 12, 2);
        }
    }

    public static class GuidingStarP extends _GuidingStarT {
        public GuidingStarP() {
            super("Guiding Star+", 13, 3);
        }
    }

    private static abstract class _HiddenCacheT extends Card {
        private final int nextStar;

        public _HiddenCacheT(String cardName, int nextStar) {
            super(cardName, Card.SKILL, 1, Card.COMMON);
            this.nextStar = nextStar;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.gainStar(1);
            state.getCounterForWrite()[counterIdx] += nextStar;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerStarNextTurnCounter(this);
        }
    }

    // Hidden Cache (Common) - 1 energy, Skill
    //   Effect: Gain star. Next turn, gain 3 star.
    //   Upgraded Effect: Gain star. Next turn, gain 4 star.
    public static class HiddenCache extends _HiddenCacheT {
        public HiddenCache() {
            super("Hidden Cache", 3);
        }
    }

    public static class HiddenCacheP extends _HiddenCacheT {
        public HiddenCacheP() {
            super("Hidden Cache+", 4);
        }
    }

    private static abstract class _KnowThyPlaceT extends Card {
        public _KnowThyPlaceT(String cardName, boolean exhaust) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.exhaustWhenPlayed = exhaust;
            entityProperty.selectEnemy = true;
            entityProperty.weakEnemy = true;
            entityProperty.vulnEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getEnemiesForWrite().getForWrite(idx).applyDebuff(state, DebuffType.WEAK, 1);
            state.getEnemiesForWrite().getForWrite(idx).applyDebuff(state, DebuffType.VULNERABLE, 1);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Know Thy Place (Common) - 0 energy, Skill
    //   Effect: Apply 1 Weak. Apply 1 Vulnerable. Exhaust.
    //   Upgraded Effect: Apply 1 Weak. Apply 1 Vulnerable.
    public static class KnowThyPlace extends _KnowThyPlaceT {
        public KnowThyPlace() {
            super("Know Thy Place", true);
        }
    }

    public static class KnowThyPlaceP extends _KnowThyPlaceT {
        public KnowThyPlaceP() {
            super("Know Thy Place+", false);
        }
    }

    private static abstract class _PatterT extends Card {
        private final int block;
        private final int vigor;

        public _PatterT(String cardName, int block, int vigor) {
            super(cardName, Card.SKILL, 1, Card.COMMON);
            this.block = block;
            this.vigor = vigor;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.getCounterForWrite()[state.properties.vigorCounterIdx] += vigor;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerVigorCounter(this);
        }
    }

    // Patter (Common) - 1 energy, Skill
    //   Effect: Gain 8 Block. Gain 2 Vigor.
    //   Upgraded Effect: Gain 10 Block. Gain 3 Vigor.
    public static class Patter extends _PatterT {
        public Patter() {
            super("Patter", 8, 2);
        }
    }

    public static class PatterP extends _PatterT {
        public PatterP() {
            super("Patter+", 10, 3);
        }
    }

    private static abstract class _PhotonCutT extends Card {
        private final int drawCount;

        public _PhotonCutT(String cardName, int dmg, int drawCount) {
            super(cardName, Card.ATTACK, 1, Card.COMMON);
            damage = dmg;
            this.drawCount = drawCount;
            entityProperty.selectEnemy = true;
            entityProperty.selectFromHand = true;
            entityProperty.putCardOnTopDeck = true;
            selectFromHandLater = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.actionCtx == GameActionCtx.PLAY_CARD || state.actionCtx == GameActionCtx.SELECT_ENEMY) {
                state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
                state.draw(drawCount);
                return GameActionCtx.SELECT_CARD_HAND;
            } else {
                state.removeCardFromHand(idx);
                state.addCardOnTopOfDeck(idx);
                return GameActionCtx.PLAY_CARD;
            }
        }
    }

    // Photon Cut (Common) - 1 energy, Attack
    //   Effect: Deal 10 damage. Draw 1 card. Put 1 card from your Hand on top of your Draw Pile.
    //   Upgraded Effect: Deal 13 damage. Draw 2 cards. Put 1 card from your Hand on top of your Draw Pile.
    public static class PhotonCut extends _PhotonCutT {
        public PhotonCut() {
            super("Photon Cut", 10, 1);
        }
    }

    public static class PhotonCutP extends _PhotonCutT {
        public PhotonCutP() {
            super("Photon Cut+", 13, 2);
        }
    }

    private static abstract class _RefineBladeT extends Card {
        private final int forgeAmount;

        public _RefineBladeT(String cardName, int forgeAmount) {
            super(cardName, Card.SKILL, 1, Card.COMMON);
            this.forgeAmount = forgeAmount;
            entityProperty.canForge = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.forge(forgeAmount);
            state.getCounterForWrite()[counterIdx] += 1;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerEnergyNextTurnCounter(state, this);
        }
    }

    // Refine Blade (Common) - 1 energy, Skill
    //   Effect: Forge 9. Next turn, gain energy.
    //   Upgraded Effect: Forge 13. Next turn, gain energy.
    // TODO CHANGED: Refine Blade (Common) - 1 energy, Skill
    //   Effect: Forge 8. Next turn, gain energy.
    //   Upgraded Effect: Forge 12. Next turn, gain energy.
    public static class RefineBlade extends _RefineBladeT {
        public RefineBlade() {
            super("Refine Blade", 9);
        }
    }

    public static class RefineBladeP extends _RefineBladeT {
        public RefineBladeP() {
            super("Refine Blade+", 13);
        }
    }

    private static abstract class _SolarStrikeT extends Card {
        private final int stars;

        public _SolarStrikeT(String cardName, int dmg, int stars) {
            super(cardName, Card.ATTACK, 1, Card.COMMON);
            damage = dmg;
            this.stars = stars;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            state.gainStar(stars);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Solar Strike (Common) - 1 energy, Attack
    //   Effect: Deal 9 damage. Gain star.
    //   Upgraded Effect: Deal 10 damage. Gain 2 star.
    public static class SolarStrike extends _SolarStrikeT {
        public SolarStrike() {
            super("Solar Strike", 9, 1);
        }
    }

    public static class SolarStrikeP extends _SolarStrikeT {
        public SolarStrikeP() {
            super("Solar Strike+", 10, 2);
        }
    }

    private static abstract class _SpoilsOfBattleT extends Card {
        private final int forgeAmount;

        public _SpoilsOfBattleT(String cardName, int forgeAmount) {
            super(cardName, Card.SKILL, 1, Card.COMMON);
            this.forgeAmount = forgeAmount;
            entityProperty.canForge = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.forge(forgeAmount);
            state.draw(2);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Spoils of Battle (Common) - 1 energy, Skill
    //   Effect: Forge 5. Draw 2 cards.
    //   Upgraded Effect: Forge 8. Draw 2 cards.
    // TODO CHANGED: Spoils of Battle (Common) - 1 energy, Skill
    //   Effect: Forge 6. Draw 2 cards.
    //   Upgraded Effect: Forge 9. Draw 2 cards.
    public static class SpoilsOfBattle extends _SpoilsOfBattleT {
        public SpoilsOfBattle() {
            super("Spoils of Battle", 5);
        }
    }

    public static class SpoilsOfBattleP extends _SpoilsOfBattleT {
        public SpoilsOfBattleP() {
            super("Spoils of Battle+", 8);
        }
    }

    private static abstract class _WroughtInWarT extends Card {
        private final int forgeAmount;

        public _WroughtInWarT(String cardName, int dmg, int forgeAmount) {
            super(cardName, Card.ATTACK, 1, Card.COMMON);
            damage = dmg;
            this.forgeAmount = forgeAmount;
            entityProperty.selectEnemy = true;
            entityProperty.canForge = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            state.forge(forgeAmount);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Wrought in War (Common) - 1 energy, Attack
    //   Effect: Deal 7 damage. Forge 7.
    //   Upgraded Effect: Deal 9 damage. Forge 9.
    public static class WroughtInWar extends _WroughtInWarT {
        public WroughtInWar() {
            super("Wrought in War", 7, 7);
        }
    }

    public static class WroughtInWarP extends _WroughtInWarT {
        public WroughtInWarP() {
            super("Wrought in War+", 9, 9);
        }
    }

    // **************************************************************************************************
    // ********************************************* Uncommon *********************************************
    // **************************************************************************************************

    private static abstract class _AlignmentT extends Card {
        private final int energyGain;

        public _AlignmentT(String cardName, int energyGain) {
            super(cardName, Card.SKILL, 0, Card.UNCOMMON);
            this.energyGain = energyGain;
            this.starCost = 3;
            entityProperty.hasStarCost = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.gainEnergy(energyGain);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Alignment (Uncommon) - 0 energy, 3 star, Skill
    //   Effect: Gain 2 energy.
    //   Upgraded Effect: Gain 3 energy.
    // TODO CHANGED: Alignment (Uncommon) - 0 energy, 2 star, Skill
    //   Effect: Gain 2 energy.
    //   Upgraded Effect: Gain 3 energy.
    public static class Alignment extends _AlignmentT {
        public Alignment() {
            super("Alignment", 2);
        }
    }

    public static class AlignmentP extends _AlignmentT {
        public AlignmentP() {
            super("Alignment+", 3);
        }
    }

    private static abstract class _BlackHoleT extends Card {
        private final int dmg;

        public _BlackHoleT(String cardName, int dmg) {
            super(cardName, Card.POWER, 1, Card.UNCOMMON);
            this.dmg = dmg;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += dmg;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("BlackHole", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 10.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnStarChangeHandler("BlackHole", new OnStarChangeHandler() {
                @Override public void handle(GameState state, int amount) {
                    int totalDmg = state.getCounterForRead()[counterIdx];
                    if (totalDmg > 0) {
                        for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                            state.playerDoNonAttackDamageToEnemy(enemy, totalDmg, true);
                        }
                    }
                }
            });
        }
    }

    // Black Hole (Uncommon) - 1 energy, Power
    //   Effect: Whenever you spend or gain star, deal 3 damage to ALL enemies.
    //   Upgraded Effect: Whenever you spend or gain star, deal 4 damage to ALL enemies.
    public static class BlackHole extends _BlackHoleT {
        public BlackHole() {
            super("Black Hole", 3);
        }
    }

    public static class BlackHoleP extends _BlackHoleT {
        public BlackHoleP() {
            super("Black Hole+", 4);
        }
    }

    private static abstract class _BulwarkT extends Card {
        private final int block;
        private final int forgeAmount;

        public _BulwarkT(String cardName, int block, int forgeAmount) {
            super(cardName, Card.SKILL, 2, Card.UNCOMMON);
            this.block = block;
            this.forgeAmount = forgeAmount;
            entityProperty.canForge = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.forge(forgeAmount);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Bulwark (Uncommon) - 2 energy, Skill
    //   Effect: Gain 12 Block. Forge 10.
    //   Upgraded Effect: Gain 15 Block. Forge 13.
    public static class Bulwark extends _BulwarkT {
        public Bulwark() {
            super("Bulwark", 12, 10);
        }
    }

    public static class BulwarkP extends _BulwarkT {
        public BulwarkP() {
            super("Bulwark+", 15, 13);
        }
    }

    private static abstract class _ChargeT extends Card {
        public _ChargeT(String cardName) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            entityProperty.selectFromDeck = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            // TODO: hmm frozen eye
            var deck = state.getDeckArrForRead();
            for (int i = 0; i < state.getNumCardsInDeck(); i++) {
                if (deck[i] == idx) {
                    state.removeCardFromDeckByPosition(i);
                }
            }
            state.getCounterForWrite()[counterIdx]++;
            if (state.getCounterForWrite()[counterIdx] >= 2) {
                for (int i = 0; i < state.getCounterForWrite()[counterIdx]; i++) {
                    state.addCardToDeckRandom(state.createCard(generatedCardIdx));
                }
                return GameActionCtx.PLAY_CARD;
            }
            return GameActionCtx.SELECT_CARD_DECK;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Charge", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 2.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
        }
    }

    // CHARGE!! (Uncommon) - 1 energy, Skill
    //   Effect: Choose 2 cards in your Draw Pile to Transform into Minion Dive Bomb.
    //   Upgraded Effect: Choose 2 cards in your Draw Pile to Transform into Minion Dive Bomb+.
    // TODO CHANGED: CHARGE!! (Uncommon) - 1 energy, Skill
    //   Effect: Choose 2 cards in your Draw Pile to Transform into Minion Dive Bombs.
    //   Upgraded Effect: Choose 2 cards in your Draw Pile to Transform into Minion Dive Bombs+.
    public static class Charge extends _ChargeT {
        public Charge() {
            super("CHARGE!!");
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardColorless2.MinionDiveBomb());
        }
    }

    public static class ChargeP extends _ChargeT {
        public ChargeP() {
            super("CHARGE!!+");
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardColorless2.MinionDiveBombP());
        }
    }

    private static abstract class _ChildOfTheStarsT extends Card {
        private final int blockPerStar;

        public _ChildOfTheStarsT(String cardName, int blockPerStar) {
            super(cardName, Card.POWER, 1, Card.UNCOMMON);
            this.blockPerStar = blockPerStar;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += blockPerStar;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("ChildOfTheStars", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 10.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnStarChangeHandler("ChildOfTheStars", new OnStarChangeHandler() {
                @Override public void handle(GameState state, int amount) {
                    int blockPerStarAmt = state.getCounterForRead()[counterIdx];
                    if (blockPerStarAmt > 0 && amount < 0) {
                        state.playerGainBlockNotFromCardPlay(blockPerStarAmt * (-amount));
                    }
                }
            });
        }
    }

    // Child of the Stars (Uncommon) - 1 energy, Power
    //   Effect: Whenever you spend star, gain 2 Block for each star spent.
    //   Upgraded Effect: Whenever you spend star, gain 3 Block for each star spent.
    public static class ChildOfTheStars extends _ChildOfTheStarsT {
        public ChildOfTheStars() {
            super("Child of the Stars", 2);
        }
    }

    public static class ChildOfTheStarsP extends _ChildOfTheStarsT {
        public ChildOfTheStarsP() {
            super("Child of the Stars+", 3);
        }
    }

    private static abstract class _ConquerorT extends Card {
        private final int forgeAmount;

        public _ConquerorT(String cardName, int forgeAmount) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            this.forgeAmount = forgeAmount;
            entityProperty.canForge = true;
            entityProperty.selectEnemy = true;
            entityProperty.conquerorEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.forge(forgeAmount);
            state.getEnemiesForWrite().getForWrite(idx).applyDebuff(state, DebuffType.CONQUEROR, 1);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Conqueror (Uncommon) - 1 energy, Skill
    //   Effect: Forge 3. Sovereign Blade deals double damage to the enemy this turn.
    //   Upgraded Effect: Forge 5. Sovereign Blade deals double damage to the enemy this turn.
    public static class Conqueror extends _ConquerorT {
        public Conqueror() {
            super("Conqueror", 3);
        }
    }

    public static class ConquerorP extends _ConquerorT {
        public ConquerorP() {
            super("Conqueror+", 5);
        }
    }

    private static abstract class _ConvergenceT extends Card {
        private final int starAmount;
        private final GameProperties.LocalCounterRegistrant energyRegistrant = new GameProperties.LocalCounterRegistrant();
        private final GameProperties.LocalCounterRegistrant starRegistrant = new GameProperties.LocalCounterRegistrant();

        public _ConvergenceT(String cardName, int starAmount) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            this.starAmount = starAmount;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[energyRegistrant.getCounterIdx(state.properties)] += 1;
            state.getCounterForWrite()[starRegistrant.getCounterIdx(state.properties)] += starAmount;
            state.getCounterForWrite()[counterIdx] += 1;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerEnergyNextTurnCounter(state, energyRegistrant);
            state.properties.registerStarNextTurnCounter(starRegistrant);
            state.properties.registerRetainHandCounter(this);
        }
    }

    // No need to implement Constellation: Multiplayer

    // Convergence (Uncommon) - 1 energy, Skill
    //   Effect: Next turn, gain energy and star. Retain your Hand this turn.
    //   Upgraded Effect: Next turn, gain energy and 2 star. Retain your Hand this turn.
    public static class Convergence extends _ConvergenceT {
        public Convergence() {
            super("Convergence", 1);
        }
    }

    public static class ConvergenceP extends _ConvergenceT {
        public ConvergenceP() {
            super("Convergence+", 2);
        }
    }

    private static abstract class _DevastateT extends Card {
        public _DevastateT(String cardName, int dmg) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
            damage = dmg;
            this.starCost = 4;
            entityProperty.hasStarCost = true;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Devastate (Uncommon) - 1 energy, 4 star, Attack
    //   Effect: Deal 30 damage.
    //   Upgraded Effect: Deal 40 damage.
    // TODO CHANGED: Devastate (Uncommon) - 1 energy, 4 star, Attack
    //   Effect: Deal 35 damage.
    //   Upgraded Effect: Deal 45 damage.
    public static class Devastate extends _DevastateT {
        public Devastate() {
            super("Devastate", 30);
        }
    }

    public static class DevastateP extends _DevastateT {
        public DevastateP() {
            super("Devastate+", 40);
        }
    }

    private static abstract class _FurnaceT extends Card {
        private final int forgeAmount;

        public _FurnaceT(String cardName, int forgeAmount) {
            super(cardName, Card.POWER, 1, Card.UNCOMMON);
            this.forgeAmount = forgeAmount;
            entityProperty.canForge = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += forgeAmount;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Furnace", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 20.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addStartOfTurnHandler("Furnace", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.getCounterForRead()[counterIdx] > 0) {
                        state.forge(state.getCounterForRead()[counterIdx]);
                    }
                }
            });
        }
    }

    // Furnace (Uncommon) - 1 energy, Power
    //   Effect: At the start of your turn, Forge 5.
    //   Upgraded Effect: At the start of your turn, Forge 7.
    public static class Furnace extends _FurnaceT {
        public Furnace() {
            super("Furnace", 5);
        }
    }

    public static class FurnaceP extends _FurnaceT {
        public FurnaceP() {
            super("Furnace+", 7);
        }
    }

    private static abstract class _GammaBlastT extends Card {
        public _GammaBlastT(String cardName, int dmg) {
            super(cardName, Card.ATTACK, 0, Card.UNCOMMON);
            damage = dmg;
            this.starCost = 3;
            entityProperty.hasStarCost = true;
            entityProperty.selectEnemy = true;
            entityProperty.weakEnemy = true;
            entityProperty.vulnEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            enemy.applyDebuff(state, DebuffType.WEAK, 2);
            enemy.applyDebuff(state, DebuffType.VULNERABLE, 2);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Gamma Blast (Uncommon) - 0 energy, 3 star, Attack
    //   Effect: Deal 13 damage. Apply 2 Weak. Apply 2 Vulnerable.
    //   Upgraded Effect: Deal 18 damage. Apply 2 Weak. Apply 2 Vulnerable.
    public static class GammaBlast extends _GammaBlastT {
        public GammaBlast() {
            super("Gamma Blast", 13);
        }
    }

    public static class GammaBlastP extends _GammaBlastT {
        public GammaBlastP() {
            super("Gamma Blast+", 18);
        }
    }

    private static abstract class _GlimmerT extends Card {
        private final int drawCount;

        public _GlimmerT(String cardName, int drawCount) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            this.drawCount = drawCount;
            entityProperty.selectFromHand = true;
            entityProperty.putCardOnTopDeck = true;
            selectFromHandLater = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.actionCtx == GameActionCtx.PLAY_CARD) {
                state.draw(drawCount);
                return state.getNumCardsInHand() > 0 ? GameActionCtx.SELECT_CARD_HAND : GameActionCtx.PLAY_CARD;
            } else {
                state.removeCardFromHand(idx);
                state.addCardOnTopOfDeck(idx);
                return GameActionCtx.PLAY_CARD;
            }
        }
    }

    // Glimmer (Uncommon) - 1 energy, Skill
    //   Effect: Draw 3 cards. Put 1 card from your Hand on top of your Draw Pile.
    //   Upgraded Effect: Draw 4 cards. Put 1 card from your Hand on top of your Draw Pile.
    public static class Glimmer extends _GlimmerT {
        public Glimmer() {
            super("Glimmer", 3);
        }
    }

    public static class GlimmerP extends _GlimmerT {
        public GlimmerP() {
            super("Glimmer+", 4);
        }
    }

    private static abstract class _HegemonyT extends Card {
        private final int energyAmount;

        public _HegemonyT(String cardName, int dmg, int energyAmount) {
            super(cardName, Card.ATTACK, 2, Card.UNCOMMON);
            damage = dmg;
            this.energyAmount = energyAmount;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            state.getCounterForWrite()[counterIdx] += energyAmount;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerEnergyNextTurnCounter(state, this);
        }
    }

    // Hegemony (Uncommon) - 2 energy, Attack
    //   Effect: Deal 15 damage. Next turn, gain 2 energy.
    //   Upgraded Effect: Deal 18 damage. Next turn, gain 3 energy.
    public static class Hegemony extends _HegemonyT {
        public Hegemony() {
            super("Hegemony", 15, 2);
        }
    }

    public static class HegemonyP extends _HegemonyT {
        public HegemonyP() {
            super("Hegemony+", 18, 3);
        }
    }

    private static abstract class _KinglyKickT extends Card {
        final int defaultCost;

        public _KinglyKickT(String cardName, int cost, int dmg) {
            super(cardName, Card.ATTACK, cost, Card.UNCOMMON);
            damage = dmg;
            this.defaultCost = cost;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Kingly Kick (Uncommon) - 4 energy, Attack
    //   Effect: Deal 27 damage. Whenever you draw this card, reduce its cost by 1.
    //   Upgraded Effect: Deal 35 damage. Whenever you draw this card, reduce its cost by 1.
    public static class KinglyKick extends _KinglyKickT {
        public KinglyKick() {
            this(4);
        }

        public KinglyKick(int cost) {
            super("Kingly Kick (" + cost + ")", cost, 27);
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            var c = new ArrayList<Card>();
            for (int i = defaultCost - 1; i >= 0; i--) {
                c.add(new KinglyKick(i));
            }
            return c;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            if (state.properties.kinglyKickTransformIndexes == null) {
                state.properties.kinglyKickTransformIndexes = new int[state.properties.cardDict.length];
                Arrays.fill(state.properties.kinglyKickTransformIndexes, -1);
                for (int i = 0; i < state.properties.cardDict.length; i++) {
                    var base = state.properties.cardDict[i].getBaseCard();
                    if (base instanceof KinglyKick kk && kk.defaultCost > 0) {
                        state.properties.kinglyKickTransformIndexes[i] = state.properties.findCardIndex(new KinglyKick(kk.defaultCost - 1));
                    }
                }
            }
            state.properties.addOnCardDrawnHandler("KinglyKick", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    int newCardIdx = state.properties.kinglyKickTransformIndexes[cardIdx];
                    if (newCardIdx >= 0) {
                        for (int i = state.handArrLen - 1; i >= 0; i--) {
                            if (state.handArr[i] == cardIdx) {
                                state.getHandArrForWrite()[i] = (short) newCardIdx;
                                break;
                            }
                        }
                    }
                }
            });
        }
    }

    public static class KinglyKickP extends _KinglyKickT {
        public KinglyKickP() {
            this(4);
        }

        public KinglyKickP(int cost) {
            super("Kingly Kick+ (" + cost + ")", cost, 35);
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            var c = new ArrayList<Card>();
            for (int i = defaultCost - 1; i >= 0; i--) {
                c.add(new KinglyKickP(i));
            }
            return c;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            if (state.properties.kinglyKickPTransformIndexes == null) {
                state.properties.kinglyKickPTransformIndexes = new int[state.properties.cardDict.length];
                Arrays.fill(state.properties.kinglyKickPTransformIndexes, -1);
                for (int i = 0; i < state.properties.cardDict.length; i++) {
                    var base = state.properties.cardDict[i].getBaseCard();
                    if (base instanceof KinglyKickP kk && kk.defaultCost > 0) {
                        state.properties.kinglyKickPTransformIndexes[i] = state.properties.findCardIndex(new KinglyKickP(kk.defaultCost - 1));
                    }
                }
            }
            state.properties.addOnCardDrawnHandler("KinglyKickP", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    int newCardIdx = state.properties.kinglyKickPTransformIndexes[cardIdx];
                    if (newCardIdx >= 0) {
                        for (int i = state.handArrLen - 1; i >= 0; i--) {
                            if (state.handArr[i] == cardIdx) {
                                state.getHandArrForWrite()[i] = (short) newCardIdx;
                                break;
                            }
                        }
                    }
                }
            });
        }
    }

    // Kingly Punch (Uncommon) - 1 energy, Attack
    //   Effect: Deal 8 damage. Whenever you draw this card, increase its damage by 4 this combat.
    //   Upgraded Effect: Deal 10 damage. Whenever you draw this card, increase its damage by 6 this combat.
    public static class KinglyPunch extends Card {
        public KinglyPunch() {
            this(8);
        }

        public KinglyPunch(int dmg) {
            super("Kingly Punch (" + dmg + ")", Card.ATTACK, 1, Card.UNCOMMON);
            damage = dmg;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            var c = new ArrayList<Card>();
            for (int i = damage + 4; i <= properties.kinglyPunchLimit; i += 4) {
                c.add(new KinglyPunch(i));
            }
            return c;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            if (state.properties.kinglyPunchTransformIndexes == null) {
                state.properties.kinglyPunchTransformIndexes = new int[state.properties.cardDict.length];
                Arrays.fill(state.properties.kinglyPunchTransformIndexes, -1);
                for (int i = 0; i < state.properties.cardDict.length; i++) {
                    var base = state.properties.cardDict[i].getBaseCard();
                    if (base instanceof KinglyPunch kp && kp.damage < state.properties.kinglyPunchLimit) {
                        state.properties.kinglyPunchTransformIndexes[i] = state.properties.findCardIndex(new KinglyPunch(kp.damage + 4));
                    }
                }
            }
            state.properties.addOnCardDrawnHandler("KinglyPunch", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    int newCardIdx = state.properties.kinglyPunchTransformIndexes[cardIdx];
                    if (newCardIdx >= 0) {
                        for (int i = state.handArrLen - 1; i >= 0; i--) {
                            if (state.handArr[i] == cardIdx) {
                                state.getHandArrForWrite()[i] = (short) newCardIdx;
                                break;
                            }
                        }
                    }
                }
            });
        }
    }

    public static class KinglyPunchP extends Card {
        public KinglyPunchP() {
            this(10);
        }

        public KinglyPunchP(int dmg) {
            super("Kingly Punch+ (" + dmg + ")", Card.ATTACK, 1, Card.UNCOMMON);
            damage = dmg;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            var c = new ArrayList<Card>();
            for (int i = damage + 6; i <= properties.kinglyPPunchLimit; i += 6) {
                c.add(new KinglyPunchP(i));
            }
            return c;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            if (state.properties.kinglyPPunchTransformIndexes == null) {
                state.properties.kinglyPPunchTransformIndexes = new int[state.properties.cardDict.length];
                Arrays.fill(state.properties.kinglyPPunchTransformIndexes, -1);
                for (int i = 0; i < state.properties.cardDict.length; i++) {
                    var base = state.properties.cardDict[i].getBaseCard();
                    if (base instanceof KinglyPunchP kp && kp.damage < state.properties.kinglyPPunchLimit) {
                        state.properties.kinglyPPunchTransformIndexes[i] = state.properties.findCardIndex(new KinglyPunchP(kp.damage + 6));
                    }
                }
            }
            state.properties.addOnCardDrawnHandler("KinglyPunchP", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    int newCardIdx = state.properties.kinglyPPunchTransformIndexes[cardIdx];
                    if (newCardIdx >= 0) {
                        for (int i = state.handArrLen - 1; i >= 0; i--) {
                            if (state.handArr[i] == cardIdx) {
                                state.getHandArrForWrite()[i] = (short) newCardIdx;
                                break;
                            }
                        }
                    }
                }
            });
        }
    }

    private static abstract class _KnockoutBlowT extends Card {
        public _KnockoutBlowT(String cardName, int dmg) {
            super(cardName, Card.ATTACK, 3, Card.UNCOMMON);
            damage = dmg;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            if (state.getEnemiesForRead().get(idx).getHealth() <= 0) {
                state.gainStar(5);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Knockout Blow (Uncommon) - 3 energy, Attack
    //   Effect: Deal 30 damage. If this kills an enemy, gain 5 star.
    //   Upgraded Effect: Deal 38 damage. If this kills an enemy, gain 5 star.
    public static class KnockoutBlow extends _KnockoutBlowT {
        public KnockoutBlow() {
            super("Knockout Blow", 30);
        }
    }

    public static class KnockoutBlowP extends _KnockoutBlowT {
        public KnockoutBlowP() {
            super("Knockout Blow+", 38);
        }
    }

    // No need to implement Largesse: Multiplayer

    private static abstract class _LunarBlastT extends Card {
        public _LunarBlastT(String cardName, int dmgPerSkill) {
            super(cardName, Card.ATTACK, 0, Card.UNCOMMON);
            damage = dmgPerSkill;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (int i = 0; i < state.getCounterForRead()[state.properties.skillsPlayedThisTurnCounterIdx]; i++) {
                state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerSkillsPlayedThisTurnCounter();
        }
    }

    // Lunar Blast (Uncommon) - 0 energy, Attack
    //   Effect: Deal 4 damage for each Skill already played this turn.
    //   Upgraded Effect: Deal 5 damage for each Skill already played this turn.
    public static class LunarBlast extends _LunarBlastT {
        public LunarBlast() {
            super("Lunar Blast", 4);
        }
    }

    public static class LunarBlastP extends _LunarBlastT {
        public LunarBlastP() {
            super("Lunar Blast+", 5);
        }
    }

    private static abstract class _ManifestAuthorityT extends Card {
        private final int block;
        private final boolean upgraded;

        public _ManifestAuthorityT(String cardName, int block, boolean upgraded) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            this.block = block;
            this.upgraded = upgraded;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            if ((upgraded && !canGenerateUpgradedColorlessCards(state.properties)) ||
                    (!upgraded && !canGenerateColorlessCards(state.properties))) {
                return GameActionCtx.PLAY_CARD;
            }
            state.setIsStochastic();
            int randomIdx = state.getSearchRandomGen().nextInt(generatedCardIdxes.length, RandomGenCtx.RandomCardGen, new Tuple<>(state, generatedCardIdxes));
            state.addCardToHand(state.createCard(generatedCardIdxes[randomIdx]));
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return getPossibleColorlessCards(properties, upgraded);
        }
    }

    // Manifest Authority (Uncommon) - 1 energy, Skill
    //   Effect: Gain 7 Block. Add 1 random Colorless card into your Hand.
    //   Upgraded Effect: Gain 8 Block. Add 1 random Upgraded Colorless card into your Hand.
    public static class ManifestAuthority extends _ManifestAuthorityT {
        public ManifestAuthority() {
            super("Manifest Authority", 7, false);
        }
    }

    public static class ManifestAuthorityP extends _ManifestAuthorityT {
        public ManifestAuthorityP() {
            super("Manifest Authority+", 8, true);
        }
    }

    private static abstract class _MonologueT extends Card {
        public _MonologueT(String cardName, boolean retain) {
            super(cardName, Card.SKILL, 0, Card.UNCOMMON);
            this.retain = retain;
            entityProperty.changePlayerStrength = true;
            entityProperty.changePlayerStrengthEot = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Monologue", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardPlayedHandler("Monologue", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    int n = state.getCounterForRead()[counterIdx];
                    if (n > 0) {
                        state.playerGainStrength(n);
                        state.getPlayerForWrite().applyDebuff(state, DebuffType.LOSE_STRENGTH_EOT, n);
                    }
                }
            });
            state.properties.addStartOfTurnHandler("Monologue", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.getCounterForWrite()[counterIdx] = 0;
                }
            });
        }
    }

    // Monologue (Uncommon) - 0 energy, Skill
    //   Effect: Whenever you play a card this turn, gain 1 Strength this turn.
    //   Upgraded Effect: Retain. Whenever you play a card this turn, gain 1 Strength this turn.
    public static class Monologue extends _MonologueT {
        public Monologue() {
            super("Monologue", false);
        }
    }

    public static class MonologueP extends _MonologueT {
        public MonologueP() {
            super("Monologue+", true);
        }
    }

    private static abstract class _OrbitT extends Card {
        public _OrbitT(String cardName, int cost) {
            super(cardName, Card.POWER, cost, Card.UNCOMMON);
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Orbit", this, 4, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 4.0f;
                    input[idx + 1] = state.getCounterForRead()[counterIdx + 1] / 4.0f;
                    input[idx + 2] = state.getCounterForRead()[counterIdx + 2] / 4.0f;
                    input[idx + 3] = state.getCounterForRead()[counterIdx + 3] / 4.0f;
                    return idx + 4;
                }

                @Override public int getInputLenDelta() {
                    return 4;
                }
            });
            state.properties.addOnEnergySpendHandler("Orbit", new OnEnergySpendHandler() {
                @Override public void handle(GameState state, int energySpent) {
                    int[] counts = new int[4];
                    int total = 0;
                    for (int i = 0; i < 4; i++) {
                        counts[i] = state.getCounterForRead()[counterIdx + i];
                        total += counts[i];
                    }
                    if (total == 0) {
                        return;
                    }

                    int[] nextCounts = new int[4];
                    int gains = 0;
                    for (int i = 0; i < 4; i++) {
                        int carry = i + energySpent;
                        gains += counts[i] * (carry / 4);
                        nextCounts[carry % 4] += counts[i];
                    }
                    for (int i = 0; i < 4; i++) {
                        state.getCounterForWrite()[counterIdx + i] = nextCounts[i];
                    }
                    if (gains != 0) {
                        state.gainEnergy(gains);
                    }
                }
            });
        }
    }

    // Orbit (Uncommon) - 2 energy, Power
    //   Effect: Every 4 energy you spend, gain energy.
    //   Upgraded Effect (1 energy): Every 4 energy you spend, gain energy.
    public static class Orbit extends _OrbitT {
        public Orbit() {
            super("Orbit", 2);
        }
    }

    public static class OrbitP extends _OrbitT {
        public OrbitP() {
            super("Orbit+", 1);
        }
    }

    private static abstract class _PaleBlueDotT extends Card {
        private final int drawCount;
        private final GameProperties.LocalCounterRegistrant drawNextTurnRegistrant = new GameProperties.LocalCounterRegistrant();

        public _PaleBlueDotT(String cardName, int drawCount) {
            super(cardName, Card.POWER, 1, Card.UNCOMMON);
            this.drawCount = drawCount;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += drawCount;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("PaleBlueDot", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 5.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.registerDrawNextTurnCounter(drawNextTurnRegistrant);
            state.properties.registerCardsPlayedThisTurnCounter();
            state.properties.addEndOfTurnHandler("PaleBlueDot", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    int draws = state.getCounterForRead()[counterIdx];
                    if (draws > 0 && state.getCounterForRead()[state.properties.cardsPlayedThisTurnCounterIdx] >= 5) {
                        state.getCounterForWrite()[drawNextTurnRegistrant.getCounterIdx(state.properties)] += draws;
                    }
                }
            });
        }
    }

    // Pale Blue Dot (Uncommon) - 1 energy, Power
    //   Effect: If you play 5 or more cards in a turn, draw 1 card at the start of your next turn.
    //   Upgraded Effect: If you play 5 or more cards in a turn, draw 2 cards at the start of your next turn.
    public static class PaleBlueDot extends _PaleBlueDotT {
        public PaleBlueDot() {
            super("Pale Blue Dot", 1);
        }
    }

    public static class PaleBlueDotP extends _PaleBlueDotT {
        public PaleBlueDotP() {
            super("Pale Blue Dot+", 2);
        }
    }

    private static abstract class _ParryT extends Card {
        private final int block;

        public _ParryT(String cardName, int block) {
            super(cardName, Card.POWER, 1, Card.UNCOMMON);
            this.block = block;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += block;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Parry", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 10.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardPlayedHandler("Parry", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    int n = state.getCounterForRead()[counterIdx];
                    if (n > 0) {
                        var base = state.properties.cardDict[cardIdx].getBaseCard();
                        if (base instanceof CardColorless2.SovereignBlade || base instanceof CardColorless2.SovereignBladeP) {
                            state.playerGainBlockNotFromCardPlay(n);
                        }
                    }
                }
            });
        }
    }

    // Parry (Uncommon) - 1 energy, Power
    //   Effect: Sovereign Blade now gains 10 Block.
    //   Upgraded Effect: Sovereign Blade now gains 14 Block.
    public static class Parry extends _ParryT {
        public Parry() {
            super("Parry", 10);
        }
    }

    public static class ParryP extends _ParryT {
        public ParryP() {
            super("Parry+", 14);
        }
    }

    private static abstract class _ParticleWallT extends Card {
        private final int block;

        public _ParticleWallT(String cardName, int block) {
            super(cardName, Card.SKILL, 0, Card.UNCOMMON);
            this.block = block;
            this.starCost = 2;
            entityProperty.hasStarCost = true;
            this.returnToHandWhenPlay = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Particle Wall (Uncommon) - 0 energy, 2 star, Skill
    //   Effect: Gain 9 Block. Return this card to your Hand.
    //   Upgraded Effect: Gain 12 Block. Return this card to your Hand.
    public static class ParticleWall extends _ParticleWallT {
        public ParticleWall() {
            super("Particle Wall", 9);
        }
    }

    public static class ParticleWallP extends _ParticleWallT {
        public ParticleWallP() {
            super("Particle Wall+", 12);
        }
    }

    private static abstract class _PillarOfCreationT extends Card {
        private final int block;

        public _PillarOfCreationT(String cardName, int block) {
            super(cardName, Card.POWER, 1, Card.UNCOMMON);
            this.block = block;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += block;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("PillarOfCreation", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 10.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardCreationHandler("PillarOfCreation", new OnCardCreationHandler() {
                @Override public void handle(GameState state, int cardIdx) {
                    int n = state.getCounterForRead()[counterIdx];
                    if (n > 0) {
                        state.playerGainBlock(n);
                    }
                }
            });
        }
    }

    // Pillar of Creation (Uncommon) - 1 energy, Power
    //   Effect: Whenever you create a card, gain 3 Block.
    //   Upgraded Effect: Whenever you create a card, gain 4 Block.
    // TODO CHANGED: Pillar of Creation (Uncommon) - 1 energy, Power
    //   Effect: Whenever you create a card, gain 2 Block.
    //   Upgraded Effect: Whenever you create a card, gain 3 Block.
    public static class PillarOfCreation extends _PillarOfCreationT {
        public PillarOfCreation() {
            super("Pillar of Creation", 3);
        }
    }

    public static class PillarOfCreationP extends _PillarOfCreationT {
        public PillarOfCreationP() {
            super("Pillar of Creation+", 4);
        }
    }

    private static abstract class _ProphesizeT extends Card {
        private final int drawCount;

        public _ProphesizeT(String cardName, int drawCount) {
            super(cardName, Card.SKILL, 2, Card.UNCOMMON);
            this.drawCount = drawCount;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.draw(drawCount);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // No need to implement Plot: Multiplayer

    // Prophesize (Uncommon) - 2 energy, Skill
    //   Effect: Draw 6 cards.
    //   Upgraded Effect: Draw 9 cards.
    public static class Prophesize extends _ProphesizeT {
        public Prophesize() {
            super("Prophesize", 6);
        }
    }

    public static class ProphesizeP extends _ProphesizeT {
        public ProphesizeP() {
            super("Prophesize+", 9);
        }
    }

    private static abstract class _QuasarT extends Card {
        private final boolean upgraded;

        public _QuasarT(String cardName, boolean upgraded) {
            super(cardName, Card.SKILL, 0, Card.UNCOMMON);
            this.upgraded = upgraded;
            this.starCost = 2;
            this.exhaustWhenPlayed = true;
            entityProperty.hasStarCost = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if ((upgraded && !canGenerateUpgradedColorlessCards(state.properties)) ||
                    (!upgraded && !canGenerateColorlessCards(state.properties))) {
                return GameActionCtx.PLAY_CARD;
            }
            state.setSelect1OutOf3Idxes(generatedCardIdxes);
            return GameActionCtx.SELECT_CARD_1_OUT_OF_3;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            return getPossibleSelect1OutOf3Cards(gameProperties);
        }

        @Override public List<Card> getPossibleSelect1OutOf3Cards(GameProperties gameProperties) {
            return getPossibleColorlessCards(gameProperties, upgraded);
        }
    }

    // Quasar (Uncommon) - 0 energy, 2 star, Skill
    //   Effect: Choose 1 of 3 random Colorless cards to add into your Hand.
    //   Upgraded Effect: Choose 1 of 3 random Upgraded Colorless cards to add into your Hand.
    public static class Quasar extends _QuasarT {
        public Quasar() {
            super("Quasar", false);
        }
    }

    public static class QuasarP extends _QuasarT {
        public QuasarP() {
            super("Quasar+", true);
        }
    }

    private static abstract class _RadiateT extends Card {
        public _RadiateT(String cardName, int dmgPerStar) {
            super(cardName, Card.ATTACK, 0, Card.UNCOMMON);
            damage = dmgPerStar;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int starGained = state.getCounterForRead()[counterIdx];
            if (starGained > 0) {
                for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                    state.playerDoDamageToEnemy(enemy, getBaseAttackDamage(state), this);
                }
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public int getBaseAttackDamage(GameState state) {
            return damage * state.getCounterForRead()[counterIdx];
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("RadiateStarGained", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 10.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnStarChangeHandler("RadiateStarGained", new OnStarChangeHandler() {
                @Override public void handle(GameState state, int amount) {
                    if (amount > 0) {
                        state.getCounterForWrite()[counterIdx] += amount;
                    }
                }
            });
            state.properties.addStartOfTurnHandler("RadiateStarGained", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.getCounterForWrite()[counterIdx] = 0;
                }
            });
        }
    }

    // Radiate (Uncommon) - 0 energy, Attack
    //   Effect: Deal 3 damage to ALL enemies for each star gained this turn.
    //   Upgraded Effect: Deal 4 damage to ALL enemies for each star gained this turn.
    public static class Radiate extends _RadiateT {
        public Radiate() {
            super("Radiate", 3);
        }
    }

    public static class RadiateP extends _RadiateT {
        public RadiateP() {
            super("Radiate+", 4);
        }
    }

    private static abstract class _ReflectT extends Card {
        private final int block;

        public _ReflectT(String cardName, int block) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            this.block = block;
            this.starCost = 3;
            entityProperty.hasStarCost = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Reflect", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }

                @Override public void onRegister(int cIdx) {
                    state.properties.reflectCounterIdx = cIdx;
                }
            });
            state.properties.addStartOfTurnHandler("Reflect", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.getCounterForRead()[counterIdx] > 0) {
                        state.getCounterForWrite()[counterIdx]--;
                    }
                }
            });
        }
    }

    // Reflect (Uncommon) - 1 energy, 3 star, Skill
    //   Effect: Gain 15 Block. Blocked attack damage is reflected to your attacker this turn.
    //   Upgraded Effect: Gain 20 Block. Blocked attack damage is reflected to your attacker this turn.
    public static class Reflect extends _ReflectT {
        public Reflect() {
            super("Reflect", 15);
        }
    }

    public static class ReflectP extends _ReflectT {
        public ReflectP() {
            super("Reflect+", 20);
        }
    }

    private static abstract class _ResonanceT extends Card {
        private final int playerStrength;

        public _ResonanceT(String cardName, int playerStrength) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            this.playerStrength = playerStrength;
            this.starCost = 3;
            entityProperty.hasStarCost = true;
            entityProperty.changePlayerStrength = true;
            entityProperty.affectEnemyStrength = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainStrength(playerStrength);
            for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                enemy.applyDebuff(state, DebuffType.LOSE_STRENGTH, 1);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Resonance (Uncommon) - 1 energy, 3 star, Skill
    //   Effect: Gain 1 Strength. ALL enemies lose 1 Strength.
    //   Upgraded Effect: Gain 2 Strength. ALL enemies lose 1 Strength.
    // TODO CHANGED: Resonance (Uncommon) - 1 energy, 2 star, Skill
    //   Effect: Gain 1 Strength. ALL enemies lose 1 Strength.
    //   Upgraded Effect: Gain 2 Strength. ALL enemies lose 1 Strength.
    public static class Resonance extends _ResonanceT {
        public Resonance() {
            super("Resonance", 1);
        }
    }

    public static class ResonanceP extends _ResonanceT {
        public ResonanceP() {
            super("Resonance+", 2);
        }
    }

    private static abstract class _RoyalGambleT extends Card {
        public _RoyalGambleT(String cardName, boolean retain) {
            super(cardName, Card.SKILL, 0, Card.UNCOMMON);
            this.starCost = 5;
            this.exhaustWhenPlayed = true;
            this.retain = retain;
            entityProperty.hasStarCost = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.gainStar(9);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Royal Gamble (Uncommon) - 0 energy, 5 star, Skill
    //   Effect: Gain 9 star. Exhaust.
    //   Upgraded Effect: Retain. Gain 9 star. Exhaust.
    public static class RoyalGamble extends _RoyalGambleT {
        public RoyalGamble() {
            super("Royal Gamble", false);
        }
    }

    public static class RoyalGambleP extends _RoyalGambleT {
        public RoyalGambleP() {
            super("Royal Gamble+", true);
        }
    }

    private static abstract class _ShiningStrikeT extends Card {
        public _ShiningStrikeT(String cardName, int dmg) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
            damage = dmg;
            this.returnToTopOfDeckWhenPlay = true;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            state.gainStar(2);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Shining Strike (Uncommon) - 1 energy, Attack
    //   Effect: Deal 8 damage. Gain 2 star. Put this card on top of your Draw Pile.
    //   Upgraded Effect: Deal 11 damage. Gain 2 star. Put this card on top of your Draw Pile.
    public static class ShiningStrike extends _ShiningStrikeT {
        public ShiningStrike() {
            super("Shining Strike", 8);
        }
    }

    public static class ShiningStrikeP extends _ShiningStrikeT {
        public ShiningStrikeP() {
            super("Shining Strike+", 11);
        }
    }

    // Spectrum Shift (Uncommon) - 2 energy, Power
    //   Effect: At the start of your turn, add 1 random Colorless card into your Hand.
    //   Upgraded Effect (1 energy): At the start of your turn, add 1 random Colorless card into your Hand.
    public static class SpectrumShift extends CardColorless._MagnetismT {
        public SpectrumShift() {
            super("Spectrum Shift", 2, Card.UNCOMMON);
        }
    }

    public static class SpectrumShiftP extends CardColorless._MagnetismT {
        public SpectrumShiftP() {
            super("Spectrum Shift+", 1, Card.UNCOMMON);
        }
    }

    private static abstract class _StardustT extends Card {
        public _StardustT(String cardName, int dmg) {
            super(cardName, Card.ATTACK, 0, Card.UNCOMMON);
            damage = dmg;
            isXStarCost = true;
            entityProperty.hasStarCost = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (starUsed > 0) {
                for (int i = 0; i < starUsed; i++) {
                    int enemyIdx = GameStateUtils.getRandomEnemyIdx(state, RandomGenCtx.RandomEnemyGeneral);
                    if (enemyIdx < 0) break;
                    state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(enemyIdx), damage, this);
                }
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Stardust (Uncommon) - X energy, X star, Attack
    //   Effect: Deal 5 damage to a random enemy X times.
    //   Upgraded Effect: Deal 7 damage to a random enemy X times.
    public static class Stardust extends _StardustT {
        public Stardust() {
            super("Stardust", 5);
        }
    }

    public static class StardustP extends _StardustT {
        public StardustP() {
            super("Stardust+", 7);
        }
    }

    private static abstract class _SummonForthT extends Card {
        private final int forgeAmount;

        public _SummonForthT(String cardName, int forgeAmount) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            this.forgeAmount = forgeAmount;
            entityProperty.canForge = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (int i = state.deckArrLen - 1; i >= 0; i--) {
                var base = state.properties.cardDict[state.getDeckArrForRead()[i]].getBaseCard();
                if (base instanceof CardColorless2.SovereignBlade || base instanceof CardColorless2.SovereignBladeP) {
                    int foundIdx = state.getDeckArrForRead()[i];
                    state.removeCardFromDeck(foundIdx, false);
                    state.addCardToHand(foundIdx);
                }
            }
            for (int i = state.discardArrLen - 1; i >= 0; i--) {
                var base = state.properties.cardDict[state.getDiscardArrForRead()[i]].getBaseCard();
                if (base instanceof CardColorless2.SovereignBlade || base instanceof CardColorless2.SovereignBladeP) {
                    int foundIdx = state.getDiscardArrForRead()[i];
                    state.removeCardFromDiscard(foundIdx);
                    state.addCardToHand(foundIdx);
                }
            }
            for (int i = state.exhaustArrLen - 1; i >= 0; i--) {
                var base = state.properties.cardDict[state.getExhaustArrForRead()[i]].getBaseCard();
                if (base instanceof CardColorless2.SovereignBlade || base instanceof CardColorless2.SovereignBladeP) {
                    int foundIdx = state.getExhaustArrForRead()[i];
                    state.removeCardFromExhaust(foundIdx);
                    state.addCardToHand(foundIdx);
                }
            }
            state.forge(forgeAmount);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Summon Forth (Uncommon) - 1 energy, Skill
    //   Effect: Forge 8. Put Sovereign Blade into your Hand from anywhere.
    //   Upgraded Effect: Forge 11. Put Sovereign Blade into your Hand from anywhere.
    // TODO CHANGED: Summon Forth (Uncommon) - 1 energy, Skill
    //   Effect: Put Sovereign Blade into your Hand from anywhere. Forge 8.
    //   Upgraded Effect: Put Sovereign Blade into your Hand from anywhere. Forge 11.
    public static class SummonForth extends _SummonForthT {
        public SummonForth() {
            super("Summon Forth", 8);
        }
    }

    public static class SummonForthP extends _SummonForthT {
        public SummonForthP() {
            super("Summon Forth+", 11);
        }
    }

    private static abstract class _SupermassiveT extends Card {
        private final int dmgPerCard;

        public _SupermassiveT(String cardName, int baseDmg, int dmgPerCard) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
            damage = baseDmg;
            this.dmgPerCard = dmgPerCard;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int cardsCreated = state.getCounterForRead()[counterIdx];
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), getBaseAttackDamage(state), this);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public int getBaseAttackDamage(GameState state) {
            return damage + state.getCounterForRead()[counterIdx] * dmgPerCard;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("SupermassiveCreatedCards", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 10.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardCreationHandler("SupermassiveCreatedCards", new OnCardCreationHandler() {
                @Override public void handle(GameState state, int cardIdx) {
                    state.getCounterForWrite()[counterIdx]++;
                }
            });
        }
    }

    // Supermassive (Uncommon) - 1 energy, Attack
    //   Effect: Deal 5 damage. Deals 3 additional damage for each card you created this combat.
    //   Upgraded Effect: Deal 5 damage. Deals 4 additional damage for each card you created this combat.
    public static class Supermassive extends _SupermassiveT {
        public Supermassive() {
            super("Supermassive", 5, 3);
        }
    }

    public static class SupermassiveP extends _SupermassiveT {
        public SupermassiveP() {
            super("Supermassive+", 5, 4);
        }
    }

    private static abstract class _TerraformingT extends Card {
        private final int vigor;

        public _TerraformingT(String cardName, int vigor) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            this.vigor = vigor;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[state.properties.vigorCounterIdx] += vigor;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerVigorCounter(this);
        }
    }

    // Terraforming (Uncommon) - 1 energy, Skill
    //   Effect: Gain 6 Vigor.
    //   Upgraded Effect: Gain 8 Vigor.
    // TODO CHANGED: Terraforming (Uncommon) - 1 energy, Skill
    //   Effect: Gain 7 Vigor.
    //   Upgraded Effect: Gain 10 Vigor.
    public static class Terraforming extends _TerraformingT {
        public Terraforming() {
            super("Terraforming", 6);
        }
    }

    public static class TerraformingP extends _TerraformingT {
        public TerraformingP() {
            super("Terraforming+", 8);
        }
    }

    // **************************************************************************************************
    // *********************************************  Rare  *********************************************
    // **************************************************************************************************

    private static abstract class _ArsenalT extends Card {
        public _ArsenalT(String cardName, boolean innate) {
            super(cardName, Card.POWER, 1, Card.RARE);
            this.innate = innate;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Arsenal", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardCreationHandler("Arsenal", new OnCardCreationHandler() {
                @Override public void handle(GameState state, int cardIdx) {
                    int strength = state.getCounterForRead()[counterIdx];
                    if (strength > 0) {
                        state.playerGainStrength(strength);
                    }
                }
            });
        }
    }

    // Arsenal (Rare) - 1 energy, Power
    //   Effect: Whenever you create a card, gain 1 Strength.
    //   Upgraded Effect: Innate. Whenever you create a card, gain 1 Strength.
    public static class Arsenal extends _ArsenalT {
        public Arsenal() {
            super("Arsenal", false);
        }
    }

    public static class ArsenalP extends _ArsenalT {
        public ArsenalP() {
            super("Arsenal+", true);
        }
    }

    private static abstract class _BeatIntoShapeT extends Card {
        private final int forgeBase;

        public _BeatIntoShapeT(String cardName, int dmg, int forgeBase) {
            super(cardName, Card.ATTACK, 1, Card.RARE);
            damage = dmg;
            this.forgeBase = forgeBase;
            entityProperty.selectEnemy = true;
            entityProperty.canForge = true;
            entityProperty.needToKeepTrackOfEnemyHitCount = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            int prevHits = enemy.getHitByAttack();
            state.playerDoDamageToEnemy(enemy, damage, this);
            state.forge(forgeBase + forgeBase * prevHits);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Beat into Shape (Rare) - 1 energy, Attack
    //   Effect: Deal 5 damage. Forge 5. Forges an additional 5 for every other time you've hit the enemy this turn.
    //   Upgraded Effect: Deal 7 damage. Forge 7. Forges an additional 7 for every other time you've hit the enemy this turn.
    public static class BeatIntoShape extends _BeatIntoShapeT {
        public BeatIntoShape() {
            super("Beat into Shape", 5, 5);
        }
    }

    public static class BeatIntoShapeP extends _BeatIntoShapeT {
        public BeatIntoShapeP() {
            super("Beat into Shape+", 7, 7);
        }
    }

    private static abstract class _BigBangT extends Card {
        public _BigBangT(String cardName, boolean innate) {
            super(cardName, Card.SKILL, 0, Card.RARE);
            this.exhaustWhenPlayed = true;
            this.innate = innate;
            entityProperty.canForge = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.draw(1);
            state.gainEnergy(1);
            state.gainStar(1);
            state.forge(5);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Big Bang (Rare) - 0 energy, Skill
    //   Effect: Draw 1 card. Gain energy. Gain star. Forge 5. Exhaust.
    //   Upgraded Effect: Innate. Draw 1 card. Gain energy. Gain star. Forge 5. Exhaust.
    public static class BigBang extends _BigBangT {
        public BigBang() {
            super("Big Bang", false);
        }
    }

    public static class BigBangP extends _BigBangT {
        public BigBangP() {
            super("Big Bang+", true);
        }
    }

    private static abstract class _BombardmentT extends Card {
        public _BombardmentT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 3, Card.RARE);
            this.damage = damage;
            this.exhaustWhenPlayed = true;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfTurnHandler("Bombardment", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    for (int i = 0; i < state.exhaustArrLen; i++) {
                        int cardIdx = state.exhaustArr[i];
                        if (state.properties.cardDict[cardIdx].getBaseCard() instanceof _BombardmentT) {
                            state.removeCardFromExhaustByPosition(i);
                            state.addGameActionToEndOfDeque(new PlayCardAction(cardIdx, state, null));
                            i--;
                        }
                    }
                }
            });
        }
    }

    // Bombardment (Rare) - 3 energy, Attack
    //   Effect: Deal 18 damage. At the start of your turn, if this is in your Exhaust Pile, play it. Exhaust.
    //   Upgraded Effect: Deal 24 damage. At the start of your turn, if this is in your Exhaust Pile, play it. Exhaust.
    public static class Bombardment extends _BombardmentT {
        public Bombardment() {
            super("Bombardment", 18);
        }
    }

    public static class BombardmentP extends _BombardmentT {
        public BombardmentP() {
            super("Bombardment+", 24);
        }
    }

    private static abstract class _BundleOfJoyT extends Card {
        private final int numCards;

        public _BundleOfJoyT(String cardName, int numCards) {
            super(cardName, Card.SKILL, 1, Card.RARE);
            this.numCards = numCards;
            this.exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (!canGenerateColorlessCards(state.properties)) {
                return GameActionCtx.PLAY_CARD;
            }
            state.setIsStochastic();
            for (int i = 0; i < numCards; i++) {
                int randomIdx = state.getSearchRandomGen().nextInt(generatedCardIdxes.length, RandomGenCtx.RandomCardGen, new Tuple<>(state, generatedCardIdxes));
                state.addCardToHand(state.createCard(generatedCardIdxes[randomIdx]));
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return getPossibleColorlessCards(properties, false);
        }
    }

    // Bundle of Joy (Rare) - 1 energy, Skill
    //   Effect: Add 3 random Colorless cards into your Hand. Exhaust.
    //   Upgraded Effect: Add 4 random Colorless cards into your Hand. Exhaust.
    public static class BundleOfJoy extends _BundleOfJoyT {
        public BundleOfJoy() {
            super("Bundle of Joy", 3);
        }
    }

    public static class BundleOfJoyP extends _BundleOfJoyT {
        public BundleOfJoyP() {
            super("Bundle of Joy+", 4);
        }
    }

    private static abstract class _CometT extends Card {
        public _CometT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 0, Card.RARE);
            this.damage = damage;
            this.starCost = 5;
            entityProperty.selectEnemy = true;
            entityProperty.hasStarCost = true;
            entityProperty.weakEnemy = true;
            entityProperty.vulnEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            enemy.applyDebuff(state, DebuffType.WEAK, 3);
            enemy.applyDebuff(state, DebuffType.VULNERABLE, 3);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Comet (Rare) - 0 energy, 5 star, Attack
    //   Effect: Deal 33 damage. Apply 3 Weak. Apply 3 Vulnerable.
    //   Upgraded Effect: Deal 44 damage. Apply 3 Weak. Apply 3 Vulnerable.
    public static class Comet extends _CometT {
        public Comet() {
            super("Comet", 33);
        }
    }

    public static class CometP extends _CometT {
        public CometP() {
            super("Comet+", 44);
        }
    }

    private static abstract class _CrashLandingT extends Card {
        public _CrashLandingT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 1, Card.RARE);
            this.damage = damage;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                state.playerDoDamageToEnemy(enemy, damage, this);
            }
            while (state.handArrLen < GameState.HAND_LIMIT) {
                state.addCardToHand(state.createCard(generatedCardIdx));
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardOther2.Debris());
        }
    }

    // Crash Landing (Rare) - 1 energy, Attack
    //   Effect: Deal 21 damage to ALL enemies. Fill your Hand with Debris.
    //   Upgraded Effect: Deal 26 damage to ALL enemies. Fill your Hand with Debris.
    public static class CrashLanding extends _CrashLandingT {
        public CrashLanding() {
            super("Crash Landing", 21);
        }
    }

    public static class CrashLandingP extends _CrashLandingT {
        public CrashLandingP() {
            super("Crash Landing+", 26);
        }
    }

    private static abstract class _DecisionsDecisionsT extends Card {
        private final int numCards;

        public _DecisionsDecisionsT(String cardName, int numCards) {
            super(cardName, Card.SKILL, 0, Card.RARE);
            this.numCards = numCards;
            this.starCost = 6;
            this.exhaustWhenPlayed = true;
            entityProperty.selectFromHand = true;
            entityProperty.hasStarCost = true;
            selectFromHandLater = true;
        }

        @Override public boolean canSelectCard(Card card) {
            return card.cardType == Card.SKILL;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.actionCtx == GameActionCtx.PLAY_CARD) {
                state.draw(numCards);
                for (int i = 0; i < state.handArrLen; i++) {
                    if (state.properties.cardDict[state.handArr[i]].cardType == Card.SKILL) {
                        return GameActionCtx.SELECT_CARD_HAND;
                    }
                }
                return GameActionCtx.PLAY_CARD;
            } else {
                state.removeCardFromHand(idx);
                state.getCounterForWrite()[counterIdx] = 3;
                state.addGameActionToStartOfDeque(new DecisionsDecisionsContinueAction(idx));
                return GameActionCtx.PLAY_CARD;
            }
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("DecisionsDecisions", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }

                @Override public void onRegister(int counterIdx) {
                    state.properties.decisionsDecisionsCounterIdx = counterIdx;
                }
            });
        }
    }

    // Decisions, Decisions (Rare) - 0 energy, 6 star, Skill
    //   Effect: Draw 3 cards. Choose a Skill in your Hand and play it 3 times. Exhaust.
    //   Upgraded Effect: Draw 5 cards. Choose a Skill in your Hand and play it 3 times. Exhaust.
    public static class DecisionsDecisions extends _DecisionsDecisionsT {
        public DecisionsDecisions() {
            super("Decisions, Decisions", 3);
        }
    }

    public static class DecisionsDecisionsP extends _DecisionsDecisionsT {
        public DecisionsDecisionsP() {
            super("Decisions, Decisions+", 5);
        }
    }

    private static abstract class _DyingStarT extends Card {
        public _DyingStarT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 1, Card.RARE);
            this.damage = damage;
            this.starCost = 3;
            this.ethereal = true;
            entityProperty.hasStarCost = true;
            entityProperty.affectEnemyStrength = true;
            entityProperty.affectEnemyStrengthEot = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                state.playerDoDamageToEnemy(enemy, damage, this);
                enemy.applyDebuff(state, DebuffType.LOSE_STRENGTH_EOT, damage);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Dying Star (Rare) - 1 energy, 3 star, Attack
    //   Effect: Ethereal. Deal 9 damage to ALL enemies. ALL enemies lose 9 Strength this turn.
    //   Upgraded Effect: Ethereal. Deal 11 damage to ALL enemies. ALL enemies lose 11 Strength this turn.
    public static class DyingStar extends _DyingStarT {
        public DyingStar() {
            super("Dying Star", 9);
        }
    }

    public static class DyingStarP extends _DyingStarT {
        public DyingStarP() {
            super("Dying Star+", 11);
        }
    }

    public static abstract class _ForegoneConclusionT extends Card {
        private final int cardCount;

        public _ForegoneConclusionT(String cardName, int cardCount) {
            super(cardName, Card.SKILL, 1, Card.RARE);
            this.cardCount = cardCount;
            exhaustWhenPlayed = true;
            entityProperty.selectFromDeck = true;
            selectFromDeckLater = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.actionCtx == GameActionCtx.PLAY_CARD) {
                state.getCounterForWrite()[counterIdx] += cardCount;
                return GameActionCtx.PLAY_CARD;
            }
            state.removeCardFromDeck(idx, false);
            state.addCardToHand(idx);
            state.getCounterForWrite()[counterIdx]--;
            if (state.getCounterForRead()[counterIdx] <= 1 || state.getNumCardsInDeck() == 0) {
                state.getCounterForWrite()[counterIdx] = 0;
                return GameActionCtx.PLAY_CARD;
            }
            return GameActionCtx.SELECT_CARD_DECK;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("ForegoneConclusion", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 5.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }

                @Override public void onRegister(int counterIdx) {
                    state.properties.foregoneConclusionCounterIdx = counterIdx;
                }
            });
        }
    }

    // Foregone Conclusion (Rare) - 1 energy, Skill
    //   Effect: Next turn, put 2 cards from your Draw Pile into your Hand.
    //   Upgraded Effect: Next turn, put 3 cards from your Draw Pile into your Hand.
    public static class ForegoneConclusion extends _ForegoneConclusionT {
        public ForegoneConclusion() {
            super("Foregone Conclusion", 2);
        }
    }

    public static class ForegoneConclusionP extends _ForegoneConclusionT {
        public ForegoneConclusionP() {
            super("Foregone Conclusion+", 3);
        }
    }

    private static abstract class _GuardsT extends Card {
        public _GuardsT(String cardName, int energyCost) {
            super(cardName, Card.SKILL, energyCost, Card.RARE);
            exhaustWhenPlayed = true;
            entityProperty.selectFromHand = true;
            selectFromHandLater = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.actionCtx == GameActionCtx.PLAY_CARD) {
                return GameActionCtx.SELECT_CARD_HAND;
            }
            state.removeCardFromHand(idx);
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.SELECT_CARD_HAND;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Guards", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 5.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addStartOfTurnHandler("Guards", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.getCounterForWrite()[counterIdx] = 0;
                }
            });
        }

        @Override public GameActionCtx endSelectHandAction(GameState state) {
            int count = state.getCounterForRead()[counterIdx];
            int cardIdx = state.properties.findCardIndex(isUpgraded()
                    ? new CardColorless2.MinionSacrificeP()
                    : new CardColorless2.MinionSacrifice());
            for (int i = 0; i < count; i++) {
                state.addCardToHand(state.createCard(cardIdx));
            }
            state.getCounterForWrite()[counterIdx] = 0;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return isUpgraded() ? List.of(new CardColorless2.MinionSacrificeP()) : List.of(new CardColorless2.MinionSacrifice());
        }

        protected abstract boolean isUpgraded();
    }

    // GUARDS!!! (Rare) - 2 energy, Skill
    //   Effect: Transform any number of cards in your Hand into Minion Sacrifice. Exhaust.
    //   Upgraded Effect: Transform any number of cards in your Hand into Minion Sacrifice+. Exhaust.
    public static class Guards extends _GuardsT {
        public Guards() {
            super("GUARDS!!!", 2);
        }

        @Override protected boolean isUpgraded() {
            return false;
        }
    }

    public static class GuardsP extends _GuardsT {
        public GuardsP() {
            super("GUARDS!!!+", 2);
        }

        @Override protected boolean isUpgraded() {
            return true;
        }
    }

    private static abstract class _GenesisT extends Card {
        private final int starAmount;

        public _GenesisT(String cardName, int energyCost, int starAmount) {
            super(cardName, Card.POWER, energyCost, Card.RARE);
            this.starAmount = starAmount;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += starAmount;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Genesis", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 10.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addStartOfTurnHandler("Genesis", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.getCounterForRead()[counterIdx] > 0) {
                        state.gainStar(state.getCounterForRead()[counterIdx]);
                    }
                }
            });
        }
    }

    // Genesis (Rare) - 2 energy, Power
    //   Effect: At the start of your turn, gain 2 star.
    //   Upgraded Effect: At the start of your turn, gain 3 star.
    public static class Genesis extends _GenesisT {
        public Genesis() {
            super("Genesis", 2, 2);
        }
    }

    public static class GenesisP extends _GenesisT {
        public GenesisP() {
            super("Genesis+", 2, 3);
        }
    }

    // No need to implement Hammer Time: Multiplayer

    private static abstract class _HeavenlyDrillT extends Card {
        public _HeavenlyDrillT(String cardName, int damage) {
            super(cardName, Card.ATTACK, -1, Card.RARE);
            this.damage = damage;
            this.isXCost = true;
            this.delayUseEnergy = true;
            entityProperty.selectEnemy = true;
        }

        @Override public int energyCost(GameState state) {
            return state.energy;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int x = energyUsed;
            if (x >= 4) {
                x *= 2;
            }
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            for (int i = 0; i < x; i++) {
                state.playerDoDamageToEnemy(enemy, damage, this);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Heavenly Drill (Rare) - X energy, Attack
    //   Effect: Deal 8 damage X times. Double X if it's 4 or more.
    //   Upgraded Effect: Deal 10 damage X times. Double X if it's 4 or more.
    public static class HeavenlyDrill extends _HeavenlyDrillT {
        public HeavenlyDrill() {
            super("Heavenly Drill", 8);
        }
    }

    public static class HeavenlyDrillP extends _HeavenlyDrillT {
        public HeavenlyDrillP() {
            super("Heavenly Drill+", 10);
        }
    }

    private static abstract class _HeirloomHammerT extends Card {
        public _HeirloomHammerT(String cardName, int dmg) {
            super(cardName, Card.ATTACK, 2, Card.RARE);
            damage = dmg;
            entityProperty.selectEnemy = true;
            entityProperty.selectFromHand = true;
            selectFromHandLater = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.actionCtx == GameActionCtx.PLAY_CARD || state.actionCtx == GameActionCtx.SELECT_ENEMY) {
                state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
                for (int i = 0; i < state.handArrLen; i++) {
                    if (CardManager.isColorless2Card(state.properties.cardDict[state.handArr[i]])) {
                        return GameActionCtx.SELECT_CARD_HAND;
                    }
                }
                return GameActionCtx.PLAY_CARD;
            } else {
                state.addCardToHand(state.createCard(idx));
                return GameActionCtx.PLAY_CARD;
            }
        }

        @Override public boolean canSelectCard(Card card) {
            return CardManager.isColorless2Card(card);
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return cards.stream().filter(CardManager::isColorless2Card).toList();
        }
    }

    // Heirloom Hammer (Rare) - 2 energy, Attack
    //   Effect: Deal 20 damage. Choose a Colorless card in your Hand. Add a copy of that card into your Hand.
    //   Upgraded Effect: Deal 25 damage. Choose a Colorless card in your Hand. Add a copy of that card into your Hand.
    public static class HeirloomHammer extends _HeirloomHammerT {
        public HeirloomHammer() {
            super("Heirloom Hammer", 20);
        }
    }

    public static class HeirloomHammerP extends _HeirloomHammerT {
        public HeirloomHammerP() {
            super("Heirloom Hammer+", 25);
        }
    }

    private static abstract class _IAmInvincibleT extends Card {
        private final int block;

        public _IAmInvincibleT(String cardName, int block) {
            super(cardName, Card.SKILL, 1, Card.RARE);
            this.block = block;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addPreEndOfTurnHandler("IAmInvincible", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    int cardIdx = state.drawOneCardSpecial();
                    if (cardIdx < 0) {
                        return;
                    }
                    if (state.properties.cardDict[cardIdx].getBaseCard() instanceof _IAmInvincibleT) {
                        final int ci = cardIdx;
                        state.addGameActionToStartOfDeque(curState -> {
                            var a = curState.properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][ci];
                            curState.playCard(a, -1, true, _IAmInvincibleT.class, false, false, -1, -1, GameState.DISCARD);
                        });
                        state.addGameActionToStartOfDeque(new AddCardToDiscardAction(ci, state));
                    } else {
                        state.addCardOnTopOfDeck(cardIdx);
                    }
                }
            });
        }
    }

    // I Am Invincible (Rare) - 1 energy, Skill
    //   Effect: Gain 10 Block. At the end of your turn, if this is on top of your Draw Pile, play it.
    //   Upgraded Effect: Gain 13 Block. At the end of your turn, if this is on top of your Draw Pile, play it.
    public static class IAmInvincible extends _IAmInvincibleT {
        public IAmInvincible() {
            super("I Am Invincible", 10);
        }
    }

    public static class IAmInvincibleP extends _IAmInvincibleT {
        public IAmInvincibleP() {
            super("I Am Invincible+", 13);
        }
    }

    private static abstract class _MakeItSoT extends Card {
        public _MakeItSoT(String cardName, int dmg) {
            super(cardName, Card.ATTACK, 0, Card.RARE);
            damage = dmg;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("MakeItSo", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() { return 1; }
            });
            state.properties.addStartOfTurnHandler("MakeItSo", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.getCounterForWrite()[counterIdx] = 0;
                }
            });
            state.properties.addOnCardPlayedHandler("MakeItSo", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (state.properties.cardDict[cardIdx].cardType != Card.SKILL) {
                        return;
                    }
                    state.getCounterForWrite()[counterIdx]++;
                    if (state.getCounterForRead()[counterIdx] % 3 == 0) {
                        for (int i = state.discardArrLen - 1; i >= 0 && state.handArrLen < GameState.HAND_LIMIT; i--) {
                            var base = state.properties.cardDict[state.getDiscardArrForRead()[i]].getBaseCard();
                            if (base instanceof _MakeItSoT) {
                                state.addCardToHand(state.getDiscardArrForRead()[i]);
                                state.removeCardFromDiscardByPosition(i);
                                break;
                            }
                        }
                        for (int i = state.deckArrLen - 1; i >= 0 && state.handArrLen < GameState.HAND_LIMIT; i--) {
                            var base = state.properties.cardDict[state.getDeckArrForRead()[i]].getBaseCard();
                            if (base instanceof _MakeItSoT) {
                                state.addCardToHand(state.getDeckArrForRead()[i]);
                                state.removeCardFromDeckByPosition(i);
                                break;
                            }
                        }
                        for (int i = state.exhaustArrLen - 1; i >= 0 && state.handArrLen < GameState.HAND_LIMIT; i--) {
                            var base = state.properties.cardDict[state.getExhaustArrForRead()[i]].getBaseCard();
                            if (base instanceof _MakeItSoT) {
                                state.addCardToHand(state.getExhaustArrForRead()[i]);
                                state.removeCardFromExhaustByPosition(i);
                                break;
                            }
                        }
                    }
                }
            });
        }
    }

    // Make It So (Rare) - 0 energy, Attack
    //   Effect: Deal 6 damage. Every 3 Skills you play in a turn, put this into your Hand.
    //   Upgraded Effect: Deal 9 damage. Every 3 Skills you play in a turn, put this into your Hand.
    public static class MakeItSo extends _MakeItSoT {
        public MakeItSo() {
            super("Make It So", 6);
        }
    }

    public static class MakeItSoP extends _MakeItSoT {
        public MakeItSoP() {
            super("Make It So+", 9);
        }
    }

    private static abstract class _MonarchsGazeT extends Card {
        public _MonarchsGazeT(String cardName, int energyCost) {
            super(cardName, Card.POWER, energyCost, Card.RARE);
            entityProperty.affectEnemyStrength = true;
            entityProperty.affectEnemyStrengthEot = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("MonarchsGaze", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardPlayedHandler("MonarchsGaze", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (state.getCounterForRead()[counterIdx] == 0 || state.properties.cardDict[cardIdx].cardType != Card.ATTACK) {
                        return;
                    }
                    for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                        enemy.applyDebuff(state, DebuffType.LOSE_STRENGTH_EOT, state.getCounterForRead()[counterIdx]);
                    }
                }
            });
        }
    }

    // Monarch's Gaze (Rare) - 2 energy, Power
    //   Effect: Whenever you attack an enemy, it loses 1 Strength this turn.
    //   Upgraded Effect (1 energy): Whenever you attack an enemy, it loses 1 Strength this turn.
    public static class MonarchsGaze extends _MonarchsGazeT {
        public MonarchsGaze() {
            super("Monarch's Gaze", 2);
        }
    }

    public static class MonarchsGazeP extends _MonarchsGazeT {
        public MonarchsGazeP() {
            super("Monarch's Gaze+", 1);
        }
    }

    private static abstract class _NeutronAegisT extends Card {
        private final int amount;

        public _NeutronAegisT(String cardName, int amount) {
            super(cardName, Card.POWER, 1, Card.RARE);
            this.amount = amount;
            this.starCost = 5;
            entityProperty.hasStarCost = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[state.properties.platingCounterIdx] += amount;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerPlatingCounter();
        }
    }

    // Neutron Aegis (Rare) - 1 energy, 5 star, Power
    //   Effect: Gain 8 Plating.
    //   Upgraded Effect: Gain 11 Plating.
    public static class NeutronAegis extends _NeutronAegisT {
        public NeutronAegis() {
            super("Neutron Aegis", 8);
        }
    }

    public static class NeutronAegisP extends _NeutronAegisT {
        public NeutronAegisP() {
            super("Neutron Aegis+", 11);
        }
    }

    private static abstract class _RoyaltiesT extends Card {
        private final int goldAmount;
        protected double healthRewardRatio = 0;

        public _RoyaltiesT(String cardName, int goldAmount, double healthRewardRatio) {
            super(cardName, Card.POWER, 1, Card.RARE);
            this.goldAmount = goldAmount;
            this.healthRewardRatio = healthRewardRatio;
            if (healthRewardRatio > 0) {
                entityProperty.possibleCombatRewards.add(CombatExtraReward.CombatExtraRewardType.GOLD_REWARD);
            }
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.properties.goldRewardCounterIdx >= 0) {
                state.getCounterForWrite()[state.properties.goldRewardCounterIdx] += goldAmount;
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            if (healthRewardRatio > 0) {
                state.properties.combatExtraReward.setExtraReward(CombatExtraReward.CombatExtraRewardType.GOLD_REWARD, healthRewardRatio);
            }
        }
    }

    // Royalties (Rare) - 1 energy, Power
    //   Effect: At the end of combat, gain 30 Gold.
    //   Upgraded Effect: At the end of combat, gain 40 Gold.
    public static class Royalties extends _RoyaltiesT {
        public Royalties(double healthRewardRatio) {
            super("Royalties", 30, healthRewardRatio);
        }
    }

    public static class RoyaltiesP extends _RoyaltiesT {
        public RoyaltiesP(double healthRewardRatio) {
            super("Royalties+", 40, healthRewardRatio);
        }
    }

    private static abstract class _SeekingEdgeT extends Card {
        private final int forgeAmount;

        public _SeekingEdgeT(String cardName, int forgeAmount) {
            super(cardName, Card.POWER, 1, Card.RARE);
            this.forgeAmount = forgeAmount;
            entityProperty.canForge = true;
            entityProperty.addPossibleBuff(PlayerBuff.SEEKING_EDGE);
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.forge(forgeAmount);
            state.addBuff(PlayerBuff.SEEKING_EDGE);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Seeking Edge (Rare) - 1 energy, Power
    //   Effect: Forge 7. Sovereign Blade now deals damage to ALL enemies.
    //   Upgraded Effect: Forge 11. Sovereign Blade now deals damage to ALL enemies.
    public static class SeekingEdge extends _SeekingEdgeT {
        public SeekingEdge() {
            super("Seeking Edge", 7);
        }
    }

    public static class SeekingEdgeP extends _SeekingEdgeT {
        public SeekingEdgeP() {
            super("Seeking Edge+", 11);
        }
    }

    private static abstract class _SevenStarsT extends Card {
        public _SevenStarsT(String cardName, int energyCost) {
            super(cardName, Card.ATTACK, energyCost, Card.RARE);
            damage = 7;
            this.starCost = 7;
            entityProperty.hasStarCost = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (int i = 0; i < 7; i++) {
                for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                    state.playerDoDamageToEnemy(enemy, damage, this);
                }
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Seven Stars (Rare) - 2 energy, 7 star, Attack
    //   Effect: Deal 7 damage to ALL enemies 7 times.
    //   Upgraded Effect (1 energy): Deal 7 damage to ALL enemies 7 times.
    public static class SevenStars extends _SevenStarsT {
        public SevenStars() {
            super("Seven Stars", 2);
        }
    }

    public static class SevenStarsP extends _SevenStarsT {
        public SevenStarsP() {
            super("Seven Stars+", 1);
        }
    }

    private static abstract class _SwordSageT extends Card {
        public _SwordSageT(String cardName, int energyCost) {
            super(cardName, Card.POWER, energyCost, Card.RARE);
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("SwordSage", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() { return 1; }
            });
            state.properties.addOnCardPlayedHandler("SwordSage", new GameEventCardHandler(GameEventCardHandler.CLONE_CARD_PRIORITY) {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (cloneSource != null) {
                        return;
                    }
                    var base = state.properties.cardDict[cardIdx].getBaseCard();
                    if (!(base instanceof CardColorless2.SovereignBlade) && !(base instanceof CardColorless2.SovereignBladeP)) {
                        return;
                    }
                    int replays = state.getCounterForRead()[counterIdx];
                    for (int i = 0; i < replays; i++) {
                        state.addGameActionToStartOfDeque(curState -> {
                            var action = curState.properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][cardIdx];
                            if (curState.playCard(action, lastIdx, false, _SwordSageT.class, false, false, energyUsed, starUsed, cloneParentLocation)) {
                                curState.runActionsInQueueIfNonEmpty();
                            }
                        });
                    }
                }
            });
        }
    }

    // Sword Sage (Rare) - 2 energy, Power
    //   Effect: Sovereign Blade gains Replay 1.
    //   Upgraded Effect (1 energy): Sovereign Blade gains Replay 1.
    public static class SwordSage extends _SwordSageT {
        public SwordSage() {
            super("Sword Sage", 2);
        }
    }

    public static class SwordSageP extends _SwordSageT {
        public SwordSageP() {
            super("Sword Sage+", 1);
        }
    }

    private static abstract class _TheSmithT extends Card {
        private final int forgeAmount;

        public _TheSmithT(String cardName, int forgeAmount) {
            super(cardName, Card.SKILL, 1, Card.RARE);
            this.forgeAmount = forgeAmount;
            this.starCost = 4;
            entityProperty.hasStarCost = true;
            entityProperty.canForge = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.forge(forgeAmount);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // The Smith (Rare) - 1 energy, 4 star, Skill
    //   Effect: Forge 30.
    //   Upgraded Effect: Forge 40.
    public static class TheSmith extends _TheSmithT {
        public TheSmith() {
            super("The Smith", 30);
        }
    }

    public static class TheSmithP extends _TheSmithT {
        public TheSmithP() {
            super("The Smith+", 40);
        }
    }

    public static abstract class _TyrannyT extends Card {
        public _TyrannyT(String cardName, boolean innate) {
            super(cardName, Card.POWER, 1, Card.RARE);
            this.innate = innate;
            entityProperty.selectFromHand = true;
            selectFromHandLater = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.actionCtx == GameActionCtx.PLAY_CARD) {
                state.getCounterForWrite()[counterIdx]++;
                return GameActionCtx.PLAY_CARD;
            }
            state.exhaustCardFromHand(idx);
            state.getCounterForWrite()[counterIdx] -= 1 << 16;
            return state.getCounterForRead()[counterIdx] < (1 << 16) ? GameActionCtx.PLAY_CARD : GameActionCtx.SELECT_CARD_HAND;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Tyranny", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] & 0xffff;
                    input[idx + 1] = state.getCounterForRead()[counterIdx] >> 16;
                    return idx + 2;
                }

                @Override public int getInputLenDelta() {
                    return 2;
                }

                @Override public void onRegister(int counterIdx) {
                    state.properties.tyrannyCounterIdx = counterIdx;
                }
            });
        }
    }

    // No need to implement Tutor: Multiplayer

    // Tyranny (Rare) - 1 energy, Power
    //   Effect: At the start of your turn, draw 1 card and Exhaust 1 card from your Hand.
    //   Upgraded Effect: Innate. At the start of your turn, draw 1 card and Exhaust 1 card from your Hand.
    public static class Tyranny extends _TyrannyT {
        public Tyranny() {
            super("Tyranny", false);
        }
    }

    public static class TyrannyP extends _TyrannyT {
        public TyrannyP() {
            super("Tyranny+", true);
        }
    }

    private static abstract class _VoidFormT extends Card {
        private final int freeCards;

        public _VoidFormT(String cardName, int freeCards, boolean ethereal) {
            super(cardName, Card.POWER, 3, Card.RARE);
            this.freeCards = freeCards;
            this.ethereal = ethereal;
            entityProperty.addPossibleBuff(PlayerBuff.END_TURN_IMMEDIATELY);
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.addBuff(PlayerBuff.END_TURN_IMMEDIATELY);
            int cur = state.getCounterForRead()[counterIdx];
            int perTurn = (cur >> 8) + freeCards;
            int remaining = (cur & 0xFF) + freeCards;
            state.getCounterForWrite()[counterIdx] = (perTurn << 8) | remaining;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("VoidForm", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = (state.getCounterForRead()[counterIdx] & 0xFF) / 3.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() { return 1; }
            });
            state.properties.addStartOfTurnHandler("VoidForm", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    int c = state.getCounterForRead()[counterIdx];
                    int perTurn = c >> 8;
                    if (perTurn > 0) {
                        state.getCounterForWrite()[counterIdx] = (c & 0xFF00) | perTurn;
                    }
                }
            });
            state.properties.addOnCardPlayedHandler("VoidForm", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if ((state.getCounterForRead()[counterIdx] & 0xFF) > 0 && cloneSource == null) {
                        state.getCounterForWrite()[counterIdx]--;
                    }
                }
            });
        }

        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            counterIdx = idx;
            gameProperties.voidFormCounterIdx = idx;
        }
    }

    // Void Form (Rare) - 3 energy, Power
    //   Effect: Ethereal. End your turn. The first 2 cards you play each turn are free to play.
    //   Upgraded Effect: End your turn. The first 2 cards you play each turn are free to play.
    public static class VoidForm extends _VoidFormT {
        public VoidForm() {
            super("Void Form", 2, true);
        }
    }

    public static class VoidFormP extends _VoidFormT {
        public VoidFormP() {
            super("Void Form+", 2, false);
        }
    }

    // **************************************************************************************************
    // ********************************************* Ancient *********************************************
    // **************************************************************************************************

    private static abstract class _MeteorShowerT extends Card {
        public _MeteorShowerT(String cardName, int dmg) {
            super(cardName, Card.ATTACK, 0, Card.RARE);
            damage = dmg;
            this.starCost = 2;
            entityProperty.hasStarCost = true;
            entityProperty.vulnEnemy = true;
            entityProperty.weakEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                state.playerDoDamageToEnemy(enemy, damage, this);
                enemy.applyDebuff(state, DebuffType.VULNERABLE, 2);
                enemy.applyDebuff(state, DebuffType.WEAK, 2);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Meteor Shower (Ancient) - 0 energy, 2 star, Attack
    //   Effect: Deal 14 damage to ALL enemies. Apply 2 Weak and Vulnerable to ALL enemies.
    //   Upgraded Effect: Deal 21 damage to ALL enemies. Apply 2 Weak and Vulnerable to ALL enemies.
    public static class MeteorShower extends _MeteorShowerT {
        public MeteorShower() {
            super("Meteor Shower", 14);
        }
    }

    public static class MeteorShowerP extends _MeteorShowerT {
        public MeteorShowerP() {
            super("Meteor Shower+", 21);
        }
    }

    private static abstract class _TheSealedThroneT extends Card {
        public _TheSealedThroneT(String cardName, int energyCost) {
            super(cardName, Card.POWER, energyCost, Card.RARE);
            this.starCost = 3;
            entityProperty.hasStarCost = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("TheSealedThrone", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardPlayedHandler("TheSealedThrone", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (state.getCounterForRead()[counterIdx] > 0) {
                        state.gainStar(state.getCounterForRead()[counterIdx]);
                    }
                }
            });
        }
    }

    // The Sealed Throne (Ancient) - 1 energy, 3 star, Power
    //   Effect: Whenever you play a card, gain star.
    //   Upgraded Effect (0 energy): Whenever you play a card, gain star.
    public static class TheSealedThrone extends _TheSealedThroneT {
        public TheSealedThrone() {
            super("The Sealed Throne", 1);
        }
    }

    public static class TheSealedThroneP extends _TheSealedThroneT {
        public TheSealedThroneP() {
            super("The Sealed Throne+", 0);
        }
    }
}
