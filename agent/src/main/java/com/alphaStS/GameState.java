package com.alphaStS;

import com.alphaStS.action.EndOfGameAction;
import com.alphaStS.action.FinishCardPlayAction;
import com.alphaStS.action.GameEnvironmentAction;
import com.alphaStS.card.*;
import com.alphaStS.enemy.*;
import com.alphaStS.entity.Potion;
import com.alphaStS.entity.Relic;
import com.alphaStS.enums.*;
import com.alphaStS.eventHandler.GameEventHandler;
import com.alphaStS.eventHandler.OnDamageHandler;
import com.alphaStS.gameAction.GameAction;
import com.alphaStS.gameAction.GameActionCtx;
import com.alphaStS.gameAction.GameActionType;
import com.alphaStS.model.Model;
import com.alphaStS.model.NNOutput;
import com.alphaStS.player.Player;
import com.alphaStS.player.PlayerReadOnly;
import com.alphaStS.random.RandomGen;
import com.alphaStS.random.RandomGenCtx;
import com.alphaStS.utils.*;

import java.io.OutputStream;
import java.io.PrintStream;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.locks.ReentrantReadWriteLock;
import java.util.stream.Collectors;

import static com.alphaStS.utils.Utils.formatFloat;

public final class GameState implements State {
    public static final int HAND_LIMIT = 10;
    public static final int V_COMB_IDX = 0;
    public static final int V_WIN_IDX = 1;
    public static final int V_HEALTH_IDX = 2;
    public static final int V_EXTRA_IDX_START = 3;

    private static final int BEGIN_TURN_STAGE_HEFTY_TABLET_DONE = 2;
    private static final int BEGIN_TURN_STAGE_KNOWLEDGE_DEMON_DOMINION_DONE = 3;
    private static final int BEGIN_TURN_STAGE_TOOLBOX_DONE = 4;
    private static final int BEGIN_TURN_STAGE_CHOICES_PARADOX_DONE = 5;
    private static final int BEGIN_TURN_STAGE_FOREGONE_CONCLUSION_DONE = 6;
    private static final int BEGIN_TURN_STAGE_GAMBLING_CHIPS_DONE = 7;
    private static final int BEGIN_TURN_STAGE_TOOLS_OF_THE_TRADE_DONE = 8;
    private static final int BEGIN_TURN_STAGE_FORESIGHT_DONE = 9;
    private static final int BEGIN_TURN_STAGE_TYRANNY_DONE = 10;
    private static final int BEGIN_TURN_STAGE_ENTROPY_DONE = 11;
    private static final int BEGIN_TURN_STAGE_TOASTY_MITTENS_DONE = 12;

    private static final int END_TURN_STAGE_WELL_LAID_PLANS_DONE = 1;
    private static final int END_TURN_STAGE_DISCARD_DONE = 2;
    private static final int END_TURN_STAGE_NILRYS_CODEX_DONE = 3;
    private static final int END_TURN_STAGE_ENEMY_MOVES_DONE = 4;

    public static final int DISCARD = 1;
    public static final int DECK = 2;
    public static final int EXHAUST = 3;

    public static final int REMOVED_CARD_TOMBSTONE = -1567;

    public boolean isStochastic;
    public StringBuilder stateDesc;
    public GameProperties properties;
    public GameActionCtx actionCtx;
    Class actionCardCloneSource;

    public short[] handArr;
    public int handArrLen;
    public short[] discardArr;
    public int discardArrLen;
    public short[] deckArr;
    public int deckArrLen;
    public int deckArrFixedDrawLen;
    public short[] exhaustArr;
    public int exhaustArrLen;
    public short[] chosenCardsArr; // well laid plans, todo: gambler's potion? to know about any potential discard effect
    public short chosenCardsArrLen;
    public short[] nightmareCards;
    public short nightmareCardsLen;
    private boolean deckCloned;
    private boolean handCloned;
    private boolean discardCloned;
    private boolean exhaustCloned;
    private boolean enemiesCloned;
    private EnemyList enemies;
    public int enemiesAlive;
    private boolean playerCloned;
    private Player player;
    private boolean drawOrderCloned;
    private DrawOrder drawOrder;
    private boolean counterCloned;
    private int[] counter;
    public short[] select1OutOf3CardsIdxes;
    boolean potionsStateCloned;
    short[] potionsState;
    public boolean searchRandomGenCloned;
    public RandomGen searchRandomGen;

    CircularArray<GameEnvironmentAction> gameActionDeque;
    public int energy;
    public int energyRefill;
    public int starResource = 0;
    GameAction currentAction;
    public short turnNum;
    public short realTurnNum;
    public short actionsInCurTurn;
    int playerTurnStartMaxPossibleHealth;
    int playerTurnStartMaxPossibleGold;
    byte playerTurnStartPotionCount;
    byte playerTurnStartMaxRitualDagger;
    public int preBattleRandomizationIdxChosen = -1;
    public int preBattleScenariosChosenIdx = -1;
    public int battleRandomizationIdxChosen = -1;
    public int startOfBattleActionIdx = 0;
    public boolean skipInteractiveModeSetup;
    public boolean isStartOfTurnPhase = false;
    public EnemyEncounter currentEncounter = null;

    // transient execution field
    public int currentlyPlayedCardIdx = -1;

    // various other buffs/debuffs
    public long buffs;

    // Defect specific
    private short[] orbs;
    private short focus;

    // Watcher specific
    private Stance stance = Stance.NEUTRAL;
    public boolean[] scryCardIsKept;
    public int scryCurrentCount;
    private int lastCardPlayedType = -1; // -1 means no card played yet, otherwise Card.ATTACK, Card.SKILL, etc.

    // search related fields
    private int[] legalActions;
    float v_win; // if terminal, 1.0 or -1.0, else from NN
    float v_health; // if terminal, player_health/player_max_health, else from NN
    float[] v_extra; // set by the extra TrainingTarget
    double varianceM;
    double varianceS;
    private VArray q_total; // sum of q values
    private VArray[] q_child; // q values for each legal action
    int[] n; // visit count for each child
    State[] ns; // the state object for each child (either GameState or ChanceState)
    int total_n; // sum of n array
    float[] policy; // policy from NN
    float[] policyMod; // used in training (with e.g. Dirichlet noise applied or futile pruning applied)
    Map<GameState, State> transpositions; // detect transposition within a "deterministic turn" (i.e. no stochastic transition occurred like drawing)
    Map<GameState, List<Tuple<GameState, Integer>>> transpositionsParent;
    int terminalAction; // detected a win from child, no need to waste more time search
    SearchFrontier searchFrontier;
    ReentrantReadWriteLock lock;
    ReentrantLock transpositionsLock;
    AtomicInteger virtualLoss;
    // filled in search2
    GameState parentState;
    int parentAction;
    int parentCount = 1;

    boolean[] bannedActions;
    boolean visited;

    public void readLock() {
        lock.readLock().lock();
    }

    public void readUnlock() {
        lock.readLock().unlock();
    }

    public void writeLock() {
        lock.writeLock().lock();
    }

    public void writeUnlock() {
        lock.writeLock().unlock();
    }

    public void setMultithreaded(boolean multithreaded) {
        if (multithreaded) {
            properties.multithreadedMTCS = true;
            virtualLoss = new AtomicInteger();
            lock = new ReentrantReadWriteLock();
            transpositionsLock = new ReentrantLock();
        } else {
            properties.multithreadedMTCS = false;
        }
    }

    private boolean cardIdxArrEqual(short[] a, int aLen, short[] b, int bLen) {
        if (a == b) {
            return true;
        }
        if (aLen != bLen) {
            return false;
        }
        if (aLen == 0) {
            return true;
        }
        byte[] count = new byte[properties.cardDict.length];
        for (int i = 0; i < aLen; i++) {
            count[a[i]]++;
        }
        for (int i = 0; i < bLen; i++) {
            count[b[i]]--;
            if (count[b[i]] < 0) {
                return false;
            }
        }
        return true;
    }

    private short[] cardIdxArrAdd(short[] cardIdxArr, boolean clone, int len, int idx) {
        if (len == cardIdxArr.length) {
            cardIdxArr = Arrays.copyOf(cardIdxArr, len + (len + 2) / 2);
        } else if (clone) {
            cardIdxArr = Arrays.copyOf(cardIdxArr, cardIdxArr.length);
        }
        cardIdxArr[len] = (short) idx;
        return cardIdxArr;
    }

    private void transformCardArray(short[] arr, int arrLen, int[] transformIdxes) {
        for (int i = 0; i < arrLen; i++) {
            if (arr[i] == REMOVED_CARD_TOMBSTONE) continue;
            if (transformIdxes[arr[i]] >= 0) {
                arr[i] = (short) transformIdxes[arr[i]];
            }
        }
    }

    private void transformCardsModifiedUntilEndOfTurn(short[] arr, int arrLen) {
        for (int i = 0; i < arrLen; i++) {
            if (properties.cardDict[arr[i]].isTmpModifiedUntilEndOfTurnCard()) {
                arr[i] = (short) properties.tmpModifiedCardReverseTransformIdxes[arr[i]];
            }
        }
    }

    private void transformBoundCards(short[] arr, int arrLen) {
        for (int i = 0; i < arrLen; i++) {
            if (properties.boundCardReverseIdxes[arr[i]] >= 0) {
                arr[i] = (short) properties.boundCardReverseIdxes[arr[i]];
            }
        }
    }

    public void handArrTransform(int[] transformIdxes) {
        transformCardArray(getHandArrForWrite(), handArrLen, transformIdxes);
    }

    public void discardArrTransform(int[] transformIdxes) {
        transformCardArray(getDiscardArrForWrite(), discardArrLen, transformIdxes);
    }

    public void deckArrTransform(int[] transformIdxes) {
        transformCardArray(getDeckArrForWrite(), deckArrLen, transformIdxes);
    }

    public void exhaustArrTransform(int[] transformIdxes) {
        transformCardArray(getExhaustArrForWrite(), exhaustArrLen, transformIdxes);
    }

    public void temporarilyDowngradeAllCards() {
        handArrTransform(properties.temporaryDowngradeIdxes);
        discardArrTransform(properties.temporaryDowngradeIdxes);
        deckArrTransform(properties.temporaryDowngradeIdxes);
        exhaustArrTransform(properties.temporaryDowngradeIdxes);
    }

    public void removeTemporaryDowngradesFromAllCards() {
        handArrTransform(properties.temporaryDowngradeReverseIdxes);
        discardArrTransform(properties.temporaryDowngradeReverseIdxes);
        deckArrTransform(properties.temporaryDowngradeReverseIdxes);
        exhaustArrTransform(properties.temporaryDowngradeReverseIdxes);
    }

    public boolean hasActiveMagiKnightDampen() {
        for (var enemy : getEnemiesForRead()) {
            if (enemy instanceof EnemyGlory.MagiKnight magiKnight && magiKnight.isAlive() && magiKnight.isDampenActive()) {
                return true;
            }
        }
        return false;
    }

    public void addNightmareCard(int idx) {
        if (idx >= properties.realCardsLen) {
            nightmareCards = cardIdxArrAdd(nightmareCards, true, nightmareCardsLen, properties.tmpModifiedCardReverseTransformIdxes[idx]);
        } else {
            nightmareCards = cardIdxArrAdd(nightmareCards, true, nightmareCardsLen, idx);
        }
        nightmareCardsLen++;
    }

    @Override public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        GameState gameState = (GameState) o;
        if (energy != gameState.energy) return false;
        if (energyRefill != gameState.energyRefill) return false;
        if (enemiesAlive != gameState.enemiesAlive) return false;
        if (currentAction != gameState.currentAction) return false;
        if (buffs != gameState.buffs) return false;
        if (!Arrays.equals(select1OutOf3CardsIdxes, gameState.select1OutOf3CardsIdxes)) return false;
        if (!Arrays.equals(counter, gameState.counter)) return false;
        if (actionCtx != gameState.actionCtx) return false;
        if (actionCardCloneSource != gameState.actionCardCloneSource) return false;
        if (!cardIdxArrEqual(handArr, handArrLen, gameState.handArr, gameState.handArrLen)) return false;
        if (!cardIdxArrEqual(discardArr, discardArrLen, gameState.discardArr, gameState.discardArrLen)) return false;
        if (!cardIdxArrEqual(deckArr, deckArrLen, gameState.deckArr, gameState.deckArrLen)) return false;
        if (deckArrFixedDrawLen != gameState.deckArrFixedDrawLen) return false;
        if (!Utils.equals(deckArr, gameState.deckArr, deckArrFixedDrawLen)) return false;
        if (!cardIdxArrEqual(exhaustArr, exhaustArrLen, gameState.exhaustArr, gameState.exhaustArrLen)) return false;
        if (false && properties.discard0CardOrderMatters) {
            if (!cardArray0CostCardOrderEquals(handArr, gameState.handArr, handArrLen)) return false;
            if (!cardArray0CostCardOrderEquals(discardArr, gameState.discardArr, discardArrLen)) return false;
        }
        if (!cardIdxArrEqual(chosenCardsArr, chosenCardsArrLen, gameState.chosenCardsArr, gameState.chosenCardsArrLen)) return false;
        if (!Objects.equals(enemies, gameState.enemies)) return false;
        if (!Objects.equals(player, gameState.player)) return false;
        if (!Objects.equals(drawOrder, gameState.drawOrder)) return false;
        if (!Arrays.equals(potionsState, gameState.potionsState)) return false;
        if (focus != gameState.focus) return false;
        if (stance != gameState.stance) return false;
        if (scryCurrentCount != gameState.scryCurrentCount) return false;
        if (!Utils.equals(scryCardIsKept, gameState.scryCardIsKept, scryCurrentCount)) return false;
        if (properties.previousCardPlayTracking) {
            for (int i = 0; i < handArrLen; i++) {
                if (properties.cardDict[handArr[i]].needsLastCardType) {
                    if (lastCardPlayedType != gameState.lastCardPlayedType) return false;
                    break;
                }
            }
        }
        if (!Arrays.equals(orbs, gameState.orbs)) return false;
        if (!cardIdxArrEqual(nightmareCards, nightmareCardsLen, gameState.nightmareCards, gameState.nightmareCardsLen)) return false;
        if (preBattleRandomizationIdxChosen != gameState.preBattleRandomizationIdxChosen) return false;
        if (preBattleScenariosChosenIdx != gameState.preBattleScenariosChosenIdx) return false;
        if (battleRandomizationIdxChosen != gameState.battleRandomizationIdxChosen) return false;
        if (startOfBattleActionIdx != gameState.startOfBattleActionIdx) return false;
        if (starResource != gameState.starResource) return false;
        boolean dequeIsNull = gameActionDeque == null || gameActionDeque.size() == 0;
        boolean oDequeIsNull = gameState.gameActionDeque == null || gameState.gameActionDeque.size() == 0;
        if (dequeIsNull != oDequeIsNull) {
            return false;
        } else if (!dequeIsNull && !gameActionDeque.equals(gameState.gameActionDeque)) {
            return false;
        }
        return true;
    }

    private boolean cardArray0CostCardOrderEquals(short[] handArr1, short[] handArr2, int handArrLen) {
        int a = -1;
        int b = -1;
        while (true) {
            while (++a < handArrLen) {
                if (properties.cardDict[handArr1[a]].realEnergyCost() == 0) {
                    break;
                }
            }
            if (a == handArrLen) {
                break;
            }
            while (++b < handArrLen) {
                if (properties.cardDict[handArr2[b]].realEnergyCost() == 0) {
                    break;
                }
            }
            if (handArr1[a] != handArr2[b]) {
                return false;
            }
        }
        return true;
    }

    @Override public int hashCode() {
        // actionCtx, energy, energyRefill, hand, enemies health, previousCardIdx, drawOrder, buffs should cover most
        int result = Objects.hash(actionCtx, energy, energyRefill, starResource, currentAction, drawOrder, buffs);
        for (var enemy : enemies) {
            result = 31 * result + enemy.getHealth();
        }
        if (deckArrFixedDrawLen > 0) { // e.g. need for frozen eye or hash is not distributed evenly
            int[] tmp = new int[deckArrFixedDrawLen];
            for (int i = 0; i < deckArrFixedDrawLen; i++) {
                tmp[i] = deckArr[deckArrLen - 1 - i];
            }
            result = 31 * result + Arrays.hashCode(tmp);
        }
        if (actionCtx == GameActionCtx.SELECT_CARD_1_OUT_OF_MANY) {
            result = 31 * result + Arrays.hashCode(select1OutOf3CardsIdxes);
        }
        result = 31 * result + player.getHealth();
        result = 31 * result + Arrays.hashCode(GameStateUtils.getCardArrCounts(handArr, handArrLen, properties.cardDict.length));
        result = 31 * result + Arrays.hashCode(GameStateUtils.getCardArrCounts(deckArr, deckArrLen, properties.cardDict.length));
        result = 31 * result + Arrays.hashCode(GameStateUtils.getCardArrCounts(discardArr, discardArrLen, properties.realCardsLen));
        result = 31 * result + Arrays.hashCode(potionsState);
        if (properties.character == CharacterEnum.WATCHER) {
            result = 31 * result + stance.ordinal();
        }
        return result;
    }

    public void addBuff(PlayerBuff buff) {
        boolean gainedMelody = (buff == PlayerBuff.WAH_MELODY || buff == PlayerBuff.CHO_MELODY || buff == PlayerBuff.KI_MELODY)
                && !hasBuff(buff);
        buffs |= buff.mask();
        if (gainedMelody) {
            for (var handler : properties.onMelodyGainHandlers) {
                handler.handle(this, buff);
            }
        }
    }

    public void removeBuff(PlayerBuff buff) {
        buffs &= ~buff.mask();
    }

    public boolean hasBuff(PlayerBuff buff) {
        return (buffs & buff.mask()) != 0;
    }

    public GameState(GameStateBuilder builder) {
        builder.build(this);
        List<Enemy> enemiesArg = builder.getEnemies();
        Player player = builder.getPlayer();
        List<Card> startingDeck = builder.getCards();
        List<Relic> relics = builder.getRelics();
        List<Potion> potions = builder.getPotions();
        GameStateRandomization randomization = builder.getRandomization();
        GameStateRandomization preBattleRandomization = builder.getPreBattleRandomization();
        GameStateRandomization preBattleScenarios = builder.getPreBattleScenarios();

        properties = new GameProperties();
        properties.originalGameState = this;
        properties.switchBattleHandler = builder.getSwitchBattleHandler();
        properties.randomization = randomization;
        properties.preBattleRandomization = preBattleRandomization;
        properties.enemyHealthRandomization = new GameStateRandomization.EnemyHealthRandomization(false, null);
        properties.potions = potions;
        properties.potionsGenerator = builder.getPotionsGenerator();
        properties.nonGeneratedPotionsLength = potions.size();
        for (int i = 0; i < potions.size(); i++) {
            if (potions.get(i).isGenerated) {
                properties.nonGeneratedPotionsLength = i;
                break;
            }
        }
        properties.potionsScenarios = builder.getPotionsScenarios();
        properties.character = builder.getCharacter();
        properties.generateCardOptions = builder.getGenerateCardOptions();
        properties.relics = builder.getRelics();
        properties.enemiesEncounters = builder.getEnemiesEncounters();
        if (!properties.potions.isEmpty() && properties.potions.stream().anyMatch((x) -> !x.isGenerated)) {
            if (properties.potionsScenarios == null) {
                properties.potionsScenarios = new int[1][(int) properties.potions.stream().filter((x) -> !x.isGenerated).count()] ;
                int k = 0;
                for (int i = 0; i < properties.potions.size(); i++) {
                    if (!properties.potions.get(i).isGenerated) {
                        properties.potionsScenarios[0][k++] = properties.potions.get(i).basePenaltyRatio;
                    }
                }
            }
            GameStateRandomization p = new GameStateRandomization.PotionsUtilityRandomization(properties.potions, properties.potionsScenarios);
            properties.preBattleRandomization = properties.preBattleRandomization == null ? p : properties.preBattleRandomization.doAfter(p);
            properties.addStartOfBattleHandler(new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.isEncounter(PredefinedEncounter.CORRUPT_HEART) && properties.switchBattleHandler != null) {
                        for (int i = 0; i < properties.potions.size(); i++) {
                            if (properties.potions.get(i).isGenerated || (state.hadPotion(i) && !state.potionUsable(i))) {
                                continue;
                            }
                            state.setPotionUsable(i);
                            state.setPotionPenalty(i, (short) 100);
                        }
                    }
                }
            });
        }
        properties.potionsVExtraIdx = new int[properties.potions.size()];
        Arrays.fill(properties.potionsVExtraIdx, -1);
        registerPotionTrainingTargets();
        if (builder.getCharacter() == CharacterEnum.DEFECT || builder.getCharacter() == CharacterEnum.DEFECT2) {
            properties.maxNumOfOrbs = 3;
            orbs = new short[3 * 2];
        }
        if (builder.getEndOfPreBattleSetupHandler() != null) {
            properties.endOfPreBattleHandler = builder.getEndOfPreBattleSetupHandler();
        }
        for (var encounter : properties.enemiesEncounters) {
            if (encounter.idxes.size() == 3 && encounter.encounterEnum == PredefinedEncounter.SPEAR_AND_SHIELD) {
                properties.maxPossibleRealTurnsLeft = 100.0f;
                break;
            }
        }
        properties.startOfBattleActions = relics.stream().filter((relic) -> relic.startOfBattleAction != null).toList();
        properties.perScenarioCommands = builder.getPerScenarioCommands();

        properties.preBattleScenarios = properties.preBattleScenariosBackup = preBattleScenarios;
        if (properties.preBattleScenarios != null) {
            properties.preBattleGameScenariosList = properties.preBattleScenarios.listRandomizations().entrySet()
                    .stream().sorted(Comparator.comparingInt(Map.Entry::getKey)).toList();
        }

        var cards = collectAllPossibleCards(startingDeck, enemiesArg, relics, potions);

        // start of game actions
        properties.actionsByCtx = new GameAction[GameActionCtx.values().length][];
        properties.actionsByCtx[GameActionCtx.BEGIN_PRE_BATTLE.ordinal()] = new GameAction[] { new GameAction(GameActionType.BEGIN_PRE_BATTLE, 0) };
        properties.actionsByCtx[GameActionCtx.BEGIN_BATTLE.ordinal()] = new GameAction[] { new GameAction(GameActionType.BEGIN_BATTLE, 0) };
        properties.actionsByCtx[GameActionCtx.BEGIN_TURN.ordinal()] = new GameAction[] { new GameAction(GameActionType.BEGIN_TURN, 0) };

        // play card actions
        var l = cards.size() + 1 + potions.size();
        properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()] = new GameAction[l];
        for (int i = 0; i < cards.size(); i++) {
            properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][i] = new GameAction(GameActionType.PLAY_CARD, i);
            if (properties.cardToPhantomCardsGroupsIdx[i] < 0) {
                properties.playCardActionCtxPolicyLen++;
            }
        }
        for (int i = 0; i < potions.size(); i++) {
            properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][cards.size() + i] = new GameAction(GameActionType.USE_POTION, i);
            properties.playCardActionCtxPolicyLen++;
        }
        properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][l - 1] = new GameAction(GameActionType.END_TURN, 0);
        properties.playCardActionCtxPolicyLen++;

        // select enemy actions
        if (enemiesArg.size() > 1) {
            properties.actionsByCtx[GameActionCtx.SELECT_ENEMY.ordinal()] = new GameAction[enemiesArg.size()];
            for (int i = 0; i < enemiesArg.size(); i++) {
                properties.actionsByCtx[GameActionCtx.SELECT_ENEMY.ordinal()][i] = new GameAction(GameActionType.SELECT_ENEMY, i);
            }
        }

        // select hand actions
        if (cards.stream().anyMatch((x) -> x.entityProperty.selectFromHand) || potions.stream().anyMatch((x) -> x.entityProperty.selectFromHand)) {
            properties.actionsByCtx[GameActionCtx.SELECT_CARD_HAND.ordinal()] = new GameAction[l];
            for (int i = 0; i < cards.size(); i++) {
                properties.actionsByCtx[GameActionCtx.SELECT_CARD_HAND.ordinal()][i] = new GameAction(GameActionType.SELECT_CARD_HAND, i);
            }
            for (int i = 0; i < potions.size(); i++) {
                properties.actionsByCtx[GameActionCtx.SELECT_CARD_HAND.ordinal()][cards.size() + i] = new GameAction(GameActionType.USE_POTION, i);
            }
            properties.actionsByCtx[GameActionCtx.SELECT_CARD_HAND.ordinal()][l - 1] = new GameAction(GameActionType.END_SELECT_CARD_HAND, 0);
        }

        // select from discard actions
        if (cards.stream().anyMatch((x) -> x.entityProperty.selectFromDiscard) || potions.stream().anyMatch((x) -> x.entityProperty.selectFromDiscard)) {
            properties.actionsByCtx[GameActionCtx.SELECT_CARD_DISCARD.ordinal()] = new GameAction[properties.realCardsLen];
            for (int i = 0; i < properties.realCardsLen; i++) {
                properties.actionsByCtx[GameActionCtx.SELECT_CARD_DISCARD.ordinal()][i] = new GameAction(GameActionType.SELECT_CARD_DISCARD, i);
            }
        }

        // select from exhaust actions
        if (cards.stream().anyMatch((x) -> x.entityProperty.selectFromExhaust)) {
            properties.actionsByCtx[GameActionCtx.SELECT_CARD_EXHAUST.ordinal()] = new GameAction[properties.realCardsLen];
            for (int i = 0; i < properties.realCardsLen; i++) {
                properties.actionsByCtx[GameActionCtx.SELECT_CARD_EXHAUST.ordinal()][i] = new GameAction(GameActionType.SELECT_CARD_EXHAUST, i);
            }
        }

        // select from deck actions
        if (cards.stream().anyMatch((x) -> x.entityProperty.selectFromDeck)) {
            properties.actionsByCtx[GameActionCtx.SELECT_CARD_DECK.ordinal()] = new GameAction[properties.realCardsLen];
            for (int i = 0; i < properties.realCardsLen; i++) {
                properties.actionsByCtx[GameActionCtx.SELECT_CARD_DECK.ordinal()][i] = new GameAction(GameActionType.SELECT_CARD_DECK, i);
            }
        }

        // scry actions
        if (cards.stream().anyMatch((x) -> x.scry) || relics.stream().anyMatch((x) -> x.scry)) {
            properties.actionsByCtx[GameActionCtx.SCRYING.ordinal()] = new GameAction[properties.realCardsLen + 1];
            for (int i = 0; i < properties.realCardsLen; i++) {
                properties.actionsByCtx[GameActionCtx.SCRYING.ordinal()][i] = new GameAction(GameActionType.SCRY_KEEP_CARD, i);
            }
            properties.actionsByCtx[GameActionCtx.SCRYING.ordinal()][l - 1] = new GameAction(GameActionType.SCRY_KEEP_CARD, properties.realCardsLen);
        }

        // Select from offered cards
        if (cards.stream().anyMatch((x) -> !x.getPossibleSelect1OutOf3Cards(properties).isEmpty()) || relics.stream().anyMatch((x) -> !x.getPossibleSelect1OutOf3Cards(properties).isEmpty()) || potions.stream().anyMatch((x) -> !x.getPossibleSelect1OutOf3Cards(properties).isEmpty())) {
            properties.actionsByCtx[GameActionCtx.SELECT_CARD_1_OUT_OF_MANY.ordinal()] = new GameAction[l];
            for (int i = 0; i < cards.size(); i++) {
                properties.actionsByCtx[GameActionCtx.SELECT_CARD_1_OUT_OF_MANY.ordinal()][i] = new GameAction(GameActionType.SELECT_CARD_1_OUT_OF_MANY, i);
            }
            for (int i = 0; i < potions.size(); i++) {
                properties.actionsByCtx[GameActionCtx.SELECT_CARD_1_OUT_OF_MANY.ordinal()][cards.size() + i] = new GameAction(GameActionType.USE_POTION, i);
            }
            properties.actionsByCtx[GameActionCtx.SELECT_CARD_1_OUT_OF_MANY.ordinal()][l - 1] = new GameAction(GameActionType.END_SELECT_CARD_1_OUT_OF_MANY, 0);
        }

        // select pre battle scenario actions
        if (properties.preBattleScenarios != null) {
            properties.actionsByCtx[GameActionCtx.SELECT_SCENARIO.ordinal()] = new GameAction[properties.preBattleGameScenariosList.size()];
            for (int i = 0; i < properties.preBattleGameScenariosList.size(); i++) {
                properties.actionsByCtx[GameActionCtx.SELECT_SCENARIO.ordinal()][i] = new GameAction(GameActionType.SELECT_SCENARIO, i);
            }
        }

        for (int i = 0; i < properties.actionsByCtx.length; i++) {
            if (properties.actionsByCtx[i] != null) {
                properties.maxNumOfActions = Math.max(properties.maxNumOfActions, properties.actionsByCtx[i].length);
                if (i == GameActionCtx.PLAY_CARD.ordinal()) {
                    properties.policyLen += properties.playCardActionCtxPolicyLen;
                } else if (i == GameActionCtx.SELECT_ENEMY.ordinal() || i == GameActionCtx.SELECT_SCENARIO.ordinal()) {
                    properties.policyLen += properties.actionsByCtx[i].length;
                }
            }
        }

        if (properties.preBattleRandomization != null || builder.getEndOfPreBattleSetupHandler() != null) {
            actionCtx = GameActionCtx.BEGIN_PRE_BATTLE;
        } else if (properties.preBattleScenarios != null) {
            actionCtx = GameActionCtx.SELECT_SCENARIO;
        } else {
            actionCtx = GameActionCtx.BEGIN_BATTLE;
        }
        handArr = new short[0];
        discardArr = new short[0];
        exhaustArr = new short[0];
        deckArrLen = startingDeck.size();
        deckArr = new short[deckArrLen];
        for (int i = 0; i < startingDeck.size(); i++) {
            deckArr[i] = (short) properties.findCardIndex(startingDeck.get(i));
        }
        energyRefill = 3;
        this.enemies = new EnemyList(enemiesArg);
        enemiesAlive = (int) enemiesArg.stream().filter(EnemyReadOnly::isAlive).count();
        this.player = player;
        drawOrder = new DrawOrder(10);
        if (!potions.isEmpty()) {
            potionsState = new short[potions.size() * 3];
            for (int i = 0; i < properties.potions.size(); i++) {
                potionsState[i * 3] = 0;
                potionsState[i * 3 + 1] = 100;
                potionsState[i * 3 + 2] = 0;
            }
        }

        if (properties.cardIndexCache.isEmpty()) {
            Map<Class<?>, List<Integer>> tempCache = new HashMap<>();
            for (int i = 0; i < properties.cardDict.length; i++) {
                Class<?> baseClass = properties.cardDict[i].getBaseCard().getClass();
                tempCache.computeIfAbsent(baseClass, k -> new ArrayList<>()).add(i);
            }
            for (Map.Entry<Class<?>, List<Integer>> entry : tempCache.entrySet()) {
                properties.cardIndexCache.put(entry.getKey(), entry.getValue().stream().mapToInt(Integer::intValue).toArray());
            }
        }
        List<Integer> strikeIdxes = new ArrayList<>();
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).cardName.equals("Enthralled")) {
                properties.enthralledCardIdx = i;
            } else if (cards.get(i).cardName.equals("Normality")) {
                properties.normalityCardIdx = i;
            } else if (cards.get(i).cardName.contains("Strike")) {
                strikeIdxes.add(i);
            } else if (cards.get(i).cardName.equals("Echo Form")) {
                properties.echoFormCardIdx = i;
            } else if (cards.get(i).cardName.equals("Echo Form+")) {
                properties.echoFormPCardIdx = i;
            } else if (cards.get(i).cardName.equals("Apotheosis")) {
                properties.apotheosisCardIdx = i;
            } else if (cards.get(i).cardName.equals("Apotheosis+")) {
                properties.apotheosisPCardIdx = i;
            } else if ((cards.get(i).cardName.equals("Well-Laid Plans") || cards.get(i).cardName.equals("Well-Laid Plans+")) && cards.get(i).rarity == Card.UNCOMMON) {
                properties.wellLaidPlansCardIdx = i;
            } else if (cards.get(i).cardName.equals("Tools of the Trade") || cards.get(i).cardName.equals("Tools of the Trade+")) {
                properties.toolsOfTheTradeCardIdx = i;
            } else if (cards.get(i).cardName.equals("Foresight") || cards.get(i).cardName.equals("Foresight+")) {
                properties.foresightCardIdx = i;
            } else if (cards.get(i).getBaseCard() instanceof CardRegent2._ForegoneConclusionT) {
                properties.foregoneConclusionCardIdx = i;
            } else if (cards.get(i).getBaseCard() instanceof CardRegent2._TyrannyT) {
                properties.tyrannyCardIdx = i;
            } else if (cards.get(i).getBaseCard() instanceof CardColorless2._EntropyT) {
                properties.entropyCardIdx = i;
            } else if (cards.get(i).cardName.equals("Gambling Chips")) {
                properties.gamblingChipsCardIdx = i;
            }
        }
        properties.isStrikeCard = new boolean[properties.cardDict.length];
        for (int i : strikeIdxes) {
            properties.isStrikeCard[i] = true;
        }
        properties.healCardsIdxes = findCardThatCanHealIdxes(cards, relics);
        if (properties.healCardsIdxes != null) {
            properties.healCardsBooleanArr = new boolean[properties.cardDict.length];
            for (int i = 0; i < properties.healCardsIdxes.length; i++) {
                properties.healCardsBooleanArr[properties.healCardsIdxes[i]] = true;
            }
        }
        properties.select1OutOf3CardsIdxes = findSelect1OutOf3CardsToKeepTrackOf(Arrays.asList(properties.cardDict), relics, potions);
        properties.select1OutOf3CardsReverseIdxes = new int[properties.cardDict.length];
        Arrays.fill(properties.select1OutOf3CardsReverseIdxes, -1);
        for (int i = 0; i < properties.select1OutOf3CardsIdxes.length; i++) {
            properties.select1OutOf3CardsReverseIdxes[properties.select1OutOf3CardsIdxes[i]] = i;
        }
        for (Relic relic : relics) {
            relic.setupGeneratedCardIndexes(properties);
            relic.gamePropertiesSetup(this);
        }
        for (Card card : properties.cardDict) {
            card.setupGeneratedCardIndexes(properties);
            card.gamePropertiesSetup(this);
        }
        for (int i = 0; i < getEnemiesForRead().size(); i++) { // need to use i because setup can modify other enemies
            getEnemiesForRead().get(i).setupGeneratedCardIndexes(properties);
            getEnemiesForRead().get(i).gamePropertiesSetup(this);
        }
        for (int i = 0; i < potions.size(); i++) { // need to use i because setup can modify other enemies
            potions.get(i).setupGeneratedCardIndexes(properties);
            potions.get(i).gamePropertiesSetup(this);
        }
        if (Configuration.HEART_GAUNTLET_CARD_REWARD) {
            EnemyEncounter.heartGauntletSetup(this);
        }
        properties.setupEntityProperties(cards, relics, potions, enemiesArg, getPlayerForRead().getArtifact() > 0);
        if (properties.anyEntityProperty.canShootArrow) {
            properties.registerCounter("Arrow", new GameProperties.CounterRegistrant() {
                @Override public void setCounterIdx(GameProperties gp, int idx) { gp.arrowCounterIdx = idx; }
                @Override public int getCounterIdx(GameProperties gp) { return gp.arrowCounterIdx; }
            }, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[state.properties.arrowCounterIdx];
                    return idx + 1;
                }
                @Override public int getInputLenDelta() { return 1; }
            });
        }
        if (properties.anyEntityProperty.canModifyAim) {
            properties.registerCounter("Aim", new GameProperties.CounterRegistrant() {
                @Override public void setCounterIdx(GameProperties gp, int idx) { gp.aimCounterIdx = idx; }
                @Override public int getCounterIdx(GameProperties gp) { return gp.aimCounterIdx; }
            }, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[state.properties.aimCounterIdx] / 10.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() { return 1; }
            });
        }
        if (properties.anyEntityProperty.canSummon) {
            properties.registerCounter("OtsyHP", new GameProperties.CounterRegistrant() {
                @Override public void setCounterIdx(GameProperties gp, int idx) { gp.otsyHPCounterIdx = idx; }
                @Override public int getCounterIdx(GameProperties gp) { return gp.otsyHPCounterIdx; }
            }, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState s, float[] input, int idx) {
                    input[idx] = s.getCounterForRead()[s.properties.otsyHPCounterIdx] / 100.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() { return 1; }
            });
            properties.registerCounter("OtsyMaxHP", new GameProperties.CounterRegistrant() {
                @Override public void setCounterIdx(GameProperties gp, int idx) { gp.otsyMaxHPCounterIdx = idx; }
                @Override public int getCounterIdx(GameProperties gp) { return gp.otsyMaxHPCounterIdx; }
            }, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState s, float[] input, int idx) {
                    input[idx] = s.getCounterForRead()[s.properties.otsyMaxHPCounterIdx] / 100.0f;
                    return idx + 1;
                }
                @Override public int getInputLenDelta() { return 1; }
            });
        }
        properties.combatExtraReward.gamePropertiesSetup(this, builder);
        properties.compileCounterInfo();
        counter = new int[properties.counterLength];
        if (properties.arrowCounterIdx >= 0) {
            counter[properties.arrowCounterIdx] = 1;
        }
        Collections.sort(properties.startOfBattleHandlers);
        Collections.sort(properties.endOfBattleHandlers);
        Collections.sort(properties.startOfTurnHandlers);
        Collections.sort(properties.preEndTurnHandlers);
        Collections.sort(properties.endOfTurnHandlers);
        Collections.sort(properties.onBlockHandlers);
        Collections.sort(properties.onMelodyGainHandlers);
        Collections.sort(properties.onArrowDislodgeHandlers);
        Collections.sort(properties.onShuffleHandlers);
        Collections.sort(properties.onExhaustHandlers);
        Collections.sort(properties.onStanceChangeHandlers);
        Collections.sort(properties.onScryHandlers);
        Collections.sort(properties.onCardPlayedHandlers);
        Collections.sort(properties.onPreCardPlayedHandlers);
        Collections.sort(properties.onCardDrawnHandlers);
        Collections.sort(properties.onRetainHandlers);

        properties.originalEnemies = new EnemyList(enemies);
        for (int i = 0; i < properties.originalEnemies.size(); i++) {
            properties.originalEnemies.getForWrite(i);
        }

        if (properties.biasedCognitionLimitCounterIdx >= 0) {
            properties.actionsByCtx[GameActionCtx.AFTER_RANDOMIZATION.ordinal()] = new GameAction[] { new GameAction(GameActionType.AFTER_RANDOMIZATION, 0) };
        }

        properties.previousCardPlayTracking = cards.stream().anyMatch((x) -> x.needsLastCardType);

        if (Configuration.USE_FIGHT_PROGRESS_WHEN_LOSING) {
            properties.addExtraTrainingTarget("FightProgress", new GameProperties.TrainingTargetRegistrant() {
                @Override public void setVExtraIdx(GameProperties properties, int idx) {
                    properties.fightProgressVExtraIdx = idx;
                }
            }, new TrainingTarget() {
                @Override public void fillVArray(GameState state, VArray v, int isTerminal) {
                    if (isTerminal > 0) {
                        v.setVExtra(state.properties.fightProgressVExtraIdx, 1);
                    } else if (isTerminal == 0) {
                        v.setVExtra(state.properties.fightProgressVExtraIdx, state.getVExtra(properties.fightProgressVExtraIdx));
                    }
                }

                @Override public void updateQValues(GameState state, VArray v) {}
            });
        }
        if (Configuration.USE_TURNS_LEFT_HEAD) {
            // note: we translate turns left to estimated ending turn so there's no need to change anything in the searching
            // code. Having the network predict ending turn directly seem to work for a training target too.
            properties.addExtraTrainingTarget("TurnsLeft", new GameProperties.TrainingTargetRegistrant() {
                @Override public void setVExtraIdx(GameProperties properties, int idx) {
                    properties.turnsLeftVExtraIdx = idx;
                }
            }, new TrainingTarget() {
                @Override public void fillVArray(GameState state, VArray v, int isTerminal) {
                    if (isTerminal != 0) {
                        v.setVExtra(state.properties.turnsLeftVExtraIdx, state.realTurnNum / state.properties.maxPossibleRealTurnsLeft);
                    } else {
                        v.setVExtra(state.properties.turnsLeftVExtraIdx, state.realTurnNum / state.properties.maxPossibleRealTurnsLeft + state.getVExtra(properties.turnsLeftVExtraIdx));
                        v.setVExtra(state.properties.turnsLeftVExtraIdx, Math.min(v.getVExtra(state.properties.turnsLeftVExtraIdx), 1.0));
                    }
                }
                @Override public void updateQValues(GameState state, VArray v) {}
            });
        }
        if (Configuration.USE_TURNS_LEFT_HEAD_ONLY_WHEN_NO_DMG) {
            properties.addExtraTrainingTarget("ZeroDmgProb", new GameProperties.TrainingTargetRegistrant() {
                @Override public void setVExtraIdx(GameProperties properties, int idx) {
                    properties.zeroDmgProbVExtraIdx = idx;
                }
            }, new TrainingTarget() {
                @Override public void fillVArray(GameState state, VArray v, int isTerminal) {
                    v.setVExtra(state.properties.zeroDmgProbVExtraIdx, 0);
                    if (isTerminal != 0) {
                        v.setVZeroDmg(state.getPlayerForRead().getAccumulatedDamage(), (isTerminal > 0 || state.isLossFrom50()) ? 1 : 0);
                    } else {
                        v.setVZeroDmg(state.getPlayerForRead().getAccumulatedDamage(), state.getVExtra(properties.zeroDmgProbVExtraIdx));
                    }
                }
                @Override public void updateQValues(GameState state, VArray v) {}
            });
        }
        properties.compileExtraTrainingTarget();
        properties.nnInputProperties = new NNInputSchema();
        properties.nnInputProperties.setup(this);
        properties.inputLen = properties.nnInputProperties.inputLen;
        properties.v_total_len = 3;
        for (var target : properties.extraTrainingTargets) {
            properties.v_total_len += target.getNumberOfTargets();
        }

        // mcts related fields
        terminalAction = -100;
        transpositions = new HashMap<>();
        if (Configuration.UPDATE_TRANSPOSITIONS_ON_ALL_PATH) {
            transpositionsParent = new HashMap<>();
        }
    }

    private void registerPotionTrainingTargets() {
        for (int i = 0; i < properties.potions.size(); i++) {
            if (properties.potions.get(i) instanceof Potion.FairyInABottle || properties.toyOrnithopter != null) {
                int _i = i;
                properties.addExtraTrainingTarget((properties.potions.get(i) + String.valueOf(i)).replace(" ", ""), new GameProperties.TrainingTargetRegistrant() {
                    @Override public void setVExtraIdx(GameProperties properties, int idx) {
                        properties.potionsVExtraIdx[_i] = idx;
                    }
                }, new TrainingTarget() {
                    @Override public void fillVArray(GameState state, VArray v, int isTerminal) {
                        if (isTerminal != 0) {
                            if (state.potionsState[_i * 3] == 1 || state.potionsState[_i * 3 + 2] == 0) {
                                v.setVExtra(state.properties.potionsVExtraIdx[_i], 1);
                            } else {
                                v.setVExtra(state.properties.potionsVExtraIdx[_i], 0);
                            }
                        } else {
                            if (state.potionsState[_i * 3 + 2] == 0) {
                                v.setVExtra(state.properties.potionsVExtraIdx[_i], 1);
                            } else if (state.potionsState[_i * 3] == 0) {
                                v.setVExtra(state.properties.potionsVExtraIdx[_i], 0);
                            } else {
                                v.setVExtra(state.properties.potionsVExtraIdx[_i], state.getVExtra(state.properties.potionsVExtraIdx[_i]));
                            }
                        }
                    }

                    @Override public void updateQValues(GameState state, VArray v) {
                        if (properties.potions.get(_i) instanceof Potion.FairyInABottle pot) {
                            v.add(V_HEALTH_IDX, pot.getHealAmount(state) * v.get(GameState.V_EXTRA_IDX_START + state.properties.potionsVExtraIdx[_i]) / state.getPlayerForRead().getMaxHealth());
                        } else if (!state.isEncounter(PredefinedEncounter.CORRUPT_HEART)) {
                            v.add(V_HEALTH_IDX, 5 * v.get(GameState.V_EXTRA_IDX_START + state.properties.potionsVExtraIdx[_i]) / state.getPlayerForRead().getMaxHealth());
                        }
                    }
                });
            }
        }
    }

    private int[] findCardThatCanHealIdxes(List<Card> cards, List<Relic> relics) {
        boolean hasBirdFaceUrn = false;
        for (Relic relic : relics) {
            if (relic instanceof Relic.BirdFacedUrn) {
                hasBirdFaceUrn = true;
            }
        }
        List<Integer> idxes = new ArrayList<>();
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).healPlayer) {
                idxes.add(i);
            } else if (hasBirdFaceUrn && cards.get(i).cardType == Card.POWER) {
                idxes.add(i);
            }
        }
        return idxes.isEmpty() ? null : idxes.stream().mapToInt(Integer::intValue).toArray();
    }

    private int[] findUpgradeIdxes(List<Card> cards) {
        int[] r = new int[cards.size()];
        Arrays.fill(r, -1);
        for (int i = 0; i < r.length; i++) {
            var upgrade = cards.get(i).getUpgrade(properties);
            if (upgrade != null) {
                r[i] = properties.findCardIndex(upgrade);
            }
        }
        return r;
    }

    private int[] findTemporaryDowngradeIdxes(List<Card> cards) {
        int[] r = new int[cards.size()];
        Arrays.fill(r, -1);
        for (int i = 0; i < r.length; i++) {
            var downgrade = cards.get(i).getTemporarilyDowngraded(properties);
            if (!cards.get(i).equals(downgrade)) {
                r[i] = properties.findCardIndex(downgrade);
            }
        }
        return r;
    }

    private int[] findTemporaryDowngradeReverseIdxes(List<Card> cards) {
        int[] r = new int[cards.size()];
        Arrays.fill(r, -1);
        for (int i = 0; i < r.length; i++) {
            if (cards.get(i).isTemporarilyDowngraded()) {
                r[i] = properties.findCardIndex(cards.get(i).removeTemporarilyDowngradedMod(properties));
            }
        }
        return r;
    }

    private int[] findBoundCardIdxes(List<Card> cards) {
        int[] r = new int[cards.size()];
        Arrays.fill(r, -1);
        for (int i = 0; i < r.length; i++) {
            if (!cards.get(i).isBound()) {
                r[i] = properties.findCardIndex(cards.get(i).getBoundIfPossible());
            }
        }
        return r;
    }

    private int[] getReverseIdxes(int[] idxes) {
        var reverseIndexes = new int[properties.cardDict.length];
        Arrays.fill(reverseIndexes, -1);
        for (int i = 0; i < idxes.length; i++) {
            if (idxes[i] >= 0) {
                reverseIndexes[idxes[i]] = i;
            }
        }
        return reverseIndexes;
    }

    private int[] findDiscardToKeepTrackOf(HashSet<Card> discardSet, List<Card> cards, List<Potion> potions) {
        Set<Integer> l = discardSet.stream().map((x) -> properties.findCardIndex(x)).collect(Collectors.toSet());
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).exhaustWhenPlayed && getCardEnergyCost(i) >= 0) {
                l.add(i);
            }
            if (cards.get(i).cardType == Card.POWER) {
                l.add(i);
            }
            if (cards.get(i).ethereal() && getCardEnergyCost(i) >= 0) {
                l.add(i);
            }
            if (cards.get(i).exhaustNonAttacks) {
                for (int j = 0; j < cards.size(); j++) {
                    if (cards.get(j).cardType != Card.ATTACK) {
                        l.add(j);
                    }
                }
            }
            if (cards.get(i).exhaustAttacks) {
                for (int j = 0; j < cards.size(); j++) {
                    if (cards.get(j).cardType == Card.ATTACK) {
                        l.add(j);
                    }
                }
            }
            if (cards.get(i).exhaustSkill) {
                for (int j = 0; j < cards.size(); j++) {
                    if (cards.get(j).cardType == Card.SKILL) {
                        l.add(j);
                    }
                }
            }
            if (cards.get(i).discardNonAttack) {
                for (int j = 0; j < cards.size(); j++) {
                    if (cards.get(j).cardType != Card.ATTACK) {
                        l.add(j);
                    }
                }
            }
            if (cards.get(i).entityProperty.selectFromDiscard || cards.get(i).canExhaustAnyCard || cards.get(i).canDiscardAnyCard) {
                for (int j = 0; j < cards.size(); j++) {
                    l.add(j);
                }
            }
        }
        for (Potion potion : potions) {
            if (potion.entityProperty.selectFromDiscard) {
                for (int j = 0; j < cards.size(); j++) {
                    l.add(j);
                }
            }
        }
        if (properties.upgradeIdxes != null) {
            for (int i = 0; i < properties.upgradeIdxes.length; i++) {
                if (properties.upgradeIdxes[i] >= 0) {
                    l.add(i);
                    l.add(properties.upgradeIdxes[i]);
                }
            }
        }
        return l.stream().filter((x) -> !properties.cardDict[x].isTmpModifiedUntilEndOfTurnCard() && properties.cardDict[x].getCardWithOriginalNumber() == null).sorted().mapToInt(Integer::intValue).toArray();
    }

    private int[] findSelect1OutOf3CardsToKeepTrackOf(List<Card> cards, List<Relic> relics, List<Potion> potions) {
        List<Integer> idxes = new ArrayList<>();
        cards.forEach(c -> c.getPossibleSelect1OutOf3Cards(properties).forEach((card) -> idxes.add(properties.findCardIndex(card))));
        potions.forEach(potion -> potion.getPossibleSelect1OutOf3Cards(properties).forEach((card) -> idxes.add(properties.findCardIndex(card))));
        relics.forEach(relic -> relic.getPossibleSelect1OutOf3Cards(properties).forEach((card) -> idxes.add(properties.findCardIndex(card))));
        if (Configuration.HEART_GAUNTLET_CARD_REWARD) {
            CardManager.getPossibleSelect1OutOf3CardsFromRewardScreen(properties.character).forEach((card) -> idxes.add(properties.findCardIndex(card)));
        }
        return idxes.stream().distinct().mapToInt(Integer::intValue).sorted().toArray();
    }

    private Tuple<Set<Card>, Set<Card>> getPossibleCardsFromScenario(List<Card> cardList, List<Enemy> enemies, List<Relic> relics, List<Potion> potions, int preBattleScenariosIdx) {
        var set = new HashSet<>(cardList);
        var discardSet = new HashSet<Card>();
        if (preBattleScenariosIdx >= 0) {
            addPossibleGeneratedCardsFromListOfCard(properties.preBattleScenarios.getPossibleGeneratedCards(preBattleScenariosIdx), set, discardSet);
        }
        if (properties.randomization != null) {
            addPossibleGeneratedCardsFromListOfCard(properties.randomization.getPossibleGeneratedCards(), set, discardSet);
        }
        boolean anyCanForge = set.stream().anyMatch(c -> c.entityProperty.canForge);
        if (!anyCanForge) anyCanForge = relics.stream().anyMatch(r -> r.entityProperty.canForge);
        if (!anyCanForge) anyCanForge = potions.stream().anyMatch(p -> p.entityProperty.canForge);
        if (!anyCanForge) anyCanForge = enemies.stream().anyMatch(e -> e.properties.entityProperty.canForge);
        if (anyCanForge) {
            set.add(new CardColorless2.SovereignBlade());
        }
        do {
            var newSet = new HashSet<>(set);
            for (Card c : set) {
                addPossibleGeneratedCardsFromListOfCard(c.getPossibleGeneratedCards(properties, set.stream().toList()), newSet, discardSet);
            }
            for (Relic relic : relics) {
                if (relic.isRelicEnabledInScenario(preBattleScenariosIdx)) {
                    addPossibleGeneratedCardsFromListOfCard(relic.getPossibleGeneratedCards(properties, set.stream().toList()), newSet, discardSet);
                }
            }
            for (Potion potion : potions) {
                addPossibleGeneratedCardsFromListOfCard(potion.getPossibleGeneratedCards(properties, set.stream().toList()), newSet, discardSet);
            }
            for (Enemy enemy : enemies) {
                addPossibleGeneratedCardsFromListOfCard(enemy.getPossibleGeneratedCards(properties, set.stream().toList()), newSet, discardSet);
            }
            if (Configuration.HEART_GAUNTLET_CARD_REWARD) {
                addPossibleGeneratedCardsFromListOfCard(CardManager.getPossibleSelect1OutOf3CardsFromRewardScreen(properties.character), newSet, discardSet);
            }
            if (set.size() == newSet.size()) {
                break;
            }
            set = newSet;
        } while (true);

        var newSet = new HashSet<>(set);
        for (Card c : set) {
            addPossibleGeneratedCardsFromListOfCard(c.getPossibleTransformTmpCostCards(set.stream().toList()), newSet, null);
        }
        for (Relic relic : relics) {
            addPossibleGeneratedCardsFromListOfCard(relic.getPossibleTransformTmpCostCards(properties, set.stream().toList()), newSet, null);
        }
        return new Tuple<>(newSet, discardSet);
    }

    private List<Card> collectAllPossibleCards(List<Card> cardList, List<Enemy> enemies, List<Relic> relics, List<Potion> potions) {
        Set<Card> set;
        var discardSet = new HashSet<Card>();
        if (properties.preBattleScenarios != null) {
            set = new HashSet<>();
            for (int i = 0; i < properties.preBattleScenarios.listRandomizations().size(); i++) {
                var scenarioCards = getPossibleCardsFromScenario(cardList, enemies, relics, potions, i);
                set.addAll(scenarioCards.v1());
                discardSet.addAll(scenarioCards.v2());
            }
        } else {
            var scenarioCards = getPossibleCardsFromScenario(cardList, enemies, relics, potions, -1);
            set = scenarioCards.v1();
            discardSet.addAll(scenarioCards.v2());
        }

        if (Configuration.COMPACT_ENCODING_FOR_UNLIMITED_CARD_MAX_COPIES > 0) {
            Set<Card> phantomCardCandidates = set.stream().map(Card::getCardWithOriginalNumber).filter(Objects::nonNull).collect(Collectors.toSet());
            for (Card candidate : phantomCardCandidates) {
                for (int i = 0; i < Configuration.COMPACT_ENCODING_FOR_UNLIMITED_CARD_MAX_COPIES + 1; i++) {
                    set.add(candidate.makePhantomCopy(i));
                }
            }
        }

        var cards = new ArrayList<>(set);
        cards.sort((o1, o2) -> {
            if (!o1.isTmpModifiedUntilEndOfTurnCard() && o2.isTmpModifiedUntilEndOfTurnCard()) {
                return -1;
            } else if (o1.isTmpModifiedUntilEndOfTurnCard() && !o2.isTmpModifiedUntilEndOfTurnCard()) {
                return 1;
            } else {
                return o1.cardName.compareTo(o2.cardName);
            }
        });
        properties.cardDict = new Card[cards.size()];
        for (int i = 0; i < cards.size(); i++) {
            properties.cardDict[i] = cards.get(i);
        }
        properties.realCardsLen = (int) cards.stream().takeWhile((card) -> !card.isTmpModifiedUntilEndOfTurnCard()).count();
        if (properties.realCardsLen != cards.size()) {
            properties.tmp0CostCardTransformIdxes = new int[cards.size()];
            properties.tmpModifiedCardReverseTransformIdxes = new int[cards.size()];
            Arrays.fill(properties.tmp0CostCardTransformIdxes, -1);
            Arrays.fill(properties.tmpModifiedCardReverseTransformIdxes, -1);
            for (int i = 0; i < cards.size(); i++) {
                if (properties.cardDict[i].isTmpModifiedCard()) {
                    var reverseCard = properties.cardDict[i].wrapAfterPlay(properties.cardDict[i].getBaseCard());
                    properties.tmpModifiedCardReverseTransformIdxes[i] = properties.findCardIndex(reverseCard);
                } else {
                    properties.tmp0CostCardTransformIdxes[i] = properties.findCardIndex(properties.cardDict[i].getTemporaryCostIfPossible(0));
                }
            }
        }
        properties.cardIdxToNNCardIdx = new int[cards.size()];
        HashMap<Card, PhantomCardGroup> phantomCardsGroupMap = new HashMap<>();
        Arrays.fill(properties.cardIdxToNNCardIdx, -1000000);
        for (int i = 0; i < cards.size(); i++) {
            var baseNumberCard = cards.get(i).getCardWithOriginalNumber();
            if (baseNumberCard == null) {
                properties.cardIdxToNNCardIdx[i] = properties.NNCardIdxLen++;
                if (!cards.get(i).isTmpModifiedUntilEndOfTurnCard()) {
                    properties.NNRealCardIdxLen++;
                }
                if (cards.get(i).isPhantom()) {
                    var baseNumberCard2 = cards.get(i).unmakePhantomCopy();
                    var group = phantomCardsGroupMap.computeIfAbsent(baseNumberCard2, k -> new PhantomCardGroup(baseNumberCard2));
                    if (group.phantomCardIdxStart < 0) {
                        var idx = cards.indexOf(group.card.makePhantomCopy(0));
                        if (idx >= 0) {
                            group.phantomCardIdxStart = idx;
                        }
                    }
                }
            } else {
                var group = phantomCardsGroupMap.computeIfAbsent(baseNumberCard, k -> new PhantomCardGroup(baseNumberCard));
                group.cardIdxes.add(i);
            }
        }
        properties.NNCardIdxtoCardIdx = new int[properties.NNCardIdxLen];
        for (int i = 0; i < cards.size(); i++) {
            if (properties.cardIdxToNNCardIdx[i] >= 0) {
                properties.NNCardIdxtoCardIdx[properties.cardIdxToNNCardIdx[i]] = i;
            }
        }
        properties.phantomCardsGroups = phantomCardsGroupMap.values().stream().toList();
        properties.cardToPhantomCardsGroupsIdx = new int[cards.size()];
        Arrays.fill(properties.cardToPhantomCardsGroupsIdx, -1);
        for (int i = 0; i < properties.phantomCardsGroups.size(); i++) {
            var group = properties.phantomCardsGroups.get(i);
            for (int j = 0; j < group.cardIdxes.size(); j++) {
                properties.cardToPhantomCardsGroupsIdx[group.cardIdxes.get(j)] = i;
            }
        }
        properties.phantomCardToPhantomCardsGroupsIdx = new int[cards.size()];
        Arrays.fill(properties.phantomCardToPhantomCardsGroupsIdx, -1);
        for (int i = 0; i < cards.size(); i++) {
            if (cards.get(i).isPhantom()) {
                properties.phantomCardToPhantomCardsGroupsIdx[i] = properties.cardToPhantomCardsGroupsIdx[cards.indexOf(cards.get(i).unmakePhantomCopy())];
            }
        }
        properties.perm0CostCardTransformIdxes = new int[cards.size()];
        Arrays.fill(properties.perm0CostCardTransformIdxes, -1);
        for (int i = 0; i < cards.size(); i++) {
            properties.perm0CostCardTransformIdxes[i] = properties.findCardIndex(properties.cardDict[i].getPermCostIfPossible(0));
        }

        properties.upgradeIdxes = findUpgradeIdxes(cards);
        properties.temporaryDowngradeIdxes = findTemporaryDowngradeIdxes(cards);
        properties.temporaryDowngradeReverseIdxes = findTemporaryDowngradeReverseIdxes(cards);
        properties.boundCardIdxes = findBoundCardIdxes(cards);
        properties.boundCardReverseIdxes = getReverseIdxes(properties.boundCardIdxes);
        properties.discardIdxes = findDiscardToKeepTrackOf(discardSet, cards, potions);
        properties.discardReverseIdxes = new int[properties.realCardsLen];
        for (int i = 0; i < properties.discardIdxes.length; i++) {
            properties.discardReverseIdxes[properties.discardIdxes[i]] = i;
        }
        return cards;
    }

    private static void addPossibleGeneratedCardsFromListOfCard(List<Card> c, HashSet<Card> newSet, HashSet<Card> discardSet) {
        for (Card possibleCard : c) {
            newSet.add(possibleCard);
            if (possibleCard instanceof Card.CardWrapper w && (w.isTmpRetain() || w.isTmpChangeCost() || w.isTmpUntilPlayedCost())) {
                newSet.add(possibleCard.getBaseCard());
                if (discardSet != null) discardSet.add(possibleCard.getBaseCard());
            } else {
                if (discardSet != null) discardSet.add(possibleCard);
            }
        }
    }

    private GameState(GameState other) {
        properties = other.properties;

        actionCtx = other.actionCtx;
        actionCardCloneSource = other.actionCardCloneSource;
        handArr = other.handArr;
        handArrLen = other.handArrLen;
        discardArr = other.discardArr;
        discardArrLen = other.discardArrLen;
        deckArr = other.deckArr;
        deckArrLen = other.deckArrLen;
        deckArrFixedDrawLen = other.deckArrFixedDrawLen;
        exhaustArr = other.exhaustArr;
        exhaustArrLen = other.exhaustArrLen;
        if (other.chosenCardsArr != null) {
            chosenCardsArr = other.chosenCardsArr;
            chosenCardsArrLen = other.chosenCardsArrLen;
        }
        nightmareCards = other.nightmareCards;
        nightmareCardsLen = other.nightmareCardsLen;
        energy = other.energy;
        starResource = other.starResource;
        turnNum = other.turnNum;
        realTurnNum = other.realTurnNum;
        actionsInCurTurn = other.actionsInCurTurn;
        playerTurnStartMaxPossibleHealth = other.playerTurnStartMaxPossibleHealth;
        playerTurnStartPotionCount = other.playerTurnStartPotionCount;
        playerTurnStartMaxPossibleGold = other.playerTurnStartMaxPossibleGold;
        playerTurnStartMaxRitualDagger = other.playerTurnStartMaxRitualDagger;
        preBattleRandomizationIdxChosen = other.preBattleRandomizationIdxChosen;
        preBattleScenariosChosenIdx = other.preBattleScenariosChosenIdx;
        battleRandomizationIdxChosen = other.battleRandomizationIdxChosen;
        startOfBattleActionIdx = other.startOfBattleActionIdx;
        skipInteractiveModeSetup = other.skipInteractiveModeSetup;
        isStartOfTurnPhase = other.isStartOfTurnPhase;
        energyRefill = other.energyRefill;
        player = other.player;
        enemies = other.enemies;
        enemiesAlive = other.enemiesAlive;
        currentAction = other.currentAction;
        currentlyPlayedCardIdx = other.currentlyPlayedCardIdx;
        drawOrder = other.drawOrder;
        searchRandomGen = other.searchRandomGen;
        if (other.gameActionDeque != null && other.gameActionDeque.size() > 0) {
            gameActionDeque = new CircularArray<>(other.gameActionDeque);
        }
        potionsState = other.potionsState;
        currentEncounter = other.currentEncounter;
        other.enemiesCloned = false;
        other.counterCloned = false;
        other.playerCloned = false;
        other.handCloned = false;
        other.deckCloned = false;
        other.discardCloned = false;
        other.exhaustCloned = false;
        other.drawOrderCloned = false;
        other.potionsStateCloned = false;

        buffs = other.buffs;
        counter = other.counter;
        select1OutOf3CardsIdxes = other.select1OutOf3CardsIdxes;
        if (other.orbs != null) {
            orbs = Arrays.copyOf(other.orbs, other.orbs.length); // todo: make it copy on write
        }
        focus = other.focus;
        stance = other.stance;
        scryCardIsKept = other.scryCardIsKept;
        scryCurrentCount = other.scryCurrentCount;
        lastCardPlayedType = other.lastCardPlayedType;

        legalActions = other.legalActions;
        terminalAction = -100;
        if (properties.multithreadedMTCS) {
            lock = new ReentrantReadWriteLock();
            virtualLoss = new AtomicInteger();
        }
    }

    public GameState clone(boolean keepTranspositions) {
        GameState clone = new GameState(this);
        if (keepTranspositions) {
            clone.transpositions = transpositions;
            clone.transpositionsLock = transpositionsLock;
            clone.transpositionsParent = transpositionsParent;
        } else {
            clone.transpositions = new HashMap<>();
            clone.transpositionsLock = properties.multithreadedMTCS ? new ReentrantLock() : null;
            if (Configuration.UPDATE_TRANSPOSITIONS_ON_ALL_PATH) clone.transpositionsParent = new HashMap<>();
        }
        return clone;
    }

    public int draw(int count) {
        return draw(count, false);
    }

    public int draw(int count, boolean startOfTurnShuffle) {
        if (count == 0 || hasBuff(PlayerBuff.NO_CARD_DRAW_FOR_THE_TURN)) {
            return -1;
        }
        if (properties.fiddle != null && properties.fiddle.isRelicEnabledInScenario(this) && !isStartOfTurnPhase) {
            return -1;
        }
        boolean triggerShuffleEffect = discardArrLen > 0;
        count = Math.min(GameState.HAND_LIMIT - handArrLen, count);
        boolean firstRandomDraw = true;
        int drawnIdx = -1;
        for (int c = 0; c < count; c++) {
            if (handArrLen >= GameState.HAND_LIMIT) {
                // note: if onDrawHandler draws, count become inaccurate
                break;
            }
            if (deckArrLen == 0 && (discardArrLen > 0 || triggerShuffleEffect)) {
                if (discardArrLen == 0) {
                    triggerShuffleEffect = false;
                }
                reshuffle(startOfTurnShuffle);
            }
            if (deckArrLen == 0) {
                return -1;
            }
            int i, cardIdx;
            if (deckArrFixedDrawLen > 0) {
                cardIdx = deckArr[deckArrLen - 1];
                drawnIdx = cardIdx;
                addCardToHand(cardIdx);
                deckArrLen--;
                deckArrFixedDrawLen--;
                if (properties.enableSL != null && properties.isTraining) {
                    setIsStochastic();
                }
            } else if (drawOrder.size() > 0) {
                i = getDrawOrderForWrite().peekTop();
                int prevLen = drawOrder.size();
                if (!drawCardByIdx(i, true)) {
                    continue;
                }
                if (prevLen == drawOrder.size()) {
                    getDrawOrderForWrite().drawTop();
                }
                cardIdx = i;
                drawnIdx = cardIdx;
            } else {
                i = getSearchRandomGen().nextInt(this.deckArrLen, RandomGenCtx.CardDraw);
                setIsStochastic();
                if (properties.enableSL == null && (properties.makingRealMove || properties.doingComparison)) {
                    Arrays.sort(getDeckArrForWrite(), 0, this.deckArrLen);
                }
                cardIdx = deckArr[i];
                addCardToHand(deckArr[i]);
                if (properties.makingRealMove || properties.stateDescOn) {
                    if (firstRandomDraw) {
                        getStateDesc().append(getStateDesc().length() > 0 ? "; " : "").append("Draw ");
                        firstRandomDraw = false;
                    }
                    if (getStateDesc().charAt(getStateDesc().length() - 1) != ' ') {
                        getStateDesc().append(", ");
                    }
                    getStateDesc().append(properties.cardDict[deckArr[i]].cardName);
                }
                getDeckArrForWrite()[i] = deckArr[deckArrLen - 1];
                deckArrLen -= 1;
                drawnIdx = cardIdx;
            }
            if (properties.sneckoDebuffCounterIdx >= 0 && getCounterForRead()[properties.sneckoDebuffCounterIdx] > 0) {
                var sneckoGroup = properties.sneckoGroups[cardIdx];
                if (sneckoGroup != null) {
                    removeCardFromHand(cardIdx);
                    if (sneckoGroup.indexes.length == 1) {
                        cardIdx = sneckoGroup.indexes[0];
                        addCardToHand(cardIdx);
                    } else {
                        cardIdx = sneckoGroup.indexes[getSearchRandomGen().nextInt(sneckoGroup.indexes.length, RandomGenCtx.Snecko, new Tuple<>(this, cardIdx))];
                        addCardToHand(cardIdx);
                    }
                }
            }
            if (shouldBindStartOfTurnDraw() && properties.boundCardIdxes[cardIdx] >= 0) {
                int boundCardIdx = properties.boundCardIdxes[cardIdx];
                removeCardFromHand(cardIdx);
                addCardToHand(boundCardIdx);
                cardIdx = boundCardIdx;
                getCounterForWrite()[properties.chainsOfBindingCounterIdx]--;
            }
            for (var handler : properties.onCardDrawnHandlers) {
                handler.handle(this, cardIdx, -1, -1, -1, null, -1);
            }
        }
        return drawnIdx;
    }

    private boolean shouldBindStartOfTurnDraw() {
        if (properties.chainsOfBindingCounterIdx < 0 || !isStartOfTurnPhase) {
            return false;
        }
        int chainsOfBinding = getCounterForRead()[properties.chainsOfBindingCounterIdx];
        return (chainsOfBinding & (1 << 8)) != 0 && (chainsOfBinding & 0xFF) > 0;
    }

    public int drawOneCardSpecial() {
        if (deckArrLen == 0 && discardArrLen > 0) {
            reshuffle(false);
        }
        if (deckArrLen == 0) {
            return -1;
        }
        int cardIdx;
        if (deckArrFixedDrawLen > 0) {
            cardIdx = deckArr[deckArrLen - 1];
            deckArrFixedDrawLen--;
            deckArrLen -= 1;
        } else if (drawOrder.size() > 0) {
            cardIdx = getDrawOrderForWrite().peekTop();
            int prevLen = drawOrder.size();
            if (!drawCardByIdx(cardIdx, false)) {
                return -1;
            }
            if (prevLen == drawOrder.size()) {
                getDrawOrderForWrite().drawTop();
            }
        }  else {
            setIsStochastic();
            var idx = getSearchRandomGen().nextInt(this.deckArrLen, RandomGenCtx.CardDraw);
            cardIdx = deckArr[idx];
            getDeckArrForWrite()[idx] = deckArr[deckArrLen - 1];
            deckArrLen -= 1;
        }
        return cardIdx;
    }

    public int takeRandomCardFromDeck() {
        if (deckArrLen == 0) {
            return -1;
        }
        setIsStochastic();
        int idx = getSearchRandomGen().nextInt(deckArrLen, RandomGenCtx.CardDraw);
        int cardIdx = deckArr[idx];
        getDeckArrForWrite()[idx] = deckArr[deckArrLen - 1];
        deckArrLen--;
        if (deckArrFixedDrawLen > 0) {
            deckArrFixedDrawLen--;
        }
        return cardIdx;
    }

    private boolean isCardPlayBlocked() {
        return (properties.timeEaterCounterIdx >= 0 && counter[properties.timeEaterCounterIdx] >= 12) ||
            (properties.encoreCounterIdx >= 0 && counter[properties.encoreCounterIdx] >= 2) ||
            (properties.normalityCounterIdx >= 0 && counter[properties.normalityCounterIdx] >= 3 && GameStateUtils.getCardCount(getHandArrForRead(), handArrLen, properties.normalityCardIdx) > 0) ||
            (properties.slothCounterIdx >= 0 && counter[properties.slothCounterIdx] > 0 && properties.cardsPlayedThisTurnCounterIdx >= 0 && counter[properties.cardsPlayedThisTurnCounterIdx] >= 3) ||
            (properties.velvetChokerCounterIdx >= 0 && counter[properties.velvetChokerCounterIdx] >= 6);
    }

    private int getCardEnergyCost(int cardIdx) {
        int cost = properties.cardDict[cardIdx].energyCost(this);
        if (hasBuff(PlayerBuff.CORRUPTION) && properties.cardDict[cardIdx].cardType == Card.SKILL) {
            cost = 0;
        } else if (properties.blueCandle != null && properties.blueCandle.isRelicEnabledInScenario(this) && properties.cardDict[cardIdx].cardType == Card.CURSE) {
            cost = 0;
        } else if (properties.medicalKit != null && properties.medicalKit.isRelicEnabledInScenario(this) && properties.cardDict[cardIdx].cardType == Card.STATUS) {
            cost = 0;
        } else if (properties.swivelCounterIdx >= 0 && counter[properties.swivelCounterIdx] > 0 && properties.cardDict[cardIdx].cardType == Card.ATTACK) {
            cost = 0;
        } else if (properties.unrelentingCounterIdx >= 0 && counter[properties.unrelentingCounterIdx] > 0 && properties.cardDict[cardIdx].cardType == Card.ATTACK) {
            cost = 0;
        } else if (properties.nextEtherealCostZeroCounterIdx >= 0 && counter[properties.nextEtherealCostZeroCounterIdx] > 0 && properties.cardDict[cardIdx].ethereal() && cost > 0) {
            cost = 0;
        } else if (properties.voidFormCounterIdx >= 0 && (counter[properties.voidFormCounterIdx] & 0xFF) > 0 && cost > 0) {
            cost = 0;
        } else if (properties.brilliantScarfCounterIdx >= 0 && counter[properties.brilliantScarfCounterIdx] == 5 && cost > 0) {
            cost = 0;
        } else if (properties.synthesisCounterIdx >= 0 && counter[properties.synthesisCounterIdx] >= 0 && properties.cardDict[cardIdx].cardType == Card.POWER) {
            cost = 0;
        }
        if (properties.spikedGauntlets != null && properties.spikedGauntlets.isRelicEnabledInScenario(this) && properties.cardDict[cardIdx].cardType == Card.POWER) {
            cost++;
        }
        if (properties.borrowedTimeCounterIdx >= 0) {
            cost += counter[properties.borrowedTimeCounterIdx];
        }
        if (properties.madScienceCuriousCounterIdx >= 0 && properties.cardDict[cardIdx].cardType == Card.POWER) {
            cost -= counter[properties.madScienceCuriousCounterIdx];
            cost = Math.max(0, cost);
        }
        return cost;
    }

    public void setActionCtx(GameActionCtx ctx, GameAction action, Class cloneSource) {
        switch (ctx) {
        case PLAY_CARD -> {
            currentAction = null;
            select1OutOf3CardsIdxes = null;
            actionCtx = ctx;
            this.actionCardCloneSource = null;
        }
        case SELECT_ENEMY, SELECT_CARD_HAND, SELECT_CARD_DISCARD, SELECT_CARD_EXHAUST, SELECT_CARD_DECK, SCRYING, SELECT_CARD_1_OUT_OF_MANY -> {
            currentAction = action;
            actionCtx = ctx;
            this.actionCardCloneSource = cloneSource;
        }
        default -> actionCtx = ctx;
        }
    }

    public GameActionCtx getActionCtx() {
        return actionCtx;
    }

    // Returns -1 if there are 0 unique selectable cards, the card index if exactly 1,
    // or Integer.MIN_VALUE if there are more than 1.
    private int countUniqueSelectableCards(short[] arr, int len, Card card) {
        int lastIdx = -1;
        boolean[] seen = new boolean[properties.cardDict.length];
        for (int j = 0; j < len; j++) {
            if (!seen[arr[j]]) {
                if (card != null && !card.canSelectCard(properties.cardDict[arr[j]])) {
                    continue;
                }
                if (lastIdx >= 0) {
                    return Integer.MIN_VALUE;
                }
                lastIdx = arr[j];
                seen[arr[j]] = true;
            }
        }
        return lastIdx;
    }

    public boolean playCard(GameAction action, int selectIdx,
                            boolean runActionQueueOnEnd, // need to set to prevent running action queue while already in action queue execution
                            Class cloneSource, // cloned card source
                            boolean useEnergy, // when cloning/havoc/etc., do not use energy
                            boolean removeFromHand,
                            int overrideEnergyCost, // when cloning, need to know cost of X card to use
                            int overrideStarCost,
                            int cloneParentLocation // when cloning, need to transform the prev card (e.g. Streamline)
    ) {
        int cardIdx = action.idx();
        int lastSelectedIdx = -1;
        boolean cardPlayedSuccessfully = true;
        boolean selectEnemyFailed = false;
        boolean targetHalfAlive = false;
        int energyCost = overrideEnergyCost >= 0 ? overrideEnergyCost : getCardEnergyCost(cardIdx);
        int realEnergyCost = energyCost;
        int starUsed = overrideStarCost >= 0 ? overrideStarCost : properties.cardDict[cardIdx].starCost;
        if (overrideStarCost < 0 && properties.cardDict[cardIdx].isXStarCost) {
            starUsed = starResource;
        }
        if (properties.cardDict[cardIdx].isXCost && properties.chemicalX != null &&
            properties.chemicalX.isRelicEnabledInScenario(this)) {
            energyCost += 2;
        }

        if (actionCtx == GameActionCtx.PLAY_CARD && hasBuff(PlayerBuff.BOUND_CARD_PLAYED) && properties.cardDict[cardIdx].isBound()) {
            return false;
        }
        if (properties.normalityCounterIdx >= 0 && counter[properties.normalityCounterIdx] >= 3 && GameStateUtils.getCardCount(getHandArrForRead(), handArrLen, properties.normalityCardIdx) > 0) {
            return false;
        } else if (properties.encoreCounterIdx >= 0 && counter[properties.encoreCounterIdx] >= 2 && actionCtx == GameActionCtx.PLAY_CARD) {
            return false;
        } else if (properties.velvetChokerCounterIdx >= 0 && getCounterForRead()[properties.velvetChokerCounterIdx] >= 6 && actionCtx == GameActionCtx.PLAY_CARD) {
            return false;
        } else if (properties.timeEaterCounterIdx >= 0 && getCounterForRead()[properties.timeEaterCounterIdx] == 12 && cardIdx != properties.wellLaidPlansCardIdx) {
            return false;
        }
        if (actionCtx == GameActionCtx.PLAY_CARD) {
            currentlyPlayedCardIdx = cardIdx;
            checkWristBladeBuffForZeroCostAttack(cardIdx);
            if (!removeFromHand && cloneSource == null && (properties.havocCounterIdx < 0 || getCounterForRead()[properties.havocCounterIdx] == 0)) {
                removeCardFromHand(cardIdx);
            }
            if (realEnergyCost < 0) {
                if (properties.cardDict[cardIdx].cardType == Card.CURSE || properties.cardDict[cardIdx].cardType == Card.STATUS) {
                    addCardToDiscard(cardIdx);
                }
                if (runActionQueueOnEnd) {
                    runActionsInQueueIfNonEmpty();
                }
                return false;
            }
            if (!properties.cardDict[cardIdx].delayUseEnergy && useEnergy) {
                energy -= realEnergyCost;
                for (int i = 0; i < properties.onEnergySpendHandlers.size(); i++) {
                    properties.onEnergySpendHandlers.get(i).handle(this, realEnergyCost);
                }
            }
            if (starUsed > 0 && useEnergy && !(properties.voidFormCounterIdx >= 0 && (counter[properties.voidFormCounterIdx] & 0xFF) > 0)) {
                starResource -= starUsed;
                for (int i = 0; i < properties.onStarChangeHandlers.size(); i++) {
                    properties.onStarChangeHandlers.get(i).handle(this, -starUsed);
                }
            }
            if (cardIdx >= properties.realCardsLen) {
                cardIdx = properties.tmpModifiedCardReverseTransformIdxes[cardIdx];
                action = properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][cardIdx];
            }
            for (var handler : properties.onPreCardPlayedHandlers) {
                handler.handle(this, cardIdx, lastSelectedIdx, energyCost, starUsed, cloneSource, -1);
            }
            if (properties.cardDict[cardIdx].entityProperty.selectEnemy) {
                setActionCtx(GameActionCtx.SELECT_ENEMY, action, cloneSource);
            } else if (properties.cardDict[cardIdx].entityProperty.selectFromHand && !properties.cardDict[cardIdx].selectFromHandLater) {
                setActionCtx(GameActionCtx.SELECT_CARD_HAND, action, cloneSource);
            } else if (properties.cardDict[cardIdx].entityProperty.selectFromDiscard && !properties.cardDict[cardIdx].selectFromDiscardLater) {
                setActionCtx(GameActionCtx.SELECT_CARD_DISCARD, action, cloneSource);
            } else if (properties.cardDict[cardIdx].entityProperty.selectFromExhaust) {
                setActionCtx(GameActionCtx.SELECT_CARD_EXHAUST, action, cloneSource);
            } else if (properties.cardDict[cardIdx].entityProperty.selectFromDeck && !properties.cardDict[cardIdx].selectFromDeckLater) {
                setActionCtx(GameActionCtx.SELECT_CARD_DECK, action, cloneSource);
            }
        }

        boolean isCardPlayed = !isBeginTurnAction(currentAction);

        do {
            if (actionCtx == GameActionCtx.SELECT_ENEMY) {
                int targetableEnemies = 0;
                int idx = -1;
                for (int i = 0; i < enemies.size(); i++) {
                    if (enemies.get(i).isTargetable()) {
                        targetableEnemies++;
                        idx = i;
                    }
                }
                if (selectIdx >= 0) {
                    var e = getEnemiesForRead().get(selectIdx);
                    if (e.isAlive()) {
                        lastSelectedIdx = selectIdx;
                        onSelectEnemy(selectIdx);
                        setActionCtx(properties.cardDict[cardIdx].play(this, selectIdx, energyCost, starUsed), action, cloneSource);
                        selectIdx = -1;
                    } else {
                        cardPlayedSuccessfully = false;
                        targetHalfAlive = e.canSelfRevive(this);
                        setActionCtx(GameActionCtx.PLAY_CARD, action, cloneSource);
                    }
                } else if (targetableEnemies == 1) {
                    lastSelectedIdx = idx;
                    onSelectEnemy(idx);
                    setActionCtx(properties.cardDict[cardIdx].play(this, idx, energyCost, starUsed), action, cloneSource);
                } else if (targetableEnemies == 0) {
                    selectEnemyFailed = true;
                    cardPlayedSuccessfully = false;
                    break;
                } else {
                    cardPlayedSuccessfully = false;
                    break;
                }
            } else if (actionCtx == GameActionCtx.SELECT_CARD_DISCARD) {
                Card selectingCard = currentAction.type() == GameActionType.PLAY_CARD ? properties.cardDict[currentAction.idx()] : null;
                int singleCardIdx = countUniqueSelectableCards(discardArr, discardArrLen, selectingCard);
                if (selectIdx >= 0) {
                    setActionCtx(properties.cardDict[cardIdx].play(this, selectIdx, energyCost, starUsed), action, cloneSource);
                    selectIdx = -1;
                } else if (singleCardIdx == -1) {
                    setActionCtx(GameActionCtx.PLAY_CARD, action, cloneSource);
                } else if (singleCardIdx >= 0) {
                    setActionCtx(properties.cardDict[cardIdx].play(this, singleCardIdx, energyCost, starUsed), action, cloneSource);
                } else {
                    break;
                }
            } else if (actionCtx == GameActionCtx.SELECT_CARD_HAND) {
                Card selectingCard = currentAction.type() == GameActionType.PLAY_CARD ? properties.cardDict[currentAction.idx()] : null;
                int singleCardIdx = countUniqueSelectableCards(handArr, handArrLen, selectingCard);
                if (cardIdx == properties.wellLaidPlansCardIdx) {
                    if (selectIdx >= 0) {
                        setActionCtx(properties.cardDict[cardIdx].play(this, selectIdx, energyCost, starUsed), action, cloneSource);
                        if (getCounterForRead()[properties.wellLaidPlansCounterIdx] >> 5 == (getCounterForRead()[properties.wellLaidPlansCounterIdx] & 31)) {
                            endTurn();
                            runActionsInQueueIfNonEmpty();
                        }
                        if (getNumCardsInHand() == 0) {
                            endTurn();
                            runActionsInQueueIfNonEmpty();
                        }
                    } else if (singleCardIdx == -1) {
                        endTurn();
                        runActionsInQueueIfNonEmpty();
                    }
                    return true;
                } else if (cardIdx == properties.gamblingChipsCardIdx) {
                    if (selectIdx >= 0) {
                        setActionCtx(properties.cardDict[cardIdx].play(this, selectIdx, energyCost, starUsed), action, cloneSource);
                    } else if (singleCardIdx == -1) {
                        endTurn();
                        runActionsInQueueIfNonEmpty();
                    }
                    return true;
                }
                if (selectIdx >= 0) {
                    setActionCtx(properties.cardDict[cardIdx].play(this, selectIdx, energyCost, starUsed), action, cloneSource);
                    selectIdx = -1;
                } else if (singleCardIdx == -1) {
                    setActionCtx(GameActionCtx.PLAY_CARD, action, cloneSource);
                } else if (singleCardIdx >= 0) {
                    setActionCtx(properties.cardDict[cardIdx].play(this, singleCardIdx, energyCost, starUsed), action, cloneSource);
                } else {
                    break;
                }
            } else if (actionCtx == GameActionCtx.SELECT_CARD_EXHAUST) {
                Card selectingCard = currentAction.type() == GameActionType.PLAY_CARD ? properties.cardDict[currentAction.idx()] : null;
                int singleCardIdx = countUniqueSelectableCards(exhaustArr, exhaustArrLen, selectingCard);
                if (selectIdx >= 0) {
                    setActionCtx(properties.cardDict[cardIdx].play(this, selectIdx, energyCost, starUsed), action, cloneSource);
                    selectIdx = -1;
                } else if (singleCardIdx == -1) {
                    setActionCtx(GameActionCtx.PLAY_CARD, action, cloneSource);
                } else if (singleCardIdx >= 0) {
                    setActionCtx(properties.cardDict[cardIdx].play(this, singleCardIdx, energyCost, starUsed), action, cloneSource);
                } else {
                    break;
                }
            } else if (actionCtx == GameActionCtx.SELECT_CARD_DECK) {
                Card selectingCard = currentAction.type() == GameActionType.PLAY_CARD ? properties.cardDict[currentAction.idx()] : null;
                int singleCardIdx = countUniqueSelectableCards(deckArr, deckArrLen, selectingCard);
                if (selectIdx >= 0) {
                    setActionCtx(properties.cardDict[cardIdx].play(this, selectIdx, energyCost, starUsed), action, cloneSource);
                    selectIdx = -1;
                } else if (singleCardIdx == -1) {
                    setActionCtx(GameActionCtx.PLAY_CARD, action, cloneSource);
                } else if (singleCardIdx >= 0) {
                    setActionCtx(properties.cardDict[cardIdx].play(this, singleCardIdx, energyCost, starUsed), action, cloneSource);
                } else {
                    break;
                }
            } else if (actionCtx == GameActionCtx.SCRYING) {
                if (scryCardIsKept != null) {
                    setActionCtx(GameActionCtx.SCRYING, action, cloneSource);
                } else {
                    setActionCtx(properties.cardDict[cardIdx].play(this, -1, energyCost, starUsed), action, cloneSource);
                }
                break;
            } else if (actionCtx == GameActionCtx.SELECT_CARD_1_OUT_OF_MANY) {
                break;
            } else if (actionCtx == GameActionCtx.PLAY_CARD) {
                setActionCtx(properties.cardDict[cardIdx].play(this, -1, energyCost, starUsed), action, cloneSource);
            }
        } while (actionCtx != GameActionCtx.PLAY_CARD && actionCtx != GameActionCtx.START_OF_BATTLE);

        if (actionCtx == GameActionCtx.SELECT_ENEMY && selectEnemyFailed) {
            actionCtx = GameActionCtx.PLAY_CARD;
        } else if (actionCtx == GameActionCtx.PLAY_CARD && isCardPlayed) {
//            runActionsInQueueIfNonEmpty(); // this is bugged?
            removeWristBladeBuff();
            if (cardPlayedSuccessfully && properties.character == CharacterEnum.FOOL) {
                var cardProperty = properties.cardDict[cardIdx].entityProperty;
                if (cardProperty.hasPossibleBuff(PlayerBuff.WAH_MELODY)) addBuff(PlayerBuff.WAH_MELODY);
                if (cardProperty.hasPossibleBuff(PlayerBuff.CHO_MELODY)) addBuff(PlayerBuff.CHO_MELODY);
                if (cardProperty.hasPossibleBuff(PlayerBuff.KI_MELODY)) addBuff(PlayerBuff.KI_MELODY);
            }
            if (cardPlayedSuccessfully && properties.previousCardPlayTracking) {
                lastCardPlayedType = properties.cardDict[cardIdx].cardType;
            }
            // Determine cloneParentLocation before calling handlers
            if (cloneSource == null && properties.havocCounterIdx >= 0 && getCounterForRead()[properties.havocCounterIdx] == 0) {
                if (properties.cardDict[cardIdx].exhaustWhenPlayed) {
                    cloneParentLocation = GameState.EXHAUST;
                } else if (hasBuff(PlayerBuff.CORRUPTION) && properties.cardDict[cardIdx].cardType == Card.SKILL) {
                    cloneParentLocation = GameState.EXHAUST;
                } else if (properties.cardDict[cardIdx].returnToDeckWhenPlay || properties.cardDict[cardIdx].returnToTopOfDeckWhenPlay || (properties.nostalgiaCounterIdx >= 0 && getCounterForRead()[properties.nostalgiaCounterIdx] > 0 && (properties.cardDict[cardIdx].cardType == Card.ATTACK || properties.cardDict[cardIdx].cardType == Card.SKILL))) {
                    cloneParentLocation = GameState.DECK;
                } else if (properties.cardDict[cardIdx].returnToHandWhenPlay) {
                    // card returns to hand; leave cloneParentLocation unset (0)
                } else if (properties.cardDict[cardIdx].cardType != Card.POWER) {
                    if (properties.reboundCounterIdx >= 0 && getCounterForRead()[properties.reboundCounterIdx] > 0) {
                        if ((getCounterForRead()[properties.reboundCounterIdx] & (1 << 8)) != 0) {
                            cloneParentLocation = GameState.DISCARD;
                        } else {
                            cloneParentLocation = GameState.DECK;
                        }
                    } else {
                        cloneParentLocation = GameState.DISCARD;
                    }
                }
            }
            for (var handler : properties.onCardPlayedHandlers) {
                handler.handle(this, cardIdx, lastSelectedIdx, energyCost, starUsed, cloneSource, cloneParentLocation);
            }
            int transformCardIdx = properties.cardDict[cardIdx].onPlayTransformCardIdx(this, cardIdx);
            int prevCardIdx = cardIdx;
            if (transformCardIdx >= 0) {
                cardIdx = transformCardIdx;
            }
            if (hasBuff(PlayerBuff.MASTER_PLANNER) && properties.cardDict[cardIdx].cardType == Card.SKILL) {
                if (properties.permSlyTransformIdxes[cardIdx] >= 0) {
                    cardIdx = properties.permSlyTransformIdxes[cardIdx];
                }
            }
            if (properties.razorTooth != null && properties.razorTooth.isRelicEnabledInScenario(this)) {
                if (properties.cardDict[cardIdx].cardType == Card.ATTACK || properties.cardDict[cardIdx].cardType == Card.SKILL) {
                    int upgIdx = properties.upgradeIdxes[cardIdx];
                    if (upgIdx >= 0) {
                        cardIdx = upgIdx;
                    }
                }
            }
            addGameActionToEndOfDeque(new FinishCardPlayAction(runActionQueueOnEnd, useEnergy, cardPlayedSuccessfully, realEnergyCost, cloneSource, cloneParentLocation, cardIdx, energyCost, prevCardIdx));
            if (cardPlayedSuccessfully) {
                if (properties.cardDict[cardIdx].delayUseEnergy && useEnergy) {
                    energy -= realEnergyCost;
                    for (int i = 0; i < properties.onEnergySpendHandlers.size(); i++) {
                        properties.onEnergySpendHandlers.get(i).handle(this, realEnergyCost);
                    }
                }
                runActionsInQueueIfNonEmpty();
            }
            for (int i = 0; i < enemies.size(); i++) {
                if (enemies.get(i).properties.reactChangeEnemy) {
                    getEnemiesForWrite().getForWrite(i).react(this, properties.cardDict[cardIdx]);
                } else {
                    enemies.get(i).react(this, properties.cardDict[cardIdx]);
                }
            }
            if (runActionQueueOnEnd) {
                runActionsInQueueIfNonEmpty();
            }
            currentlyPlayedCardIdx = -1;
        } else if (actionCtx == GameActionCtx.START_OF_BATTLE) {
            startOfBattleActionIdx++;
            if (startOfBattleActionIdx >= properties.startOfBattleActions.size()) {
                setActionCtx(GameActionCtx.BEGIN_BATTLE, null, null);
                legalActions = null;
                doAction(0);
            } else {
                runStartOfBattleActionLoop();
            }
        } else {
            runActionsInQueueDuringCardPlayIfNonEmpty();
        }
        return cardPlayedSuccessfully || targetHalfAlive;
    }

    public void handleCardFinishPlayingLocation(Class cloneSource, int cloneParentLocation, int cardIdx, int energyCost, int prevCardIdx) {
        if ((cloneSource == null || cloneSource == CardDefect2.Uproar.class) && cloneSource != CardIronclad.Havoc.class) {
            if (prevCardIdx != cardIdx && properties.cardDict[prevCardIdx].returnToHandWhenPlay) {
                addCardToHand(cardIdx);
            } else if (properties.cardDict[cardIdx].exhaustWhenPlayed) {
                exhaustedCardHandle(cardIdx, true);
            } else if (hasBuff(PlayerBuff.CORRUPTION) && properties.cardDict[cardIdx].cardType == Card.SKILL) {
                exhaustedCardHandle(cardIdx, true);
            } else if (properties.cardDict[cardIdx].returnToDeckWhenPlay) {
                addCardToDeckRandom(cardIdx);
            } else if (properties.cardDict[cardIdx].returnToTopOfDeckWhenPlay) {
                addCardOnTopOfDeck(cardIdx);
            } else if (properties.cardDict[cardIdx].returnToHandWhenPlay) {
                addCardToHand(cardIdx);
            } else if (properties.nostalgiaCounterIdx >= 0 && getCounterForRead()[properties.nostalgiaCounterIdx] > 0 && (properties.cardDict[cardIdx].cardType == Card.ATTACK || properties.cardDict[cardIdx].cardType == Card.SKILL)) {
                getCounterForWrite()[properties.nostalgiaCounterIdx]--;
                addCardOnTopOfDeck(cardIdx);
            } else if (properties.cardDict[cardIdx].cardType != Card.POWER) {
                if (properties.feralCounterIdx >= 0 && (getCounterForRead()[properties.feralCounterIdx] & 0xF) > 0
                        && properties.cardDict[cardIdx].energyCost(this) >= 0 && energyCost == 0
                        && properties.cardDict[cardIdx].cardType == Card.ATTACK) {
                    getCounterForWrite()[properties.feralCounterIdx]--;
                    addCardToHand(cardIdx);
                } else if (properties.reboundCounterIdx >= 0 && getCounterForRead()[properties.reboundCounterIdx] > 0) {
                    if ((getCounterForRead()[properties.reboundCounterIdx] & (1 << 8)) != 0) {
                        addCardToDiscard(cardIdx);
                        getCounterForWrite()[properties.reboundCounterIdx]++;
                        getCounterForWrite()[properties.reboundCounterIdx] ^= 1 << 8;
                    } else {
                        addCardOnTopOfDeck(cardIdx);
                    }
                } else {
                    addCardToDiscard(cardIdx);
                }
            }
            if (properties.reboundCounterIdx >= 0 && getCounterForRead()[properties.reboundCounterIdx] > 0) {
                getCounterForWrite()[properties.reboundCounterIdx]--;
            }
        } else if (cloneSource != null && prevCardIdx != cardIdx) {
            if (cloneParentLocation == GameState.DISCARD) {
                transformTopMostCard(getDiscardArrForWrite(), discardArrLen, prevCardIdx, cardIdx);
            } else if (cloneParentLocation == GameState.EXHAUST) {
                transformTopMostCard(getExhaustArrForWrite(), exhaustArrLen, prevCardIdx, cardIdx);
            } else if (cloneParentLocation == GameState.DECK) {
                transformTopMostCard(getDeckArrForWrite(), deckArrLen, prevCardIdx, cardIdx);
            }
        }
    }

    private void runStartOfBattleActionLoop() {
        while (actionCtx == GameActionCtx.START_OF_BATTLE && startOfBattleActionIdx < properties.startOfBattleActions.size()) {
            if (properties.startOfBattleActions.get(startOfBattleActionIdx).isRelicEnabledInScenario(this)) {
                var card = properties.startOfBattleActions.get(startOfBattleActionIdx).startOfBattleAction;
                setActionCtx(card.play(this, properties.findCardIndex(card), 0, 0), findPlayCardAction(card), null);
            }
            if (actionCtx == GameActionCtx.START_OF_BATTLE) {
                startOfBattleActionIdx++;
                if (startOfBattleActionIdx >= properties.startOfBattleActions.size()) {
                    setActionCtx(GameActionCtx.BEGIN_BATTLE, null, null);
                    break;
                }
            }
        }
    }

    private void finishStartOfBattleAction() {
        startOfBattleActionIdx++;
        if (startOfBattleActionIdx >= properties.startOfBattleActions.size()) {
            setActionCtx(GameActionCtx.BEGIN_BATTLE, null, null);
            legalActions = null;
            doAction(0);
        } else {
            setActionCtx(GameActionCtx.START_OF_BATTLE, null, null);
            runStartOfBattleActionLoop();
        }
    }

    private boolean playImbuedCardsAtStartOfCombat() {
        List<Integer> imbuedCardIdxes = new ArrayList<>();
        for (int i = deckArrLen - 1; i >= 0; i--) {
            int cardIdx = deckArr[i];
            if (!(properties.cardDict[cardIdx] instanceof Card.CardWrapper cw) || !cw.mod.imbued) {
                continue;
            }
            imbuedCardIdxes.add(cardIdx);
            removeCardFromDeckByPosition(i);
        }
        for (int cardIdx : imbuedCardIdxes) {
            if (isTerminal() != 0) {
                return false;
            }
            var action = properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][cardIdx];
            setActionCtx(GameActionCtx.PLAY_CARD, action, null);
            playCard(action, -1, true, null, false, false, -1, -1, -1);
            while (actionCtx == GameActionCtx.SELECT_ENEMY) {
                int enemyIdx = GameStateUtils.getRandomEnemyIdx(this, RandomGenCtx.RandomEnemyGeneral);
                if (properties.makingRealMove || properties.stateDescOn) {
                    getStateDesc().append(" -> ").append(getEnemiesForRead().get(enemyIdx).getName()).append(" (").append(enemyIdx).append(")");
                }
                playCard(action, enemyIdx, true, null, false, false, -1, -1, -1);
            }
            if (actionCtx != GameActionCtx.PLAY_CARD) {
                return false;
            }
        }
        if (actionCtx == GameActionCtx.PLAY_CARD) {
            setActionCtx(GameActionCtx.BEGIN_BATTLE, null, null);
        }
        return true;
    }

    private void transformTopMostCard(short[] cardArrForWrite, int cardArrLen, int cardIdx, int newCardIdx) {
        for (int i = cardArrLen - 1; i >= 0; i--) {
            if (cardArrForWrite[i] == cardIdx) {
                cardArrForWrite[i] = (short) newCardIdx;
                break;
            }
        }
    }

    public void usePotion(GameAction action, int selectIdx) {
        int potionIdx = action.idx();
        if (actionCtx == GameActionCtx.PLAY_CARD) {
            if (properties.toyOrnithopter != null) {
                healPlayer(5);
            }
            for (var handler : properties.onPotionUseHandlers) {
                handler.handle(this);
            }
            if (properties.potions.get(potionIdx).entityProperty.selectEnemy) {
                setActionCtx(GameActionCtx.SELECT_ENEMY, action, null);
            } else if (properties.potions.get(potionIdx).entityProperty.selectFromHand) {
                setActionCtx(GameActionCtx.SELECT_CARD_HAND, action, null);
            } else if (properties.potions.get(potionIdx).entityProperty.selectFromDiscard) {
                setActionCtx(GameActionCtx.SELECT_CARD_DISCARD, action, null);
            }
        }

        do {
            if (actionCtx == GameActionCtx.SELECT_ENEMY) {
                int targetableEnemies = 0;
                int idx = -1;
                for (int i = 0; i < enemies.size(); i++) {
                    if (enemies.get(i).isTargetable()) {
                        targetableEnemies++;
                        idx = i;
                    }
                }
                if (selectIdx >= 0) {
                    onSelectEnemy(selectIdx);
                    setActionCtx(properties.potions.get(potionIdx).use(this, selectIdx), action, null);
                    selectIdx = -1;
                } else if (targetableEnemies == 1) {
                    onSelectEnemy(idx);
                    setActionCtx(properties.potions.get(potionIdx).use(this, idx), action, null);
                } else {
                    break;
                }
            } else if (actionCtx == GameActionCtx.SELECT_CARD_DISCARD) {
                int possibleChoicesCount = 0, lastIdx = 0;
                boolean[] seen = new boolean[properties.realCardsLen];
                for (int j = 0; j < discardArrLen; j++) {
                    if (!seen[discardArr[j]]) {
                        possibleChoicesCount++;
                        lastIdx = discardArr[j];
                        seen[discardArr[j]] = true;
                    }
                }
                if (selectIdx >= 0) {
                    setActionCtx(properties.potions.get(potionIdx).use(this, selectIdx), action, null);
                    selectIdx = -1;
                } else if (possibleChoicesCount == 0) {
                    setActionCtx(properties.potions.get(potionIdx).use(this, -1), action, null);
                } else if (possibleChoicesCount == 1) {
                    setActionCtx(properties.potions.get(potionIdx).use(this, lastIdx), action, null);
                } else {
                    break;
                }
            } else if (actionCtx == GameActionCtx.SELECT_CARD_HAND) {
                int possibleChoicesCount = 0;
                boolean[] seen = new boolean[properties.cardDict.length];
                for (int j = 0; j < handArrLen; j++) {
                    if (!seen[handArr[j]]) {
                        possibleChoicesCount++;
                        seen[handArr[j]] = true;
                    }
                }
                if (selectIdx >= 0) {
                    setActionCtx(properties.potions.get(potionIdx).use(this, selectIdx), action, null);
                    selectIdx = -1;
                } else if (possibleChoicesCount == 0) {
                    setActionCtx(properties.potions.get(potionIdx).use(this, -1), action, null);
                } else {
                    break;
                }
            } else if (actionCtx == GameActionCtx.SELECT_CARD_1_OUT_OF_MANY) {
                break;
            } else if (actionCtx == GameActionCtx.PLAY_CARD) {
                setActionCtx(properties.potions.get(potionIdx).use(this, -1), action, null);
            }
        } while (actionCtx != GameActionCtx.PLAY_CARD);
        runActionsInQueueIfNonEmpty();
    }

    public void runActionsInQueueIfNonEmpty() {
        while (actionCtx == GameActionCtx.PLAY_CARD && gameActionDeque != null && gameActionDeque.size() > 0 && isTerminal() == 0) {
            gameActionDeque.pollFirst().doAction(this);
        }
        if (isTerminal() > 0) {
            while (gameActionDeque != null && gameActionDeque.size() > 0) {
                var action = gameActionDeque.pollFirst();
                if (action == EndOfGameAction.instance) {
                    action.doAction(this);
                }
            }
        }
        if (actionCtx == GameActionCtx.PLAY_CARD) {
            if (gameActionDeque != null && isTerminal() != 0) {
                gameActionDeque.clear();
            }
        }
    }

    public void runActionsInQueueDuringCardPlayIfNonEmpty() {
        while (gameActionDeque != null && gameActionDeque.size() > 0 && gameActionDeque.peekFirst().canHappenInsideCardPlay() && isTerminal() == 0) {
            gameActionDeque.pollFirst().doAction(this);
        }
    }

    void beginTurn() {
        beginTurn(null);
    }

    void beginTurn(GameAction previousAction) {
        int stage = getBeginTurnStage(previousAction);
        if (stage < 1 && turnNum == 0) { // start of turn 1
            List<Integer> order = new ArrayList<>();
            for (int i = 0; i < deckArrLen; i++) { // todo: edge case more innate cards than first turn draw
                if (properties.cardDict[deckArr[i]].innate()) {
                    order.add((int) deckArr[i]);
                }
            }
            for (int i = 0; i < properties.relics.size(); i++) {
                if (properties.relics.get(i) instanceof Relic._BottledRelic relic && relic.isRelicEnabledInScenario(this)) {
                    order.add(properties.findCardIndex(relic.card));
                }
            }
            for (int i = 0; i < order.size(); i++) {
                putCardOnTopOfDeck(order.get(i));
            }
            if (properties.frozenEye != null && properties.frozenEye.isRelicEnabledInScenario(this)) {
                setIsStochastic();
                Utils.shuffle(this, getDeckArrForWrite(), deckArrLen - deckArrFixedDrawLen, getSearchRandomGen());
                deckArrFixedDrawLen = deckArrLen;
            }
        }
        if (stage < 1) {
            actionsInCurTurn = 0;
            runActionsInQueueIfNonEmpty();
            playerTurnStartMaxPossibleHealth = getMaxPossibleHealth();
            playerTurnStartPotionCount = getPotionCount();
            playerTurnStartMaxPossibleGold = properties.currentGoldCounterIdx >= 0
                    ? getCounterForRead()[properties.currentGoldCounterIdx] + CombatExtraReward.getMaxPossibleGoldReward(this, false) : 0;
            playerTurnStartMaxRitualDagger = (byte) CardColorless.RitualDagger.getMaxPossibleRitualDagger(this);
            gainEnergy(energyRefill);
            if (hasBuff(PlayerBuff.AMNESIA)) {
                gainEnergy(-1);
            }
            if (properties.character == CharacterEnum.WATCHER) {
                exitDivinityAtStartOfTurn();
            }
            if (!hasBuff(PlayerBuff.TAKE_ANOTHER_TURN)) {
                var enemies = getEnemiesForWrite();
                for (int i = 0; i < enemies.size(); i++) {
                    var enemy = enemies.get(i);
                    if (enemy.isAlive() || enemy.canSelfRevive(this)) {
                        var enemy2 = enemies.getForWrite(i);
                        enemy2.endTurn(turnNum);
                        if (!properties.isRunicDomeEnabled(this)) {
                            var oldIsStochastic = isStochastic;
                            isStochastic = false;
                            enemy2.nextMove(this, getSearchRandomGen());
                            if (properties.makingRealMove && isStochastic) {
                                getStateDesc().append(getStateDesc().length() > 0 ? "; " : "").append(enemy2.getName()).append(" (").append(i).append(") choose move ").append(enemy2.getMoveString(this));
                            }
                            isStochastic = oldIsStochastic | isStochastic;
                        } else {
                        // for enemy like GremlinLeader, we need to choose move based on the beginning of turn
                        // currently doing it like this so instead of saving last 2 moves so that
                        // enemyChooseMove leading to multiple tree where the turn is the same (since nn is passed in the same info)
                        // we have one tree that has a chance event on beginning of turn
                            enemy2.saveStateForNextMove(this);
                        }
                    }
                }
            }
            triggerOrbsPassiveStartOfTurn();
            removeBuff(PlayerBuff.TAKE_ANOTHER_TURN);
        }
        if (stage < BEGIN_TURN_STAGE_HEFTY_TABLET_DONE && properties.heftyTablet != null && turnNum == 0 && isFirstEncounter() && properties.heftyTablet.isRelicEnabledInScenario(this)) {
            properties.heftyTablet.changeToSelectionCtx(this);
            return;
        }
        if (stage < BEGIN_TURN_STAGE_KNOWLEDGE_DEMON_DOMINION_DONE && properties.knowledgeDemonDominion != null && turnNum == 0 && properties.knowledgeDemonDominion.isRelicEnabledInScenario(this)) {
            properties.knowledgeDemonDominion.changeToSelectionCtx(this);
            return;
        }
        if (stage < BEGIN_TURN_STAGE_TOOLBOX_DONE && properties.toolbox != null && turnNum == 0 && properties.toolbox.isRelicEnabledInScenario(this)) {
            Relic.Toolbox.changeToSelectionCtx(this);
            return;
        }
        if (stage < BEGIN_TURN_STAGE_CHOICES_PARADOX_DONE && properties.choicesParadox != null && turnNum == 0 && properties.choicesParadox.isRelicEnabledInScenario(this)) {
            if (properties.choicesParadox.changeToSelectionCtx(this)) {
                return;
            }
        }
        if (stage < BEGIN_TURN_STAGE_FOREGONE_CONCLUSION_DONE && properties.foregoneConclusionCounterIdx >= 0 && getCounterForRead()[properties.foregoneConclusionCounterIdx] > 0) {
            if (getNumCardsInDeck() > 0) {
                var action = properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][properties.foregoneConclusionCardIdx];
                setActionCtx(GameActionCtx.SELECT_CARD_DECK, action, null);
                return;
            }
            getCounterForWrite()[properties.foregoneConclusionCounterIdx] = 0;
        }
        if (stage < BEGIN_TURN_STAGE_GAMBLING_CHIPS_DONE) {
            if (beginTurnDraw()) {
                return;
            }
        } else if (stage == BEGIN_TURN_STAGE_GAMBLING_CHIPS_DONE) {
            completeBeginTurnDraw();
        }
        continueBeginTurnAfterDraw(stage);
    }

    boolean beginTurnDraw() {
        turnNum++;
        realTurnNum++;
        var drawCount = 5;
        for (GameEventHandler handler : properties.preStartOfTurnHandlers) {
            handler.handle(this);
        }
        if (properties.drawReductionCounterIdx >= 0 && getCounterForRead()[properties.drawReductionCounterIdx] > 0) {
            drawCount--;
            getCounterForWrite()[properties.drawReductionCounterIdx]--;
        }
        if (properties.mindRotCounterIdx >= 0) {
            drawCount -= getCounterForRead()[properties.mindRotCounterIdx];
        }
        if (hasBuff(PlayerBuff.AMNESIA)) {
            drawCount -= 2;
            removeBuff(PlayerBuff.AMNESIA);
        }
        if (properties.toolsOfTheTradeCounterIdx >= 0) {
            drawCount += getCounterForRead()[properties.toolsOfTheTradeCounterIdx];
        }
        if (properties.tyrannyCounterIdx >= 0) {
            drawCount += getCounterForRead()[properties.tyrannyCounterIdx];
        }
        if (properties.sneckoEye != null && properties.sneckoEye.isRelicEnabledInScenario(this)) {
            drawCount += 2;
        }
        if (turnNum == 1 && properties.bigMushroom != null && properties.bigMushroom.isRelicEnabledInScenario(this)) {
            drawCount -= 2;
        }
        isStartOfTurnPhase = true;
        draw(drawCount, turnNum == 1);
        if (properties.gamblingChipsCardIdx >= 0 && turnNum == 1) {
            var action = properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][properties.gamblingChipsCardIdx];
            setActionCtx(GameActionCtx.SELECT_CARD_HAND, action, null);
            return true;
        }
        completeBeginTurnDraw();
        return false;
    }

    void completeBeginTurnDraw() {
        for (GameEventHandler handler : properties.startOfTurnHandlers) {
            handler.handle(this);
        }
        if (properties.chainsOfBindingCounterIdx >= 0 && ((getCounterForWrite()[properties.chainsOfBindingCounterIdx] & EnemyGlory.Queen.CHAINS_OF_BINDING_ACTIVE) != 0)) {
            getCounterForWrite()[properties.chainsOfBindingCounterIdx] = EnemyGlory.Queen.CHAINS_OF_BINDING_ACTIVE;
        }
        isStartOfTurnPhase = false;
        if (properties.toolsOfTheTradeCounterIdx >= 0 && getCounterForRead()[properties.toolsOfTheTradeCounterIdx] > 0) {
            getCounterForWrite()[properties.toolsOfTheTradeCounterIdx] += getCounterForRead()[properties.toolsOfTheTradeCounterIdx] << 16;
        }
        if (properties.tyrannyCounterIdx >= 0 && getCounterForRead()[properties.tyrannyCounterIdx] > 0) {
            getCounterForWrite()[properties.tyrannyCounterIdx] += getCounterForRead()[properties.tyrannyCounterIdx] << 16;
        }
        if (properties.entropyCounterIdx >= 0 && getCounterForRead()[properties.entropyCounterIdx] > 0) {
            getCounterForWrite()[properties.entropyCounterIdx] += getCounterForRead()[properties.entropyCounterIdx] << 16;
        }
    }

    void continueBeginTurnAfterDraw(int stage) {
        if (stage < BEGIN_TURN_STAGE_TOOLS_OF_THE_TRADE_DONE && properties.toolsOfTheTradeCounterIdx >= 0 && getCounterForRead()[properties.toolsOfTheTradeCounterIdx] >= (1 << 16)) {
            if (getNumCardsInHand() > 0) {
                var action = properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][properties.toolsOfTheTradeCardIdx];
                setActionCtx(GameActionCtx.SELECT_CARD_HAND, action, null);
                return;
            }
            getCounterForWrite()[properties.toolsOfTheTradeCounterIdx] = getCounterForRead()[properties.toolsOfTheTradeCounterIdx] & 0xffff;
        }
        if (stage < BEGIN_TURN_STAGE_FORESIGHT_DONE && properties.foresightCounterIdx >= 0 && getCounterForRead()[properties.foresightCounterIdx] > 0) {
            var action = properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][properties.foresightCardIdx];
            GameActionCtx ctx = startScry(getCounterForRead()[properties.foresightCounterIdx]);
            if (ctx != GameActionCtx.PLAY_CARD) {
                setActionCtx(ctx, action, null);
                return;
            }
        }
        if (stage < BEGIN_TURN_STAGE_TYRANNY_DONE && properties.tyrannyCounterIdx >= 0 && getCounterForRead()[properties.tyrannyCounterIdx] >= (1 << 16)) {
            if (getNumCardsInHand() > 0) {
                var action = properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][properties.tyrannyCardIdx];
                setActionCtx(GameActionCtx.SELECT_CARD_HAND, action, null);
                return;
            }
            getCounterForWrite()[properties.tyrannyCounterIdx] = getCounterForRead()[properties.tyrannyCounterIdx] & 0xffff;
        }
        if (stage < BEGIN_TURN_STAGE_ENTROPY_DONE && properties.entropyCounterIdx >= 0 && getCounterForRead()[properties.entropyCounterIdx] >= (1 << 16)) {
            if (getNumCardsInHand() > 0) {
                var action = properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][properties.entropyCardIdx];
                setActionCtx(GameActionCtx.SELECT_CARD_HAND, action, null);
                return;
            }
            getCounterForWrite()[properties.entropyCounterIdx] = getCounterForRead()[properties.entropyCounterIdx] & 0xffff;
        }
        if (stage < BEGIN_TURN_STAGE_TOASTY_MITTENS_DONE && properties.toastyMittens != null && properties.toastyMittens.isRelicEnabledInScenario(this)) {
            playerGainStrength(1);
            if (getNumCardsInHand() > 0) {
                var action = properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][properties.toastyMittensCardIdx];
                setActionCtx(GameActionCtx.SELECT_CARD_HAND, action, null);
                return;
            }
        }
        setActionCtx(GameActionCtx.PLAY_CARD, null, null);
        runActionsInQueueIfNonEmpty();
    }

    private int getBeginTurnStage(GameAction previousAction) {
        if (turnNum == 0 && actionCtx == GameActionCtx.SELECT_CARD_1_OUT_OF_MANY && previousAction == null && currentAction == null) {
            return BEGIN_TURN_STAGE_TOOLBOX_DONE;
        }
        GameAction action = previousAction != null ? previousAction : currentAction;
        if (action == null || action.type() != GameActionType.PLAY_CARD) {
            return 0;
        }
        int cardIdx = action.idx();
        if (cardIdx == properties.foregoneConclusionCardIdx) {
            return BEGIN_TURN_STAGE_FOREGONE_CONCLUSION_DONE;
        }
        if (properties.choicesParadox != null && cardIdx == properties.choicesParadox.selectionCardIdx) {
            return BEGIN_TURN_STAGE_CHOICES_PARADOX_DONE;
        }
        if (cardIdx == properties.toolsOfTheTradeCardIdx) {
            return BEGIN_TURN_STAGE_TOOLS_OF_THE_TRADE_DONE;
        }
        if (cardIdx == properties.foresightCardIdx) {
            return BEGIN_TURN_STAGE_FORESIGHT_DONE;
        }
        if (cardIdx == properties.tyrannyCardIdx) {
            return BEGIN_TURN_STAGE_TYRANNY_DONE;
        }
        if (cardIdx == properties.entropyCardIdx) {
            return BEGIN_TURN_STAGE_ENTROPY_DONE;
        }
        if (cardIdx == properties.toastyMittensCardIdx) {
            return BEGIN_TURN_STAGE_TOASTY_MITTENS_DONE;
        }
        if (properties.heftyTablet != null && cardIdx == properties.heftyTablet.selectionCardIdx) {
            return BEGIN_TURN_STAGE_HEFTY_TABLET_DONE;
        }
        if (cardIdx == properties.knowledgeDemonDominionChoiceCardIdx) {
            return BEGIN_TURN_STAGE_KNOWLEDGE_DEMON_DOMINION_DONE;
        }
        if (cardIdx == properties.gamblingChipsCardIdx) {
            return BEGIN_TURN_STAGE_GAMBLING_CHIPS_DONE;
        }
        return 0;
    }

    private boolean isBeginTurnAction(GameAction action) {
        if (action == null || action.type() != GameActionType.PLAY_CARD) {
            return false;
        }
        int cardIdx = action.idx();
        return cardIdx == properties.foregoneConclusionCardIdx || cardIdx == properties.toolsOfTheTradeCardIdx ||
                cardIdx == properties.foresightCardIdx || cardIdx == properties.tyrannyCardIdx ||
                cardIdx == properties.entropyCardIdx || cardIdx == properties.gamblingChipsCardIdx ||
                cardIdx == properties.toastyMittensCardIdx;
    }

    public void selectBiasedCognitionLimit() {
        if (turnNum > 0 || properties.biasedCognitionLimitSet) {
            return;
        }
        if (false) {
            this.getCounterForWrite()[properties.biasedCognitionLimitCounterIdx] = 40;
            properties.biasedCognitionLimitUsed = this.getCounterForWrite()[properties.biasedCognitionLimitCounterIdx];
            return;
        }
        if (properties.currentMCTS == null) {
            return;
        }
        boolean prevRngOn = false;
        if (properties.random instanceof InteractiveMode.RandomGenInteractive) {
            prevRngOn = ((InteractiveMode.RandomGenInteractive) properties.random).rngOn;
            ((InteractiveMode.RandomGenInteractive) properties.random).rngOn = true;
        }
        var q = properties.biasedCognitionLimitCache.get(this);
        double[] q_win, q_comb;
        if (q == null) {
            q_win = new double[100];
            q_comb = new double[100];
            properties.biasedCognitionLimitSet = true;
            for (int i = 0; i < 100; i++) {
                var c = this.clone(false);
                c.getCounterForWrite()[properties.biasedCognitionLimitCounterIdx] = i;
                var upto = properties.isTraining ? 1 : 100;
                for (int j = 0; j < upto; j++) {
                    properties.currentMCTS.search(c, false, -1);
                }
                q_win[i] = c.getQValueTreeSearch(GameState.V_WIN_IDX);
                q_comb[i] = c.getQValueTreeSearch(GameState.V_COMB_IDX);
            }
            properties.biasedCognitionLimitSet = false;
            var qTmp = properties.biasedCognitionLimitCache.putIfAbsent(this.clone(false), new Tuple<>(q_win, q_comb));
            q_win = qTmp == null ? q_win : qTmp.v1();
            q_comb = qTmp == null ? q_comb : qTmp.v2();
        } else {
            q_win = q.v1();
            q_comb = q.v2();
        }
        properties.biasedCognitionLimitDistribution = q_win;
        q_win = Arrays.copyOf(q_win, q_win.length);
        if (properties.isTraining) {
            var minQ = 100000.0;
            for (int i = 0; i < q_win.length; i++) {
                if (q_win[i] < minQ) {
                    minQ = q_win[i];
                }
            }
            var sum = 0.0;
            for (int i = 0; i < q_win.length; i++) {
                q_win[i] = Math.pow(q_win[i] - minQ, 3);
                sum += q_win[i];
            }
            for (int i = 0; i < q_win.length; i++) {
                q_win[i] /= sum;
            }
            var r = getSearchRandomGen().nextDouble(RandomGenCtx.Misc);
            var t = 0.0;
            for (int i = 0; i < q_win.length; i++) {
                t += q_win[i];
                if (t >= r) {
                    getCounterForWrite()[properties.biasedCognitionLimitCounterIdx] = i;
                    break;
                }
            }
        } else {
            // select highest
            var maxIdx = -1;
            var maxQ = -100.0;
            for (int i = 0; i < q_win.length; i++) {
                if (q_win[i] > maxQ) {
                    maxQ = q_win[i];
                    maxIdx = i;
                }
            }
            var maxIdx2 = maxIdx;
//            maxQ = q_comb[maxIdx];
//            for (int i = 0; i < q_comb.length; i++) {
//                if (q_comb[i] > maxQ && q_win[i] > q_win[maxIdx] * 0.99) {
//                    maxQ = q_comb[i];
//                    maxIdx2 = i;
//                }
//            }
            getCounterForWrite()[properties.biasedCognitionLimitCounterIdx] = maxIdx2;
        }
        if (properties.random instanceof InteractiveMode.RandomGenInteractive) {
            ((InteractiveMode.RandomGenInteractive) properties.random).rngOn = prevRngOn;
        }
        properties.biasedCognitionLimitUsed = this.getCounterForWrite()[properties.biasedCognitionLimitCounterIdx];
    }

    private boolean isDiscardingCardEndOfTurn() {
        if (properties.runicPyramid != null && properties.runicPyramid.isRelicEnabledInScenario(this)) {
            return false;
        }
        if (properties.retainHandCounterIdx >= 0 && getCounterForRead()[properties.retainHandCounterIdx] > 0) {
            return false;
        }
        if (properties.wellLaidPlans2CounterIdx >= 0 && getCounterForRead()[properties.wellLaidPlans2CounterIdx] > 0) {
            return false;
        }
        return true;
    }

    private boolean isSpectralKnightHexActive() {
        if (!hasBuff(PlayerBuff.SPECTRAL_KNIGHT_HEX)) {
            return false;
        }
        for (EnemyReadOnly enemy : getEnemiesForRead()) {
            if (enemy instanceof EnemyGlory.SpectralKnight && enemy.isAlive()) {
                return true;
            }
        }
        return false;
    }

    public void endTurn() {
        endTurn(null);
    }

    public void endTurn(GameAction previousAction) {
        int stage = getEndTurnStage(previousAction);
        boolean spectralKnightHexActive = isSpectralKnightHexActive();
        if (stage < END_TURN_STAGE_WELL_LAID_PLANS_DONE && properties.wellLaidPlansCardIdx >= 0 && actionCtx != GameActionCtx.SELECT_CARD_HAND && getCounterForRead()[properties.wellLaidPlansCounterIdx] > 0 &&
                !spectralKnightHexActive && isDiscardingCardEndOfTurn() && getNumCardsInHand() > 0) {
            var action = properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][properties.wellLaidPlansCardIdx];
            setActionCtx(GameActionCtx.SELECT_CARD_HAND, action, null);
            return;
        }
        if (stage < END_TURN_STAGE_WELL_LAID_PLANS_DONE && properties.gamblingChipsCardIdx >= 0 && actionCtx == GameActionCtx.SELECT_CARD_HAND) {
            setActionCtx(GameActionCtx.PLAY_CARD, null, null);
            properties.cardDict[properties.gamblingChipsCardIdx].play(this, -1, 0, 0);
            return;
        }
        if (stage < END_TURN_STAGE_DISCARD_DONE) {
            for (GameEventHandler handler : properties.preEndTurnHandlers) {
                handler.handle(this);
            }
            runActionsInQueueIfNonEmpty();
            getPlayerForWrite().preEndTurn(this);
        }
        if (stage < END_TURN_STAGE_NILRYS_CODEX_DONE && properties.nilrysCodex != null && ((Relic.NilrysCodex) properties.nilrysCodex).openSelection(this)) {
            return;
        }

        if (stage < END_TURN_STAGE_ENEMY_MOVES_DONE) {
            triggerOrbsPassiveEndOfTurn();
            discardEndOfTurnCards(spectralKnightHexActive);
            // todo: put this in endOfTurnHandler?
            if (properties.hoveringKiteCounterIdx >= 0 && getCounterForRead()[properties.hoveringKiteCounterIdx] > 0) {
                getCounterForWrite()[properties.hoveringKiteCounterIdx] = 0;
            }
            runActionsInQueueIfNonEmpty();
            for (GameEventHandler handler : properties.endOfTurnHandlers) {
                handler.handle(this);
            }
        }

        if (properties.timeEaterCounterIdx >= 0 && getCounterForRead()[properties.timeEaterCounterIdx] == 12) {
            for (var enemy : getEnemiesForWrite().iterateOverAlive()) {
                if (enemy instanceof EnemyBeyond.TimeEater) {
                    enemy.gainStrength(2);
                }
            }
        }
        if (stage < END_TURN_STAGE_ENEMY_MOVES_DONE && !hasBuff(PlayerBuff.TAKE_ANOTHER_TURN)) {
            var enemies = getEnemiesForWrite();
            int[] livingEnemies = new int[enemies.size()];
            int livingEnemiesCount = 0;
            for (int i = 0; i < enemies.size(); i++) {
                var enemy = enemies.get(i);
                if (enemy.isAlive() || enemy.canSelfRevive(this)) {
                    livingEnemies[livingEnemiesCount++] = i;
                }
            }
            for (int i = 0; i < livingEnemiesCount; i++) {
                if (enemies.getForWrite(livingEnemies[i]).getHealth() > 0) {
                    enemies.getForWrite(livingEnemies[i]).startTurn(this);
                }
            }
            EnemyHive.KnowledgeDemon knowledgeDemon = null;
            for (int i = 0; i < livingEnemiesCount; i++) {
                var enemy2 = enemies.getForWrite(livingEnemies[i]);
                if (properties.isRunicDomeEnabled(this)) {
                    var oldIsStochastic = isStochastic;
                    isStochastic = false;
                    enemy2.nextMove(this, getSearchRandomGen());
                    if (isStochastic && properties.random instanceof InteractiveMode.RandomGenInteractive rgi && !rgi.rngOn) {
                        rgi.selectEnemyMove(this, enemy2, i);
                    }
                    if (properties.makingRealMove && isStochastic) {
                        getStateDesc().append(getStateDesc().length() > 0 ? "; " : "").append(enemy2.getName()).append(" (").append(i).append(") choose move ").append(enemy2.getMoveString(this));
                    }
                    isStochastic = oldIsStochastic | isStochastic;
                }
                if (enemy2.isAlive() || enemy2.canSelfRevive(this)) {
                    if (enemy2 instanceof EnemyHive.KnowledgeDemon demon && enemy2.getMove() == EnemyHive.KnowledgeDemon.CURSE_OF_KNOWLEDGE) {
                        knowledgeDemon = demon;
                    }
                    enemy2.doMove(this, enemy2);
                }
                runActionsInQueueIfNonEmpty();
            }
            for (int i = 0; i < livingEnemiesCount; i++) {
                var enemy2 = enemies.getForWrite(livingEnemies[i]);
                if (enemy2.isAlive() && enemy2.getDoom() > 0 && enemy2.getHealth() <= enemy2.getDoom()) {
                    killEnemy(livingEnemies[i], true, EnemyDeathCause.DOOM);
                }
            }
            if (enemiesAlive > 0 && knowledgeDemon != null) {
                var options = knowledgeDemon.getCurseOfKnowledgeOptions(properties);
                setSelect1OutOf3Idxes(options[0], options[1], -1);
                var action = properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][properties.knowledgeDemonChoiceCardIdx];
                setActionCtx(GameActionCtx.SELECT_CARD_1_OUT_OF_MANY, action, EnemyHive.KnowledgeDemon.class);
                return;
            }
        }
        if (properties.timeEaterCounterIdx >= 0 && getCounterForRead()[properties.timeEaterCounterIdx] == 12) {
            getCounterForWrite()[properties.timeEaterCounterIdx] = 0;
        }
        removeBuff(PlayerBuff.END_TURN_IMMEDIATELY);
        removeBuff(PlayerBuff.WAH_MELODY);
        removeBuff(PlayerBuff.CHO_MELODY);
        removeBuff(PlayerBuff.KI_MELODY);
        getPlayerForWrite().endTurn(this);
        if (properties.iceCream == null || !properties.iceCream.isRelicEnabledInScenario(this)) {
            energy = 0;
        }
        setActionCtx(GameActionCtx.BEGIN_TURN, null, null);
    }

    private void discardEndOfTurnCards(boolean spectralKnightHexActive) {
        if (chosenCardsArr != null) {
            chosenCardsArr = Arrays.copyOf(chosenCardsArr, chosenCardsArrLen);
        }

        int len = handArrLen + chosenCardsArrLen;
        for (int i = 0; i < handArrLen; i++) {
            if (properties.cardDict[handArr[i]].alwaysDiscard) {
                properties.cardDict[handArr[i]].onDiscardEndOfTurn(this, len);
            }
        }
        for (int i = 0; i < chosenCardsArrLen; i++) {
            if (properties.cardDict[chosenCardsArr[i]].alwaysDiscard) {
                properties.cardDict[chosenCardsArr[i]].onDiscardEndOfTurn(this, len);
            }
        }
        runActionsInQueueIfNonEmpty();

        for (int i = handArrLen - 1; i >= 0; i--) {
            if (properties.cardDict[handArr[i]].ethereal() || spectralKnightHexActive) {
                exhaustedCardHandle(handArr[i], false);
                getHandArrForWrite()[i] = REMOVED_CARD_TOMBSTONE;
            } else if (properties.cardDict[handArr[i]].alwaysDiscard) {
                addCardToDiscard(handArr[i]);
                getHandArrForWrite()[i] = REMOVED_CARD_TOMBSTONE;
            } else if (properties.cardDict[handArr[i]].retain(this)) {
                for (var handler : properties.onRetainHandlers) {
                    handler.handle(this, i, -1, -1, -1, null, -1);
                }
                if (properties.establishmentCounterIdx >= 0 && getCounterForRead()[properties.establishmentCounterIdx] > 0) {
                    if (properties.tmpModifiedCardReverseTransformIdxes != null && properties.cardDict[handArr[i]].isTmpModifiedUntilEndOfTurnCard()) {
                        getHandArrForWrite()[i] = (short) properties.tmpModifiedCardReverseTransformIdxes[handArr[i]];
                    }
                    for (int j = 0; j < getCounterForRead()[properties.establishmentCounterIdx]; j++) {
                        int newCardIdx = lowerCardCostForCombat(getHandArrForRead()[i]);
                        if (newCardIdx == getHandArrForRead()[i]) {
                            break;
                        }
                        getHandArrForWrite()[i] = (short) newCardIdx;
                    }
                }
            } else if (isDiscardingCardEndOfTurn()) {
                addCardToDiscard(handArr[i]);
                getHandArrForWrite()[i] = REMOVED_CARD_TOMBSTONE;
            }
        }
        updateHandArr();

        if (properties.tmpModifiedCardReverseTransformIdxes != null) {
            transformCardsModifiedUntilEndOfTurn(getHandArrForWrite(), handArrLen);
            transformCardsModifiedUntilEndOfTurn(chosenCardsArr, chosenCardsArrLen);
        }
        transformBoundCards(getHandArrForWrite(), handArrLen);
        transformBoundCards(chosenCardsArr, chosenCardsArrLen);
        transformBoundCards(getDeckArrForWrite(), deckArrLen);
        transformBoundCards(getDiscardArrForWrite(), discardArrLen);
        transformBoundCards(getExhaustArrForWrite(), exhaustArrLen);
        removeBuff(PlayerBuff.BOUND_CARD_PLAYED);

        for (int i = 0; i < chosenCardsArrLen; i++) {
            if (properties.cardDict[chosenCardsArr[i]].ethereal() || spectralKnightHexActive) {
                exhaustedCardHandle(chosenCardsArr[i], false);
            } else if (properties.cardDict[chosenCardsArr[i]].alwaysDiscard) {
                addCardToDiscard(chosenCardsArr[i]);
            } else {
                addCardToHand(chosenCardsArr[i]);
            }
        }
        chosenCardsArrLen = 0;
    }

    private int getEndTurnStage(GameAction previousAction) {
        GameAction action = previousAction != null ? previousAction : currentAction;
        if (action == null || action.type() != GameActionType.PLAY_CARD) {
            return 0;
        }
        int cardIdx = action.idx();
        if (cardIdx == properties.wellLaidPlansCardIdx || cardIdx == properties.gamblingChipsCardIdx) {
            return END_TURN_STAGE_WELL_LAID_PLANS_DONE;
        }
        if (cardIdx == properties.nilroysCodexHelperCardIdx) {
            return END_TURN_STAGE_NILRYS_CODEX_DONE;
        }
        if (cardIdx == properties.knowledgeDemonChoiceCardIdx) {
            return END_TURN_STAGE_ENEMY_MOVES_DONE;
        }
        return END_TURN_STAGE_NILRYS_CODEX_DONE;
    }

    public GameState doAction(int actionIdx) {
        GameAction action = properties.actionsByCtx[actionCtx.ordinal()][getLegalActions()[actionIdx]];
        if (action.type() == GameActionType.BEGIN_BATTLE) {
            if (startOfBattleActionIdx < properties.startOfBattleActions.size()) {
                setActionCtx(GameActionCtx.START_OF_BATTLE, null, null);
                runStartOfBattleActionLoop();
            }
            if (actionCtx == GameActionCtx.BEGIN_BATTLE) {
                if (properties.enemiesEncounters.size() == 1) {
                    properties.enemiesEncounters.get(0).startFight(this);
                }
                if (properties.randomization != null) {
                    if (properties.isHeartGauntlet && battleRandomizationIdxChosen >= 0) {
                        properties.randomization.randomize(this, battleRandomizationIdxChosen);
                    } else {
                        battleRandomizationIdxChosen = properties.randomization.randomize(this);
                        setIsStochastic();
                    }
                }
                properties.enemyHealthRandomization.randomize(this);
                for (GameEventHandler handler : properties.startOfBattleHandlers) {
                    handler.handle(this);
                }
                if (properties.biasedCognitionLimitCounterIdx >= 0) {
                    setActionCtx(GameActionCtx.AFTER_RANDOMIZATION, null, null);
                    selectBiasedCognitionLimit();
                } else {
                    if (playImbuedCardsAtStartOfCombat()) {
                        beginTurn();
                    }
                }
            }
        } else if (action.type() == GameActionType.AFTER_RANDOMIZATION) {
            if (playImbuedCardsAtStartOfCombat()) {
                beginTurn();
            }
        } else if (action.type() == GameActionType.END_TURN) {
            endTurn();
        } else if (action.type() == GameActionType.PLAY_CARD) {
            playCard(action, -1, true, null, true, false, -1, -1, -1);
        } else if (action.type() == GameActionType.SELECT_ENEMY) {
            if (currentAction.type() == GameActionType.PLAY_CARD) {
                playCard(currentAction, action.idx(), true, actionCardCloneSource, true, false, -1, -1, -1);
            } else if (currentAction.type() == GameActionType.USE_POTION) {
                usePotion(currentAction, action.idx());
            }
        } else if (action.type() == GameActionType.SELECT_CARD_HAND) {
            if (currentAction.type() == GameActionType.PLAY_CARD) {
                var previousAction = currentAction;
                playCard(currentAction, action.idx(), true, actionCardCloneSource, true, false, -1, -1, -1);
                if (actionCtx == GameActionCtx.PLAY_CARD && isBeginTurnAction(previousAction)) {
                    beginTurn(previousAction);
                }
            } else if (currentAction.type() == GameActionType.USE_POTION) {
                usePotion(currentAction, action.idx());
            }
        } else if (action.type() == GameActionType.SELECT_CARD_DISCARD) {
            if (currentAction.type() == GameActionType.PLAY_CARD) {
                playCard(currentAction, action.idx(), true, actionCardCloneSource, true, false, -1, -1, -1);
            } else if (currentAction.type() == GameActionType.USE_POTION) {
                usePotion(currentAction, action.idx());
            }
        } else if (action.type() == GameActionType.SELECT_CARD_EXHAUST) {
            playCard(currentAction, action.idx(), true, actionCardCloneSource, true, false, -1, -1, -1);
        } else if (action.type() == GameActionType.SELECT_CARD_DECK) {
            var previousAction = currentAction;
            playCard(currentAction, action.idx(), true, actionCardCloneSource, true, false, -1, -1, -1);
            if (actionCtx == GameActionCtx.PLAY_CARD && isBeginTurnAction(previousAction)) {
                beginTurn(previousAction);
            }
        } else if (action.type() == GameActionType.SCRY_KEEP_CARD) {
            if (handleScryCardDecision(action.idx())) { // finished scrying
                for (var handler : properties.onScryHandlers) {
                    handler.handle(this);
                }
                var previousAction = currentAction;
                playCard(currentAction, action.idx(), true, actionCardCloneSource, true, false, -1, -1, -1);
                if (actionCtx == GameActionCtx.PLAY_CARD && isBeginTurnAction(previousAction)) {
                    beginTurn(previousAction);
                }
            }
        } else if (action.type() == GameActionType.SELECT_CARD_1_OUT_OF_MANY) {
            if (currentAction != null && properties.choicesParadox != null && currentAction.idx() == properties.choicesParadox.selectionCardIdx) {
                var previousAction = currentAction;
                int retainedIdx = properties.findCardIndex(properties.cardDict[action.idx()].getPermRetain());
                addCardToHand(createCard(retainedIdx));
                beginTurn(previousAction);
            } else if (currentAction != null && properties.heftyTablet != null && currentAction.idx() == properties.heftyTablet.selectionCardIdx) {
                var previousAction = currentAction;
                addCardToDeckNonRandom(action.idx());
                addCardToDeckNonRandom(properties.heftyTablet.injuryCardIdx);
                beginTurn(previousAction);
            } else if (currentAction != null && currentAction.idx() == properties.knowledgeDemonDominionChoiceCardIdx) {
                var previousAction = currentAction;
                properties.cardDict[action.idx()].play(this, 0, 0, 0);
                if (properties.cardDict[action.idx()] instanceof CardOther2.Amnesia) {
                    gainEnergy(-1);
                }
                beginTurn(previousAction);
            } else if (currentAction != null && properties.nilroysCodexHelperCardIdx >= 0 && currentAction.idx() == properties.nilroysCodexHelperCardIdx) {
                var previousAction = currentAction;
                addCardToDeckRandom(createCard(action.idx()));
                setActionCtx(GameActionCtx.BEGIN_TURN, null, null);
                endTurn(previousAction);
            } else if (currentAction != null && properties.cardDict[currentAction.idx()] instanceof CardOther.Choose1OutOf3BeforeBattleStarts) {
                addCardToDeckNonRandom(action.idx());
                finishStartOfBattleAction();
            } else if (currentAction != null && properties.knowledgeDemonChoiceCardIdx >= 0 && currentAction.idx() == properties.knowledgeDemonChoiceCardIdx) {
                var previousAction = currentAction;
                properties.cardDict[action.idx()].play(this, 0, 0, 0);
                setActionCtx(GameActionCtx.BEGIN_TURN, null, null);
                endTurn(previousAction);
            } else if (currentAction != null && properties.cardDict[currentAction.idx()].getBaseCard() instanceof CardFool.KiChant) {
                boolean selected = false;
                for (short selectedIdx : select1OutOf3CardsIdxes) {
                    int cardIdx = properties.select1OutOf3CardsIdxes[selectedIdx];
                    if (!selected && cardIdx == action.idx()) {
                        addCardToHand(cardIdx);
                        selected = true;
                    } else {
                        addCardToDiscard(cardIdx);
                    }
                }
                setActionCtx(GameActionCtx.PLAY_CARD, null, null);
            } else if (turnNum == 0) {
                if (Configuration.HEART_GAUNTLET_CARD_REWARD) { // todo
                    addCardToDeckNonRandom(action.idx());
                    setActionCtx(GameActionCtx.BEGIN_BATTLE, null, null);
                } else {
                    addCardToHand(createCard(action.idx()));
                    beginTurn();
                }
            } else {
                if (currentAction != null && properties.cardDict[currentAction.idx()].select1OutOf3CardExtraEffect) {
                    properties.cardDict[currentAction.idx()].play(this, action.idx(), 0, 0);
                } else if (properties.cardDict[action.idx()].select1OutOf3CardEffectCard) {
                    properties.cardDict[action.idx()].play(this, 0, 0, 0);
                } else {
                    addCardToHand(createCard(action.idx()));
                }
                setActionCtx(GameActionCtx.PLAY_CARD, null, null);
            }
        } else if (action.type() == GameActionType.USE_POTION) {
            if (properties.potions.get(action.idx()).isGenerated) {
                for (int i = properties.numOfPotionSlots - 1; i >= 0; i--) {
                    if (potionUsable(action.idx() + i)) {
                        getPotionsStateForWrite()[(action.idx() + i) * 3] = 0;
                    }
                }
            } else {
                getPotionsStateForWrite()[action.idx() * 3] = 0;
            }
            usePotion(action, -1);
        } else if (action.type() == GameActionType.BEGIN_PRE_BATTLE) {
            if (properties.preBattleRandomization != null) {
                if (properties.isHeartGauntlet && preBattleRandomizationIdxChosen >= 0) {
                    properties.preBattleRandomization.randomize(this, preBattleRandomizationIdxChosen);
                } else {
                    preBattleRandomizationIdxChosen = properties.preBattleRandomization.randomize(this);
                    setIsStochastic();
                }
            }
            setActionCtx(properties.preBattleScenarios == null ? GameActionCtx.BEGIN_BATTLE : GameActionCtx.SELECT_SCENARIO, null, null);
            if (properties.endOfPreBattleHandler != null && realTurnNum == 0) {
                properties.endOfPreBattleHandler.handle(this);
            }
        } else if (action.type() == GameActionType.SELECT_SCENARIO) {
            properties.preBattleScenarios.randomize(this, properties.preBattleGameScenariosList.get(action.idx()).getKey());
            setActionCtx(GameActionCtx.BEGIN_BATTLE, null, null);
            if (properties.perScenarioCommands != null) {
                legalActions = null;
                new InteractiveMode(new PrintStream(OutputStream.nullOutputStream())).interactiveApplyHistory(this, properties.perScenarioCommands.get(preBattleScenariosChosenIdx));
            }
        } else if (action.type() == GameActionType.BEGIN_TURN) {
            if (isTerminal() == 0) {
                beginTurn();
            }
        } else if (action.type() == GameActionType.END_SELECT_CARD_HAND) {
            if (currentAction.type() == GameActionType.USE_POTION) {
                setActionCtx(properties.potions.get(currentAction.idx()).use(this, properties.cardDict.length), action, null);
            } else if (currentAction.type() == GameActionType.PLAY_CARD) {
                var previousAction = currentAction;
                var selectingCard = properties.cardDict[currentAction.idx()];
                if (currentAction.idx() == properties.wellLaidPlansCardIdx) {
                    endTurn(previousAction);
                } else {
                    setActionCtx(selectingCard.endSelectHandAction(this), action, null);
                }
                runActionsInQueueIfNonEmpty();
                if (actionCtx == GameActionCtx.PLAY_CARD && isBeginTurnAction(previousAction)) {
                    beginTurn(previousAction);
                }
            }
        } else if (action.type() == GameActionType.END_SELECT_CARD_1_OUT_OF_MANY) {
            if (currentAction != null && properties.nilroysCodexHelperCardIdx >= 0 && currentAction.idx() == properties.nilroysCodexHelperCardIdx) {
                var previousAction = currentAction;
                setActionCtx(GameActionCtx.BEGIN_TURN, null, null);
                endTurn(previousAction);
            } else if (currentAction != null && properties.cardDict[currentAction.idx()] instanceof CardOther.Choose1OutOf3BeforeBattleStarts) {
                finishStartOfBattleAction();
            } else if (turnNum == 0) {
                if (Configuration.HEART_GAUNTLET_CARD_REWARD) { // todo
                    setActionCtx(GameActionCtx.BEGIN_BATTLE, null, null);
                } else {
                    beginTurn();
                }
            } else {
                setActionCtx(GameActionCtx.PLAY_CARD, null, null);
            }
        }
        if (actionCtx == GameActionCtx.PLAY_CARD && properties.unceasingTop != null && properties.unceasingTop.isRelicEnabledInScenario(this)) {
            while (handArrLen == 0 && draw(1) >= 0) {
                runActionsInQueueIfNonEmpty();
            }
        }
        runActionsInQueueIfNonEmpty();
        if (actionCtx == GameActionCtx.BEGIN_TURN && properties.playCardOnTopOfDeckCounterIdx >= 0 && getCounterForRead()[properties.playCardOnTopOfDeckCounterIdx] > 0) {
            getCounterForWrite()[properties.playCardOnTopOfDeckCounterIdx] = 0;
        }
        while (actionCtx == GameActionCtx.PLAY_CARD && properties.playCardOnTopOfDeckCounterIdx >= 0 && getCounterForRead()[properties.playCardOnTopOfDeckCounterIdx] > 0 && isTerminal() == 0) {
            getCounterForWrite()[properties.playCardOnTopOfDeckCounterIdx]--;
            int cardIdx = drawOneCardSpecial();
            if (cardIdx < 0) {
                continue;
            }
            // todo: change to using action
            if (isCardPlayBlocked()) {
                addCardToDiscard(cardIdx);
                continue;
            }
            if (properties.makingRealMove || properties.stateDescOn) {
                if (!getStateDesc().isEmpty())
                    stateDesc.append(", (Play Card) ");
                getStateDesc().append(properties.cardDict[cardIdx].cardName);
            }
            var nextAction = properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][cardIdx];
            playCard(nextAction, -1, true, null, false, true, -1, -1, -1);
            while (actionCtx == GameActionCtx.SELECT_ENEMY && isTerminal() == 0) {
                int enemyIdx = GameStateUtils.getRandomEnemyIdx(this, RandomGenCtx.RandomEnemyGeneral);
                if (properties.makingRealMove || properties.stateDescOn) {
                    getStateDesc().append(" -> ").append(enemyIdx < 0 ? "None" : getEnemiesForRead().get(enemyIdx).getName())
                            .append(" (").append(enemyIdx).append(")");
                }
                playCard(nextAction, enemyIdx, true, null, false, false, -1, -1, -1);
            }
        }
        actionsInCurTurn++;
        legalActions = null;
        v_extra = null;
        policy = null;
        if (isStochastic) {
            if (!Configuration.isTranspositionAcrossChanceNodeOn(this) || (action.type() == GameActionType.BEGIN_TURN || action.type() == GameActionType.BEGIN_BATTLE)) {
                transpositions = new HashMap<>();
                if (Configuration.UPDATE_TRANSPOSITIONS_ON_ALL_PATH) transpositionsParent = new HashMap<>();
            }
            searchFrontier = null;
        }
        if (isTerminal() > 0 && properties.switchBattleHandler != null) {
            return properties.switchBattleHandler.apply(this);
        }
        return this;
    }

    public GameAction findPlayCardAction(Card card) {
        return properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][properties.findCardIndex(card)];
    }

    boolean isActionLegal(int action) {
        return Arrays.binarySearch(getLegalActions(), action) >= 0;
    }

    private boolean isActionLegalInternal(int action) {
        if (actionCtx == GameActionCtx.BEGIN_BATTLE || actionCtx == GameActionCtx.BEGIN_PRE_BATTLE || actionCtx == GameActionCtx.AFTER_RANDOMIZATION || actionCtx == GameActionCtx.BEGIN_TURN) {
            return action == 0;
        } else if (actionCtx == GameActionCtx.SELECT_ENEMY) {
            GameAction[] a = properties.actionsByCtx[GameActionCtx.SELECT_ENEMY.ordinal()];
            if (a == null || action < 0 || action >= a.length) {
                return false;
            }
            return enemies.get(a[action].idx()).isTargetable();
        } else if (actionCtx == GameActionCtx.SELECT_CARD_1_OUT_OF_MANY) {
            GameAction[] a = properties.actionsByCtx[GameActionCtx.SELECT_CARD_1_OUT_OF_MANY.ordinal()];
            if (action < 0 || action >= a.length) {
                return false;
            }
            if (a[action].type() != GameActionType.SELECT_CARD_1_OUT_OF_MANY) {
                if (currentAction != null && (currentAction.idx() == properties.knowledgeDemonChoiceCardIdx ||
                        currentAction.idx() == properties.knowledgeDemonDominionChoiceCardIdx ||
                        properties.choicesParadox != null && currentAction.idx() == properties.choicesParadox.selectionCardIdx ||
                        properties.heftyTablet != null && currentAction.idx() == properties.heftyTablet.selectionCardIdx ||
                        properties.cardDict[currentAction.idx()].getBaseCard() instanceof CardFool.KiChant)) {
                    return false;
                }
//                if (currentAction != null && properties.cardDict[currentAction.idx()] instanceof CardOther.Choose1OutOf3BeforeBattleStarts) {
//                    return false;
//                }
                return a[action].type() == GameActionType.END_SELECT_CARD_1_OUT_OF_MANY;
            }
            int idx = properties.select1OutOf3CardsReverseIdxes[a[action].idx()];
            if (select1OutOf3CardsIdxes != null) {
                for (short selectedIdx : select1OutOf3CardsIdxes) {
                    if (selectedIdx == idx) {
                        return true;
                    }
                }
            }
            return false;
        } else if (actionCtx == GameActionCtx.SELECT_SCENARIO) {
            GameAction[] a = properties.actionsByCtx[GameActionCtx.SELECT_SCENARIO.ordinal()];
            return action >= 0 && action < a.length;
        }
        return false;
    }

    public void onSelectEnemy(int idx) {
        if (properties.surroundedEnemiesFacingCounterIdx >= 0) {
            if (getEnemiesForRead().get(idx) instanceof EnemyEnding.SpireShield) {
                getCounterForWrite()[properties.surroundedEnemiesFacingCounterIdx] = 1;
            } else if (getEnemiesForRead().get(idx) instanceof EnemyEnding.SpireSpear) {
                getCounterForWrite()[properties.surroundedEnemiesFacingCounterIdx] = 2;
            } else if (getEnemiesForRead().get(idx) instanceof EnemyHive.Crusher) {
                getCounterForWrite()[properties.surroundedEnemiesFacingCounterIdx] = 1;
            } else if (getEnemiesForRead().get(idx) instanceof EnemyHive.Rocket) {
                getCounterForWrite()[properties.surroundedEnemiesFacingCounterIdx] = 2;
            }
        }
    }

    public int getScenarioIdxChosen() {
        int idx = 0;
        if (properties.preBattleRandomization != null) {
            idx = preBattleRandomizationIdxChosen;
            if (preBattleRandomizationIdxChosen < 0) {
                System.out.println(this);
                throw new RuntimeException();
            }
        }
        if (properties.preBattleScenarios != null) {
            idx *= properties.preBattleScenarios.listRandomizations().size();
            idx += preBattleScenariosChosenIdx;
            if (preBattleScenariosChosenIdx < 0) {
                throw new RuntimeException();
            }
        }
        if (properties.randomization != null) {
            idx *= properties.randomization.listRandomizations().size();
            idx += battleRandomizationIdxChosen;
            if (battleRandomizationIdxChosen < 0) {
                throw new RuntimeException();
            }
        }
        return idx;
    }

    public boolean isLossFrom50() {
        return getPlayerForRead().getHealth() > 0 && turnNum > 50;
    }

    public double calcQValue(VArray v) {
        var health = v.get(V_HEALTH_IDX);
        var win = v.get(V_WIN_IDX);
        for (int i = 0; i < properties.potions.size(); i++) {
            if (potionsState[i * 3] == 0 && potionsState[i * 3 + 2] == 1 && properties.potions.get(i) instanceof Potion.BloodPotion pot && !isEncounter(PredefinedEncounter.CORRUPT_HEART)) {
                v.set(V_HEALTH_IDX, Math.max(v.get(V_HEALTH_IDX) - ((pot.getHealAmount(this) + 1) / (float) player.getMaxHealth()), 0));
                v.set(V_WIN_IDX, v.get(V_WIN_IDX) * potionsState[i * 3 + 1] / 100.0);
            }
            if (potionsState[i * 3] == 0 && potionsState[i * 3 + 2] == 1 && potionsState[i * 3 + 1] < 100 && properties.potions.get(i) instanceof Potion.RegenPotion pot && !isEncounter(PredefinedEncounter.CORRUPT_HEART)) {
                v.set(V_HEALTH_IDX, Math.max(v.get(V_HEALTH_IDX) - ((pot.getHealAmount(this) + 1) / (float) player.getMaxHealth()), 0));
                v.set(V_WIN_IDX, v.get(V_WIN_IDX) * potionsState[i * 3 + 1] / 100.0);
            }
            if (potionsState[i * 3] == 0 && potionsState[i * 3 + 2] == 1 && properties.potions.get(i) instanceof Potion.BlockPotion pot && !isEncounter(PredefinedEncounter.CORRUPT_HEART)) {
                v.set(V_HEALTH_IDX, Math.max(v.get(V_HEALTH_IDX) - ((pot.getBlockAmount(this) + 1) / (float) player.getMaxHealth()), 0));
                v.set(V_WIN_IDX, v.get(V_WIN_IDX) * potionsState[i * 3 + 1] / 100.0);
            }
        }
        for (int i = 0; i < properties.extraTrainingTargets.size(); i++) {
            properties.extraTrainingTargets.get(i).updateQValues(this, v);
        }
        double base = v.get(V_WIN_IDX) * 0.5 + v.get(V_WIN_IDX) * v.get(V_WIN_IDX) * v.get(V_HEALTH_IDX) * 0.5;
        v.set(V_WIN_IDX, win);
        v.set(V_HEALTH_IDX, health);
        for (int i = 0; i < properties.potions.size(); i++) {
            if (potionsState[i * 3] == 0 && potionsState[i * 3 + 2] == 1 && properties.potions.get(i) instanceof Potion.FairyInABottle) {
                base *= potionsState[i * 3 + 1] / 100.0 + (100 - potionsState[i * 3 + 1]) / 100.0 * v.get(GameState.V_EXTRA_IDX_START + properties.potionsVExtraIdx[i]);
                continue;
            }
            if (potionsState[i * 3] == 0 && potionsState[i * 3 + 2] == 1 && !isEncounter(PredefinedEncounter.CORRUPT_HEART)) {
                base *= potionsState[i * 3 + 1] / 100.0;
            }
        }
        if (properties.alchemizeVExtraIdx >= 0 && properties.alchemizeMult > 0 && !isEncounter(PredefinedEncounter.CORRUPT_HEART)) {
            var alchemizeMult = 0.0;
            for (int i = 0; i < 5; i++) {
                alchemizeMult += Math.pow(properties.alchemizeMult, i) * v.getVExtra(properties.alchemizeVExtraIdx + i);
            }
            base *= alchemizeMult;
        }
        if (properties.goldRewardVExtraIdx >= 0 && properties.startOfCombatGoldCounterIdx >= 0) {
            int startGold = getCounterForRead()[properties.startOfCombatGoldCounterIdx];
            if (startGold > 0) {
                double endGold = startGold + 100 * CombatExtraReward.clampGoldRewardPrediction(this,
                        v.getVExtra(properties.goldRewardVExtraIdx));
                if (endGold < startGold) {
                    base *= 0.75 + Math.max(0, endGold) / startGold * 0.25;
                }
            }
        }
        return base;
    }

    public double calcQValue() {
        var out = new VArray(properties.v_total_len);
        getVArray(out);
        return calcQValue(out);
    }

    public double getQValueTreeSearch(int idx) {
        return getTotalQ(idx) / (total_n + 1);
    }

    void getVArray(VArray out) {
        var player = getPlayerForRead();
        if (player.getHealth() <= 0 || turnNum > 50) {
            out.reset();
            if (properties.extraOutputLen > 0) {
                if (Configuration.USE_FIGHT_PROGRESS_WHEN_LOSING) {
                    out.setVExtra(properties.fightProgressVExtraIdx, calcFightProgress(false));
                }
            }
            for (int i = 0; i < properties.extraTrainingTargets.size(); i++) {
                properties.extraTrainingTargets.get(i).fillVArray(this, out, -1);
            }
            return;
        }
        boolean enemiesAllDead = true;
        for (var enemy : enemies) {
            if (enemy.isAlive()) {
                enemiesAllDead = false;
                break;
            }
        }
        if (enemiesAllDead) {
            out.set(V_WIN_IDX, 1);
            out.set(V_HEALTH_IDX, ((double) player.getHealth()) / player.getMaxHealth());
        } else {
            out.set(V_WIN_IDX, v_win);
            out.set(V_HEALTH_IDX, Math.min(v_health, getMaxPossibleHealth() / (float) getPlayerForRead().getMaxHealth()));
        }
        for (int i = 0; i < properties.extraTrainingTargets.size(); i++) {
            properties.extraTrainingTargets.get(i).fillVArray(this, out, enemiesAllDead ? 1 : 0);
        }
        out.set(V_COMB_IDX, calcQValue(out));
    }

    VArray cached_v;
    VArray getVArrayCached() {
        if (cached_v == null) {
            cached_v = new VArray(properties.v_total_len);
            getVArray(cached_v);
        }
        return cached_v;
    }

    public boolean isQInitialized() {
        return q_total != null;
    }

    public double getTotalQ(int i) {
        return q_total != null ? q_total.get(i) : 0;
    }

    public double getChildQ(int childIdx, int i) {
        if (q_child == null || q_child[childIdx] == null) {
            return 0;
        }
        return q_child[childIdx].get(i);
    }

    public void addTotalQ(int i, double v) {
        if (q_total == null) {
            q_total = new VArray(properties.v_total_len);
        }
        q_total.add(i, v);
    }

    public void addChildQ(int childIdx, int i, double v) {
        if (q_child == null) {
            q_child = new VArray[policy.length];
        }
        if (q_child[childIdx] == null) {
            q_child[childIdx] = new VArray(properties.v_total_len);
        }
        q_child[childIdx].add(i, v);
    }

    public VArray getTotalQArray() {
        if (q_total == null) {
            q_total = new VArray(properties.v_total_len);
        }
        return q_total;
    }

    public VArray getChildQArray(int childIdx) {
        if (q_child == null) {
            q_child = new VArray[policy.length];
        }
        if (q_child[childIdx] == null) {
            q_child[childIdx] = new VArray(properties.v_total_len);
        }
        return q_child[childIdx];
    }

    public double calcFightProgress(boolean onlyHeart) {
        if (currentEncounter != null && currentEncounter.encounterEnum != null && currentEncounter.encounterEnum.calcFightProgress != null) {
            return currentEncounter.encounterEnum.calcFightProgress.apply(this, onlyHeart);
        }
        int totalMaxHp = 0;
        int totalCurHp = 0;
        for (int i = 0; i < getEnemiesForRead().size(); i++) {
            EnemyReadOnly enemy = getEnemiesForRead().get(i);
            totalCurHp += enemy.getHealth();
            totalMaxHp += enemy.properties.maxHealth;
        }
        return 1 - ((double) totalCurHp) / totalMaxHp;
    }

    private boolean checkIfCanHeal() {
        if (properties.burningBlood != null || properties.bloodyIdol != null || properties.bloodVial != null) {
            return true;
        }
        if (properties.toyOrnithopter != null && !properties.potions.isEmpty()) {
            return true;
        }
        if (properties.regenerationCounterIdx >= 0) {
            return true;
        }
        if (properties.selfRepairCounterIdx >= 0) {
            return true;
        }
        if (properties.birdFacedUrn != null) {
            return true;
        }
        if (properties.meatOnTheBone != null) {
            return getPlayerForRead().getHealth() < getPlayerForRead().getInBattleMaxHealth() / 2 + 12;
        }
        if (properties.healCardsIdxes == null) {
            return false;
        }
        if (properties.findCardIndex(CardIronclad.Exhume.class).length > 0 || properties.findCardIndex(CardIronclad.ExhumeP.class).length > 0) {
            return true;
        }
        for (int i = 0; i < handArrLen; i++) {
            if (properties.healCardsBooleanArr[handArr[i]]) {
                return true;
            }
        }
        for (int i = 0; i < discardArrLen; i++) {
            if (properties.healCardsBooleanArr[discardArr[i]]) {
                return true;
            }
        }
        for (int i = 0; i < deckArrLen; i++) {
            if (properties.healCardsBooleanArr[deckArr[i]]) {
                return true;
            }
        }
        return false;
    }

    // todo: yeah domain knowledge is really really hard
    public int getMaxPossibleHealth() {
//        if (checkIfCanHeal()) {
            int maxHealPreBattleEnd = 0;
            int maxPossibleIncreaseInMaxHP = 0;
            int maxPossibleRegen = 0;
            int maxPossiblePowers = 0;
            if (!properties.potions.isEmpty()) {
                for (int i = 0; i < properties.potions.size(); i++) {
                    if (potionUsable(i) && properties.toyOrnithopter != null && !(properties.potions.get(i) instanceof Potion.FairyInABottle)) {
                        maxHealPreBattleEnd += 5;
                    }
                    if (potionUsable(i) && properties.potions.get(i) instanceof Potion.BloodPotion pot) {
                        maxHealPreBattleEnd += pot.getHealAmount(this);
                    }
                    if (potionUsable(i) && properties.potions.get(i) instanceof Potion.FruitJuice) {
                        maxHealPreBattleEnd += 5;
                    }
                    if (potionUsable(i) && properties.potions.get(i) instanceof Potion.RegenPotion) {
                        maxPossibleRegen += Potion.RegenPotion.getRegenerationAmount(this);
                    }
                    if (potionUsable(i) && properties.potions.get(i) instanceof Potion.PowerPotion) {
                        maxPossiblePowers += 1000;
                    }
                    if (potionUsable(i) && properties.potions.get(i) instanceof Potion.ColorlessPotion) {
                        maxPossiblePowers += 1000;
                    }
                }
            }
            if (properties.potionsGenerator != null) {
                boolean canGeneratePotion = false;
                for (int i = 0; i < properties.potions.size(); i++) {
                    if (potionUsable(i) && properties.potions.get(i) instanceof Potion.EntropicBrew) {
                        canGeneratePotion = true;
                        break;
                    }
                }
                if (CardSilent._AlchemizeT.getPossibleAlchemize(this) > 0) {
                    canGeneratePotion = true;
                }
                if (canGeneratePotion) {
                    maxPossibleRegen += Potion.RegenPotion.getRegenerationAmount(this) * properties.numOfPotionSlots;
                    if (properties.toyOrnithopter != null) {
                        maxHealPreBattleEnd += 5 * properties.numOfPotionSlots;
                    }
                    if (properties.birdFacedUrn != null) {
                        maxPossiblePowers += 1000;
                    }
                }
            }
            if (properties.regenerationCounterIdx >= 0) {
                maxPossibleRegen += getCounterForRead()[properties.regenerationCounterIdx];
            }
            maxHealPreBattleEnd += maxPossibleRegen * (maxPossibleRegen + 1) / 2;
            if (properties.feedCounterIdx >= 0) {
                maxPossibleIncreaseInMaxHP = CardIronclad.Feed.getMaxPossibleFeedRemaining(this);
                maxHealPreBattleEnd += maxPossibleIncreaseInMaxHP;
            }
            if (properties.birdFacedUrn != null) {
                for (int i = 0; i < handArrLen; i++) {
                    if (properties.cardDict[handArr[i]].cardType == Card.POWER) {
                        if (properties.cardDict[handArr[i]].getBaseCard() instanceof CardDefect._CreativeAIT) {
                            maxPossiblePowers += 1000;
                        } else {
                            maxPossiblePowers++;
                        }
                    }
                }
                for (int i = 0; i < deckArrLen; i++) {
                    if (properties.cardDict[deckArr[i]].cardType == Card.POWER) {
                        if (properties.cardDict[deckArr[i]].getBaseCard() instanceof CardDefect._CreativeAIT) {
                            maxPossiblePowers += 1000;
                        } else {
                            maxPossiblePowers++;
                        }
                    }
                }
                for (int i = 0; i < discardArrLen; i++) {
                    if (properties.cardDict[discardArr[i]].cardType == Card.POWER) {
                        if (properties.cardDict[discardArr[i]].getBaseCard() instanceof CardDefect._CreativeAIT) {
                            maxPossiblePowers += 1000;
                        } else {
                            maxPossiblePowers++;
                        }
                    }
                }
            }
            if (properties.healCardsIdxes != null) {
                for (int i = 0; i < properties.healCardsIdxes.length; i++) {
                    if (properties.healCardsIdxes[i] < 0) {
                        continue;
                    }
                    // todo: need to count max strength
                    if (properties.cardDict[properties.healCardsIdxes[i]].cardName.startsWith("Reaper")) {
                        for (var enemy : getEnemiesForRead()) {
                            maxHealPreBattleEnd += enemy.getHealth();
                        }
                    }
                    if (properties.cardDict[properties.healCardsIdxes[i]].cardName.startsWith("Bite")) {
                        maxHealPreBattleEnd += 10000;
                    }
                    if (!isEncounter(PredefinedEncounter.CORRUPT_HEART) && properties.cardDict[properties.healCardsIdxes[i]].cardName.startsWith("Self Repair")) {
                        int m = getNonExhaustCount(properties.healCardsIdxes[i]);
                        if (m > 0) {
                            if (properties.echoFormCardIdx >= 0 || properties.echoFormPCardIdx >= 0) {
                                if (getCounterForRead()[properties.echoFormCounterIdx] > 0) {
                                    m *= 2;
                                } else if (properties.echoFormCardIdx >= 0 && getNonExhaustCount(properties.echoFormCardIdx) > 0) {
                                    m *= 2;
                                } else if (properties.echoFormPCardIdx >= 0 && getNonExhaustCount(properties.echoFormPCardIdx) > 0) {
                                    m *= 2;
                                }
                            }
                        }
                        int h = properties.cardDict[properties.healCardsIdxes[i]] instanceof CardDefect.SelfRepair ? 7 : 10;
                        if (properties.apotheosisCardIdx >= 0 && getNonExhaustCount(properties.apotheosisCardIdx) > 0) h = 10;
                        if (properties.apotheosisPCardIdx >= 0 && getNonExhaustCount(properties.apotheosisPCardIdx) > 0) h = 10;
                        maxHealPreBattleEnd += h * m;
                    }
                }
            }
            if (properties.deadBranch != null && properties.deadBranch.isRelicEnabledInScenario(this)) {
                maxPossiblePowers += 10000;
            }
            if (properties.birdFacedUrn != null && maxPossiblePowers > 0) {
                boolean canDup = getNonExhaustCount("Amplify") > 0 || getNonExhaustCount("Echo Form") > 0;
                maxHealPreBattleEnd += (canDup ? 4 : 2) * maxPossiblePowers;
            }
            if (properties.magicFlower != null && properties.magicFlower.isRelicEnabledInScenario(this)) {
                maxHealPreBattleEnd += maxHealPreBattleEnd / 2;
            }

            int hp;
            int maxPossibleHealth = getPlayerForRead().getHealth();
            for (int i = 0; i < properties.potions.size(); i++) {
                if (potionUsable(i) && properties.potions.get(i) instanceof Potion.FairyInABottle pot) {
                    maxPossibleHealth = Math.max(maxPossibleHealth, pot.getHealAmount(this));
                }
            }
            var maxHealth = player.getInBattleMaxHealth() + maxPossibleIncreaseInMaxHP;
            if (properties.meatOnTheBone != null && properties.meatOnTheBone.isRelicEnabledInScenario(this)) {
                if ((maxPossibleHealth + maxHealPreBattleEnd) >= maxHealth / 2 + 12) {
                    hp = Math.min(maxHealth, maxPossibleHealth + maxHealPreBattleEnd);
                } else if (maxPossibleHealth + maxHealPreBattleEnd < maxHealth / 2) {
                    hp = maxPossibleHealth + maxHealPreBattleEnd + 12;
                } else {
                    hp = Math.min(maxHealth, Math.max(maxPossibleHealth + maxHealPreBattleEnd, maxHealth / 2 + 12));
                }
            } else {
                hp = Math.min(maxHealth, maxPossibleHealth + maxHealPreBattleEnd);
            }
            if (!isEncounter(PredefinedEncounter.CORRUPT_HEART) && properties.selfRepairCounterIdx >= 0) {
                hp += getCounterForRead()[properties.selfRepairCounterIdx];
            }
            if (properties.burningBlood != null && properties.burningBlood.isRelicEnabledInScenario(this)) {
                if (properties.magicFlower != null && properties.magicFlower.isRelicEnabledInScenario(this)) {
                    hp += 9;
                } else {
                    hp += 6;
                }
            }
            if (properties.bloodyIdol != null && properties.bloodyIdol.isRelicEnabledInScenario(this)) {
                if (properties.magicFlower != null && properties.magicFlower.isRelicEnabledInScenario(this)) {
                    hp += 7;
                } else {
                    hp += 5;
                }
            }
            if (!isEncounter(PredefinedEncounter.CORRUPT_HEART) && properties.bloodVial != null && properties.bloodVial.isRelicEnabledInScenario(this)) {
                if (properties.magicFlower != null && properties.magicFlower.isRelicEnabledInScenario(this)) {
                    hp += 3;
                } else {
                    hp += 2;
                }
            }
            hp = Math.min(maxHealth, hp);
            return hp;
//        } else {
//            return getPlayeForRead().getHealth();
//        }
    }

    public int getNonExhaustCount(int cardIdx) {
        int count = 0;
        count += GameStateUtils.getCardCount(handArr, handArrLen, cardIdx);
        count += GameStateUtils.getCardCount(discardArr, discardArrLen, cardIdx);
        return count + GameStateUtils.getCardCount(deckArr, deckArrLen, cardIdx);
    }

    public int getNonExhaustCount(String prefix) {
        int count = 0;
        count += GameStateUtils.getCardCount(properties, handArr, handArrLen, prefix);
        count += GameStateUtils.getCardCount(properties, discardArr, discardArrLen, prefix);
        return count + GameStateUtils.getCardCount(properties, deckArr, deckArrLen, prefix);
    }

    public int isTerminal() {
        if (getPlayerForRead().getHealth() <= 0 || turnNum > 50 || actionsInCurTurn > 100) {
            return -1;
        } else {
            for (var enemy : enemies) {
                if (enemy.isAlive()) {
                    return 0;
                }
            }
            return 1;
        }
    }

    public byte getPotionCount() {
        byte ret = 0;
        if (potionsState != null) {
            for (int i = 0; i < potionsState.length; i += 3) {
                if (!(properties.potions.get(i / 3) instanceof Potion.LizardTail)) {
                    ret += potionsState[i];
                }
            }
        }
        return ret;
    }

    public int getNumCardsInDeck() {
        return deckArrLen;
    }

    public int getNumCardsInHand() {
        return handArrLen;
    }

    public int getNumCardsInDiscard() {
        return discardArrLen;
    }

    public int getNumCardsInExhaust() {
        return exhaustArrLen;
    }

    @Override public String toString() {
        boolean first;
        StringBuilder str = new StringBuilder("{");
        str.append("turn=").append(turnNum);
        if (realTurnNum != turnNum) {
            str.append(" (").append(realTurnNum).append(")");
        }
        str.append(", ");
        if (properties.biasedCognitionLimitCounterIdx >= 0) {
            str.append("biasedCogLimit=").append(getCounterForRead()[properties.biasedCognitionLimitCounterIdx]).append(", ");
        }
        str.append("hand=[");
        first = true;
        var hand = GameStateUtils.getCardArrCounts(handArr, handArrLen, properties.cardDict.length);
        for (int i = 0; i < hand.length; i++) {
            if (hand[i] > 0 && (!properties.discard0CardOrderMatters || properties.cardDict[i].realEnergyCost() != 0)) {
                if (!first) {
                    str.append(", ");
                }
                first = false;
                str.append(hand[i]).append(" ").append(properties.cardDict[i].cardName);
            }
        }
        if (properties.discard0CardOrderMatters) {
            for (int i = 0; i < handArrLen; i++) {
                if (properties.cardDict[handArr[i]].realEnergyCost() == 0) {
                    if (!first) {
                        str.append(", ");
                    }
                    first = false;
                    str.append(properties.cardDict[handArr[i]].cardName);
                }
            }
        }
        str.append("]");
        str.append(", deck=[");
        first = true;
        var deck = GameStateUtils.getCardArrCounts(deckArr, deckArrLen, properties.realCardsLen);
        if (deckArrFixedDrawLen > 0) {
            first = false;
            str.append("fixedDrawLen=").append(deckArrFixedDrawLen);
            for (int i = 0; i < deckArrFixedDrawLen; i++) {
                str.append(", ").append("(").append(i + 1).append(") ").append(properties.cardDict[deckArr[deckArrLen - 1 - i]].cardName);
                deck[deckArr[i]]--;
            }
        }
        for (int i = 0; i < deck.length; i++) {
            if (deck[i] > 0) {
                if (!first) {
                    str.append(", ");
                }
                first = false;
                str.append(deck[i]).append(" ").append(properties.cardDict[i].cardName);
            }
        }
        str.append("]");
        str.append(", discard=[");
        first = true;
        var discard = GameStateUtils.getCardArrCounts(discardArr, discardArrLen, properties.realCardsLen);
        for (int i = 0; i < discard.length; i++) {
            if (discard[i] > 0 && (!properties.discard0CardOrderMatters || properties.cardDict[i].realEnergyCost() != 0)) {
                if (!first) {
                    str.append(", ");
                }
                first = false;
                str.append(discard[i]).append(" ").append(properties.cardDict[i].cardName);
            }
        }
        if (properties.discard0CardOrderMatters) {
            for (int i = 0; i < discardArrLen; i++) {
                if (properties.cardDict[discardArr[i]].realEnergyCost() == 0) {
                    if (!first) {
                        str.append(", ");
                    }
                    first = false;
                    str.append(properties.cardDict[discardArr[i]].cardName);
                }
            }
        }
        str.append("]");
        if (exhaustArrLen > 0) {
            str.append(", exhaust=[");
            first = true;
            var exhaust = GameStateUtils.getCardArrCounts(exhaustArr, exhaustArrLen, properties.realCardsLen);
            for (int i = 0; i < exhaust.length; i++) {
                if (exhaust[i] > 0) {
                    if (!first) {
                        str.append(", ");
                    }
                    first = false;
                    str.append(exhaust[i]).append(" ").append(properties.cardDict[i].cardName);
                }
            }
            str.append("]");
        }
        if (chosenCardsArrLen > 0) {
            str.append(", chosen=[");
            first = true;
            for (int i = 0; i < chosenCardsArrLen; i++) {
                if (!first) {
                    str.append(", ");
                }
                first = false;
                str.append(properties.cardDict[chosenCardsArr[i]].cardName);
            }
            str.append("]");
        }
        if (nightmareCardsLen > 0) {
            var count = new byte[properties.cardDict.length];
            for (int i = 0; i < nightmareCardsLen; i++) {
                count[nightmareCards[i]]++;
            }
            first = true;
            str.append(", nightmare=[");
            for (int i = 0; i < nightmareCardsLen; i++) {
                str.append(!first ? ", " : "");
                str.append(count[nightmareCards[i]] == 1 ? "" : count[nightmareCards[i]] + " ").append(properties.cardDict[nightmareCards[i]].cardName);
                first = false;
            }
            str.append("]");
        }
        if (orbs != null) {
            str.append(", orbs=[");
            for (int i = orbs.length - 2; i >= 0 ; i -= 2) {
                str.append(i == orbs.length - 2 ? "" : ", ").append(OrbType.values()[orbs[i]].abbrev);
                if (orbs[i] == OrbType.DARK.ordinal()) {
                    str.append("(").append(orbs[i + 1]).append(")");
                }
            }
            str.append("]");
        }
        if (focus > 0) {
            str.append(", focus=").append(focus);
        }
        if (stance != Stance.NEUTRAL) {
            str.append(", stance=").append(stance.toString());
        }
        str.append(", energy=").append(energy);
        if (starResource > 0) {
            str.append(", star=").append(starResource);
        }
        if (actionCtx != GameActionCtx.PLAY_CARD) {
            str.append(", ctx=").append(actionCtx);
            if (actionCtx == GameActionCtx.SELECT_ENEMY || actionCtx == GameActionCtx.SELECT_CARD_HAND ||
                    actionCtx == GameActionCtx.SELECT_CARD_EXHAUST || actionCtx == GameActionCtx.SELECT_CARD_DISCARD ||
                    actionCtx == GameActionCtx.SELECT_CARD_DECK || actionCtx == GameActionCtx.SCRYING) {
                if (currentAction.type() == GameActionType.PLAY_CARD) {
                    str.append("[").append(properties.cardDict[currentAction.idx()].cardName).append("]");
                } else if (currentAction.type() == GameActionType.USE_POTION) {
                    str.append("[").append(properties.potions.get(currentAction.idx())).append("]");
                }
            }
        }
        str.append(", ").append(getPlayerForRead());
        str.append(", [");
        int eAlive = 0;
        for (var enemy : enemies) {
            if (enemy.isAlive()) {
                str.append(enemy.toString(this));
                if (++eAlive < enemiesAlive) {
                    str.append(", ");
                }
            }
        }
        str.append("]");
        if (buffs > 0) {
            str.append(", buffs=[");
            first = true;
            for (PlayerBuff buff : PlayerBuff.BUFFS) {
                if ((buffs & buff.mask()) != 0) {
                    str.append(first ? "" : ", ").append(buff.name());
                    first = false;
                }
            }
            str.append("]");
        }
        for (int i = 0; i < properties.potions.size(); i++) {
            if (properties.potions.get(i) instanceof Potion.FairyInABottle && !potionUsed(i) && potionUsable(i)) {
                str.append(", ").append(properties.potions.get(i));
            }
        }
        if (properties.atLeastOneCounterHasNNHandler) {
            StringBuilder tmp = new StringBuilder();
            first = true;
            for (int i = 0; i < properties.counterInfos.length; i++) {
                if (properties.counterInfos[i].handler != null) {
                    boolean all0 = true;
                    for (int j = 0; j < properties.counterInfos[i].length; j++) {
                        if (getCounterForRead()[properties.counterInfos[i].idx + j] != 0) {
                            all0 = false;
                        }
                    }
                    if (!all0) {
                        String s = properties.counterInfos[i].handler.getDisplayString(this);
                        tmp.append(first ? "" : ", ").append(properties.counterInfos[i].name).append('=').append(s != null ? s : getCounterForRead()[properties.counterInfos[i].idx]);
                        for (int j = 1; j < properties.counterInfos[i].length; j++) {
                            tmp.append("|").append(getCounterForRead()[properties.counterInfos[i].idx + j] );
                        }
                        first = false;
                    }
                }
            }
            if (!tmp.isEmpty()) {
                str.append(", other=[").append(tmp).append("]");
            }
        }
        boolean showQComb = properties.potions.size() > 0 || (properties.extraTrainingTargets.size() > 0 && isTerminal() > 0);
        str.append(", v=(");
        if (showQComb) {
            str.append(formatFloat(calcQValue())).append("/");
        }
        str.append(formatFloat(v_win)).append("/").append(formatFloat(v_health)).append(",").append(formatFloat(v_health * getPlayerForRead().getMaxHealth()));
        if (v_extra != null) {
            var vArray = new VArray(properties.v_total_len);
            getVArray(vArray);
            int idx = 0;
            for (var target : properties.extraTrainingTargets) {
                int n = target.getNumberOfTargets();
                if (n == 1) {
                    if (v_extra[idx] == vArray.getVExtra(idx)) {
                        str.append("/").append(formatFloat(v_extra[idx]));
                    } else {
                        str.append("/").append(formatFloat(v_extra[idx])).append("->").append(formatFloat(vArray.getVExtra(idx)));
                    }
                } else {
                    str.append("/[");
                    for (int i = 0; i < n; i++) {
                        if (i > 0) {
                            str.append(',');
                        }
                        str.append(formatFloat(v_extra[idx + i]));
                    }
                    str.append(']');
                }
                idx += n;
            }
        }
        str.append(")");
//        str.append(", var=").append(formatFloat(varianceS / total_n));
        if (n != null) {
            str.append(", q/p/n=[");
            first = true;
            for (int i = 0; i < getLegalActions().length; i++) {
                var p_str = policy != null ? formatFloat(policy[i]) : "0";
                var p_str2 = policyMod != null && policyMod != policy ? formatFloat(policyMod[i]) : null;
                var q_win_str = formatFloat(n[i] == 0 ? 0 : getChildQ(i, GameState.V_WIN_IDX) / n[i]);
                var q_health_str = formatFloat(n[i] == 0 ? 0 : getChildQ(i, GameState.V_HEALTH_IDX) / n[i]);
                var q_str = formatFloat(n[i] == 0 ? 0 : getChildQ(i, GameState.V_COMB_IDX) / n[i]);
                if (!first) {
                    str.append(", ");
                }
                first = false;
                str.append(q_str).append('/').append(q_win_str).append('/').append(q_health_str).append('/');
                if (Configuration.USE_FIGHT_PROGRESS_WHEN_LOSING) {
                    var q_progress_str = properties.fightProgressVExtraIdx >= 0 ? formatFloat(n[i] == 0 ? 0 : getChildQ(i, GameState.V_EXTRA_IDX_START + properties.fightProgressVExtraIdx) / n[i]) : null;
                    str.append(q_progress_str).append('/');
                }
                if (Configuration.USE_TURNS_LEFT_HEAD) {
                    var q_progress_str = properties.turnsLeftVExtraIdx >= 0 ? formatFloat(n[i] == 0 ? 0 : getChildQ(i, GameState.V_EXTRA_IDX_START + properties.turnsLeftVExtraIdx) / n[i]) : null;
                    str.append(q_progress_str).append('/');
                }
                if (p_str2 != null) {
                    str.append(p_str2).append('/');
                }
                str.append(p_str).append('/').append(n[i]);
                if (bannedActions != null && bannedActions[i]) {
                    str.append("/banned");
                }
                str.append(" (").append(getActionString(i)).append(")");
            }
            str.append(']');
        } else if (policy != null) {
            str.append(", p=[");
            first = true;
            for (int i = 0; i < getLegalActions().length; i++) {
                var p_str = formatFloat(policy[i]);
                if (!first) {
                    str.append(", ");
                }
                first = false;
                str.append(p_str);
                str.append(" (").append(getActionString(i)).append(")");
            }
            str.append(']');
        }
        str.append('}');
        return str.toString();
    }

    public int[] getLegalActions() {
        if (legalActions == null) {
            if (actionCtx == GameActionCtx.PLAY_CARD) {
                var legal = new boolean[properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()].length];
                legal[legal.length - 1] = true; // End Turn
                int count = 1;

                if (hasBuff(PlayerBuff.END_TURN_IMMEDIATELY)) {
                    // Only End Turn is legal when this buff is active
                    legalActions = new int[1];
                    legalActions[0] = legal.length - 1; // End Turn action index
                    return legalActions;
                }

                if (!(properties.timeEaterCounterIdx >= 0 && counter[properties.timeEaterCounterIdx] >= 12)) {
                    for (int i = 0; i < properties.potions.size(); i++) {
                        if (properties.potions.get(i).isGenerated && properties.potions.get(i).generatedIdx > 0) {
                            continue;
                        }
                        if (potionUsable(i) && properties.potions.get(i).entityProperty.selectEnemy) {
                            var atLeastOneTarget = false;
                            for (int j = 0; j < enemies.size(); j++) {
                                if (enemies.get(j).isTargetable()) {
                                    atLeastOneTarget = true;
                                }
                            }
                            if (!atLeastOneTarget) {
                                continue;
                            }
                        }
                        if (potionUsable(i) && properties.potions.get(i) instanceof Potion.SmokeBomb) {
                            if (!Relic.isBossFight(this) && !GameStateUtils.isSurrounded(this)) {
                                legal[properties.cardDict.length + i] = true;
                                count++;
                            }
                        } else if (potionUsable(i) && !(properties.potions.get(i) instanceof Potion.FairyInABottle)) {
                            legal[properties.cardDict.length + i] = true;
                            count++;
                        }
                    }
                }
                boolean enthralledConstraint = properties.enthralledCardIdx >= 0 &&
                    GameStateUtils.getCardCount(getHandArrForRead(), handArrLen, properties.enthralledCardIdx) > 0;
                if (!isCardPlayBlocked()) {
                    for (int i = 0; i < handArrLen; i++) {
                        if (!legal[handArr[i]]) {
                            if (enthralledConstraint && handArr[i] != properties.enthralledCardIdx) {
                                continue;
                            }
                            if (hasBuff(PlayerBuff.ENTANGLED) && properties.cardDict[handArr[i]].cardType == Card.ATTACK) {
                                continue;
                            }
                            if (hasBuff(PlayerBuff.BOUND_CARD_PLAYED) && properties.cardDict[handArr[i]].isBound()) {
                                continue;
                            }
                            int cost = getCardEnergyCost(handArr[i]);
                            if (cost < 0 || cost > energy) {
                                continue;
                            }
                            if (properties.cardDict[handArr[i]].starCost > starResource && !(properties.voidFormCounterIdx >= 0 && (getCounterForRead()[properties.voidFormCounterIdx] & 0xFF) > 0)) {
                                continue;
                            }
                            if (properties.cardDict[handArr[i]].entityProperty.selectEnemy) {
                                var atLeastOneTarget = false;
                                for (int j = 0; j < enemies.size(); j++) {
                                    if (enemies.get(j).isTargetable()) {
                                        atLeastOneTarget = true;
                                    }
                                }
                                if (!atLeastOneTarget) {
                                    continue;
                                }
                            }
                            if (properties.biasedCognitionLimitCounterIdx >= 0) {
                                if (properties.character == CharacterEnum.DEFECT) {
                                    if (getPlayerForRead().getArtifact() == 0 && properties.cardDict[handArr[i]].cardName.startsWith("Biased") && calcFightProgress(true) < getCounterForRead()[properties.biasedCognitionLimitCounterIdx] / 100.0) {
                                        continue;
                                    }
                                } else if (properties.character == CharacterEnum.SILENT) {
                                    if (getPlayerForRead().getArtifact() == 0 && properties.cardDict[handArr[i]].cardName.startsWith("Wraith Form") && calcFightProgress(true) < getCounterForRead()[properties.biasedCognitionLimitCounterIdx] / 100.0) {
                                        continue;
                                    }
                                }
                            }
//                             how to stall genetic algo for echo form more effectively
//                            if (properties.echoFormCounterIdx >= 0 && properties.cardDict[handArr[i]].cardName.startsWith("Genetic Algorithm+")) {
//                                if (getCounterForRead()[properties.echoFormCounterIdx] == 0) {
//                                    continue;
//                                }
//                                int limit = getCounterForRead()[properties.echoFormCounterIdx] >> 16;
//                                if (limit == 0) {
//                                    continue;
//                                }
//                                int cardsPlayThisTurn = (getCounterForRead()[properties.echoFormCounterIdx] & ((1 << 16) - 1));
//                                if (cardsPlayThisTurn >= limit) {
//                                    continue;
//                                }
//                            }
                            count++;
                            legal[handArr[i]] = true;
                        }
                    }
                }
                legalActions = new int[count];
                int j = 0;
                for (int i = 0; i < legal.length; i++) {
                    if (legal[i]) {
                        legalActions[j++] = i;
                    }
                }
            } else if (actionCtx == GameActionCtx.SELECT_CARD_HAND) {
                if (currentAction.type() == GameActionType.PLAY_CARD) {
                    var canEndSelect = currentAction.idx() == properties.wellLaidPlansCardIdx;
                    canEndSelect |= currentAction.idx() == properties.gamblingChipsCardIdx;
                    canEndSelect |= properties.cardDict[currentAction.idx()].getBaseCard() instanceof CardColorless.Purity;
                    canEndSelect |= properties.cardDict[currentAction.idx()].getBaseCard() instanceof CardRegent2.Guards;
                    canEndSelect |= properties.cardDict[currentAction.idx()].getBaseCard() instanceof CardRegent2.GuardsP;
                    if (canEndSelect) {
                        getLegalActionsSelectCardFromArr(handArr, handArrLen, properties.cardDict[currentAction.idx()], properties.actionsByCtx[GameActionCtx.SELECT_CARD_HAND.ordinal()].length - 1);
                    } else {
                        getLegalActionsSelectCardFromArr(handArr, handArrLen, properties.cardDict[currentAction.idx()], -1);
                    }
                } else if (currentAction.type() == GameActionType.USE_POTION) {
                    getLegalActionsSelectCardFromArr(handArr, handArrLen, null, properties.actionsByCtx[GameActionCtx.SELECT_CARD_HAND.ordinal()].length - 1);
                }
            } else if (actionCtx == GameActionCtx.SELECT_CARD_DISCARD) {
                if (currentAction.type() == GameActionType.PLAY_CARD) {
                    getLegalActionsSelectCardFromArr(discardArr, discardArrLen, properties.cardDict[currentAction.idx()], -1);
                } else {
                    getLegalActionsSelectCardFromArr(discardArr, discardArrLen, null, -1);
                }
            } else if (actionCtx == GameActionCtx.SELECT_CARD_DECK) {
                getLegalActionsSelectCardFromArr(deckArr, deckArrLen, properties.cardDict[currentAction.idx()], -1);
            } else if (actionCtx == GameActionCtx.SELECT_CARD_EXHAUST) {
                getLegalActionsSelectCardFromArr(exhaustArr, exhaustArrLen, properties.cardDict[currentAction.idx()], -1);
            } else if (actionCtx == GameActionCtx.SCRYING) {
                legalActions = new int[2];
                legalActions[0] = deckArr[deckArrLen - 1 - scryCurrentCount];
                legalActions[1] = properties.actionsByCtx[GameActionCtx.SCRYING.ordinal()].length - 1;
            } else {
                int count = 0;
                for (int i = 0; i < properties.maxNumOfActions; i++) {
                    if (isActionLegalInternal(i)) {
                        count += 1;
                    }
                }
                legalActions = new int[count];
                int idx = 0;
                for (int i = 0; i < properties.maxNumOfActions; i++) {
                    if (isActionLegalInternal(i)) {
                        legalActions[idx++] = i;
                    }
                }
            }
        }
        return legalActions;
    }

    private void getLegalActionsSelectCardFromArr(short[] cardArr, int cardArrLen, Card card, int extraAction) {
        int count = 0;
        var seen = new boolean[properties.cardDict.length];
        for (int i = 0; i < cardArrLen; i++) {
            if (!seen[cardArr[i]] && (card == null || card.canSelectCard(properties.cardDict[cardArr[i]]))) {
                count++;
                seen[cardArr[i]] = true;
            }
        }
        if (extraAction >= 0) {
            legalActions = new int[count + 1];
            legalActions[legalActions.length - 1] = extraAction;
        } else {
            legalActions = new int[count];
        }
        int j = 0;
        for (int i = 0; i < cardArrLen; i++) {
            if (seen[cardArr[i]]) {
                legalActions[j++] = cardArr[i];
                seen[cardArr[i]] = false;
            }
        }
        Arrays.sort(legalActions);
    }

    public void doEval(Model model) {
        getLegalActions();
        NNOutput output = model.eval(this);
        policy = output.policy();
        v_health = output.v_health();
        v_win = output.v_win();
        v_extra = output.v_other();
    }

    public float[] getNNInput() {
        return properties.nnInputProperties.fillNNInput(this);
    }

    public String getNNInputDesc() {
        return properties.nnInputProperties.description;
    }

    public void printNNInput(float[] input) {
        properties.nnInputProperties.printNNInput(this, input);
    }

    public boolean isEncounter(PredefinedEncounter encounter) {
        return currentEncounter != null && currentEncounter.encounterEnum == encounter;
    }

    public boolean hasEnemyReordering() {
        return currentEncounter != null && currentEncounter.reordering != null;
    }

    public int[] getEnemyOrder() {
        if (currentEncounter == null || currentEncounter.reordering == null) {
            return null;
        }
        int[] order = new int[enemies.size()];
        for (int i = 0; i < order.length; i++) {
            order[i] = i;
        }
        currentEncounter.reordering.reorder(this, currentEncounter, order);
        return order;
    }

    public void addGameActionToEndOfDeque(GameEnvironmentAction action) {
        if (gameActionDeque == null) {
            gameActionDeque = new CircularArray<>();
        }
        gameActionDeque.addLast(action);
    }

    public void addGameActionToStartOfDeque(GameEnvironmentAction action) {
        if (gameActionDeque == null) {
            gameActionDeque = new CircularArray<>();
        }
        gameActionDeque.addFirst(action);
    }

    public void exhaustCardFromHand(int cardIdx) {
        removeCardFromHand(cardIdx);
        exhaustedCardHandle(cardIdx, false);
    }

    public void exhaustCardFromHandByPosition(int idx, boolean updateImmediately) {
        exhaustedCardHandle(getHandArrForWrite()[idx], false);
        getHandArrForWrite()[idx] = -1;
        if (updateImmediately) {
            updateHandArr();
        }
    }

    public void exhaustedCardHandle(int cardIdx, boolean fromCardPlay) {
        if (cardIdx >= properties.realCardsLen) {
            cardIdx = properties.tmpModifiedCardReverseTransformIdxes[cardIdx];
        }
        if (fromCardPlay && properties.strangeSpoon != null && properties.strangeSpoon.isRelicEnabledInScenario(this) && getSearchRandomGen().nextBoolean(RandomGenCtx.Misc)) {
            addCardToDiscard(cardIdx);
            return;
        }
        if (fromCardPlay && properties.blueCandle != null && properties.blueCandle.isRelicEnabledInScenario(this) && properties.cardDict[cardIdx].cardType == Card.CURSE) {
            doNonAttackDamageToPlayer(1, false, null);
        }
        properties.cardDict[cardIdx].onExhaust(this);
        addCardToExhaust(cardIdx);
        for (int i = 0; i < properties.onExhaustHandlers.size(); i++) {
            properties.onExhaustHandlers.get(i).handle(this);
        }
    }

    public boolean drawCardByIdx(int cardIdx, boolean addToHand) {
        if (removeCardFromDeck(cardIdx, false)) {
            if (addToHand) addCardToHand(cardIdx);
            return true;
        }
        return false;
    }

    public int discardHand(boolean triggerDiscard) {
        for (int i = handArrLen - 1; i >= 0; i--) {
            addCardToDiscard(handArr[i]);
            if (triggerDiscard) {
                triggerDiscardEffect(handArr[i]);
            }
        }
        int l = handArrLen;
        handArrLen = 0;
        return l;
    }

    public void reshuffle(boolean startOfBattleShuffle) {
        for (GameEventHandler handler : properties.onShuffleHandlers) {
            handler.handle(this);
        }
        // generate a new deck arr with fixed order instead of reusing discard, will help with consistency
        if (Configuration.SLAY_THE_SPIRE2_SHUFFLE_FORCED || properties.enableSL == null) {
            var discard = GameStateUtils.getCardArrCounts(discardArr, discardArrLen, properties.realCardsLen);
            if (deckArrLen > 0) {
                var deck = GameStateUtils.getCardArrCounts(deckArr, deckArrLen, properties.realCardsLen);
                for (int i = 0; i < discard.length; i++) {
                    discard[i] += deck[i];
                }
                discardArrLen += deckArrLen;
                deckArrLen = 0;
            }
            getDeckArrForWrite(discardArrLen);
            for (short i = 0; i < discard.length; i++) {
                for (int j = 0; j < discard[i]; j++) {
                    getDeckArrForWrite(discardArrLen)[deckArrLen++] = i;
                }
            }
        } else {
            int newLen = discardArrLen + deckArrLen;
            for (int i = 0; i < discardArrLen; i++) {
                getDeckArrForWrite(newLen)[deckArrLen + i] = discardArr[i];
            }
            deckArrLen = newLen;
        }
        if (properties.testingReplayMode) {
            com.alphaStS.test.TestReplay.applyShuffleFromQueue(this);
        } else if (properties.frozenEye != null && properties.frozenEye.isRelicEnabledInScenario(this)) {
            setIsStochastic();
            Utils.shuffle(this, getDeckArrForWrite(), deckArrLen, getSearchRandomGen());
            deckArrFixedDrawLen = deckArrLen;
        }
        discardArrLen = 0;
        if (!startOfBattleShuffle) {
            // Perfect Fit cards go to the top of the draw pile after a reshuffle
            for (int i = deckArrLen - 1 - deckArrFixedDrawLen; i >= 0; i--) {
                int idx = deckArr[i];
                if (properties.cardDict[idx] instanceof Card.CardWrapper cw && cw.mod.perfectFit) {
                    for (int j = i; j < deckArrLen - 1 - deckArrFixedDrawLen; j++) {
                        deckArr[j] = deckArr[j + 1];
                    }
                    deckArr[deckArrLen - 1 - deckArrFixedDrawLen] = (short) idx;
                    deckArrFixedDrawLen++;
                }
            }
        }
    }

    public String getActionString(GameAction action) {
        if (action.type() == GameActionType.BEGIN_BATTLE) {
            return "Begin Battle";
        } else if (action.type() == GameActionType.AFTER_RANDOMIZATION) {
            return "After Randomization";
        } else if (action.type() == GameActionType.PLAY_CARD) {
            return properties.cardDict[action.idx()].cardName;
        } else if (action.type() == GameActionType.END_TURN) {
            return "End Turn";
        } else if (action.type() == GameActionType.SELECT_ENEMY) {
            if (enemiesAlive > 1) {
                return "Select " + enemies.get(action.idx()).getName() + "(" + action.idx() + ")";
            } else {
                return "Select " + enemies.get(action.idx()).getName();
            }
        } else if (action.type() == GameActionType.SELECT_CARD_HAND) {
            return "Select " + properties.cardDict[action.idx()].cardName + " From Hand";
        } else if (action.type() == GameActionType.SELECT_CARD_DISCARD) {
            return "Select " + properties.cardDict[action.idx()].cardName + " From Discard";
        } else if (action.type() == GameActionType.SELECT_CARD_EXHAUST) {
            return "Select " + properties.cardDict[action.idx()].cardName + " From Exhaust";
        } else if (action.type() == GameActionType.SELECT_CARD_DECK) {
            return "Select " + properties.cardDict[action.idx()].cardName + " From Deck";
        } else if (action.type() == GameActionType.SCRY_KEEP_CARD) {
            if (action.idx() >= properties.realCardsLen) {
                return "Scry Discard Card";
            } else {
                return "Scry Keep " + properties.cardDict[action.idx()].cardName;
            }
        } else if (action.type() == GameActionType.SELECT_CARD_1_OUT_OF_MANY) {
            return "Select " + properties.cardDict[action.idx()].cardName + " Out Of Many";
        } else if (action.type() == GameActionType.USE_POTION) {
            return properties.potions.get(action.idx()).toString();
        } else if (action.type() == GameActionType.SELECT_SCENARIO) {
            return properties.preBattleGameScenariosList.get(action.idx()).getValue().desc();
        } else if (action.type() == GameActionType.BEGIN_PRE_BATTLE) {
            return "Begin Pre-Battle";
        } else if (action.type() == GameActionType.BEGIN_TURN) {
            return "Begin Turn";
        } else if (action.type() == GameActionType.END_SELECT_CARD_HAND) {
            return "End Selecting Card From Hand";
        } else if (action.type() == GameActionType.END_SELECT_CARD_1_OUT_OF_MANY) {
            return "End Selecting 1 Out Of Many";
        }
        return "Unknown";
    }

    public String getActionString(int i) {
        return i < 0 ? "None" : getActionString(getAction(i));
    }

    public GameAction getAction(int i) {
        return properties.actionsByCtx[actionCtx.ordinal()][getLegalActions()[i]];
    }

    public void clearNextStates() { // oom during training due to holding too many states
        if (ns != null) {
            Arrays.fill(ns, null);
        }
        bannedActions = null;
        transpositions = new HashMap<>();
        transpositionsLock = properties.multithreadedMTCS ? new ReentrantLock() : null;
        if (Configuration.UPDATE_TRANSPOSITIONS_ON_ALL_PATH) transpositionsParent = new HashMap<>();
        searchFrontier = null;
    }

    public void initSearchInfoLeaf() {
        if (q_total == null) q_total = new VArray(properties.v_total_len);
    }

    public void initSearchInfo() {
        if (q_total == null) {
            q_total = new VArray(properties.v_total_len);
        }
        if (q_child == null) {
            q_child = new VArray[policy.length];
        }
        n = new int[policy.length];
        ns = new State[policy.length];
    }

    public void clearAllSearchInfo() {
        policy = null;
        v_health = 0;
        v_win = 0;
        v_extra = null;
        q_total = null;
        q_child = null;
        n = null;
        ns = null;
        total_n = 0;
        transpositions = new HashMap<>();
        if (Configuration.UPDATE_TRANSPOSITIONS_ON_ALL_PATH) transpositionsParent = new HashMap<>();
        legalActions = null;
        terminalAction = -100;
        searchFrontier = null;
        bannedActions = null;
    }

    public void gainEnergy(int n) {
        energy = Math.max(energy + n, 0);
    }

    public void gainStar(int n) {
        starResource += n;
        for (int i = 0; i < properties.onStarChangeHandlers.size(); i++) {
            properties.onStarChangeHandlers.get(i).handle(this, n);
        }
    }

    public void forge(int amount) {
        if (properties.forgeCounterIdx < 0) return;
        if (properties.sovereignBladeCardIdx >= 0 && !hasSovereignBladeInHandDeckOrDiscard()) {
            getCounterForWrite()[properties.forgeCounterIdx] = 0;
            addCardToHand(createCard(properties.sovereignBladeCardIdx));
        }
        getCounterForWrite()[properties.forgeCounterIdx] += amount;
    }

    private boolean hasSovereignBladeInHandDeckOrDiscard() {
        for (int i = 0; i < handArrLen; i++) {
            if (isSovereignBlade(handArr[i])) {
                return true;
            }
        }
        for (int i = 0; i < deckArrLen; i++) {
            if (isSovereignBlade(deckArr[i])) {
                return true;
            }
        }
        for (int i = 0; i < discardArrLen; i++) {
            if (isSovereignBlade(discardArr[i])) {
                return true;
            }
        }
        return false;
    }

    private boolean isSovereignBlade(int cardIdx) {
        var base = properties.cardDict[cardIdx].getBaseCard();
        return base instanceof CardColorless2.SovereignBlade || base instanceof CardColorless2.SovereignBladeP;
    }

    public int lowerCardCostForCombat(int cardIndex) {
        if (cardIndex >= properties.realCardsLen || properties.cardDict[cardIndex].energyCost <= 0) {
            return cardIndex;
        }
        return properties.findCardIndex(properties.cardDict[cardIndex].getPermCostIfPossible(properties.cardDict[cardIndex].energyCost - 1));
    }

    public int addCardToHand(int cardIndex) {
        if (handArrLen >= GameState.HAND_LIMIT) {
            addCardToDiscard(cardIndex);
        } else {
            handArr = cardIdxArrAdd(handArr, !handCloned, handArrLen, cardIndex);
            handArrLen++;
            handCloned = true;
        }
        return cardIndex;
    }

    public boolean removeCardFromHand(int cardIndex) {
        for (int i = handArrLen - 1; i >= 0; i--) {
            if (handArr[i] == cardIndex) {
                getHandArrForWrite();
                for (int j = i; j < handArrLen - 1; j++) {
                    handArr[j] = handArr[j + 1];
                }
                handArrLen--;
                return true;
            }
        }
        return false;
    }

    public void removeCardFromHandByPosition(int idx) {
        for (int i = idx; i < handArrLen - 1; i++) {
            getHandArrForWrite()[i] = getHandArrForRead()[i + 1];
        }
        handArrLen--;
    }

    public void modifyCardInHandByPosition(int idx, int newCardIdx) {
        getHandArrForWrite()[idx] = (short) newCardIdx;
    }

    public void addCardToDiscard(int cardIndex) {
        if (properties.cardDict[cardIndex].isTmpModifiedUntilEndOfTurnCard()) {
            cardIndex = properties.tmpModifiedCardReverseTransformIdxes[cardIndex];
        }
        discardArr = cardIdxArrAdd(discardArr, !discardCloned, discardArrLen, cardIndex);
        discardArrLen++;
        discardCloned = true;
    }

    public int createCard(int cardIndex) {
        if (properties.forceFieldCounterIdx >= 0) {
            var baseCard = properties.cardDict[cardIndex].getBaseCard();
            if (baseCard instanceof CardDefect.ForceField forceField) {
                if (forceField.energyCost == 4) {
                    cardIndex = properties.findCardIndex(properties.cardDict[cardIndex].wrap(new CardDefect.ForceField(Math.max(4 - getCounterForRead()[properties.forceFieldCounterIdx], 0))));
                }
            }
            if (baseCard instanceof CardDefect.ForceFieldP forceField) {
                if (forceField.energyCost == 4) {
                    cardIndex = properties.findCardIndex(properties.cardDict[cardIndex].wrap(new CardDefect.ForceFieldP(Math.max(4 - getCounterForRead()[properties.forceFieldCounterIdx], 0))));
                }
            }
        }
        if (properties.bloodForBloodCounterIdx >= 0) {
            var baseCard = properties.cardDict[cardIndex].getBaseCard();
            if (baseCard instanceof CardIronclad.BloodForBlood bloodForBlood) {
                if (bloodForBlood.energyCost == 4) {
                    cardIndex = properties.findCardIndex(properties.cardDict[cardIndex].wrap(new CardIronclad.BloodForBlood(Math.max(4 - getCounterForRead()[properties.bloodForBloodCounterIdx], 0))));
                }
            }
            if (baseCard instanceof CardIronclad.BloodForBloodP bloodForBlood) {
                if (bloodForBlood.energyCost == 3) {
                    cardIndex = properties.findCardIndex(properties.cardDict[cardIndex].wrap(new CardIronclad.BloodForBloodP(Math.max(3 - getCounterForRead()[properties.bloodForBloodCounterIdx], 0))));
                }
            }
        }
        if (hasBuff(PlayerBuff.MASTER_REALITY) && properties.upgradeIdxes[cardIndex] >= 0) {
            cardIndex = properties.upgradeIdxes[cardIndex];
        }
        if (hasActiveMagiKnightDampen() && properties.temporaryDowngradeIdxes[cardIndex] >= 0) {
            cardIndex = properties.temporaryDowngradeIdxes[cardIndex];
        }
        for (int i = 0; i < properties.onCardCreationHandlers.size(); i++) {
            properties.onCardCreationHandlers.get(i).handle(this, cardIndex);
        }
        return cardIndex;
    }

    public void transformCard(short[] arr, int pos, int newCardIdx) {
        arr[pos] = (short) newCardIdx;
    }

    public void removeCardFromDiscard(int cardIndex) {
        for (int i = discardArrLen - 1; i >= 0; i--) {
            if (discardArr[i] == cardIndex) {
                getDiscardArrForWrite();
                for (int j = i; j < discardArrLen - 1; j++) {
                    discardArr[j] = discardArr[j + 1];
                }
                discardArrLen--;
                break;
            }
        }
    }

    public void removeCardFromDiscardByPosition(int idx) {
        for (int i = idx; i < discardArrLen - 1; i++) {
            getDiscardArrForWrite()[i] = getDiscardArrForRead()[i + 1];
        }
        discardArrLen--;
    }

    public void removeCardFromDeckByPosition(int idx) {
        if (idx > deckArrLen - 1 - deckArrFixedDrawLen) {
            deckArrFixedDrawLen--;
        }
        for (int i = idx; i < deckArrLen - 1; i++) {
            getDeckArrForWrite()[i] = getDeckArrForRead()[i + 1];
        }
        deckArrLen--;
    }

    public void removeCardFromExhaustByPosition(int idx) {
        for (int i = idx; i < exhaustArrLen - 1; i++) {
            getExhaustArrForWrite()[i] = getExhaustArrForRead()[i + 1];
        }
        exhaustArrLen--;
    }

    private void triggerDiscardEffect(int cardIndex) {
        properties.cardDict[cardIndex].onDiscard(this);
        if (properties.cardDict[cardIndex].sly()) {
            final int slyCardIdx = cardIndex;
            addGameActionToEndOfDeque(state1 -> {
                var action = state1.properties.actionsByCtx[GameActionCtx.PLAY_CARD.ordinal()][slyCardIdx];
                if (action != null) {
                    state1.playCard(action, -1, false, null, false, false, -1, -1, -1);
                    while (state1.actionCtx == GameActionCtx.SELECT_ENEMY) {
                        int enemyIdx = GameStateUtils.getRandomEnemyIdx(state1, RandomGenCtx.RandomEnemyGeneral);
                        state1.playCard(action, enemyIdx, false, null, false, false, -1, -1, -1);
                    }
                }
            });
        }
        if (properties.hoveringKite != null && properties.hoveringKite.isRelicEnabledInScenario(this)) {
            if (getCounterForRead()[properties.hoveringKiteCounterIdx] == 0) {
                gainEnergy(1);
                getCounterForWrite()[properties.hoveringKiteCounterIdx] = 1;
            }
        }
        if (properties.sneakyStrikeCounterIdx >= 0) {
            getCounterForWrite()[properties.sneakyStrikeCounterIdx] = 1;
        }
        if (properties.eviscerateCounterIdx >= 0) {
            getCounterForWrite()[properties.eviscerateCounterIdx] += 1;
        }
        if (properties.tingsha != null && properties.tingsha.isRelicEnabledInScenario(this)) {
            addGameActionToEndOfDeque(new GameEnvironmentAction() {
                @Override public void doAction(GameState state) {
                    var enemyIdx = GameStateUtils.getRandomEnemyIdx(state, RandomGenCtx.RandomEnemySwordBoomerang);
                    state.playerDoNonAttackDamageToEnemy(state.getEnemiesForWrite().getForWrite(enemyIdx), 3, true);
                }
                @Override public boolean equals(Object o) {
                    return o.getClass().equals(this.getClass());
                }
            });
        }
        if (properties.toughBandages != null && properties.toughBandages.isRelicEnabledInScenario(this)) {
            playerGainBlockNotFromCardPlay(3);
        }
    }

    public void discardCardFromHand(int cardIndex) {
        if (removeCardFromHand(cardIndex)) {
            addCardToDiscard(cardIndex);
            triggerDiscardEffect(cardIndex);
        }
    }

    public void discardCardFromHandByPosition(int idx, boolean updateImmediately) {
        var cardIdx = getHandArrForRead()[idx];
        addCardToDiscard(cardIdx);
        triggerDiscardEffect(cardIdx);
        getHandArrForWrite()[idx] = -1;
        if (updateImmediately) {
            updateHandArr();
        }
    }

    public void discardCardFromHandByPositionNoTrigger(int idx) {
        var cardIdx = getHandArrForRead()[idx];
        addCardToDiscard(cardIdx);
        getHandArrForWrite()[idx] = -1;
        updateHandArr();
    }

    public void addCardToDeckRandom(int idx) {
        addCardToDeckHelper(idx, true);
    }

    public void addCardToDeckNonRandom(int idx) {
        addCardToDeckHelper(idx, false);
    }

    private void addCardToDeckHelper(int idx, boolean random) {
        deckArrLen += 1;
        getDeckArrForWrite(deckArrLen);
        if (properties.frozenEye != null && properties.frozenEye.isRelicEnabledInScenario(this) && random) {
            var idxToInsert = 0;
            if (deckArrLen > 0) {
                setIsStochastic();
                idxToInsert = getSearchRandomGen().nextInt(deckArrLen, RandomGenCtx.CardDraw, new Tuple3<GameState, Integer, Integer>(this, 1, idx));
            }
            for (int i = deckArrLen - 1; i > idxToInsert; i--) {
                deckArr[i] = deckArr[i - 1];
            }
            deckArr[idxToInsert] = (short) idx;
            deckArrFixedDrawLen++;
        } else {
            for (int i = deckArrLen - 1; i >= deckArrLen - deckArrFixedDrawLen; i--) {
                deckArr[i] = deckArr[i - 1];
            }
            deckArr[deckArrLen - 1 - deckArrFixedDrawLen] = (short) idx;
        }
    }

    public boolean removeCardFromDeck(int cardIndex, boolean random) {
        var count = GameStateUtils.getCardCount(deckArr, deckArrLen, cardIndex);
        if (count > 0) {
            int r = 0;
            if (random && deckArrFixedDrawLen > 0) {
                for (int i = 0; i < deckArrFixedDrawLen; i++) {
                    if (deckArr[deckArrLen - 1 - i] == cardIndex) {
                        setIsStochastic();
                        r = getSearchRandomGen().nextInt(count, RandomGenCtx.CardDraw);
                    }
                }
            }
            // todo: always removed from end of deck if multiple copies (seek can choose which to remove), need to add ability for deck to choose
            int k = 0;
            for (int i = 0; i < deckArrLen; i++) {
                if (deckArr[i] == cardIndex && (k++) == r) {
                    getDeckArrForWrite();
                    if (i > deckArrLen - 1 - deckArrFixedDrawLen) {
                        deckArrFixedDrawLen--;
                    }
                    for (int j = i; j < deckArrLen - 1; j++) {
                        deckArr[j] = deckArr[j + 1];
                    }
                    deckArrLen -= 1;
                    break;
                }
            }
            return true;
        }
        return false;
    }

    public void addCardOnTopOfDeck(int idx) {
        if (properties.cardDict[idx].isTmpModifiedUntilEndOfTurnCard()) {
            idx = properties.tmpModifiedCardReverseTransformIdxes[idx];
        }
        deckArrLen += 1;
        getDeckArrForWrite(deckArrLen);
        deckArr[deckArrLen - 1] = (short) idx;
        deckArrFixedDrawLen++;
    }

    private void putCardOnTopOfDeck(int idx) {
        getDeckArrForWrite();
        for (int i = deckArrLen - deckArrFixedDrawLen - 1; i >= 0; i--) {
            if (deckArr[i] == idx) {
                deckArr[i] = deckArr[deckArrLen - deckArrFixedDrawLen - 1];
                deckArr[deckArrLen - deckArrFixedDrawLen - 1] = (short) idx;
                deckArrFixedDrawLen++;
                break;
            }
        }
    }

    public void addCardToExhaust(int cardIndex) {
        cardIndex = cardIndex >= properties.realCardsLen ? properties.tmpModifiedCardReverseTransformIdxes[cardIndex] : cardIndex;
        exhaustArr = cardIdxArrAdd(exhaustArr, !exhaustCloned, exhaustArrLen, cardIndex);
        exhaustArrLen++;
        exhaustCloned = true;
    }

    public void removeCardFromExhaust(int cardIndex) {
        for (int i = exhaustArrLen - 1; i >= 0; i--) {
            if (exhaustArr[i] == cardIndex) {
                getExhaustArrForWrite()[i] = getExhaustArrForRead()[exhaustArrLen - 1];
                exhaustArrLen--;
                break;
            }
        }
    }

    public GameActionCtx startScry(int count) {
        if (properties.goldenEye != null && properties.goldenEye.isRelicEnabledInScenario(this)) {
            count += 2;
        }
        var scryTotalCount = Math.min(count, deckArrLen);
        if (scryTotalCount == 0) {
            return GameActionCtx.PLAY_CARD;
        }
        scryCardIsKept = new boolean[scryTotalCount];
        if (scryTotalCount > deckArrFixedDrawLen) {
            if (properties.makingRealMove || properties.doingComparison) {
                Arrays.sort(getDeckArrForWrite(), 0, this.deckArrLen - deckArrFixedDrawLen);
            }
            for (int i = deckArrFixedDrawLen; i < scryTotalCount; i++) {
                setIsStochastic();
                var idx = getSearchRandomGen().nextInt(this.deckArrLen - deckArrFixedDrawLen, RandomGenCtx.CardDraw);
                var cardIdx = deckArr[idx];
                deckArr[idx] = deckArr[deckArrLen - 1 - i];
                deckArr[deckArrLen - 1 - i] = cardIdx;
                deckArrFixedDrawLen++;
            }
        }
        return GameActionCtx.SCRYING;
    }

    private boolean handleScryCardDecision(int cardIndex) {
        if (cardIndex < properties.realCardsLen) {
            scryCardIsKept = Arrays.copyOf(scryCardIsKept, scryCardIsKept.length);
            scryCardIsKept[scryCurrentCount] = true;
        }
        scryCurrentCount++;
        if (scryCurrentCount == scryCardIsKept.length) {
            // move all the cards that's not kept out of fixed deck portion
            int start = 0;
            int end = scryCardIsKept.length;
            while (true) {
                while (start < scryCardIsKept.length && scryCardIsKept[start]) {
                    start++;
                }
                while (end > start && !scryCardIsKept[end - 1]) {
                    end--;
                }
                if (start >= end) {
                    break;
                }
                var tmp = deckArr[deckArrLen - 1 - start];
                deckArr[deckArrLen - 1 - start] = deckArr[deckArrLen - 1 - end];
                deckArr[deckArrLen - 1 - end] = tmp;
            }
            for (int i = 0; i < scryCardIsKept.length; i++) {
                if (!scryCardIsKept[i]) {
                    deckArrFixedDrawLen--;
                }
            }
            scryCardIsKept = null;
            scryCurrentCount = 0;
            return true;
        }
        return false;
    }

    public int playerDoDamageToEnemy(Enemy enemy, int dmgInt, Card damageSource) {
        return playerDoDamageToEnemy(enemy, dmgInt, damageSource, false);
    }

    public boolean tryShootArrow(Enemy enemy, int damage, Card source) {
        return shootArrowForDamage(enemy, damage, source, 1) >= 0;
    }

    public int shootArrowForDamage(Enemy enemy, int damage, Card source, int aimMultiplier) {
        return shootArrowForDamage(enemy, damage, source, aimMultiplier, 1);
    }

    public int shootArrowForDamage(Enemy enemy, int damage, Card source, int aimMultiplier, int hits) {
        if (properties.arrowCounterIdx < 0 || getCounterForRead()[properties.arrowCounterIdx] <= 0 || !enemy.isAlive()) {
            return -1;
        }
        int quietus = properties.quietusCounterIdx >= 0 ? getCounterForRead()[properties.quietusCounterIdx] : 0;
        if (quietus > 0) {
            getCounterForWrite()[properties.quietusCounterIdx] = 0;
        }
        getCounterForWrite()[properties.arrowCounterIdx]--;
        enemy.impale();
        if (properties.explosiveArrowsCounterIdx >= 0 && counter[properties.explosiveArrowsCounterIdx] > 0) {
            for (Enemy other : getEnemiesForWrite().iterateOverAlive()) {
                playerDoDamageToEnemy(other, counter[properties.explosiveArrowsCounterIdx], new CardFool.ExplosiveArrows());
            }
        }
        int aim = properties.aimCounterIdx >= 0 ? getCounterForRead()[properties.aimCounterIdx] : 0;
        if (properties.aimCounterIdx >= 0) {
            getCounterForWrite()[properties.aimCounterIdx] = 0;
        }
        int damageDealt = 0;
        for (int i = 0; i < hits && enemy.isAlive(); i++) {
            int shotDamage = damage + aim * aimMultiplier;
            if (properties.honingCounterIdx >= 0) {
                shotDamage = (int) (shotDamage * (1 + counter[properties.honingCounterIdx] / 100.0));
            }
            if (quietus > 0) {
                shotDamage *= quietus;
            }
            damageDealt += playerDoDamageToEnemy(enemy, shotDamage, source);
        }
        for (GameEventHandler handler : properties.onArrowShotHandlers) {
            handler.handle(this);
        }
        return damageDealt;
    }

    public int dislodgeArrows(Enemy enemy) {
        int arrows = enemy.dislodgeArrows();
        for (int i = 0; i < arrows; i++) {
            getCounterForWrite()[properties.arrowCounterIdx]++;
            for (GameEventHandler handler : properties.onArrowDislodgeHandlers) {
                handler.handle(this);
            }
        }
        return arrows;
    }

    public int playerDoDamageToEnemy(Enemy enemy, int dmgInt, Card damageSource, boolean returnUnblockedDamage) {
        return playerDoDamageToEnemy(enemy, dmgInt, damageSource, returnUnblockedDamage, false);
    }

    public int playerDoDamageToEnemy(Enemy enemy, int dmgInt, Card damageSource, boolean returnUnblockedDamage, boolean doNotApplyDamageModifier) {
        double dmg = dmgInt;
        if (!doNotApplyDamageModifier) {
            var player = getPlayerForRead();
            // TODO: what is the ordering...
            if (hasBuff(PlayerBuff.WRIST_BLADE)) {
                dmg += 4;
            }
            if (currentlyPlayedCardIdx >= 0 && properties.mysticLighter != null
                    && properties.mysticLighter.isRelicEnabledInScenario(this)
                    && properties.cardDict[currentlyPlayedCardIdx].cardType == Card.ATTACK
                    && properties.cardDict[currentlyPlayedCardIdx].isEnchanted()) {
                dmg += 9;
            }
            if (properties.strikeDummy != null && properties.strikeDummy.isRelicEnabledInScenario(this) && CardManager.isStrike(damageSource)) {
                dmg += 3;
            }
            if (currentlyPlayedCardIdx >= 0 && properties.cardDict[currentlyPlayedCardIdx] instanceof Card.CardWrapper cw) {
                if (cw.mod.sharp > 0) dmg += cw.mod.sharp;
                if (cw.mod.momentumGained > 0) dmg += cw.mod.momentumGained;
                if (cw.mod.inky) dmg += 2;
                if (cw.mod.vigorous > 0) dmg += cw.mod.vigorous;
                if (cw.mod.instinct) dmg *= 2;
                if (cw.mod.corrupted) dmg *= 1.5;
            }
            dmg += player.getStrength();
            if (hasBuff(PlayerBuff.AKABEKO)) {
                dmg += 8;
            }
            if (properties.miniatureCannon != null && properties.miniatureCannon.isRelicEnabledInScenario(this) && CardManager.isUpgraded(damageSource)) {
                dmg += 3;
            }
            if (properties.strikeDummyQQQ != null && properties.strikeDummyQQQ.isRelicEnabledInScenario(this) && CardManager.isStrike(damageSource)) {
                dmg += 1;
            }
            if (properties.accuracyCounterIdx >= 0 && (damageSource instanceof CardColorless.Shiv || damageSource instanceof CardColorless.ShivP)) {
                dmg += getCounterForRead()[properties.accuracyCounterIdx];
            }
            if (properties.vigorCounterIdx >= 0 && counter[properties.vigorCounterIdx] > 0) {
                dmg += counter[properties.vigorCounterIdx];
            }
            if (enemy.getConqueror() > 0 && (damageSource instanceof CardColorless2.SovereignBlade || damageSource instanceof CardColorless2.SovereignBladeP)) {
                dmg *= 2;
            }
            if (properties.penNibCounterIdx >= 0 && counter[properties.penNibCounterIdx] == 9) {
                dmg *= 2;
            }
            if (properties.phantasmalKillerCounterIdx >= 0 && (counter[properties.phantasmalKillerCounterIdx] & ((1 << 8) - 1)) > 0) {
                dmg *= 2;
            }
            if (properties.shadowStepCounterIdx >= 0 && (counter[properties.shadowStepCounterIdx] & 0xFF) > 0) {
                dmg *= 2;
            }
            if (properties.gigantificationCounterIdx >= 0 && counter[properties.gigantificationCounterIdx] > 0) {
                dmg *= 3;
                getCounterForWrite()[properties.gigantificationCounterIdx]--;
            }
            if (properties.lethalityCounterIdx >= 0 && counter[properties.lethalityCounterIdx] > 0 &&
                    counter[properties.attacksPlayedThisTurnCounterIdx] == 0) {
                dmg = dmg * (1 + counter[properties.lethalityCounterIdx] / 100.0);
            }
            if (properties.vitruvianMinion != null && properties.vitruvianMinion.isRelicEnabledInScenario(this) && damageSource.cardName.contains("Minion")) {
                dmg *= 2;
            }
            if (enemy.getDislikeYou() > 0 && damageSource.getBaseCard().entityProperty.canShootArrow) {
                dmg *= 1 + enemy.getDislikeYou() / 100.0;
            }
            if (enemy.getImpaled() > 0 && damageSource.cardType == Card.ATTACK && properties.serratedArrowsCounterIdx >= 0) {
                dmg *= 1 + counter[properties.serratedArrowsCounterIdx] / 100.0;
            }
            if (enemy.getVulnerable() > 0) {
                double vulnMult = properties.paperPhrog != null && properties.paperPhrog.isRelicEnabledInScenario(this) ? 1.75 : 1.5;
                if (properties.crueltyCounterIdx >= 0 && counter[properties.crueltyCounterIdx] > 0) {
                    vulnMult += counter[properties.crueltyCounterIdx] / 100.0;
                }
                if (enemy.getDebilitate() > 0) {
                    vulnMult = (vulnMult - 1.0) * 2 + 1.0;
                }
                dmg = dmg * vulnMult;
            }
            if (properties.trackingCounterIdx >= 0 && counter[properties.trackingCounterIdx] > 0 && enemy.getWeak() > 0) {
                dmg *= 1.5;
            }
            if (player.getWeak() > 0) {
                dmg = dmg * 0.75;
            }
            // Watcher stance damage modifiers
            if (properties.character == CharacterEnum.WATCHER) {
                if (stance == Stance.WRATH) {
                    dmg *= 2;
                } else if (stance == Stance.DIVINITY) {
                    dmg *= 3;
                }
            }
        }
        if (enemy.isAlive() && enemy.getHealth() > 0) {
            if (properties.anyEntityProperty.needToKeepTrackOfEnemyHitCount) {
                enemy.incrementHitByAttack();
            }
            int enemyBlockBefore = enemy.getBlock();
            int dmgDone = enemy.damage(dmg, this);
            if (properties.arrowCounterIdx >= 0) {
                if (enemy.hitImpaled()) {
                    getCounterForWrite()[properties.arrowCounterIdx]++;
                    for (GameEventHandler handler : properties.onArrowDislodgeHandlers) {
                        handler.handle(this);
                    }
                }
                if (enemy.getHealth() == 0) {
                    dislodgeArrows(enemy);
                }
            }
            if (dmgDone >= 30 && properties.mightyWings != null
                    && properties.mightyWings.isRelicEnabledInScenario(this)) {
                playerGainStrength(2);
            }

            if (dmgDone > 0 && enemyBlockBefore > 0 && enemy.getBlock() == 0 && properties.handDrill != null && 
                properties.handDrill.isRelicEnabledInScenario(this)) {
                enemy.applyDebuff(this, DebuffType.VULNERABLE, 2);
            }

            if (dmgDone > 0 && hasBuff(PlayerBuff.REAPER_FORM)) {
                enemy.applyDebuff(this, DebuffType.DOOM, dmgDone);
            }
            if (dmgDone > 0 && currentlyPlayedCardIdx >= 0 && properties.cardDict[currentlyPlayedCardIdx] instanceof Card.CardWrapper cw && cw.mod.inky) {
                enemy.applyDebuff(this, DebuffType.WEAK, 1);
            }
            if (enemy.getHealth() == 0) {
                for (var handler : properties.onEnemyDeathHandlers) {
                    handler.handle(this, enemy, EnemyDeathCause.NORMAL);
                }
            } else if (dmgDone > 0 && properties.envenomCounterIdx >= 0 && getCounterForRead()[properties.envenomCounterIdx] > 0) {
                enemy.applyDebuff(this, DebuffType.POISON, getCounterForRead()[properties.envenomCounterIdx]);
            }
            if (enemy.getTalkToTheHand() > 0) {
                playerGainBlockNotFromCardPlay(enemy.getTalkToTheHand());
            }
            if (enemy instanceof EnemyBeyond.Spiker spiker) {
                doNonAttackDamageToPlayer(spiker.getThorn(), true, spiker);
            }
            if (!enemy.isAlive()) {
                adjustEnemiesAlive(-1);
            }
            return returnUnblockedDamage ? dmgDone : (int) dmg;
        }
        return 0;
    }

    public void dealDamageToOtsy(int amount) {
        int currentHP = getCounterForRead()[properties.otsyHPCounterIdx];
        if (currentHP <= 0) return;
        int actualDmg = Math.min(amount, currentHP);
        getCounterForWrite()[properties.otsyHPCounterIdx] -= actualDmg;
        for (var handler : properties.onOtsyLosesHPHandlers) {
            handler.handle(this, actualDmg);
        }
        if (getCounterForRead()[properties.otsyHPCounterIdx] == 0) {
            getCounterForWrite()[properties.otsyMaxHPCounterIdx] = 0;
            for (var handler : properties.onOtsyDeathHandlers) {
                handler.handle(this);
            }
        }
    }

    public void summon(int n) {
        if (properties.otsyHPCounterIdx >= 0) {
            getCounterForWrite()[properties.otsyHPCounterIdx] += n;
            getCounterForWrite()[properties.otsyMaxHPCounterIdx] += n;
        }
    }

    public int otsyDoDamageToEnemy(Enemy enemy, int dmgInt) {
        if (properties.otsyAttackedThisTurnCounterIdx >= 0) {
            getCounterForWrite()[properties.otsyAttackedThisTurnCounterIdx]++;
        }
        for (var handler : properties.onOtsyAttackHandlers) {
            handler.handle(this);
        }
        int bonus = properties.otsyDamageBonusCounterIdx >= 0 ? getCounterForRead()[properties.otsyDamageBonusCounterIdx] : 0;
        double dmg = dmgInt + bonus;
        if (enemy.getVulnerable() > 0) {
            double vulnMult = 1.5;
            if (enemy.getDebilitate() > 0) {
                vulnMult = (vulnMult - 1.0) * 2 + 1.0;
            }
            dmg *= vulnMult;
        }
        if (enemy.isAlive() && enemy.getHealth() > 0) {
            int dmgDone = enemy.damage(dmg, this);
            if (enemy.getSicEm() > 0) {
                summon(enemy.getSicEm());
            }
            if (enemy.getHealth() == 0) {
                if (properties.arrowCounterIdx >= 0) {
                    dislodgeArrows(enemy);
                }
                for (var handler : properties.onEnemyDeathHandlers) {
                    handler.handle(this, enemy, EnemyDeathCause.NORMAL);
                }
            }
            if (!enemy.isAlive()) {
                adjustEnemiesAlive(-1);
            }
            return dmgDone;
        }
        return 0;
    }

    public void checkWristBladeBuffForZeroCostAttack(int cardIdx) {
        if (properties.wristBlade != null && properties.wristBlade.isRelicEnabledInScenario(this)) {
            if (properties.cardDict[cardIdx].cardType == Card.ATTACK && getCardEnergyCost(cardIdx) == 0) {
                addBuff(PlayerBuff.WRIST_BLADE);
            }
        }
    }

    public void removeWristBladeBuff() {
        removeBuff(PlayerBuff.WRIST_BLADE);
    }

    public void adjustEnemiesAlive(int count) {
        enemiesAlive += count;
        if (enemiesAlive == 0) {
            addGameActionToStartOfDeque(EndOfGameAction.instance);
        }
    }

    public void playerDoNonAttackDamageToEnemy(Enemy enemy, int dmg, boolean blockable) {
        if (enemy.isAlive() && enemy.getHealth() > 0) {
            enemy.nonAttackDamage(dmg, blockable, this);
            if (enemy.getHealth() == 0) {
                if (properties.arrowCounterIdx >= 0) {
                    dislodgeArrows(enemy);
                }
                for (var handler : properties.onEnemyDeathHandlers) {
                    handler.handle(this, enemy, EnemyDeathCause.NORMAL);
                }
            }
            if (!enemy.isAlive()) {
                adjustEnemiesAlive(-1);
            }
        }
    }

    private double calcEnemyDamageModifiers(EnemyReadOnly enemy, int dmgInt) {
        double dmg = dmgInt + enemy.getStrength();
        if (dmg < 0) {
            dmg = 0;
        }
        if (player.getVulnerable() > 0) {
            dmg *= 1.5;
        }
        if (getStance() == Stance.WRATH) {
            dmg *= 2;
        }
        if (enemy.getWeak() > 0) {
            double weakMult = properties.paperKrane != null && properties.paperKrane.isRelicEnabledInScenario(this) ? 0.6 : 0.75;
            if (enemy.getDebilitate() > 0) {
                weakMult = 1.0 - (1.0 - weakMult) * 2;
            }
            dmg *= weakMult;
        }
        if (hasBuff(PlayerBuff.COLOSSUS) && enemy.getVulnerable() > 0) {
            dmg *= 0.5;
        }
        if (properties.surroundedEnemiesFacingCounterIdx >= 0) {
            if (getCounterForRead()[properties.surroundedEnemiesFacingCounterIdx] == 1 &&
                    (enemy instanceof EnemyEnding.SpireSpear || enemy instanceof EnemyHive.Rocket)) {
                dmg *= 1.5;
            } else if (getCounterForRead()[properties.surroundedEnemiesFacingCounterIdx] == 2 &&
                    (enemy instanceof EnemyEnding.SpireShield || enemy instanceof EnemyHive.Crusher)) {
                dmg *= 1.5;
            }
        }
        if (enemy.getBeetleJuice() > 0) {
            dmg *= 0.7;
        }
        if (properties.intangibleCounterIdx >= 0 && getCounterForRead()[properties.intangibleCounterIdx] > 0 && dmg > 0) {
            dmg = 1;
        }
        if (properties.undyingSigil != null && properties.undyingSigil.isRelicEnabledInScenario(this) && enemy.getDoom() >= enemy.getHealth()) {
            dmg *= 0.5;
        }
        return dmg;
    }

    public int enemyDoDamageToPlayer(EnemyReadOnly enemy, int dmgInt, int times) {
        int move = enemy.getMove();
        int totalDmgDealt = 0;
        var player = getPlayerForWrite();
        double dmg = calcEnemyDamageModifiers(enemy, dmgInt);
        if (properties.conductorsBaton != null && properties.conductorsBaton.isRelicEnabledInScenario(this)
                && hasBuff(PlayerBuff.WAH_MELODY) && hasBuff(PlayerBuff.CHO_MELODY) && hasBuff(PlayerBuff.KI_MELODY)) {
            dmg *= 0.75;
        }
        for (int i = 0; i < times; i++) {
            if (!enemy.isAlive() || enemy.getMove() != move) { // dead or interrupted
                return totalDmgDealt;
            }
            int dmgToPlayer = (int) dmg;
            if (properties.wuppyHPCounterIdx >= 0 && properties.wuppy != null && properties.wuppy.isRelicEnabledInScenario(this)
                    && getCounterForRead()[properties.wuppyHPCounterIdx] > 0) {
                int absorbed = Math.min(getCounterForRead()[properties.wuppyHPCounterIdx], dmgToPlayer);
                getCounterForWrite()[properties.wuppyHPCounterIdx] -= absorbed;
                dmgToPlayer -= absorbed;
            }
            if (dmgToPlayer <= 0) {
                continue;
            }
            int blockedDamage = Math.min(player.getBlock(), dmgToPlayer);
            int dmgDealt = player.damage(this, dmgToPlayer);
            totalDmgDealt += dmgDealt;
            if (blockedDamage > 0 && properties.reflectCounterIdx >= 0 && getCounterForRead()[properties.reflectCounterIdx] > 0) {
                int enemyIdx = getEnemiesForRead().find(enemy);
                playerDoNonAttackDamageToEnemy(getEnemiesForWrite().getForWrite(enemyIdx), blockedDamage, true);
            }
            if (dmgDealt >= 0) {
                for (OnDamageHandler handler : properties.onDamageHandlers) {
                    handler.handle(this, enemy, true, dmgDealt);
                }
            }
        }
        return totalDmgDealt;
    }

    public int enemyCalcDamageToPlayer(Enemy enemy, int dmgInt) {
        return (int) calcEnemyDamageModifiers(enemy, dmgInt);
    }

    public void doNonAttackDamageToPlayer(int dmg, boolean blockable, Object source) {
        if (properties.intangibleCounterIdx >= 0 && getCounterForRead()[properties.intangibleCounterIdx] > 0 && dmg > 0) {
            dmg = 1;
        }
        var damageDealt = getPlayerForWrite().nonAttackDamage(this, dmg, blockable);
        if (dmg > 0 && properties.tungstenRod != null && properties.tungstenRod.isRelicEnabledInScenario(this)) {
            dmg -= 1;
        }
        if (dmg > 0) {
            for (OnDamageHandler handler : properties.onDamageHandlers) {
                handler.handle(this, source, false, damageDealt);
            }
        }
    }

    public void healPlayer(int hp) {
        if (properties.markOfTheBloom != null && properties.markOfTheBloom.isRelicEnabledInScenario(this)) {
            return;
        }
        if (properties.magicFlower != null && properties.magicFlower.isRelicEnabledInScenario(this)) {
            hp = (int) Math.ceil(hp * 1.5);
        }
        var healed = getPlayerForWrite().heal(hp);
        if (healed > 0) {
            for (var handler : properties.onHealHandlers) {
                handler.handle(this, null, false, healed);
            }
        }
    }

    public short[] getDeckArrForRead() {
        return deckArr;
    }

    public short[] getDeckArrForWrite() {
        if (!deckCloned) {
            deckArr = Arrays.copyOf(deckArr, Math.min(deckArr.length, deckArrLen + 2));
            deckCloned = true;
        }
        return deckArr;
    }

    private short[] getDeckArrForWrite(int newArrLen) {
        if (newArrLen >= deckArr.length) {
            deckArr = Arrays.copyOf(deckArr, newArrLen);
            if (!deckCloned) {
                deckCloned = true;
            }
        } else if (!deckCloned) {
            deckArr = Arrays.copyOf(deckArr, deckArr.length);
            deckCloned = true;
        }
        return deckArr;
    }

    public short[] getHandArrForRead() {
        return handArr;
    }

    public short[] getHandArrForWrite() {
        if (!handCloned) {
            handArr = Arrays.copyOf(handArr, Math.min(handArr.length, handArrLen + 2));
            handCloned = true;
        }
        return handArr;
    }

    public void updateHandArr() {
        getHandArrForWrite();
        int write = 0;
        for (int i = 0; i < handArrLen; i++) {
            if (handArr[i] >= 0) {
                handArr[write++] = handArr[i];
            }
        }
        handArrLen = write;
    }

    public short[] getDiscardArrForRead() {
        return discardArr;
    }

    public short[] getDiscardArrForWrite() {
        if (!discardCloned) {
            discardArr = Arrays.copyOf(discardArr, Math.min(discardArr.length, discardArrLen + 2));
            discardCloned = true;
        }
        return discardArr;
    }

    public short[] getExhaustArrForRead() {
        return exhaustArr;
    }

    public short[] getExhaustArrForWrite() {
        if (!exhaustCloned) {
            exhaustArr = Arrays.copyOf(exhaustArr, Math.min(exhaustArr.length, exhaustArrLen + 2));
            exhaustCloned = true;
        }
        return exhaustArr;
    }

    public void addCardToChosenCards(int cardIndex) {
        chosenCardsArr = cardIdxArrAdd(chosenCardsArr, true, chosenCardsArrLen, cardIndex);
        chosenCardsArrLen++;
    }

    public int[] getCounterForRead() {
        return counter;
    }

    public int[] getCounterForWrite() {
        if (!counterCloned) {
            counter = Arrays.copyOf(counter, counter.length);
            counterCloned = true;
        }
        return counter;
    }

    public EnemyListReadOnly getEnemiesForRead() {
        return enemies;
    }

    public EnemyList getEnemiesForWrite() {
        if (!enemiesCloned) {
            enemies = new EnemyList(enemies);
            enemiesCloned = true;
        }
        return enemies;
    }

    public PlayerReadOnly getPlayerForRead() {
        return player;
    }

    public Player getPlayerForWrite() {
        if (!playerCloned) {
            player = new Player(player);
            playerCloned = true;
        }
        return player;
    }

    public void playerGainStrength(int n) {
        if (n > 0 && properties.ruinedHelmet != null && properties.ruinedHelmet.isRelicEnabledInScenario(this)
                && hasBuff(PlayerBuff.RUINED_HELMET)) {
            n *= 2;
            removeBuff(PlayerBuff.RUINED_HELMET);
        }
        getPlayerForWrite().gainStrength(n);
    }

    private int applyCardBlockModification(int n_int) {
        double n = n_int;
        if (properties.stretchCounterIdx >= 0 && currentlyPlayedCardIdx >= 0 && getCounterForRead()[properties.stretchCounterIdx] > 0) {
            n += getCounterForRead()[properties.stretchCounterIdx];
            getCounterForWrite()[properties.stretchCounterIdx + 1] = 1;
        }
        n += getPlayerForRead().getDexterity();
        if (currentlyPlayedCardIdx >= 0 && properties.cardDict[currentlyPlayedCardIdx] instanceof Card.CardWrapper cw && cw.mod.nimble > 0) {
            n += cw.mod.nimble;
        }
        if (properties.noMoreBlockFromCardsCounterIdx >= 0 && getCounterForRead()[properties.noMoreBlockFromCardsCounterIdx] > 0) {
            return 0;
        }
        n = getPlayerForRead().getFrail() > 0? n * 0.75 : n;
        if (n < 0) {
            n = 0;
        }
        if (properties.shadowmeldCounterIdx >= 0) {
            n *= (1 + getCounterForRead()[properties.shadowmeldCounterIdx]);
        }
        if (properties.vambraceCounterIdx >= 0 && properties.vambrace.isRelicEnabledInScenario(this) && getCounterForRead()[properties.vambraceCounterIdx] == 0) {
            getCounterForWrite()[properties.vambraceCounterIdx] = 1;
            n *= 2;
        }
        if (properties.paelsLegionCounterIdx >= 0 && properties.paelsLegion.isRelicEnabledInScenario(this) && getCounterForRead()[properties.paelsLegionCounterIdx] == 0) {
            getCounterForWrite()[properties.paelsLegionCounterIdx + 1] = 1;
            n *= 2;
        }
        if (properties.unmovableCounterIdx >= 0) {
            int uv = getCounterForRead()[properties.unmovableCounterIdx];
            if (((uv >> 16) & 0xFF) > ((uv >> 8) & 0xFF) && (uv & 1) == 0) {
                getCounterForWrite()[properties.unmovableCounterIdx] |= 1;
                n *= 2;
            }
        }
        if (properties.vitruvianMinion != null && properties.vitruvianMinion.isRelicEnabledInScenario(this)
                && currentAction != null && currentAction.type() == GameActionType.PLAY_CARD
                && properties.cardDict[currentAction.idx()].cardName.contains("Minion")) {
            n *= 2;
        }
        return (int) n;
    }

    public int playerGainBlock(int n) {
        n = applyCardBlockModification(n);
        if (n == 0) {
            return 0;
        }
        int blockGained = getPlayerForWrite().gainBlock(n);
        if (blockGained > 0) {
            for (var handler : properties.onBlockHandlers) {
                handler.handle(this);
            }
        }
        return blockGained;
    }

    public int playerGainBlockNextTurn(int n) {
        n = applyCardBlockModification(n);
        if (n == 0) {
            return 0;
        }
        int blockGained = getPlayerForWrite().gainBlockNextTurn(n, this);
        if (blockGained > 0) {
            for (var handler : properties.onBlockHandlers) {
                handler.handle(this);
            }
        }
        return blockGained;
    }

    public int playerGainBlockNextNextTurn(int n) {
        n = applyCardBlockModification(n);
        if (n == 0) {
            return 0;
        }
        int blockGained = getPlayerForWrite().gainBlockNextNextTurn(n, this);
        if (blockGained > 0) {
            for (var handler : properties.onBlockHandlers) {
                handler.handle(this);
            }
        }
        return blockGained;
    }

    public void playerGainBlockNotFromCardPlay(int n) {
        getPlayerForWrite().gainBlockNotFromCardPlay(n, this);
    }

    public DrawOrderReadOnly getDrawOrderForRead() {
        return drawOrder;
    }

    public DrawOrder getDrawOrderForWrite() {
        if (!drawOrderCloned) {
            drawOrder = new DrawOrder(drawOrder);
            drawOrderCloned = true;
        }
        return drawOrder;
    }

    public short[] getPotionsStateForRead() {
        return potionsState;
    }

    public short[] getPotionsStateForWrite() {
        if (!potionsStateCloned) {
            potionsState = Arrays.copyOf(potionsState, potionsState.length);
            potionsStateCloned = true;
        }
        return potionsState;
    }

    public GameAction getCurrentAction() {
        return currentAction;
    }

    public RandomGen getSearchRandomGen() {
        return getSearchRandomGen(properties.makingRealMove);
    }

    public RandomGen getSearchRandomGen(boolean realMove) {
        if ((realMove && properties.enableSL == null) || searchRandomGen == null) {
            return properties.realMoveRandomGen != null ? properties.realMoveRandomGen : properties.random;
        }
        if (Configuration.COMMON_RANDOM_NUMBER_VARIANCE_REDUCTION && !searchRandomGenCloned) {
            searchRandomGen = searchRandomGen.getCopy();
            searchRandomGenCloned = true;
        }
        return searchRandomGen;
    }

    public void setSearchRandomGen(RandomGen randomGen) {
        searchRandomGen = randomGen;
        searchRandomGenCloned = true;
    }

    public StringBuilder getStateDesc() {
        if (stateDesc == null) {
            stateDesc = new StringBuilder();
        }
        return stateDesc;
    }

    public String getStateDescStr() {
        return stateDesc == null ? "" : stateDesc.toString();
    }

    public void killEnemy(int i, boolean triggerOnDeathHandler) {
        killEnemy(i, triggerOnDeathHandler, EnemyDeathCause.NORMAL);
    }

    public void killEnemy(int i, boolean triggerOnDeathHandler, EnemyDeathCause cause) {
        if (getEnemiesForRead().get(i).isAlive()) {
            var enemy = getEnemiesForWrite().getForWrite(i);
            enemy.setHealth(0);
            if (properties.arrowCounterIdx >= 0) {
                dislodgeArrows(enemy);
            }
            adjustEnemiesAlive(-1);
            if (triggerOnDeathHandler) {
                for (var handler : properties.onEnemyDeathHandlers) {
                    handler.handle(this, getEnemiesForRead().get(i), cause);
                }
            }
        }
    }

    public void reviveEnemy(int idx, boolean getNextMove, int startingHealth) {
        if (!getEnemiesForRead().get(idx).isAlive()) {
            getEnemiesForWrite().replace(idx, properties.originalEnemies.getForWrite(idx));
            setIsStochastic();
            var enemy = getEnemiesForWrite().getForWrite(idx);
            if (startingHealth < 0) {
                enemy.randomize(this, properties.curriculumTraining, -1);
            } else {
                enemy.setHealth(startingHealth);
            }
            enemy.properties = enemy.properties.clone();
            enemy.setMaxHealthInBattle(enemy.getHealth());
            if (getNextMove && !properties.isRunicDomeEnabled(this)) {
                var oldIsStochastic = isStochastic;
                isStochastic = false;
                enemy.nextMove(this, getSearchRandomGen());
                if (properties.makingRealMove && isStochastic) {
                    getStateDesc().append(getStateDesc().length() > 0 ? "; " : "").append(enemy.getName()).append(" (").append(idx).append(") choose move ").append(enemy.getMoveString(this));
                }
                isStochastic = oldIsStochastic | isStochastic;
            }
            adjustEnemiesAlive(1);
        } else {
            throw new IllegalArgumentException();
        }
    }

    public boolean potionUsed(int i) {
        return potionsState[i * 3 + 2] == 1 && potionsState[i * 3] == 0;
    }

    public boolean hadPotion(int i) {
        return potionsState[i * 3 + 2] == 1;
    }

    public boolean potionUsable(int i) {
        return potionsState[i * 3] == 1 && potionPenalty(i) > 0;
    }

    public int potionPenalty(int i) {
        return potionsState[i * 3 + 1];
    }

    public void setPotionUsable(int i) {
        getPotionsStateForWrite()[i * 3] = 1;
        getPotionsStateForWrite()[i * 3 + 2] = 1;
    }

    public void setPotionPenalty(int i, short penalty) {
        getPotionsStateForWrite()[i * 3 + 1] = penalty;
    }

    public void setPotionUnusable(int i, short penalty) {
        getPotionsStateForWrite()[i * 3] = 0;
        getPotionsStateForWrite()[i * 3 + 1] = penalty;
        getPotionsStateForWrite()[i * 3 + 2] = 0;
    }

    public void setPotionUsed(int i) {
        getPotionsStateForWrite()[i * 3] = 0;
    }

    public void setSelect1OutOf3Idxes(int idx1, int idx2, int idx3) {
        setSelect1OutOfManyIdxes(new int[] {idx1, idx2, idx3});
    }

    public void setSelect1OutOfManyIdxes(int[] cardIdxes) {
        short[] idxes = new short[cardIdxes.length];
        int len = 0;
        for (int cardIdx : cardIdxes) {
            if (cardIdx >= 0 && cardIdx < properties.cardDict.length) {
                idxes[len++] = (short) properties.select1OutOf3CardsReverseIdxes[cardIdx];
            }
        }
        select1OutOf3CardsIdxes = Arrays.copyOf(idxes, len);
        Arrays.sort(select1OutOf3CardsIdxes);
    }

    public short[] getSelectedCardsForRead() {
        short[] cards = new short[select1OutOf3CardsIdxes.length];
        for (int i = 0; i < cards.length; i++) {
            cards[i] = (short) properties.select1OutOf3CardsIdxes[select1OutOf3CardsIdxes[i]];
        }
        return cards;
    }

    public void setSelect1OutOf3Idxes(int[] possibleCardIdxes) {
        boolean interactive = getSearchRandomGen() instanceof InteractiveMode.RandomGenInteractive;
        int idx1 = getSearchRandomGen().nextInt(possibleCardIdxes.length, RandomGenCtx.SelectCard1OutOf3,
                interactive ? new Tuple3<>(this, (255 << 8) + 255, possibleCardIdxes) : null);
        int idx2 = getSearchRandomGen().nextInt(possibleCardIdxes.length - 1, RandomGenCtx.SelectCard1OutOf3,
                interactive ? new Tuple3<>(this, (255 << 8) + idx1, possibleCardIdxes) : null);
        int idx3 = getSearchRandomGen().nextInt(possibleCardIdxes.length - 2, RandomGenCtx.SelectCard1OutOf3,
                interactive ? new Tuple3<>(this, (idx2 << 8) + idx1, possibleCardIdxes) : null);
        if (idx2 >= idx1) {
            idx2++;
        }
        if (idx3 >= Math.min(idx1, idx2)) {
            idx3++;
        }
        if (idx3 >= Math.max(idx1, idx2)) {
            idx3++;
        }
        setSelect1OutOf3Idxes(possibleCardIdxes[idx1], possibleCardIdxes[idx2], possibleCardIdxes[idx3]);
        setIsStochastic();
    }

    public double getVExtra(int vExtraIdx) {
        return v_extra == null ? 0 : v_extra[vExtraIdx];
    }

    public void setIsStochastic() {
        // todo: I think the battle ends immediately on enemies death, maybe only distilled
        // chaos/havoc with bird faced urn, or meat on the bone + e.g. guardian may heal/dmg?
        if (isTerminal() <= 0) {
            isStochastic = true;
        }
    }

    // Defect specific
    public short[] getOrbs() {
        return orbs;
    }

    public void channelOrb(OrbType orb) {
        if (orbs == null) return;
        if (orbs[orbs.length - 2] != 0) {
            evokeOrb(1);
            orbs[orbs.length - 2] = (short) orb.ordinal();
            if (orb == OrbType.DARK) {
                orbs[orbs.length - 1] = 6;
            } else if (orb == OrbType.GLASS) {
                orbs[orbs.length - 1] = 4;
            }
        } else {
            for (int i = 0; i < orbs.length; i += 2) {
                if (orbs[i] == 0) {
                    orbs[i] = (short) orb.ordinal();
                    if (orb == OrbType.DARK) {
                        orbs[i + 1] = 6;
                    } else if (orb == OrbType.GLASS) {
                        orbs[i + 1] = 4;
                    }
                    break;
                }
            }
        }
        if (properties.blizzardCounterIdx >= 0 && orb == OrbType.FROST) {
            getCounterForWrite()[properties.blizzardCounterIdx]++;
        } else if (properties.thunderStrikeCounterIdx >= 0 && orb == OrbType.LIGHTNING) {
            getCounterForWrite()[properties.thunderStrikeCounterIdx]++;
        }
        if (properties.metronomeCounterIdx >= 0) {
            getCounterForWrite()[properties.metronomeCounterIdx]++;
            if (getCounterForRead()[properties.metronomeCounterIdx] == 7) {
                for (Enemy enemy : getEnemiesForWrite().iterateOverAlive()) {
                    playerDoNonAttackDamageToEnemy(enemy, 30, true);
                }
            }
        }
    }

    private void triggerOrbActive(int i) {
        if (orbs[i] == OrbType.FROST.ordinal()) {
            playerGainBlockNotFromCardPlay(5 + focus);
        } else if (orbs[i] == OrbType.LIGHTNING.ordinal()) {
            if (properties.electrodynamicsCounterIdx >= 0 && getCounterForRead()[properties.electrodynamicsCounterIdx] != 0) {
                for (Enemy enemy : getEnemiesForWrite().iterateOverAlive()) {
                    int dmg = getLightningOrbDamage(8, enemy);
                    playerDoNonAttackDamageToEnemy(enemy, dmg, true);
                    if (properties.thunderDamageCounterIdx >= 0) {
                        playerDoNonAttackDamageToEnemy(enemy, getCounterForRead()[properties.thunderDamageCounterIdx], true);
                    }
                }
            } else {
                int idx = GameStateUtils.getRandomEnemyIdx(this, RandomGenCtx.RandomEnemyLightningOrb);
                if (idx >= 0) {
                    var enemy = getEnemiesForWrite().getForWrite(idx);
                    if ((properties.makingRealMove || properties.stateDescOn) && enemiesAlive > 1) {
                        getStateDesc().append(getStateDesc().length() > 0 ? "; " : "").append("Lightning Orb evoke hit ").append(enemy.getName() + " (" + idx + ")");
                    }
                    int dmg = getLightningOrbDamage(8, enemy);
                    playerDoNonAttackDamageToEnemy(enemy, dmg, true);
                    if (properties.thunderDamageCounterIdx >= 0) {
                        playerDoNonAttackDamageToEnemy(enemy, getCounterForRead()[properties.thunderDamageCounterIdx], true);
                    }
                }
            }
        } else if (orbs[i] == OrbType.DARK.ordinal()) {
            Enemy minEnemy = null;
            for (var enemy : getEnemiesForWrite().iterateOverAlive()) {
                if (minEnemy == null || minEnemy.getHealth() > enemy.getHealth()) {
                    minEnemy = enemy;
                }
            }
            if (minEnemy != null) {
                playerDoNonAttackDamageToEnemy(minEnemy, orbs[i + 1], true);
            }
        } else if (orbs[i] == OrbType.PLASMA.ordinal()) {
            gainEnergy(2);
        } else if (orbs[i] == OrbType.GLASS.ordinal()) {
            for (Enemy enemy : getEnemiesForWrite().iterateOverAlive()) {
                playerDoNonAttackDamageToEnemy(enemy, orbs[i + 1], true);
            }
        }
    }

    public void triggerRightmostOrbActive() {
        if (orbs == null) return;
        triggerOrbActive(0);
    }

    public void triggerLightningOrbsAgainstEnemy(int targetIdx) {
        if (orbs == null) return;
        var enemy = getEnemiesForWrite().getForWrite(targetIdx);
        for (int i = 0; i < orbs.length; i += 2) {
            if (orbs[i] == OrbType.LIGHTNING.ordinal()) {
                int dmg = getLightningOrbDamage(8, enemy);
                playerDoNonAttackDamageToEnemy(enemy, dmg, true);
            }
        }
    }

    private void shiftOrbsLeft() {
        System.arraycopy(orbs, 2, orbs, 0, orbs.length - 2);
        orbs[orbs.length - 2] = 0;
        orbs[orbs.length - 1] = 0;
    }

    public void evokeOrb(int times) {
        if (orbs == null) return;
        for (int i = 0; i < times; i++) {
            triggerRightmostOrbActive();
        }
        shiftOrbsLeft();
    }

    public void evokeOrbLeft() {
        if (orbs == null) return;
        for (int i = orbs.length - 2; i >= 0; i -= 2) {
            if (orbs[i] != 0) {
                triggerOrbActive(i);
                orbs[i] = 0;
                orbs[i + 1] = 0;
                return;
            }
        }
    }

    public void removeRightmostOrb() {
        if (orbs == null) return;
        shiftOrbsLeft();
    }

    public void rotateOrbToBack() {
        if (orbs == null || orbs[0] == 0) return;
        short orb1 = orbs[0];
        short orb2 = orbs[1];
        System.arraycopy(orbs, 2, orbs, 0, orbs.length - 2);
        orbs[orbs.length - 2] = 0;
        orbs[orbs.length - 1] = 0;
        for (int i = 0; i < orbs.length; i += 2) {
            if (orbs[i] == 0) {
                orbs[i] = orb1;
                orbs[i + 1] = orb2;
                break;
            }
        }
        if (properties.blizzardCounterIdx >= 0 && orb1 == OrbType.FROST.ordinal()) {
            getCounterForWrite()[properties.blizzardCounterIdx]++;
        } else if (properties.thunderStrikeCounterIdx >= 0 && orb1 == OrbType.LIGHTNING.ordinal()) {
            getCounterForWrite()[properties.thunderStrikeCounterIdx]++;
        }
    }

    private void triggerNonPlasmaOrbPassive(int i) {
        if (orbs[i] == OrbType.FROST.ordinal()) {
            playerGainBlockNotFromCardPlay(2 + focus);
        } else if (orbs[i] == OrbType.LIGHTNING.ordinal()) {
            if (properties.electrodynamicsCounterIdx >= 0 && getCounterForRead()[properties.electrodynamicsCounterIdx] != 0) {
                for (Enemy enemy : getEnemiesForWrite().iterateOverAlive()) {
                    int dmg = getLightningOrbDamage(3, enemy);
                    playerDoNonAttackDamageToEnemy(enemy, dmg, true);
                }
            } else {
                int idx = GameStateUtils.getRandomEnemyIdx(this, RandomGenCtx.RandomEnemyLightningOrb);
                if (idx >= 0) {
                    var enemy = getEnemiesForWrite().getForWrite(idx);
                    if ((properties.makingRealMove || properties.stateDescOn) && enemiesAlive > 1) {
                        getStateDesc().append(getStateDesc().length() > 0 ? "; " : "").append("Lightning Orb passive hit ").append(enemy.getName() + " (" + idx + ")");
                    }
                    int dmg = getLightningOrbDamage(3, enemy);
                    playerDoNonAttackDamageToEnemy(enemy, dmg, true);
                }
            }
        } else if (orbs[i] == OrbType.DARK.ordinal()) {
            orbs[i + 1] += Math.max(0, 6 + focus);
        } else if (orbs[i] == OrbType.GLASS.ordinal()) {
            int dmg = orbs[i + 1] + focus;
            for (Enemy enemy : getEnemiesForWrite().iterateOverAlive()) {
                playerDoNonAttackDamageToEnemy(enemy, dmg, true);
            }
            orbs[i + 1] = (short) Math.max(0, orbs[i + 1] - 1);
        }
    }

    private int getLightningOrbDamage(int baseDamage, Enemy enemy) {
        int damage = baseDamage + focus;
        if (properties.infusedCore != null && properties.infusedCore.isRelicEnabledInScenario(this)) {
            damage++;
        }
        return damage + (enemy.getLockOn() > 0 ? damage / 2 : 0);
    }

    private void triggerOrbsPassiveEndOfTurn() {
        if (orbs == null) return;
        for (int i = 0; i < orbs.length; i += 2) {
            triggerNonPlasmaOrbPassive(i);
            if (properties.goldPlatedCables != null && properties.goldPlatedCables.isRelicEnabledInScenario(this) && i == 0) {
                triggerNonPlasmaOrbPassive(i);
            }
        }
    }

    private void triggerOrbsPassiveStartOfTurn() {
        if (orbs == null) return;
        int triggerLoopCount = properties.loopCounterIdx >= 0 ? getCounterForRead()[properties.loopCounterIdx] : 0;
        for (int i = 0; i < orbs.length; i += 2) {
            if (orbs[i] == OrbType.PLASMA.ordinal()) {
                gainEnergy(1);
                if (properties.goldPlatedCables != null && properties.goldPlatedCables.isRelicEnabledInScenario(this) && i == 0) {
                    gainEnergy(1);
                }
                if (triggerLoopCount > 0 && i == 0) {
                    gainEnergy(triggerLoopCount);
                }
            } else if (triggerLoopCount > 0 && i == 0) {
                for (int j = 0; j < triggerLoopCount; j++) {
                    triggerNonPlasmaOrbPassive(i);
                }
            }
        }
    }

    public void triggerAllOrbsPassive() {
        if (orbs == null) return;
        for (int i = 0; i < orbs.length; i += 2) {
            if (orbs[i] == OrbType.PLASMA.ordinal()) {
                gainEnergy(1);
            } else {
                triggerNonPlasmaOrbPassive(i);
            }
        }
    }

    public void triggerDarkPassive() {
        if (orbs == null) return;
        for (int i = 0; i < orbs.length; i += 2) {
            if (orbs[i] == OrbType.DARK.ordinal()) {
                orbs[i + 1] += Math.max(0, 6 + focus);
            }
        }
    }

    public void gainOrbSlot(int n) {
        if (orbs == null) {
            if (n <= 0) {
                return;
            }
            orbs = new short[Math.min(10, n) * 2];
            return;
        }
        if (n < 0) {
            if (orbs.length / 2 + n == 0) {
                orbs = null;
            } else {
                orbs = Arrays.copyOf(orbs, orbs.length + n * 2);
            }
        } else {
           var newLen = Math.min(20, orbs.length + n * 2);
           if (orbs.length == newLen) {
               return;
           }
            var newOrbs = new short[newLen];
            System.arraycopy(orbs, 0, newOrbs, 0, orbs.length);
            orbs = newOrbs;
        }
    }

    public void gainFocus(int n) {
        focus += n;
    }

    public short getFocus() {
        return focus;
    }

    public void gainMantra(int amount) {
        if (properties.mantraCounterIdx < 0) {
            return;
        }
        if (properties.brillianceCounterIdx >= 0) {
            getCounterForWrite()[properties.brillianceCounterIdx] += amount;
        }
        int currentMantra = getCounterForRead()[properties.mantraCounterIdx];
        int newMantra = (currentMantra + amount) % 10;
        if (currentMantra + amount >= 10) {
            changeStance(Stance.DIVINITY);
        }
        getCounterForWrite()[properties.mantraCounterIdx] = newMantra;
    }

    public Stance getStance() {
        return stance;
    }

    public int getLastCardPlayedType() {
        return lastCardPlayedType;
    }

    public void changeStance(Stance newStance) {
        if (properties.character != CharacterEnum.WATCHER) {
            return;
        }
        // Only trigger handlers and effects if stance actually changes
        if (stance == newStance) {
            return;
        }
        if (stance == Stance.CALM && newStance != Stance.CALM) {
            gainEnergy(2);
            if (properties.violetLotus != null && properties.violetLotus.isRelicEnabledInScenario(this)) {
                gainEnergy(1);
            }
        }
        if (newStance == Stance.DIVINITY && stance != Stance.DIVINITY) {
            gainEnergy(3);
        }
        stance = newStance;
        for (var handler : properties.onStanceChangeHandlers) {
            handler.handle(this);
        }
    }

    public void exitDivinityAtStartOfTurn() {
        if (stance == Stance.DIVINITY) {
            changeStance(Stance.NEUTRAL);
        }
    }

    public boolean isFirstEncounter() {
        return !properties.isHeartGauntlet || !enemies.get(2).isAlive();
    }
}
