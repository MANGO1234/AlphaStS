package com.alphaStS.entity;

import com.alphaStS.gui.BattleBuilderJsonReader;
import com.alphaStS.EntityProperty;
import com.alphaStS.GameProperties;
import com.alphaStS.GameState;
import com.alphaStS.GameStateUtils;
import com.alphaStS.card.*;
import com.alphaStS.enemy.Enemy;
import com.alphaStS.enums.CharacterEnum;
import com.alphaStS.enums.DebuffType;
import com.alphaStS.gameAction.GameActionCtx;
import com.alphaStS.enums.OrbType;
import com.alphaStS.eventHandler.GameEventCardHandler;
import com.alphaStS.eventHandler.GameEventHandler;
import com.alphaStS.random.RandomGenCtx;
import com.alphaStS.utils.Tuple;
import com.alphaStS.utils.Utils;

import java.util.*;

public abstract class Potion implements GameProperties.CounterRegistrant {
    public EntityProperty entityProperty = new EntityProperty();
    public boolean healPlayer;
    public boolean isGenerated;
    public int generatedIdx;
    public int generatedCardIdx = -1; // when getPossibleGeneratedCards return 1 card, this is the card index for it
    public int[] generatedCardIdxes; // when getPossibleGeneratedCards returns non-empty list, this is the card indexes for each card in the order of the list
    public int[] generatedCardReverseIdxes; // given a cardIdx, return the index of it in generatedCardIdxes (-1 otherwise)
    int counterIdx = -1;
    public short basePenaltyRatio = 80;

    public Potion setBasePenaltyRatio(int basePenaltyRatio) {
        this.basePenaltyRatio = (short) basePenaltyRatio;
        return this;
    }

    public Potion setIsGenerated(boolean isGenerated, int idx) {
        this.isGenerated = isGenerated;
        this.generatedIdx = idx;
        return this;
    }

    public boolean getIsGenerated() {
        return isGenerated;
    }

    public void setCounterIdx(GameProperties gameProperties, int idx) {
        counterIdx = idx;
    }

    public int getCounterIdx(GameProperties gameProperties) {
        return counterIdx;
    }

    public abstract GameActionCtx use(GameState state, int idx);
    public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) { return List.of(); }
    public List<Card> getPossibleSelect1OutOf3Cards(GameProperties gameProperties) { return List.of(); }

    public void setupGeneratedCardIndexes(GameProperties properties) {
        List<Card> possibleCards = getPossibleGeneratedCards(properties, List.of(properties.cardDict));
        var result = GameStateUtils.setupGeneratedCardIndexes(possibleCards, properties);
        generatedCardIdx = result.v1();
        generatedCardIdxes = result.v2();
        generatedCardReverseIdxes = result.v3();
    }

    public void gamePropertiesSetup(GameState state) {}

    String displayString;
    @Override
    public String toString() {
        if (displayString == null) {
            Class<?> cls = this.getClass();
            String name = null;
            while (cls != null && Potion.class.isAssignableFrom(cls)) {
                name = BattleBuilderJsonReader.POTION_CLASS_TO_NAME.get(cls);
                if (name != null) break;
                cls = cls.getSuperclass();
            }
            displayString = name != null ? name : Utils.camelCaseToDisplayString(this.getClass().getSimpleName());
        }
        return displayString;
    }

    // Fear Potion (Common)
    //   Effect: Apply 3 ( 6) Vulnerable to target enemy.
    public static class FearPotion extends Potion {
        public FearPotion() {
            entityProperty.vulnEnemy = true;
            entityProperty.selectEnemy = true;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            int n = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 6 : 3;
            state.getEnemiesForWrite().getForWrite(idx).applyDebuff(state, DebuffType.VULNERABLE, n);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Weak Potion (Common)
    //   Effect: Apply 3 ( 6) Weak to target enemy.
    public static class WeakPotion extends Potion {
        public WeakPotion() {
            entityProperty.weakEnemy = true;
            entityProperty.selectEnemy = true;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            int n = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 6 : 3;
            state.getEnemiesForWrite().getForWrite(idx).applyDebuff(state, DebuffType.WEAK, n);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Fire Potion (Common)
    //   Effect: Deal 20 ( 40) damage to target enemy.
    public static class FirePotion extends Potion {
        public FirePotion() {
            entityProperty.selectEnemy = true;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            int n = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 40 : 20;
            state.playerDoNonAttackDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), n, true);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Explosive Potion (Common)
    //   Effect: Deal 10 ( 20) damage to all enemies.
    public static class ExplosivePotion extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            int n = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 20 : 10;
            for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                state.playerDoNonAttackDamageToEnemy(enemy, n, true);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Cunning Potion (Uncommon)
    //   Effect: Add 3 ( 6) Shivs+ to your hand.
    public static class CunningPotion extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            int n = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 6 : 3;
            for (int i = 0; i < n; i++) {
                state.addCardToHand(state.createCard(generatedCardIdx));
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            return List.of(new CardColorless.ShivP());
        }
    }

    // Poison Potion (Common)
    //   Effect: Apply 6 ( 12) Poison to target enemy.
    public static class PoisonPotion extends Potion {
        public PoisonPotion() {
            entityProperty.selectEnemy = true;
            entityProperty.poisonEnemy = true;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            int n = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 12 : 6;
            state.getEnemiesForWrite().getForWrite(idx).applyDebuff(state, DebuffType.POISON, n);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Strength Potion (Common)
    //   Effect: Gain 2 ( 4) Strength.
    public static class StrengthPotion extends Potion {
        public StrengthPotion() {
            entityProperty.changePlayerStrength = true;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            int n = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 4 : 2;
            state.playerGainStrength(n);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Dexterity Potion (Common)
    //   Effect: Gain 2 ( 4) Dexterity.
    public static class DexterityPotion extends Potion {
        public DexterityPotion() {
            entityProperty.changePlayerDexterity = true;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            int n = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 4 : 2;
            state.getPlayerForWrite().gainDexterity(n);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Flex Potion (Common)
    //   Effect: Gain 5 ( 10) Strength. At the end of your turn, lose 5 ( 10) Strength.
    public static class FlexPotion extends Potion {
        public FlexPotion() {
            entityProperty.changePlayerStrength = true;
            entityProperty.changePlayerStrengthEot = true;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            int n = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 10 : 5;
            state.playerGainStrength(n);
            state.getPlayerForWrite().applyDebuff(state, DebuffType.LOSE_STRENGTH_EOT, n);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Speed Potion (Common)
    //   Effect: Gain 5 ( 10) Dexterity. At the end of your turn, lose 5 ( 10) Dexterity.
    public static class SpeedPotion extends Potion {
        public SpeedPotion() {
            entityProperty.changePlayerDexterity = true;
            entityProperty.changePlayerDexterityEot = true;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            int n = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 10 : 5;
            state.getPlayerForWrite().gainDexterity(n);
            state.getPlayerForWrite().applyDebuff(state, DebuffType.LOSE_DEXTERITY_EOT, n);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Block Potion (Common)
    //   Effect: Gain 12 ( 24) Block.
    public static class BlockPotion extends Potion {
        public int getBlockAmount(GameState state) {
            return state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 24 : 12;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            state.playerGainBlockNotFromCardPlay(getBlockAmount(state));
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Duplication Potion (Uncommon)
    //   Effect: This turn, your next card is ( two cards are) played twice.
    public static class DuplicationPotion extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            state.getCounterForWrite()[counterIdx] += state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 2 : 1;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("DuplicationPotion", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = Math.abs(state.getCounterForRead()[counterIdx]) / 4.0f;
                    input[idx + 1] = (state.getCounterForRead()[counterIdx] & (1 << 8)) > 0 ? 0.5f : 0;
                    return idx + 2;
                }
                @Override public int getInputLenDelta() {
                    return 2;
                }
            });
            state.properties.addStartOfTurnHandler("DuplicationPotion", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.getCounterForWrite()[counterIdx] != 0) {
                        state.getCounterForWrite()[counterIdx] = 0;
                    }
                }
            });
            state.properties.addOnCardPlayedHandler("DuplicationPotion", new GameEventCardHandler(GameEventCardHandler.CLONE_CARD_PRIORITY) {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (state.getCounterForRead()[counterIdx] == 0) {
                        return;
                    }
                    if (cloneSource != null) {
                        if ((state.getCounterForRead()[counterIdx] & (1 << 8)) > 0) {
                            state.getCounterForWrite()[counterIdx] ^= 1 << 8;
                        }
                    } else {
                        var counters = state.getCounterForWrite();
                        counters[counterIdx]--;
                        counters[counterIdx] |= 1 << 8;
                        state.addGameActionToEndOfDeque(curState -> {
                            var action = curState.properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][cardIdx];
                            if (!curState.playCard(action, lastIdx, true, DuplicationPotion.class, false, false, energyUsed, starUsed, cloneParentLocation)) {
                                curState.getCounterForWrite()[counterIdx] ^= 1 << 8;
                            }
                        });
                    }
                }
            });
        }
    }

    public static class DrawPotion extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            state.draw(3);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Potion of Capacity (Uncommon)
    //   Effect: Gain 2 ( 4) Orb slots.
    public static class PotionOfCapacity extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            state.gainOrbSlot(state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 4 : 2);
            return GameActionCtx.PLAY_CARD;
        }

        public void gamePropertiesSetup(GameState state) {
            state.properties.maxNumOfOrbs = Math.min(state.properties.maxNumOfOrbs + (state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 4 : 2), 10);
        }
    }

    // Essence of Darkness (Rare)
    //   Effect: Channel 1 ( 2) Dark for each orb slot.
    public static class EssenceOfDarkness extends Potion {
        public EssenceOfDarkness() {
            entityProperty.orbGenerationPossible |= OrbType.DARK.mask;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            if (state.getOrbs() != null) {
                var count = state.getOrbs().length / 2;
                for (int i = 0; i < count; i++) {
                    state.channelOrb(OrbType.DARK);
                }
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Blood Potion (Common)
    //   Effect: Heal for 20% ( 40%) of your Max HP.
    public static class BloodPotion extends Potion {
        int heal;

        public BloodPotion(int healHp) {
            healPlayer = true;
            heal = healHp;
        }

        public BloodPotion() {
            healPlayer = true;
        }

        public int getHealAmount(GameState state) {
            int n = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 4 : 2;
            return heal == 0 ? state.getPlayerForRead().getInBattleMaxHealth() * n / 10 : heal;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            state.healPlayer(getHealAmount(state));
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Regen Potion (Uncommon)
    //   Effect: Gain 5 ( 10) Regeneration.
    public static class RegenPotion extends Potion {
        public RegenPotion() {
            healPlayer = true;
        }

        public static int getRegenerationAmount(GameState state) {
            return state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 10 : 5;
        }

        public int getHealAmount(GameState state) {
            int n = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 10 : 5;
            return n * (n + 1) / 2;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            state.getCounterForWrite()[counterIdx] += state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 10 : 5;
            return GameActionCtx.PLAY_CARD;
        }

        public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Regeneration", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    int counter = state.getCounterForRead()[counterIdx];
                    input[idx] = counter / 10.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
                @Override public void onRegister(int counterIdx) {
                    state.properties.regenerationCounterIdx = counterIdx;
                }
            });
            // todo: when's timing of regeneration with regard to burn etc.
            state.properties.addPreEndOfTurnHandler("Regeneration", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.getCounterForRead()[counterIdx] > 0) {
                        state.healPlayer(state.getCounterForWrite()[counterIdx]--);
                    }
                }
            });
        }
    }

    // Ancient Potion (Uncommon)
    //   Effect: Gain 1 ( 2) Artifact.
    public static class AncientPotion extends Potion {
        public AncientPotion() {
            entityProperty.changePlayerArtifact = true;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            int n = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 2 : 1;
            state.getPlayerForWrite().gainArtifact(n);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Energy Potion (Common)
    //   Effect: Gain 2 ( 4) Energy.
    public static class EnergyPotion extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            int n = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 4 : 2;
            state.gainEnergy(n);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Swift Potion (Common)
    //   Effect: Draw 3 ( 6) cards.
    public static class SwiftPotion extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            int n = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 6 : 3;
            state.draw(n);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Liquid Bronze (Uncommon)
    //   Effect: Gain 3 ( 6) Thorns.
    public static class LiquidBronze extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            state.getCounterForWrite()[counterIdx] += 3;
            return GameActionCtx.PLAY_CARD;
        }

        public void gamePropertiesSetup(GameState state) {
            state.properties.registerThornCounter(state, this);
        }
    }

    // Liquid Memories (Uncommon)
    //   Effect: Choose a card ( 2 cards) in your discard pile and return it to your hand. It costs ( They cost) 0 this turn.
    public static class LiquidMemories extends Potion {
        public LiquidMemories() {
            entityProperty.selectFromDiscard = true;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            if (state.handArrLen >= GameState.HAND_LIMIT || idx < 0) {
                return GameActionCtx.PLAY_CARD; // tested, potion is wasted
            }
            state.removeCardFromDiscard(idx);
            if (state.properties.tmp0CostCardTransformIdxes[idx] >= 0) {
                state.addCardToHand(state.properties.tmp0CostCardTransformIdxes[idx]);
            } else {
                state.addCardToHand(idx);
            }
            if (state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state)) {
                state.getCounterForWrite()[counterIdx]++;
                if (state.getCounterForWrite()[counterIdx] == 2) {
                    state.getCounterForWrite()[counterIdx] = 0;
                    return GameActionCtx.PLAY_CARD;
                }
                return GameActionCtx.SELECT_CARD_DISCARD;
            } else {
                return GameActionCtx.PLAY_CARD;
            }
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            return cards.stream().filter((x) -> !x.isXCost && x.energyCost > 0).map((x) -> (Card) x.getTemporaryCostIfPossible(0)).toList();
        }

        public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("LiquidMemory", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    int counter = state.getCounterForRead()[counterIdx];
                    input[idx] = counter / 2.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
        }
    }

    // Distilled Chaos (Uncommon)
    //   Effect: Play the top 3 ( 6) cards of your draw pile.
    public static class DistilledChaos extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            state.getCounterForWrite()[state.properties.playCardOnTopOfDeckCounterIdx] += state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 6 : 3;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerPlayCardOnTopOfDeckCounter();
        }
    }

    // Blessing of the Forge (Common)
    //   Effect: Upgrade all cards in your hand for the rest of combat.
    public static class BlessingOfTheForge extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            state.handArrTransform(state.properties.upgradeIdxes);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            return cards.stream().map(Card::getUpgrade).filter(Objects::nonNull).toList();
        }
    }

    // Essence of Steel (Uncommon)
    //   Effect: Gain 4 ( 8) Plated Armor.
    public static class EssenceOfSteel extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            int platedArmorAmount = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 8 : 4;
            state.getCounterForWrite()[state.properties.platedArmorCounterIdx] += platedArmorAmount;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerPlatedArmorCounter();
        }
    }

    // Attack Potion (Common)
    //   Effect: Choose 1 of 3 random Attack cards to add ( two copies of it) to your hand. It costs ( They cost) 0 this turn.
    public static class AttackPotion extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            state.setSelect1OutOf3Idxes(generatedCardIdxes);
            return GameActionCtx.SELECT_CARD_1_OUT_OF_MANY;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            return getPossibleSelect1OutOf3Cards(gameProperties);
        }

        @Override public List<Card> getPossibleSelect1OutOf3Cards(GameProperties gameProperties) {
            return CardManager.getCharacterCardsByTypeTmp0Cost(gameProperties.character, Card.ATTACK, false);
        }
    }

    // Skill Potion (Common)
    //   Effect: Choose 1 of 3 random Skill cards to add ( two copies of) to your hand. It costs ( They cost) 0 this turn.
    public static class SkillPotion extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            state.setSelect1OutOf3Idxes(generatedCardIdxes);
            return GameActionCtx.SELECT_CARD_1_OUT_OF_MANY;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            return getPossibleSelect1OutOf3Cards(gameProperties);
        }

        @Override public List<Card> getPossibleSelect1OutOf3Cards(GameProperties gameProperties) {
            return CardManager.getCharacterCardsByTypeTmp0Cost(gameProperties.character, Card.SKILL, false);
        }
    }

    // Power Potion (Common)
    //   Effect: Choose 1 of 3 random Power cards to add ( two copies of it) to your hand. It costs ( They cost) 0 this turn.
    public static class PowerPotion extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            state.setSelect1OutOf3Idxes(generatedCardIdxes);
            return GameActionCtx.SELECT_CARD_1_OUT_OF_MANY;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            return getPossibleSelect1OutOf3Cards(gameProperties);
        }

        @Override public List<Card> getPossibleSelect1OutOf3Cards(GameProperties gameProperties) {
            return CardManager.getCharacterCardsByTypeTmp0Cost(gameProperties.character, Card.POWER, false);
        }
    }

    // Colorless Potion (Common)
    //   Effect: Choose 1 of 3 random Colorless cards to add ( 2 copies of) to your hand. It costs ( They cost) 0 this turn.
    public static class ColorlessPotion extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            state.setSelect1OutOf3Idxes(generatedCardIdxes);
            return GameActionCtx.SELECT_CARD_1_OUT_OF_MANY;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            return getPossibleSelect1OutOf3Cards(gameProperties);
        }

        @Override public List<Card> getPossibleSelect1OutOf3Cards(GameProperties gameProperties) {
            return CardManager.getColorlessCardsTmp0Cost(false);
        }
    }

    // Snecko Oil (Uncommon)
    //   Effect: Draw 5 ( 10) Cards. Randomize the cost of cards in your hand
    public static class SneckoOil extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            state.draw(5);
            for (int i = 0; i < state.handArrLen; i++) {
                var sneckoGroup = state.properties.sneckoGroups[state.getHandArrForRead()[i]];
                if (sneckoGroup != null) {
                    int randomIdx = 0;
                    if (sneckoGroup.indexes.length > 1) {
                        state.setIsStochastic();
                        randomIdx = state.getSearchRandomGen().nextInt(sneckoGroup.indexes.length, RandomGenCtx.Snecko, new Tuple<>(state, state.getHandArrForRead()[i]));
                    }
                    state.getHandArrForWrite()[i] = (short) sneckoGroup.indexes[randomIdx];
                }
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            return GameProperties.generateSneckoCards(cards);
        }

        public void gamePropertiesSetup(GameState state) {
            state.properties.setupSneckoIndexes();
        }
    }

    // Cultist Potion (Rare)
    //   Effect: Gain 1 ( 2) Ritual.
    public static class CultistPotion extends Potion {
        public CultistPotion() {
            entityProperty.changePlayerStrength = true;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            state.getCounterForWrite()[counterIdx] += state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 2 : 1;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("CultistPotion", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 5.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addStartOfTurnHandler("CultistPotion", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.getCounterForRead()[counterIdx] > 0) {
                        state.playerGainStrength(state.getCounterForRead()[counterIdx]);
                    }
                }
            });
        }
    }

    // Gambler's Brew (Uncommon)
    //   Effect: Discard any number of cards, then draw that many.
    public static class GamblersBrew extends Potion {
        public GamblersBrew() {
            entityProperty.selectFromHand = true;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            if (idx >= 0 && idx < state.properties.cardDict.length) {
                state.discardCardFromHand(idx);
                state.getCounterForWrite()[counterIdx]++;
                return GameActionCtx.SELECT_CARD_HAND;
            }
            state.draw(state.getCounterForRead()[counterIdx]);
            state.getCounterForWrite()[counterIdx] = 0;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("GamblersBrew", this, new GameProperties.NetworkInputHandler() {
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

    // Fairy in a Bottle (Rare)
    //   Effect: When you would die, heal to 30% ( 60%) of your Max HP instead and discard this potion.
    public static class FairyInABottle extends Potion {
        public int getHealAmount(GameState state) {
            return (int) ((state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 0.6 : 0.3) * state.getPlayerForRead().getInBattleMaxHealth());
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            state.healPlayer(getHealAmount(state));
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class LizardTail extends FairyInABottle {
        public int getHealAmount(GameState state) {
            return (int) (0.5 * state.getPlayerForRead().getInBattleMaxHealth());
        }
    }

    // Focus Potion (Common)
    //   Effect: Gain 2 ( 4) Focus.
    public static class FocusPotion extends Potion {
        public FocusPotion() {
            entityProperty.changePlayerFocus = true;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            state.gainFocus(state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 4 : 2);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Smoke Bomb (Uncommon)
    //   Effect: Escape from a non-boss combat. Receive no rewards.
    public static class SmokeBomb extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            for (int i = 0; i < state.getEnemiesForWrite().size(); i++) {
                if (state.getEnemiesForWrite().get(i).isAlive()) {
                    state.killEnemy(i, false);
                }
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Entropic Brew (Rare)
    //   Effect: Fill all your empty potion slots with random potions.
    public static class EntropicBrew extends Potion {
        public int possibleGeneratedPotions;

        public EntropicBrew() {
        }

        public EntropicBrew(int possibleGeneratedPotions) {
            this.possibleGeneratedPotions = possibleGeneratedPotions;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            int numPotions = state.getPotionCount();
            for (int i = numPotions; i < state.properties.numOfPotionSlots; i++) {
                state.properties.potionsGenerator.generatePotion(state);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class PotionGenerator {
        public static final int UPRGADE_POTIONS = 1;
        public static final int CARD_GENERATION_POTIONS = 1 << 1;
        public static final int COLORLESS_POTION = 1 << 2;
        public static final int SNECKO_OIL = 1 << 3;
        public static final int POWER_POTION = 1 << 4;
        public static final int ATTACK_POTION = 1 << 5;
        public static final int SKILL_POTION = 1 << 6;

        int possibleGeneratedPotions;

        public List<List<Potion>> commonPotions = new ArrayList<>();
        public List<List<Potion>> uncommonPotions = new ArrayList<>();
        public List<List<Potion>> rarePotions = new ArrayList<>();

        public PotionGenerator(int possibleGeneratedPotions) {
            this.possibleGeneratedPotions = possibleGeneratedPotions;
        }

        public void generatePotion(GameState state) {
            state.setIsStochastic();
            int r = state.getSearchRandomGen().nextInt(100, RandomGenCtx.EntropicBrew, new Tuple<>(this, -1));
            Potion potion;
            if (r < 65) {
                int r2 = state.getSearchRandomGen().nextInt(commonPotions.size(), RandomGenCtx.EntropicBrew, new Tuple<>(this, r));
                potion = commonPotions.get(r2).get(state.getSearchRandomGen().nextInt(commonPotions.get(r2).size(), RandomGenCtx.EntropicBrew));
            } else if (r < 90) {
                int r2 = state.getSearchRandomGen().nextInt(uncommonPotions.size(), RandomGenCtx.EntropicBrew, new Tuple<>(this, r));
                potion = uncommonPotions.get(r2).get(state.getSearchRandomGen().nextInt(uncommonPotions.get(r2).size(), RandomGenCtx.EntropicBrew));
            } else {
                int r2 = state.getSearchRandomGen().nextInt(rarePotions.size(), RandomGenCtx.EntropicBrew, new Tuple<>(this, r));
                potion = rarePotions.get(r2).get(state.getSearchRandomGen().nextInt(rarePotions.get(r2).size(), RandomGenCtx.EntropicBrew));
            }
            for (int j = 0; j < state.properties.potions.size(); j++) {
                if (!state.properties.potions.get(j).isGenerated) {
                    continue;
                }
                if (state.properties.potions.get(j).getClass().equals(potion.getClass()) && !state.potionUsable(j)) {
                    state.setPotionUsable(j);
                    break;
                }
            }
        }

        public void initPossibleGeneratedPotions(CharacterEnum character, int maxHealth, int basePenaltyRatio) {
            if ((possibleGeneratedPotions & CARD_GENERATION_POTIONS) != 0 || (possibleGeneratedPotions & ATTACK_POTION) != 0) {
                commonPotions.add(List.of(
                        new AttackPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new AttackPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new AttackPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new AttackPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
            } else {
                commonPotions.add(List.of(
                        new EmptyPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
            }
            if ((possibleGeneratedPotions & UPRGADE_POTIONS) != 0) {
                commonPotions.add(List.of(
                        new BlessingOfTheForge().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new BlessingOfTheForge().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new BlessingOfTheForge().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new BlessingOfTheForge().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
            } else {
                commonPotions.add(List.of(
                        new EmptyPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
            }
            commonPotions.add(List.of(
                    new BlockPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new BlockPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new BlockPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new BlockPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            if ((possibleGeneratedPotions & COLORLESS_POTION) != 0) {
                commonPotions.add(List.of(
                        new ColorlessPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new ColorlessPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new ColorlessPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new ColorlessPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
            } else {
                commonPotions.add(List.of(
                        new EmptyPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
            }
            commonPotions.add(List.of(
                    new DexterityPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new DexterityPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new DexterityPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new DexterityPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            commonPotions.add(List.of(
                    new EnergyPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new EnergyPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new EnergyPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new EnergyPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            commonPotions.add(List.of(
                    new ExplosivePotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new ExplosivePotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new ExplosivePotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new ExplosivePotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            commonPotions.add(List.of(
                    new FearPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new FearPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new FearPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new FearPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            commonPotions.add(List.of(
                    new FirePotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new FirePotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new FirePotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new FirePotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            commonPotions.add(List.of(
                    new FlexPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new FlexPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new FlexPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new FlexPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            if ((possibleGeneratedPotions & CARD_GENERATION_POTIONS) != 0 || (possibleGeneratedPotions & POWER_POTION) != 0) {
                commonPotions.add(List.of(
                        new PowerPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new PowerPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new PowerPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new PowerPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
            } else {
                commonPotions.add(List.of(
                        new EmptyPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
            }
            if ((possibleGeneratedPotions & CARD_GENERATION_POTIONS) != 0 || (possibleGeneratedPotions & SKILL_POTION) != 0) {
                commonPotions.add(List.of(
                        new SkillPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new SkillPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new SkillPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new SkillPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
            } else {
                commonPotions.add(List.of(
                        new EmptyPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
            }
            commonPotions.add(List.of(
                    new SpeedPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new SpeedPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new SpeedPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new SpeedPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            commonPotions.add(List.of(
                    new StrengthPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new StrengthPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new StrengthPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new StrengthPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            commonPotions.add(List.of(
                    new SwiftPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new SwiftPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new SwiftPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new SwiftPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            commonPotions.add(List.of(
                    new WeakPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new WeakPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new WeakPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new WeakPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            uncommonPotions.add(List.of(
                    new AncientPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new AncientPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new AncientPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new AncientPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            uncommonPotions.add(List.of(
                    new DistilledChaos().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new DistilledChaos().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new DistilledChaos().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new DistilledChaos().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            uncommonPotions.add(List.of(
                    new DuplicationPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new DuplicationPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new DuplicationPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new DuplicationPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            uncommonPotions.add(List.of(
                    new EssenceOfSteel().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new EssenceOfSteel().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new EssenceOfSteel().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new EssenceOfSteel().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            uncommonPotions.add(List.of(
                    new GamblersBrew().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new GamblersBrew().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new GamblersBrew().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new GamblersBrew().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            uncommonPotions.add(List.of(
                    new LiquidBronze().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new LiquidBronze().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new LiquidBronze().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new LiquidBronze().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            uncommonPotions.add(List.of(
                    new LiquidMemories().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new LiquidMemories().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new LiquidMemories().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new LiquidMemories().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            uncommonPotions.add(List.of(
                    new RegenPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new RegenPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new RegenPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new RegenPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            rarePotions.add(List.of(
                    new CultistPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new CultistPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new CultistPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new CultistPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            rarePotions.add(List.of(
                    new EntropicBrew(possibleGeneratedPotions).setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new EntropicBrew(possibleGeneratedPotions).setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new EntropicBrew(possibleGeneratedPotions).setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new EntropicBrew(possibleGeneratedPotions).setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            rarePotions.add(List.of(
                    new FairyInABottle().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new FairyInABottle().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new FairyInABottle().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new FairyInABottle().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            rarePotions.add(List.of(
                    new SmokeBomb().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                    new SmokeBomb().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                    new SmokeBomb().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                    new SmokeBomb().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
            ));
            if ((possibleGeneratedPotions & SNECKO_OIL) != 0) {
                rarePotions.add(List.of(
                        new SneckoOil().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new SneckoOil().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new SneckoOil().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new SneckoOil().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
            } else {
                commonPotions.add(List.of(
                        new EmptyPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new EmptyPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
            }
            if (character == CharacterEnum.IRONCLAD) {
                commonPotions.add(List.of(
                        new Potion.BloodPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new Potion.BloodPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new Potion.BloodPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new Potion.BloodPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
                uncommonPotions.add(List.of(
                        new Elixir().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new Elixir().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new Elixir().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new Elixir().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
                rarePotions.add(List.of(
                        new HeartOfIron().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new HeartOfIron().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new HeartOfIron().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new HeartOfIron().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
            } else if (character == CharacterEnum.SILENT) {
                commonPotions.add(List.of(
                        new Potion.PoisonPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new Potion.PoisonPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new Potion.PoisonPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new Potion.PoisonPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
                uncommonPotions.add(List.of(
                        new CunningPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new CunningPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new CunningPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new CunningPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
                rarePotions.add(List.of(
                        new GhostInAJar().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new GhostInAJar().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new GhostInAJar().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new GhostInAJar().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
            } else if (character == CharacterEnum.DEFECT) {
                commonPotions.add(List.of(
                        new Potion.FocusPotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new Potion.FocusPotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new Potion.FocusPotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new Potion.FocusPotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
                uncommonPotions.add(List.of(
                        new PotionOfCapacity().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new PotionOfCapacity().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new PotionOfCapacity().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new PotionOfCapacity().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
                uncommonPotions.add(List.of(
                        new EssenceOfDarkness().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new EssenceOfDarkness().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new EssenceOfDarkness().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new EssenceOfDarkness().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
            } else if (character == CharacterEnum.WATCHER) {
                commonPotions.add(List.of(
                        new BottledMiracle().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new BottledMiracle().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new BottledMiracle().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new BottledMiracle().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
                uncommonPotions.add(List.of(
                        new StancePotion().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new StancePotion().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new StancePotion().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new StancePotion().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
                rarePotions.add(List.of(
                        new Ambrosia().setIsGenerated(true, 0).setBasePenaltyRatio(basePenaltyRatio),
                        new Ambrosia().setIsGenerated(true, 1).setBasePenaltyRatio(basePenaltyRatio),
                        new Ambrosia().setIsGenerated(true, 2).setBasePenaltyRatio(basePenaltyRatio),
                        new Ambrosia().setIsGenerated(true, 3).setBasePenaltyRatio(basePenaltyRatio)
                ));
            }
        }
    }

    // Ghost in a Jar (Rare)
    //   Effect: Gain 1 ( 2) Intangible.
    public static class GhostInAJar extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            state.getCounterForWrite()[state.properties.intangibleCounterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerIntangibleCounter();
        }
    }

    public static class EmptyPotion extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Elixir (Uncommon)
    //   Effect: Exhaust any number of cards in your hand.
    public static class Elixir extends Potion {
        public Elixir() {
            entityProperty.selectFromHand = true;
        }

        @Override public GameActionCtx use(GameState state, int idx) {
            if (idx >= 0 && idx < state.properties.cardDict.length) {
                state.exhaustCardFromHandByPosition(idx, true);
                return GameActionCtx.SELECT_CARD_HAND;
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Heart of Iron (Rare)
    //   Effect: Gain 6 ( 12) Metallicize.
    public static class HeartOfIron extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            int metallicizeAmount = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 12 : 6;
            state.getCounterForWrite()[state.properties.metallicizeCounterIdx] += metallicizeAmount;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerMetallicizeCounter();
        }
    }

    // Bottled Miracle (Common)
    //   Effect: Add 2 ( 4) Miracles to your hand.
    public static class BottledMiracle extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            int miracleCount = state.properties.sacredBark != null && state.properties.sacredBark.isRelicEnabledInScenario(state) ? 6 : 3;
            for (int i = 0; i < miracleCount; i++) {
                state.addCardToHand(state.createCard(generatedCardIdx));
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            return List.of(new CardColorless.Miracle());
        }
    }

    // Ambrosia (Rare)
    //   Effect: Enter Divinity.
    public static class Ambrosia extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            state.changeStance(com.alphaStS.enums.Stance.DIVINITY);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Stance Potion (Uncommon)
    //   Effect: Enter Calm or Wrath.
    public static class StancePotion extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            state.setSelect1OutOf3Idxes(
                generatedCardIdxes[0],
                generatedCardIdxes[1],
                -1
            );
            return GameActionCtx.SELECT_CARD_1_OUT_OF_MANY;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            return List.of(
                new com.alphaStS.card.CardOther.EnterCalm(),
                new com.alphaStS.card.CardOther.EnterWrath()
            );
        }
    }

    public static class FruitJuice extends Potion {
        @Override public GameActionCtx use(GameState state, int idx) {
            state.getPlayerForWrite().setInBattleMaxHealth(state.getPlayerForRead().getInBattleMaxHealth() + 5);
            state.getPlayerForWrite().heal(5);
            return GameActionCtx.PLAY_CARD;
        }
    }
}
