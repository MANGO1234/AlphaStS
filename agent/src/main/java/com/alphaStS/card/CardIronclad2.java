package com.alphaStS.card;

import com.alphaStS.*;
import com.alphaStS.action.GameEnvironmentAction;
import com.alphaStS.enemy.Enemy;
import com.alphaStS.enemy.EnemyReadOnly;
import com.alphaStS.enums.DebuffType;
import com.alphaStS.eventHandler.GameEventCardHandler;
import com.alphaStS.eventHandler.GameEventEnemyDebuffHandler;
import com.alphaStS.eventHandler.GameEventHandler;
import com.alphaStS.eventHandler.OnDamageHandler;
import com.alphaStS.gameAction.GameActionCtx;
import com.alphaStS.random.RandomGenCtx;
import com.alphaStS.utils.Tuple;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class CardIronclad2 {
    // **************************************************************************************************
    // ********************************************* Basic  *********************************************
    // **************************************************************************************************

    // Bash (Basic) - 2 energy, Attack
    //   Effect: Deal 8 damage. Apply 2 Vulnerable.
    //   Upgraded Effect: Deal 10 damage. Apply 3 Vulnerable.
    public static class Bash extends CardIronclad.Bash {
    }

    public static class BashP extends CardIronclad.BashP {
    }

    // Defend (Ironclad) (Basic) - 1 energy, Skill
    //   Effect: Gain 5 Block.
    //   Upgraded Effect: Gain 8 Block.
    public static class Defend extends Card.Defend {
    }

    public static class DefendP extends Card.DefendP {
    }

    // Strike (Ironclad) (Basic) - 1 energy, Attack
    //   Effect: Deal 6 damage.
    //   Upgraded Effect: Deal 9 damage.
    public static class Strike extends Card.Strike {
    }

    public static class StrikeP extends Card.StrikeP {
    }

    // **************************************************************************************************
    // ********************************************* Common *********************************************
    // **************************************************************************************************

    // Anger (Common) - 0 energy, Attack
    //   Effect: Deal 6 damage. Add a copy of this card into your Discard Pile.
    //   Upgraded Effect: Deal 8 damage. Add a copy of this card into your Discard Pile.
    public static class Anger extends CardIronclad.Anger {
    }

    public static class AngerP extends CardIronclad.AngerP {
    }

    // Armaments (Common) - 1 energy, Skill
    //   Effect: Gain 5 Block. Upgrade a card in your Hand.
    //   Upgraded Effect: Gain 5 Block. Upgrade ALL cards in your Hand.
    public static class Armaments extends CardIronclad.Armaments {
    }

    public static class ArmamentsP extends CardIronclad.ArmamentsP {
    }

    private static abstract class _BloodWallT extends Card {
        private final int block;

        public _BloodWallT(String cardName, int block) {
            super(cardName, Card.SKILL, 2, Card.COMMON);
            this.block = block;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.doNonAttackDamageToPlayer(2, false, this);
            state.playerGainBlock(block);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Blood Wall (Common) - 2 energy, Skill
    //   Effect: Lose 2 HP. Gain 16 Block.
    //   Upgraded Effect: Lose 2 HP. Gain 20 Block.
    public static class BloodWall extends _BloodWallT {
        public BloodWall() {
            super("Blood Wall", 16);
        }
    }

    public static class BloodWallP extends _BloodWallT {
        public BloodWallP() {
            super("Blood Wall+", 20);
        }
    }

    // Bloodletting (Common) - 0 energy, Skill
    //   Effect: Lose 3 HP. Gain 2 energy.
    //   Upgraded Effect: Lose 3 HP. Gain 3 energy.
    // TODO CHANGED: Bloodletting (Uncommon) - 0 energy, Skill
    //   Effect: Lose 3 HP. Gain 2 energy.
    //   Upgraded Effect: Lose 3 HP. Gain 3 energy.
    public static class Bloodletting extends CardIronclad._BloodlettingT {
        public Bloodletting() {
            super("Bloodletting", 2, Card.COMMON);
        }
    }

    public static class BloodlettingP extends CardIronclad._BloodlettingT {
        public BloodlettingP() {
            super("Bloodletting+", 3, Card.COMMON);
        }
    }

    // Body Slam (Common) - 1 energy, Attack
    //   Effect: Deal damage equal to your Block.
    //   Upgraded Effect (0 energy): Deal damage equal to your Block.
    public static class BodySlam extends CardIronclad.BodySlam {
    }

    public static class BodySlamP extends CardIronclad.BodySlamP {
    }

    private static abstract class _BreakthroughT extends Card {
        public _BreakthroughT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 1, Card.COMMON);
            this.damage = damage;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.doNonAttackDamageToPlayer(1, false, this);
            for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                state.playerDoDamageToEnemy(enemy, damage, this);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Breakthrough (Common) - 1 energy, Attack
    //   Effect: Lose 1 HP. Deal 9 damage to ALL enemies.
    //   Upgraded Effect: Lose 1 HP. Deal 13 damage to ALL enemies.
    public static class Breakthrough extends _BreakthroughT {
        public Breakthrough() {
            super("Breakthrough", 9);
        }
    }

    public static class BreakthroughP extends _BreakthroughT {
        public BreakthroughP() {
            super("Breakthrough+", 13);
        }
    }

    private static abstract class _CinderT extends Card {
        public _CinderT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 2, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            canExhaustAnyCard = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            if (state.handArrLen > 0) {
                state.exhaustCardFromHandByPosition(GameStateUtils.getRandomCardInHand(state, null), true);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Cinder (Common) - 2 energy, Attack
    //   Effect: Deal 18 damage. Exhaust a random card in your Hand.
    //   Upgraded Effect: Deal 24 damage. Exhaust a random card in your Hand.
    // TODO CHANGED: Cinder (Common) - 2 energy, Attack
    //   Effect: Deal 18 damage. Exhaust 1 card at random.
    //   Upgraded Effect: Deal 24 damage. Exhaust 1 card at random.
    public static class Cinder extends _CinderT {
        public Cinder() {
            super("Cinder", 18);
        }
    }

    public static class CinderP extends _CinderT {
        public CinderP() {
            super("Cinder+", 24);
        }
    }

    // Havoc (Common) - 1 energy, Skill
    //   Effect: Play the top card of your Draw Pile and Exhaust it.
    //   Upgraded Effect (0 energy): Play the top card of your Draw Pile and Exhaust it.
    public static class Havoc extends CardIronclad.Havoc {
    }

    public static class HavocP extends CardIronclad.HavocP {
    }

    // Headbutt (Common) - 1 energy, Attack
    //   Effect: Deal 9 damage. Put a card from your Discard Pile on top of your Draw Pile.
    //   Upgraded Effect: Deal 12 damage. Put a card from your Discard Pile on top of your Draw Pile.
    public static class Headbutt extends CardIronclad.Headbutt {
    }

    public static class HeadbuttP extends CardIronclad.HeadbuttP {
    }

    // Iron Wave (Common) - 1 energy, Attack
    //   Effect: Gain 5 Block. Deal 5 damage.
    //   Upgraded Effect: Gain 7 Block. Deal 7 damage.
    public static class IronWave extends CardIronclad.IronWave {
    }

    public static class IronWaveP extends CardIronclad.IronWaveP {
    }

    private static abstract class _MoltenFistT extends Card {
        public _MoltenFistT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 1, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            enemy.applyDebuff(state, DebuffType.VULNERABLE, enemy.getVulnerable());
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Molten Fist (Common) - 1 energy, Attack
    //   Effect: Deal 10 damage. Double the enemy's Vulnerable. Exhaust.
    //   Upgraded Effect: Deal 14 damage. Double the enemy's Vulnerable. Exhaust.
    public static class MoltenFist extends _MoltenFistT {
        public MoltenFist() {
            super("Molten Fist", 10);
        }
    }

    public static class MoltenFistP extends _MoltenFistT {
        public MoltenFistP() {
            super("Molten Fist+", 14);
        }
    }

    // Perfected Strike (Common) - 2 energy, Attack
    //   Effect: Deal 6 damage. Deals 2 additional damage for ALL your cards containing “Strike”.
    //   Upgraded Effect: Deal 6 damage. Deals 3 additional damage for ALL your cards containing “Strike”.
    public static class PerfectedStrike extends CardIronclad.PerfectedStrike {
    }

    public static class PerfectedStrikeP extends CardIronclad.PerfectedStrikeP {
    }

    // Pommel Strike (Common) - 1 energy, Attack
    //   Effect: Deal 9 damage. Draw 1 card.
    //   Upgraded Effect: Deal 10 damage. Draw 2 cards.
    public static class PommelStrike extends CardIronclad.PommelStrike {
    }

    public static class PommelStrikeP extends CardIronclad.PommelStrikeP {
    }

    private static abstract class _SetupStrikeT extends Card {
        private final int strength;

        public _SetupStrikeT(String cardName, int damage, int strength) {
            super(cardName, Card.ATTACK, 1, Card.COMMON);
            this.damage = damage;
            this.strength = strength;
            entityProperty.selectEnemy = true;
            entityProperty.changePlayerStrength = true;
            entityProperty.changePlayerStrengthEot = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            var player = state.getPlayerForWrite();
            state.playerGainStrength(strength);
            player.applyDebuff(state, DebuffType.LOSE_STRENGTH_EOT, strength);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Setup Strike (Common) - 1 energy, Attack
    //   Effect: Deal 7 damage. Gain 2 Strength this turn.
    //   Upgraded Effect: Deal 9 damage. Gain 3 Strength this turn.
    // TODO CHANGED: Setup Strike (Common) - 1 energy, Attack
    //   Effect: Deal 7 damage. Gain 3 Strength this turn.
    //   Upgraded Effect: Deal 9 damage. Gain 4 Strength this turn.
    public static class SetupStrike extends _SetupStrikeT {
        public SetupStrike() {
            super("Setup Strike", 7, 2);
        }
    }

    public static class SetupStrikeP extends _SetupStrikeT {
        public SetupStrikeP() {
            super("Setup Strike+", 9, 3);
        }
    }

    // Shrug It Off (Common) - 1 energy, Skill
    //   Effect: Gain 8 Block. Draw 1 card.
    //   Upgraded Effect: Gain 11 Block. Draw 1 card.
    public static class ShrugItOff extends CardIronclad.ShrugItOff {
    }

    public static class ShrugItOffP extends CardIronclad.ShrugItOffP {
    }

    // Sword Boomerang (Common) - 1 energy, Attack
    //   Effect: Deal 3 damage to a random enemy 3 times.
    //   Upgraded Effect: Deal 3 damage to a random enemy 4 times.
    public static class SwordBoomerang extends CardIronclad.SwordBoomerang {
    }

    public static class SwordBoomerangP extends CardIronclad.SwordBoomerangP {
    }

    // Thunderclap (Common) - 1 energy, Attack
    //   Effect: Deal 4 damage and apply 1 Vulnerable to ALL enemies.
    //   Upgraded Effect: Deal 7 damage and apply 1 Vulnerable to ALL enemies.
    public static class Thunderclap extends CardIronclad.Thunderclap {
    }

    public static class ThunderclapP extends CardIronclad.ThunderclapP {
    }

    private static abstract class _TrembleT extends Card {
        private final int vulnerable;

        public _TrembleT(String cardName, int vulnerable) {
            super(cardName, Card.SKILL, 1, Card.COMMON);
            this.vulnerable = vulnerable;
            entityProperty.selectEnemy = true;
            entityProperty.vulnEnemy = true;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getEnemiesForWrite().getForWrite(idx).applyDebuff(state, DebuffType.VULNERABLE, vulnerable);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Tremble (Common) - 1 energy, Skill
    //   Effect: Apply 3 Vulnerable. Exhaust.
    //   Upgraded Effect: Apply 4 Vulnerable. Exhaust.
    public static class Tremble extends _TrembleT {
        public Tremble() {
            super("Tremble", 3);
        }
    }

    public static class TrembleP extends _TrembleT {
        public TrembleP() {
            super("Tremble+", 4);
        }
    }

    // True Grit (Common) - 1 energy, Skill
    //   Effect: Gain 7 Block. Exhaust 1 card at random.
    //   Upgraded Effect: Gain 9 Block. Exhaust 1 card.
    public static class TrueGrit extends CardIronclad.TrueGrit {
    }

    public static class TrueGritP extends CardIronclad.TrueGritP {
    }

    // Twin Strike (Common) - 1 energy, Attack
    //   Effect: Deal 5 damage twice.
    //   Upgraded Effect: Deal 7 damage twice.
    public static class TwinStrike extends CardIronclad.TwinStrike {
    }

    public static class TwinStrikeP extends CardIronclad.TwinStrikeP {
    }

    // **************************************************************************************************
    // ********************************************* Uncommon *******************************************
    // **************************************************************************************************

    private static abstract class _AshenStrikeT extends Card {
        private final int dmgPerExhaust;

        public _AshenStrikeT(String cardName, int damage, int dmgPerExhaust) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
            this.dmgPerExhaust = dmgPerExhaust;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, getBaseAttackDamage(state), this);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public int getBaseAttackDamage(GameState state) {
            return damage + dmgPerExhaust * state.exhaustArrLen;
        }
    }

    // Ashen Strike (Uncommon) - 1 energy, Attack
    //   Effect: Deal 6 damage. Deals 3 additional damage for each card in your Exhaust Pile.
    //   Upgraded Effect: Deal 6 damage. Deals 4 additional damage for each card in your Exhaust Pile.
    public static class AshenStrike extends _AshenStrikeT {
        public AshenStrike() {
            super("Ashen Strike", 6, 3);
        }
    }

    public static class AshenStrikeP extends _AshenStrikeT {
        public AshenStrikeP() {
            super("Ashen Strike+", 6, 4);
        }
    }

    // Battle Trance (Uncommon) - 0 energy, Skill
    //   Effect: Draw 3 cards. You cannot draw additional cards this turn.
    //   Upgraded Effect: Draw 4 cards. You cannot draw additional cards this turn.
    public static class BattleTrance extends CardIronclad.BattleTrance {
    }

    public static class BattleTranceP extends CardIronclad.BattleTranceP {
    }

    // No need to implement Blaze: Multiplayer

    // Bludgeon (Uncommon) - 3 energy, Attack
    //   Effect: Deal 32 damage.
    //   Upgraded Effect: Deal 42 damage.
    public static class Bludgeon extends CardIronclad._BludgeonT {
        public Bludgeon() {
            super("Bludgeon", 32, Card.UNCOMMON);
        }
    }

    public static class BludgeonP extends CardIronclad._BludgeonT {
        public BludgeonP() {
            super("Bludgeon+", 42, Card.UNCOMMON);
        }
    }

    private static abstract class _BullyT extends Card {
        private final int bonus;

        public _BullyT(String cardName, int damage, int bonus) {
            super(cardName, Card.ATTACK, 0, Card.UNCOMMON);
            this.damage = damage;
            this.bonus = bonus;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage + bonus * enemy.getVulnerable(), this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Bully (Uncommon) - 0 energy, Attack
    //   Effect: Deal 4 damage. Deals 2 additional damage for each Vulnerable on the enemy.
    //   Upgraded Effect: Deal 4 damage. Deals 3 additional damage for each Vulnerable on the enemy.
    public static class Bully extends _BullyT {
        public Bully() {
            super("Bully", 4, 2);
        }
    }

    public static class BullyP extends _BullyT {
        public BullyP() {
            super("Bully+", 4, 3);
        }
    }

    // Burning Pact (Uncommon) - 1 energy, Skill
    //   Effect: Exhaust 1 card. Draw 2 cards.
    //   Upgraded Effect: Exhaust 1 card. Draw 3 cards.
    public static class BurningPact extends CardIronclad.BurningPact {
    }

    public static class BurningPactP extends CardIronclad.BurningPactP {
    }

    // No need to implement Demonic Shield: Multiplayer

    private static abstract class _DismantleT extends Card {
        public _DismantleT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            if (enemy.getVulnerable() > 0) {
                state.playerDoDamageToEnemy(enemy, damage, this);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Dismantle (Uncommon) - 1 energy, Attack
    //   Effect: Deal 8 damage. If the enemy is Vulnerable, hits twice.
    //   Upgraded Effect: Deal 10 damage. If the enemy is Vulnerable, hits twice.
    public static class Dismantle extends _DismantleT {
        public Dismantle() {
            super("Dismantle", 8);
        }
    }

    public static class DismantleP extends _DismantleT {
        public DismantleP() {
            super("Dismantle+", 10);
        }
    }

    private static abstract class _DominateT extends Card {
        private final int vulnerable;

        public _DominateT(String cardName, int vulnerable) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            this.vulnerable = vulnerable;
            entityProperty.selectEnemy = true;
            entityProperty.changePlayerStrength = true;
            entityProperty.vulnEnemy = true;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            enemy.applyDebuff(state, DebuffType.VULNERABLE, vulnerable);
            state.playerGainStrength(enemy.getVulnerable());
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Dominate (Uncommon) - 1 energy, Skill
    //   Effect: Apply 1 Vulnerable. Gain 1 Strength for each Vulnerable on the enemy. Exhaust.
    //   Upgraded Effect: Apply 2 Vulnerable. Gain 1 Strength for each Vulnerable on the enemy. Exhaust.
    // TODO CHANGED: Dominate (Rare) - 1 energy, Skill
    //   Effect: Apply 1 Vulnerable. Gain 1 Strength for each Vulnerable on the enemy. Exhaust.
    //   Upgraded Effect: Apply 2 Vulnerable. Gain 1 Strength for each Vulnerable on the enemy. Exhaust.
    public static class Dominate extends _DominateT {
        public Dominate() {
            super("Dominate", 1);
        }
    }

    public static class DominateP extends _DominateT {
        public DominateP() {
            super("Dominate+", 2);
        }
    }

    private static abstract class _DrumOfBattleT extends Card {
        private final int drawCount;
        private final int energy;

        public _DrumOfBattleT(String cardName, int energy) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            this.energy = energy;
            this.drawCount = 2;
        }

        public void onExhaust(GameState state) {
            state.gainEnergy(energy);
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.draw(drawCount);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Drum of Battle (Uncommon) - 1 energy, Skill
    //   Effect: Draw 2 cards. When this card is Exhausted, gain 2 energy
    //   Upgraded Effect: Draw 2 cards. When this card is Exhausted, gain 3 energy
    // TODO CHANGED: Drum of Battle (Uncommon) - 1 energy, Skill
    //   Effect: Draw 2 cards. When this card is Exhausted, gain 2 energy.
    //   Upgraded Effect: Draw 2 cards. When this card is Exhausted, gain 3 energy.
    public static class DrumOfBattle extends _DrumOfBattleT {
        public DrumOfBattle() {
            super("Drum of Battle", 2);
        }
    }

    public static class DrumOfBattleP extends _DrumOfBattleT {
        public DrumOfBattleP() {
            super("Drum of Battle+", 3);
        }
    }

    private static abstract class _EvilEyeT extends Card {
        private final int block;

        public _EvilEyeT(String cardName, int block) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            this.block = block;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            if (state.getCounterForRead()[state.properties.exhaustedThisTurnCounterIdx] > 0) {
                state.playerGainBlock(block);
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerExhaustedThisTurnCounter();
        }
    }

    // Evil Eye (Uncommon) - 1 energy, Skill
    //   Effect: Gain 8 Block. Gain another 8 Block if you have Exhausted a card this turn.
    //   Upgraded Effect: Gain 11 Block. Gain another 11 Block if you have Exhausted a card this turn.
    public static class EvilEye extends _EvilEyeT {
        public EvilEye() {
            super("Evil Eye", 8);
        }
    }

    public static class EvilEyeP extends _EvilEyeT {
        public EvilEyeP() {
            super("Evil Eye+", 11);
        }
    }

    private static abstract class _ExpectAFightT extends Card {
        public _ExpectAFightT(String cardName, int energyCost) {
            super(cardName, Card.SKILL, energyCost, Card.UNCOMMON);
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int attackCount = 0;
            for (int i = 0; i < state.handArrLen; i++) {
                if (state.properties.cardDict[state.handArr[i]].cardType == Card.ATTACK) {
                    attackCount++;
                }
            }
            state.gainEnergy(attackCount);
            state.getCounterForWrite()[counterIdx] = 1;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("ExpectAFight", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx];
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addEndOfTurnHandler("ExpectAFight", new GameEventHandler(100) {
                @Override public void handle(GameState state) {
                    state.getCounterForWrite()[counterIdx] = 0;
                }
            });
        }

        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            super.setCounterIdx(gameProperties, idx);
            gameProperties.expectAFightCounterIdx = idx;
        }
    }

    // Expect a Fight (Uncommon) - 2 energy, Skill
    //   Effect: Gain energy for each Attack in your Hand. You cannot gain additional energy this turn.
    //   Upgraded Effect (1 energy): Gain energy for each Attack in your Hand. You cannot gain additional energy this turn.
    // TODO CHANGED: Expect a Fight (Uncommon) - 3 energy, Skill
    //   Effect: Gain 15 Block. Attacks in your Hand cost 1 less energy until played.
    //   Upgraded Effect: Gain 20 Block. Attacks in your Hand cost 1 less energy until played.
    public static class ExpectAFight extends _ExpectAFightT {
        public ExpectAFight() {
            super("Expect a Fight", 2);
        }
    }

    public static class ExpectAFightP extends _ExpectAFightT {
        public ExpectAFightP() {
            super("Expect a Fight+", 1);
        }
    }

    // Feel No Pain (Uncommon) - 1 energy, Power
    //   Effect: Whenever a card is Exhausted, gain 3 Block.
    //   Upgraded Effect: Whenever a card is Exhausted, gain 4 Block.
    public static class FeelNoPain extends CardIronclad.FeelNoPain {
    }

    public static class FeelNoPainP extends CardIronclad.FeelNoPainP {
    }

    private static abstract class _FightMeT extends Card {
        private final int playerStr;

        public _FightMeT(String cardName, int damage, int playerStr) {
            super(cardName, Card.ATTACK, 2, Card.UNCOMMON);
            this.damage = damage;
            this.playerStr = playerStr;
            entityProperty.selectEnemy = true;
            entityProperty.changePlayerStrength = true;
            entityProperty.affectEnemyStrength = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            state.playerDoDamageToEnemy(enemy, damage, this);
            state.playerGainStrength(playerStr);
            enemy.gainStrength(1);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Fight Me! (Uncommon) - 2 energy, Attack
    //   Effect: Deal 5 damage twice. Gain 3 Strength. The enemy gains 1 Strength.
    //   Upgraded Effect: Deal 6 damage twice. Gain 4 Strength. The enemy gains 1 Strength.
    public static class FightMe extends _FightMeT {
        public FightMe() {
            super("Fight Me!", 5, 3);
        }
    }

    public static class FightMeP extends _FightMeT {
        public FightMeP() {
            super("Fight Me!+", 6, 4);
        }
    }

    // Flame Barrier (Uncommon) - 2 energy, Skill
    //   Effect: Gain 12 Block. Whenever you are attacked this turn, deal 4 damage back.
    //   Upgraded Effect: Gain 16 Block. Whenever you are attacked this turn, deal 6 damage back.
    public static class FlameBarrier extends CardIronclad.FlameBarrier {
    }

    public static class FlameBarrierP extends CardIronclad.FlameBarrierP {
    }

    private static abstract class _ForgottenRitualT extends Card {
        private final int gainEnergy;

        public _ForgottenRitualT(String cardName, int gainEnergy) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            this.gainEnergy = gainEnergy;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.getCounterForRead()[state.properties.exhaustedThisTurnCounterIdx] > 0) {
                state.gainEnergy(gainEnergy);
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerExhaustedThisTurnCounter();
        }
    }

    // Forgotten Ritual (Uncommon) - 1 energy, Skill
    //   Effect: If you Exhausted a card this turn, gain 3 energy. Exhaust.
    //   Upgraded Effect: If you Exhausted a card this turn, gain 4 energy. Exhaust.
    public static class ForgottenRitual extends _ForgottenRitualT {
        public ForgottenRitual() {
            super("Forgotten Ritual", 3);
        }
    }

    public static class ForgottenRitualP extends _ForgottenRitualT {
        public ForgottenRitualP() {
            super("Forgotten Ritual+", 4);
        }
    }

    private static abstract class _GrappleT extends Card {
        private final int dmgPerBlock;

        public _GrappleT(String cardName, int damage, int dmgPerBlock) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
            this.dmgPerBlock = dmgPerBlock;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            state.getCounterForWrite()[counterIdx] += dmgPerBlock;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Grapple", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 14.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnBlockHandler("Grapple", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.getCounterForRead()[counterIdx] > 0) {
                        int i = 0;
                        if (state.enemiesAlive > 1) {
                            state.setIsStochastic();
                            i = state.getSearchRandomGen().nextInt(state.enemiesAlive, RandomGenCtx.RandomEnemyGeneral, state);
                        }
                        int enemy_j = 0;
                        for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                            if (i == enemy_j) {
                                state.playerDoNonAttackDamageToEnemy(enemy, state.getCounterForRead()[counterIdx], true);
                            }
                            enemy_j++;
                        }
                    }
                }
            });
            state.properties.addPreEndOfTurnHandler("Grapple", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.getCounterForWrite()[counterIdx] = 0;
                }
            });
        }
    }

    // Grapple (Uncommon) - 1 energy, Attack
    //   Effect: Deal 7 damage. Whenever you gain Block this turn, deal 5 damage to the enemy.
    //   Upgraded Effect: Deal 9 damage. Whenever you gain Block this turn, deal 7 damage to the enemy.
    public static class Grapple extends _GrappleT {
        public Grapple() {
            super("Grapple", 7, 5);
        }
    }

    public static class GrappleP extends _GrappleT {
        public GrappleP() {
            super("Grapple+", 9, 7);
        }
    }

    // Hemokinesis (Uncommon) - 1 energy, Attack
    //   Effect: Lose 2 HP. Deal 15 damage.
    //   Upgraded Effect: Lose 2 HP. Deal 20 damage.
    public static class Hemokinesis extends CardIronclad._HemokinesisT {
        public Hemokinesis() {
            super("Hemokinesis", 15);
        }
    }

    public static class HemokinesisP extends CardIronclad._HemokinesisT {
        public HemokinesisP() {
            super("Hemokinesis+", 20);
        }
    }

    private static abstract class _HowlFromBeyondT extends Card {
        public _HowlFromBeyondT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 3, Card.UNCOMMON);
            this.damage = damage;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                state.playerDoDamageToEnemy(enemy, damage, this);
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addEndOfTurnHandler("HowlFromBeyond", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    for (int i = 0; i < state.exhaustArrLen; i++) {
                        int cardIdx = state.exhaustArr[i];
                        if (state.properties.cardDict[cardIdx].getBaseCard() instanceof _HowlFromBeyondT) {
                            final int ci = cardIdx;
                            state.addGameActionToEndOfDeque(new GameEnvironmentAction() {
                                @Override public void doAction(GameState s) {
                                    var a = s.properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][ci];
                                    s.playCard(a, 0, true, _HowlFromBeyondT.class, false, false, -1, -1, GameState.EXHAUST);
                                }
                            });
                        }
                    }
                }
            });
        }
    }

    // Howl from Beyond (Uncommon) - 3 energy, Attack
    //   Effect: Deal 16 damage to ALL enemies. At the end of your turn, if this is in your Exhaust Pile, play it.
    //   Upgraded Effect: Deal 21 damage to ALL enemies. At the end of your turn, if this is in your Exhaust Pile, play it.
    // TODO CHANGED: Howl from Beyond (Uncommon) - 3 energy, Attack
    //   Effect: Deal 18 damage to ALL enemies. At the end of your turn, if this is in your Exhaust Pile, play it.
    //   Upgraded Effect: Deal 24 damage to ALL enemies. At the end of your turn, if this is in your Exhaust Pile, play it.
    public static class HowlFromBeyond extends _HowlFromBeyondT {
        public HowlFromBeyond() {
            super("Howl from Beyond", 16);
        }
    }

    public static class HowlFromBeyondP extends _HowlFromBeyondT {
        public HowlFromBeyondP() {
            super("Howl from Beyond+", 21);
        }
    }

    // Infernal Blade (Uncommon) - 1 energy, Skill
    //   Effect: Add a random Attack into your Hand. It's free to play this turn. Exhaust.
    //   Upgraded Effect (0 energy): Add a random Attack into your Hand. It's free to play this turn. Exhaust.
    public static class InfernalBlade extends CardIronclad.InfernalBlade {
    }

    public static class InfernalBladeP extends CardIronclad.InfernalBladeP {
    }

    private static abstract class _InfernoT extends Card {
        private final int dmgToEnemies;

        public _InfernoT(String cardName, int dmgToEnemies) {
            super(cardName, Card.POWER, 1, Card.UNCOMMON);
            this.dmgToEnemies = dmgToEnemies;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += dmgToEnemies;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            // counterIdx = damage accumulator, counterIdx + 1 = is-player-turn flag
            state.properties.registerCounter("Inferno", this, 2, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 18.0f;
                    input[idx + 1] = state.getCounterForRead()[counterIdx + 1] > 0 ? 1.0f : 0.0f;
                    return idx + 2;
                }

                @Override public int getInputLenDelta() {
                    return 2;
                }
            });
            state.properties.addStartOfTurnHandler("Inferno", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.getCounterForRead()[counterIdx] > 0) {
                        state.getCounterForWrite()[counterIdx + 1] = 1;
                        state.doNonAttackDamageToPlayer(1, false, this);
                    }
                }
            });
            state.properties.addPreEndOfTurnHandler("Inferno", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.getCounterForWrite()[counterIdx + 1] = 0;
                }
            });
            state.properties.addOnDamageHandler("Inferno", new OnDamageHandler() {
                @Override public void handle(GameState state, Object source, boolean isAttack, int damageDealt) {
                    if (!isAttack && damageDealt > 0 && state.getCounterForRead()[counterIdx] > 0 && state.getCounterForRead()[counterIdx + 1] > 0) {
                        for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                            state.playerDoNonAttackDamageToEnemy(enemy, state.getCounterForRead()[counterIdx], true);
                        }
                    }
                }
            });
        }
    }

    // Inferno (Uncommon) - 1 energy, Power
    //   Effect: At the start of your turn, lose 1 HP. Whenever you lose HP on your turn, deal 6 damage to ALL enemies.
    //   Upgraded Effect: At the start of your turn, lose 1 HP. Whenever you lose HP on your turn, deal 9 damage to ALL enemies.
    public static class Inferno extends _InfernoT {
        public Inferno() {
            super("Inferno", 6);
        }
    }

    public static class InfernoP extends _InfernoT {
        public InfernoP() {
            super("Inferno+", 9);
        }
    }

    // Inflame (Uncommon) - 1 energy, Power
    //   Effect: Gain 2 Strength.
    //   Upgraded Effect: Gain 3 Strength.
    public static class Inflame extends CardIronclad.Inflame {
    }

    public static class InflameP extends CardIronclad.InflameP {
    }

    private static abstract class _JugglingT extends Card {
        public _JugglingT(String cardName, boolean innate) {
            super(cardName, Card.POWER, 1, Card.UNCOMMON);
            this.innate = innate;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            // counterIdx = number of Juggling copies in play, counterIdx + 1 = attacks played this turn
            state.properties.registerCounter("Juggling", this, 2, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 2.0f;
                    input[idx + 1] = state.getCounterForRead()[counterIdx + 1] / 3.0f;
                    return idx + 2;
                }

                @Override public int getInputLenDelta() {
                    return 2;
                }
            });
            state.properties.addOnCardPlayedHandler("Juggling", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (state.getCounterForRead()[counterIdx] > 0 && state.properties.cardDict[cardIdx].cardType == Card.ATTACK) {
                        state.getCounterForWrite()[counterIdx + 1]++;
                        if (state.getCounterForRead()[counterIdx + 1] == 3) {
                            for (int i = 0; i < state.getCounterForRead()[counterIdx]; i++) {
                                state.addCardToHand(state.createCard(cardIdx));
                            }
                        }
                    }
                }
            });
            state.properties.addStartOfTurnHandler("Juggling", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.getCounterForWrite()[counterIdx + 1] = 0;
                }
            });
        }
    }

    // Juggling (Uncommon) - 1 energy, Power
    //   Effect: Add a copy of the third Attack you play each turn into your Hand.
    //   Upgraded Effect: Innate. Add a copy of the third Attack you play each turn into your Hand.
    public static class Juggling extends _JugglingT {
        public Juggling() {
            super("Juggling", false);
        }
    }

    public static class JugglingP extends _JugglingT {
        public JugglingP() {
            super("Juggling+", true);
        }
    }

    private static abstract class _PillageT extends Card {
        public _PillageT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            int drawnIdx;
            while ((drawnIdx = state.draw(1)) >= 0) {
                if (state.properties.cardDict[drawnIdx].cardType != Card.ATTACK) {
                    break;
                }
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // No need to implement Outrage: Multiplayer

    // Pillage (Uncommon) - 1 energy, Attack
    //   Effect: Deal 6 damage. Draw cards until you draw a non-Attack card.
    //   Upgraded Effect: Deal 9 damage. Draw cards until you draw a non-Attack card.
    public static class Pillage extends _PillageT {
        public Pillage() {
            super("Pillage", 6);
        }
    }

    public static class PillageP extends _PillageT {
        public PillageP() {
            super("Pillage+", 9);
        }
    }

    // Rage (Uncommon) - 0 energy, Skill
    //   Effect: Whenever you play an Attack this turn, gain 3 Block.
    //   Upgraded Effect: Whenever you play an Attack this turn, gain 5 Block.
    public static class Rage extends CardIronclad.Rage {
    }

    public static class RageP extends CardIronclad.RageP {
    }

    private static abstract class _RampageT extends Card {
        final int dmg;
        final int limit;

        public _RampageT(String cardName, int dmg, int limit) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
            this.dmg = dmg;
            this.damage = dmg;
            this.limit = limit;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Rampage (Uncommon) - 1 energy, Attack
    //   Effect: Deal 9 damage. Increase this card's damage by 5 this combat.
    //   Upgraded Effect: Deal 9 damage. Increase this card's damage by 9 this combat.
    // TODO CHANGED: Rampage (Uncommon) - 1 energy, Attack
    //   Effect: Deal 10 damage. Increase this card's damage by 5 this combat.
    //   Upgraded Effect: Deal 10 damage. Increase this card's damage by 10 this combat.
    public static class Rampage extends _RampageT {
        public Rampage() {
            this(9, 34);
        }

        public Rampage(int dmg, int limit) {
            super("Rampage (" + dmg + ")", dmg, limit);
        }

        public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            var c = new ArrayList<Card>();
            for (Card card : cards) {
                if (card.getBaseCard() instanceof Rampage r) {
                    for (int j = r.dmg + 5; j <= r.limit; j += 5) {
                        c.add(card.wrapAfterPlay(new Rampage(j, r.limit)));
                    }
                }
            }
            return c;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.rampage2TransformIndexes = new int[state.properties.cardDict.length];
            Arrays.fill(state.properties.rampage2TransformIndexes, -1);
            for (int i = 0; i < state.properties.rampage2TransformIndexes.length; i++) {
                var card = state.properties.cardDict[i].getBaseCard();
                if (card instanceof Rampage r) {
                    state.properties.rampage2TransformIndexes[i] = state.properties.findCardIndex(state.properties.cardDict[i].wrap(new Rampage(r.dmg + 5, r.limit)));
                }
            }
        }

        @Override public int onPlayTransformCardIdx(GameState state, int cardIdx) {
            return state.properties.rampage2TransformIndexes[cardIdx];
        }

        @Override public Card getUpgrade() {
            return new RampageP(dmg, limit);
        }
    }

    public static class RampageP extends _RampageT {
        public RampageP() {
            this(9, 54);
        }

        public RampageP(int dmg, int limit) {
            super("Rampage+ (" + dmg + ")", dmg, limit);
        }

        @Override public Card getDowngrade() {
            return new Rampage(dmg, limit);
        }

        public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            var c = new ArrayList<Card>();
            for (Card card : cards) {
                if (card.getBaseCard() instanceof RampageP r) {
                    for (int j = r.dmg + 9; j <= r.limit; j += 9) {
                        c.add(card.wrapAfterPlay(new RampageP(j, r.limit)));
                    }
                }
            }
            return c;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.rampageP2TransformIndexes = new int[state.properties.cardDict.length];
            Arrays.fill(state.properties.rampageP2TransformIndexes, -1);
            for (int i = 0; i < state.properties.rampageP2TransformIndexes.length; i++) {
                var card = state.properties.cardDict[i].getBaseCard();
                if (card instanceof RampageP r) {
                    state.properties.rampageP2TransformIndexes[i] = state.properties.findCardIndex(state.properties.cardDict[i].wrap(new RampageP(r.dmg + 9, r.limit)));
                }
            }
        }

        @Override public int onPlayTransformCardIdx(GameState state, int cardIdx) {
            return state.properties.rampageP2TransformIndexes[cardIdx];
        }
    }

    private static abstract class _Rupture2T extends Card {
        private final int n;

        public _Rupture2T(String cardName, int n) {
            super(cardName, Card.POWER, 1, Card.UNCOMMON);
            entityProperty.changePlayerStrength = true;
            this.n = n;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += n;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Rupture2", this, 2, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 4.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addStartOfTurnHandler("Rupture2", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.getCounterForRead()[counterIdx] > 0) {
                        state.getCounterForWrite()[counterIdx + 1] = 1;
                    }
                }
            });
            state.properties.addEndOfTurnHandler("Rupture2", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.getCounterForWrite()[counterIdx + 1] = 0;
                }
            });
            state.properties.addOnDamageHandler("Rupture2", new OnDamageHandler() {
                @Override public void handle(GameState state, Object source, boolean isAttack, int damageDealt) {
                    int strength = state.getCounterForRead()[counterIdx];
                    if (damageDealt > 0 && strength > 0 && state.getCounterForRead()[counterIdx + 1] > 0) {
                        state.playerGainStrength(strength);
                    }
                }
            });
        }
    }

    // Rupture (Uncommon) - 1 energy, Power
    //   Effect: Whenever you lose HP on your turn, gain 1 Strength.
    //   Upgraded Effect: Whenever you lose HP on your turn, gain 2 Strength.
    public static class Rupture extends _Rupture2T {
        public Rupture() {
            super("Rupture", 1);
        }
    }

    public static class RuptureP extends _Rupture2T {
        public RuptureP() {
            super("Rupture+", 2);
        }
    }

    // Second Wind (Uncommon) - 1 energy, Skill
    //   Effect: Exhaust all non-Attack cards in your Hand. Gain 5 Block for each card Exhausted.
    //   Upgraded Effect: Exhaust all non-Attack cards in your Hand. Gain 7 Block for each card Exhausted.
    public static class SecondWind extends CardIronclad.SecondWind {
    }

    public static class SecondWindP extends CardIronclad.SecondWindP {
    }

    private static abstract class _SpiteT extends Card {
        private final int hits;

        public _SpiteT(String cardName, int damage, int hits) {
            super(cardName, Card.ATTACK, 0, Card.UNCOMMON);
            this.damage = damage;
            this.hits = hits;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            if (state.getCounterForRead()[counterIdx] > 0) {
                for (int i = 1; i < hits; i++) {
                    state.playerDoDamageToEnemy(enemy, damage, this);
                }
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Spite", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] > 0 ? 1.0f : 0.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addPreStartOfTurnHandler("Spite", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.getCounterForWrite()[counterIdx] = 0;
                }
            });
            state.properties.addOnDamageHandler("Spite", new OnDamageHandler() {
                @Override public void handle(GameState state, Object source, boolean isAttack, int damageDealt) {
                    if (damageDealt > 0) {
                        state.getCounterForWrite()[counterIdx] = 1;
                    }
                }
            });
        }
    }

    // Spite (Uncommon) - 0 energy, Attack
    //   Effect: Deal 5 damage. If you lost HP this turn, hits 2 times.
    //   Upgraded Effect: Deal 5 damage. If you lost HP this turn, hits 3 times.
    public static class Spite extends _SpiteT {
        public Spite() {
            super("Spite", 5, 2);
        }
    }

    public static class SpiteP extends _SpiteT {
        public SpiteP() {
            super("Spite+", 5, 3);
        }
    }

    private static abstract class _StampedeT extends Card {
        public _StampedeT(String cardName, int energy) {
            super(cardName, Card.POWER, energy, Card.UNCOMMON);
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Stampede", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addPreEndOfTurnHandler("Stampede", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    int copies = state.getCounterForRead()[counterIdx];
                    if (copies == 0) return;
                    for (int k = 0; k < copies; k++) {
                        state.addGameActionToEndOfDeque(new GameEnvironmentAction() {
                            @Override public void doAction(GameState s) {
                                int selectedCardPos = GameStateUtils.getRandomCardInHand(s, (card, cardIdx) -> card.cardType == Card.ATTACK);
                                if (selectedCardPos < 0) return;
                                int selectedCardIdx = s.getHandArrForRead()[selectedCardPos];
                                int enemyIdx = GameStateUtils.getRandomEnemyIdx(s, RandomGenCtx.RandomEnemyGeneral);
                                if (enemyIdx < 0) return;
                                var a = s.properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][selectedCardIdx];
                                s.playCard(a, enemyIdx, true, null, false, false, -1, -1, -1);
                            }
                        });
                    }
                }
            });
        }
    }

    // Stampede (Uncommon) - 2 energy, Power
    //   Effect: At the end of your turn, 1 random Attack in your Hand is played against a random enemy.
    //   Upgraded Effect (1 energy): At the end of your turn, 1 random Attack in your Hand is played against a random enemy.
    public static class Stampede extends _StampedeT {
        public Stampede() {
            super("Stampede", 2);
        }
    }

    public static class StampedeP extends _StampedeT {
        public StampedeP() {
            super("Stampede+", 1);
        }
    }

    private static abstract class _StompT extends Card {
        public _StompT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 3, Card.UNCOMMON);
            this.damage = damage;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                state.playerDoDamageToEnemy(enemy, damage, this);
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public int energyCost(GameState state) {
            if (state == null) return 3;
            return Math.max(0, 3 - state.getCounterForRead()[state.properties.attacksPlayedThisTurnCounterIdx]);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerAttacksPlayedThisTurnCounter();
        }
    }

    // Stomp (Uncommon) - 3 energy, Attack
    //   Effect: Deal 12 damage to ALL enemies. Costs 1 less energy for each Attack played this turn.
    //   Upgraded Effect: Deal 15 damage to ALL enemies. Costs 1 less energy for each Attack played this turn.
    public static class Stomp extends _StompT {
        public Stomp() {
            super("Stomp", 12);
        }
    }

    public static class StompP extends _StompT {
        public StompP() {
            super("Stomp+", 15);
        }
    }

    private static abstract class _StoneArmorT extends Card {
        private final int amount;

        public _StoneArmorT(String cardName, int amount) {
            super(cardName, Card.POWER, 1, Card.UNCOMMON);
            this.amount = amount;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[state.properties.platingCounterIdx] += amount;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerPlatingCounter();
        }
    }

    // Stone Armor (Uncommon) - 1 energy, Power
    //   Effect: Gain 4 Plating.
    //   Upgraded Effect: Gain 6 Plating.
    public static class StoneArmor extends _StoneArmorT {
        public StoneArmor() {
            super("Stone Armor", 4);
        }
    }

    public static class StoneArmorP extends _StoneArmorT {
        public StoneArmorP() {
            super("Stone Armor+", 6);
        }
    }

    private static abstract class _TauntT extends Card {
        private final int block;
        private final int vulnerable;

        public _TauntT(String cardName, int block, int vulnerable) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            this.block = block;
            this.vulnerable = vulnerable;
            entityProperty.selectEnemy = true;
            entityProperty.vulnEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.getEnemiesForWrite().getForWrite(idx).applyDebuff(state, DebuffType.VULNERABLE, vulnerable);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Taunt (Uncommon) - 1 energy, Skill
    //   Effect: Gain 7 Block. Apply 1 Vulnerable.
    //   Upgraded Effect: Gain 8 Block. Apply 2 Vulnerable.
    // TODO CHANGED: Taunt (Common) - 1 energy, Skill
    //   Effect: Gain 6 Block. Apply 1 Vulnerable.
    //   Upgraded Effect: Gain 7 Block. Apply 2 Vulnerable.
    public static class Taunt extends _TauntT {
        public Taunt() {
            super("Taunt", 7, 1);
        }
    }

    public static class TauntP extends _TauntT {
        public TauntP() {
            super("Taunt+", 8, 2);
        }
    }

    private static abstract class _UnrelentingT extends Card {
        public _UnrelentingT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 2, Card.UNCOMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Unrelenting", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardPlayedHandler("Unrelenting", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (state.properties.cardDict[cardIdx].cardType == Card.ATTACK && state.getCounterForRead()[counterIdx] > 0) {
                        state.getCounterForWrite()[counterIdx]--;
                    }
                }
            });
        }

        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            super.setCounterIdx(gameProperties, idx);
            gameProperties.unrelentingCounterIdx = idx;
        }
    }

    // Unrelenting (Uncommon) - 2 energy, Attack
    //   Effect: Deal 14 damage. The next Attack you play costs 0 energy.
    //   Upgraded Effect: Deal 20 damage. The next Attack you play costs 0 energy.
    public static class Unrelenting extends _UnrelentingT {
        public Unrelenting() {
            super("Unrelenting", 14);
        }
    }

    public static class UnrelentingP extends _UnrelentingT {
        public UnrelentingP() {
            super("Unrelenting+", 20);
        }
    }

    // Uppercut (Uncommon) - 2 energy, Attack
    //   Effect: Deal 13 damage. Apply 1 Weak. Apply 1 Vulnerable.
    //   Upgraded Effect: Deal 13 damage. Apply 2 Weak. Apply 2 Vulnerable.
    public static class Uppercut extends CardIronclad.Uppercut {
    }

    public static class UppercutP extends CardIronclad.UppercutP {
    }

    private static abstract class _ViciousT extends Card {
        private final int n;

        public _ViciousT(String cardName, int n) {
            super(cardName, Card.POWER, 1, Card.UNCOMMON);
            this.n = n;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += n;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Vicious", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 4.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnEnemyDebuffHandler("Vicious", new GameEventEnemyDebuffHandler() {
                @Override public void handle(GameState state, EnemyReadOnly enemy, DebuffType type, int amount) {
                    if (type == DebuffType.VULNERABLE && state.getCounterForRead()[counterIdx] > 0) {
                        state.draw(state.getCounterForRead()[counterIdx]);
                    }
                }
            });
        }
    }

    // Vicious (Uncommon) - 1 energy, Power
    //   Effect: Whenever you apply Vulnerable, draw 1 card.
    //   Upgraded Effect: Whenever you apply Vulnerable, draw 2 cards.
    public static class Vicious extends _ViciousT {
        public Vicious() {
            super("Vicious", 1);
        }
    }

    public static class ViciousP extends _ViciousT {
        public ViciousP() {
            super("Vicious+", 2);
        }
    }

    // Whirlwind (Uncommon) - X energy, Attack
    //   Effect: Deal 5 damage to ALL enemies X times.
    //   Upgraded Effect: Deal 8 damage to ALL enemies X times.
    public static class Whirlwind extends CardIronclad.Whirlwind {
    }

    public static class WhirlwindP extends CardIronclad.WhirlwindP {
    }

    // **************************************************************************************************
    // *********************************************  Rare  *********************************************
    // **************************************************************************************************

    private static abstract class _AggressionT extends Card {
        public _AggressionT(String cardName, boolean innate) {
            super(cardName, Card.POWER, 1, Card.RARE);
            this.innate = innate;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Aggression", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 2.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addStartOfTurnHandler("Aggression", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    int n = state.getCounterForRead()[counterIdx];
                    for (int j = 0; j < n; j++) {
                        if (state.handArrLen >= GameState.HAND_LIMIT) {
                            return;
                        }
                        var discardArr = state.getDiscardArrForRead();
                        int discardLen = state.getNumCardsInDiscard();
                        var attackIdxes = new ArrayList<Integer>();
                        for (int i = 0; i < discardLen; i++) {
                            if (state.properties.cardDict[discardArr[i]].cardType == Card.ATTACK) {
                                attackIdxes.add(i);
                            }
                        }
                        if (attackIdxes.isEmpty()) {
                            return;
                        }
                        int posInDiscard;
                        if (attackIdxes.size() > 1) {
                            state.setIsStochastic();
                            int pick = state.getSearchRandomGen().nextInt(attackIdxes.size(), RandomGenCtx.RandomCardDiscard, new Tuple<>(state, attackIdxes));
                            posInDiscard = attackIdxes.get(pick);
                        } else {
                            posInDiscard = attackIdxes.get(0);
                        }
                        int cardIdx = discardArr[posInDiscard];
                        state.removeCardFromDiscardByPosition(posInDiscard);
                        int upgradedIdx = state.properties.upgradeIdxes[cardIdx];
                        state.addCardToHand(upgradedIdx >= 0 ? upgradedIdx : cardIdx);
                    }
                }
            });
        }

        public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return cards.stream()
                    .filter(c -> c.cardType == Card.ATTACK)
                    .map(Card::getUpgrade)
                    .filter(java.util.Objects::nonNull)
                    .toList();
        }
    }

    // Aggression (Rare) - 1 energy, Power
    //   Effect: At the start of your turn, put a random Attack from your Discard Pile into your Hand and Upgrade it.
    //   Upgraded Effect: Innate. At the start of your turn, put a random Attack from your Discard Pile into your Hand and Upgrade it.
    public static class Aggression extends _AggressionT {
        public Aggression() {
            super("Aggression", false);
        }
    }

    public static class AggressionP extends _AggressionT {
        public AggressionP() {
            super("Aggression+", true);
        }
    }

    // Barricade (Rare) - 3 energy, Power
    //   Effect: Block is not removed at the start of your turn.
    //   Upgraded Effect (2 energy): Block is not removed at the start of your turn.
    public static class Barricade extends CardIronclad.Barricade {
    }

    public static class BarricadeP extends CardIronclad.BarricadeP {
    }

    private static abstract class _BrandT extends Card {
        private final int strength;

        public _BrandT(String cardName, int strength) {
            super(cardName, Card.SKILL, 0, Card.RARE);
            this.strength = strength;
            entityProperty.selectFromHand = true;
            selectFromHandLater = true;
            canExhaustAnyCard = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.actionCtx == GameActionCtx.PLAY_CARD) {
                state.doNonAttackDamageToPlayer(1, false, this);
                return GameActionCtx.SELECT_CARD_HAND;
            } else {
                state.exhaustCardFromHand(idx);
                state.playerGainStrength(strength);
                return GameActionCtx.PLAY_CARD;
            }
        }
    }

    // Brand (Rare) - 0 energy, Skill
    //   Effect: Lose 1 HP. Exhaust 1 card. Gain 1 Strength.
    //   Upgraded Effect: Lose 1 HP. Exhaust 1 card. Gain 2 Strength.
    public static class Brand extends _BrandT {
        public Brand() {
            super("Brand", 1);
        }
    }

    public static class BrandP extends _BrandT {
        public BrandP() {
            super("Brand+", 2);
        }
    }

    private static abstract class _CascadeT extends Card {
        private final int extraCards;

        public _CascadeT(String cardName, int extraCards) {
            super(cardName, Card.SKILL, -1, Card.RARE);
            isXCost = true;
            this.extraCards = extraCards;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[state.properties.playCardOnTopOfDeckCounterIdx] += energyUsed + extraCards;
            return GameActionCtx.PLAY_CARD;
        }

        public int energyCost(GameState state) {
            return state.energy;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerPlayCardOnTopOfDeckCounter();
        }
    }

    // Cascade (Rare) - X energy, Skill
    //   Effect: Play the top X cards of your Draw Pile.
    //   Upgraded Effect: Play the top X+1 cards of your Draw Pile.
    public static class Cascade extends _CascadeT {
        public Cascade() {
            super("Cascade", 0);
        }
    }

    public static class CascadeP extends _CascadeT {
        public CascadeP() {
            super("Cascade+", 1);
        }
    }

    private static abstract class _ColossusT extends Card {
        private final int block;

        public _ColossusT(String cardName, int block) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            this.block = block;
            entityProperty.addPossibleBuff(PlayerBuff.COLOSSUS);
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.addBuff(PlayerBuff.COLOSSUS);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfTurnHandler("Colossus", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.removeBuff(PlayerBuff.COLOSSUS);
                }
            });
        }
    }

    // Colossus (Uncommon) - 1 energy, Skill
    //   Effect: Gain 5 Block. You receive 50% less damage from Vulnerable enemies this turn.
    //   Upgraded Effect: Gain 8 Block. You receive 50% less damage from Vulnerable enemies this turn.
    // TODO CHANGED: Colossus (Uncommon) - 1 energy, Skill
    //   Effect: Gain 4 Block. You receive 50% less damage from Vulnerable enemies this turn.
    //   Upgraded Effect: Gain 7 Block. You receive 50% less damage from Vulnerable enemies this turn.
    public static class Colossus extends _ColossusT {
        public Colossus() {
            super("Colossus", 5);
        }
    }

    public static class ColossusP extends _ColossusT {
        public ColossusP() {
            super("Colossus+", 8);
        }
    }

    private static abstract class _ConflagrationT extends Card {
        private final int hits;

        public _ConflagrationT(String cardName, int hits) {
            super(cardName, Card.ATTACK, 1, Card.RARE);
            this.hits = hits;
            damage = 2;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (int i = 0; i < hits; i++) {
                for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                    state.playerDoDamageToEnemy(enemy, damage, this);
                }
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Conflagration (Rare) - 1 energy, Attack
    //   Effect: Deal 2 damage to ALL enemies 4 times.
    //   Upgraded Effect: Deal 2 damage to ALL enemies 5 times.
    public static class Conflagration extends _ConflagrationT {
        public Conflagration() {
            super("Conflagration", 4);
        }
    }

    public static class ConflagrationP extends _ConflagrationT {
        public ConflagrationP() {
            super("Conflagration+", 5);
        }
    }

    private static abstract class _CrimsonMantleT extends Card {
        private final int block;

        public _CrimsonMantleT(String cardName, int block) {
            super(cardName, Card.POWER, 1, Card.RARE);
            this.block = block;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += 1 << 16;
            state.getCounterForWrite()[counterIdx] += block;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            var _this = this;
            var name = cardName.endsWith("+") ? cardName.substring(0, cardName.length() - 1) : cardName;
            state.properties.registerCounter(name, this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    int counter = state.getCounterForRead()[counterIdx];
                    input[idx] = (counter >> 16) / 2.0f;
                    input[idx + 1] = (counter & ((1 << 16) - 1)) / 20.0f;
                    return idx + 2;
                }

                @Override public int getInputLenDelta() {
                    return 2;
                }
            });
            state.properties.addStartOfTurnHandler(name, new GameEventHandler() {
                @Override public void handle(GameState state) {
                    var counter = state.getCounterForRead()[counterIdx];
                    var selfDmg = counter >> 16;
                    var blockAmount = counter & ((1 << 16) - 1);
                    if (selfDmg > 0) {
                        state.doNonAttackDamageToPlayer(selfDmg, false, _this);
                        state.playerGainBlock(blockAmount);
                    }
                }
            });
        }
    }

    // Crimson Mantle (Rare) - 1 energy, Power
    //   Effect: At the start of your turn, lose 1 HP and gain 8 Block.
    //   Upgraded Effect: At the start of your turn, lose 1 HP and gain 10 Block.
    // TODO CHANGED: Crimson Mantle (Rare) - 1 energy, Power
    //   Effect: At the start of your turn, lose 1 HP and gain 7 Block.
    //   Upgraded Effect: At the start of your turn, lose 1 HP and gain 10 Block.
    public static class CrimsonMantle extends _CrimsonMantleT {
        public CrimsonMantle() {
            super("Crimson Mantle", 8);
        }
    }

    public static class CrimsonMantleP extends _CrimsonMantleT {
        public CrimsonMantleP() {
            super("Crimson Mantle+", 10);
        }
    }

    private static abstract class _CrueltyT extends Card {
        private final int bonusPct;

        public _CrueltyT(String cardName, int bonusPct) {
            super(cardName, Card.POWER, 1, Card.RARE);
            this.bonusPct = bonusPct;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += bonusPct;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Cruelty", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 100.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
                @Override public void onRegister(int counterIdx) {
                    state.properties.crueltyCounterIdx = counterIdx;
                }
            });
        }
    }

    // Cruelty (Rare) - 1 energy, Power
    //   Effect: Vulnerable enemies take an additional 25% damage.
    //   Upgraded Effect: Vulnerable enemies take an additional 50% damage.
    // TODO CHANGED: Cruelty (Uncommon) - 1 energy, Power
    //   Effect: Vulnerable enemies take an additional 25% damage.
    //   Upgraded Effect: Vulnerable enemies take an additional 50% damage.
    public static class Cruelty extends _CrueltyT {
        public Cruelty() {
            super("Cruelty", 25);
        }
    }

    public static class CrueltyP extends _CrueltyT {
        public CrueltyP() {
            super("Cruelty+", 50);
        }
    }

    // Dark Embrace (Rare) - 2 energy, Power
    //   Effect: Whenever a card is Exhausted, draw 1 card.
    //   Upgraded Effect (1 energy): Whenever a card is Exhausted, draw 1 card.
    public static class DarkEmbrace extends CardIronclad._DarkEmbraceT {
        public DarkEmbrace() {
            super("Dark Embrace", 2, Card.RARE);
        }
    }

    public static class DarkEmbraceP extends CardIronclad._DarkEmbraceT {
        public DarkEmbraceP() {
            super("Dark Embrace+", 1, Card.RARE);
        }
    }

    // Demon Form (Rare) - 3 energy, Power
    //   Effect: At the start of your turn, gain 2 Strength.
    //   Upgraded Effect: At the start of your turn, gain 3 Strength.
    // TODO CHANGED: Demon Form (Rare) - 3 energy, Power
    //   Effect: At the start of your turn, gain 3 Strength.
    //   Upgraded Effect: At the start of your turn, gain 4 Strength.
    public static class DemonForm extends CardIronclad.DemonForm {
    }

    public static class DemonFormP extends CardIronclad.DemonFormP {
    }

    // Feed (Rare) - 1 energy, Attack
    //   Effect: Deal 10 damage. If Fatal, raise your Max HP by 3. Exhaust.
    //   Upgraded Effect: Deal 12 damage. If Fatal, raise your Max HP by 4. Exhaust.
    public static class Feed extends CardIronclad.Feed {
    }

    public static class FeedP extends CardIronclad.FeedP {
    }

    // Fiend Fire (Rare) - 2 energy, Attack
    //   Effect: Exhaust your Hand. Deal 7 damage for each card Exhausted. Exhaust.
    //   Upgraded Effect: Exhaust your Hand. Deal 10 damage for each card Exhausted. Exhaust.
    public static class FiendFire extends CardIronclad.FiendFire {
    }

    public static class FiendFireP extends CardIronclad.FiendFireP {
    }

    private static abstract class _HellraiserT extends Card {
        public _HellraiserT(String cardName, int energyCost) {
            super(cardName, Card.POWER, energyCost, Card.RARE);
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Hellraiser", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 2.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardDrawnHandler("Hellraiser", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (state.getCounterForRead()[counterIdx] > 0 && state.properties.isStrikeCard[cardIdx]) {
                        state.addGameActionToStartOfDeque(new GameEnvironmentAction() {
                            @Override public void doAction(GameState state) {
                                if (!state.removeCardFromHand(cardIdx)) {
                                    return;
                                }
                                var action = state.properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][cardIdx];
                                state.playCard(action, -1, true, null, false, false, -1, -1, -1);
                                while (state.actionCtx == GameActionCtx.SELECT_ENEMY) {
                                    int enemyIdx = GameStateUtils.getRandomEnemyIdx(state, RandomGenCtx.RandomEnemyGeneral);
                                    if (state.properties.makingRealMove || state.properties.stateDescOn) {
                                        state.getStateDesc().append(" -> ").append(state.getEnemiesForRead().get(enemyIdx).getName()).append(" (").append(enemyIdx).append(")");
                                    }
                                    state.playCard(action, enemyIdx, true, null, false, false, -1, -1, -1);
                                }
                            }

                            @Override public boolean canHappenInsideCardPlay() {
                                return true;
                            }
                        });
                    }
                }
            });
        }
    }

    // Hellraiser (Rare) - 2 energy, Power
    //   Effect: Whenever you draw a card containing “Strike”, it is played against a random enemy.
    //   Upgraded Effect (1 energy): Whenever you draw a card containing “Strike”, it is played against a random enemy.
    // TODO CHANGED: Hellraiser (Rare) - 2 energy, Power
    //   Effect: Whenever you draw a card containing "Strike", it is played against a random enemy.
    //   Upgraded Effect (1 energy): Whenever you draw a card containing "Strike", it is played against a random enemy.
    public static class Hellraiser extends _HellraiserT {
        public Hellraiser() {
            super("Hellraiser", 2);
        }
    }

    public static class HellraiserP extends _HellraiserT {
        public HellraiserP() {
            super("Hellraiser+", 1);
        }
    }

    // Impervious (Rare) - 2 energy, Skill
    //   Effect: Gain 30 Block. Exhaust.
    //   Upgraded Effect: Gain 40 Block. Exhaust.
    public static class Impervious extends CardIronclad.Impervious {
    }

    public static class ImperviousP extends CardIronclad.ImperviousP {
    }

    // Juggernaut (Rare) - 2 energy, Power
    //   Effect: Whenever you gain Block, deal 5 damage to a random enemy.
    //   Upgraded Effect: Whenever you gain Block, deal 7 damage to a random enemy.
    // TODO CHANGED: Juggernaut (Rare) - 2 energy, Power
    //   Effect: Whenever you gain Block, deal 6 damage to a random enemy.
    //   Upgraded Effect: Whenever you gain Block, deal 8 damage to a random enemy.
    public static class Juggernaut extends CardIronclad.Juggernaut {
    }

    public static class JuggernautP extends CardIronclad.JuggernautP {
    }

    private static abstract class _MangleT extends Card {
        private final int strengthLoss;

        public _MangleT(String cardName, int damage, int strengthLoss) {
            super(cardName, Card.ATTACK, 3, Card.RARE);
            this.damage = damage;
            this.strengthLoss = strengthLoss;
            entityProperty.selectEnemy = true;
            entityProperty.affectEnemyStrength = true;
            entityProperty.affectEnemyStrengthEot = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            enemy.applyDebuff(state, DebuffType.LOSE_STRENGTH_EOT, strengthLoss);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Mangle (Rare) - 3 energy, Attack
    //   Effect: Deal 15 damage. Enemy loses 10 Strength this turn.
    //   Upgraded Effect: Deal 20 damage. Enemy loses 15 Strength this turn.
    // TODO CHANGED: Mangle (Rare) - 3 energy, Attack
    //   Effect: Deal 20 damage. Enemy loses 10 Strength this turn.
    //   Upgraded Effect: Deal 26 damage. Enemy loses 15 Strength this turn.
    public static class Mangle extends _MangleT {
        public Mangle() {
            super("Mangle", 15, 10);
        }
    }

    public static class MangleP extends _MangleT {
        public MangleP() {
            super("Mangle+", 20, 15);
        }
    }

    // No need to implement Midnight: Multiplayer

    // Offering (Rare) - 0 energy, Skill
    //   Effect: Lose 6 HP. Gain 2 energy. Draw 3 cards. Exhaust.
    //   Upgraded Effect: Lose 6 HP. Gain 2 energy. Draw 5 cards. Exhaust.
    public static class Offering extends CardIronclad.Offering {
    }

    public static class OfferingP extends CardIronclad.OfferingP {
    }

    private static abstract class _OneTwoPunchT extends Card {
        private final int n;

        public _OneTwoPunchT(String cardName, int n) {
            super(cardName, Card.SKILL, 1, Card.RARE);
            this.n = n;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += n;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("OneTwoPunch", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = Math.abs(state.getCounterForRead()[counterIdx]) / 4.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardPlayedHandler("OneTwoPunch", new GameEventCardHandler(GameEventCardHandler.CLONE_CARD_PRIORITY) {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    var card = state.properties.cardDict[cardIdx];
                    if (cloneSource != null || card.cardType != Card.ATTACK) {
                        return;
                    } else if (state.getCounterForRead()[counterIdx] == 0) {
                        return;
                    }
                    var counters = state.getCounterForWrite();
                    counters[counterIdx] -= 1;
                    state.addGameActionToEndOfDeque(curState -> {
                        var action = curState.properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][cardIdx];
                        curState.playCard(action, lastIdx, true, OneTwoPunch.class, false, false, energyUsed, starUsed, cloneParentLocation);
                    });
                }
            });
            state.properties.addEndOfTurnHandler("OneTwoPunch", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.getCounterForRead()[counterIdx] > 0) {
                        state.getCounterForWrite()[counterIdx] = 0;
                    }
                }
            });
        }
    }

    // One-Two Punch (Rare) - 1 energy, Skill
    //   Effect: This turn, your next Attack is played an extra time.
    //   Upgraded Effect: This turn, your next 2 Attacks are played an extra time.
    public static class OneTwoPunch extends _OneTwoPunchT {
        public OneTwoPunch() {
            super("One-Two Punch", 1);
        }
    }

    public static class OneTwoPunchP extends _OneTwoPunchT {
        public OneTwoPunchP() {
            super("One-Two Punch+", 2);
        }
    }

    private static abstract class _PactsEndT extends Card {
        public _PactsEndT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 0, Card.RARE);
            this.damage = damage;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                state.playerDoDamageToEnemy(enemy, damage, this);
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public int energyCost(GameState state) {
            if (state == null) return 0;
            return state.getNumCardsInExhaust() >= 3 ? 0 : -1;
        }
    }

    // Pact's End (Rare) - 0 energy, Attack
    //   Effect: Can only be played if you have 3 or more cards in your Exhaust Pile. Deal 17 damage to ALL enemies.
    //   Upgraded Effect: Can only be played if you have 3 or more cards in your Exhaust Pile. Deal 23 damage to ALL enemies.
    // TODO CHANGED: Pact's End (Rare) - 0 energy, Attack
    //   Effect: If you have 3 or more cards in your Exhaust Pile, deal 18 damage to ALL enemies.
    //   Upgraded Effect: If you have 3 or more cards in your Exhaust Pile, deal 24 damage to ALL enemies.
    public static class PactsEnd extends _PactsEndT {
        public PactsEnd() {
            super("Pact's End", 17);
        }
    }

    public static class PactsEndP extends _PactsEndT {
        public PactsEndP() {
            super("Pact's End+", 23);
        }
    }

    private static abstract class _PrimalForceT extends Card {
        public _PrimalForceT(String cardName) {
            super(cardName, Card.SKILL, 0, Card.RARE);
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var handArr = state.getHandArrForWrite();
            for (int i = 0; i < state.handArrLen; i++) {
                if (state.properties.cardDict[handArr[i]].cardType == Card.ATTACK) {
                    handArr[i] = (short) generatedCardIdx;
                }
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Primal Force (Rare) - 0 energy, Skill
    //   Effect: Transform all Attacks in your Hand into Giant Rock.
    //   Upgraded Effect: Transform all Attacks in your Hand into Giant Rock+.
    public static class PrimalForce extends _PrimalForceT {
        public PrimalForce() {
            super("Primal Force");
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardColorless2.GiantRock());
        }
    }

    public static class PrimalForceP extends _PrimalForceT {
        public PrimalForceP() {
            super("Primal Force+");
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardColorless2.GiantRockP());
        }
    }

    private static abstract class _PyreT extends Card {
        private final int energy;

        public _PyreT(String cardName, int energy) {
            super(cardName, Card.POWER, 2, Card.RARE);
            this.energy = energy;
            this.entityProperty.changeEnergyRefill = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.energyRefill += energy;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Pyre (Rare) - 2 energy, Power
    //   Effect: Gain energy at the start of each turn.
    //   Upgraded Effect: Gain 2 energy at the start of each turn.
    public static class Pyre extends _PyreT {
        public Pyre() {
            super("Pyre", 1);
        }
    }

    public static class PyreP extends _PyreT {
        public PyreP() {
            super("Pyre+", 2);
        }
    }

    private static abstract class _StokeT extends Card {
        public _StokeT(String cardName, int energyCost) {
            super(cardName, Card.SKILL, energyCost, Card.RARE);
            exhaustWhenPlayed = true;
            canExhaustAnyCard = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int c = state.handArrLen;
            for (int i = 0; i < c; i++) {
                state.exhaustCardFromHandByPosition(i, false);
            }
            state.updateHandArr();
            if (c > 0) {
                state.setIsStochastic();
            }
            for (int i = 0; i < c; i++) {
                int randomIdx = state.getSearchRandomGen().nextInt(generatedCardIdxes.length, RandomGenCtx.RandomCardGen, new Tuple<>(state, generatedCardIdxes));
                state.addCardToHand(state.createCard(generatedCardIdxes[randomIdx]));
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            var generatedCards = CardManager.getCharacterCards(properties.character, false);
            return upgraded() ? generatedCards.stream().map(Card::getUpgrade).filter(Objects::nonNull).toList() : generatedCards;
        }

        protected abstract boolean upgraded();
    }

    // Stoke (Rare) - 1 energy, Skill
    //   Effect: Exhaust your Hand. Add 1 random card into your Hand for each card Exhausted.
    //   Upgraded Effect: Exhaust your Hand. Add 1 random Upgraded card into your Hand for each card Exhausted.
    public static class Stoke extends _StokeT {
        public Stoke() {
            super("Stoke", 1);
        }

        @Override protected boolean upgraded() {
            return false;
        }
    }

    public static class StokeP extends _StokeT {
        public StokeP() {
            super("Stoke+", 0);
        }

        @Override protected boolean upgraded() {
            return true;
        }
    }

    // No need to implement Tank: Multiplayer

    private static abstract class _TearAsunderT extends Card {
        public _TearAsunderT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 2, Card.RARE);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int hits = 1 + state.getCounterForRead()[counterIdx];
            for (int i = 0; i < hits; i++) {
                state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addOnDamageHandler("TearAsunder", new OnDamageHandler() {
                @Override public void handle(GameState state, Object source, boolean isAttack, int damageDealt) {
                    if (damageDealt <= 0) return;
                    state.getCounterForWrite()[counterIdx]++;
                }
            });
            state.properties.registerCounter("TearAsunder", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 10.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
        }
    }

    // Tear Asunder (Rare) - 2 energy, Attack
    //   Effect: Deal 5 damage. Hits an additional time for each time you lost HP this combat.
    //   Upgraded Effect: Deal 7 damage. Hits an additional time for each time you lost HP this combat.
    public static class TearAsunder extends _TearAsunderT {
        public TearAsunder() {
            super("Tear Asunder", 5);
        }
    }

    public static class TearAsunderP extends _TearAsunderT {
        public TearAsunderP() {
            super("Tear Asunder+", 7);
        }
    }

    // Thrash (Rare) - 1 energy, Attack
    //   Effect: Deal 4 damage twice. Exhaust a random Attack in your Hand and add its damage to this card.
    //   Upgraded Effect: Deal 6 damage twice. Exhaust a random Attack in your Hand and add its damage to this card.
    private static abstract class _ThrashT extends Card {
        public _ThrashT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 1, Card.RARE);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            exhaustAttacks = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            state.playerDoDamageToEnemy(enemy, damage, this);
            state.getCounterForWrite()[counterIdx] = 0;

            int selectedAttackPos = GameStateUtils.getRandomCardInHand(state, (card, cardIdx) -> card.cardType == Card.ATTACK);
            if (selectedAttackPos < 0) {
                return GameActionCtx.PLAY_CARD;
            }

            int cardIdx = state.getHandArrForRead()[selectedAttackPos];
            int gainedDamage = state.properties.cardDict[cardIdx].getAttackDamage(state);
            if (gainedDamage > 0) {
                state.getCounterForWrite()[counterIdx] = gainedDamage;
            }
            state.exhaustCardFromHandByPosition(selectedAttackPos, true);
            return GameActionCtx.PLAY_CARD;
        }

        public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            var c = new ArrayList<Card>();
            for (Card card : cards) {
                if (card.getBaseCard() instanceof _ThrashT t && t.sameUpgrade(this)) {
                    for (int j = t.damage + 1; j <= GameProperties.maxThrashDamage; j++) {
                        c.add(card.wrapAfterPlay(newCard(j)));
                    }
                }
            }
            return c;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Thrash", this, null);
        }

        @Override public int onPlayTransformCardIdx(GameState state, int cardIdx) {
            int gainedDamage = state.getCounterForRead()[counterIdx];
            if (gainedDamage <= 0) {
                return -1;
            }
            state.getCounterForWrite()[counterIdx] = 0;
            int newDamage = Math.min(GameProperties.maxThrashDamage, damage + gainedDamage);
            return state.properties.findCardIndex(state.properties.cardDict[cardIdx].wrap(newCard(newDamage)));
        }

        abstract Card newCard(int damage);

        abstract boolean sameUpgrade(_ThrashT other);

        @Override public float getPhantomNNNumber() {
            return damage / 50.0f;
        }
    }

    public static class Thrash extends _ThrashT {
        public Thrash() {
            this(4);
        }

        public Thrash(int damage) {
            super(damage == 4 ? "Thrash" : "Thrash (" + damage + ")", damage);
        }

        @Override Card newCard(int damage) {
            return new Thrash(damage);
        }

        @Override boolean sameUpgrade(_ThrashT other) {
            return other instanceof Thrash;
        }

        @Override public Card getUpgrade() {
            return new ThrashP(damage);
        }

        @Override public Card getCardWithOriginalNumber() {
            return new Thrash(4);
        }
    }

    public static class ThrashP extends _ThrashT {
        public ThrashP() {
            this(6);
        }

        public ThrashP(int damage) {
            super(damage == 6 ? "Thrash+" : "Thrash+ (" + damage + ")", damage);
        }

        @Override Card newCard(int damage) {
            return new ThrashP(damage);
        }

        @Override boolean sameUpgrade(_ThrashT other) {
            return other instanceof ThrashP;
        }

        @Override public Card getDowngrade() {
            return new Thrash(damage);
        }

        @Override public Card getCardWithOriginalNumber() {
            return new ThrashP(6);
        }
    }

    private static abstract class _UnmovableT extends Card {
        public _UnmovableT(String cardName, int energyCost) {
            super(cardName, Card.POWER, energyCost, Card.RARE);
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            // Counter layout: bits[23:16] = permanent stacks, bits[15:8] = card-plays used this turn, bit[0] = current-card-triggered flag.
            state.getCounterForWrite()[counterIdx] += (1 << 16);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Unmovable", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    int v = state.getCounterForRead()[counterIdx];
                    input[idx] = ((v >> 16) & 0xFF) / 5.0f;
                    input[idx + 1] = ((v >> 8) & 0xFF) / 5.0f;
                    return idx + 2;
                }

                @Override public int getInputLenDelta() {
                    return 2;
                }

                @Override public void onRegister(int counterIdx) {
                    state.properties.unmovableCounterIdx = counterIdx;
                }
            });
            state.properties.addOnCardPlayedHandler("Unmovable", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    int v = state.getCounterForRead()[counterIdx];
                    if ((v & 1) != 0) {
                        // Card triggered a doubling this turn; count it and clear the per-card flag.
                        state.getCounterForWrite()[counterIdx] = (v & ~1) + (1 << 8);
                    }
                }
            });
            state.properties.addStartOfTurnHandler("Unmovable", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    // Keep only permanent stacks, clearing the turn-used count and per-card flag.
                    int v = state.getCounterForRead()[counterIdx];
                    state.getCounterForWrite()[counterIdx] = v & ~0xFFFF;
                }
            });
        }
    }

    // Unmovable (Rare) - 2 energy, Power
    //   Effect: The first time you gain Block from a card each turn, double the amount gained.
    //   Upgraded Effect (1 energy): The first time you gain Block from a card each turn, double the amount gained.
    public static class Unmovable extends _UnmovableT {
        public Unmovable() {
            super("Unmovable", 2);
        }
    }

    public static class UnmovableP extends _UnmovableT {
        public UnmovableP() {
            super("Unmovable+", 1);
        }
    }

    // Not Yet (Rare) - 2 energy, Skill
    //   Effect: Heal 10 HP. Exhaust.
    //   Upgraded Effect: Heal 13 HP. Exhaust.
    private static abstract class _NotYetT extends Card {
        private final int heal;

        public _NotYetT(String cardName, int heal) {
            super(cardName, Card.SKILL, 2, Card.RARE);
            this.heal = heal;
            healPlayer = true;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.healPlayer(heal);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class NotYet extends _NotYetT {
        public NotYet() {
            super("Not Yet", 10);
        }
    }

    public static class NotYetP extends _NotYetT {
        public NotYetP() {
            super("Not Yet+", 13);
        }
    }

    // **************************************************************************************************
    // ********************************************* Event  *********************************************
    // **************************************************************************************************

    // Clash (Event) - 0 energy, Attack
    //   Effect: Can only be played if every card in your Hand is an Attack. Deal 14 damage.
    //   Upgraded Effect: Can only be played if every card in your Hand is an Attack. Deal 18 damage.
    public static class Clash extends CardIronclad.Clash {
    }

    public static class ClashP extends CardIronclad.ClashP {
    }

    // Dual Wield (Event) - 1 energy, Skill
    //   Effect: Choose an Attack or Power card. Add a copy of that card into your Hand.
    //   Upgraded Effect: Choose an Attack or Power card. Add 2 copies of that card into your Hand.
    public static class DualWield extends CardIronclad.DualWield {
    }

    public static class DualWieldP extends CardIronclad.DualWieldP {
    }

    // Entrench (Event) - 2 energy, Skill
    //   Effect: Double your Block.
    //   Upgraded Effect (1 energy): Double your Block.
    public static class Entrench extends CardIronclad.Entrench {
    }

    public static class EntrenchP extends CardIronclad.EntrenchP {
    }

    // **************************************************************************************************
    // ********************************************* Ancient *********************************************
    // **************************************************************************************************

    private static abstract class _BreakT extends Card {
        private final int vulnerable;

        public _BreakT(String cardName, int damage, int vulnerable) {
            super(cardName, Card.ATTACK, 1, Card.RARE);
            this.damage = damage;
            this.vulnerable = vulnerable;
            entityProperty.selectEnemy = true;
            entityProperty.vulnEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            enemy.applyDebuff(state, DebuffType.VULNERABLE, vulnerable);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Break (Ancient) - 1 energy, Attack
    //   Effect: Deal 20 damage. Apply 5 Vulnerable.
    //   Upgraded Effect: Deal 30 damage. Apply 7 Vulnerable.
    public static class Break extends _BreakT {
        public Break() {
            super("Break", 20, 5);
        }
    }

    public static class BreakP extends _BreakT {
        public BreakP() {
            super("Break+", 30, 7);
        }
    }

    // Corruption (Ancient) - 3 energy, Power
    //   Effect: Skills cost 0 energy. Whenever you play a Skill, Exhaust it.
    //   Upgraded Effect (2 energy): Skills cost 0 energy. Whenever you play a Skill, Exhaust it.
    public static class Corruption extends CardIronclad.Corruption {
    }

    public static class CorruptionP extends CardIronclad.CorruptionP {
    }
}
