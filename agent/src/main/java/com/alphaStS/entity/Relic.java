package com.alphaStS.entity;

import com.alphaStS.*;
import com.alphaStS.action.CardDrawAction;
import com.alphaStS.action.GameEnvironmentAction;
import com.alphaStS.card.*;
import com.alphaStS.enemy.Enemy;
import com.alphaStS.enemy.EnemyReadOnly;
import com.alphaStS.enemy.PredefinedEncounter;
import com.alphaStS.enums.DebuffType;
import com.alphaStS.enums.EnemyDeathCause;
import com.alphaStS.gameAction.GameActionCtx;
import com.alphaStS.enums.OrbType;
import com.alphaStS.enums.Stance;
import com.alphaStS.eventHandler.GameEventCardHandler;
import com.alphaStS.eventHandler.GameEventEnemyHandler;
import com.alphaStS.eventHandler.GameEventHandler;
import com.alphaStS.eventHandler.OnDamageHandler;
import com.alphaStS.random.RandomGenCtx;
import com.alphaStS.gui.BattleBuilderJsonReader;
import com.alphaStS.utils.CounterStat;
import com.alphaStS.utils.Tuple;
import com.alphaStS.utils.Utils;
import one.util.streamex.IntStreamEx;

import java.util.*;

public abstract class Relic implements GameProperties.CounterRegistrant, GameProperties.TrainingTargetRegistrant {
    public EntityProperty entityProperty = new EntityProperty();
    public boolean healPlayer;
    public boolean scry;
    public boolean[] preBattleScenariosEnabled;
    public boolean[] battleRandomizationIdxsEnabled;
    public Card startOfBattleAction;
    public int generatedCardIdx = -1; // when getPossibleGeneratedCards return 1 card, this is the card index for it
    public int[] generatedCardIdxes; // when getPossibleGeneratedCards returns non-empty list, this is the card indexes for each card in the order of the list
    public int[] generatedCardReverseIdxes; // given a cardIdx, return the index of it in generatedCardIdxes (-1 otherwise)

    public void setupGeneratedCardIndexes(GameProperties properties) {
        List<Card> possibleCards = getPossibleGeneratedCards(properties, List.of(properties.cardDict));
        var result = GameStateUtils.setupGeneratedCardIndexes(possibleCards, properties);
        generatedCardIdx = result.v1();
        generatedCardIdxes = result.v2();
        generatedCardReverseIdxes = result.v3();
    }

    public void gamePropertiesSetup(GameState state) {}
    public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) { return List.of(); }
    public List<Card> getPossibleTransformTmpCostCards(GameProperties properties, List<Card> cards) { return List.of(); }
    public List<Card> getPossibleSelect1OutOf3Cards(GameProperties gameProperties) { return List.of(); }
    public Relic setPreBattleScenariosEnabled(int... preBattleScenariosEnabled) {
        if (preBattleScenariosEnabled.length == 0) {
            this.preBattleScenariosEnabled = null;
            return this;
        }
        int maxIdx = Arrays.stream(preBattleScenariosEnabled).max().orElse(0);
        this.preBattleScenariosEnabled = new boolean[maxIdx + 1];
        for (int idx : preBattleScenariosEnabled) {
            this.preBattleScenariosEnabled[idx] = true;
        }
        return this;
    }

    public Relic setBattleRandomizationIdxsEnabled(int... battleRandomizationIdxsEnabled) {
        if (battleRandomizationIdxsEnabled.length == 0) {
            this.battleRandomizationIdxsEnabled = null;
            return this;
        }
        int maxIdx = Arrays.stream(battleRandomizationIdxsEnabled).max().orElse(0);
        this.battleRandomizationIdxsEnabled = new boolean[maxIdx + 1];
        for (int idx : battleRandomizationIdxsEnabled) {
            this.battleRandomizationIdxsEnabled[idx] = true;
        }
        return this;
    }

    public boolean isRelicEnabledInScenario(GameState state) {
        boolean scenarioEnabled = preBattleScenariosEnabled == null || 
            (state.preBattleScenariosChosenIdx >= 0 && state.preBattleScenariosChosenIdx < preBattleScenariosEnabled.length && preBattleScenariosEnabled[state.preBattleScenariosChosenIdx]);
        boolean battleRandomizationEnabled = battleRandomizationIdxsEnabled == null ||
            (state.battleRandomizationIdxChosen >= 0 && state.battleRandomizationIdxChosen < battleRandomizationIdxsEnabled.length && battleRandomizationIdxsEnabled[state.battleRandomizationIdxChosen]);
        return scenarioEnabled && battleRandomizationEnabled;
    }

    public boolean isRelicEnabledInScenario(int preBattleScenariosIdx) {
        boolean scenarioEnabled = preBattleScenariosEnabled == null ||
            (preBattleScenariosIdx >= 0 && preBattleScenariosIdx < preBattleScenariosEnabled.length && preBattleScenariosEnabled[preBattleScenariosIdx]);
        return scenarioEnabled;
    }

    int counterIdx = -1;

    @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
        counterIdx = idx;
    }

    @Override public int getCounterIdx(GameProperties gameProperties) {
        return counterIdx;
    }

    int vExtraIdx = -1;

    @Override public void setVExtraIdx(GameProperties properties, int idx) {
        vExtraIdx = idx;
    }

    public static boolean isEliteFight(GameState state) {
        for (var enemy : state.getEnemiesForRead()) {
            if (enemy.isAlive() && enemy.properties.isElite) {
                return true;
            }
        }
        return false;
    }

    public static boolean isBossFight(GameState state) {
        for (var enemy : state.getEnemiesForRead()) {
            if (enemy.isAlive() && enemy.properties.isBoss) {
                return true;
            }
        }
        return false;
    }

    String displayString;
    @Override
    public String toString() {
        if (displayString == null) {
            Class<?> cls = this.getClass();
            String name = null;
            while (cls != null && Relic.class.isAssignableFrom(cls)) {
                name = BattleBuilderJsonReader.RELIC_CLASS_TO_NAME.get(cls);
                if (name != null) break;
                cls = cls.getSuperclass();
            }
            displayString = name != null ? name : Utils.camelCaseToDisplayString(this.getClass().getSimpleName());
        }
        return displayString;
    }

    // ************************************************************* Common Relics ******************************************************************
    // **********************************************************************************************************************************************

    // Akabeko (Common)
    //   Effect: Your first Attack each combat deals 8 additional damage
    public static class Akabeko extends Relic {
        public Akabeko() {
            entityProperty.addPossibleBuff(PlayerBuff.AKABEKO);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.addBuff(PlayerBuff.AKABEKO);
                    }
                }
            });
            state.properties.addOnCardPlayedHandler(new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (state.properties.cardDict[cardIdx].cardType == Card.ATTACK) {
                        state.removeBuff(PlayerBuff.AKABEKO);
                    }
                }
            });
        }
    }

    // Anchor (Common)
    //   Effect: Start each combat with 10 Block.
    public static class Anchor extends Relic {
        private final int block;

        public Anchor() {
            this(10);
        }

        public Anchor(int block) {
            this.block = block;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfTurnHandler("Anchor", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.turnNum == 1 && isRelicEnabledInScenario(state)) {
                        state.playerGainBlockNotFromCardPlay(block);
                    }
                }
            });
        }
    }

    // Ancient Tea Set (Common)
    //   Effect: Whenever you enter a Rest Site, start the next combat with 2 extra Energy.
    public static class AncientTeaSet extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state) && state.isFirstEncounter()) {
                        state.energy += 2;
                    }
                }
            });
        }
    }

    // Art of War (Common)
    //   Effect: If you do not play any Attacks during your turn, gain an additional Energy next turn.
    public static class ArtOfWar extends Relic {
        public ArtOfWar() {
            entityProperty.addPossibleBuff(PlayerBuff.ART_OF_WAR);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addOnCardPlayedHandler(new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    if (state.properties.cardDict[cardIdx].cardType == Card.ATTACK) {
                        state.removeBuff(PlayerBuff.ART_OF_WAR);
                    }
                }
            });
            state.properties.addStartOfTurnHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    if (state.turnNum > 1 && state.hasBuff(PlayerBuff.ART_OF_WAR)) {
                        state.gainEnergy(1);
                    }
                    state.addBuff(PlayerBuff.ART_OF_WAR);
                }
            });
        }
    }

    // Bag of Marbles (Common)
    //   Effect: At the start of each combat, apply 1 Vulnerable to ALL enemies.
    public static class BagOfMarbles extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            entityProperty.vulnEnemy = true;
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                            enemy.applyDebuff(state, DebuffType.VULNERABLE, 1);
                        }
                    }
                }
            });
        }
    }

    // Bag of Preparation (Common)
    //   Effect: At the start of each combat, draw 2 additional cards.
    public static class BagOfPreparation extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler("BagOfPreparation", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.draw(2);
                    }
                }
            });
        }
    }

    // Blood Vial (Common)
    //   Effect: At the start of each combat, heal 2 HP.
    public static class BloodVial extends Relic {
        private final int heal;

        public BloodVial() {
            this(2);
        }

        public BloodVial(int heal) {
            this.heal = heal;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.bloodVial = this;
            state.properties.addEndOfBattleHandler("BloodVial", new GameEventHandler(1) {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state) && !state.isEncounter(PredefinedEncounter.CORRUPT_HEART)) {
                        state.healPlayer(heal);
                    }
                }
            });
        }
    }

    // Bronze Scales (Common)
    //   Effect: Start each combat with 3 Thorns.
    public static class BronzeScales extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerThornCounter(state, this);
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.getCounterForWrite()[counterIdx] += 3;
                    }
                }
            });
        }
    }

    // Centennial Puzzle (Common)
    //   Effect: The first time you lose HP each combat, draw 3 cards.
    public static class CentennialPuzzle extends Relic {
        public CentennialPuzzle() {
            entityProperty.addPossibleBuff(PlayerBuff.CENTENNIAL_PUZZLE);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.addBuff(PlayerBuff.CENTENNIAL_PUZZLE);
                    }
                }
            });
            state.properties.addOnDamageHandler(new OnDamageHandler() {
                @Override public void handle(GameState state, Object source, boolean isAttack, int damageDealt) {
                    if (damageDealt <= 0) return;
                    if (state.hasBuff(PlayerBuff.CENTENNIAL_PUZZLE)) {
                        state.removeBuff(PlayerBuff.CENTENNIAL_PUZZLE);
                        state.addGameActionToEndOfDeque(new CardDrawAction(3));
                    }
                }
            });
        }
    }

    // No need to implement Ceramic Fish
    // No need to implement Dream Catcher

    // Happy Flower (Common)
    //   Effect: Every 3 turns, gain 1 Energy.
    public static class HappyFlower extends Relic {
        int n;
        int healthReward;
        int period;
        protected String counterName = "HappyFlower";

        public HappyFlower() {
            this(0, 0);
        }

        public HappyFlower(int n, int healthReward) {
            this(n, healthReward, 3);
        }

        public HappyFlower(int n, int healthReward, int period) {
            this.n = n;
            this.healthReward = healthReward;
            this.period = period;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter(counterName, this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    var counter = state.getCounterForRead();
                    input[idx] = (counter[counterIdx] == 0 ? period : counter[counterIdx]) / (float) period;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            }, true);
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.getCounterForWrite()[counterIdx] = n;
                    }
                }
            });
            state.properties.addStartOfTurnHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    var counter = state.getCounterForWrite();
                    counter[counterIdx]++;
                    if (counter[counterIdx] == period) {
                        counter[counterIdx] = 0;
                        state.gainEnergy(1);
                    }
                }
            });
            if (healthReward > 0) {
                state.properties.addExtraTrainingTarget(counterName, this, new TrainingTarget() {
                    @Override public void fillVArray(GameState state, VArray v, int isTerminal) {
                        if (isTerminal > 0) {
                            v.setVExtra(vExtraIdx, state.getCounterForRead()[counterIdx] / (double) period);
                        } else if (isTerminal == 0) {
                            v.setVExtra(vExtraIdx, state.getVExtra(vExtraIdx));
                        }
                    }

                    @Override public void updateQValues(GameState state, VArray v) {
                        if (!state.isEncounter(PredefinedEncounter.CORRUPT_HEART)) {
                            v.add(GameState.V_HEALTH_IDX, healthReward * v.getVExtra(vExtraIdx) / state.getPlayerForRead().getMaxHealth());
                        }
                    }
                });
            }
        }

        @Override public void setCounterIdx(GameProperties properties, int counterIdx) {
            super.setCounterIdx(properties, counterIdx);
            properties.happyFlowerCounterIdx = counterIdx;
        }

        @Override public CounterStat getCounterStat() {
            return new CounterStat(counterIdx, "Happy Flower").setShowFrequency(true);
        }
    }

    // No need to implement Juzu Bracelet

    // Lantern (Common)
    //   Effect: Gain 1 Energy on the first turn of each combat.
    public static class Lantern extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler("BagOfPreparation", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.gainEnergy(1);
                    }
                }
            });
        }
    }

    // No need to implement Maw Bank
    // No need to implement Meal Ticket

    // Nunchaku (Common)
    //   Effect: Every time you play 10 Attacks, gain 1 Energy.
    public static class Nunchaku extends Relic {
        int n;
        int healthReward;

        public Nunchaku() {
            this(0, 0);
        }

        public Nunchaku(int n, int healthReward) {
            this.n = n;
            this.healthReward = healthReward;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Nunchaku", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    var counter = state.getCounterForRead();
                    input[idx] = (counter[counterIdx] + 1) / 10.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            }, true);
            state.properties.addOnCardPlayedHandler(new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    if (state.properties.cardDict[cardIdx].cardType == Card.ATTACK) {
                        var counter = state.getCounterForWrite();
                        counter[counterIdx]++;
                        if (counter[counterIdx] == 10) {
                            counter[counterIdx] = 0;
                            state.gainEnergy(1);
                        }
                    }
                }
            });
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.getCounterForWrite()[counterIdx] = n;
                    }
                }
            });
            if (healthReward > 0) {
                state.properties.addExtraTrainingTarget("Nunchaku", this, new TrainingTarget() {
                    @Override public void fillVArray(GameState state, VArray v, int isTerminal) {
                        if (isTerminal > 0) {
                            v.setVExtra(vExtraIdx, state.getCounterForRead()[counterIdx] / 9.0);
                        } else if (isTerminal == 0) {
                            v.setVExtra(vExtraIdx, state.getVExtra(vExtraIdx));
                        }
                    }

                    @Override public void updateQValues(GameState state, VArray v) {
                        v.add(GameState.V_HEALTH_IDX, healthReward * v.getVExtra(vExtraIdx) / state.getPlayerForRead().getMaxHealth());
                    }
                });
            }
        }

        @Override public void setCounterIdx(GameProperties properties, int counterIdx) {
            super.setCounterIdx(properties, counterIdx);
            properties.nunchakuCounterIdx = counterIdx;
        }

        @Override public CounterStat getCounterStat() {
            return new CounterStat(counterIdx, "Nunchaku");
        }
    }

    // No need to implement Omamori

    // Orichalcum (Common)
    //   Effect: If you end your turn without Block, gain 6 Block.
    public static class Orichalcum extends Relic {
        private final int gainBlock;

        public Orichalcum() {
            this(6);
        }

        public Orichalcum(int gainBlock) {
            this.gainBlock = gainBlock;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addPreEndOfTurnHandler(new GameEventHandler(0) {
                @Override public void handle(GameState state) {
                    if (state.getPlayerForRead().getBlock() == 0 && isRelicEnabledInScenario(state)) {
                        state.playerGainBlockNotFromCardPlay(gainBlock);
                    }
                }
            });
        }
    }

    // Pen Nib (Common)
    //   Effect: Every 10th Attack you play deals double damage.
    public static class PenNib extends Relic {
        int n;
        int healthReward;

        public PenNib() {
            this(0, 0);
        }

        public PenNib(int n, int healthReward) {
            this.n = n;
            this.healthReward = healthReward;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("PenNib", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    var counter = state.getCounterForRead();
                    input[idx] = (counter[counterIdx] + 1) / 10.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            }, true);
            state.properties.addOnCardPlayedHandler(new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    if (state.properties.cardDict[cardIdx].cardType == Card.ATTACK) {
                        var counter = state.getCounterForWrite();
                        counter[counterIdx]++;
                        if (counter[counterIdx] == 10) {
                            counter[counterIdx] = 0;
                        }
                    }
                }
            });
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state) && state.isFirstEncounter()) {
                        state.getCounterForWrite()[counterIdx] = n;
                    }
                }
            });
            if (healthReward > 0) {
                state.properties.addExtraTrainingTarget("PenNib", this, new TrainingTarget() {
                    @Override public void fillVArray(GameState state, VArray v, int isTerminal) {
                        if (isTerminal > 0) {
                            v.setVExtra(vExtraIdx, state.getCounterForRead()[counterIdx] / 9.0);
                        } else if (isTerminal == 0) {
                            v.setVExtra(vExtraIdx, state.getVExtra(vExtraIdx));
                        }
                    }

                    @Override public void updateQValues(GameState state, VArray v) {
                        if (!state.isEncounter(PredefinedEncounter.CORRUPT_HEART)) {
                            v.add(GameState.V_HEALTH_IDX, healthReward * v.getVExtra(vExtraIdx) / state.getPlayerForRead().getMaxHealth());
                        }
                    }
                });
            }
        }

        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            super.setCounterIdx(gameProperties, idx);
            gameProperties.penNibCounterIdx = idx;
        }

        @Override public CounterStat getCounterStat() {
            return new CounterStat(counterIdx, "Pen Nib");
        }
    }

    // Potion Belt (Common)
    //   Effect: Upon pickup, gain 2 Potion slots.
    public static class PotionBelt extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.numOfPotionSlots = 4;
        }
    }

    // Preserved Insect (Common)
    //   Effect: Enemies in Elite combats have 25% less HP.
    public static class PreservedInsect extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isEliteFight(state) && isRelicEnabledInScenario(state)) {
                        for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                            enemy.setHealth(enemy.getHealth() * 3 / 4);
                        }
                    }
                }
            });
        }
    }

    // No need to implement Regal Pillow
    // No need to implement Smiling Mask
    // No need to implement Strawberry

    // The Boot (Common)
    //   Effect: Whenever you would deal 4 or less unblocked Attack damage, increase it to 5.
    public static class TheBoot extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.boot = this;
        }
    }

    // No need to implement Tiny Chest

    // Toy Ornithopter (Common)
    //   Effect: Whenever you use a potion, heal 5 HP.
    public static class ToyOrnithopter extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.toyOrnithopter = this;
            // technically heals, but we don't actually want to wait for it
        }
    }

    // Vajra (Common)
    //   Effect: At the start of each combat, gain 1 Strength.
    public static class Vajra extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfTurnHandler("OddlySmoothStone", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.turnNum == 1 && isRelicEnabledInScenario(state)) {
                        state.playerGainStrength(1);
                    }
                }
            });
        }
    }

    // War Paint (Common)
    //   Effect: Upon pick up, Upgrade 2 random Skills.
    public static class WarPaint extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    var cards = IntStreamEx.of(state.getDeckArrForRead()).mapToObj((cardIdx) -> new Tuple<>(cardIdx, state.properties.cardDict[cardIdx].getUpgrade(state.properties))).filter((t) -> t.v2() != null).filter((t) -> t.v2().cardType == Card.SKILL).toList();
                    if (cards.size() == 1) {
                        state.removeCardFromDeck(cards.get(0).v1(), false);
                        state.addCardToDeckNonRandom(state.properties.findCardIndex(cards.get(0).v2()));
                        state.getStateDesc().append("War Paint: ").append(cards.get(0).v2().cardName);
                    } else if (cards.size() > 1) {
                        state.setIsStochastic();
                        var r1 = state.getSearchRandomGen().nextInt(cards.size(), RandomGenCtx.Misc);
                        var r2 = state.getSearchRandomGen().nextInt(cards.size() - 1, RandomGenCtx.Misc);
                        if (r2 >= r1) {
                            r2 += 1;
                        }
                        state.removeCardFromDeck(cards.get(r1).v1(), false);
                        state.addCardToDeckNonRandom(state.properties.findCardIndex(cards.get(r1).v2()));
                        state.removeCardFromDeck(cards.get(r2).v1(), false);
                        state.addCardToDeckNonRandom(state.properties.findCardIndex(cards.get(r2).v2()));
                        state.getStateDesc().append("War Paint: ").append(cards.get(r1).v2().cardName).append(", ").append(cards.get(r2).v2().cardName);
                    }
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return cards.stream().map(Card::getUpgrade).filter(Objects::nonNull).filter((card) -> card.cardType == Card.SKILL).distinct().toList();
        }
    }

    // Whetstone (Common)
    //   Effect: Upon pickup, Upgrade 2 random Attacks.
    public static class WhetStone extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    var cards = IntStreamEx.of(state.getDeckArrForRead()).mapToObj((cardIdx) -> new Tuple<>(cardIdx, state.properties.cardDict[cardIdx].getUpgrade(state.properties))).filter((t) -> t.v2() != null).filter((t) -> t.v2().cardType == Card.ATTACK).toList();
                    if (cards.size() == 1) {
                        state.removeCardFromDeck(cards.get(0).v1(), false);
                        state.addCardToDeckNonRandom(state.properties.findCardIndex(cards.get(0).v2()));
                        state.getStateDesc().append("Whet Stone: ").append(cards.get(0).v2().cardName);
                    } else if (cards.size() > 1) {
                        state.setIsStochastic();
                        var r1 = state.getSearchRandomGen().nextInt(cards.size(), RandomGenCtx.Misc);
                        var r2 = state.getSearchRandomGen().nextInt(cards.size() - 1, RandomGenCtx.Misc);
                        if (r2 >= r1) {
                            r2 += 1;
                        }
                        state.removeCardFromDeck(cards.get(r1).v1(), false);
                        state.addCardToDeckNonRandom(state.properties.findCardIndex(cards.get(r1).v2()));
                        state.removeCardFromDeck(cards.get(r2).v1(), false);
                        state.addCardToDeckNonRandom(state.properties.findCardIndex(cards.get(r2).v2()));
                        state.getStateDesc().append("Whet Stone: ").append(cards.get(r1).v2().cardName).append(", ").append(cards.get(r2).v2().cardName);
                    }
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return cards.stream().map(Card::getUpgrade).filter(Objects::nonNull).filter((card) -> card.cardType == Card.ATTACK).distinct().toList();
        }
    }

    // **********************************************************************************************************************************************
    // ************************************************************ Uncommon Relics *****************************************************************
    // **********************************************************************************************************************************************

    // Blue Candle (Uncommon)
    //   Effect: Unplayable Curse cards can now be played. Whenever you play a Curse, lose 1 HP and Exhaust it.
    public static class BlueCandle extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.blueCandle = this;
        }
    }

    public static class _BottledRelic extends Relic {
        public final Card card;

        public _BottledRelic(Card card) {
            this.card = card;
        }
    }

    // Bottled Flame (Uncommon)
    //   Effect: Upon pickup, choose an Attack card. At the start of each combat, this card will be in your hand.
    public static class BottledFlame extends _BottledRelic {
        public BottledFlame(Card card) {
            super(card);
        }
    }

    // Bottled Lightning (Uncommon)
    //   Effect: Upon pickup, choose a Skill card. At the start of each combat, this card will be in your hand.
    public static class BottledLightning extends _BottledRelic {
        public BottledLightning(Card card) {
            super(card);
        }
    }

    // Bottled Tornado (Uncommon)
    //   Effect: Upon pickup, choose a Power card. At the start of each combat, this card will be in your hand.
    public static class BottledTornado extends _BottledRelic {
        public BottledTornado(Card card) {
            super(card);
        }
    }

    // No need to implement Darkstone Periapt
    // No need to implement Eternal Feather
    // No need to implement Frozen Egg

    // Gremlin Horn (Uncommon)
    //   Effect: Whenever an enemy dies, gain 1 Energy and draw 1 card.
    public static class GremlinHorn extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addOnEnemyDeathHandler("GremlinHorn", new GameEventEnemyHandler() {
                @Override public void handle(GameState state, EnemyReadOnly enemy, EnemyDeathCause cause) {
                    if (isRelicEnabledInScenario(state)) {
                        state.gainEnergy(1);
                        state.draw(1);
                    }
                }
            });
        }
    }

    // Horn Cleat (Uncommon)
    //   Effect: At the start of your 2nd turn, gain 14 Block.
    public static class HornCleat extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addNNInputHandler("HornCleat", new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.turnNum <= 2 ? state.turnNum / 2.0f : -0.5f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addStartOfTurnHandler("HornCleat", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.turnNum == 2 && isRelicEnabledInScenario(state)) {
                        state.playerGainBlockNotFromCardPlay(14);
                    }
                }
            });
        }
    }

    // Ink Bottle (Uncommon)
    //   Effect: Whenever you play 10 cards, draw 1 card.
    public static class InkBottle extends Relic {
        int n;
        int healthReward;

        public InkBottle() {
            this(0, 0);
        }

        public InkBottle(int n, int healthReward) {
            this.n = n;
            this.healthReward = healthReward;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("InkBottle", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    var counter = state.getCounterForRead();
                    input[idx] = (counter[counterIdx] + 1) / 10.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            }, true);
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    state.getCounterForWrite()[counterIdx] = n;
                }
            });
            state.properties.addOnCardPlayedHandler(new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    var counter = state.getCounterForWrite();
                    counter[counterIdx]++;
                    if (counter[counterIdx] == 10) {
                        state.draw(1);
                        counter[counterIdx] = 0;
                    }
                }
            });
            if (healthReward > 0) {
                state.properties.addExtraTrainingTarget("InkBottle", this, new TrainingTarget() {
                    @Override public void fillVArray(GameState state, VArray v, int isTerminal) {
                        if (isTerminal > 0) {
                            v.setVExtra(vExtraIdx, state.getCounterForRead()[counterIdx] / 9.0);
                        } else if (isTerminal == 0) {
                            v.setVExtra(vExtraIdx, state.getVExtra(vExtraIdx));
                        }
                    }

                    @Override public void updateQValues(GameState state, VArray v) {
                        v.add(GameState.V_HEALTH_IDX, healthReward * v.getVExtra(vExtraIdx) / state.getPlayerForRead().getMaxHealth());
                    }
                });
            }
        }

        @Override public CounterStat getCounterStat() {
            return new CounterStat(counterIdx, "Ink Bottle");
        }

        @Override public void setCounterIdx(GameProperties properties, int counterIdx) {
            super.setCounterIdx(properties, counterIdx);
            properties.inkBottleCounterIdx = counterIdx;
        }
    }

    // Kunai (Uncommon)
    //   Effect: Every time you play 3 Attacks in a single turn, gain 1 Dexterity
    public static class Kunai extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            entityProperty.changePlayerDexterity = true;
            state.properties.registerCounter("Kunai", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    var counter = state.getCounterForRead();
                    input[idx] = (counter[counterIdx] + 1) / 3.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardPlayedHandler(new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    if (state.properties.cardDict[cardIdx].cardType == Card.ATTACK) {
                        var counter = state.getCounterForWrite();
                        counter[counterIdx]++;
                        if (counter[counterIdx] == 3) {
                            counter[counterIdx] = 0;
                            state.getPlayerForWrite().gainDexterity(1);
                        }
                    }
                }
            });
            state.properties.addPreEndOfTurnHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.getCounterForWrite()[counterIdx] = 0;
                    }
                }
            });
        }
    }

    // Letter Opener (Uncommon)
    //   Effect: Every time you play 3 Skills in a single turn, deal 5 damage to ALL enemies.
    public static class LetterOpener extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("LetterOpener", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    var counter = state.getCounterForRead();
                    input[idx] = (counter[counterIdx] + 1) / 3.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardPlayedHandler(new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    if (state.properties.cardDict[cardIdx].cardType == Card.SKILL) {
                        var counter = state.getCounterForWrite();
                        counter[counterIdx]++;
                        if (counter[counterIdx] == 3) {
                            counter[counterIdx] = 0;
                            for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                                state.playerDoNonAttackDamageToEnemy(enemy, 5, true);
                            }
                        }
                    }
                }
            });
            state.properties.addPreEndOfTurnHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.getCounterForWrite()[counterIdx] = 0;
                    }
                }
            });
        }
    }

    // No need to implement Matryoshka

    // Meat on the Bone (Uncommon)
    //   Effect: If your HP is at or below 50% at the end of combat, heal 12 HP.
    public static class MeatOnTheBone extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.meatOnTheBone = this;
            state.properties.addEndOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state) && state.getPlayerForRead().getHealth() <= state.getPlayerForRead().getInBattleMaxHealth() / 2) {
                        state.healPlayer(12);
                    }
                }
            });
        }
    }

    // Mercury Hourglass (Uncommon)
    //   Effect: At the start of your turn, deal 3 damage to ALL enemies.
    public static class MercuryHourglass extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfTurnHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                            state.playerDoNonAttackDamageToEnemy(enemy, 3, true);
                        }
                    }
                }
            });
        }
    }

    // No need to implement Molten Egg

    // Mummified Hand (Uncommon)
    //   Effect: Whenever you play a Power card, a random card in your hand costs 0 that turn.
    public static class MummifiedHand extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addOnCardPlayedHandler(new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    if (state.properties.cardDict[cardIdx].cardType == Card.POWER) {
                        int handIdx = GameStateUtils.getRandomCardInHand(state, (card, idx) -> !card.isXCost && card.energyCost > 0);
                        if (handIdx < 0) {
                            return;
                        }
                        int idx = state.getHandArrForRead()[handIdx];
                        state.removeCardFromHandByPosition(handIdx);
                        state.addCardToHand(state.properties.tmp0CostCardTransformIdxes[idx]);
                    }
                }
            });
        }

        @Override public List<Card> getPossibleTransformTmpCostCards(GameProperties properties, List<Card> cards) {
            if (cards.stream().allMatch((c) -> c.cardType != Card.POWER)) {
                return List.of();
            }
            return cards.stream().filter((x) -> !x.isXCost && x.energyCost > 0).map((x) -> x.getTemporaryCostIfPossible(0)).toList();
        }
    }

    // Ornamental Fan (Uncommon)
    //   Effect: Every time you play 3 Attacks in a single turn, gain 4 Block.
    public static class OrnamentalFan extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("OrnamentalFan", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    var counter = state.getCounterForRead();
                    input[idx] = (counter[counterIdx] + 1) / 3.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardPlayedHandler(new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    if (state.properties.cardDict[cardIdx].cardType == Card.ATTACK) {
                        var counter = state.getCounterForWrite();
                        counter[counterIdx]++;
                        if (counter[counterIdx] == 3) {
                            counter[counterIdx] = 0;
                            state.playerGainBlockNotFromCardPlay(4);
                        }
                    }
                }
            });
            state.properties.addPreEndOfTurnHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.getCounterForWrite()[counterIdx] = 0;
                    }
                }
            });
        }
    }

    // Pantograph (Uncommon)
    //   Effect: At the start of Boss combats, heal 25 HP.
    public static class Pantograph extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler("Pantograph", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        for (EnemyReadOnly enemy : state.getEnemiesForRead()) {
                            if (enemy.properties.isBoss) {
                                state.healPlayer(25);
                                break;
                            }
                        }
                    }
                }
            });
        }
    }

    // No need to implement Pear
    // No need to implement Question Card

    // Shuriken (Uncommon)
    //   Effect: Every time you play 3 Attacks in a single turn, gain 1 Strength.
    public static class Shuriken extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            entityProperty.changePlayerStrength = true;
            state.properties.registerCounter("Shuriken", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    var counter = state.getCounterForRead();
                    input[idx] = (counter[counterIdx] + 1) / 3.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardPlayedHandler("Shuriken", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    if (state.properties.cardDict[cardIdx].cardType == Card.ATTACK) {
                        var counter = state.getCounterForWrite();
                        counter[counterIdx]++;
                        if (counter[counterIdx] == 3) {
                            counter[counterIdx] = 0;
                            state.addGameActionToEndOfDeque(new GameEnvironmentAction() {
                                @Override public void doAction(GameState state) {
                                    state.playerGainStrength(1);
                                }
                            });
                        }
                    }
                }
            });
            state.properties.addPreEndOfTurnHandler("Shuriken", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.getCounterForWrite()[counterIdx] = 0;
                    }
                }
            });
        }
    }

    // No need to implement Singing Bowl

    // Strike Dummy (Uncommon)
    //   Effect: Cards containing "Strike" deal 3 additional damage.
    public static class StrikeDummy extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.strikeDummy = this;
        }
    }

    // Sundial (Uncommon)
    //   Effect: Every 3 times you shuffle your draw pile, gain 2 Energy.
    public static class Sundial extends Relic {
        private final int n;
        private final int healthReward;

        public Sundial(int n, int healthReward) {
            this.n = n;
            this.healthReward = healthReward;
        }

        public Sundial(int n) {
            this(n, 0);
        }

        public Sundial() {
            this(0, 0);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Sundial", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    var counter = state.getCounterForRead();
                    input[idx] = (counter[counterIdx] + 1) / 3.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
                @Override public void onRegister(int counterIdx) {
                    state.properties.sundialCounterIdx = counterIdx;
                }
            });
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.getCounterForWrite()[counterIdx] = n;
                    }
                }
            });
            state.properties.addOnShuffleHandler("Sundial", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.getCounterForWrite()[counterIdx] += 1;
                        if (state.getCounterForRead()[counterIdx] == 3) {
                            state.getCounterForWrite()[counterIdx] = 0;
                            state.gainEnergy(2);
                        }
                    }
                }
            });

            if (healthReward > 0) {
                state.properties.addExtraTrainingTarget("Sundial", this, new TrainingTarget() {
                    @Override public void fillVArray(GameState state, VArray v, int isTerminal) {
                        if (isTerminal > 0) {
                            v.setVExtra(vExtraIdx, state.getCounterForRead()[counterIdx] / 2.0);
                        } else if (isTerminal == 0) {
                            v.setVExtra(vExtraIdx, state.getVExtra(vExtraIdx));
                        }
                    }

                    @Override public void updateQValues(GameState state, VArray v) {
                        v.add(GameState.V_HEALTH_IDX, healthReward * v.getVExtra(vExtraIdx) / 2.0 / state.getPlayerForRead().getMaxHealth());
                    }
                });
            }
        }

        @Override public CounterStat getCounterStat() {
            return new CounterStat(counterIdx, "Sundial");
        }
    }

    // No need to implement The Courier
    // No need to implement Toxic Egg
    // No need to implement White Beast Statue

    // **********************************************************************************************************************************************
    // ************************************************************** Rare Relics *******************************************************************
    // **********************************************************************************************************************************************

    // Bird-Faced Urn (Rare)
    //   Effect: Whenever you play a Power card, heal 2 HP.
    public static class BirdFacedUrn extends Relic {
        public BirdFacedUrn() {
            healPlayer = true;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.birdFacedUrn = this;
            state.properties.addOnCardPlayedHandler(new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    if (state.properties.cardDict[cardIdx].cardType == Card.POWER) {
                        state.healPlayer(2);
                    }
                }
            });
        }
    }

    // Calipers (Rare)
    //   Effect: At the start of your turn, lose 15 Block rather than all of your Block.
    public static class Calipers extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.calipers = this;
        }
    }

    // Oddly Smooth Stone (Common)
    //   Effect: At the start of each combat, gain 1 Dexterity.
    public static class OddlySmoothStone extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfTurnHandler("OddlySmoothStone", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.turnNum == 1 && isRelicEnabledInScenario(state)) {
                        state.getPlayerForWrite().gainDexterity(1);
                    }
                }
            });
        }
    }

    // Captain's Wheel (Rare)
    //   Effect: At the start of your 3rd turn, gain 18 Block.
    public static class CaptainsWheel extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addNNInputHandler("CaptainsWheel", new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.turnNum <= 3 ? state.turnNum / 3.0f : -0.5f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addStartOfTurnHandler("CaptainsWheel", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.turnNum == 3 && isRelicEnabledInScenario(state)) {
                        state.playerGainBlockNotFromCardPlay(18);
                    }
                }
            });
        }
    }

    // Dead Branch (Rare)
    //   Effect: Whenever you Exhaust a card, add a random card to your hand.
    public static class DeadBranch extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.deadBranch = this;
            state.properties.addOnExhaustHandler("DeadBranch", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.addGameActionToEndOfDeque(new GameEnvironmentAction() {
                        @Override public void doAction(GameState state) {
                            if (!isRelicEnabledInScenario(state)) {
                                return;
                            }
                            state.setIsStochastic();
                            var idx = state.getSearchRandomGen().nextInt(generatedCardIdxes.length, RandomGenCtx.RandomCardGen, new Tuple<>(state, generatedCardIdxes));
                            idx = state.addCardToHand(state.createCard(generatedCardIdxes[idx]));
                            if (state.getStateDesc().length() > 0) state.stateDesc.append(", ");
                            state.getStateDesc().append("Dead Branch -> ").append(state.properties.cardDict[idx].cardName);
                        }
                    });
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return CardManager.getCharacterCards(properties.character, false);
        }
    }

    // Du-Vu Doll (Rare)
    //   Effect: For each Curse in your deck, start each combat with 1 Strength.
    public static class DuVuDoll extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        for (int i : state.getDeckArrForRead()) {
                            if (state.properties.cardDict[i].cardType == Card.CURSE) {
                                state.playerGainStrength(1);
                            }
                        }
                    }
                }
            });
        }
    }

    // Fossilized Helix (Rare)
    //   Effect: Prevent the first time you would lose HP in combat.
    public static class FossilizedHelix extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerBufferCounter(state, this);
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    state.getCounterForWrite()[state.properties.bufferCounterIdx]++;
                }
            });
        }
    }

    // Gambling Chip (Rare)
    //   Effect: At the start of each combat, discard any number of cards, then draw that many cards.
    public static class GamblingChip extends Relic {
        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            return List.of(new CardOther.GamblingChips());
        }
    }

    // Ginger (Rare)
    //   Effect: You can no longer become Weakened.
    public static class Ginger extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.ginger = this;
        }
    }

    // Girya (Rare)
    //   Effect: You can now gain Strength at Rest Sites (up to 3 times).
    public static class Girya extends Relic {
        private final int strength;

        public Girya() {
            this(0);
        }

        public Girya(int strength) {
            this.strength = strength;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.playerGainStrength(strength);
        }
    }

    // Ice Cream (Rare)
    //   Effect: Energy is now conserved between turns.
    public static class IceCream extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.iceCream = this;
        }
    }

    // Incense Burner (Rare)
    //   Effect: Every 6 turns, gain 1 Intangible.
    public static class IncenseBurner extends Relic {
        public static int DEFAULT_REWARD = 0;
        public static int NEXT_FIGHT_IS_SPEAR_AND_SHIELD_REWARD = 0;
        public static int NO_REWARD = 1;

        int n;
        int rewardType = DEFAULT_REWARD;

        public IncenseBurner() {
            this(0);
        }

        public IncenseBurner(int n) {
            this.n = n;
        }

        public IncenseBurner(int n, int rewardType) {
            this.n = n;
            this.rewardType = rewardType;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("IncenseBurner", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    var counter = state.getCounterForRead();
                    input[counter[counterIdx]] = 1;
                    return idx + 6;
                }
                @Override public int getInputLenDelta() {
                    return 6;
                }
            }, true);
            state.properties.registerIntangibleCounter();
            state.properties.addStartOfTurnHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    state.getCounterForWrite()[counterIdx]++;
                    if (state.getCounterForWrite()[counterIdx] == 6) {
                        state.getCounterForWrite()[counterIdx] = 0;
                        state.getCounterForWrite()[state.properties.intangibleCounterIdx]++;
                    }
                }
            });
            if (state.properties.enemiesEncounters.size() == 1 && state.properties.enemiesEncounters.get(0).encounterEnum == PredefinedEncounter.CORRUPT_HEART) {
                rewardType = NO_REWARD;
            }
            state.properties.incenseBurnerRewardType = rewardType;
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state) && (!state.properties.isHeartGauntlet || !state.isEncounter(PredefinedEncounter.CORRUPT_HEART))) {
                        state.getCounterForWrite()[counterIdx] = n;
                    }
                }
            });
            if (rewardType != NO_REWARD) {
                state.properties.addExtraTrainingTarget("IncenseBurner", this, new TrainingTarget() {
                    @Override public void fillVArray(GameState state, VArray v, int isTerminal) {
                        if (isTerminal != 0) {
                            for (int i = 0; i < 6; i++) {
                                v.setVExtra(vExtraIdx + i, 0);
                            }
                            v.setVExtra(vExtraIdx + state.getCounterForRead()[counterIdx], 1);
                        } else if (isTerminal == 0) {
                            for (int i = 0; i < 6; i++) {
                                v.setVExtra(vExtraIdx + i, state.getVExtra(vExtraIdx + i));
                            }
                        }
                    }

                    @Override public void updateQValues(GameState state, VArray v) {
                        if (state.isEncounter(PredefinedEncounter.CORRUPT_HEART)) {
                            // final fight, no reward
                        } else if (state.isEncounter(PredefinedEncounter.SPEAR_AND_SHIELD)) {
                            // next fight is heart: reward ending on 4 or 5
                            v.add(GameState.V_HEALTH_IDX, 0.05 * v.getVExtra(vExtraIdx));
                            v.add(GameState.V_HEALTH_IDX, 0.05 * v.getVExtra(vExtraIdx + 1));
                            v.add(GameState.V_HEALTH_IDX, 0.01 * v.getVExtra(vExtraIdx + 2));
                            v.add(GameState.V_HEALTH_IDX, 0.2 * v.getVExtra(vExtraIdx + 3));
                            v.add(GameState.V_HEALTH_IDX, 0.3 * v.getVExtra(vExtraIdx + 4));
                            v.add(GameState.V_HEALTH_IDX, 0.01 * v.getVExtra(vExtraIdx + 5));
                        } else if (rewardType == NEXT_FIGHT_IS_SPEAR_AND_SHIELD_REWARD) {
                            // next fight is spear and shield: end at 4 with minor reward for 3
                            v.add(GameState.V_HEALTH_IDX, 0.02 * v.getVExtra(vExtraIdx));
                            v.add(GameState.V_HEALTH_IDX, 0.02 * v.getVExtra(vExtraIdx + 1));
                            v.add(GameState.V_HEALTH_IDX, 0.01 * v.getVExtra(vExtraIdx + 2));
                            v.add(GameState.V_HEALTH_IDX, 0.2 * v.getVExtra(vExtraIdx + 3));
                            v.add(GameState.V_HEALTH_IDX, v.getVExtra(vExtraIdx + 4));
                            v.add(GameState.V_HEALTH_IDX, 0.01 * v.getVExtra(vExtraIdx + 5));
                        } else {
                            // higher is better
                            v.add(GameState.V_HEALTH_IDX, 0.05 / 6.0 * v.getVExtra(vExtraIdx));
                            v.add(GameState.V_HEALTH_IDX, 0.05 / 6.0 * v.getVExtra(vExtraIdx + 1));
                            v.add(GameState.V_HEALTH_IDX, 0.1 / 6.0 * v.getVExtra(vExtraIdx + 2));
                            v.add(GameState.V_HEALTH_IDX, 0.2 / 6.0 * v.getVExtra(vExtraIdx + 3));
                            v.add(GameState.V_HEALTH_IDX, 0.3 / 6.0 * v.getVExtra(vExtraIdx + 4));
                            v.add(GameState.V_HEALTH_IDX, 0.3 / 6.0 * v.getVExtra(vExtraIdx + 5));
                        }
                    }

                    @Override public int getNumberOfTargets() {
                        return 6;
                    }
                });
            }
        }

        @Override public void setCounterIdx(GameProperties properties, int counterIdx) {
            super.setCounterIdx(properties, counterIdx);
            properties.incenseBurnerCounterIdx = counterIdx;
        }

        @Override public CounterStat getCounterStat() {
            return new CounterStat(counterIdx, 6, "Incense Burner");
        }
    }

    // Lizard Tail (Rare)
    //   Effect: When you would die, heal to 50% of your Max HP instead (works once).
    public static class LizardTail extends Relic {
    }

    // No need to implement Mango
    // No need to implement Old Coin
    // No need to implement Peace Pipe

    // Pocketwatch (Rare)
    //   Effect: Whenever you play 3 or less cards during your turn, draw 3 additional cards at the start of your next turn.
    public static class Pocketwatch extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Pocketwatch", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    var counter = state.getCounterForRead();
                    input[idx] = counter[counterIdx] / 10.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });

            state.properties.addOnCardPlayedHandler("Pocketwatch", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (isRelicEnabledInScenario(state)) {
                        state.getCounterForWrite()[counterIdx]++;
                    }
                }
            });

            state.properties.addStartOfTurnHandler("Pocketwatch", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        // Check if previous turn had 3 or fewer cards played
                        if (state.getCounterForRead()[counterIdx] <= 3 && state.getCounterForRead()[counterIdx] > 0) {
                            state.draw(3);
                        }
                        // Reset counter for this turn only if it's not zero
                        if (state.getCounterForRead()[counterIdx] != 0) {
                            state.getCounterForWrite()[counterIdx] = 0;
                        }
                    }
                }
            });
        }
    }

    // No need to implement Prayer Wheel
    // No need to implement Shovel

    // Stone Calendar (Rare)
    //   Effect: At the end of turn 7, deal 52 damage to ALL enemies.
    public static class StoneCalendar extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addNNInputHandler("StoneCalendar", new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.turnNum <= 7 ? state.turnNum / 7.0f : -0.5f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addPreEndOfTurnHandler("StoneCalendar", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.turnNum == 7 && isRelicEnabledInScenario(state)) {
                        for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                            state.playerDoNonAttackDamageToEnemy(enemy, 52, true);
                        }
                    }
                }
            });
        }
    }

    // Thread and Needle (Rare)
    //   Effect: At the start of each combat, gain 4 Plated Armor.
    public static class ThreadAndNeedle extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerPlatedArmorCounter();
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.getCounterForWrite()[state.properties.platedArmorCounterIdx] += 4;
                    }
                }
            });
        }
    }

    // Torii (Rare)
    //   Effect: Whenever you would receive 5 or less unblocked Attack damage, reduce it to 1.
    public static class Torii extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.torii = this;
        }
    }

    // Tungsten Rod (Rare)
    //   Effect: Whenever you would lose HP, lose 1 less.
    public static class TungstenRod extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.tungstenRod = this;
        }
    }

    // Turnip (Rare)
    //   Effect: You can no longer become Frail.
    public static class Turnip extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.turnip = this;
        }
    }

    // Unceasing Top (Rare)
    //   Effect: Whenever you have no cards in hand during your turn, draw a card.
    public static class UnceasingTop extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.unceasingTop = this;
        }
    }

    // **********************************************************************************************************************************************
    // ************************************************************** Shop Relics *******************************************************************
    // **********************************************************************************************************************************************

    // No need to implement Wing Boots
    // No need to implement Cauldron

    // Chemical X (Shop)
    //   Effect: The effects of your cost X cards are increased by 2.
    public static class ChemicalX extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.chemicalX = this;
        }
    }

    // Clockwork Souvenir (Shop)
    //   Effect: Start each combat with 1 Artifact.
    public static class ClockworkSouvenir extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler("ClockworkSouvenir", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.getPlayerForWrite().gainArtifact(1);
                    }
                }
            });
        }
    }

    // No need to implement Dolly's Mirror

    // Frozen Eye (Shop)
    //   Effect: When viewing your Draw Pile, the cards are now shown in order.
    public static class FrozenEye extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.frozenEye = this;
//            state.properties.needDeckOrderMemory = true;
        }
    }

    // Hand Drill (Shop)
    //   Effect: Whenever you break an enemy's Block, apply 2 Vulnerable.
    public static class HandDrill extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.handDrill = this;
        }
    }

    // No need to implement Lee's Waffle

    // Medical Kit (Shop)
    //   Effect: Unplayable Status cards can now be played. Whenever you play a Status card, Exhaust it.
    public static class MedicalKit extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.medicalKit = this;
        }
    }

    // No need to implement Membership Card

    // Orange Pellets (Shop)
    //   Effect: Whenever you play a Power, Attack, and Skill in the same turn, remove all of your debuffs.
    public static class OrangePellets extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("OrangePellets", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    var counter = state.getCounterForRead();
                    input[idx] = (counter[counterIdx] & 1) != 0 ? 0.1f : 0.0f;
                    input[idx + 1] = (counter[counterIdx] & (1 << 1)) != 0 ? 0.1f : 0.0f;
                    input[idx + 2] = (counter[counterIdx] & (1 << 2)) != 0 ? 0.1f : 0.0f;
                    return idx + 3;
                }
                @Override public int getInputLenDelta() {
                    return 3;
                }
            });
            state.properties.addOnCardPlayedHandler("OrangePellets", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    if (state.getCounterForRead()[counterIdx] == 0b111) {
                        return;
                    }
                    if (state.properties.cardDict[cardIdx].cardType == Card.ATTACK) {
                        state.getCounterForWrite()[counterIdx] |= 1;
                    } else if (state.properties.cardDict[cardIdx].cardType == Card.SKILL) {
                        state.getCounterForWrite()[counterIdx] |= 1 << 1;
                    } else if (state.properties.cardDict[cardIdx].cardType == Card.POWER) {
                        state.getCounterForWrite()[counterIdx] |= 1 << 2;
                    }
                    if (state.getCounterForRead()[counterIdx] == 0b111) {
                        state.getPlayerForWrite().removeAllDebuffs(state);
                    }
                }
            });
            state.properties.addEndOfTurnHandler("OrangePellets", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state) && state.getCounterForRead()[counterIdx] > 0) {
                        state.getCounterForWrite()[counterIdx] = 0;
                    }
                }
            });
        }
    }

    // No need to implement Orrery
    // No need to implement Prismatic Shard

    // Sling of Courage (Shop)
    //   Effect: Start each Elite combat with 2 Strength.
    public static class SlingOfCourage extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfTurnHandler("SlingOfCourage", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.turnNum == 1 && isRelicEnabledInScenario(state)) {
                        if (isEliteFight(state)) {
                            state.playerGainStrength(2);
                        }
                    }
                }
            });
        }
    }

    // Strange Spoon (Shop)
    //   Effect: Cards which Exhaust when played will instead discard 50% of the time.
    public static class StrangeSpoon extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.strangeSpoon = this;
        }
    }

    // The Abacus (Shop)
    //   Effect: Whenever you shuffle your draw pile, gain 6 Block.
    public static class TheAbacus extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addOnShuffleHandler("TheAbacus", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.playerGainBlockNotFromCardPlay(6);
                    }
                }
            });
        }
    }

    // Toolbox (Shop)
    //   Effect: At the start of each combat, choose 1 of 3 random Colorless cards and add the chosen card into your hand.
    public static class Toolbox extends Relic {
        private List<Card> filter;

        public Toolbox() {}

        public Toolbox(Card card1, Card card2, Card card3) {
            filter = List.of(card1, card2, card3);
        }

        public static void changeToSelectionCtx(GameState state) {
            state.setSelect1OutOf3Idxes(state.properties.toolbox.generatedCardIdxes);
            state.setActionCtx(GameActionCtx.SELECT_CARD_1_OUT_OF_MANY, null, null);
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            return getPossibleSelect1OutOf3Cards(gameProperties);
        }

        @Override public List<Card> getPossibleSelect1OutOf3Cards(GameProperties gameProperties) {
            return filter != null ? filter : CardManager.getColorlessCards(false);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.toolbox = this;
        }
    }

    // **********************************************************************************************************************************************
    // ************************************************************** Boss Relics *******************************************************************
    // **********************************************************************************************************************************************
    // Astrolabe (Boss)
    //   Effect: Upon pickup, Transform 3 cards, then Upgrade them.
    public static class Astrolabe extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.astrolabeCardsIdxes = generatedCardIdxes;
            state.properties.addStartOfBattleHandler("Astrolabe", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    if (state.properties.makingRealMove) {
                        state.properties.astrolabeCardsTransformed = new int[3];
                    }
                    state.setIsStochastic();
                    if (state.getStateDesc().length() > 0) state.stateDesc.append(", ");
                    state.getStateDesc().append("Astrolabe -> ");
                    for (int i = 0; i < 3; i++) {
                        var idx = state.getSearchRandomGen().nextInt(generatedCardIdxes.length, RandomGenCtx.RandomCardGen, new Tuple<>(state, generatedCardIdxes));
                        state.addCardToDeckNonRandom(generatedCardIdxes[idx]);
                        if (i > 0) state.stateDesc.append(" + ");
                        state.getStateDesc().append(state.properties.cardDict[generatedCardIdxes[idx]].cardName);
                        if (state.properties.makingRealMove) {
                            state.properties.astrolabeCardsTransformed[i] = idx;
                        }
                    }
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return CardManager.getCharacterCards(properties.character, true).stream()
                    .map(Card::getUpgrade)
                    .filter(Objects::nonNull)
                    .toList();
        }
    }

    // No need to implement Black Star

    // Busted Crown (Boss)
    //   Effect: Gain 1 Energy at the start of your turn. Future card rewards have 2 less cards to choose from.
    public static class BustedCrown extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.energyRefill += 1;
                    }
                }
            });
        }
    }

    // No need to implement Calling Bell

    // Coffee Dripper (Boss)
    //   Effect: Gain 1 Energy at the start of your turn. You can no longer Rest at Rest Sites.
    public static class CoffeeDripper extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.energyRefill += 1;
                    }
                }
            });
        }
    }

    // Cursed Key (Boss)
    //   Effect: Gain 1 Energy at the start of your turn. Whenever you open a non-Boss chest, obtain a Curse.
    public static class CursedKey extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.energyRefill += 1;
                    }
                }
            });
        }
    }

    // Ectoplasm (Boss)
    //   Effect: Gain 1 Energy at the start of your turn. You can no longer gain Gold.
    public static class Ectoplasm extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.energyRefill += 1;
                    }
                }
            });
        }
    }

    // No need to implement Empty Cage

    // Fusion Hammer (Boss)
    //   Effect: Gain 1 Energy at the start of your turn. You can no longer Smith at Rest Sites.
    public static class FusionHammer extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.energyRefill += 1;
                    }
                }
            });
        }
    }

    // Pandora's Box (Boss)
    //   Effect: Upon pickup, Transform all Strike and Defend cards.
    public static class PandorasBox extends Relic {
        private final int n;
        private boolean upgradeSkill = false;
        private boolean upgradeAttack = false;
        private boolean upgradePower = false;

        public PandorasBox(int n) {
            this.n = n;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.pandorasBoxCardsIdxes = generatedCardIdxes;
            state.properties.addStartOfBattleHandler("PandorasBox" + n, new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    if (state.properties.makingRealMove) {
                        state.properties.pandorasBoxCardsTransformed = new int[n];
                    }
                    state.setIsStochastic();
                    if (!state.getStateDesc().isEmpty())
                        state.stateDesc.append(", ");
                    state.getStateDesc().append("Pandora's Box -> ");
                    for (int i = 0; i < n; i++) {
                        var idx = state.getSearchRandomGen().nextInt(generatedCardIdxes.length, RandomGenCtx.RandomCardGen, new Tuple<>(state, generatedCardIdxes));
                        state.addCardToDeckNonRandom(generatedCardIdxes[idx]);
                        if (i > 0)
                            state.stateDesc.append(" + ");
                        state.getStateDesc().append(state.properties.cardDict[generatedCardIdxes[idx]].cardName);
                        if (state.properties.makingRealMove) {
                            state.properties.pandorasBoxCardsTransformed[i] = idx;
                        }
                    }
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            List<Card> generatedCards = CardManager.getCharacterCards(properties.character, true);
            if (upgradeSkill) {
                for (int i = 0; i < generatedCards.size(); i++) {
                    if (generatedCards.get(i).cardType == Card.SKILL) {
                        generatedCards.set(i, generatedCards.get(i).getUpgrade(properties));
                    }
                }
            }
            return generatedCards;
        }
    }

    // Philosopher's Stone (Boss)
    //   Effect: Gain 1 Energy at the start of your turn. ALL enemies start combat with 1 Strength.
    public static class PhilosophersStone extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.energyRefill += 1;
                        var enemies = state.getEnemiesForWrite();
                        for (int i = 0; i < enemies.size(); i++) {
                            enemies.getForWrite(i).gainStrength(1);
                        }
                    }
                }
            });
        }
    }

    // Runic Dome (Boss)
    //   Effect: Gain 1 Energy at the start of your turn. You can no longer see enemy intents.
    public static class RunicDome extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.energyRefill += 1;
                    }
                }
            });
            state.properties.runicDome = this;
        }
    }

    // Runic Pyramid (Boss)
    //   Effect: At the end of your turn, you no longer discard your hand.
    public static class RunicPyramid extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.runicPyramid = this;
        }
    }

    // Sacred Bark (Boss)
    //   Effect: Double the effectiveness of potions.
    public static class SacredBark extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.sacredBark = this;
        }
    }

    // Slaver's Collar (Boss)
    //   Effect: During Boss and Elite combats, gain 1 Energy at the start of your turn.
    public static class SlaversCollar extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        if (isEliteFight(state) || isBossFight(state)) {
                            state.energyRefill += 1;
                        }
                    }
                }
            });
        }
    }

    // Snecko Eye (Boss)
    //   Effect: At the start of your turn, draw 2 additional cards. Start each combat Confused.
    public static class SneckoEye extends Relic {
        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return GameProperties.generateSneckoCards(cards);
        }

        public void gamePropertiesSetup(GameState state) {
            state.properties.setupSneckoIndexes();
            state.properties.registerSneckoDebuffCounter();
            state.properties.sneckoEye = this;
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.getPlayerForWrite().applyDebuff(state, DebuffType.SNECKO, 1);
                    }
                }
            });
        }
    }

    // Sozu (Boss)
    //   Effect: Gain 1 Energy at the start of your turn. You can no longer obtain potions.
    public static class Sozu extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.energyRefill += 1;
                    }
                }
            });
        }
    }

    // No need to implement Tiny House
    // Velvet Choker (Boss)
    //   Effect: Gain 1 Energy at the start of your turn. You cannot play more than 6 cards per turn.
    public static class VelvetChoker extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.energyRefill += 1;
                    }
                }
            });
            state.properties.registerCounter("VelvetChoker", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx + state.getCounterForRead()[counterIdx]] = 0.5f;
                    return idx + 7;
                }

                @Override public int getInputLenDelta() {
                    return 7;
                }
            });
            state.properties.addOnCardPlayedHandler(new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (state.getCounterForRead()[counterIdx] < 6 && isRelicEnabledInScenario(state)) {
                        state.getCounterForWrite()[counterIdx]++;
                    }
                }
            });
            state.properties.addStartOfTurnHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.getCounterForWrite()[counterIdx] = 0;
                }
            });
        }

        @Override public void setCounterIdx(GameProperties properties, int counterIdx) {
            super.setCounterIdx(properties, counterIdx);
            properties.velvetChokerCounterIdx = counterIdx;
        }
    }

    // **********************************************************************************************************************************************
    // ************************************************************** Event Relics ******************************************************************
    // **********************************************************************************************************************************************

    // Bloody Idol (Event)
    //   Effect: Whenever you gain Gold, heal 5 HP.
    public static class BloodyIdol extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.bloodyIdol = this;
            state.properties.addEndOfBattleHandler("BloodyIdol", new GameEventHandler(1) {
                @Override public void handle(GameState state) {
                    state.healPlayer(5);
                }
            });
        }
    }

    // No need to implement Cultist Headpiece

    // Enchiridion (Event)
    //   Effect: At the start of each combat, add a random Power card into your hand. It costs 0 for that turn.
    public static class Enchiridion extends Relic {
        private Card filter;

        public Enchiridion() {}

        public Enchiridion(Card filter) {
            this.filter = filter;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    var cardIdx = generatedCardIdx;
                    if (generatedCardIdxes.length > 1) {
                        state.setIsStochastic();
                        cardIdx = generatedCardIdxes[state.getSearchRandomGen().nextInt(generatedCardIdxes.length, RandomGenCtx.RandomCardGen, new Tuple<>(state, generatedCardIdxes))];
                    }
                    state.addCardToHand(state.createCard(cardIdx));
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return filter == null ? CardManager.getCharacterCardsByTypeTmp0Cost(properties.character, Card.POWER, false) : List.of(filter.getTemporaryCostIfPossible(0));
        }
    }

    // No need to implement Face of Cleric
    // No need to implement Golden Idol

    // Gremlin Visage (Event)
    //   Effect: Start each combat with 1 Weak.
    public static class GremlinVisage extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.getPlayerForWrite().applyDebuff(state, DebuffType.WEAK, 1);
                }
            });
        }
    }

    // Mark of the Bloom (Event)
    //   Effect: You can no longer heal.
    public static class MarkOfTheBloom extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.markOfTheBloom = this;
        }
    }

    // Mutagenic Strength (Event)
    //   Effect: Start each combat with 3 Strength. At the end of your first turn, lose 3 Strength.
    public static class MutagenicStrength extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        var player = state.getPlayerForWrite();
                        state.playerGainStrength(3);
                        player.applyDebuff(state, DebuffType.LOSE_STRENGTH_EOT, 3);
                    }
                }
            });
        }
    }

    // No need to implement N'loth's Gift
    // No need to implement N'loth's Hungry Face
    // No need to implement N'loth's Mask
    // No need to implement Neow's Lament

    // Necronomicon (Event)
    //   Effect: The first Attack played each turn that costs 2 or more is played twice. Upon pickup, obtain a special Curse.
    public static class Necronomicon extends Relic {
        public Necronomicon() {
            entityProperty.addPossibleBuff(PlayerBuff.NECRONOMICON);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.addCardToDeckNonRandom(state.properties.findCardIndex(new CardOther.Necronomicurse()));
                    }
                }
            });
            state.properties.addStartOfTurnHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.addBuff(PlayerBuff.NECRONOMICON);
                    }
                }
            });
            state.properties.addOnCardPlayedHandler(new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (state.properties.cardDict[cardIdx].cardType != Card.ATTACK) {
                        return;
                    }
                    if (energyUsed >= 2 && state.hasBuff(PlayerBuff.NECRONOMICON)) {
                        state.removeBuff(PlayerBuff.NECRONOMICON);
                        state.addGameActionToEndOfDeque(curState -> {
                            var action = curState.properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][cardIdx];
                            curState.playCard(action, lastIdx, true, Relic.Necronomicon.class, false, false, energyUsed, starUsed, cloneParentLocation);
                        });

                    }
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardOther.Necronomicurse());
        }
    }

    // No need to implement Neows Blessing

    // Nilry's Codex (Event)
    //   Effect: At the end of each turn, you may shuffle 1 of 3 random cards to shuffle into your draw pile.
    public static class NilrysCodex extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.nilrysCodex = this;
            int helperIdx = state.properties.findCardIndex(new CardOther.NilroysCodexChoice());
            state.properties.nilroysCodexHelperCardIdx = helperIdx;
            state.properties.nilroysCodexIdxes = Arrays.stream(generatedCardIdxes).filter(idx -> idx != helperIdx).toArray();
        }

        public boolean openSelection(GameState state) {
            if (!isRelicEnabledInScenario(state)) {
                return false;
            }
            state.setSelect1OutOf3Idxes(state.properties.nilroysCodexIdxes);
            var action = state.properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][state.properties.nilroysCodexHelperCardIdx];
            state.setActionCtx(GameActionCtx.SELECT_CARD_1_OUT_OF_MANY, action, NilrysCodex.class);
            return true;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            var result = new ArrayList<>(getPossibleSelect1OutOf3Cards(properties));
            result.add(new CardOther.NilroysCodexChoice());
            return result;
        }

        @Override public List<Card> getPossibleSelect1OutOf3Cards(GameProperties gameProperties) {
            return CardManager.getCharacterCards(gameProperties.character, false);
        }
    }

    // Odd Mushroom (Event)
    //   Effect: When Vulnerable, take 25% more attack damage rather than 50%.
    public static class OddMushroom extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.oddMushroom = this;
        }
    }

    // Red Mask (Event)
    //   Effect: At the start of each combat, apply 1 Weak to ALL enemies.
    public static class RedMask extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            entityProperty.weakEnemy = true;
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                            enemy.applyDebuff(state, DebuffType.WEAK, 1);
                        }
                    }
                }
            });
        }
    }

    // No need to implement Spirit Poop
    // No need to implement Ssserpent Head

    // Warped Tongs (Event)
    //   Effect: At the start of your turn, Upgrade a random card in your hand for the rest of combat.
    public static class WarpedTongs extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfTurnHandler(new GameEventHandler(100) {
                @Override public void handle(GameState state) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    int handIdx = GameStateUtils.getRandomCardInHand(state, (card, idx) -> state.properties.upgradeIdxes[idx] >= 0);
                    if (handIdx < 0) {
                        return;
                    }
                    int cardIdx = state.getHandArrForRead()[handIdx];
                    state.getStateDesc().append(state.getStateDescStr().length() > 0 ? "; " : "").append("Warped Tongs: ").append(state.properties.cardDict[cardIdx].cardName);
                    state.getHandArrForWrite()[handIdx] = (short) state.properties.upgradeIdxes[cardIdx];
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return cards.stream().map(Card::getUpgrade).filter(Objects::nonNull).toList();
        }
    }

    // **********************************************************************************************************************************************
    // ******************************************************** Ironclad Specific Relics ************************************************************
    // **********************************************************************************************************************************************

    // Burning Blood (Starter)
    //   Effect: At the end of combat, heal 6 HP.
    public static class BurningBlood extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.burningBlood = this;
            state.properties.addEndOfBattleHandler("BurningBlood", new GameEventHandler(1) {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.healPlayer(6);
                    }
                }
            });
        }
    }

    // Red Skull (Common)
    //   Effect: While your HP is at or below 50%, you have 3 additional Strength.
    public static class RedSkull extends Relic {
        public RedSkull() {
            entityProperty.changePlayerStrength = true;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        if (state.getPlayerForRead().getHealth() <= state.getPlayerForRead().getInBattleMaxHealth() / 2) {
                            state.playerGainStrength(3);
                        }
                    }
                }
            });
            state.properties.addOnDamageHandler(new OnDamageHandler() {
                @Override public void handle(GameState state, Object source, boolean isAttack, int damageDealt) {
                    if (isRelicEnabledInScenario(state)) {
                        if (state.getPlayerForRead().getHealth() <= state.getPlayerForRead().getInBattleMaxHealth() / 2) {
                            if (state.getPlayerForRead().getHealth() + damageDealt > state.getPlayerForRead().getInBattleMaxHealth() / 2) {
                                state.playerGainStrength(3);
                            }
                        }
                    }
                }
            });
            state.properties.addOnHealHandler(new OnDamageHandler() {
                @Override public void handle(GameState state, Object source, boolean isAttack, int healed) {
                    if (isRelicEnabledInScenario(state)) {
                        if (state.getPlayerForRead().getHealth() > state.getPlayerForRead().getInBattleMaxHealth() / 2) {
                            if (state.getPlayerForRead().getHealth() - healed <= state.getPlayerForRead().getInBattleMaxHealth() / 2) {
                                state.getPlayerForWrite().applyDebuff(state, DebuffType.LOSE_STRENGTH, 3);
                            }
                        }
                    }
                }
            });
        }
    }

    // Paper Phrog (Uncommon)
    //   Effect: Enemies with Vulnerable take 75% more damage rather than 50%.
    public static class PaperPhrog extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.paperPhrog = this;
        }
    }

    // Self-Forming Clay (Uncommon)
    //   Effect: Whenever you lose HP, gain 3 Block next turn.
    public static class SelfFormingClay extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("SelfFormingClay", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    var counter = state.getCounterForRead();
                    input[idx] = counter[counterIdx] / 30.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnDamageHandler(new OnDamageHandler() {
                @Override public void handle(GameState state, Object source, boolean isAttack, int damageDealt) {
                    if (isRelicEnabledInScenario(state) && damageDealt > 0) {
                        state.getCounterForWrite()[counterIdx] += 3;
                    }
                }
            });
            state.properties.addStartOfTurnHandler("SelfFormingClay", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        if (state.getCounterForRead()[counterIdx] > 0) {
                            state.playerGainBlockNotFromCardPlay(state.getCounterForRead()[counterIdx]);
                            state.getCounterForWrite()[counterIdx] = 0;
                        }
                    }
                }
            });
        }
    }

    // Champion Belt (Rare)
    //   Effect: Whenever you apply Vulnerable, also apply 1 Weak.
    public static class ChampionBelt extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.championBelt = this;
        }
    }

    // Charon's Ashes (Rare)
    //   Effect: Whenever you Exhaust a card, deal 3 damage to ALL enemies.
    public static class CharonsAshes extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addOnExhaustHandler("CharonsAshes", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                            state.playerDoNonAttackDamageToEnemy(enemy, 3, true);
                        }
                    }
                }
            });
        }
    }

    // Magic Flower (Rare)
    //   Effect: Healing is 50% more effective during combat.
    public static class MagicFlower extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.magicFlower = this;
        }
    }

    // Brimstone (Shop)
    //   Effect: At the start of your turn, gain 2 Strength and ALL enemies gain 1 Strength.
    public static class Brimstone extends Relic {
        public Brimstone() {
            entityProperty.changePlayerStrength = true;
            entityProperty.affectEnemyStrength = true;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfTurnHandler("Brimstone", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.playerGainStrength(2);
                        for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                            enemy.gainStrength(1);
                        }
                    }
                }
            });
        }
    }

    // Black Blood (Boss)
    //   Effect: Replaces Burning Blood. At the end of combat, heal 12 HP.
    public static class BlackBlood extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.blackBlood = this;
            state.properties.addEndOfBattleHandler("BlackBlood", new GameEventHandler(1) {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.healPlayer(12);
                    }
                }
            });
        }
    }

    // Mark of Pain (Boss)
    //   Effect: Gain 1 Energy at the start of your turn. At the start of combat, shuffle 2 Wounds into your draw pile.
    public static class MarkOfPain extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfTurnHandler("MarkOfPain", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.energy += 1;
                    }
                }
            });
            state.properties.addStartOfBattleHandler("MarkOfPain", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.addCardToDeckNonRandom(generatedCardIdx);
                        state.addCardToDeckNonRandom(generatedCardIdx);
                    }
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardOther.Wound());
        }
    }
    // Runic Cube (Boss)
    //   Effect: Whenever you lose HP, draw 1 card.
    public static class RunicCube extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addOnDamageHandler(new OnDamageHandler() {
                @Override public void handle(GameState state, Object source, boolean isAttack, int damageDealt) {
                    if (isRelicEnabledInScenario(state) && damageDealt > 0) {
                        state.draw(1);
                    }
                }
            });
        }
    }

    // **********************************************************************************************************************************************
    // ********************************************************** Silent Specific Relics ************************************************************
    // **********************************************************************************************************************************************

    // Ring of the Snake (Starter)
    //   Effect: At the start of each combat, draw 2 additional cards.
    public static class RingOfTheSnake extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfTurnHandler("RingOfSnake", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.turnNum == 1 && isRelicEnabledInScenario(state)) {
                        state.draw(2);
                    }
                }
            });
        }
    }

    // Snecko Skull (Common)
    //   Effect: Whenever you apply Poison, apply an additional 1 Poison.
    public static class SneckoSkull extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.sneckoSkull = this;
        }
    }

    // Ninja Scroll (Uncommon)
    //   Effect: At the start each combat, add 3 Shivs into your hand.
    public static class NinjaScroll extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfTurnHandler("NinjaScroll", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.turnNum == 1 && isRelicEnabledInScenario(state)) {
                        state.addCardToHand(state.createCard(generatedCardIdx));
                        state.addCardToHand(state.createCard(generatedCardIdx));
                        state.addCardToHand(state.createCard(generatedCardIdx));
                    }
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardColorless.Shiv());
        }
    }

    // Paper Krane (Uncommon)
    //   Effect: Enemies with Weak deal 40% less damage rather than 25%.
    public static class PaperKrane extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.paperKrane = this;
        }
    }

    // The Specimen (Rare)
    //   Effect: Whenever an enemy dies, transfer any Poison it has to a random enemy.
    public static class TheSpecimen extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addOnEnemyDeathHandler("Specimen", new GameEventEnemyHandler() {
                @Override public void handle(GameState state, EnemyReadOnly deadEnemy, EnemyDeathCause cause) {
                    if (isRelicEnabledInScenario(state)) {
                        int poisonAmount = deadEnemy.getPoison();
                        if (poisonAmount > 0) {
                            int randomEnemyIdx = GameStateUtils.getRandomEnemyIdx(state, RandomGenCtx.RandomEnemyGeneral);
                            if (randomEnemyIdx >= 0) {
                                state.getEnemiesForWrite().getForWrite(randomEnemyIdx).applyDebuff(state, DebuffType.POISON, poisonAmount);
                            }
                        }
                    }
                }
            });
        }
    }

    // Tingsha (Rare)
    //   Effect: Whenever you discard a card during your turn, deal 3 damage to a random enemy.
    public static class Tingsha extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.tingsha = this;
        }
    }

    // Tough Bandages (Rare)
    //   Effect: Whenever you discard a card during your turn, gain 3 Block.
    public static class ToughBandages extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.toughBandages = this;
        }
    }

    // Twisted Funnel (Shop)
    //   Effect: At the start of each combat, apply 4 Poison to ALL enemies.
    public static class TwistedFunnel extends Relic {
        public TwistedFunnel() {
            entityProperty.poisonEnemy = true;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler("TwistedFunnel", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                            enemy.applyDebuff(state, DebuffType.POISON, 4);
                        }
                    }
                }
            });
        }
    }

    // Ring of the Serpent (Boss)
    //   Effect: Replaces Ring of the Snake. At the start of your turn, draw 1 additional card.
    public static class RingOfTheSerpent extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfTurnHandler("RingOfTheSerpent", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.draw(1);
                    }
                }
            });
        }
    }

    // Wrist Blade (Boss)
    //   Effect: Attacks that cost 0 deal 4 additional damage.
    public static class WristBlade extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.wristBlade = this;
        }
    }

    // Hovering Kite (Boss)
    //   Effect: The first time you discard a card each turn, gain 1 Energy.
    public static class HoveringKite extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Hovering Kite", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    var counter = state.getCounterForRead();
                    input[idx] = counter[counterIdx] / 10.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
                @Override public void onRegister(int counterIdx) {
                    state.properties.hoveringKiteCounterIdx = counterIdx;
                }
            });
        }
    }

    // **********************************************************************************************************************************************
    // ********************************************************** Defect Specific Relics ************************************************************
    // **********************************************************************************************************************************************

    // Cracked Core (Starter)
    //   Effect: At the start of each combat, Channel 1 Lightning.
    public static class CrackedCore extends Relic {
        public CrackedCore() {
            entityProperty.orbGenerationPossible |= OrbType.LIGHTNING.mask;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.channelOrb(OrbType.LIGHTNING);
                    }
                }
            });
        }
    }

    // Data Disk (Common)
    //   Effect: Start each combat with 1 Focus.
    public static class DataDisk extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.gainFocus(1);
                    }
                }
            });
        }
    }

    // Emotion Chip (Rare)
    //   Effect: If you lost HP during the previous turn, trigger the passive ability of all Orbs at the start of your turn.
    public static class EmotionChip extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("EmotionChip", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    var counter = state.getCounterForRead();
                    input[idx] = counter[counterIdx] / 10.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnDamageHandler(new OnDamageHandler() {
                @Override public void handle(GameState state, Object source, boolean isAttack, int damageDealt) {
                    if (isRelicEnabledInScenario(state) && damageDealt > 0) {
                        state.getCounterForWrite()[counterIdx] = 1;
                    }
                }
            });
            state.properties.addStartOfTurnHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    if (state.getCounterForRead()[counterIdx] > 0) {
                        state.getCounterForWrite()[counterIdx] = 0;
                        state.triggerAllOrbsPassive();
                    }
                }
            });
        }
    }

    // Frozen Core (Boss)
    //   Effect: Replaces Cracked Core. If you end your turn with any empty Orb slots, Channel 1 Frost.
    public static class FrozenCore extends Relic {
        public FrozenCore() {
            entityProperty.orbGenerationPossible |= OrbType.FROST.mask;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addEndOfTurnHandler("FrozenCore", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }
                    var orbs = state.getOrbs();
                    if (orbs == null) return;
                    for (int i = 0; i < orbs.length; i += 2) {
                        if (orbs[i] == 0) {
                            state.channelOrb(OrbType.FROST);
                            break;
                        }
                    }
                }
            });
        }
    }

    // Gold-Plated Cables (Uncommon)
    //   Effect: Your rightmost Orb triggers its passive an additional time.
    public static class GoldPlatedCables extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.goldPlatedCables = this;
        }
    }

    // Nuclear Battery (Boss)
    //   Effect: At the start of each combat, Channel 1 Plasma.
    public static class NuclearBattery extends Relic {
        public NuclearBattery() {
            entityProperty.orbGenerationPossible |= OrbType.PLASMA.mask;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.channelOrb(OrbType.PLASMA);
                    }
                }
            });
        }
    }

    // Runic Capacitor (Shop)
    //   Effect: Start each combat with 3 additional Orb slots.
    public static class RunicCapacitor extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.maxNumOfOrbs = Math.min(state.properties.maxNumOfOrbs + 3, 10);
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.gainOrbSlot(3);
                    }
                }
            });
        }
    }

    // Inserter (Boss)
    //   Effect: Every 2 turns, gain 1 Orb slot.
    public static class Inserter extends Relic {
        int n;
        int healthReward;

        public Inserter() {
            this(0, 0);
        }

        public Inserter(int n, int healthReward) {
            this.n = n;
            this.healthReward = healthReward;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.maxNumOfOrbs = 10;
            state.properties.registerCounter("Inserter", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    var counter = state.getCounterForRead();
                    input[idx] = (counter[counterIdx] + 1) / 10.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
                @Override public void onRegister(int counterIdx) {
                    state.properties.inserterCounterIdx = counterIdx;
                }
            });
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.getCounterForWrite()[counterIdx] = n;
                    }
                }
            });
            state.properties.addStartOfTurnHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.getCounterForWrite()[counterIdx]++;
                        if (state.getCounterForWrite()[counterIdx] == 2) {
                            state.getCounterForWrite()[counterIdx] = 0;
                            state.gainOrbSlot(1);
                        }
                    }
                }
            });
            if (healthReward > 0) {
                state.properties.addExtraTrainingTarget("Inserter", this, new TrainingTarget() {
                    @Override public void fillVArray(GameState state, VArray v, int isTerminal) {
                        if (isTerminal > 0) {
                            v.setVExtra(vExtraIdx, state.getCounterForRead()[counterIdx]);
                        } else if (isTerminal == 0) {
                            v.setVExtra(vExtraIdx, state.getVExtra(vExtraIdx));
                        }
                    }

                    @Override public void updateQValues(GameState state, VArray v) {
                        v.add(GameState.V_HEALTH_IDX, healthReward * v.getVExtra(vExtraIdx) / state.getPlayerForRead().getMaxHealth());
                    }
                });
            }
        }

        @Override public CounterStat getCounterStat() {
            return new CounterStat(counterIdx, "Inserter");
        }
    }

    // Symbiotic Virus (Uncommon)
    //   Effect: At the start of each combat, Channel 1 Dark.
    public static class SymbioticVirus extends Relic {
        public SymbioticVirus() {
            entityProperty.orbGenerationPossible |= OrbType.DARK.mask;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.channelOrb(OrbType.DARK);
                    }
                }
            });
        }
    }

    public static class BiasedCognitionLimit extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("BiasedCognitionLimit", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 100.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
                @Override public void onRegister(int counterIdx) {
                    state.properties.biasedCognitionLimitCounterIdx = counterIdx;
                }
            });
        }
    }

    public static class SelectCPuctLimit extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("CpuctLimit", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 100.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
                @Override public void onRegister(int counterIdx) {
                    state.properties.biasedCognitionLimitCounterIdx = counterIdx;
                }
            });
        }
    }

    public static class UpgradeRandomCardOnBattleStart extends Relic {
        private final int numCardsToUpgrade;
        private final int hpLoss;
        private final String desc;

        public UpgradeRandomCardOnBattleStart(int numCardsToUpgrade) {
            this(numCardsToUpgrade, 0, "Upgrade Random Card");
        }

        protected UpgradeRandomCardOnBattleStart(int numCardsToUpgrade, int hpLoss, String desc) {
            this.numCardsToUpgrade = numCardsToUpgrade;
            this.hpLoss = hpLoss;
            this.desc = desc;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (!isRelicEnabledInScenario(state)) {
                        return;
                    }

                    if (hpLoss > 0) {
                        state.getPlayerForWrite().setHealth(state.getPlayerForRead().getHealth() - hpLoss);
                    }

                    var upgradedCards = new ArrayList<Card>();
                    for (int i = 0; i < numCardsToUpgrade; i++) {
                        var cards = new ArrayList<Integer>();
                        for (int j = 0; j < state.deckArrLen; j++) {
                            int cardIdx = state.getDeckArrForRead()[j];
                            if (state.properties.cardDict[cardIdx].getUpgrade(state.properties) != null) {
                                cards.add(cardIdx);
                            }
                        }
                        if (cards.isEmpty()) {
                            break;
                        }
                        int r = 0;
                        if (cards.size() > 1) {
                            state.setIsStochastic();
                            r = state.getSearchRandomGen().nextInt(cards.size(), RandomGenCtx.Misc);
                        }
                        int cardIdx = cards.get(r);
                        Card upgradedCard = state.properties.cardDict[cardIdx].getUpgrade(state.properties);
                        state.removeCardFromDeck(cardIdx, false);
                        state.addCardToDeckNonRandom(state.properties.findCardIndex(upgradedCard));
                        upgradedCards.add(upgradedCard);
                    }

                    if (!upgradedCards.isEmpty()) {
                        state.getStateDesc().append(desc).append(": ");
                        for (int i = 0; i < upgradedCards.size(); i++) {
                            if (i > 0) {
                                state.getStateDesc().append(", ");
                            }
                            state.getStateDesc().append(upgradedCards.get(i).cardName);
                        }
                    }
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return cards.stream().map(Card::getUpgrade).filter(Objects::nonNull).distinct().toList();
        }
    }

    public static class ShiningLight extends UpgradeRandomCardOnBattleStart {
        public ShiningLight(int dmg) {
            super(2, dmg, "Shining Light Event");
        }
    }

    // todo: not working well with MAKE_PRE_BATTLE_SCENARIOS_RANDOM yet
    public static class UpgradeCardBeforeBattleStarts extends Relic {
        private final List<Card> cards;

        public UpgradeCardBeforeBattleStarts(int count, List<Card> cards) {
            cards = cards.stream().filter((card) -> card.getUpgrade() != null).toList();
            startOfBattleAction = new CardOther.UpgradeCardBeforeBattleStarts(cards, count);
            this.cards = cards;
        }

        public UpgradeCardBeforeBattleStarts(List<Card> cards) {
            this(1, cards);
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            cards = new ArrayList<>();
            cards.add(startOfBattleAction);
            cards.addAll(this.cards.stream().map((c) -> c.getUpgrade(gameProperties)).toList());
            return cards;
        }
    }

    public static class RemoveCardBeforeBattleStarts extends Relic {
        private final List<Card> cards;

        public RemoveCardBeforeBattleStarts(int count, List<Card> cards) {
            cards = cards.stream().filter((card) -> card.getClass() != CardOther.AscendersBane.class).toList();
            startOfBattleAction = new CardOther.RemoveCardBeforeBattleStarts(cards, count);
            this.cards = cards;
        }

        public RemoveCardBeforeBattleStarts(List<Card> cards) {
            this(1, cards);
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            return List.of(new CardOther.RemoveCardBeforeBattleStarts(this.cards, ((CardOther.RemoveCardBeforeBattleStarts) startOfBattleAction).count));
        }
    }

    public static class AddCardToHandOnBattleStarts extends Relic {
        private final List<Card> cards;

        public AddCardToHandOnBattleStarts(Card... cards) {
            this.cards = List.of(cards);
        }

        public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfTurnHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.turnNum == 1 && isRelicEnabledInScenario(state)) {
                        for (Card card : cards) {
                            state.addCardToHand(state.properties.findCardIndex(card));
                        }
                    }
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            return List.copyOf(this.cards);
        }
    }

    public static class AddCardBeforeBattleStarts extends Relic {
        private final List<List<Card>> cards;

        public AddCardBeforeBattleStarts(List<List<Card>> cards) {
            startOfBattleAction = new CardOther.AddCardBeforeBattleStarts(cards);
            this.cards = cards;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            cards = new ArrayList<>();
            cards.add(startOfBattleAction);
            cards.addAll(this.cards.stream().flatMap(Collection::stream).toList());
            return cards;
        }
    }

    public static class AddCardBeforeBattleStarts2 extends Relic {
        private final List<Card> cards;
        private final boolean canEndEarly;

        public AddCardBeforeBattleStarts2(int count, boolean canEndEarly, List<Card> cards) {
            startOfBattleAction = new CardOther.AddCardBeforeBattleStarts2(cards, count, canEndEarly);
            this.cards = cards;
            this.canEndEarly = canEndEarly;
        }

        public AddCardBeforeBattleStarts2(List<Card> cards) {
            this(1, true, cards);
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            cards = new ArrayList<>();
            cards.add(startOfBattleAction);
            cards.addAll(this.cards);
            return cards;
        }
    }

    public static class Choose1OutOf3BeforeBattleStarts extends Relic {
        private final int rarity;
        private final int cardType;
        private final boolean upgraded;

        public Choose1OutOf3BeforeBattleStarts(int rarity, int cardType) {
            this(rarity, cardType, false);
        }

        public Choose1OutOf3BeforeBattleStarts(int rarity, int cardType, boolean upgraded) {
            startOfBattleAction = new CardOther.Choose1OutOf3BeforeBattleStarts(rarity, cardType, upgraded);
            this.rarity = rarity;
            this.cardType = cardType;
            this.upgraded = upgraded;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            cards = new ArrayList<>();
            cards.add(startOfBattleAction);
            cards.addAll(getPossibleSelect1OutOf3Cards(gameProperties));
            return cards;
        }

        @Override public List<Card> getPossibleSelect1OutOf3Cards(GameProperties gameProperties) {
            return CardManager.getCharacterCardsByRarityAndType(gameProperties.character, rarity, cardType, true, upgraded);
        }
    }

    public static class ReplaceCardBeforeBattleStarts extends Relic {
        private final List<Tuple<Card, Card>> cards;

        public ReplaceCardBeforeBattleStarts(int count, List<Tuple<Card, Card>> cards) {
            startOfBattleAction = new CardOther.ReplaceCardBeforeBattleStarts(cards, count);
            this.cards = cards;
        }

        public ReplaceCardBeforeBattleStarts(List<Tuple<Card, Card>> cards) {
            startOfBattleAction = new CardOther.ReplaceCardBeforeBattleStarts(cards);
            this.cards = cards;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            cards = new ArrayList<>();
            cards.add(startOfBattleAction);
            for (var card : this.cards) {
                cards.add(card.v1());
                cards.add(card.v2());
            }
            return cards;
        }
    }

    public static class ReplaceCardBeforeBattleStarts2 extends Relic {
        private final List<Tuple<Card, Card>> cards;

        public ReplaceCardBeforeBattleStarts2(int count, List<Tuple<Card, Card>> cards) {
            startOfBattleAction = new CardOther.ReplaceCardBeforeBattleStarts2(cards, count);
            this.cards = cards;
        }

        public ReplaceCardBeforeBattleStarts2(List<Tuple<Card, Card>> cards) {
            startOfBattleAction = new CardOther.ReplaceCardBeforeBattleStarts2(cards);
            this.cards = cards;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            cards = new ArrayList<>();
            cards.add(startOfBattleAction);
            for (var card : this.cards) {
                cards.add(card.v1());
                cards.add(card.v2());
            }
            return cards;
        }
    }

    public static class PotionMax extends Relic {
        private int n;

        public PotionMax(int n) {
            this.n = n;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.numOfPotionSlots = n;
        }
    }

    public static class VampireEvent extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.addCardToDeckNonRandom(generatedCardIdx);
                        state.addCardToDeckNonRandom(generatedCardIdx);
                        state.addCardToDeckNonRandom(generatedCardIdx);
                        state.addCardToDeckNonRandom(generatedCardIdx);
                        state.addCardToDeckNonRandom(generatedCardIdx);
                        state.getPlayerForWrite().setInBattleMaxHealth((int) Math.floor(state.getPlayerForWrite().getMaxHealth() * 0.7));
                    }
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardColorless.Bite());
        }
    }

    public static class NeowRandomRareCard extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.setIsStochastic();
                        int idx = state.getSearchRandomGen().nextInt(generatedCardIdxes.length, RandomGenCtx.RandomCardGen, new Tuple<>(state, generatedCardIdxes));
                        state.getStateDesc().append("Random Rare Card (").append(state.properties.cardDict[generatedCardIdxes[idx]].cardName).append(")");
                        state.addCardToDeckNonRandom(generatedCardIdxes[idx]);
                    }
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return CardManager.getCharacterRareCards(properties.character, true);
        }
    }

    public static class ApparitionEvent extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.getPlayerForWrite().setInBattleMaxHealth(state.getPlayerForWrite().getInBattleMaxHealth() / 2);
                        state.addCardToDeckNonRandom(generatedCardIdx);
                        state.addCardToDeckNonRandom(generatedCardIdx);
                        state.addCardToDeckNonRandom(generatedCardIdx);
                    }
                }
            });
            state.properties.registerIntangibleCounter();
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardColorless.Apparition());
        }
    }

    // **********************************************************************************************************************************************
    // ********************************************************** Watcher Specific Relics ***********************************************************
    // **********************************************************************************************************************************************

    // Pure Water (Starter)
    //   Effect: At the start of each combat, add 1 Miracle into your hand.
    public static class PureWater extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.addCardToHand(state.createCard(generatedCardIdx));
                    }
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardColorless.Miracle());
        }
    }

    // Damaru (Common)
    //   Effect: At the start of your turn, gain 1 Mantra.
    public static class Damaru extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerMantraCounter();
            state.properties.addStartOfTurnHandler("Damaru", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.gainMantra(1);
                    }
                }
            });
        }
    }

    // Duality (Uncommon)
    //   Effect: Whenever you play an Attack, gain 1 temporary Dexterity.
    public static class Duality extends Relic {
        public Duality() {
            entityProperty.changePlayerDexterity = true;
            entityProperty.changePlayerDexterityEot = true;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addOnCardPlayedHandler(new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (isRelicEnabledInScenario(state)) {
                        if (state.properties.cardDict[cardIdx].cardType == Card.ATTACK) {
                            state.getPlayerForWrite().gainDexterity(1);
                            state.getPlayerForWrite().applyDebuff(state, DebuffType.LOSE_DEXTERITY_EOT, 1);
                        }
                    }
                }
            });
        }
    }

    // Teardrop Locket (Uncommon)
    //   Effect: Start each combat in Calm.
    public static class TeardropLocket extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.changeStance(Stance.CALM);
                    }
                }
            });
        }
    }

    // Cloak Clasp (Rare)
    //   Effect: At the end of your turn, gain 1 Block for each card in your hand.
    public static class CloakClasp extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addEndOfTurnHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        int handSize = state.handArr.length;
                        if (handSize > 0) {
                            state.playerGainBlockNotFromCardPlay(handSize);
                        }
                    }
                }
            });
        }
    }

    // Golden Eye (Rare)
    //   Effect: Whenever you Scry, Scry 2 additional cards.
    public static class GoldenEye extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.goldenEye = this;
        }
    }

    // Melange (Shop)
    //   Effect: Whenever you shuffle your draw pile, Scry 3.
    public static class Melange extends Relic {
        public Melange() {
            scry = true;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addOnShuffleHandler("Melange", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.addGameActionToEndOfDeque(new GameEnvironmentAction() {
                            @Override public void doAction(GameState state) {
                                var actionCtx = state.startScry(3);
                                if (actionCtx == GameActionCtx.SCRYING) {
                                    var cardIdx = state.properties.findCardIndex(new com.alphaStS.card.CardOther.ScryOnShuffle());
                                    var action = state.properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][cardIdx];
                                    state.setActionCtx(GameActionCtx.SCRYING, action, null);
                                }
                            }
                        });
                    }
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardOther.ScryOnShuffle());
        }
    }

    // Holy Water (Boss)
    //   Effect: Replaces Pure Water. At the start of each combat, add 3 Miracles into your hand.
    public static class HolyWater extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (isRelicEnabledInScenario(state)) {
                        state.addCardToHand(state.createCard(generatedCardIdx));
                        state.addCardToHand(state.createCard(generatedCardIdx));
                        state.addCardToHand(state.createCard(generatedCardIdx));
                    }
                }
            });
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardColorless.Miracle());
        }
    }

    // Violet Lotus (Boss)
    //   Effect: Whenever you exit Calm, gain an additional Energy.
    public static class VioletLotus extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.violetLotus = this;
        }
    }

    // **************************************************************************************************
    // ********************************************* Blight *********************************************
    // **************************************************************************************************

    // No need to implement Accursed

    // No need to implement Ancient Augmentation

    // No need to implement Grotesque Trophy

    // No need to implement Hauntings

    // No need to implement Mimic Infestation

    // No need to implement Muzzle

    // No need to implement Post-Durian

    // No need to implement Scatterbrain

    // No need to implement Shield of Blight

    // No need to implement Spear of Blight

    // No need to implement Time Maze

    // No need to implement Twisting Mind

    // No need to implement Void Essence

    // **************************************************************************************************
    // ********************************************* Special *********************************************
    // **************************************************************************************************

    // No need to implement Circlet

    // No need to implement Red Circlet

    public static class EnableSL extends Relic {
        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.enableSL = this;
            Configuration.CPUCT_SCALING = true;
            Configuration.TRANSPOSITION_ALWAYS_EXPAND_NEW_NODE = true;
            if (Configuration.STATS_WRITE_DAMAGE_DISTRIBUTION_FILE_SUFFIX != null) {
                if (Configuration.SLAY_THE_SPIRE2_SHUFFLE_FORCED) {
                    Configuration.STATS_WRITE_DAMAGE_DISTRIBUTION_FILE_SUFFIX = "_sl_sts2";
                } else {
                    Configuration.STATS_WRITE_DAMAGE_DISTRIBUTION_FILE_SUFFIX = "_sl";
                }
            }
        }
    }

    public static class SetFloor extends Relic {
        private final int floor;

        public SetFloor(int floor) {
            this.floor = floor;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("CurrentFloor", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 100.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addStartOfBattleHandler("CurrentFloor", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.getCounterForWrite()[counterIdx] = isRelicEnabledInScenario(state) ? floor : 0;
                }
            });
        }

        @Override public void setCounterIdx(GameProperties properties, int idx) {
            super.setCounterIdx(properties, idx);
            properties.currentFloorCounterIdx = idx;
        }
    }
}
