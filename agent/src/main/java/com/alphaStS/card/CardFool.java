package com.alphaStS.card;

import com.alphaStS.GameProperties;
import com.alphaStS.GameState;
import com.alphaStS.PlayerBuff;
import com.alphaStS.enemy.Enemy;
import com.alphaStS.enums.DebuffType;
import com.alphaStS.eventHandler.GameEventHandler;
import com.alphaStS.eventHandler.GameEventMelodyGainHandler;
import com.alphaStS.eventHandler.OnCardCreationHandler;
import com.alphaStS.gameAction.GameActionCtx;
import com.alphaStS.random.RandomGenCtx;
import com.alphaStS.utils.Tuple;

import java.util.List;

public class CardFool {
    public static boolean hasArrow(GameState state) {
        return state.properties.arrowCounterIdx >= 0 && state.getCounterForRead()[state.properties.arrowCounterIdx] > 0;
    }

    public static boolean isChoKi(Card card) {
        return card.getBaseCard() instanceof _ChoKiT;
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

    public static class FoolishShot extends _FoolishShotT {
        public FoolishShot() { super("Foolish Shot", 15); }
    }

    public static class FoolishShotP extends _FoolishShotT {
        public FoolishShotP() { super("Foolish Shot+", 20); }
    }

    // Foolish Shot (Basic) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 15 damage.
    //   Upgraded Effect: Shoot an Arrow to deal 20 damage.

    // **************************************************************************************************
    // ********************************************* Common *********************************************
    // **************************************************************************************************

    private static abstract class _ArrowStabT extends Card {
        _ArrowStabT(String name, int damage) {
            super(name, Card.ATTACK, 1, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            entityProperty.selectFromDiscard = true;
            selectFromDiscardLater = true;
        }

        @Override public boolean canSelectCard(Card card) {
            return card.getBaseCard().entityProperty.canShootArrow;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.actionCtx == GameActionCtx.SELECT_ENEMY) {
                state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
                if (hasArrow(state)) {
                    for (int i = 0; i < state.discardArrLen; i++) {
                        if (canSelectCard(state.properties.cardDict[state.discardArr[i]])) {
                            return GameActionCtx.SELECT_CARD_DISCARD;
                        }
                    }
                }
            } else {
                state.removeCardFromDiscard(idx);
                state.addCardToHand(idx);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class ArrowStab extends _ArrowStabT {
        public ArrowStab() { super("Arrow Stab", 9); }
    }

    public static class ArrowStabP extends _ArrowStabT {
        public ArrowStabP() { super("Arrow Stab+", 12); }
    }

    // Arrow Stab (Common) - 1 energy, Attack
    //   Effect: Deal 9 damage. If you have an Arrow, put a card that can Shoot from your Discard Pile into your Hand.
    //   Upgraded Effect: Deal 12 damage. If you have an Arrow, put a card that can Shoot from your Discard Pile into your Hand.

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

    public static class BowSmack extends _BowSmackT {
        public BowSmack() { super("Bow Smack", 8); }
    }

    public static class BowSmackP extends _BowSmackT {
        public BowSmackP() { super("Bow Smack+", 11); }
    }

    // Bow Smack (Common) - 1 energy, Attack
    //   Effect: Deal 8 damage. If the enemy is Impaled, gain energy.
    //   Upgraded Effect: Deal 11 damage. If the enemy is Impaled, gain energy.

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

    public static class ChoBarbs extends _ChoBarbsT {
        public ChoBarbs() { super("Cho Barbs", 7, 3); }
    }

    public static class ChoBarbsP extends _ChoBarbsT {
        public ChoBarbsP() { super("Cho Barbs+", 9, 4); }
    }

    // Cho Barbs (Common) - 1 energy, Skill
    //   Effect: Gain 7 Block. Gain 3 Thorns this turn.
    //   Upgraded Effect: Gain 9 Block. Gain 4 Thorns this turn.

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

    public static class ChoFirm extends _ChoFirmT {
        public ChoFirm() { super("Cho Firm", 6); }
    }

    public static class ChoFirmP extends _ChoFirmT {
        public ChoFirmP() { super("Cho Firm+", 8); }
    }

    // Cho Firm (Common) - 1 energy, Skill
    //   Effect: Gain 6 Block. If you have an Arrow, gain Block an additional time.
    //   Upgraded Effect: Gain 8 Block. If you have an Arrow, gain Block an additional time.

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

    public static class ChoReady extends _ChoReadyT {
        public ChoReady() { super("Cho Ready", 8, 3); }
    }

    public static class ChoReadyP extends _ChoReadyT {
        public ChoReadyP() { super("Cho Ready+", 11, 5); }
    }

    // Cho Ready (Common) - 1 energy, Skill
    //   Effect: Gain 8 Block. Gain 3 Aim.
    //   Upgraded Effect: Gain 11 Block. Gain 5 Aim.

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

    // Deep Stretch (Common) - 1 energy, Skill
    //   Effect: Gain 7 Stretch. Draw 1 card.
    //   Upgraded Effect: Gain 10 Stretch. Draw 1 card.

    private static abstract class _HeavyShotT extends Card {
        _HeavyShotT(String name, int damage) {
            super(name, Card.ATTACK, 2, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            entityProperty.canShootArrow = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.shootArrowForDamage(state.getEnemiesForWrite().getForWrite(idx), damage, this, 2);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class HeavyShot extends _HeavyShotT {
        public HeavyShot() {
            super("Heavy Shot", 20);
        }
    }

    public static class HeavyShotP extends _HeavyShotT {
        public HeavyShotP() {
            super("Heavy Shot+", 25);
        }
    }

    // Heavy Shot (Common) - 2 energy, Attack
    //   Effect: Shoot an Arrow to deal 20 damage. Aim affects this card 2 times.
    //   Upgraded Effect: Shoot an Arrow to deal 25 damage. Aim affects this card 2 times.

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

    public static class Jest extends _JestT {
        public Jest() {
            super("Jest", 14);
        }
    }

    public static class JestP extends _JestT {
        public JestP() {
            super("Jest+", 18);
        }
    }

    // Jest (Common) - 2 energy, Skill
    //   Effect: Gain 14 Block. Add 1 Sadness into your Hand.
    //   Upgraded Effect: Gain 18 Block. Add 1 Sadness into your Hand.

    // TODO: Ki Chant (Common) - 1 energy, Skill
    //   Effect: Look at the top 3 cards of your Draw Pile. Choose 1 to add to your Hand and discard the rest.
    //   Upgraded Effect: Look at the top 4 cards of your Draw Pile. Choose 1 to add to your Hand and discard the rest.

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

    // Ki Hop (Common) - 1 energy, Attack
    //   Effect: Deal 7 damage. If the enemy is Impaled, draw 2 cards.
    //   Upgraded Effect: Deal 8 damage. If the enemy is Impaled, draw 3 cards.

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

    // Ki Whip (Common) - 1 energy, Attack
    //   Effect: Deal 5 damage. Next turn, gain 2 energy.
    //   Upgraded Effect: Deal 6 damage. Next turn, gain 3 energy.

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

    // Mourning Blow (Common) - 0 energy, Attack
    //   Effect: Deal 10 damage. Transform this into Sadness and return it to your Hand.
    //   Upgraded Effect: Deal 15 damage. Transform this into Sadness and return it to your Hand.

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

    // Nock (Common) - 0 energy, Skill
    //   Effect: Gain 5 Aim.
    //   Upgraded Effect: Gain 7 Aim.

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

    // Quick Shot (Common) - 0 energy, Attack
    //   Effect: Shoot an Arrow to deal 10 damage.
    //   Upgraded Effect: Shoot an Arrow to deal 13 damage.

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

    // Rain Shot (Common) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 12 damage. Damage ALL other enemies equal to the damage dealt.
    //   Upgraded Effect: Shoot an Arrow to deal 15 damage. Damage ALL other enemies equal to the damage dealt.

    private static abstract class _RecallT extends Card {
        _RecallT(String name, int cost) {
            super(name, Card.SKILL, cost, Card.COMMON);
            entityProperty.selectEnemy = true;
            entityProperty.selectFromDiscard = true;
            selectFromDiscardLater = true;
            entityProperty.putCardOnTopDeck = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.actionCtx == GameActionCtx.SELECT_ENEMY) {
                Enemy enemy = state.getEnemiesForWrite().getForWrite(idx);
                if (enemy.getImpaled() > 0) {
                    state.getCounterForWrite()[state.properties.arrowCounterIdx] += enemy.dislodgeArrows();
                    if (state.discardArrLen > 0) {
                        return GameActionCtx.SELECT_CARD_DISCARD;
                    }
                }
            } else {
                state.removeCardFromDiscard(idx);
                state.addCardOnTopOfDeck(idx);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class Recall extends _RecallT {
        public Recall() {
            super("Recall", 1);
        }
    }

    public static class RecallP extends _RecallT {
        public RecallP() {
            super("Recall+", 0);
        }
    }

    // Recall (Common) - 1 energy, Skill
    //   Effect: If the enemy is Impaled, Dislodge and put a card from your Discard Pile on top of your Draw Pile.
    //   Upgraded Effect (0 energy): If the enemy is Impaled, Dislodge and put a card from your Discard Pile on top of your Draw Pile.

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
            for (int i = 0; i < 2; i++) {
                state.addCardToHand(state.createCard(generatedCardIdx));
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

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

    // Sorrowful Strike (Common) - 1 energy, Attack
    //   Effect: Deal 13 damage. Add 2 Sadness into your Hand.
    //   Upgraded Effect: Deal 17 damage. Add 2 Sadness into your Hand.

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

    public static class WahHammer extends _WahHammerT {
        public WahHammer() {
            super("Wah Hammer", 9);
        }
    }

    public static class WahHammerP extends _WahHammerT {
        public WahHammerP() {
            super("Wah Hammer+", 12);
        }
    }

    // Wah Hammer (Common) - 1 energy, Attack
    //   Effect: Deal 9 damage. Deals double damage to Impaled enemies.
    //   Upgraded Effect: Deal 12 damage. Deals double damage to Impaled enemies.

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

    // Wah Sweep (Common) - 1 energy, Attack
    //   Effect: Deal 8 damage to ALL enemies.
    //   Upgraded Effect: Deal 11 damage to ALL enemies.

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

    // Wah Touch (Common) - 1 energy, Attack
    //   Effect: Deal 6 damage. Apply 1 Vulnerable.
    //   Upgraded Effect: Deal 8 damage. Apply 2 Vulnerable.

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

    public static class AllIsWell extends _AllIsWellT {
        public AllIsWell() {
            super("All Is Well", 4);
        }
    }

    public static class AllIsWellP extends _AllIsWellT {
        public AllIsWellP() {
            super("All Is Well+", 5);
        }
    }

    // All Is Well (Uncommon) - 1 energy, Power
    //   Effect: Whenever you create a Sadness, gain 4 Block.
    //   Upgraded Effect: Whenever you create a Sadness, gain 5 Block.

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

    // Anguish (Uncommon) - 1 energy, Attack
    //   Effect: Deal 6 damage. Deals 6 additional damage for each Sadness you have created this combat.
    //   Upgraded Effect: Deal 7 damage. Deals 7 additional damage for each Sadness you have created this combat.

    private static abstract class _ArcheryT extends Card {
        private final int aim;

        _ArcheryT(String name, int aim) {
            super(name, Card.POWER, 1, Card.UNCOMMON);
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

    public static class Archery extends _ArcheryT {
        public Archery() {
            super("Archery", 4);
        }
    }

    public static class ArcheryP extends _ArcheryT {
        public ArcheryP() {
            super("Archery+", 5);
        }
    }

    // Archery (Uncommon) - 1 energy, Power
    //   Effect: At the start of your turn, gain 4 Aim.
    //   Upgraded Effect: At the start of your turn, gain 5 Aim.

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

    // Blossom Shot (Uncommon) - 2 energy, Attack
    //   Effect: Shoot an Arrow to deal 11 damage and gain Stretch equal to the damage dealt.
    //   Upgraded Effect: Shoot an Arrow to deal 14 damage and gain Stretch equal to the damage dealt.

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

    // Blot out the Sky (Uncommon) - 1 energy, Skill
    //   Effect: Add a random card that can Shoot into your Hand. It's free to play this turn. Exhaust.
    //   Upgraded Effect (0 energy): Add a random card that can Shoot into your Hand. It's free to play this turn. Exhaust.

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

    // Brace (Uncommon) - X energy, Skill
    //   Effect: Gain 8 Aim X times.
    //   Upgraded Effect: Gain 11 Aim X times.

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

    // Cho Ki (Uncommon) - 1 energy, Skill
    //   Effect: Gain 8 Block. Regain any spent Stretch.
    //   Upgraded Effect: Gain 11 Block. Regain any spent Stretch.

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

    // Cho Limbs (Uncommon) - 2 energy, Skill
    //   Effect: Gain 5 Block twice. Costs 2 less energy if you have a Wah Melody or Ki Melody.
    //   Upgraded Effect: Gain 7 Block twice. Costs 2 less energy if you have a Wah Melody or Ki Melody.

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

    // Dislike You (Uncommon) - 1 energy, Attack
    //   Effect: Deal 8 damage. The enemy takes 50% additional damage from Shots this turn.
    //   Upgraded Effect: Deal 9 damage. The enemy takes 75% additional damage from Shots this turn.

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

    // Epic Retrieval (Uncommon) - 2 energy, Attack
    //   Effect: Deal 15 damage. If this Dislodges an Arrow, gain 3 energy.
    //   Upgraded Effect: Deal 20 damage. If this Dislodges an Arrow, gain 4 energy.

    private static abstract class _GrowthT extends Card {
        private final int stretchPerCard;

        _GrowthT(String name, int stretchPerCard) {
            super(name, Card.SKILL, 1, Card.UNCOMMON);
            this.stretchPerCard = stretchPerCard;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerStretchCounter(this);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int exhausted = 0;
            for (int i = state.handArrLen - 1; i >= 0; i--) {
                int cardIdx = state.getHandArrForRead()[i];
                if (cardIdx >= 0 && state.properties.cardDict[cardIdx].getBaseCard() instanceof CardOther2.Sadness) {
                    state.exhaustCardFromHandByPosition(i, false);
                    exhausted++;
                }
            }
            state.updateHandArr();
            state.getCounterForWrite()[state.properties.stretchCounterIdx] += stretchPerCard * exhausted;
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class Growth extends _GrowthT {
        public Growth() {
            super("Growth", 4);
        }
    }

    public static class GrowthP extends _GrowthT {
        public GrowthP() {
            super("Growth+", 6);
        }
    }

    // Growth (Uncommon) - 1 energy, Skill
    //   Effect: Exhaust ALL Sadness in your Hand. Gain 4 Stretch for each card Exhausted.
    //   Upgraded Effect: Exhaust ALL Sadness in your Hand. Gain 6 Stretch for each card Exhausted.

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
            state.playerGainBlock(blockPerMelody * melodies);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class HarmonicShield extends _HarmonicShieldT {
        public HarmonicShield() {
            super("Harmonic Shield", 5);
        }
    }

    public static class HarmonicShieldP extends _HarmonicShieldT {
        public HarmonicShieldP() {
            super("Harmonic Shield+", 7);
        }
    }

    // Harmonic Shield (Uncommon) - 1 energy, Skill
    //   Effect: Gain 5 Block for each Melody you have.
    //   Upgraded Effect: Gain 7 Block for each Melody you have.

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

    // Hidden Roots (Uncommon) - 1 energy, Power
    //   Effect: At the start of your turn, gain 3 Stretch.
    //   Upgraded Effect: At the start of your turn, gain 4 Stretch.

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

    // Hobbling Shot (Uncommon) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 13 damage and apply 1 Weak and Vulnerable.
    //   Upgraded Effect: Shoot an Arrow to deal 14 damage and apply 2 Weak and Vulnerable.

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

    public static class KiRest extends _KiRestT {
        public KiRest() {
            super("Ki Rest", 5);
        }
    }

    public static class KiRestP extends _KiRestT {
        public KiRestP() {
            super("Ki Rest+", 6);
        }
    }

    // Ki Rest (Uncommon) - 2 energy, Skill
    //   Effect: Next turn, gain 5 energy. If you have a Wah Melody or Cho Melody, Retain your Hand this turn.
    //   Upgraded Effect: Next turn, gain 6 energy. If you have a Wah Melody or Cho Melody, Retain your Hand this turn.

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

    // Locked In (Uncommon) - 1 energy, Skill
    //   Effect: Put a card that can Shoot from your Draw Pile into your Hand.
    //   Upgraded Effect (0 energy): Put a card that can Shoot from your Draw Pile into your Hand.

    private static abstract class _MotifT extends Card {
        _MotifT(String name, int cost) {
            super(name, Card.POWER, cost, Card.UNCOMMON);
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

    // Motif (Uncommon) - 2 energy, Power
    //   Effect: Whenever you gain a Melody, draw 1 card.
    //   Upgraded Effect (1 energy): Whenever you gain a Melody, draw 1 card.

    private static abstract class _PunchOfJoyT extends Card {
        _PunchOfJoyT(String name, int damage) {
            super(name, Card.ATTACK, 2, Card.UNCOMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardColorless2.Joy());
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            int[] sadnessPositions = new int[state.handArrLen];
            int count = 0;
            for (int i = 0; i < state.handArrLen; i++) {
                Card card = state.properties.cardDict[state.getHandArrForRead()[i]].getBaseCard();
                if (card instanceof CardOther2.Sadness) {
                    sadnessPositions[count++] = i;
                }
            }
            if (count > 0) {
                state.setIsStochastic();
                int selected = state.getSearchRandomGen().nextInt(
                        count, RandomGenCtx.RandomCardGen, new Tuple<>(state, sadnessPositions));
                state.transformCard(state.getHandArrForWrite(), sadnessPositions[selected], state.createCard(generatedCardIdx));
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class PunchOfJoy extends _PunchOfJoyT {
        public PunchOfJoy() {
            super("Punch of Joy", 13);
        }
    }

    public static class PunchOfJoyP extends _PunchOfJoyT {
        public PunchOfJoyP() {
            super("Punch of Joy+", 17);
        }
    }

    // Punch of Joy (Uncommon) - 2 energy, Attack
    //   Effect: Deal 13 damage. Transform 1 random Sadness in your Hand into Joy.
    //   Upgraded Effect: Deal 17 damage. Transform 1 random Sadness in your Hand into Joy.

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

    // Rapid Shot (Uncommon) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 3 damage 3 times.
    //   Upgraded Effect: Shoot an Arrow to deal 3 damage 4 times.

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

    // Rhythm Strike (Uncommon) - 0 energy, Attack
    //   Effect: Deal 4 damage. Hits an additional time for each Melody you have.
    //   Upgraded Effect: Deal 5 damage. Hits an additional time for each Melody you have.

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

    // Rummage (Uncommon) - 1 energy, Skill
    //   Effect: Draw 3 cards. Add a Sadness into your Hand.
    //   Upgraded Effect: Draw 4 cards. Add a Sadness into your Hand.

    // TODO: Serrated Arrows (Uncommon) - 1 energy, Power
    //   Effect: Impaled enemies take 25% more damage from your Attacks.
    //   Upgraded Effect: Impaled enemies take 50% more damage from your Attacks.

    // TODO: Song Path (Uncommon) - 1 energy, Power
    //   Effect: Whenever you gain a Cho Melody, gain 5 Block.
    //   Upgraded Effect: Whenever you gain a Cho Melody, gain 7 Block.

    // TODO: Steady Cadence (Uncommon) - 1 energy, Attack
    //   Effect: Deal 10 damage. Draw 1 card for each Melody you have.
    //   Upgraded Effect: Deal 13 damage. Draw 1 card for each Melody you have.

    // TODO: Timber (Uncommon) - 3 energy, Attack
    //   Effect: Deal 20 damage. If this kills an enemy, deal 30 damage to ALL enemies.
    //   Upgraded Effect: Deal 25 damage. If this kills an enemy, deal 35 damage to ALL enemies.

    // TODO: Trick Shot (Uncommon) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 12 damage and return this card to your Hand.
    //   Upgraded Effect: Shoot an Arrow to deal 15 damage and return this card to your Hand.

    // TODO: Tune (Uncommon) - 2 energy, Power
    //   Effect: At the end of your turn, if you have a Ki Melody, the next card you play costs 0 energy.
    //   Upgraded Effect (1 energy): At the end of your turn, if you have a Ki Melody, the next card you play costs 0 energy.

    // TODO: Uproot (Uncommon) - 1 energy, Skill
    //   Effect: If the enemy is Impaled, Dislodge and apply 3 Vulnerable.
    //   Upgraded Effect: If the enemy is Impaled, Dislodge and apply 4 Vulnerable.

    // TODO: Violent Chord (Uncommon) - 1 energy, Power
    //   Effect: Whenever you gain a Wah Melody, deal 9 damage to ALL enemies.
    //   Upgraded Effect: Whenever you gain a Wah Melody, deal 12 damage to ALL enemies.

    // TODO: Vitriol (Uncommon) - 0 energy, Skill
    //   Effect: Apply 2 Weak. Add a Sadness into your Hand.
    //   Upgraded Effect: Apply 3 Weak. Add a Sadness into your Hand.

    // TODO: Wah Blast (Uncommon) - 2 energy, Attack
    //   Effect: Deal 14 damage to ALL enemies. If you have a Cho Melody or Ki Melody, hits twice.
    //   Upgraded Effect: Deal 18 damage to ALL enemies. If you have a Cho Melody or Ki Melody, hits twice.

    // TODO: Wah Cho (Uncommon) - 0 energy, Attack
    //   Effect: Gain 3 Block. Deal 3 damage.
    //   Upgraded Effect: Gain 5 Block. Deal 5 damage.

    // TODO: Wah Ki (Uncommon) - 1 energy, Attack
    //   Effect: Deal 2 damage 2 times. Next turn, gain energy and draw 1 card.
    //   Upgraded Effect: Deal 4 damage 2 times. Next turn, gain energy and draw 1 card.

    // TODO: Whistling Arrows (Uncommon) - 0 energy, Skill
    //   Effect: Gain 3 Block. Whenever you Shoot an Arrow, return this to your Hand from the Discard Pile.
    //   Upgraded Effect: Gain 4 Block. Whenever you Shoot an Arrow, return this to your Hand from the Discard Pile.

    // TODO: Wrest (Uncommon) - 0 energy, Skill
    //   Effect: If the enemy is Impaled, Dislodge and draw 2 cards.
    //   Upgraded Effect: If the enemy is Impaled, Dislodge and draw 3 cards.

    // No need to implement Yoga: Multiplayer

    // **************************************************************************************************
    // ********************************************* Rare ***********************************************
    // **************************************************************************************************

    // TODO: Bounce (Rare) - 1 energy, Skill
    //   Effect: Gain 10 Stretch. At the start of your next turn, return this to your Hand.
    //   Upgraded Effect: Gain 13 Stretch. At the start of your next turn, return this to your Hand.

    // TODO: Brighten Up (Rare) - 1 energy, Skill
    //   Effect: Add 2 Sadness to your Hand. Add 2 Joy to your Hand. Exhaust.
    //   Upgraded Effect: Add 2 Sadness to your Hand. Add 3 Joy to your Hand. Exhaust.

    // TODO: Cho Chorus (Rare) - 3 energy, Skill
    //   Effect: Gain 12 Block. Play ALL “Wah” and “Ki” cards in your Hand.
    //   Upgraded Effect: Gain 15 Block. Play ALL “Wah” and “Ki” cards in your Hand.

    // TODO: Coda (Rare) - 6 energy, Attack
    //   Effect: Deal 40 damage. Costs 2 less energy for each Melody you have.
    //   Upgraded Effect: Deal 55 damage. Costs 2 less energy for each Melody you have.

    // No need to implement Covering Fire: Multiplayer

    // TODO: Ecstasy (Rare) - 2 energy, Power
    //   Effect: At the start of your turn, Transform 1 random Sadness in your Hand into Joy.
    //   Upgraded Effect (1 energy): At the start of your turn, Transform 1 random Sadness in your Hand into Joy.

    // TODO: Encore (Rare) - 0 energy, Skill
    //   Effect: Gain energy. Draw 2 cards. You can only play 1 more card this turn.
    //   Upgraded Effect: Gain energy. Draw 3 cards. You can only play 1 more card this turn.

    // TODO: Ennui (Rare) - 1 energy, Power
    //   Effect: At the start of your turn, add 1 Sadness to your Hand and draw 2 additional cards.
    //   Upgraded Effect: At the start of your turn, add 1 Sadness to your Hand and draw 3 additional cards.

    // No need to implement Ensemble: Multiplayer

    // TODO: Explosive Arrows (Rare) - 1 energy, Power
    //   Effect: Whenever you Impale an enemy, deal 6 damage to ALL enemies.
    //   Upgraded Effect: Whenever you Impale an enemy, deal 8 damage to ALL enemies.

    // TODO: Florescence (Rare) - 0 energy, Skill
    //   Effect: Exhaust ALL of your cards that Shoot and create The Shot. Exhaust.
    //   Upgraded Effect: Exhaust ALL of your cards that Shoot and create The Shot+. Exhaust.

    // TODO: Honing (Rare) - 3 energy, Power
    //   Effect: Arrows deal 50% additional damage.
    //   Upgraded Effect (2 energy): Arrows deal 50% additional damage.

    // TODO: Ki Verse (Rare) - 1 energy, Skill
    //   Effect: The next “Wah”, “Cho”, or “Ki” card you play this turn is played an additional time.
    //   Upgraded Effect: The next 2 “Wah”, “Cho”, or “Ki” card you play this turn is played an additional time.

    // TODO: Lullaby (Rare) - 0 energy, Power
    //   Effect: When you gain every Melody, gain 20 Block.
    //   Upgraded Effect: Innate. When you gain every Melody, gain 20 Block.

    // TODO: Melodic Shot (Rare) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 12 damage. Hits an additional time for each Melody you have.
    //   Upgraded Effect (0 energy): Shoot an Arrow to deal 13 damage. Hits an additional time for each Melody you have.

    // TODO: Mythic Form (Rare) - 3 energy, Power
    //   Effect: At the start of your turn, add a random Tarot card into your Hand.
    //   Upgraded Effect: At the start of your turn, add a random Upgraded Tarot card into your Hand.

    // TODO: Nail (Rare) - 2 energy, Attack
    //   Effect: If the enemy is Impaled, Deal 20 damage and apply 2 Weak and Vulnerable.
    //   Upgraded Effect: If the enemy is Impaled, Deal 25 damage and apply 3 Weak and Vulnerable.

    // TODO: Quietus (Rare) - 1 energy, Skill
    //   Effect: This turn, your next Shot deals double damage but the Arrow is destroyed. Exhaust.
    //   Upgraded Effect: This turn, your next Shot deals triple damage but the Arrow is destroyed. Exhaust.

    // TODO: Quiver (Rare) - 1 energy, Power
    //   Effect: Gain 1 additional Arrow.
    //   Upgraded Effect: Gain 2 additional Arrows.

    // TODO: Repeat Shot (Rare) - X energy, Attack
    //   Effect: Shoot an Arrow to deal 15 damage X times.
    //   Upgraded Effect: Shoot an Arrow to deal 20 damage X times.

    // No need to implement Self Deprecate: Multiplayer

    // TODO: Show Off (Rare) - 1 energy, Skill
    //   Effect: Gain 5 Aim. If a non-minion enemy dies this turn, permanently increase this card's Aim by 2. Exhaust.
    //   Upgraded Effect: Gain 5 Aim. If a non-minion enemy dies this turn, permanently increase this card's Aim by 3. Exhaust.

    // TODO: Simpleton (Rare) - 2 energy, Power
    //   Effect: At the end of your turn, play the least expensive card in your Hand.
    //   Upgraded Effect (1 energy): At the end of your turn, play the least expensive card in your Hand.

    // TODO: Sky Shot (Rare) - 1 energy, Attack
    //   Effect: Innate. Shoot an Arrow to deal 30 damage. Exhaust.
    //   Upgraded Effect: Innate. Shoot an Arrow to deal 40 damage. Exhaust.

    // TODO: Wah Cho Ki (Rare) - 1 energy, Attack
    //   Effect: Gain 9 Block. Deal 9 damage. Draw 1 card.
    //   Upgraded Effect: Gain 12 Block. Deal 12 damage. Draw 2 cards.

    // TODO: Wah Symphony (Rare) - 2 energy, Attack
    //   Effect: Deal 6 damage to ALL enemies. Deals 4 additional damage for ALL your cards containing “Wah”, “Cho”, or “Ki”.
    //   Upgraded Effect: Deal 6 damage to ALL enemies. Deals 6 additional damage for ALL your cards containing “Wah”, “Cho”, or “Ki”.

    // TODO: Yah! (Rare) - 1 energy, Power
    //   Effect: The first time you Dislodge an Arrow each turn, gain energy.
    //   Upgraded Effect: The first time you Dislodge an Arrow each turn, gain 2 energy.

    // **************************************************************************************************
    // ********************************************* Ancient ********************************************
    // **************************************************************************************************

    // TODO: Divine Shot (Ancient) - 0 energy, Attack
    //   Effect: Retain. Shoot an Arrow to deal 40 damage..
    //   Upgraded Effect: Retain. Shoot an Arrow to deal 50 damage..

    // TODO: Lost Lute (Ancient) - 3 energy, Power
    //   Effect: Whenever you gain a Melody, play the top card of your Draw Pile.
    //   Upgraded Effect (2 energy): Whenever you gain a Melody, play the top card of your Draw Pile.
}
