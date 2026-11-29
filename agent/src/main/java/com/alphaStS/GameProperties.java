package com.alphaStS;

import com.alphaStS.card.Card;
import com.alphaStS.card.CardFool;
import com.alphaStS.enemy.EnemyEncounter;
import com.alphaStS.enemy.EnemyList;
import com.alphaStS.enemy.EnemyReadOnly;
import com.alphaStS.entity.Potion;
import com.alphaStS.entity.Relic;
import com.alphaStS.entity.Relic2;
import com.alphaStS.enums.CharacterEnum;
import com.alphaStS.eventHandler.GameEventCardHandler;
import com.alphaStS.eventHandler.GameEventEnemyDebuffHandler;
import com.alphaStS.eventHandler.GameEventEnemyHandler;
import com.alphaStS.eventHandler.GameEventHandler;
import com.alphaStS.eventHandler.GameEventMelodyGainHandler;
import com.alphaStS.eventHandler.OnCardCreationHandler;
import com.alphaStS.eventHandler.OnDamageHandler;
import com.alphaStS.eventHandler.OnEnergySpendHandler;
import com.alphaStS.eventHandler.OnOtsyDamageHandler;
import com.alphaStS.eventHandler.OnStarChangeHandler;
import com.alphaStS.gameAction.GameAction;
import com.alphaStS.random.RandomGen;
import com.alphaStS.test.TestReplayEvent;
import com.alphaStS.utils.CounterStat;
import com.alphaStS.utils.Tuple;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Function;

public class GameProperties implements Cloneable {
    // MCTS/Training/Playing etc. specific variables
    public boolean testNewFeature = true;
    public boolean multithreadedMTCS;
    public boolean testingReplayMode;
    public Queue<TestReplayEvent> replayEventQueue;
    public boolean doingComparison;
    public boolean curriculumTraining;
    public boolean isTraining;
    public int difficultyChosen;
    public MCTS currentMCTS;
    public RandomGen random;
    public RandomGen realMoveRandomGen;
    public boolean makingRealMove;
    public boolean isInteractive;
    public boolean stateDescOn;
    public double cpuct = 0.1;
    public float maxPossibleRealTurnsLeft = 50.0f;

    // General 
    public CharacterEnum character;
    public Card[] cardDict;
    public int realCardsLen; // not including CardTmpCostChange (e.g. from liquid memory)
    public int[] cardIdxToNNCardIdx;
    public int[] NNCardIdxtoCardIdx;
    public int NNCardIdxLen;
    public int NNRealCardIdxLen;
    public List<PhantomCardGroup> phantomCardsGroups;
    public int[] cardToPhantomCardsGroupsIdx;
    public int[] phantomCardToPhantomCardsGroupsIdx;
    public int playCardActionCtxPolicyLen;
    public List<Relic> relics;
    // defect specific
    public int maxNumOfOrbs;
    public EntityProperty anyEntityProperty = new EntityProperty();
    public int arrowCounterIdx = -1;
    public int quietusCounterIdx = -1;
    public int aimCounterIdx = -1;
    public int stretchCounterIdx = -1;
    public int sadnessCreatedCounterIdx = -1;
    public EnemyList originalEnemies;
    public int maxNumOfActions;
    public int policyLen;
    public GameAction[][] actionsByCtx;
    public GameStateRandomization preBattleRandomization;
    public GameStateRandomization preBattleScenarios;
    public GameStateRandomization preBattleScenariosBackup;
    public GameStateRandomization randomization;
    public GameStateRandomization.EnemyHealthRandomization enemyHealthRandomization;
    public List<Map.Entry<Integer, GameStateRandomization.Info>> preBattleGameScenariosList;

    // Potion related
    public List<Potion> potions;
    public int numOfPotionSlots = 2;
    public Potion.PotionGenerator potionsGenerator;
    public List<Integer> alchemizeCardIdxes;
    public int nonGeneratedPotionsLength;
    public int[][] potionsScenarios;
    public double alchemizeMult = 1.25;

    // misc
    public boolean previousCardPlayTracking;
    public List<Relic> startOfBattleActions;
    public List<List<String>> perScenarioCommands;
    public ConcurrentMap<GameState, Tuple<double[], double[]>> biasedCognitionLimitCache = new ConcurrentHashMap<>();
    public boolean biasedCognitionLimitSet;
    public int biasedCognitionLimitUsed;
    public double[] biasedCognitionLimitDistribution;
    public int incenseBurnerRewardType = -1;
    public int inputLen;
    public NNInputSchema nnInputProperties;
    public int extraOutputLen;
    public int v_total_len;
    public boolean cardInDiscardInNNInput;
    public boolean discard0CardOrderMatters;
    public int discardOrderMaxKeepTrackIn10s; // currently, those are sent manually in all or one
    public int discardOrder0CardMaxCopies;
    public int discardOrder0CostNumber;
    public int[] discardOrder0CardReverseIdx;
    public List<EnemyEncounter> enemiesEncounters;
    public Function<GameState, GameState> switchBattleHandler;
    public GameState originalGameState;
    public boolean isHeartGauntlet;
    public int[] astrolabeCardsTransformed;
    public int[] pandorasBoxCardsTransformed;
    public int maxFranticEscapeEnergyCost = 5;
    public boolean inMCTSSearch;

    // set in GameStateBuilder: this turns off certain card generation that would significantly bloat network size
    // sometimes the deck is so strong it doesn't matter, or the relative strength of card picks doesn't change
    public final static int GENERATE_CARD_DISCOVERY = 1;
    public final static int GENERATE_CARD_METAMORPHOSIS = 1 << 1;
    public final static int GENERATE_CARD_CHRYSALIS = 1 << 2;
    public final static int GENERATE_CARD_MADNESS = 1 << 3;
    public final static int GENERATE_CARD_ENLIGHTENMENT = 1 << 4;
    public final static int GENERATE_CARD_TRANSMUTATION = 1 << 5;
    public final static int GENERATE_CARD_INFERNAL_BLADE = 1 << 6;
    public final static int GENERATE_CARD_RAMPAGE_UPGRADE = 1 << 7;
    public final static int GENERATE_CARD_ARMANENT = 1 << 8;
    public final static int GENERATE_CARD_APOTHEOSIS = 1 << 9;
    public final static int GENERATE_CARD_SEARING_BLOW_UPGRADE = 1 << 10;
    public final static int GENERATE_CARD_DRAIN_POWER = 1 << 11;
    public final static int GENERATE_CARD_SPLASH = 1 << 12;
    public final static int GENERATE_CARD_CALAMITY = 1 << 13;
    public final static int GENERATE_CARD_COLORLESS = 1 << 14;
    public final static int GENERATE_CARD_ENTROPY = 1 << 15;
    public final static int GENERATE_CARD_MAD_SCIENCE_CHAOS = 1 << 16;
    public final static int GENERATE_CARD_MAD_SCIENCE_IMPROVEMENT = 1 << 17;
    public final static int GENERATE_CARD_JACKPOT = 1 << 18;
    public final static int GENERATE_CARD_UPGRADED_COLORLESS = 1 << 19;
    public final static int GENERATE_CARD_LOVERS = 1 << 20;
    public final static int GENERATE_CARD_ALL_COLORLESS = GENERATE_CARD_COLORLESS | GENERATE_CARD_UPGRADED_COLORLESS | GENERATE_CARD_DISCOVERY | GENERATE_CARD_METAMORPHOSIS | GENERATE_CARD_CHRYSALIS | GENERATE_CARD_MADNESS | GENERATE_CARD_ENLIGHTENMENT | GENERATE_CARD_APOTHEOSIS;
    public int generateCardOptions;
    // global limits and rewards
    // SORTED BLOCK START
    public static int kinglyPPunchLimit = 45;
    public static int kinglyPunchLimit = 30;
    public static int maxClawDamage = 20;
    public static int maxMaulDamage = 20;
    public static int maxMomentumGained = 50;
    public static int maxThrashDamage = 100;
    // SORTED BLOCK END

    // system card indexes
    // SORTED BLOCK START
    public boolean[] healCardsBooleanArr;
    public int[] astrolabeCardsIdxes;
    public int[] boundCardIdxes;
    public int[] boundCardReverseIdxes;
    public int[] cardRewardIdxes;
    public int[] discardIdxes; // cards that can change in number of copies during a fight
    public int[] discardReverseIdxes;
    public int[] healCardsIdxes;
    public int[] perm0CostCardTransformIdxes;
    public int[] permSlyTransformIdxes;
    public int[] select1OutOf3CardsIdxes;
    public int[] select1OutOf3CardsReverseIdxes;
    public int[] temporaryDowngradeIdxes;
    public int[] temporaryDowngradeReverseIdxes;
    public int[] tmp0CostCardTransformIdxes;
    public int[] tmpModifiedCardReverseTransformIdxes;
    public int[] tmpSlyTransformIdxes;
    public int[] upgradeIdxes;
    public SneckoGroup[] sneckoGroups;
    // SORTED BLOCK END
    // individual cards indexes
    // SORTED BLOCK START
    public boolean[] isStrikeCard;
    public int apotheosisCardIdx = -1;
    public int apotheosisPCardIdx = -1;
    public int chainsOfBindingCounterIdx = -1;
    public int echoFormCardIdx = -1;
    public int echoFormPCardIdx = -1;
    public int enthralledCardIdx = -1;
    public int entropyCardIdx = -1;
    public int foresightCardIdx = -1;
    public int foregoneConclusionCardIdx = -1;
    public int gamblingChipsCardIdx = -1;
    public int knowledgeDemonChoiceCardIdx = -1;
    public int knowledgeDemonDominionChoiceCardIdx = -1;
    public Relic2.DreadKnowledgeDemonDominionRelic knowledgeDemonDominion = null;
    public int nilroysCodexHelperCardIdx = -1;
    public int normalityCardIdx = -1;
    public int sovereignBladeCardIdx = -1;
    public int toolsOfTheTradeCardIdx = -1;
    public int toastyMittensCardIdx = -1;
    public int tyrannyCardIdx = -1;
    public int wellLaidPlansCardIdx = -1;
    public int[] bloodForBloodPTransformIndexes;
    public int[] bloodForBloodTransformIndexes;
    public int[] clawAfterPlayTransformIndexes;
    public int[] clawPAfterPlayTransformIndexes;
    public int[] clawPTransformIndexes;
    public int[] clawTransformIndexes;
    public int[] forceFieldPTransformIndexes;
    public int[] forceFieldTransformIndexes;
    public int[] glassKnifePTransformIndexes;
    public int[] glassKnifeTransformIndexes;
    public int[] kinglyKickPTransformIndexes;
    public int[] kinglyKickTransformIndexes;
    public int[] kinglyPPunchTransformIndexes;
    public int[] kinglyPunchTransformIndexes;
    public int[] masterfulStabPTransformIndexes;
    public int[] masterfulStabTransformIndexes;
    public int[] maulAfterPlayTransformIndexes;
    public int[] maulPAfterPlayTransformIndexes;
    public int[] maulPTransformIndexes;
    public int[] maulTransformIndexes;
    public int[] moddedTransformIndexes;
    public int[] momentumStrikeTransformIndexes;
    public int[] nilroysCodexIdxes;
    public int[] pandorasBoxCardsIdxes;
    public int[] perseverancePTransformIndexes;
    public int[] perseveranceTransformIndexes;
    public int[] rampage2TransformIndexes;
    public int[] rampageP2TransformIndexes;
    public int[] rampagePTransformIndexes;
    public int[] rampageTransformIndexes;
    public int[] sandsOfTimePTransformIndexes;
    public int[] sandsOfTimeTransformIndexes;
    public int[] shivUpgradeIdxes;
    public int[] steamBarrierPTransformIndexes;
    public int[] steamBarrierTransformIndexes;
    public int[] streamlineIndexes;
    public int[] streamlinePIndexes;
    public int[] upMySleeveIndexes;
    public int[] upMySleeveIndexesP;
    public int[] windmillStrikePTransformIndexes;
    public int[] windmillStrikeTransformIndexes;
    // SORTED BLOCK END

    // cached counter indexes
    // SORTED BLOCK START
    public int accelerantCounterIdx = -1;
    public int accuracyCounterIdx = -1;
    public int aeonglassWitherCounterIdx = -1;
    public int attacksPlayedThisTurnCounterIdx = -1;
    public int beatDownCounterIdx = -1;
    public int beatingRemnantCounterIdx = -1;
    public int biasedCognitionLimitCounterIdx = -1;
    public int blizzardCounterIdx = -1;
    public int blockNextNextTurnCounterIdx = -1;
    public int blockNextTurnCounterIdx = -1;
    public int bloodForBloodCounterIdx = -1;
    public int blurCounterIdx = -1;
    public int borrowedTimeCounterIdx = -1;
    public int brillianceCounterIdx = -1;
    public int brilliantScarfCounterIdx = -1;
    public int bufferCounterIdx = -1;
    public int cardsDrawnThisCombatCounterIdx = -1;
    public int cardsPlayedThisTurnCounterIdx = -1;
    public int catastropheCounterIdx = -1;
    public int constrictedCounterIdx = -1;
    public int corrosiveWaveCounterIdx = -1;
    public int crueltyCounterIdx = -1;
    public int encoreCounterIdx = -1;
    public int explosiveArrowsCounterIdx = -1;
    public int honingCounterIdx = -1;
    public int choChorusCounterIdx = -1;
    public int kiVerseCounterIdx = -1;
    public int serratedArrowsCounterIdx = -1;
    public int tuneCounterIdx = -1;
    public int currentGoldCounterIdx = -1;
    public int currentFloorCounterIdx = -1;
    public int startOfCombatGoldCounterIdx = -1;
    public int decisionsDecisionsCounterIdx = -1;
    public int disintegrationCounterIdx = -1;
    public int doomPerTurnCounterIdx = -1;
    public int drawNextTurnCounterIdx = -1;
    public int drawReductionCounterIdx = -1;
    public int echoFormCounterIdx = -1;
    public int electrodynamicsCounterIdx = -1;
    public int establishmentCounterIdx = -1;
    public int envenomCounterIdx = -1;
    public int entropyCounterIdx = -1;
    public int eviscerateCounterIdx = -1;
    public int exhaustedThisTurnCounterIdx = -1;
    public int fanOfKnivesCounterIdx = -1;
    public int fastenCounterIdx = -1;
    public int feedCounterIdx = -1;
    public int feralCounterIdx = -1;
    public int forceFieldCounterIdx = -1;
    public int foresightCounterIdx = -1;
    public int foregoneConclusionCounterIdx = -1;
    public int forgeCounterIdx = -1;
    public int geneticAlgorithmCounterIdx = -1;
    public int gigantificationCounterIdx = -1;
    public int happyFlowerCounterIdx = -1;
    public int havocCounterIdx = -1;
    public int hoveringKiteCounterIdx = -1;
    public int incenseBurnerCounterIdx = -1;
    public int inkBottleCounterIdx = -1;
    public int inserterCounterIdx = -1;
    public int intangibleCounterIdx = -1;
    public int isPlayerTurnCounterIdx = -1;
    public int iterationCounterIdx = -1;
    public int lethalityCounterIdx = -1;
    public int loopCounterIdx = -1;
    public int loseDexterityPerTurnCounterIdx = -1;
    public int loseEnergyPerTurnCounterIdx = -1;
    public int loseFocusPerTurnCounterIdx = -1;
    public int madScienceCuriousCounterIdx = -1;
    public int mantraCounterIdx = -1;
    public int mindRotCounterIdx = -1;
    public int metallicizeCounterIdx = -1;
    public int metronomeCounterIdx = -1;
    public int nextEtherealCostZeroCounterIdx = -1;
    public int noMoreBlockFromCardsCounterIdx = -1;
    public int normalityCounterIdx = -1;
    public int nostalgiaCounterIdx = -1;
    public int nunchakuCounterIdx = -1;
    public int otsyAttackedThisTurnCounterIdx = -1;
    public int otsyDamageBonusCounterIdx = -1;
    public int otsyHPCounterIdx = -1;
    public int otsyMaxHPCounterIdx = -1;
    public int paelsLegionCounterIdx = -1;
    public int penNibCounterIdx = -1;
    public int pendulumCounterIdx = -1;
    public int phantasmalKillerCounterIdx = -1;
    public int phantomBladesCounterIdx = -1;
    public int platedArmorCounterIdx = -1;
    public int platingCounterIdx = -1;
    public int playCardOnTopOfDeckCounterIdx = -1;
    public int playerDoomCounterIdx = -1;
    public int reboundCounterIdx = -1;
    public int reflectCounterIdx = -1;
    public int regenerationCounterIdx = -1;
    public int retainHandCounterIdx = -1;
    public int ritualDaggerCounterIdx = -1;
    public int sadisticNatureCounterIdx = -1;
    public int sandpitCounterIdx = -1;
    public int scrollOfBitingCounterIdx = -1;
    public int selfRepairCounterIdx = -1;
    public int shadowStepCounterIdx = -1;
    public int shadowmeldCounterIdx = -1;
    public int skillsPlayedThisTurnCounterIdx = -1;
    public int slothCounterIdx = -1;
    public int sneakyStrikeCounterIdx = -1;
    public int sneckoDebuffCounterIdx = -1;
    public int starNextTurnCounterIdx = -1;
    public int sundialCounterIdx = -1;
    public int surroundedEnemiesFacingCounterIdx = -1;
    public int swivelCounterIdx = -1;
    public int synthesisCounterIdx = -1;
    public int tenderCounterIdx = -1;
    public int thunderDamageCounterIdx = -1;
    public int thunderStrikeCounterIdx = -1;
    public int timeEaterCounterIdx = -1;
    public int toolsOfTheTradeCounterIdx = -1;
    public int trackingCounterIdx = -1;
    public int tyrannyCounterIdx = -1;
    public int unmovableCounterIdx = -1;
    public int unrelentingCounterIdx = -1;
    public int vambraceCounterIdx = -1;
    public int velvetChokerCounterIdx = -1;
    public int vigorCounterIdx = -1;
    public int voidFormCounterIdx = -1;
    public int wellLaidPlans2CounterIdx = -1;
    public int wellLaidPlansCounterIdx = -1;
    public int wuppyHPCounterIdx = -1;
    // SORTED BLOCK END

    // SORTED BLOCK START
    public Relic beatingRemnant = null;
    public Relic bigMushroom = null;
    public Relic birdFacedUrn = null;
    public Relic blackBlood = null;
    public Relic bloodVial = null;
    public Relic bloodyIdol = null;
    public Relic blueCandle = null;
    public Relic boot = null;
    public Relic burningBlood = null;
    public Relic calipers = null;
    public Relic championBelt = null;
    public Relic chemicalX = null;
    public Relic2.ChoicesParadox choicesParadox = null;
    public Relic2.ConductorsBaton conductorsBaton = null;
    public Relic deadBranch = null;
    public Relic diamondDiadem = null;
    public Relic dreadMode = null;
    public Relic mightyWings = null;
    public Relic enableSL = null;
    public Relic fiddle = null;
    public Relic frozenEye = null;
    public Relic ginger = null;
    public Relic goldPlatedCables = null;
    public Relic goldenEye = null;
    public Relic handDrill = null;
    public Relic2.HeftyTablet heftyTablet = null;
    public Relic hoveringKite = null;
    public Relic iceCream = null;
    public Relic infusedCore = null;
    public Relic magicFlower = null;
    public Relic markOfTheBloom = null;
    public Relic meatOnTheBone = null;
    public Relic medicalKit = null;
    public Relic miniatureCannon = null;
    public Relic mysticLighter = null;
    public Relic nilrysCodex = null;
    public Relic oddMushroom = null;
    public Relic paelsLegion = null;
    public Relic paperKrane = null;
    public Relic paperPhrog = null;
    public Relic razorTooth = null;
    public Relic ruinedHelmet = null;
    public Relic runicDome = null;
    public Relic runicPyramid = null;
    public Relic sacredBark = null;
    public Relic sneckoEye = null;
    public Relic sneckoSkull = null;
    public Relic spikedGauntlets = null;
    public Relic strangeSpoon = null;
    public Relic strikeDummy = null;
    public Relic strikeDummyQQQ = null;
    public Relic sturdyClamp = null;
    public Relic tingsha = null;
    public Relic toolbox = null;
    public Relic2.ToastyMittens toastyMittens = null;
    public Relic torii = null;
    public Relic toughBandages = null;
    public Relic toyOrnithopter = null;
    public Relic tungstenRod = null;
    public Relic turnip = null;
    public Relic unceasingTop = null;
    public Relic undyingSigil = null;
    public Relic unsettlingLamp = null;
    public Relic vambrace = null;
    public Relic violetLotus = null;
    public Relic vitruvianMinion = null;
    public Relic wristBlade = null;
    public Relic2.Wuppy wuppy = null;
    // SORTED BLOCK END

    public boolean isRunicDomeEnabled(GameState state) {
        return runicDome != null && runicDome.isRelicEnabledInScenario(state);
    }

    public boolean isDreadModeEnabled(GameState state) {
        return dreadMode != null && dreadMode.isRelicEnabledInScenario(state);
    }

    // cached V Extra indices for training targets
    public int fightProgressVExtraIdx = -1;
    public int turnsLeftVExtraIdx = -1;
    public int zeroDmgProbVExtraIdx = -1;
    public int goldRewardVExtraIdx = -1;
    public int alchemizeVExtraIdx = -1;
    public int[] potionsVExtraIdx;
    public CombatExtraReward combatExtraReward = new CombatExtraReward();

    // ***************************************************************************************************************
    // ************************************************* Main ********************************************************
    // ***************************************************************************************************************

    public void setupEntityProperties(
            java.util.List<com.alphaStS.card.Card> cards,
            java.util.List<Relic> relics,
            java.util.List<Potion> potions,
            java.util.List<? extends com.alphaStS.enemy.EnemyReadOnly> enemies,
            boolean playerHasArtifact) {
        anyEntityProperty = new EntityProperty();
        if (playerHasArtifact) anyEntityProperty.changePlayerArtifact = true;
        for (var c : cards)   anyEntityProperty.mergeFrom(c.entityProperty);
        for (var r : relics)  anyEntityProperty.mergeFrom(r.entityProperty);
        for (var p : potions) anyEntityProperty.mergeFrom(p.entityProperty);
        for (var e : enemies) anyEntityProperty.mergeFrom(e.properties.entityProperty);
    }

    public GameProperties clone() {
        try {
            return (GameProperties) super.clone();
        } catch (CloneNotSupportedException e) {
            throw new RuntimeException(e);
        }
    }

    public GameProperties() {
        random = new RandomGen.RandomGenPlain();
    }

    public int findCardIndex(Card card) {
        for (int i = 0; i < cardDict.length; i++) {
            if (cardDict[i].equals(card)) {
                return i;
            }
        }
        return -1;
    }

    public Map<Class<?>, int[]> cardIndexCache = new HashMap<>();

    public int[] findCardIndex(Class<?> cardClass) {
        int[] cached = cardIndexCache.get(cardClass);
        return cached != null ? cached : new int[0];
    }

    public boolean isStS2Character() {
        return character.isSts2;
    }

    // ***************************************************************************************************************
    // *************************** Counters/Training Target/NN Input Registration ************************************
    // ***************************************************************************************************************

    public interface CounterRegistrant {
        void setCounterIdx(GameProperties gameProperties, int idx);
        int getCounterIdx(GameProperties gameProperties);
        default CounterStat getCounterStat() {
            return null;
        }
    }

    public static class LocalCounterRegistrant implements CounterRegistrant {
        private int idx = -1;

        @Override public int getCounterIdx(GameProperties gp) { return idx; }
        @Override public void setCounterIdx(GameProperties gp, int i) { idx = i; }
    }

    public interface TrainingTargetRegistrant {
        void setVExtraIdx(GameProperties properties, int idx);
    }

    public interface NetworkInputHandler {
        int addToInput(GameState state, float[] input, int idx);
        int getInputLenDelta();
        default String getDisplayString(GameState state) { return null; }
        default void onRegister(int counterIdx) { }
    }

    public Map<String, List<CounterRegistrant>> counterRegistrants = new HashMap<>();
    public Map<String, Boolean> persistAcrossBattleCounterRegistrants = new HashMap<>();
    Map<String, Integer> counterIdx = new HashMap<>();
    Map<String, Integer> counterLens = new HashMap<>();
    Map<String, NetworkInputHandler> counterHandlerMap = new HashMap<>();
    Map<String, NetworkInputHandler> nnInputHandlerMap = new HashMap<>();
    NetworkInputHandler[] nnInputHandlers;
    String[] nnInputHandlersName;

    public void addNNInputHandler(String name, NetworkInputHandler handler) {
        nnInputHandlerMap.putIfAbsent(name, handler);
    }

    public void registerCounter(String name, CounterRegistrant registrant, int counterLen, NetworkInputHandler handler, boolean persistAcrossBattle) {
        var registrants = counterRegistrants.computeIfAbsent(name, k -> new ArrayList<>());
        registrants.add(registrant);
        counterLens.putIfAbsent(name, counterLen);
        if (handler != null) {
            counterHandlerMap.putIfAbsent(name, handler);
        }
        if (persistAcrossBattle) {
            persistAcrossBattleCounterRegistrants.putIfAbsent(name, true);
        }
    }

    public void registerCounter(String name, CounterRegistrant registrant, int counterLen, NetworkInputHandler handler) {
        registerCounter(name, registrant, counterLen, handler, false);
    }

    public void registerCounter(String name, CounterRegistrant registrant, NetworkInputHandler handler, boolean persistAcrossBattle) {
        registerCounter(name, registrant, 1, handler, persistAcrossBattle);
    }

    public void registerCounter(String name, CounterRegistrant registrant, NetworkInputHandler handler) {
        registerCounter(name, registrant, 1, handler, false);
    }

    public void registerEnergyNextTurnCounter(GameState state, CounterRegistrant registrant) {
        registerCounter("EnergyNextTurn", registrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[registrant.getCounterIdx(state.properties)] / 15.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }
        });
        addStartOfTurnHandler("EnergyNextTurn", new GameEventHandler() {
            @Override public void handle(GameState state) {
                int cIdx = registrant.getCounterIdx(state.properties);
                if (state.getCounterForRead()[cIdx] > 0) {
                    state.gainEnergy(state.getCounterForRead()[cIdx]);
                    state.getCounterForWrite()[cIdx] = 0;
                }
            }
        });
    }

    public void registerSummonNextTurnCounter(GameState state, CounterRegistrant registrant) {
        registerCounter("SummonNextTurn", registrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[registrant.getCounterIdx(state.properties)] / 15.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }
        });
        addStartOfTurnHandler("SummonNextTurn", new GameEventHandler() {
            @Override public void handle(GameState state) {
                int cIdx = registrant.getCounterIdx(state.properties);
                if (state.getCounterForRead()[cIdx] > 0) {
                    state.summon(state.getCounterForRead()[cIdx]);
                    state.getCounterForWrite()[cIdx] = 0;
                }
            }
        });
    }

    public void registerDrawNextTurnCounter(CounterRegistrant registrant) {
        registerCounter("DrawNextTurn", registrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[registrant.getCounterIdx(state.properties)] / 5.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }

            @Override public void onRegister(int counterIdx) {
                drawNextTurnCounterIdx = counterIdx;
            }
        });
        addStartOfTurnHandler("DrawNextTurn", new GameEventHandler() {
            @Override public void handle(GameState state) {
                int cIdx = registrant.getCounterIdx(state.properties);
                if (state.getCounterForRead()[cIdx] > 0) {
                    state.draw(state.getCounterForRead()[cIdx]);
                    state.getCounterForWrite()[cIdx] = 0;
                }
            }
        });
    }

    public void registerStarNextTurnCounter(CounterRegistrant registrant) {
        registerCounter("StarNextTurn", registrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[registrant.getCounterIdx(state.properties)] / 5.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }

            @Override public void onRegister(int counterIdx) {
                starNextTurnCounterIdx = counterIdx;
            }
        });
        addStartOfTurnHandler("StarNextTurn", new GameEventHandler() {
            @Override public void handle(GameState state) {
                int cIdx = registrant.getCounterIdx(state.properties);
                if (state.getCounterForRead()[cIdx] > 0) {
                    state.gainStar(state.getCounterForRead()[cIdx]);
                    state.getCounterForWrite()[cIdx] = 0;
                }
            }
        });
    }

    public void registerNextTurnDoubleAttackCounter(GameState state2, CounterRegistrant registrant, String name, java.util.function.IntConsumer onRegister) {
        registerCounter(name, registrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                int cIdx = registrant.getCounterIdx(state.properties);
                input[idx] = (state.getCounterForRead()[cIdx] >> 8) / 10.0f;
                input[idx + 1] = (state.getCounterForRead()[cIdx] & 0xFF) / 2.0f;
                return idx + 2;
            }

            @Override public int getInputLenDelta() {
                return 2;
            }

            @Override public void onRegister(int cIdx) {
                if (onRegister != null) onRegister.accept(cIdx);
            }
        });
        addEndOfTurnHandler(name, new GameEventHandler() {
            @Override public void handle(GameState state) {
                int cIdx = registrant.getCounterIdx(state.properties);
                if ((state.getCounterForRead()[cIdx] & 0xFF) > 0) {
                    state.getCounterForWrite()[cIdx]--;
                }
            }
        });
        addStartOfTurnHandler(name, new GameEventHandler() {
            @Override public void handle(GameState state) {
                int cIdx = registrant.getCounterIdx(state.properties);
                if ((state.getCounterForRead()[cIdx] >> 8) > 0) {
                    state.getCounterForWrite()[cIdx] -= 1 << 8;
                    state.getCounterForWrite()[cIdx]++;
                }
            }
        });
    }

    public boolean hasCounter(String name) {
        return counterRegistrants.get(name) != null;
    }

    public int getCounterIdx(String name) {
        return counterIdx.get(name);
    }

    public static final class CounterInfo {
        public String name;
        public int idx;
        public int length;
        public NetworkInputHandler handler;
        public boolean persistAcrossBattle;
    }

    public CounterInfo[] counterInfos;
    public boolean atLeastOneCounterHasNNHandler;
    int counterLength;

    public void compileCounterInfo() {
        var names = counterRegistrants.keySet().stream().sorted().toList();
        counterInfos = new CounterInfo[names.size()];
        counterLength = 0;
        for (int i = 0; i < names.size(); i++) {
            var name = names.get(i);
            counterInfos[i] = new CounterInfo();
            counterInfos[i].name = name;
            counterInfos[i].idx = counterLength;
            counterInfos[i].length = counterLens.get(name);
            counterInfos[i].handler = counterHandlerMap.get(name);
            counterInfos[i].persistAcrossBattle = persistAcrossBattleCounterRegistrants.getOrDefault(name, false);
            for (CounterRegistrant registrant : counterRegistrants.get(name)) {
                registrant.setCounterIdx(this, counterInfos[i].idx);
            }
            counterIdx.put(name, counterInfos[i].idx);
            if (counterInfos[i].handler != null) {
                atLeastOneCounterHasNNHandler = true;
                counterInfos[i].handler.onRegister(counterLength);
            }
            counterLength += counterInfos[i].length;
        }

        nnInputHandlers = new NetworkInputHandler[nnInputHandlerMap.size()];
        names = nnInputHandlerMap.keySet().stream().sorted().toList();
        nnInputHandlersName = names.toArray(new String[] {});
        for (int i = 0; i < nnInputHandlersName.length; i++) {
            nnInputHandlers[i] = nnInputHandlerMap.get(nnInputHandlersName[i]);
            nnInputHandlers[i].onRegister(i);
        }
    }

    Map<String, TrainingTarget> trainingTargetsMap = new HashMap<>();
    Map<String, TrainingTargetRegistrant> trainingTargetsRegistrantMap = new HashMap<>();
    Map<Integer, Tuple<String, Integer>> trainingTargetsRegistrantVIdxMap = new HashMap<>();
    public List<TrainingTarget> extraTrainingTargets = new ArrayList<>();
    public List<String> extraTrainingTargetsLabel = new ArrayList<>();


    public void addExtraTrainingTarget(String targetId, TrainingTargetRegistrant registrant, TrainingTarget target) {
        if (trainingTargetsMap.get(targetId) == null) {
            trainingTargetsMap.put(targetId, target);
            trainingTargetsRegistrantMap.put(targetId, registrant);
        }
    }

    public void compileExtraTrainingTarget() {
        var registrants = trainingTargetsRegistrantMap.entrySet().stream().sorted(Map.Entry.comparingByKey()).toList();
        for (int i = 0; i < registrants.size(); i++) {
            registrants.get(i).getValue().setVExtraIdx(this, extraOutputLen);
            trainingTargetsRegistrantVIdxMap.put(extraOutputLen, new Tuple<>(registrants.get(i).getKey(), trainingTargetsMap.get(registrants.get(i).getKey()).getNumberOfTargets()));
            extraOutputLen += trainingTargetsMap.get(registrants.get(i).getKey()).getNumberOfTargets();
            extraTrainingTargets.add(trainingTargetsMap.get(registrants.get(i).getKey()));
            extraTrainingTargetsLabel.add(registrants.get(i).getKey());
        }
    }


    // ***************************************************************************************************************
    // ************************************************** Handlers ***************************************************
    // ***************************************************************************************************************

    // event handlers that cards etc. add their effect in
    public Map<String, Object> gameEventHandlers = new HashMap<>();
    GameEventHandler endOfPreBattleHandler;
    public List<GameEventHandler> startOfBattleHandlers = new ArrayList<>();
    public List<GameEventHandler> endOfBattleHandlers = new ArrayList<>();
    public List<GameEventHandler> preStartOfTurnHandlers = new ArrayList<>();
    public List<GameEventHandler> startOfTurnHandlers = new ArrayList<>();
    public List<GameEventHandler> preEndTurnHandlers = new ArrayList<>();
    public List<GameEventHandler> endOfTurnHandlers = new ArrayList<>();
    public List<GameEventHandler> onExhaustHandlers = new ArrayList<>();
    public List<GameEventHandler> onBlockHandlers = new ArrayList<>();
    public List<GameEventMelodyGainHandler> onMelodyGainHandlers = new ArrayList<>();
    public List<GameEventHandler> onShuffleHandlers = new ArrayList<>();
    public List<GameEventHandler> onArrowDislodgeHandlers = new ArrayList<>();
    public List<GameEventHandler> onArrowShotHandlers = new ArrayList<>();
    public List<GameEventHandler> onStanceChangeHandlers = new ArrayList<>();
    public List<GameEventHandler> onScryHandlers = new ArrayList<>();
    public List<GameEventEnemyHandler> onEnemyDeathHandlers = new ArrayList<>();
    public List<GameEventHandler> onOtsyDeathHandlers = new ArrayList<>();
    public List<GameEventHandler> onOtsyAttackHandlers = new ArrayList<>();
    public List<OnOtsyDamageHandler> onOtsyLosesHPHandlers = new ArrayList<>();
    public List<GameEventEnemyDebuffHandler> onEnemyDebuffHandlers = new ArrayList<>();
    public List<OnDamageHandler> onDamageHandlers = new ArrayList<>();
    public List<OnDamageHandler> onHealHandlers = new ArrayList<>();
    public List<GameEventCardHandler> onPreCardPlayedHandlers = new ArrayList<>();
    public List<GameEventCardHandler> onCardPlayedHandlers = new ArrayList<>();
    public List<GameEventCardHandler> onCardDrawnHandlers = new ArrayList<>();
    public List<GameEventCardHandler> onRetainHandlers = new ArrayList<>();
    public List<OnCardCreationHandler> onCardCreationHandlers = new ArrayList<>();
    public List<OnEnergySpendHandler> onEnergySpendHandlers = new ArrayList<>();
    public List<OnStarChangeHandler> onStarChangeHandlers = new ArrayList<>();
    public List<GameEventHandler> onPotionUseHandlers = new ArrayList<>();

    private <T> void addHandler(String key, T handler, List<T> handlerList) {
        if (gameEventHandlers.get(key) == null) {
            gameEventHandlers.put(key, handler);
            handlerList.add(handler);
        }
    }

    public void addStartOfBattleHandler(GameEventHandler handler) {
        startOfBattleHandlers.add(handler);
    }

    public void addStartOfBattleHandler(String handlerName, GameEventHandler handler) {
        addHandler(handlerName + "StartOfBattler", handler, startOfBattleHandlers);
    }

    public void addEndOfBattleHandler(GameEventHandler handler) {
        endOfBattleHandlers.add(handler);
    }

    public void addEndOfBattleHandler(String handlerName, GameEventHandler handler) {
        addHandler(handlerName + "EndOfGame", handler, endOfBattleHandlers);
    }

    public void addStartOfTurnHandler(GameEventHandler handler) {
        startOfTurnHandlers.add(handler);
    }

    public void addStartOfTurnHandler(String handlerName, GameEventHandler handler) {
        addHandler(handlerName + "StartOfTurn", handler, startOfTurnHandlers);
    }

    public void addPreStartOfTurnHandler(GameEventHandler handler) {
        preStartOfTurnHandlers.add(handler);
    }

    public void addPreStartOfTurnHandler(String handlerName, GameEventHandler handler) {
        addHandler(handlerName + "PreStartOfTurn", handler, preStartOfTurnHandlers);
    }

    public void addPreEndOfTurnHandler(GameEventHandler handler) {
        preEndTurnHandlers.add(handler);
    }

    public void addPreEndOfTurnHandler(String handlerName, GameEventHandler handler) {
        addHandler(handlerName + "PreEndOfTurn", handler, preEndTurnHandlers);
    }

    public void addEndOfTurnHandler(GameEventHandler handler) {
        endOfTurnHandlers.add(handler);
    }

    public void addEndOfTurnHandler(String handlerName, GameEventHandler handler) {
        addHandler(handlerName + "EndOfTurn", handler, endOfTurnHandlers);
    }

    public void addOnExhaustHandler(GameEventHandler handler) {
        onExhaustHandlers.add(handler);
    }

    public void addOnExhaustHandler(String handlerName, GameEventHandler handler) {
        addHandler(handlerName + "OnExhaust", handler, onExhaustHandlers);
    }

    public void addOnBlockHandler(GameEventHandler handler) {
        onBlockHandlers.add(handler);
    }

    public void addOnBlockHandler(String handlerName, GameEventHandler handler) {
        addHandler(handlerName + "OnBlock", handler, onBlockHandlers);
    }

    public void addOnMelodyGainHandler(String handlerName, GameEventMelodyGainHandler handler) {
        addHandler(handlerName + "OnMelodyGain", handler, onMelodyGainHandlers);
    }

    public void addOnStanceChangeHandler(GameEventHandler handler) {
        onStanceChangeHandlers.add(handler);
    }

    public void addOnStanceChangeHandler(String handlerName, GameEventHandler handler) {
        addHandler(handlerName + "OnStanceChange", handler, onStanceChangeHandlers);
    }

    public void addOnScryHandler(GameEventHandler handler) {
        onScryHandlers.add(handler);
    }

    public void addOnScryHandler(String handlerName, GameEventHandler handler) {
        addHandler(handlerName + "OnScry", handler, onScryHandlers);
    }

    public void addOnEnemyDeathHandler(GameEventEnemyHandler handler) {
        onEnemyDeathHandlers.add(handler);
    }

    public void addOnEnemyDeathHandler(String handlerName, GameEventEnemyHandler handler) {
        addHandler(handlerName + "OnEnemyDeath", handler, onEnemyDeathHandlers);
    }

    public void addOnOtsyDeathHandler(String handlerName, GameEventHandler handler) {
        addHandler(handlerName + "OnOtsyDeath", handler, onOtsyDeathHandlers);
    }

    public void addOnOtsyAttackHandler(String handlerName, GameEventHandler handler) {
        addHandler(handlerName + "OnOtsyAttack", handler, onOtsyAttackHandlers);
    }

    public void addOnOtsyLosesHPHandler(String handlerName, OnOtsyDamageHandler handler) {
        addHandler(handlerName + "OnOtsyLosesHP", handler, onOtsyLosesHPHandlers);
    }

    public void addOnEnemyDebuffHandler(String handlerName, GameEventEnemyDebuffHandler handler) {
        addHandler(handlerName + "OnEnemyDebuff", handler, onEnemyDebuffHandlers);
    }

    public void addOnDamageHandler(OnDamageHandler handler) {
        onDamageHandlers.add(handler);
    }

    public void addOnDamageHandler(String handlerName, OnDamageHandler handler) {
        addHandler(handlerName + "OnDamage", handler, onDamageHandlers);
    }

    public void addOnHealHandler(OnDamageHandler handler) {
        onHealHandlers.add(handler);
    }

    public void addOnHealHandler(String handlerName, OnDamageHandler handler) {
        addHandler(handlerName + "OnHeal", handler, onHealHandlers);
    }

    public void addOnPreCardPlayedHandler(GameEventCardHandler handler) {
        onPreCardPlayedHandlers.add(handler);
    }

    public void addOnPreCardPlayedHandler(String handlerName, GameEventCardHandler handler) {
        addHandler(handlerName + "OnPreCardPlayed", handler, onPreCardPlayedHandlers);
    }

    public void addOnCardPlayedHandler(GameEventCardHandler handler) {
        onCardPlayedHandlers.add(handler);
    }

    public void addOnCardPlayedHandler(String handlerName, GameEventCardHandler handler) {
        addHandler(handlerName + "OnCardPlayed", handler, onCardPlayedHandlers);
    }

    public void addOnCardDrawnHandler(GameEventCardHandler handler) {
        onCardDrawnHandlers.add(handler);
    }

    public void addOnCardDrawnHandler(String handlerName, GameEventCardHandler handler) {
        addHandler(handlerName + "OnCardDrawn", handler, onCardDrawnHandlers);
    }

    public void addOnRetainHandler(GameEventCardHandler handler) {
        onRetainHandlers.add(handler);
    }

    public void addOnRetainHandler(String handlerName, GameEventCardHandler handler) {
        addHandler(handlerName + "OnRetain", handler, onRetainHandlers);
    }

    public void addOnCardCreationHandler(String handlerName, OnCardCreationHandler handler) {
        addHandler(handlerName + "OnCardCreation", handler, onCardCreationHandlers);
    }

    public void addOnEnergySpendHandler(String handlerName, OnEnergySpendHandler handler) {
        addHandler(handlerName + "OnEnergySpend", handler, onEnergySpendHandlers);
    }

    public void addOnStarChangeHandler(String handlerName, OnStarChangeHandler handler) {
        addHandler(handlerName + "OnStarChange", handler, onStarChangeHandlers);
    }

    public void addOnShuffleHandler(GameEventHandler handler) {
        onShuffleHandlers.add(handler);
    }

    public void addOnShuffleHandler(String handlerName, GameEventHandler handler) {
        addHandler(handlerName + "OnShuffle", handler, onShuffleHandlers);
    }

    public void addOnArrowDislodgeHandler(String handlerName, GameEventHandler handler) {
        addHandler(handlerName + "OnArrowDislodge", handler, onArrowDislodgeHandlers);
    }

    public void addOnArrowShotHandler(String handlerName, GameEventHandler handler) {
        addHandler(handlerName + "OnArrowShot", handler, onArrowShotHandlers);
    }

    public void addOnPotionUseHandler(GameEventHandler handler) {
        onPotionUseHandlers.add(handler);
    }

    public void addOnPotionUseHandler(String handlerName, GameEventHandler handler) {
        addHandler(handlerName + "OnPotionUse", handler, onPotionUseHandlers);
    }

    // ********************************************************************************************************************
    // ******************************** Shared Effects Registration *******************************************************
    // ********************************************************************************************************************

    private static CounterRegistrant ExhaustedThisTurnCounterRegistrant = new CounterRegistrant() {
        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            gameProperties.exhaustedThisTurnCounterIdx = idx;
        }
        @Override public int getCounterIdx(GameProperties gameProperties) {
            return gameProperties.exhaustedThisTurnCounterIdx;
        }
    };

    private static CounterRegistrant IntangibleCounterRegistrant = new CounterRegistrant() {
        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            gameProperties.intangibleCounterIdx = idx;
        }
        @Override public int getCounterIdx(GameProperties gameProperties) {
            return gameProperties.intangibleCounterIdx;
        }
    };

    private static CounterRegistrant PlayerDoomCounterRegistrant = new CounterRegistrant() {
        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            gameProperties.playerDoomCounterIdx = idx;
        }
        @Override public int getCounterIdx(GameProperties gameProperties) {
            return gameProperties.playerDoomCounterIdx;
        }
    };

    private static CounterRegistrant SandpitCounterRegistrant = new CounterRegistrant() {
        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            gameProperties.sandpitCounterIdx = idx;
        }
        @Override public int getCounterIdx(GameProperties gameProperties) {
            return gameProperties.sandpitCounterIdx;
        }
    };

    private static CounterRegistrant PlayCardOnTopOfDeckCounterRegistrant = new CounterRegistrant() {
        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            gameProperties.playCardOnTopOfDeckCounterIdx = idx;
        }
        @Override public int getCounterIdx(GameProperties gameProperties) {
            return gameProperties.playCardOnTopOfDeckCounterIdx;
        }
    };

    private static CounterRegistrant MantraCounterRegistrant = new CounterRegistrant() {
        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            gameProperties.mantraCounterIdx = idx;
        }
        @Override public int getCounterIdx(GameProperties gameProperties) {
            return gameProperties.mantraCounterIdx;
        }
    };

    private static CounterRegistrant MetallicizeCounterRegistrant = new CounterRegistrant() {
        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            gameProperties.metallicizeCounterIdx = idx;
        }
        @Override public int getCounterIdx(GameProperties gameProperties) {
            return gameProperties.metallicizeCounterIdx;
        }
    };

    private static CounterRegistrant PlatingCounterRegistrant = new CounterRegistrant() {
        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            gameProperties.platingCounterIdx = idx;
        }
        @Override public int getCounterIdx(GameProperties gameProperties) {
            return gameProperties.platingCounterIdx;
        }
    };

    private static CounterRegistrant PlatedArmorCounterRegistrant = new CounterRegistrant() {
        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            gameProperties.platedArmorCounterIdx = idx;
        }
        @Override public int getCounterIdx(GameProperties gameProperties) {
            return gameProperties.platedArmorCounterIdx;
        }
    };

    private static CounterRegistrant NoMoreBlockFromCardsCounterRegistrant = new CounterRegistrant() {
        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            gameProperties.noMoreBlockFromCardsCounterIdx = idx;
        }
        @Override public int getCounterIdx(GameProperties gameProperties) {
            return gameProperties.noMoreBlockFromCardsCounterIdx;
        }
    };

    private static CounterRegistrant AttacksPlayedThisTurnCounterRegistrant = new CounterRegistrant() {
        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            gameProperties.attacksPlayedThisTurnCounterIdx = idx;
        }
        @Override public int getCounterIdx(GameProperties gameProperties) {
            return gameProperties.attacksPlayedThisTurnCounterIdx;
        }
    };

    private static CounterRegistrant OtsyAttackedThisTurnCounterRegistrant = new CounterRegistrant() {
        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            gameProperties.otsyAttackedThisTurnCounterIdx = idx;
        }
        @Override public int getCounterIdx(GameProperties gameProperties) {
            return gameProperties.otsyAttackedThisTurnCounterIdx;
        }
    };

    private static CounterRegistrant SkillsPlayedThisTurnCounterRegistrant = new CounterRegistrant() {
        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            gameProperties.skillsPlayedThisTurnCounterIdx = idx;
        }
        @Override public int getCounterIdx(GameProperties gameProperties) {
            return gameProperties.skillsPlayedThisTurnCounterIdx;
        }
    };

    private static CounterRegistrant CardsPlayedThisTurnCounterRegistrant = new CounterRegistrant() {
        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            gameProperties.cardsPlayedThisTurnCounterIdx = idx;
        }
        @Override public int getCounterIdx(GameProperties gameProperties) {
            return gameProperties.cardsPlayedThisTurnCounterIdx;
        }
    };

    private static CounterRegistrant IsPlayerTurnCounterRegistrant = new CounterRegistrant() {
        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            gameProperties.isPlayerTurnCounterIdx = idx;
        }
        @Override public int getCounterIdx(GameProperties gameProperties) {
            return gameProperties.isPlayerTurnCounterIdx;
        }
    };

    public void registerBufferCounter(GameState state, CounterRegistrant registrant) {
        state.properties.registerCounter("Buffer", registrant, new GameProperties.NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.bufferCounterIdx] / 10.0f;
                return idx + 1;
            }
            @Override public int getInputLenDelta() {
                return 1;
            }
            @Override public void onRegister(int counterIdx) {
                state.properties.bufferCounterIdx = counterIdx;
            }
        });
    }

    public void registerExhaustedThisTurnCounter() {
        registerCounter("ExhaustedThisTurn", ExhaustedThisTurnCounterRegistrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.exhaustedThisTurnCounterIdx] > 0 ? 1.0f : 0.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }
        });
        addOnExhaustHandler("ExhaustedThisTurn", new GameEventHandler() {
            @Override public void handle(GameState state) {
                state.getCounterForWrite()[state.properties.exhaustedThisTurnCounterIdx] = 1;
            }
        });
        addStartOfTurnHandler("ExhaustedThisTurn", new GameEventHandler() {
            @Override public void handle(GameState state) {
                state.getCounterForWrite()[state.properties.exhaustedThisTurnCounterIdx] = 0;
            }
        });
    }

    public void registerPlayerDoomCounter() {
        registerCounter("PlayerDoom", PlayerDoomCounterRegistrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.playerDoomCounterIdx] / 20.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }
        });
        addEndOfTurnHandler("PlayerDoom", new GameEventHandler() {
            @Override public void handle(GameState state) {
                int cIdx = state.properties.playerDoomCounterIdx;
                if (state.getCounterForRead()[cIdx] > 0 &&
                        state.getPlayerForRead().getHealth() <= state.getCounterForRead()[cIdx]) {
                    state.getPlayerForWrite().kill(state, false);
                }
            }
        });
    }

    public void registerSandpitCounter() {
        registerCounter("Sandpit", SandpitCounterRegistrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.sandpitCounterIdx] / 10.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }
        });
    }

    private static CounterRegistrant ForgeCounterRegistrant = new CounterRegistrant() {
        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            gameProperties.forgeCounterIdx = idx;
        }

        @Override public int getCounterIdx(GameProperties gameProperties) {
            return gameProperties.forgeCounterIdx;
        }
    };

    public void registerForgeCounter() {
        registerCounter("Forge", ForgeCounterRegistrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.forgeCounterIdx] / 100.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }
        });
    }


    public void registerIntangibleCounter() {
        registerCounter("Intangible", IntangibleCounterRegistrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = idx / 8.0f;
                return idx + 1;
            }
            @Override public int getInputLenDelta() {
                return 1;
            }
        });
        addEndOfTurnHandler("Intangible", new GameEventHandler() {
            @Override public void handle(GameState state) {
                if (state.getCounterForRead()[state.properties.intangibleCounterIdx] > 0) {
                    state.getCounterForWrite()[state.properties.intangibleCounterIdx]--;
                }
            }
        });
    }

    public void registerSurroundedEnemiesFacingCounter(String firstName, String secondName) {
        registerCounter("Surrounded Enemies Facing", new GameProperties.CounterRegistrant() {
            @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
                gameProperties.surroundedEnemiesFacingCounterIdx = idx;
            }

            @Override public int getCounterIdx(GameProperties gameProperties) {
                return gameProperties.surroundedEnemiesFacingCounterIdx;
            }
        }, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                int facing = state.getCounterForRead()[state.properties.surroundedEnemiesFacingCounterIdx];
                if (facing == 1 || facing == 2) {
                    input[idx + facing - 1] = 0.5f;
                }
                return idx + 2;
            }

            @Override public int getInputLenDelta() {
                return 2;
            }

            @Override public String getDisplayString(GameState state) {
                int facing = state.getCounterForRead()[state.properties.surroundedEnemiesFacingCounterIdx];
                if (facing == 1) {
                    return firstName;
                } else if (facing == 2) {
                    return secondName;
                }
                return "N/A";
            }
        });
    }

    public void registerPlayCardOnTopOfDeckCounter() {
        registerCounter("PlayCardOnTopOfDeck", PlayCardOnTopOfDeckCounterRegistrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.playCardOnTopOfDeckCounterIdx] / 6.0f;
                return idx + 1;
            }
            @Override public int getInputLenDelta() {
                return 1;
            }
        });
    }

    public void registerMantraCounter() {
        registerCounter("Mantra", MantraCounterRegistrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.mantraCounterIdx] / 10.0f;
                return idx + 1;
            }
            @Override public int getInputLenDelta() {
                return 1;
            }
        });
    }

    public void registerThornCounter(GameState state2, CounterRegistrant registrant) {
        state2.properties.registerCounter("Thorn", registrant, null);
        state2.properties.addOnDamageHandler("Thorn", new OnDamageHandler() {
            @Override public void handle(GameState state, Object source, boolean isAttack, int damageDealt) {
                if (isAttack && source instanceof EnemyReadOnly enemy2) {
                    var idx = state.getEnemiesForRead().find(enemy2);
                    var enemy = state.getEnemiesForWrite().getForWrite(idx);
                    state.playerDoNonAttackDamageToEnemy(enemy, state.getCounterForRead()[registrant.getCounterIdx(state.properties)], true);
                }
            }
        });
    }

    public void registerMetallicizeCounter() {
        registerCounter("Metallicize", MetallicizeCounterRegistrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.metallicizeCounterIdx] / 10.0f;
                return idx + 1;
            }
            @Override public int getInputLenDelta() {
                return 1;
            }
        });
        addPreEndOfTurnHandler("Metallicize", new GameEventHandler() {
            @Override public void handle(GameState state) {
                state.playerGainBlockNotFromCardPlay(state.getCounterForRead()[state.properties.metallicizeCounterIdx]);
            }
        });
    }

    public void registerPlatingCounter() {
        registerCounter("Plating", PlatingCounterRegistrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.platingCounterIdx] / 10.0f;
                return idx + 1;
            }
            @Override public int getInputLenDelta() {
                return 1;
            }
        });
        addPreEndOfTurnHandler("Plating", new GameEventHandler() {
            @Override public void handle(GameState state) {
                state.playerGainBlockNotFromCardPlay(state.getCounterForRead()[state.properties.platingCounterIdx]);
            }
        });
        addEndOfTurnHandler("Plating", new GameEventHandler() {
            @Override public void handle(GameState state) {
                if (state.getCounterForRead()[state.properties.platingCounterIdx] > 0) {
                    state.getCounterForWrite()[state.properties.platingCounterIdx]--;
                }
            }
        });
    }

    public void registerPlatedArmorCounter() {
        registerCounter("PlatedArmor", PlatedArmorCounterRegistrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.platedArmorCounterIdx] / 10.0f;
                return idx + 1;
            }
            @Override public int getInputLenDelta() {
                return 1;
            }
        });
        addPreEndOfTurnHandler("PlatedArmor", new GameEventHandler() {
            @Override public void handle(GameState state) {
                state.playerGainBlockNotFromCardPlay(state.getCounterForRead()[state.properties.platedArmorCounterIdx]);
            }
        });
    }

    public void registerNoMoreBlockFromCardsCounter() {
        registerCounter("NoMoreBlockFromCards", NoMoreBlockFromCardsCounterRegistrant, null);
    }

    public void registerVigorCounter(CounterRegistrant registrant) {
        registerCounter("Vigor", registrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.vigorCounterIdx] / 20.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }

            @Override public void onRegister(int counterIdx) {
                vigorCounterIdx = counterIdx;
            }
        });
        addOnCardPlayedHandler("Vigor", new GameEventCardHandler() {
            @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                if (state.getCounterForRead()[state.properties.vigorCounterIdx] > 0 && state.properties.cardDict[cardIdx].cardType == Card.ATTACK) {
                    state.getCounterForWrite()[state.properties.vigorCounterIdx] = 0;
                }
            }
        });
    }

    public void registerStretchCounter(CounterRegistrant registrant) {
        registerCounter("Stretch", registrant, 2, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[stretchCounterIdx] / 20.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }

            @Override public void onRegister(int counterIdx) {
                stretchCounterIdx = counterIdx;
            }
        });
        addOnCardPlayedHandler("Stretch", new GameEventCardHandler() {
            @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                if (state.getCounterForRead()[stretchCounterIdx + 1] != 0) {
                    if (!CardFool.isChoKi(state.properties.cardDict[cardIdx])) {
                        state.getCounterForWrite()[stretchCounterIdx] = 0;
                    }
                    state.getCounterForWrite()[stretchCounterIdx + 1] = 0;
                }
            }
        });
    }

    public void registerBlockNextTurnCounter(CounterRegistrant registrant) {
        registerCounter("BlockNextTurn", registrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.blockNextTurnCounterIdx] / 40.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }

            @Override public void onRegister(int counterIdx) {
                blockNextTurnCounterIdx = counterIdx;
            }
        });
        addStartOfTurnHandler("BlockNextTurn", new GameEventHandler() {
            @Override public void handle(GameState state) {
                if (state.getCounterForRead()[state.properties.blockNextTurnCounterIdx] > 0) {
                    state.playerGainBlockNotFromCardPlay(state.getCounterForRead()[state.properties.blockNextTurnCounterIdx]);
                    state.getCounterForWrite()[state.properties.blockNextTurnCounterIdx] = 0;
                }
            }
        });
    }

    public void registerBlockNextNextTurnCounter(CounterRegistrant registrant) {
        registerCounter("BlockNextNextTurn", registrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.blockNextNextTurnCounterIdx] / 40.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }

            @Override public void onRegister(int counterIdx) {
                blockNextNextTurnCounterIdx = counterIdx;
            }
        });
        addStartOfTurnHandler("BlockNextNextTurn", new GameEventHandler(1) {
            @Override public void handle(GameState state) {
                int v = state.getCounterForRead()[state.properties.blockNextNextTurnCounterIdx];
                if (v > 0) {
                    state.getCounterForWrite()[state.properties.blockNextTurnCounterIdx] += v;
                    state.getCounterForWrite()[state.properties.blockNextNextTurnCounterIdx] = 0;
                }
            }
        });
    }

    public void registerRetainHandCounter(CounterRegistrant registrant) {
        registerCounter("RetainHand", registrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.retainHandCounterIdx] / 5.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }

            @Override public void onRegister(int counterIdx) {
                retainHandCounterIdx = counterIdx;
            }
        });
        addEndOfTurnHandler("RetainHand", new GameEventHandler() {
            @Override public void handle(GameState state) {
                if (state.getCounterForRead()[state.properties.retainHandCounterIdx] > 0) {
                    state.getCounterForWrite()[state.properties.retainHandCounterIdx]--;
                }
            }
        });
    }

    public void registerLightningChanneledCounter(CounterRegistrant registrant) {
        registerCounter("LightningChanneled", registrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.thunderStrikeCounterIdx] / 20.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }

            @Override public void onRegister(int counterIdx) {
                thunderStrikeCounterIdx = counterIdx;
            }
        });
    }

    public void registerAttacksPlayedThisTurnCounter() {
        registerCounter("AttacksPlayedThisTurn", AttacksPlayedThisTurnCounterRegistrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.attacksPlayedThisTurnCounterIdx] / 3.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }
        });
        addOnCardPlayedHandler("AttacksPlayedThisTurn", new GameEventCardHandler() {
            @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                if (state.properties.cardDict[cardIdx].cardType == Card.ATTACK) {
                    state.getCounterForWrite()[state.properties.attacksPlayedThisTurnCounterIdx]++;
                }
            }
        });
        addStartOfTurnHandler("AttacksPlayedThisTurn", new GameEventHandler() {
            @Override public void handle(GameState state) {
                state.getCounterForWrite()[state.properties.attacksPlayedThisTurnCounterIdx] = 0;
            }
        });
    }

    public void registerOtsyAttackedThisTurnCounter() {
        registerCounter("OtsyAttackedThisTurn", OtsyAttackedThisTurnCounterRegistrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.otsyAttackedThisTurnCounterIdx] > 0 ? 1.0f : 0.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }
        });
        addStartOfTurnHandler("OtsyAttackedThisTurn", new GameEventHandler() {
            @Override public void handle(GameState state) {
                state.getCounterForWrite()[state.properties.otsyAttackedThisTurnCounterIdx] = 0;
            }
        });
    }

    public void registerSkillsPlayedThisTurnCounter() {
        registerCounter("SkillsPlayedThisTurn", SkillsPlayedThisTurnCounterRegistrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.skillsPlayedThisTurnCounterIdx] / 3.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }
        });
        addOnCardPlayedHandler("SkillsPlayedThisTurn", new GameEventCardHandler() {
            @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                if (state.properties.cardDict[cardIdx].cardType == Card.SKILL) {
                    state.getCounterForWrite()[state.properties.skillsPlayedThisTurnCounterIdx]++;
                }
            }
        });
        addStartOfTurnHandler("SkillsPlayedThisTurn", new GameEventHandler() {
            @Override public void handle(GameState state) {
                state.getCounterForWrite()[state.properties.skillsPlayedThisTurnCounterIdx] = 0;
            }
        });
    }

    public void registerCardsPlayedThisTurnCounter() {
        registerCounter("CardsPlayedThisTurn", CardsPlayedThisTurnCounterRegistrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.cardsPlayedThisTurnCounterIdx] / 5.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }
        });
        addOnCardPlayedHandler("CardsPlayedThisTurn", new GameEventCardHandler() {
            @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                state.getCounterForWrite()[state.properties.cardsPlayedThisTurnCounterIdx]++;
            }
        });
        addStartOfTurnHandler("CardsPlayedThisTurn", new GameEventHandler() {
            @Override public void handle(GameState state) {
                state.getCounterForWrite()[state.properties.cardsPlayedThisTurnCounterIdx] = 0;
            }
        });
    }

    public void registerIsPlayerTurnCounter() {
        registerCounter("IsPlayerTurn", IsPlayerTurnCounterRegistrant, new NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.isPlayerTurnCounterIdx];
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }
        });
        addPreStartOfTurnHandler("IsPlayerTurn", new GameEventHandler() {
            @Override public void handle(GameState state) {
                state.getCounterForWrite()[state.properties.isPlayerTurnCounterIdx] = 1;
            }
        });
        addEndOfTurnHandler("IsPlayerTurn", new GameEventHandler() {
            @Override public void handle(GameState state) {
                state.getCounterForWrite()[state.properties.isPlayerTurnCounterIdx] = 0;
            }
        });
    }

    public void registerSneckoDebuffCounter() {
        registerCounter("Snecko", new GameProperties.CounterRegistrant() {
            @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
                gameProperties.sneckoDebuffCounterIdx = idx;
            }
            @Override public int getCounterIdx(GameProperties gameProperties) {
                return gameProperties.sneckoDebuffCounterIdx;
            }
        }, new GameProperties.NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = state.getCounterForRead()[state.properties.sneckoDebuffCounterIdx] > 0 ? 0.5f : 0.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }
        });
    }

    public static List<Card> generateSneckoCards(List<Card> cards) {
        var newCards = new ArrayList<Card>();
        cards.stream().filter((x) -> !x.isXCost && x.energyCost >= 0).forEach((x) -> {
            for (int i = 0; i < 4; i++) {
                if (x.energyCost == i) {
                    continue;
                }
                newCards.add(x.getPermCostIfPossible(i));
            }
        });
        return newCards;
    }

    public static class SneckoGroup {
        public final String groupCardName;
        public final int[] indexes;

        public SneckoGroup(String groupCardName, int[] indexes) {
            this.groupCardName = groupCardName;
            this.indexes = indexes;
        }
    }

    public void setupSneckoIndexes() {
        sneckoGroups = new SneckoGroup[cardDict.length];
        var groupIndexes = new HashMap<String, List<Integer>>();
        for (int i = 0; i < cardDict.length; i++) {
            var card = cardDict[i];
            if (card.isXCost || card.energyCost < 0) {
                continue;
            }

            if (card.energyCost <= 3) {
                groupIndexes.computeIfAbsent(getSneckoGroupCardName(card), k -> new ArrayList<>()).add(i);
            }
        }

        var groups = new HashMap<String, SneckoGroup>();
        for (var entry : groupIndexes.entrySet()) {
            int[] indexes = entry.getValue().stream()
                    .sorted(Comparator.comparingInt((Integer idx) -> cardDict[idx].energyCost)
                            .thenComparing(idx -> cardDict[idx].cardName))
                    .mapToInt(Integer::intValue)
                    .toArray();
            groups.put(entry.getKey(), new SneckoGroup(entry.getKey(), indexes));
        }

        for (int i = 0; i < cardDict.length; i++) {
            var card = cardDict[i];
            if (card.isXCost || card.energyCost < 0) {
                continue;
            }

            sneckoGroups[i] = groups.get(getSneckoGroupCardName(card));
        }
    }

    private static String getSneckoGroupCardName(Card card) {
        return card.getPermCostIfPossible(0).cardName;
    }
}
