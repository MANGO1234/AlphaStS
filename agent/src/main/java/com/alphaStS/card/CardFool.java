package com.alphaStS.card;

import com.alphaStS.GameProperties;
import com.alphaStS.GameState;
import com.alphaStS.GameStateUtils;
import com.alphaStS.PlayerBuff;
import com.alphaStS.TrainingTarget;
import com.alphaStS.VArray;
import com.alphaStS.action.ChoChorusContinueAction;
import com.alphaStS.action.PlayCardAction;
import com.alphaStS.enemy.Enemy;
import com.alphaStS.enemy.EnemyReadOnly;
import com.alphaStS.enums.DebuffType;
import com.alphaStS.enums.EnemyDeathCause;
import com.alphaStS.eventHandler.GameEventCardHandler;
import com.alphaStS.eventHandler.GameEventEnemyHandler;
import com.alphaStS.eventHandler.GameEventHandler;
import com.alphaStS.eventHandler.GameEventMelodyGainHandler;
import com.alphaStS.eventHandler.OnCardCreationHandler;
import com.alphaStS.gameAction.GameActionCtx;
import com.alphaStS.random.RandomGenCtx;
import com.alphaStS.utils.Tuple;

import java.util.Arrays;
import java.util.List;

public class CardFool {
    private static boolean transformRandomSadnessToJoy(GameState state, int joyCardIdx) {
        int[] sadnessPositions = new int[state.handArrLen];
        int count = 0;
        for (int i = 0; i < state.handArrLen; i++) {
            if (state.properties.cardDict[state.getHandArrForRead()[i]].getBaseCard() instanceof CardOther2.Sadness) {
                sadnessPositions[count++] = i;
            }
        }
        if (count == 0) return false;
        state.setIsStochastic();
        int selected = state.getSearchRandomGen().nextInt(count, RandomGenCtx.RandomCardGen, new Tuple<>(state, sadnessPositions));
        state.transformCard(state.getHandArrForWrite(), sadnessPositions[selected], state.createCard(joyCardIdx));
        return true;
    }

    public static boolean hasArrow(GameState state) {
        return state.properties.arrowCounterIdx >= 0 && state.getCounterForRead()[state.properties.arrowCounterIdx] > 0;
    }

    public static boolean isChoKi(Card card) {
        return card.getBaseCard() instanceof _ChoKiT;
    }

    public static boolean isWahOrKi(Card card) {
        var property = card.getBaseCard().entityProperty;
        return property.hasPossibleBuff(PlayerBuff.WAH_MELODY) || property.hasPossibleBuff(PlayerBuff.KI_MELODY);
    }

    // **************************************************************************************************
    // ********************************************* Basic **********************************************
    // **************************************************************************************************

    private static abstract class _FoolishShotT extends Card {
        _FoolishShotT(String name, int damage) {
            super(name, Card.ATTACK, 1, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            entityProperty.canShootArrow = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.tryShootArrow(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Foolish Shot (Basic) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 15 damage.
    //   Upgraded Effect: Shoot an Arrow to deal 20 damage.
    public static class FoolishShot extends _FoolishShotT {
        public FoolishShot() {
            super("Foolish Shot", 15);
        }
    }

    public static class FoolishShotP extends _FoolishShotT {
        public FoolishShotP() {
            super("Foolish Shot+", 20);
        }
    }

    // **************************************************************************************************
    // ********************************************* Common *********************************************
    // **************************************************************************************************

    private static abstract class _ArrowStabT extends Card {
        private final int aim;

        _ArrowStabT(String name, int damage, int aim) {
            super(name, Card.ATTACK, 2, Card.COMMON);
            this.damage = damage;
            this.aim = aim;
            entityProperty.selectEnemy = true;
            entityProperty.canModifyAim = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            state.getCounterForWrite()[state.properties.aimCounterIdx] += aim;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Arrow Stab (Common) - 2 energy, Attack
    //   Effect: Deal 13 damage. Gain 6 Aim.
    //   Upgraded Effect: Deal 15 damage. Gain 8 Aim.
    public static class ArrowStab extends _ArrowStabT {
        public ArrowStab() {
            super("Arrow Stab", 13, 6);
        }
    }

    public static class ArrowStabP extends _ArrowStabT {
        public ArrowStabP() {
            super("Arrow Stab+", 15, 8);
        }
    }

    private static abstract class _BowSmackT extends Card {
        _BowSmackT(String name, int damage) {
            super(name, Card.ATTACK, 1, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            boolean impaled = enemy.getImpaled() > 0;
            state.playerDoDamageToEnemy(enemy, damage, this);
            if (impaled) {
                state.gainEnergy(1);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Bow Smack (Common) - 1 energy, Attack
    //   Effect: Deal 8 damage. If the enemy is Impaled, gain energy.
    //   Upgraded Effect: Deal 11 damage. If the enemy is Impaled, gain energy.
    public static class BowSmack extends _BowSmackT {
        public BowSmack() {
            super("Bow Smack", 8);
        }
    }

    public static class BowSmackP extends _BowSmackT {
        public BowSmackP() {
            super("Bow Smack+", 11);
        }
    }

    private static abstract class _ChoBarbsT extends Card {
        private final int block;
        private final int thorns;

        _ChoBarbsT(String name, int block, int thorns) {
            super(name, Card.SKILL, 1, Card.COMMON);
            this.block = block;
            this.thorns = thorns;
            entityProperty.addPossibleBuff(PlayerBuff.CHO_MELODY);
            entityProperty.canLoseThornEot = true;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerThornCounter(state, this);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.getCounterForWrite()[counterIdx] += thorns;
            state.getPlayerForWrite().applyDebuff(state, DebuffType.LOSE_THORN_EOT, thorns);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Cho Barbs (Common) - 1 energy, Skill
    //   Effect: Gain 8 Block. Gain 2 Thorns this turn.
    //   Upgraded Effect: Gain 10 Block. Gain 3 Thorns this turn.
    public static class ChoBarbs extends _ChoBarbsT {
        public ChoBarbs() {
            super("Cho Barbs", 8, 2);
        }
    }

    public static class ChoBarbsP extends _ChoBarbsT {
        public ChoBarbsP() {
            super("Cho Barbs+", 10, 3);
        }
    }

    private static abstract class _ChoFirmT extends Card {
        private final int block;

        _ChoFirmT(String name, int block) {
            super(name, Card.SKILL, 1, Card.COMMON);
            this.block = block;
            entityProperty.addPossibleBuff(PlayerBuff.CHO_MELODY);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            if (hasArrow(state)) {
                state.playerGainBlock(block);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Cho Firm (Common) - 1 energy, Skill
    //   Effect: Gain 5 Block. If you have an Arrow, gain Block an additional time.
    //   Upgraded Effect: Gain 7 Block. If you have an Arrow, gain Block an additional time.
    public static class ChoFirm extends _ChoFirmT {
        public ChoFirm() {
            super("Cho Firm", 5);
        }
    }

    public static class ChoFirmP extends _ChoFirmT {
        public ChoFirmP() {
            super("Cho Firm+", 7);
        }
    }

    private static abstract class _ChoReadyT extends Card {
        private final int block;
        private final int aim;

        _ChoReadyT(String name, int block, int aim) {
            super(name, Card.SKILL, 1, Card.COMMON);
            this.block = block;
            this.aim = aim;
            entityProperty.addPossibleBuff(PlayerBuff.CHO_MELODY);
            entityProperty.canModifyAim = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.getCounterForWrite()[state.properties.aimCounterIdx] += aim;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Cho Ready (Common) - 1 energy, Skill
    //   Effect: Gain 7 Block. Gain 3 Aim.
    //   Upgraded Effect: Gain 9 Block. Gain 4 Aim.
    public static class ChoReady extends _ChoReadyT {
        public ChoReady() {
            super("Cho Ready", 7, 3);
        }
    }

    public static class ChoReadyP extends _ChoReadyT {
        public ChoReadyP() {
            super("Cho Ready+", 9, 4);
        }
    }

    private static abstract class _DeepStretchT extends Card {
        private final int stretch;

        _DeepStretchT(String name, int stretch) {
            super(name, Card.SKILL, 1, Card.COMMON);
            this.stretch = stretch;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerStretchCounter(this);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[state.properties.stretchCounterIdx] += stretch;
            state.draw(1);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Deep Stretch (Common) - 1 energy, Skill
    //   Effect: Gain 7 Stretch. Draw 1 card.
    //   Upgraded Effect: Gain 10 Stretch. Draw 1 card.
    public static class DeepStretch extends _DeepStretchT {
        public DeepStretch() {
            super("Deep Stretch", 7);
        }
    }

    public static class DeepStretchP extends _DeepStretchT {
        public DeepStretchP() {
            super("Deep Stretch+", 10);
        }
    }

    private static abstract class _JestT extends Card {
        private final int block;

        _JestT(String name, int block) {
            super(name, Card.SKILL, 2, Card.COMMON);
            this.block = block;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardOther2.Sadness());
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.addCardToHand(state.createCard(generatedCardIdx));
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Jest (Common) - 2 energy, Skill
    //   Effect: Gain 15 Block. Add 1 Sadness into your Hand.
    //   Upgraded Effect: Gain 19 Block. Add 1 Sadness into your Hand.
    public static class Jest extends _JestT {
        public Jest() {
            super("Jest", 15);
        }
    }

    public static class JestP extends _JestT {
        public JestP() {
            super("Jest+", 19);
        }
    }

    private static abstract class _KiHopT extends Card {
        private final int draw;

        _KiHopT(String name, int damage, int draw) {
            super(name, Card.ATTACK, 1, Card.COMMON);
            this.damage = damage;
            this.draw = draw;
            entityProperty.selectEnemy = true;
            entityProperty.addPossibleBuff(PlayerBuff.KI_MELODY);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            Enemy enemy = state.getEnemiesForWrite().getForWrite(idx);
            boolean impaled = enemy.getImpaled() > 0;
            state.playerDoDamageToEnemy(enemy, damage, this);
            if (impaled) {
                state.draw(draw);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class KiChant extends Card {
        private final int cardsToLookAt;

        public KiChant() {
            this("Ki Chant", 3);
        }

        protected KiChant(String name, int cardsToLookAt) {
            super(name, Card.SKILL, 1, Card.COMMON);
            this.cardsToLookAt = cardsToLookAt;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int[] cards = new int[Math.min(cardsToLookAt, state.deckArrLen)];
            int len = 0;
            while (len < cards.length && state.deckArrLen > 0) {
                int cardIdx = state.drawOneCardSpecial();
                if (cardIdx < 0) {
                    break;
                }
                cards[len++] = cardIdx;
            }
            if (len == 0) {
                return GameActionCtx.PLAY_CARD;
            }
            state.setSelect1OutOfManyIdxes(Arrays.copyOf(cards, len));
            return GameActionCtx.SELECT_CARD_1_OUT_OF_MANY;
        }

        @Override public List<Card> getPossibleSelect1OutOf3Cards(GameProperties gameProperties) {
            return List.of(gameProperties.cardDict);
        }
    }

    public static class KiChantP extends KiChant {
        public KiChantP() {
            super("Ki Chant+", 4);
        }
    }

    // Ki Hop (Common) - 1 energy, Attack
    //   Effect: Deal 7 damage. If the enemy is Impaled, draw 2 cards.
    //   Upgraded Effect: Deal 8 damage. If the enemy is Impaled, draw 3 cards.
    public static class KiHop extends _KiHopT {
        public KiHop() {
            super("Ki Hop", 7, 2);
        }
    }

    public static class KiHopP extends _KiHopT {
        public KiHopP() {
            super("Ki Hop+", 8, 3);
        }
    }

    private static abstract class _KiWhipT extends Card {
        private final int energyNextTurn;

        _KiWhipT(String name, int damage, int energyNextTurn) {
            super(name, Card.ATTACK, 1, Card.COMMON);
            this.damage = damage;
            this.energyNextTurn = energyNextTurn;
            entityProperty.selectEnemy = true;
            entityProperty.addPossibleBuff(PlayerBuff.KI_MELODY);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerEnergyNextTurnCounter(state, this);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            state.getCounterForWrite()[counterIdx] += energyNextTurn;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Ki Whip (Common) - 1 energy, Attack
    //   Effect: Deal 5 damage. Next turn, gain 2 energy.
    //   Upgraded Effect: Deal 6 damage. Next turn, gain 3 energy.
    public static class KiWhip extends _KiWhipT {
        public KiWhip() {
            super("Ki Whip", 5, 2);
        }
    }

    public static class KiWhipP extends _KiWhipT {
        public KiWhipP() {
            super("Ki Whip+", 6, 3);
        }
    }

    private static abstract class _MourningBlowT extends Card {
        _MourningBlowT(String name, int damage) {
            super(name, Card.ATTACK, 0, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            returnToHandWhenPlay = true;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardOther2.Sadness());
        }

        @Override public int onPlayTransformCardIdx(GameState state, int cardIdx) {
            return state.createCard(generatedCardIdx);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Mourning Blow (Common) - 0 energy, Attack
    //   Effect: Deal 10 damage. Transform this into Sadness and return it to your Hand.
    //   Upgraded Effect: Deal 15 damage. Transform this into Sadness and return it to your Hand.
    public static class MourningBlow extends _MourningBlowT {
        public MourningBlow() {
            super("Mourning Blow", 10);
        }
    }

    public static class MourningBlowP extends _MourningBlowT {
        public MourningBlowP() {
            super("Mourning Blow+", 15);
        }
    }

    private static abstract class _NockT extends Card {
        private final int aim;

        _NockT(String name, int aim) {
            super(name, Card.SKILL, 0, Card.COMMON);
            this.aim = aim;
            entityProperty.canModifyAim = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[state.properties.aimCounterIdx] += aim;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Nock (Common) - 0 energy, Skill
    //   Effect: Gain 5 Aim.
    //   Upgraded Effect: Gain 7 Aim.
    public static class Nock extends _NockT {
        public Nock() {
            super("Nock", 5);
        }
    }

    public static class NockP extends _NockT {
        public NockP() {
            super("Nock+", 7);
        }
    }

    private static abstract class _QuickShotT extends Card {
        _QuickShotT(String name, int damage) {
            super(name, Card.ATTACK, 0, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            entityProperty.canShootArrow = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.tryShootArrow(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Quick Shot (Common) - 0 energy, Attack
    //   Effect: Shoot an Arrow to deal 10 damage.
    //   Upgraded Effect: Shoot an Arrow to deal 13 damage.
    public static class QuickShot extends _QuickShotT {
        public QuickShot() {
            super("Quick Shot", 10);
        }
    }

    public static class QuickShotP extends _QuickShotT {
        public QuickShotP() {
            super("Quick Shot+", 13);
        }
    }

    private static abstract class _RainShotT extends Card {
        _RainShotT(String name, int damage) {
            super(name, Card.ATTACK, 1, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            entityProperty.canShootArrow = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int dealt = state.shootArrowForDamage(state.getEnemiesForWrite().getForWrite(idx), damage, this, 1);
            if (dealt >= 0) {
                for (int i = 0; i < state.getEnemiesForWrite().size(); i++) {
                    if (i != idx && state.getEnemiesForWrite().getForWrite(i).isAlive()) {
                        state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(i), dealt, this, false, true);
                    }
                }
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Rain Shot (Common) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 12 damage. Damage ALL other enemies equal to the damage dealt.
    //   Upgraded Effect: Shoot an Arrow to deal 15 damage. Damage ALL other enemies equal to the damage dealt.
    public static class RainShot extends _RainShotT {
        public RainShot() {
            super("Rain Shot", 12);
        }
    }

    public static class RainShotP extends _RainShotT {
        public RainShotP() {
            super("Rain Shot+", 15);
        }
    }

    private static abstract class _RecallT extends Card {
        _RecallT(String name, boolean exhaust) {
            super(name, Card.SKILL, 0, Card.COMMON);
            entityProperty.selectEnemy = true;
            retain = true;
            exhaustWhenPlayed = exhaust;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            Enemy enemy = state.getEnemiesForWrite().getForWrite(idx);
            if (enemy.getImpaled() > 0) state.dislodgeArrows(enemy);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Recall (Common) - 0 energy, Skill
    //   Effect: Retain. If the enemy is Impaled, Dislodge. Exhaust.
    //   Upgraded Effect: Retain. If the enemy is Impaled, Dislodge.
    public static class Recall extends _RecallT {
        public Recall() {
            super("Recall", true);
        }
    }

    public static class RecallP extends _RecallT {
        public RecallP() {
            super("Recall+", false);
        }
    }

    private static abstract class _SorrowfulStrikeT extends Card {
        _SorrowfulStrikeT(String name, int damage) {
            super(name, Card.ATTACK, 1, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardOther2.Sadness());
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            state.addCardToHand(state.createCard(generatedCardIdx));
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Sorrowful Strike (Common) - 1 energy, Attack
    //   Effect: Deal 13 damage. Add 1 Sadness into your Hand.
    //   Upgraded Effect: Deal 17 damage. Add 1 Sadness into your Hand.
    public static class SorrowfulStrike extends _SorrowfulStrikeT {
        public SorrowfulStrike() {
            super("Sorrowful Strike", 13);
        }
    }

    public static class SorrowfulStrikeP extends _SorrowfulStrikeT {
        public SorrowfulStrikeP() {
            super("Sorrowful Strike+", 17);
        }
    }

    private static abstract class _TwinShotT extends Card {
        _TwinShotT(String name, int damage) {
            super(name, Card.ATTACK, 1, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            entityProperty.canShootArrow = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.shootArrowForDamage(state.getEnemiesForWrite().getForWrite(idx), damage, this, 1, 2);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Twin Shot (Common) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 7 damage twice.
    //   Upgraded Effect: Shoot an Arrow to deal 10 damage twice.
    public static class TwinShot extends _TwinShotT {
        public TwinShot() { super("Twin Shot", 7); }
    }

    public static class TwinShotP extends _TwinShotT {
        public TwinShotP() { super("Twin Shot+", 10); }
    }

    private static abstract class _WahHammerT extends Card {
        _WahHammerT(String name, int damage) {
            super(name, Card.ATTACK, 1, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            entityProperty.addPossibleBuff(PlayerBuff.WAH_MELODY);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            Enemy enemy = state.getEnemiesForWrite().getForWrite(idx);
            int baseDamage = enemy.getImpaled() > 0 ? damage * 2 : damage;
            state.playerDoDamageToEnemy(enemy, baseDamage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Wah Hammer (Common) - 1 energy, Attack
    //   Effect: Deal 9 damage. Deals double damage to Impaled enemies.
    //   Upgraded Effect: Deal 11 damage. Deals double damage to Impaled enemies.
    public static class WahHammer extends _WahHammerT {
        public WahHammer() {
            super("Wah Hammer", 9);
        }
    }

    public static class WahHammerP extends _WahHammerT {
        public WahHammerP() {
            super("Wah Hammer+", 11);
        }
    }

    private static abstract class _WahSweepT extends Card {
        _WahSweepT(String name, int damage) {
            super(name, Card.ATTACK, 1, Card.COMMON);
            this.damage = damage;
            entityProperty.addPossibleBuff(PlayerBuff.WAH_MELODY);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                state.playerDoDamageToEnemy(enemy, damage, this);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Wah Sweep (Common) - 1 energy, Attack
    //   Effect: Deal 8 damage to ALL enemies.
    //   Upgraded Effect: Deal 11 damage to ALL enemies.
    public static class WahSweep extends _WahSweepT {
        public WahSweep() {
            super("Wah Sweep", 8);
        }
    }

    public static class WahSweepP extends _WahSweepT {
        public WahSweepP() {
            super("Wah Sweep+", 11);
        }
    }

    private static abstract class _WahTouchT extends Card {
        private final int vulnerable;

        _WahTouchT(String name, int damage, int vulnerable) {
            super(name, Card.ATTACK, 1, Card.COMMON);
            this.damage = damage;
            this.vulnerable = vulnerable;
            entityProperty.selectEnemy = true;
            entityProperty.addPossibleBuff(PlayerBuff.WAH_MELODY);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            Enemy enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            enemy.applyDebuff(state, DebuffType.VULNERABLE, vulnerable);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Wah Touch (Common) - 1 energy, Attack
    //   Effect: Deal 6 damage. Apply 1 Vulnerable.
    //   Upgraded Effect: Deal 8 damage. Apply 2 Vulnerable.
    public static class WahTouch extends _WahTouchT {
        public WahTouch() {
            super("Wah Touch", 6, 1);
        }
    }

    public static class WahTouchP extends _WahTouchT {
        public WahTouchP() {
            super("Wah Touch+", 8, 2);
        }
    }

    // **************************************************************************************************
    // ********************************************* Uncommon *******************************************
    // **************************************************************************************************

    private static abstract class _AllIsWellT extends Card {
        private final int block;

        _AllIsWellT(String name, int block) {
            super(name, Card.POWER, 1, Card.UNCOMMON);
            this.block = block;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("AllIsWell", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 20.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardCreationHandler("AllIsWell", new OnCardCreationHandler() {
                @Override public void handle(GameState state, int cardIdx) {
                    if (state.properties.cardDict[cardIdx].getBaseCard() instanceof CardOther2.Sadness) {
                        state.playerGainBlockNotFromCardPlay(state.getCounterForRead()[counterIdx]);
                    }
                }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += block;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // All Is Well (Uncommon) - 1 energy, Power
    //   Effect: Whenever you create a Sadness, gain 4 Block.
    //   Upgraded Effect: Whenever you create a Sadness, gain 6 Block.
    public static class AllIsWell extends _AllIsWellT {
        public AllIsWell() {
            super("All Is Well", 4);
        }
    }

    public static class AllIsWellP extends _AllIsWellT {
        public AllIsWellP() {
            super("All Is Well+", 6);
        }
    }

    private static abstract class _AnguishT extends Card {
        _AnguishT(String name, int damage) {
            super(name, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("SadnessCreated", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[state.properties.sadnessCreatedCounterIdx] / 10.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }

                @Override public void onRegister(int idx) {
                    state.properties.sadnessCreatedCounterIdx = idx;
                }
            });
            state.properties.addOnCardCreationHandler("SadnessCreated", new OnCardCreationHandler() {
                @Override public void handle(GameState state, int cardIdx) {
                    if (state.properties.cardDict[cardIdx].getBaseCard() instanceof CardOther2.Sadness) {
                        state.getCounterForWrite()[state.properties.sadnessCreatedCounterIdx]++;
                    }
                }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int created = state.getCounterForRead()[state.properties.sadnessCreatedCounterIdx];
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage * (created + 1), this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Anguish (Uncommon) - 1 energy, Attack
    //   Effect: Deal 6 damage. Deals 6 additional damage for each Sadness you have created this combat.
    //   Upgraded Effect: Deal 7 damage. Deals 7 additional damage for each Sadness you have created this combat.
    public static class Anguish extends _AnguishT {
        public Anguish() {
            super("Anguish", 6);
        }
    }

    public static class AnguishP extends _AnguishT {
        public AnguishP() {
            super("Anguish+", 7);
        }
    }

    private static abstract class _BlossomShotT extends Card {
        _BlossomShotT(String name, int damage) {
            super(name, Card.ATTACK, 2, Card.UNCOMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            entityProperty.canShootArrow = true;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerStretchCounter(this);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int dealt = state.shootArrowForDamage(state.getEnemiesForWrite().getForWrite(idx), damage, this, 1);
            if (dealt > 0) {
                state.getCounterForWrite()[state.properties.stretchCounterIdx] += dealt;
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Blossom Shot (Uncommon) - 2 energy, Attack
    //   Effect: Shoot an Arrow to deal 11 damage and gain Stretch equal to the damage dealt.
    //   Upgraded Effect: Shoot an Arrow to deal 14 damage and gain Stretch equal to the damage dealt.
    public static class BlossomShot extends _BlossomShotT {
        public BlossomShot() {
            super("Blossom Shot", 11);
        }
    }

    public static class BlossomShotP extends _BlossomShotT {
        public BlossomShotP() {
            super("Blossom Shot+", 14);
        }
    }

    private static abstract class _BlotOutTheSkyT extends Card {
        _BlotOutTheSkyT(String name, int cost) {
            super(name, Card.SKILL, cost, Card.UNCOMMON);
            exhaustWhenPlayed = true;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return CardManager.getCharacterCards(properties.character, false).stream()
                    .filter(card -> card.entityProperty.canShootArrow)
                    .map(card -> card.getTemporaryCostIfPossible(0))
                    .toList();
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (generatedCardIdxes.length > 0) {
                state.setIsStochastic();
                int randomIdx = state.getSearchRandomGen().nextInt(
                        generatedCardIdxes.length, RandomGenCtx.RandomCardGen, new Tuple<>(state, generatedCardIdxes));
                state.addCardToHand(state.createCard(generatedCardIdxes[randomIdx]));
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Blot out the Sky (Uncommon) - 1 energy, Skill
    //   Effect: Add a random card that can Shoot into your Hand. It's free to play this turn. Exhaust.
    //   Upgraded Effect (0 energy): Add a random card that can Shoot into your Hand. It's free to play this turn. Exhaust.
    public static class BlotOutTheSky extends _BlotOutTheSkyT {
        public BlotOutTheSky() {
            super("Blot out the Sky", 1);
        }
    }

    public static class BlotOutTheSkyP extends _BlotOutTheSkyT {
        public BlotOutTheSkyP() {
            super("Blot out the Sky+", 0);
        }
    }

    private static abstract class _BraceT extends Card {
        private final int aim;

        _BraceT(String name, int aim) {
            super(name, Card.SKILL, -1, Card.UNCOMMON);
            this.aim = aim;
            isXCost = true;
            entityProperty.canModifyAim = true;
        }

        @Override public int energyCost(GameState state) {
            return state.energy;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[state.properties.aimCounterIdx] += aim * energyUsed;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Brace (Uncommon) - X energy, Skill
    //   Effect: Gain 8 Aim X times.
    //   Upgraded Effect: Gain 11 Aim X times.
    public static class Brace extends _BraceT {
        public Brace() {
            super("Brace", 8);
        }
    }

    public static class BraceP extends _BraceT {
        public BraceP() {
            super("Brace+", 11);
        }
    }

    private static abstract class _ChoKiT extends Card {
        private final int block;

        _ChoKiT(String name, int block) {
            super(name, Card.SKILL, 1, Card.UNCOMMON);
            this.block = block;
            entityProperty.addPossibleBuff(PlayerBuff.CHO_MELODY);
            entityProperty.addPossibleBuff(PlayerBuff.KI_MELODY);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerStretchCounter(this);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Cho Ki (Uncommon) - 1 energy, Skill
    //   Effect: Gain 8 Block. Regain any spent Stretch.
    //   Upgraded Effect: Gain 11 Block. Regain any spent Stretch.
    public static class ChoKi extends _ChoKiT {
        public ChoKi() {
            super("Cho Ki", 8);
        }
    }

    public static class ChoKiP extends _ChoKiT {
        public ChoKiP() {
            super("Cho Ki+", 11);
        }
    }

    private static abstract class _ChoLimbsT extends Card {
        private final int block;

        _ChoLimbsT(String name, int block) {
            super(name, Card.SKILL, 2, Card.UNCOMMON);
            this.block = block;
            entityProperty.addPossibleBuff(PlayerBuff.CHO_MELODY);
        }

        @Override public int energyCost(GameState state) {
            return state.hasBuff(PlayerBuff.WAH_MELODY) || state.hasBuff(PlayerBuff.KI_MELODY) ? 0 : 2;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.playerGainBlock(block);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Cho Limbs (Uncommon) - 2 energy, Skill
    //   Effect: Gain 5 Block twice. Costs 2 less energy if you have a Wah Melody or Ki Melody.
    //   Upgraded Effect: Gain 7 Block twice. Costs 2 less energy if you have a Wah Melody or Ki Melody.
    public static class ChoLimbs extends _ChoLimbsT {
        public ChoLimbs() {
            super("Cho Limbs", 5);
        }
    }

    public static class ChoLimbsP extends _ChoLimbsT {
        public ChoLimbsP() {
            super("Cho Limbs+", 7);
        }
    }

    // No need to implement Compost: Multiplayer

    private static abstract class _DislikeYouT extends Card {
        private final int shotBonus;

        _DislikeYouT(String name, int damage, int shotBonus) {
            super(name, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
            this.shotBonus = shotBonus;
            entityProperty.selectEnemy = true;
            entityProperty.dislikeYouEnemy = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            Enemy enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            if (enemy.isAlive()) {
                enemy.applyDebuff(state, DebuffType.DISLIKE_YOU, shotBonus);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Dislike You (Uncommon) - 1 energy, Attack
    //   Effect: Deal 8 damage. The enemy takes 50% additional damage from Shots this turn.
    //   Upgraded Effect: Deal 9 damage. The enemy takes 75% additional damage from Shots this turn.
    public static class DislikeYou extends _DislikeYouT {
        public DislikeYou() {
            super("Dislike You", 8, 50);
        }
    }

    public static class DislikeYouP extends _DislikeYouT {
        public DislikeYouP() {
            super("Dislike You+", 9, 75);
        }
    }

    // No need to implement Enrapture: Multiplayer

    private static abstract class _EpicRetrievalT extends Card {
        private final int energyGain;

        _EpicRetrievalT(String name, int damage, int energyGain) {
            super(name, Card.ATTACK, 2, Card.UNCOMMON);
            this.damage = damage;
            this.energyGain = energyGain;
            entityProperty.selectEnemy = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            Enemy enemy = state.getEnemiesForWrite().getForWrite(idx);
            int impaledBefore = enemy.getImpaled();
            state.playerDoDamageToEnemy(enemy, damage, this);
            if (enemy.getImpaled() < impaledBefore) {
                state.gainEnergy(energyGain);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Epic Retrieval (Uncommon) - 2 energy, Attack
    //   Effect: Deal 15 damage. If this Dislodges an Arrow, gain 3 energy.
    //   Upgraded Effect: Deal 20 damage. If this Dislodges an Arrow, gain 4 energy.
    public static class EpicRetrieval extends _EpicRetrievalT {
        public EpicRetrieval() {
            super("Epic Retrieval", 15, 3);
        }
    }

    public static class EpicRetrievalP extends _EpicRetrievalT {
        public EpicRetrievalP() {
            super("Epic Retrieval+", 20, 4);
        }
    }

    private static abstract class _ExplosiveArrowsT extends Card {
        private final int damage;

        _ExplosiveArrowsT(String name, int damage) {
            super(name, Card.POWER, 1, Card.UNCOMMON);
            this.damage = damage;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("ExplosiveArrows", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 8.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() { return 1; }

                @Override public void onRegister(int idx) { state.properties.explosiveArrowsCounterIdx = idx; }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += damage;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Explosive Arrows (Uncommon) - 1 energy, Power
    //   Effect: Whenever you Impale an enemy, deal 8 damage to ALL enemies.
    //   Upgraded Effect: Whenever you Impale an enemy, deal 11 damage to ALL enemies.
    public static class ExplosiveArrows extends _ExplosiveArrowsT {
        public ExplosiveArrows() { super("Explosive Arrows", 8); }
    }

    public static class ExplosiveArrowsP extends _ExplosiveArrowsT {
        public ExplosiveArrowsP() { super("Explosive Arrows+", 11); }
    }

    private static abstract class _GrowthT extends Card {
        private final int block;

        _GrowthT(String name, int block) {
            super(name, Card.SKILL, 1, Card.UNCOMMON);
            this.block = block;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            int[] positions = new int[state.handArrLen];
            int count = 0;
            for (int i = 0; i < state.handArrLen; i++) {
                if (state.properties.cardDict[state.getHandArrForRead()[i]].getBaseCard() instanceof CardOther2.Sadness) {
                    positions[count++] = i;
                }
            }
            if (count > 0) {
                state.setIsStochastic();
                int selected = state.getSearchRandomGen().nextInt(count, RandomGenCtx.RandomCardGen, new Tuple<>(state, positions));
                state.transformCard(state.getHandArrForWrite(), positions[selected], state.createCard(state.properties.findCardIndex(this)));
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Growth (Uncommon) - 1 energy, Skill
    //   Effect: Gain 8 Block. Transform 1 random Sadness in your hand into a copy of this card.
    //   Upgraded Effect: Gain 11 Block. Transform 1 random Sadness in your hand into a copy of this card.
    public static class Growth extends _GrowthT {
        public Growth() {
            super("Growth", 8);
        }
    }

    public static class GrowthP extends _GrowthT {
        public GrowthP() {
            super("Growth+", 11);
        }
    }

    private static abstract class _HarmonicShieldT extends Card {
        private final int blockPerMelody;

        _HarmonicShieldT(String name, int blockPerMelody) {
            super(name, Card.SKILL, 1, Card.UNCOMMON);
            this.blockPerMelody = blockPerMelody;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int melodies = 0;
            if (state.hasBuff(PlayerBuff.WAH_MELODY)) melodies++;
            if (state.hasBuff(PlayerBuff.CHO_MELODY)) melodies++;
            if (state.hasBuff(PlayerBuff.KI_MELODY)) melodies++;
            state.playerGainBlock(blockPerMelody * (melodies + 1));
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Harmonic Shield (Uncommon) - 1 energy, Skill
    //   Effect: Gain 4 Block. Gain 4 additional Block for each Melody you have
    //   Upgraded Effect: Gain 6 Block. Gain 6 additional Block for each Melody you have
    public static class HarmonicShield extends _HarmonicShieldT {
        public HarmonicShield() {
            super("Harmonic Shield", 4);
        }
    }

    public static class HarmonicShieldP extends _HarmonicShieldT {
        public HarmonicShieldP() {
            super("Harmonic Shield+", 6);
        }
    }

    private static abstract class _HeavyShotT extends Card {
        private final int aimMultiplier;

        _HeavyShotT(String name, int damage, int aimMultiplier) {
            super(name, Card.ATTACK, 2, Card.UNCOMMON);
            this.damage = damage;
            this.aimMultiplier = aimMultiplier;
            entityProperty.selectEnemy = true;
            entityProperty.canShootArrow = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.shootArrowForDamage(state.getEnemiesForWrite().getForWrite(idx), damage, this, aimMultiplier);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Heavy Shot (Uncommon) - 2 energy, Attack
    //   Effect: Shoot an Arrow to deal 16 damage. Aim affects this card 3 times.
    //   Upgraded Effect: Shoot an Arrow to deal 17 damage. Aim affects this card 4 times.
    public static class HeavyShot extends _HeavyShotT {
        public HeavyShot() {
            super("Heavy Shot", 16, 3);
        }
    }

    public static class HeavyShotP extends _HeavyShotT {
        public HeavyShotP() {
            super("Heavy Shot+", 17, 4);
        }
    }

    private static abstract class _HiddenRootsT extends Card {
        private final int stretch;
        private final GameProperties.LocalCounterRegistrant stretchRegistrant = new GameProperties.LocalCounterRegistrant();

        _HiddenRootsT(String name, int stretch) {
            super(name, Card.POWER, 1, Card.UNCOMMON);
            this.stretch = stretch;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerStretchCounter(stretchRegistrant);
            state.properties.registerCounter("HiddenRoots", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 20.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addStartOfTurnHandler("HiddenRoots", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.getCounterForWrite()[state.properties.stretchCounterIdx] += state.getCounterForRead()[counterIdx];
                }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += stretch;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Hidden Roots (Uncommon) - 1 energy, Power
    //   Effect: At the start of your turn, gain 3 Stretch.
    //   Upgraded Effect: At the start of your turn, gain 4 Stretch.
    public static class HiddenRoots extends _HiddenRootsT {
        public HiddenRoots() {
            super("Hidden Roots", 3);
        }
    }

    public static class HiddenRootsP extends _HiddenRootsT {
        public HiddenRootsP() {
            super("Hidden Roots+", 4);
        }
    }

    private static abstract class _HobblingShotT extends Card {
        private final int debuff;

        _HobblingShotT(String name, int damage, int debuff) {
            super(name, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
            this.debuff = debuff;
            entityProperty.selectEnemy = true;
            entityProperty.canShootArrow = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            Enemy enemy = state.getEnemiesForWrite().getForWrite(idx);
            if (state.tryShootArrow(enemy, damage, this) && enemy.isAlive()) {
                enemy.applyDebuff(state, DebuffType.WEAK, debuff);
                enemy.applyDebuff(state, DebuffType.VULNERABLE, debuff);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Hobbling Shot (Uncommon) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 13 damage and apply 1 Weak and Vulnerable.
    //   Upgraded Effect: Shoot an Arrow to deal 14 damage and apply 2 Weak and Vulnerable.
    public static class HobblingShot extends _HobblingShotT {
        public HobblingShot() {
            super("Hobbling Shot", 13, 1);
        }
    }

    public static class HobblingShotP extends _HobblingShotT {
        public HobblingShotP() {
            super("Hobbling Shot+", 14, 2);
        }
    }

    private static abstract class _KiRestT extends Card {
        private final int energyNextTurn;
        private final GameProperties.LocalCounterRegistrant retainRegistrant = new GameProperties.LocalCounterRegistrant();

        _KiRestT(String name, int energyNextTurn) {
            super(name, Card.SKILL, 2, Card.UNCOMMON);
            this.energyNextTurn = energyNextTurn;
            entityProperty.addPossibleBuff(PlayerBuff.KI_MELODY);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerEnergyNextTurnCounter(state, this);
            state.properties.registerRetainHandCounter(retainRegistrant);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += energyNextTurn;
            if (state.hasBuff(PlayerBuff.WAH_MELODY) || state.hasBuff(PlayerBuff.CHO_MELODY)) {
                state.getCounterForWrite()[retainRegistrant.getCounterIdx(state.properties)]++;
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Ki Rest (Uncommon) - 2 energy, Skill
    //   Effect: Next turn, gain 4 energy. If you have a Wah Melody or Cho Melody, Retain your Hand this turn.
    //   Upgraded Effect: Next turn, gain 5 energy. If you have a Wah Melody or Cho Melody, Retain your Hand this turn.
    public static class KiRest extends _KiRestT {
        public KiRest() {
            super("Ki Rest", 4);
        }
    }

    public static class KiRestP extends _KiRestT {
        public KiRestP() {
            super("Ki Rest+", 5);
        }
    }

    private static abstract class _LockedInT extends Card {
        _LockedInT(String name, int cost) {
            super(name, Card.SKILL, cost, Card.UNCOMMON);
            entityProperty.selectFromDeck = true;
        }

        @Override public boolean canSelectCard(Card card) {
            return card.getBaseCard().entityProperty.canShootArrow;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.removeCardFromDeck(idx, false);
            state.addCardToHand(idx);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Locked In (Uncommon) - 1 energy, Skill
    //   Effect: Put a card that can Shoot from your Draw Pile into your Hand.
    //   Upgraded Effect (0 energy): Put a card that can Shoot from your Draw Pile into your Hand.
    public static class LockedIn extends _LockedInT {
        public LockedIn() {
            super("Locked In", 1);
        }
    }

    public static class LockedInP extends _LockedInT {
        public LockedInP() {
            super("Locked In+", 0);
        }
    }

    private static abstract class _PunchOfJoyT extends Card {
        private final int transformations;

        _PunchOfJoyT(String name, int damage, int transformations) {
            super(name, Card.ATTACK, 2, Card.UNCOMMON);
            this.damage = damage;
            this.transformations = transformations;
            entityProperty.selectEnemy = true;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardColorless2.Joy());
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            for (int i = 0; i < transformations; i++) {
                if (!transformRandomSadnessToJoy(state, generatedCardIdx)) break;
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Punch of Joy (Uncommon) - 2 energy, Attack
    //   Effect: Deal 14 damage. Transform 1 random Sadness in your Hand into Joy.
    //   Upgraded Effect: Deal 16 damage. Transform 2 random Sadness in your Hand into Joy.
    public static class PunchOfJoy extends _PunchOfJoyT {
        public PunchOfJoy() {
            super("Punch of Joy", 14, 1);
        }
    }

    public static class PunchOfJoyP extends _PunchOfJoyT {
        public PunchOfJoyP() {
            super("Punch of Joy+", 16, 2);
        }
    }

    private static abstract class _QuiverT extends Card {
        _QuiverT(String name, boolean innate) {
            super(name, Card.POWER, 1, Card.UNCOMMON);
            this.innate = innate;
            entityProperty.canShootArrow = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[state.properties.arrowCounterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Quiver (Uncommon) - 1 energy, Power
    //   Effect: Gain 1 additional Arrow.
    //   Upgraded Effect: Innate. Gain 1 additional Arrow.
    public static class Quiver extends _QuiverT {
        public Quiver() { super("Quiver", false); }
    }

    public static class QuiverP extends _QuiverT {
        public QuiverP() { super("Quiver+", true); }
    }

    private static abstract class _RapidShotT extends Card {
        private final int hits;

        _RapidShotT(String name, int hits) {
            super(name, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = 3;
            this.hits = hits;
            entityProperty.selectEnemy = true;
            entityProperty.canShootArrow = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.shootArrowForDamage(state.getEnemiesForWrite().getForWrite(idx), damage, this, 1, hits);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Rapid Shot (Uncommon) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 3 damage 3 times.
    //   Upgraded Effect: Shoot an Arrow to deal 3 damage 4 times.
    public static class RapidShot extends _RapidShotT {
        public RapidShot() {
            super("Rapid Shot", 3);
        }
    }

    public static class RapidShotP extends _RapidShotT {
        public RapidShotP() {
            super("Rapid Shot+", 4);
        }
    }

    private static abstract class _RhythmStrikeT extends Card {
        _RhythmStrikeT(String name, int damage) {
            super(name, Card.ATTACK, 0, Card.UNCOMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            Enemy enemy = state.getEnemiesForWrite().getForWrite(idx);
            int hits = 1;
            if (state.hasBuff(PlayerBuff.WAH_MELODY)) hits++;
            if (state.hasBuff(PlayerBuff.CHO_MELODY)) hits++;
            if (state.hasBuff(PlayerBuff.KI_MELODY)) hits++;
            for (int i = 0; i < hits && enemy.isAlive(); i++) {
                state.playerDoDamageToEnemy(enemy, damage, this);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Rhythm Strike (Uncommon) - 0 energy, Attack
    //   Effect: Deal 4 damage. Hits an additional time for each Melody you have.
    //   Upgraded Effect: Deal 5 damage. Hits an additional time for each Melody you have.
    public static class RhythmStrike extends _RhythmStrikeT {
        public RhythmStrike() {
            super("Rhythm Strike", 4);
        }
    }

    public static class RhythmStrikeP extends _RhythmStrikeT {
        public RhythmStrikeP() {
            super("Rhythm Strike+", 5);
        }
    }

    private static abstract class _RummageT extends Card {
        private final int draw;

        _RummageT(String name, int draw) {
            super(name, Card.SKILL, 1, Card.UNCOMMON);
            this.draw = draw;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardOther2.Sadness());
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.draw(draw);
            state.addCardToHand(state.createCard(generatedCardIdx));
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Rummage (Uncommon) - 1 energy, Skill
    //   Effect: Draw 3 cards. Add a Sadness into your Hand.
    //   Upgraded Effect: Draw 4 cards. Add a Sadness into your Hand.
    public static class Rummage extends _RummageT {
        public Rummage() {
            super("Rummage", 3);
        }
    }

    public static class RummageP extends _RummageT {
        public RummageP() {
            super("Rummage+", 4);
        }
    }

    private static abstract class _SerratedArrowsT extends Card {
        private final int bonus;

        _SerratedArrowsT(String name, int bonus) {
            super(name, Card.POWER, 1, Card.UNCOMMON);
            this.bonus = bonus;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("SerratedArrows", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 100.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }

                @Override public void onRegister(int idx) {
                    state.properties.serratedArrowsCounterIdx = idx;
                }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += bonus;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Serrated Arrows (Uncommon) - 1 energy, Power
    //   Effect: Impaled enemies take 50% more damage from your Attacks.
    //   Upgraded Effect: Impaled enemies take 75% more damage from your Attacks.
    public static class SerratedArrows extends _SerratedArrowsT {
        public SerratedArrows() { super("Serrated Arrows", 50); }
    }

    public static class SerratedArrowsP extends _SerratedArrowsT {
        public SerratedArrowsP() { super("Serrated Arrows+", 75); }
    }

    private static abstract class _SongPathT extends Card {
        private final int block;

        _SongPathT(String name, int block) {
            super(name, Card.POWER, 1, Card.UNCOMMON);
            this.block = block;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("SongPath", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 10.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() { return 1; }
            });
            state.properties.addOnMelodyGainHandler("SongPath", new GameEventMelodyGainHandler() {
                @Override public void handle(GameState state, PlayerBuff melody) {
                    if (melody == PlayerBuff.CHO_MELODY) {
                        state.playerGainBlock(state.getCounterForRead()[counterIdx]);
                    }
                }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += block;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Song Path (Uncommon) - 1 energy, Power
    //   Effect: Whenever you gain a Cho Melody, gain 4 Block.
    //   Upgraded Effect: Whenever you gain a Cho Melody, gain 6 Block.
    public static class SongPath extends _SongPathT {
        public SongPath() { super("Song Path", 4); }
    }

    public static class SongPathP extends _SongPathT {
        public SongPathP() { super("Song Path+", 6); }
    }

    private static abstract class _SteadyCadenceT extends Card {
        _SteadyCadenceT(String name, int damage) {
            super(name, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            int melodies = 0;
            if (state.hasBuff(PlayerBuff.WAH_MELODY)) melodies++;
            if (state.hasBuff(PlayerBuff.CHO_MELODY)) melodies++;
            if (state.hasBuff(PlayerBuff.KI_MELODY)) melodies++;
            state.draw(melodies);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Steady Cadence (Uncommon) - 1 energy, Attack
    //   Effect: Deal 10 damage. Draw 1 card for each Melody you have.
    //   Upgraded Effect: Deal 13 damage. Draw 1 card for each Melody you have.
    public static class SteadyCadence extends _SteadyCadenceT {
        public SteadyCadence() { super("Steady Cadence", 10); }
    }

    public static class SteadyCadenceP extends _SteadyCadenceT {
        public SteadyCadenceP() { super("Steady Cadence+", 13); }
    }

    private static abstract class _TimberT extends Card {
        private final int sweepDamage;

        _TimberT(String name, int damage, int sweepDamage) {
            super(name, Card.ATTACK, 3, Card.UNCOMMON);
            this.damage = damage;
            this.sweepDamage = sweepDamage;
            entityProperty.selectEnemy = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            Enemy target = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(target, damage, this);
            if (target.getHealth() <= 0) {
                for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                    state.playerDoDamageToEnemy(enemy, sweepDamage, this);
                }
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Timber (Uncommon) - 3 energy, Attack
    //   Effect: Deal 20 damage. If this kills an enemy, deal 30 damage to ALL enemies.
    //   Upgraded Effect: Deal 25 damage. If this kills an enemy, deal 35 damage to ALL enemies.
    public static class Timber extends _TimberT {
        public Timber() { super("Timber", 20, 30); }
    }

    public static class TimberP extends _TimberT {
        public TimberP() { super("Timber+", 25, 35); }
    }

    private static abstract class _TrickShotT extends Card {
        private final int draw;

        _TrickShotT(String name, int damage, int draw) {
            super(name, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
            this.draw = draw;
            entityProperty.selectEnemy = true;
            entityProperty.canShootArrow = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.tryShootArrow(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            state.draw(draw);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Trick Shot (Uncommon) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 12 damage and draw 2 cards.
    //   Upgraded Effect: Shoot an Arrow to deal 14 damage and draw 3 cards.
    public static class TrickShot extends _TrickShotT {
        public TrickShot() { super("Trick Shot", 12, 2); }
    }

    public static class TrickShotP extends _TrickShotT {
        public TrickShotP() { super("Trick Shot+", 14, 3); }
    }

    private static abstract class _TuneT extends Card {
        private final int upgrades;

        _TuneT(String name, int upgrades) {
            super(name, Card.POWER, 1, Card.UNCOMMON);
            this.upgrades = upgrades;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return cards.stream().map(card -> card.getUpgrade(properties)).filter(card -> card != null).toList();
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Tune", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 5.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() { return 1; }

                @Override public void onRegister(int idx) { state.properties.tuneCounterIdx = idx; }
            });
            state.properties.addOnMelodyGainHandler("Tune", new GameEventMelodyGainHandler() {
                @Override public void handle(GameState state, PlayerBuff melody) {
                    if (melody == PlayerBuff.KI_MELODY) {
                        int amount = state.getCounterForRead()[counterIdx];
                        for (int i = 0; i < amount; i++) {
                            int position = GameStateUtils.getRandomCardInHand(state,
                                    (card, cardIdx) -> state.properties.upgradeIdxes[cardIdx] >= 0);
                            if (position < 0) break;
                            int cardIdx = state.getHandArrForRead()[position];
                            state.transformCard(state.getHandArrForWrite(), position, state.properties.upgradeIdxes[cardIdx]);
                        }
                    }
                }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += upgrades;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Tune (Uncommon) - 1 energy, Power
    //   Effect: Whenever you gain a Ki Melody, Upgrade 1 random card in your Hand.
    //   Upgraded Effect: Whenever you gain a Ki Melody, Upgrade 2 random cards in your Hand.
    public static class Tune extends _TuneT {
        public Tune() { super("Tune", 1); }
    }

    public static class TuneP extends _TuneT {
        public TuneP() { super("Tune+", 2); }
    }

    private static abstract class _UprootT extends Card {
        private final int vulnerable;

        _UprootT(String name, int vulnerable) {
            super(name, Card.SKILL, 0, Card.UNCOMMON);
            this.vulnerable = vulnerable;
            entityProperty.selectEnemy = true;
            entityProperty.vulnEnemy = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            Enemy enemy = state.getEnemiesForWrite().getForWrite(idx);
            if (enemy.getImpaled() > 0) {
                state.dislodgeArrows(enemy);
                enemy.applyDebuff(state, DebuffType.VULNERABLE, vulnerable);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Uproot (Uncommon) - 0 energy, Skill
    //   Effect: If the enemy is Impaled, Dislodge and apply 3 Vulnerable.
    //   Upgraded Effect: If the enemy is Impaled, Dislodge and apply 4 Vulnerable.
    public static class Uproot extends _UprootT {
        public Uproot() { super("Uproot", 3); }
    }

    public static class UprootP extends _UprootT {
        public UprootP() { super("Uproot+", 4); }
    }

    private static abstract class _ViolentChordT extends Card {
        private final int melodyDamage;

        _ViolentChordT(String name, int melodyDamage) {
            super(name, Card.POWER, 1, Card.UNCOMMON);
            this.melodyDamage = melodyDamage;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("ViolentChord", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 12.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() { return 1; }
            });
            state.properties.addOnMelodyGainHandler("ViolentChord", new GameEventMelodyGainHandler() {
                @Override public void handle(GameState state, PlayerBuff melody) {
                    if (melody == PlayerBuff.WAH_MELODY) {
                        for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                            state.playerDoDamageToEnemy(enemy, state.getCounterForRead()[counterIdx], _ViolentChordT.this);
                        }
                    }
                }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += melodyDamage;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Violent Chord (Uncommon) - 1 energy, Power
    //   Effect: Whenever you gain a Wah Melody, deal 7 damage to ALL enemies.
    //   Upgraded Effect: Whenever you gain a Wah Melody, deal 9 damage to ALL enemies.
    public static class ViolentChord extends _ViolentChordT {
        public ViolentChord() { super("Violent Chord", 7); }
    }

    public static class ViolentChordP extends _ViolentChordT {
        public ViolentChordP() { super("Violent Chord+", 9); }
    }

    private static abstract class _VitriolT extends Card {
        private final int weak;

        _VitriolT(String name, int weak) {
            super(name, Card.SKILL, 0, Card.UNCOMMON);
            this.weak = weak;
            entityProperty.selectEnemy = true;
            entityProperty.weakEnemy = true;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardOther2.Sadness());
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getEnemiesForWrite().getForWrite(idx).applyDebuff(state, DebuffType.WEAK, weak);
            state.addCardToHand(state.createCard(generatedCardIdx));
            state.addCardToHand(state.createCard(generatedCardIdx));
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Vitriol (Uncommon) - 0 energy, Skill
    //   Effect: Apply 2 Weak. Add 2 Sadness into your Hand.
    //   Upgraded Effect: Apply 3 Weak. Add 2 Sadness into your Hand.
    public static class Vitriol extends _VitriolT {
        public Vitriol() { super("Vitriol", 2); }
    }

    public static class VitriolP extends _VitriolT {
        public VitriolP() { super("Vitriol+", 3); }
    }

    private static abstract class _WahBlastT extends Card {
        _WahBlastT(String name, int damage) {
            super(name, Card.ATTACK, 2, Card.UNCOMMON);
            this.damage = damage;
            entityProperty.addPossibleBuff(PlayerBuff.WAH_MELODY);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int hits = state.hasBuff(PlayerBuff.CHO_MELODY) || state.hasBuff(PlayerBuff.KI_MELODY) ? 2 : 1;
            for (int i = 0; i < hits; i++) {
                for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                    state.playerDoDamageToEnemy(enemy, damage, this);
                }
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Wah Blast (Uncommon) - 2 energy, Attack
    //   Effect: Deal 14 damage to ALL enemies. If you have a Cho Melody or Ki Melody, hits twice.
    //   Upgraded Effect: Deal 18 damage to ALL enemies. If you have a Cho Melody or Ki Melody, hits twice.
    public static class WahBlast extends _WahBlastT {
        public WahBlast() { super("Wah Blast", 14); }
    }

    public static class WahBlastP extends _WahBlastT {
        public WahBlastP() { super("Wah Blast+", 18); }
    }

    private static abstract class _WahChoT extends Card {
        private final int block;

        _WahChoT(String name, int amount) {
            super(name, Card.ATTACK, 0, Card.UNCOMMON);
            this.damage = amount;
            this.block = amount;
            entityProperty.selectEnemy = true;
            entityProperty.addPossibleBuff(PlayerBuff.WAH_MELODY);
            entityProperty.addPossibleBuff(PlayerBuff.CHO_MELODY);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Wah Cho (Uncommon) - 0 energy, Attack
    //   Effect: Gain 3 Block. Deal 3 damage.
    //   Upgraded Effect: Gain 5 Block. Deal 5 damage.
    public static class WahCho extends _WahChoT {
        public WahCho() { super("Wah Cho", 3); }
    }

    public static class WahChoP extends _WahChoT {
        public WahChoP() { super("Wah Cho+", 5); }
    }

    private static abstract class _WahKiT extends Card {
        _WahKiT(String name, int damage) {
            super(name, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            entityProperty.selectFromDiscard = true;
            selectFromDiscardLater = true;
            entityProperty.putCardOnTopDeck = true;
            entityProperty.addPossibleBuff(PlayerBuff.WAH_MELODY);
            entityProperty.addPossibleBuff(PlayerBuff.KI_MELODY);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.actionCtx == GameActionCtx.SELECT_ENEMY) {
                Enemy enemy = state.getEnemiesForWrite().getForWrite(idx);
                for (int i = 0; i < 2 && enemy.isAlive(); i++) {
                    state.playerDoDamageToEnemy(enemy, damage, this);
                }
                return state.discardArrLen > 0 ? GameActionCtx.SELECT_CARD_DISCARD : GameActionCtx.PLAY_CARD;
            }
            state.removeCardFromDiscard(idx);
            state.addCardOnTopOfDeck(idx);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Wah Ki (Uncommon) - 1 energy, Attack
    //   Effect: Deal 3 damage 2 times. Put a card from your Discard Pile on top of your Draw Pile.
    //   Upgraded Effect: Deal 4 damage 2 times. Put a card from your Discard Pile on top of your Draw Pile.
    public static class WahKi extends _WahKiT {
        public WahKi() { super("Wah Ki", 3); }
    }

    public static class WahKiP extends _WahKiT {
        public WahKiP() { super("Wah Ki+", 4); }
    }

    private static abstract class _WhistlingArrowsT extends Card {
        private final int block;

        _WhistlingArrowsT(String name, int block) {
            super(name, Card.SKILL, 0, Card.UNCOMMON);
            this.block = block;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addOnArrowShotHandler("WhistlingArrows", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    for (int i = 0; i < state.discardArrLen && state.handArrLen < GameState.HAND_LIMIT; i++) {
                        int cardIdx = state.getDiscardArrForRead()[i];
                        if (state.properties.cardDict[cardIdx].getBaseCard() instanceof _WhistlingArrowsT) {
                            state.removeCardFromDiscardByPosition(i--);
                            state.addCardToHand(cardIdx);
                        }
                    }
                }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Whistling Arrows (Uncommon) - 0 energy, Skill
    //   Effect: Gain 3 Block. Whenever you Shoot an Arrow, return this to your Hand from the Discard Pile.
    //   Upgraded Effect: Gain 4 Block. Whenever you Shoot an Arrow, return this to your Hand from the Discard Pile.
    public static class WhistlingArrows extends _WhistlingArrowsT {
        public WhistlingArrows() { super("Whistling Arrows", 3); }
    }

    public static class WhistlingArrowsP extends _WhistlingArrowsT {
        public WhistlingArrowsP() { super("Whistling Arrows+", 4); }
    }

    private static abstract class _WrestT extends Card {
        private final int draw;

        _WrestT(String name, int draw) {
            super(name, Card.SKILL, 0, Card.UNCOMMON);
            this.draw = draw;
            entityProperty.selectEnemy = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            Enemy enemy = state.getEnemiesForWrite().getForWrite(idx);
            if (enemy.getImpaled() > 0) {
                state.dislodgeArrows(enemy);
                state.draw(draw);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Wrest (Uncommon) - 0 energy, Skill
    //   Effect: If the enemy is Impaled, Dislodge and draw 2 cards.
    //   Upgraded Effect: If the enemy is Impaled, Dislodge and draw 3 cards.
    public static class Wrest extends _WrestT {
        public Wrest() { super("Wrest", 2); }
    }

    public static class WrestP extends _WrestT {
        public WrestP() { super("Wrest+", 3); }
    }

    // No need to implement Yoga: Multiplayer

    // **************************************************************************************************
    // ********************************************* Rare ***********************************************
    // **************************************************************************************************

    private static abstract class _ArcheryT extends Card {
        private final int aim;

        _ArcheryT(String name, int aim) {
            super(name, Card.POWER, 1, Card.RARE);
            this.aim = aim;
            entityProperty.canModifyAim = true;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Archery", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 20.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addStartOfTurnHandler("Archery", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.getCounterForWrite()[state.properties.aimCounterIdx] += state.getCounterForRead()[counterIdx];
                }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += aim;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Archery (Rare) - 1 energy, Power
    //   Effect: At the start of your turn, gain 6 Aim.
    //   Upgraded Effect: At the start of your turn, gain 8 Aim.
    public static class Archery extends _ArcheryT {
        public Archery() {
            super("Archery", 6);
        }
    }

    public static class ArcheryP extends _ArcheryT {
        public ArcheryP() {
            super("Archery+", 8);
        }
    }

    private static abstract class _BounceT extends Card {
        private final int stretch;

        _BounceT(String name, int stretch) {
            super(name, Card.SKILL, 1, Card.RARE);
            this.stretch = stretch;
        }

        protected abstract Card createUsed();

        protected abstract Card createBase();

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[state.properties.stretchCounterIdx] += stretch;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(createUsed());
        }

        @Override public int onPlayTransformCardIdx(GameState state, int cardIdx) {
            return state.properties.findCardIndex(state.properties.cardDict[cardIdx].wrapAfterPlay(createUsed()));
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerStretchCounter(this);
            Card base = createBase();
            Card used = createUsed();
            int[] returnTransform = new int[state.properties.cardDict.length];
            Arrays.fill(returnTransform, -1);
            for (int i = 0; i < state.properties.cardDict.length; i++) {
                if (state.properties.cardDict[i].getBaseCard().equals(used)) {
                    returnTransform[i] = state.properties.findCardIndex(state.properties.cardDict[i].wrap(base));
                }
            }
            state.properties.addStartOfTurnHandler(used.cardName + "Return", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    for (int i = state.discardArrLen - 1; i >= 0; i--) {
                        int baseIdx = returnTransform[state.getDiscardArrForRead()[i]];
                        if (baseIdx >= 0) {
                            state.removeCardFromDiscardByPosition(i);
                            state.addCardToHand(baseIdx);
                        }
                    }
                    for (int i = state.deckArrLen - 1; i >= 0; i--) {
                        int baseIdx = returnTransform[state.getDeckArrForRead()[i]];
                        if (baseIdx >= 0) {
                            state.removeCardFromDeckByPosition(i);
                            state.addCardToHand(baseIdx);
                        }
                    }
                    for (int i = state.exhaustArrLen - 1; i >= 0; i--) {
                        int baseIdx = returnTransform[state.getExhaustArrForRead()[i]];
                        if (baseIdx >= 0) {
                            state.removeCardFromExhaustByPosition(i);
                            state.addCardToHand(baseIdx);
                        }
                    }
                }
            });
        }
    }

    // Bounce (Rare) - 1 energy, Skill
    //   Effect: Gain 8 Stretch. At the start of your next turn, return this to your Hand.
    //   Upgraded Effect: Gain 11 Stretch. At the start of your next turn, return this to your Hand.
    public static class Bounce extends _BounceT {
        public Bounce() { super("Bounce", 8); }

        @Override protected Card createUsed() { return new BounceUsed(); }

        @Override protected Card createBase() { return new Bounce(); }
    }

    public static class BounceP extends _BounceT {
        public BounceP() { super("Bounce+", 11); }

        @Override protected Card createUsed() { return new BounceUsedP(); }

        @Override protected Card createBase() { return new BounceP(); }
    }

    public static class BounceUsed extends Card {
        public BounceUsed() { super("Bounce (Used)", Card.SKILL, 1, Card.RARE); }
    }

    public static class BounceUsedP extends Card {
        public BounceUsedP() { super("Bounce+ (Used)", Card.SKILL, 1, Card.RARE); }
    }

    private static abstract class _BrightenUpT extends Card {
        private final int joy;

        _BrightenUpT(String name, int joy) {
            super(name, Card.SKILL, 1, Card.RARE);
            this.joy = joy;
            exhaustWhenPlayed = true;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardOther2.Sadness(), new CardColorless2.Joy());
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (int i = 0; i < 2; i++) {
                state.addCardToHand(state.createCard(generatedCardIdxes[0]));
            }
            for (int i = 0; i < joy; i++) {
                state.addCardToHand(state.createCard(generatedCardIdxes[1]));
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Brighten Up (Rare) - 1 energy, Skill
    //   Effect: Add 2 Sadness to your Hand. Add 2 Joy to your Hand. Exhaust.
    //   Upgraded Effect: Add 2 Sadness to your Hand. Add 3 Joy to your Hand. Exhaust.
    public static class BrightenUp extends _BrightenUpT {
        public BrightenUp() { super("Brighten Up", 2); }
    }

    public static class BrightenUpP extends _BrightenUpT {
        public BrightenUpP() { super("Brighten Up+", 3); }
    }

    private static abstract class _ChoChorusT extends Card {
        private final int block;

        _ChoChorusT(String name, int block) {
            super(name, Card.SKILL, 3, Card.RARE);
            this.block = block;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("ChoChorus", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx];
                    return idx + 1;
                }

                @Override public int getInputLenDelta() { return 1; }

                @Override public void onRegister(int idx) { state.properties.choChorusCounterIdx = idx; }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.getCounterForWrite()[counterIdx] = 1;
            state.addGameActionToStartOfDeque(new ChoChorusContinueAction());
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Cho Chorus (Rare) - 3 energy, Skill
    //   Effect: Gain 14 Block. Play ALL “Wah” and “Ki” cards in your Hand.
    //   Upgraded Effect: Gain 18 Block. Play ALL “Wah” and “Ki” cards in your Hand.
    public static class ChoChorus extends _ChoChorusT {
        public ChoChorus() { super("Cho Chorus", 14); }
    }

    public static class ChoChorusP extends _ChoChorusT {
        public ChoChorusP() { super("Cho Chorus+", 18); }
    }

    private static abstract class _CodaT extends Card {
        _CodaT(String name, int damage) {
            super(name, Card.ATTACK, 6, Card.RARE);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        @Override public int energyCost(GameState state) {
            int melodies = 0;
            if (state.hasBuff(PlayerBuff.WAH_MELODY)) melodies++;
            if (state.hasBuff(PlayerBuff.CHO_MELODY)) melodies++;
            if (state.hasBuff(PlayerBuff.KI_MELODY)) melodies++;
            return Math.max(0, super.energyCost(state) - 2 * melodies);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Coda (Rare) - 6 energy, Attack
    //   Effect: Deal 40 damage. Costs 2 less energy for each Melody you have.
    //   Upgraded Effect: Deal 55 damage. Costs 2 less energy for each Melody you have.
    public static class Coda extends _CodaT {
        public Coda() { super("Coda", 40); }
    }

    public static class CodaP extends _CodaT {
        public CodaP() { super("Coda+", 55); }
    }

    // No need to implement Covering Fire: Multiplayer

    private static abstract class _EcstasyT extends Card {
        _EcstasyT(String name, int cost) {
            super(name, Card.POWER, cost, Card.RARE);
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardColorless2.Joy());
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Ecstasy", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() { return 1; }
            });
            state.properties.addStartOfTurnHandler("Ecstasy", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    for (int i = 0; i < state.getCounterForRead()[counterIdx]; i++) {
                        if (!transformRandomSadnessToJoy(state, generatedCardIdx)) break;
                    }
                }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Ecstasy (Rare) - 2 energy, Power
    //   Effect: At the start of your turn, Transform 1 random Sadness in your Hand into Joy.
    //   Upgraded Effect (1 energy): At the start of your turn, Transform 1 random Sadness in your Hand into Joy.
    public static class Ecstasy extends _EcstasyT {
        public Ecstasy() { super("Ecstasy", 2); }
    }

    public static class EcstasyP extends _EcstasyT {
        public EcstasyP() { super("Ecstasy+", 1); }
    }

    private static abstract class _EncoreT extends Card {
        private final int draw;

        _EncoreT(String name, int draw) {
            super(name, Card.SKILL, 0, Card.RARE);
            this.draw = draw;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Encore", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 2.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() { return 1; }

                @Override public void onRegister(int idx) { state.properties.encoreCounterIdx = idx; }
            });
            state.properties.addOnCardPlayedHandler("Encore", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (state.getCounterForRead()[counterIdx] == 1
                            && !(state.properties.cardDict[cardIdx].getBaseCard() instanceof _EncoreT)) {
                        state.getCounterForWrite()[counterIdx] = 2;
                    }
                }
            });
            state.properties.addPreEndOfTurnHandler("Encore", new GameEventHandler() {
                @Override public void handle(GameState state) { state.getCounterForWrite()[counterIdx] = 0; }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.gainEnergy(1);
            state.draw(draw);
            state.getCounterForWrite()[counterIdx] = 1;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Encore (Rare) - 0 energy, Skill
    //   Effect: Gain energy. Draw 2 cards. You can only play 1 more card this turn.
    //   Upgraded Effect: Gain energy. Draw 3 cards. You can only play 1 more card this turn.
    public static class Encore extends _EncoreT {
        public Encore() { super("Encore", 2); }
    }

    public static class EncoreP extends _EncoreT {
        public EncoreP() { super("Encore+", 3); }
    }

    private static abstract class _EnnuiT extends Card {
        private final int draw;

        _EnnuiT(String name, int draw) {
            super(name, Card.POWER, 1, Card.RARE);
            this.draw = draw;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardOther2.Sadness());
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Ennui", this, 2, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    input[idx + 1] = state.getCounterForRead()[counterIdx + 1] / 6.0f;
                    return idx + 2;
                }

                @Override public int getInputLenDelta() { return 2; }
            });
            state.properties.addStartOfTurnHandler("Ennui", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    for (int i = 0; i < state.getCounterForRead()[counterIdx]; i++) {
                        state.addCardToHand(state.createCard(generatedCardIdx));
                    }
                    state.draw(state.getCounterForRead()[counterIdx + 1]);
                }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            state.getCounterForWrite()[counterIdx + 1] += draw;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Ennui (Rare) - 1 energy, Power
    //   Effect: At the start of your turn, add 1 Sadness to your Hand and draw 2 additional cards.
    //   Upgraded Effect: At the start of your turn, add 1 Sadness to your Hand and draw 3 additional cards.
    public static class Ennui extends _EnnuiT {
        public Ennui() { super("Ennui", 2); }
    }

    public static class EnnuiP extends _EnnuiT {
        public EnnuiP() { super("Ennui+", 3); }
    }

    // No need to implement Ensemble: Multiplayer

    private static abstract class _FlorescenceT extends Card {
        private final boolean upgraded;

        _FlorescenceT(String name, boolean upgraded) {
            super(name, Card.SKILL, 1, Card.RARE);
            this.upgraded = upgraded;
            entityProperty.selectFromHand = true;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(upgraded ? new CardColorless2.TheShotP() : new CardColorless2.TheShot());
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (int i = 0; i < state.handArrLen; i++) {
                if (state.getHandArrForRead()[i] == idx) {
                    state.transformCard(state.getHandArrForWrite(), i, state.createCard(generatedCardIdx));
                    break;
                }
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Florescence (Rare) - 1 energy, Skill
    //   Effect: Choose a card in your Hand to Transform into The Shot.
    //   Upgraded Effect: Choose a card in your Hand to Transform into The Shot+.
    public static class Florescence extends _FlorescenceT {
        public Florescence() { super("Florescence", false); }
    }

    public static class FlorescenceP extends _FlorescenceT {
        public FlorescenceP() { super("Florescence+", true); }
    }

    private static abstract class _HoningT extends Card {
        _HoningT(String name, int cost) {
            super(name, Card.POWER, cost, Card.RARE);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Honing", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 100.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() { return 1; }

                @Override public void onRegister(int idx) { state.properties.honingCounterIdx = idx; }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += 100;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Honing (Rare) - 3 energy, Power
    //   Effect: Arrows deal double damage.
    //   Upgraded Effect (2 energy): Arrows deal double damage.
    public static class Honing extends _HoningT {
        public Honing() { super("Honing", 3); }
    }

    public static class HoningP extends _HoningT {
        public HoningP() { super("Honing+", 2); }
    }

    private static abstract class _KiVerseT extends Card {
        private final int copies;

        _KiVerseT(String name, int copies) {
            super(name, Card.SKILL, 1, Card.RARE);
            this.copies = copies;
            entityProperty.addPossibleBuff(PlayerBuff.KI_MELODY);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("KiVerse", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = (state.getCounterForRead()[counterIdx] & 255) / 2.0f;
                    input[idx + 1] = (state.getCounterForRead()[counterIdx] & (1 << 8)) != 0 ? 0.5f : 0;
                    return idx + 2;
                }

                @Override public int getInputLenDelta() { return 2; }

                @Override public void onRegister(int idx) { state.properties.kiVerseCounterIdx = idx; }
            });
            state.properties.addOnCardPlayedHandler("KiVerse", new GameEventCardHandler(GameEventCardHandler.CLONE_CARD_PRIORITY) {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    var property = state.properties.cardDict[cardIdx].getBaseCard().entityProperty;
                    if ((state.getCounterForRead()[counterIdx] & 255) == 0
                            || (!property.hasPossibleBuff(PlayerBuff.WAH_MELODY)
                            && !property.hasPossibleBuff(PlayerBuff.CHO_MELODY))) return;
                    if ((state.getCounterForRead()[counterIdx] & (1 << 9)) != 0) {
                        state.getCounterForWrite()[counterIdx] ^= 1 << 9;
                        return;
                    }
                    if (cloneSource != null && (state.getCounterForRead()[counterIdx] & (1 << 8)) != 0) {
                        state.getCounterForWrite()[counterIdx] ^= 1 << 8;
                        return;
                    }
                    state.getCounterForWrite()[counterIdx]--;
                    state.getCounterForWrite()[counterIdx] |= 1 << 8;
                    state.addGameActionToEndOfDeque(curState -> {
                        var action = curState.properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][cardIdx];
                        if (!curState.playCard(action, lastIdx, true, KiVerse.class, false, false, energyUsed, starUsed, cloneParentLocation)) {
                            curState.getCounterForWrite()[counterIdx] ^= 1 << 8;
                        }
                    });
                }
            });
            state.properties.addPreEndOfTurnHandler("KiVerse", new GameEventHandler() {
                @Override public void handle(GameState state) { state.getCounterForWrite()[counterIdx] = 0; }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.getCounterForRead()[counterIdx] == 0) {
                state.getCounterForWrite()[counterIdx] |= 1 << 9;
            }
            state.getCounterForWrite()[counterIdx] += copies;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Ki Verse (Rare) - 1 energy, Skill
    //   Effect: The next “Wah” or “Cho” card you play this turn is played an additional time.
    //   Upgraded Effect: The next 2 “Wah” or “Cho” card you play this turn is played an additional time.
    public static class KiVerse extends _KiVerseT {
        public KiVerse() { super("Ki Verse", 1); }
    }

    public static class KiVerseP extends _KiVerseT {
        public KiVerseP() { super("Ki Verse+", 2); }
    }

    private static abstract class _LullabyT extends Card {
        private final int block;

        _LullabyT(String name, int block) {
            super(name, Card.POWER, 1, Card.RARE);
            this.block = block;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Lullaby", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 20.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() { return 1; }
            });
            state.properties.addOnMelodyGainHandler("Lullaby", new GameEventMelodyGainHandler() {
                @Override public void handle(GameState state, PlayerBuff melody) {
                    if (state.hasBuff(PlayerBuff.WAH_MELODY) && state.hasBuff(PlayerBuff.CHO_MELODY)
                            && state.hasBuff(PlayerBuff.KI_MELODY)) {
                        state.playerGainBlock(state.getCounterForRead()[counterIdx]);
                    }
                }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += block;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Lullaby (Rare) - 1 energy, Power
    //   Effect: When you gain every Melody, gain 12 Block.
    //   Upgraded Effect: When you gain every Melody, gain 16 Block.
    public static class Lullaby extends _LullabyT {
        public Lullaby() { super("Lullaby", 12); }
    }

    public static class LullabyP extends _LullabyT {
        public LullabyP() { super("Lullaby+", 16); }
    }

    private static abstract class _MelodicShotT extends Card {
        _MelodicShotT(String name, int cost, int damage) {
            super(name, Card.ATTACK, cost, Card.RARE);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            entityProperty.canShootArrow = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int hits = 1;
            if (state.hasBuff(PlayerBuff.WAH_MELODY)) hits++;
            if (state.hasBuff(PlayerBuff.CHO_MELODY)) hits++;
            if (state.hasBuff(PlayerBuff.KI_MELODY)) hits++;
            state.shootArrowForDamage(state.getEnemiesForWrite().getForWrite(idx), damage, this, 1, hits);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Melodic Shot (Rare) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 12 damage. Hits an additional time for each Melody you have.
    //   Upgraded Effect: Shoot an Arrow to deal 14 damage. Hits an additional time for each Melody you have.
    public static class MelodicShot extends _MelodicShotT {
        public MelodicShot() { super("Melodic Shot", 1, 12); }
    }

    public static class MelodicShotP extends _MelodicShotT {
        public MelodicShotP() { super("Melodic Shot+", 1, 14); }
    }

    private static abstract class _MotifT extends Card {
        _MotifT(String name, int cost) {
            super(name, Card.POWER, cost, Card.RARE);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Motif", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 5.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnMelodyGainHandler("Motif", new GameEventMelodyGainHandler() {
                @Override public void handle(GameState state, PlayerBuff melody) {
                    state.draw(state.getCounterForRead()[counterIdx]);
                }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Motif (Rare) - 2 energy, Power
    //   Effect: Whenever you gain a Melody, draw 1 card.
    //   Upgraded Effect (1 energy): Whenever you gain a Melody, draw 1 card.
    public static class Motif extends _MotifT {
        public Motif() {
            super("Motif", 2);
        }
    }

    public static class MotifP extends _MotifT {
        public MotifP() {
            super("Motif+", 1);
        }
    }

    private static abstract class _MythicFormT extends Card {
        _MythicFormT(String name, boolean ethereal) {
            super(name, Card.POWER, 3, Card.RARE);
            this.ethereal = ethereal;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(
                    new CardColorless2.TheFool(), new CardColorless2.TheMagician(), new CardColorless2.TheHighPriestess(),
                    new CardColorless2.TheEmpress(), new CardColorless2.TheEmperor(), new CardColorless2.TheHierophant(),
                    new CardColorless2.TheLovers(), new CardColorless2.TheChariot(), new CardColorless2.Justice(),
                    new CardColorless2.TheHermit(), new CardColorless2.WheelOfFortune(), new CardColorless2.Strength(),
                    new CardColorless2.TheHangedMan(), new CardColorless2.Death(), new CardColorless2.Temperance(),
                    new CardColorless2.TheDevil(), new CardColorless2.TheTower(), new CardColorless2.TheStar(),
                    new CardColorless2.TheMoon(), new CardColorless2.TheSun(), new CardColorless2.Judgement(),
                    new CardColorless2.TheWorld());
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("MythicForm", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() { return 1; }
            });
            state.properties.addStartOfTurnHandler("MythicForm", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    int count = state.getCounterForRead()[counterIdx];
                    for (int i = 0; i < count; i++) {
                        state.setIsStochastic();
                        int selected = state.getSearchRandomGen().nextInt(22, RandomGenCtx.RandomCardGen,
                                new Tuple<>(state, generatedCardIdxes));
                        state.addCardToHand(state.createCard(generatedCardIdxes[selected]));
                    }
                }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Mythic Form (Rare) - 3 energy, Power
    //   Effect: Ethereal. At the start of your turn, add a random Tarot card into your Hand.
    //   Upgraded Effect: At the start of your turn, add a random Tarot card into your Hand.
    public static class MythicForm extends _MythicFormT {
        public MythicForm() { super("Mythic Form", true); }
    }

    public static class MythicFormP extends _MythicFormT {
        public MythicFormP() { super("Mythic Form+", false); }
    }

    private static abstract class _NailT extends Card {
        private final int debuff;

        _NailT(String name, int damage, int debuff) {
            super(name, Card.ATTACK, 2, Card.RARE);
            this.damage = damage;
            this.debuff = debuff;
            entityProperty.selectEnemy = true;
            entityProperty.weakEnemy = true;
            entityProperty.vulnEnemy = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            Enemy enemy = state.getEnemiesForWrite().getForWrite(idx);
            if (enemy.getImpaled() > 0) {
                state.playerDoDamageToEnemy(enemy, damage, this);
                if (enemy.isAlive()) {
                    enemy.applyDebuff(state, DebuffType.WEAK, debuff);
                    enemy.applyDebuff(state, DebuffType.VULNERABLE, debuff);
                }
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Nail (Rare) - 2 energy, Attack
    //   Effect: If the enemy is Impaled, deal 20 damage and apply 2 Weak and Vulnerable.
    //   Upgraded Effect: If the enemy is Impaled, deal 25 damage and apply 3 Weak and Vulnerable.
    public static class Nail extends _NailT {
        public Nail() { super("Nail", 20, 2); }
    }

    public static class NailP extends _NailT {
        public NailP() { super("Nail+", 25, 3); }
    }

    private static abstract class _OptimismT extends Card {
        _OptimismT(String name, boolean exhaust) {
            super(name, Card.SKILL, 1, Card.RARE);
            exhaustWhenPlayed = exhaust;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int exhausted = 0;
            for (int i = state.handArrLen - 1; i >= 0; i--) {
                int cardIdx = state.getHandArrForRead()[i];
                if (state.properties.cardDict[cardIdx].getBaseCard() instanceof CardOther2.Sadness) {
                    state.exhaustCardFromHandByPosition(i, false);
                    exhausted++;
                }
            }
            state.updateHandArr();
            state.draw(exhausted);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Optimism (Rare) - 1 energy, Skill
    //   Effect: Exhaust ALL Sadness in your Hand. Draw 1 card for each card Exhausted. Exhaust.
    //   Upgraded Effect: Exhaust ALL Sadness in your Hand. Draw 1 card for each card Exhausted.
    public static class Optimism extends _OptimismT {
        public Optimism() { super("Optimism", true); }
    }

    public static class OptimismP extends _OptimismT {
        public OptimismP() { super("Optimism+", false); }
    }

    private static abstract class _QuietusT extends Card {
        private final int multiplier;

        _QuietusT(String name, int multiplier) {
            super(name, Card.SKILL, 1, Card.RARE);
            this.multiplier = multiplier;
            exhaustWhenPlayed = true;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Quietus", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() { return 1; }

                @Override public void onRegister(int idx) { state.properties.quietusCounterIdx = idx; }
            });
            state.properties.addEndOfTurnHandler("Quietus", new GameEventHandler() {
                @Override public void handle(GameState s) { s.getCounterForWrite()[counterIdx] = 0; }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] = multiplier;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Quietus (Rare) - 1 energy, Skill
    //   Effect: This turn, your next Shot deals double damage. Exhaust.
    //   Upgraded Effect: This turn, your next Shot deals triple damage. Exhaust.
    public static class Quietus extends _QuietusT {
        public Quietus() { super("Quietus", 2); }
    }

    public static class QuietusP extends _QuietusT {
        public QuietusP() { super("Quietus+", 3); }
    }

    private static abstract class _RepeatShotT extends Card {
        _RepeatShotT(String name, int damage) {
            super(name, Card.ATTACK, -1, Card.RARE);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            entityProperty.canShootArrow = true;
            isXCost = true;
            delayUseEnergy = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (energyUsed > 0) {
                state.shootArrowForDamage(state.getEnemiesForWrite().getForWrite(idx), damage, this, 1, energyUsed);
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public int energyCost(GameState state) { return state.energy; }
    }

    // Repeat Shot (Rare) - X energy, Attack
    //   Effect: Shoot an Arrow to deal 13 damage X times.
    //   Upgraded Effect: Shoot an Arrow to deal 16 damage X times.
    public static class RepeatShot extends _RepeatShotT {
        public RepeatShot() { super("Repeat Shot", 13); }
    }

    public static class RepeatShotP extends _RepeatShotT {
        public RepeatShotP() { super("Repeat Shot+", 16); }
    }

    // No need to implement Self Deprecate: Multiplayer

    private static abstract class _ShowOffT extends Card {
        protected final int initialAim;
        private final int reward;
        protected final int healthRewardRatio;

        _ShowOffT(String name, int initialAim, int reward, int healthRewardRatio) {
            super(name, Card.SKILL, 0, Card.RARE);
            this.initialAim = initialAim;
            this.reward = reward;
            this.healthRewardRatio = healthRewardRatio;
            entityProperty.canModifyAim = true;
            exhaustWhenPlayed = true;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("ShowOff", this, 2, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 10.0f;
                    input[idx + 1] = state.getCounterForRead()[counterIdx + 1];
                    return idx + 2;
                }

                @Override public int getInputLenDelta() { return 2; }
            }, true);
            state.properties.addOnEnemyDeathHandler("ShowOff", new GameEventEnemyHandler() {
                @Override public void handle(GameState state, EnemyReadOnly enemy, EnemyDeathCause cause) {
                    if (!enemy.properties.isMinion && state.getCounterForRead()[counterIdx + 1] > 0) {
                        state.getCounterForWrite()[counterIdx] += state.getCounterForRead()[counterIdx + 1];
                        state.getCounterForWrite()[counterIdx + 1] = 0;
                    }
                }
            });
            state.properties.addEndOfTurnHandler("ShowOff", new GameEventHandler() {
                @Override public void handle(GameState s) { s.getCounterForWrite()[counterIdx + 1] = 0; }
            });
            if (healthRewardRatio > 0) {
                state.properties.addExtraTrainingTarget("ShowOff", this, new TrainingTarget() {
                    @Override public void fillVArray(GameState s, VArray v, int isTerminal) {
                        int gained = s.getCounterForRead()[counterIdx];
                        if (isTerminal > 0) {
                            v.setVExtra(vExtraIdx, gained / 10.0);
                        } else if (isTerminal == 0) {
                            int remaining = Math.max(s.getCounterForRead()[counterIdx + 1],
                                    s.getNonExhaustCount("Show Off") > 0 ? 3 : 0);
                            double value = Math.max(gained / 10.0,
                                    Math.min((gained + remaining) / 10.0, s.getVExtra(vExtraIdx)));
                            v.setVExtra(vExtraIdx, value);
                        }
                    }

                    @Override public void updateQValues(GameState s, VArray v) {
                        int gained = s.getCounterForRead()[counterIdx];
                        int remaining = Math.max(s.getCounterForRead()[counterIdx + 1],
                                s.getNonExhaustCount("Show Off") > 0 ? 3 : 0);
                        double value = Math.max(gained / 10.0,
                                Math.min((gained + remaining) / 10.0, v.getVExtra(vExtraIdx)));
                        v.add(GameState.V_HEALTH_IDX,
                                10 * value * healthRewardRatio / s.getPlayerForRead().getMaxHealth());
                    }
                });
            }
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[state.properties.aimCounterIdx] += initialAim + state.getCounterForRead()[counterIdx];
            state.getCounterForWrite()[counterIdx + 1] += reward;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Show Off (Rare) - 0 energy, Skill
    //   Effect: Gain 5 Aim. If a non-minion enemy dies this turn, permanently increase this card's Aim by 2. Exhaust.
    //   Upgraded Effect: Gain 5 Aim. If a non-minion enemy dies this turn, permanently increase this card's Aim by 3. Exhaust.
    public static class ShowOff extends _ShowOffT {
        public ShowOff() { this(5, 2); }

        public ShowOff(int initialAim, int healthRewardRatio) {
            super("Show Off", initialAim, 2, healthRewardRatio);
        }

        @Override public Card getUpgrade() { return new ShowOffP(initialAim, healthRewardRatio); }
    }

    public static class ShowOffP extends _ShowOffT {
        public ShowOffP() { this(5, 2); }

        public ShowOffP(int initialAim, int healthRewardRatio) {
            super("Show Off+", initialAim, 3, healthRewardRatio);
        }

        @Override public Card getDowngrade() { return new ShowOff(initialAim, healthRewardRatio); }
    }

    private static abstract class _SimpletonT extends Card {
        private final int plays;

        _SimpletonT(String name, int plays) {
            super(name, Card.POWER, 2, Card.RARE);
            this.plays = plays;
        }

        private void playNext(GameState state) {
            if (state.getCounterForRead()[counterIdx + 1] >= state.getCounterForRead()[counterIdx]
                    || state.handArrLen == 0) return;
            int lowest = Integer.MAX_VALUE;
            int[] choices = new int[state.handArrLen];
            int count = 0;
            for (int i = 0; i < state.handArrLen; i++) {
                int cardIdx = state.getHandArrForRead()[i];
                int cost = state.properties.cardDict[cardIdx].energyCost(state);
                if (cost < lowest) {
                    lowest = cost;
                    count = 0;
                }
                if (cost == lowest) choices[count++] = cardIdx;
            }
            if (count == 0) return;
            int selected = 0;
            if (count > 1) {
                state.setIsStochastic();
                selected = state.getSearchRandomGen().nextInt(count, RandomGenCtx.RandomCardGen,
                        new Tuple<>(state, choices));
            }
            state.getCounterForWrite()[counterIdx + 1]++;
            state.addGameActionToEndOfDeque(new PlayCardAction(choices[selected], state, null));
            state.addGameActionToEndOfDeque(this::playNext);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Simpleton", this, 2, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    input[idx + 1] = state.getCounterForRead()[counterIdx + 1] / 3.0f;
                    return idx + 2;
                }

                @Override public int getInputLenDelta() { return 2; }
            });
            state.properties.addPreEndOfTurnHandler("Simpleton", new GameEventHandler() {
                @Override public void handle(GameState s) {
                    s.getCounterForWrite()[counterIdx + 1] = 0;
                    s.addGameActionToEndOfDeque(_SimpletonT.this::playNext);
                }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += plays;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Simpleton (Rare) - 2 energy, Power
    //   Effect: At the end of your turn, play the least expensive card in your Hand.
    //   Upgraded Effect: At the end of your turn, play the least 2 expensive cards in your Hand.
    public static class Simpleton extends _SimpletonT {
        public Simpleton() { super("Simpleton", 1); }
    }

    public static class SimpletonP extends _SimpletonT {
        public SimpletonP() { super("Simpleton+", 2); }
    }

    private static abstract class _SkyShotT extends Card {
        _SkyShotT(String name, int damage) {
            super(name, Card.ATTACK, 1, Card.RARE);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            entityProperty.canShootArrow = true;
            innate = true;
            exhaustWhenPlayed = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.tryShootArrow(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Sky Shot (Rare) - 1 energy, Attack
    //   Effect: Innate. Shoot an Arrow to deal 30 damage. Exhaust.
    //   Upgraded Effect: Innate. Shoot an Arrow to deal 40 damage. Exhaust.
    public static class SkyShot extends _SkyShotT {
        public SkyShot() { super("Sky Shot", 30); }
    }

    public static class SkyShotP extends _SkyShotT {
        public SkyShotP() { super("Sky Shot+", 40); }
    }

    private static abstract class _WahChoKiT extends Card {
        private final int block;
        private final int draw;

        _WahChoKiT(String name, int amount, int draw) {
            super(name, Card.ATTACK, 2, Card.RARE);
            damage = amount;
            block = amount;
            this.draw = draw;
            entityProperty.selectEnemy = true;
            entityProperty.addPossibleBuff(PlayerBuff.WAH_MELODY);
            entityProperty.addPossibleBuff(PlayerBuff.CHO_MELODY);
            entityProperty.addPossibleBuff(PlayerBuff.KI_MELODY);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            state.draw(draw);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Wah Cho Ki (Rare) - 2 energy, Attack
    //   Effect: Gain 8 Block. Deal 8 damage. Draw 1 card.
    //   Upgraded Effect: Gain 10 Block. Deal 10 damage. Draw 2 cards.
    public static class WahChoKi extends _WahChoKiT {
        public WahChoKi() { super("Wah Cho Ki", 8, 1); }
    }

    public static class WahChoKiP extends _WahChoKiT {
        public WahChoKiP() { super("Wah Cho Ki+", 10, 2); }
    }

    private static abstract class _WahSymphonyT extends Card {
        private final int bonus;

        _WahSymphonyT(String name, int bonus) {
            super(name, Card.ATTACK, 2, Card.RARE);
            this.bonus = bonus;
            entityProperty.addPossibleBuff(PlayerBuff.WAH_MELODY);
        }

        private int count(GameState state, short[] cards, int length) {
            int total = 0;
            for (int i = 0; i < length; i++) {
                String name = state.properties.cardDict[cards[i]].cardName;
                if (name.contains("Cho") || name.contains("Ki")) total++;
            }
            return total;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int matching = count(state, state.getDeckArrForRead(), state.deckArrLen)
                    + count(state, state.getDiscardArrForRead(), state.discardArrLen)
                    + count(state, state.getHandArrForRead(), state.handArrLen)
                    + count(state, state.getExhaustArrForRead(), state.exhaustArrLen);
            for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                state.playerDoDamageToEnemy(enemy, 6 + matching * bonus, this);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Wah Symphony (Rare) - 2 energy, Attack
    //   Effect: Deal 6 damage to ALL enemies. Deals 4 additional damage for ALL your cards containing “Cho” or “Ki”.
    //   Upgraded Effect: Deal 6 damage to ALL enemies. Deals 6 additional damage for ALL your cards containing “Cho” or “Ki”.
    public static class WahSymphony extends _WahSymphonyT {
        public WahSymphony() { super("Wah Symphony", 4); }
    }

    public static class WahSymphonyP extends _WahSymphonyT {
        public WahSymphonyP() { super("Wah Symphony+", 6); }
    }

    private static abstract class _YahT extends Card {
        private final int energy;

        _YahT(String name, int energy) {
            super(name, Card.POWER, 1, Card.RARE);
            this.energy = energy;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Yah", this, 2, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    input[idx + 1] = state.getCounterForRead()[counterIdx + 1];
                    return idx + 2;
                }

                @Override public int getInputLenDelta() { return 2; }
            });
            state.properties.addOnArrowDislodgeHandler("Yah", new GameEventHandler() {
                @Override public void handle(GameState s) {
                    if (s.getCounterForRead()[counterIdx + 1] == 0) {
                        if (s.getCounterForRead()[counterIdx] > 0) {
                            s.gainEnergy(s.getCounterForRead()[counterIdx]);
                        }
                        s.getCounterForWrite()[counterIdx + 1] = 1;
                    }
                }
            });
            state.properties.addStartOfTurnHandler("Yah", new GameEventHandler() {
                @Override public void handle(GameState s) { s.getCounterForWrite()[counterIdx + 1] = 0; }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += energy;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Yah! (Rare) - 1 energy, Power
    //   Effect: The first time you Dislodge an Arrow each turn, gain energy.
    //   Upgraded Effect: The first time you Dislodge an Arrow each turn, gain 2 energy.
    public static class Yah extends _YahT {
        public Yah() { super("Yah!", 1); }
    }

    public static class YahP extends _YahT {
        public YahP() { super("Yah!+", 2); }
    }

    // **************************************************************************************************
    // ********************************************* Ancient ********************************************
    // **************************************************************************************************

    private static abstract class _DivineShotT extends Card {
        _DivineShotT(String name, int damage) {
            super(name, Card.ATTACK, 0, Card.RARE);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            entityProperty.canShootArrow = true;
            retain = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.tryShootArrow(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Divine Shot (Ancient) - 0 energy, Attack
    //   Effect: Retain. Shoot an Arrow to deal 40 damage.
    //   Upgraded Effect: Retain. Shoot an Arrow to deal 50 damage.
    public static class DivineShot extends _DivineShotT {
        public DivineShot() { super("Divine Shot", 40); }
    }

    public static class DivineShotP extends _DivineShotT {
        public DivineShotP() { super("Divine Shot+", 50); }
    }

    private static abstract class _LostLuteT extends Card {
        _LostLuteT(String name, int cost) { super(name, Card.POWER, cost, Card.RARE); }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerPlayCardOnTopOfDeckCounter();
            state.properties.registerCounter("LostLute", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() { return 1; }
            });
            state.properties.addOnMelodyGainHandler("LostLute", new GameEventMelodyGainHandler() {
                @Override public void handle(GameState s, PlayerBuff melody) {
                    s.getCounterForWrite()[s.properties.playCardOnTopOfDeckCounterIdx] += s.getCounterForRead()[counterIdx];
                }
            });
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Lost Lute (Ancient) - 3 energy, Power
    //   Effect: Whenever you gain a Melody, play the top card of your Draw Pile.
    //   Upgraded Effect (2 energy): Whenever you gain a Melody, play the top card of your Draw Pile.
    public static class LostLute extends _LostLuteT {
        public LostLute() { super("Lost Lute", 3); }
    }

    public static class LostLuteP extends _LostLuteT {
        public LostLuteP() { super("Lost Lute+", 2); }
    }
}
