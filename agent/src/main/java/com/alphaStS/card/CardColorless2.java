package com.alphaStS.card;

import com.alphaStS.*;
import com.alphaStS.action.BeatDownContinueAction;
import com.alphaStS.action.CatastropheContinueAction;
import com.alphaStS.action.TheDevilAction;
import com.alphaStS.action.TheFoolAction;
import com.alphaStS.enemy.Enemy;
import com.alphaStS.enemy.PredefinedEncounter;
import com.alphaStS.enums.CharacterEnum;
import com.alphaStS.enums.DebuffType;
import com.alphaStS.enums.OrbType;
import com.alphaStS.eventHandler.GameEventCardHandler;
import com.alphaStS.eventHandler.GameEventHandler;
import com.alphaStS.eventHandler.OnDamageHandler;
import com.alphaStS.gameAction.GameActionCtx;
import com.alphaStS.random.RandomGenCtx;
import com.alphaStS.utils.Tuple;
import com.alphaStS.utils.Utils;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

public class CardColorless2 {
    private static void setSelectUpTo3Idxes(GameState state, int[] possibleCardIdxes) {
        if (possibleCardIdxes.length == 1) {
            state.setSelect1OutOf3Idxes(possibleCardIdxes[0], -1, -1);
        } else if (possibleCardIdxes.length == 2) {
            state.setSelect1OutOf3Idxes(possibleCardIdxes[0], possibleCardIdxes[1], -1);
        } else {
            state.setSelect1OutOf3Idxes(possibleCardIdxes);
        }
    }

    private static List<Card> getOtherCharacterAttackCardsTmp0Cost(CharacterEnum character, boolean upgraded) {
        var cards = new ArrayList<Card>();
        for (CharacterEnum value : CharacterEnum.values()) {
            if (value == character || value.isSts2 != character.isSts2) {
                continue;
            }
            for (Card card : CardManager.getCharacterCardsByType(value, Card.ATTACK, false)) {
                Card cardToAdd = upgraded ? CardUpgrade.getUpgrade(card, value) : card;
                if (cardToAdd != null) {
                    cards.add(cardToAdd.getTemporaryCostIfPossible(0));
                }
            }
        }
        return cards;
    }

    private static void returnUsedCardToHand(GameState state, int[] returnTransform) {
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

    // **************************************************************************************************
    // ********************************************* Uncommon *********************************************
    // **************************************************************************************************

    private static abstract class _AutomationT extends Card {
        public _AutomationT(String cardName, int energyCost) {
            super(cardName, Card.POWER, energyCost, Card.UNCOMMON);
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Automation", this, 2, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    input[idx + 1] = state.getCounterForRead()[counterIdx] / 10.0f;
                    return idx + 2;
                }

                @Override public int getInputLenDelta() {
                    return 2;
                }
            });
            state.properties.addOnCardDrawnHandler("Automation", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if (state.getCounterForRead()[counterIdx] == 0) {
                        return;
                    }
                    state.getCounterForWrite()[counterIdx + 1]++;
                    if (state.getCounterForRead()[counterIdx + 1] == 10) {
                        state.gainEnergy(1);
                        state.getCounterForWrite()[counterIdx + 1] = 0;
                    }
                }
            });
        }
    }

    // Automation (Uncommon) - 1 energy, Power
    //   Effect: Every 10 cards you draw, gain energy.
    //   Upgraded Effect (0 energy): Every 10 cards you draw, gain energy.
    public static class Automation extends _AutomationT {
        public Automation() {
            super("Automation", 1);
        }
    }

    public static class AutomationP extends _AutomationT {
        public AutomationP() {
            super("Automation+", 0);
        }
    }

    // No need to implement Believe in You: Multiplayer

    private static abstract class _CatastropheT extends Card {
        private final int numCards;

        public _CatastropheT(String cardName, int numCards) {
            super(cardName, Card.SKILL, 2, Card.UNCOMMON);
            this.numCards = numCards;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] = numCards;
            state.addGameActionToStartOfDeque(new CatastropheContinueAction());
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Catastrophe", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }

                @Override public void onRegister(int counterIdx) {
                    state.properties.catastropheCounterIdx = counterIdx;
                }
            });
        }
    }

    // Catastrophe (Uncommon) - 2 energy, Skill
    //   Effect: Play 2 random cards from your Draw Pile.
    //   Upgraded Effect: Play 3 random cards from your Draw Pile.
    public static class Catastrophe extends _CatastropheT {
        public Catastrophe() {
            super("Catastrophe", 2);
        }
    }

    public static class CatastropheP extends _CatastropheT {
        public CatastropheP() {
            super("Catastrophe+", 3);
        }
    }

    // No need to implement Coordinate: Multiplayer

    // Dark Shackles (Uncommon) - 0 energy, Skill
    //   Effect: Enemy loses 9 Strength this turn. Exhaust.
    //   Upgraded Effect: Enemy loses 15 Strength this turn. Exhaust.
    public static class DarkShackles extends CardColorless.DarkShackles {
    }

    public static class DarkShacklesP extends CardColorless.DarkShacklesP {
    }

    // Discovery (Uncommon) - 1 energy, Skill
    //   Effect: Choose 1 of 3 random cards to add into your Hand. It's free to play this turn. Exhaust.
    //   Upgraded Effect: Choose 1 of 3 random cards to add into your Hand. It's free to play this turn.
    public static class Discovery extends CardColorless.Discovery {
    }

    public static class DiscoveryP extends CardColorless.DiscoveryP {
    }

    // Dramatic Entrance (Uncommon) - 0 energy, Attack
    //   Effect: Innate. Deal 11 damage to ALL enemies. Exhaust.
    //   Upgraded Effect: Innate. Deal 15 damage to ALL enemies. Exhaust.
    public static class DramaticEntrance extends CardColorless._DramaticEntranceT {
        public DramaticEntrance() {
            super("Dramatic Entrance", 11);
        }
    }

    public static class DramaticEntranceP extends CardColorless._DramaticEntranceT {
        public DramaticEntranceP() {
            super("Dramatic Entrance+", 15);
        }
    }

    // Equilibrium (Uncommon) - 2 energy, Skill
    //   Effect: Gain 13 Block. Retain your Hand this turn.
    //   Upgraded Effect: Gain 16 Block. Retain your Hand this turn.
    public static class Equilibrium extends CardDefect.Equilibrium {
    }

    public static class EquilibriumP extends CardDefect.EquilibriumP {
    }

    private static abstract class _FastenT extends Card {
        private final int bonus;

        public _FastenT(String cardName, int bonus) {
            super(cardName, Card.POWER, 1, Card.UNCOMMON);
            this.bonus = bonus;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] = bonus;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Fasten", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 14.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }

                @Override public void onRegister(int counterIdx) {
                    state.properties.fastenCounterIdx = counterIdx;
                }
            });
        }
    }

    // Fasten (Uncommon) - 1 energy, Power
    //   Effect: Gain an additional 4 Block from Defend cards.
    //   Upgraded Effect: Gain an additional 6 Block from Defend cards.
    public static class Fasten extends _FastenT {
        public Fasten() {
            super("Fasten", 4);
        }
    }

    public static class FastenP extends _FastenT {
        public FastenP() {
            super("Fasten+", 6);
        }
    }

    // Finesse (Uncommon) - 0 energy, Skill
    //   Effect: Gain 4 Block. Draw 1 card.
    //   Upgraded Effect: Gain 7 Block. Draw 1 card.
    public static class Finesse extends CardColorless._FinesseT {
        public Finesse() {
            super("Finesse", 4);
        }
    }

    public static class FinesseP extends CardColorless._FinesseT {
        public FinesseP() {
            super("Finesse+", 7);
        }
    }

    private static abstract class _FisticuffsT extends Card {
        public _FisticuffsT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            int dmgDone = state.playerDoDamageToEnemy(enemy, damage, this);
            if (dmgDone > 0) {
                state.playerGainBlock(dmgDone);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Fisticuffs (Uncommon) - 1 energy, Attack
    //   Effect: Deal 7 damage. Gain Block equal to damage dealt.
    //   Upgraded Effect: Deal 9 damage. Gain Block equal to damage dealt.
    public static class Fisticuffs extends _FisticuffsT {
        public Fisticuffs() {
            super("Fisticuffs", 7);
        }
    }

    public static class FisticuffsP extends _FisticuffsT {
        public FisticuffsP() {
            super("Fisticuffs+", 9);
        }
    }

    // Flash of Steel (Uncommon) - 0 energy, Attack
    //   Effect: Deal 5 damage. Draw 1 card.
    //   Upgraded Effect: Deal 8 damage. Draw 1 card.
    public static class FlashOfSteel extends CardColorless._FlashOfSteelT {
        public FlashOfSteel() {
            super("Flash of Steel", 5);
        }
    }

    public static class FlashOfSteelP extends CardColorless._FlashOfSteelT {
        public FlashOfSteelP() {
            super("Flash of Steel+", 8);
        }
    }

    // No need to implement Gang Up: Multiplayer

    // No need to implement Huddle Up: Multiplayer

    // Impatience (Uncommon) - 0 energy, Skill
    //   Effect: If you have no Attacks in your Hand, draw 2 cards.
    //   Upgraded Effect: If you have no Attacks in your Hand, draw 3 cards.
    public static class Impatience extends CardColorless.Impatience {
    }

    public static class ImpatienceP extends CardColorless.ImpatienceP {
    }

    // No need to implement Intercept: Multiplayer

    // Jack of All Trades (Uncommon) - 0 energy, Skill
    //   Effect: Add 1 random Colorless card into your Hand. Exhaust.
    //   Upgraded Effect: Add 2 random Colorless cards into your Hand. Exhaust.
    public static class JackOfAllTrades extends CardColorless.JackOfAllTrades {
    }

    public static class JackOfAllTradesP extends CardColorless.JackOfAllTradesP {
    }

    // No need to implement Lift: Multiplayer

    // Mind Blast (Uncommon) - 1 energy, Attack
    //   Effect: Innate. Deal damage equal to the number of cards in your Draw Pile.
    //   Upgraded Effect (0 energy): Innate. Deal damage equal to the number of cards in your Draw Pile.
    public static class MindBlast extends CardColorless._MindBlastT {
        public MindBlast() {
            super("Mind Blast", 1);
        }
    }

    public static class MindBlastP extends CardColorless._MindBlastT {
        public MindBlastP() {
            super("Mind Blast+", 0);
        }
    }

    private static abstract class _OmnisliceT extends Card {
        public _OmnisliceT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 0, Card.UNCOMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var primary = state.getEnemiesForWrite().getForWrite(idx);
            int dmgDone = state.playerDoDamageToEnemy(primary, damage, this);
            if (dmgDone > 0) {
                for (int i = 0; i < state.getEnemiesForWrite().size(); i++) {
                    if (i == idx) {
                        continue;
                    }
                    var other = state.getEnemiesForWrite().getForWrite(i);
                    if (other.isAlive() && other.getHealth() > 0) {
                        state.playerDoDamageToEnemy(other, dmgDone, this, false, true);
                    }
                }
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Omnislice (Uncommon) - 0 energy, Attack
    //   Effect: Deal 8 damage. Damage ALL other enemies equal to the damage dealt.
    //   Upgraded Effect: Deal 11 damage. Damage ALL other enemies equal to the damage dealt.
    public static class Omnislice extends _OmnisliceT {
        public Omnislice() {
            super("Omnislice", 8);
        }
    }

    public static class OmnisliceP extends _OmnisliceT {
        public OmnisliceP() {
            super("Omnislice+", 11);
        }
    }

    // Panache (Uncommon) - 0 energy, Power
    //   Effect: Every time you play 5 cards in a single turn, deal 10 damage to ALL enemies.
    //   Upgraded Effect: Every time you play 5 cards in a single turn, deal 14 damage to ALL enemies.
    public static class Panache extends CardColorless.Panache {
    }

    public static class PanacheP extends CardColorless.PanacheP {
    }

    // Panic Button (Uncommon) - 0 energy, Skill
    //   Effect: Gain 30 Block. You cannot gain Block from cards for 2 turns. Exhaust.
    //   Upgraded Effect: Gain 40 Block. You cannot gain Block from cards for 2 turns. Exhaust.
    public static class PanicButton extends CardColorless.PanicButton {
    }

    public static class PanicButtonP extends CardColorless.PanicButtonP {
    }

    private static abstract class _PrepTimeT extends Card {
        private final int vigor;

        public _PrepTimeT(String cardName, int vigor) {
            super(cardName, Card.POWER, 1, Card.UNCOMMON);
            this.vigor = vigor;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += vigor;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("PrepTime", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 10.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            var vigorRegistrant = new GameProperties.LocalCounterRegistrant();
            state.properties.registerVigorCounter(vigorRegistrant);
            state.properties.addStartOfTurnHandler("PrepTime", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.getCounterForRead()[counterIdx] > 0) {
                        state.getCounterForWrite()[state.properties.vigorCounterIdx] += state.getCounterForRead()[counterIdx];
                    }
                }
            });
        }
    }

    // Prep Time (Uncommon) - 1 energy, Power
    //   Effect: At the start of your turn, gain 4 Vigor.
    //   Upgraded Effect: At the start of your turn, gain 6 Vigor.
    public static class PrepTime extends _PrepTimeT {
        public PrepTime() {
            super("Prep Time", 4);
        }
    }

    public static class PrepTimeP extends _PrepTimeT {
        public PrepTimeP() {
            super("Prep Time+", 6);
        }
    }

    private static abstract class _ProductionT extends Card {
        private final int energy;

        public _ProductionT(String cardName, int energy) {
            super(cardName, Card.SKILL, 0, Card.UNCOMMON);
            this.energy = energy;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.gainEnergy(energy);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Production (Uncommon) - 0 energy, Skill
    //   Effect: Gain 2 energy. Exhaust.
    //   Upgraded Effect: Gain 3 energy. Exhaust.
    public static class Production extends _ProductionT {
        public Production() {
            super("Production", 2);
        }
    }

    public static class ProductionP extends _ProductionT {
        public ProductionP() {
            super("Production+", 3);
        }
    }

    private static abstract class _ProlongT extends Card {
        public _ProlongT(String cardName, boolean exhaust) {
            super(cardName, Card.SKILL, 0, Card.UNCOMMON);
            exhaustWhenPlayed = exhaust;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] = state.getPlayerForRead().getBlock();
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerBlockNextTurnCounter(this);
        }
    }

    // Prolong (Uncommon) - 0 energy, Skill
    //   Effect: Next turn, gain Block equal to your current Block. Exhaust.
    //   Upgraded Effect: Next turn, gain Block equal to your current Block.
    public static class Prolong extends _ProlongT {
        public Prolong() {
            super("Prolong", true);
        }
    }

    public static class ProlongP extends _ProlongT {
        public ProlongP() {
            super("Prolong+", false);
        }
    }

    private static abstract class _ProwessT extends Card {
        private final int n;

        public _ProwessT(String cardName, int n) {
            super(cardName, Card.POWER, 1, Card.UNCOMMON);
            this.n = n;
            entityProperty.changePlayerStrength = true;
            entityProperty.changePlayerDexterity = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainStrength(n);
            state.getPlayerForWrite().gainDexterity(n);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Prowess (Uncommon) - 1 energy, Power
    //   Effect: Gain 1 Strength. Gain 1 Dexterity.
    //   Upgraded Effect: Gain 2 Strength. Gain 2 Dexterity.
    public static class Prowess extends _ProwessT {
        public Prowess() {
            super("Prowess", 1);
        }
    }

    public static class ProwessP extends _ProwessT {
        public ProwessP() {
            super("Prowess+", 2);
        }
    }

    // Purity (Uncommon) - 0 energy, Skill
    //   Effect: Retain. Exhaust up to 3 cards in your Hand. Exhaust.
    //   Upgraded Effect: Retain. Exhaust up to 5 cards in your Hand. Exhaust.
    public static class Purity extends CardColorless.Purity {
        public Purity() {
            retain = true;
        }
    }

    public static class PurityP extends CardColorless.PurityP {
        public PurityP() {
            retain = true;
        }
    }

    private static abstract class _RestlessnessT extends Card {
        private final int amount;

        public _RestlessnessT(String cardName, int amount) {
            super(cardName, Card.SKILL, 0, Card.UNCOMMON);
            this.amount = amount;
            this.retain = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.handArrLen == 0) {
                state.draw(amount);
                state.gainEnergy(amount);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Restlessness (Uncommon) - 0 energy, Skill
    //   Effect: Retain. If your Hand is empty, draw 2 cards and gain 2 energy.
    //   Upgraded Effect: Retain. If your Hand is empty, draw 3 cards and gain 3 energy.
    public static class Restlessness extends _RestlessnessT {
        public Restlessness() {
            super("Restlessness", 2);
        }
    }

    public static class RestlessnessP extends _RestlessnessT {
        public RestlessnessP() {
            super("Restlessness+", 3);
        }
    }

    private static abstract class _SalvoT extends Card {
        public _SalvoT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerRetainHandCounter(this);
        }
    }

    // Salvo (Uncommon) - 1 energy, Attack
    //   Effect: Deal 10 damage. Retain your Hand this turn.
    //   Upgraded Effect: Deal 14 damage. Retain your Hand this turn.
    public static class Salvo extends _SalvoT {
        public Salvo() {
            super("Salvo", 10);
        }
    }

    public static class SalvoP extends _SalvoT {
        public SalvoP() {
            super("Salvo+", 14);
        }
    }

    // Seeker Strike (Uncommon) - 1 energy, Attack
    //   Effect: Deal 9 damage. Choose 1 of 3 cards in your Draw Pile to add into your Hand.
    //   Upgraded Effect: Deal 12 damage. Choose 1 of 3 cards in your Draw Pile to add into your Hand.
    private static abstract class _SeekerStrikeT extends Card {
        public _SeekerStrikeT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
            this.entityProperty.selectEnemy = true;
            this.select1OutOf3CardExtraEffect = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.actionCtx == GameActionCtx.SELECT_CARD_1_OUT_OF_3) {
                state.removeCardFromDeck(idx, false);
                state.addCardToHand(idx);
                return GameActionCtx.PLAY_CARD;
            }
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            if (state.deckArrLen == 0) {
                return GameActionCtx.PLAY_CARD;
            }
            int[] possibleCardIdxes = new int[state.deckArrLen];
            boolean[] seen = new boolean[state.properties.cardDict.length];
            int len = 0;
            // TODO: Investigate whether Seeker Strike samples draw-pile copies or unique card types.
            for (int i = 0; i < state.deckArrLen; i++) {
                int cardIdx = state.getDeckArrForRead()[i];
                if (!seen[cardIdx]) {
                    seen[cardIdx] = true;
                    possibleCardIdxes[len++] = cardIdx;
                }
            }
            setSelectUpTo3Idxes(state, Arrays.copyOf(possibleCardIdxes, len));
            return GameActionCtx.SELECT_CARD_1_OUT_OF_3;
        }

        @Override public List<Card> getPossibleSelect1OutOf3Cards(GameProperties gameProperties) {
            return List.of(gameProperties.cardDict);
        }
    }

    public static class SeekerStrike extends _SeekerStrikeT {
        public SeekerStrike() {
            super("Seeker Strike", 9);
        }
    }

    public static class SeekerStrikeP extends _SeekerStrikeT {
        public SeekerStrikeP() {
            super("Seeker Strike+", 12);
        }
    }

    // Shockwave (Uncommon) - 2 energy, Skill
    //   Effect: Apply 3 Weak and Vulnerable to ALL enemies. Exhaust.
    //   Upgraded Effect: Apply 5 Weak and Vulnerable to ALL enemies. Exhaust.
    public static class Shockwave extends CardIronclad.Shockwave {
    }

    public static class ShockwaveP extends CardIronclad.ShockwaveP {
    }

    // Stratagem (Uncommon) - 1 energy, Power
    //   Effect: Whenever you shuffle your Draw Pile, choose a card from it to put into your Hand.
    //   Upgraded Effect (0 energy): Whenever you shuffle your Draw Pile, choose a card from it to put into your Hand.
    private static abstract class _StratagemT extends Card {
        public _StratagemT(String cardName, int energyCost) {
            super(cardName, Card.POWER, energyCost, Card.UNCOMMON);
            // entityProperty.selectFromDeck = true;
            // selectFromDeckLater = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            // TODO: this seem very hard to implement...
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            // state.properties.registerCounter("Stratagem", this, new GameProperties.NetworkInputHandler() {
            //     @Override public int addToInput(GameState state, float[] input, int idx) {
            //         input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
            //         return idx + 1;
            //     }

            //     @Override public int getInputLenDelta() {
            //         return 1;
            //     }

            //     @Override public void onRegister(int counterIdx) {
            //         state.properties.stratagemCounterIdx = counterIdx;
            //     }
            // });
        }
    }

    public static class Stratagem extends _StratagemT {
        public Stratagem() {
            super("Stratagem", 1);
        }
    }

    public static class StratagemP extends _StratagemT {
        public StratagemP() {
            super("Stratagem+", 0);
        }
    }

    // No need to implement Tag Team: Multiplayer

    // No need to implement The Ball: Multiplayer

    // The Bomb (Uncommon) - 2 energy, Skill
    //   Effect: At the end of 3 turns, deal 40 damage to ALL enemies.
    //   Upgraded Effect: At the end of 3 turns, deal 50 damage to ALL enemies.
    public static class TheBomb extends CardColorless.TheBomb {
    }

    public static class TheBombP extends CardColorless.TheBombP {
    }

    // Thinking Ahead (Uncommon) - 0 energy, Skill
    //   Effect: Draw 2 cards. Put 1 card from your Hand on top of your Draw Pile. Exhaust.
    //   Upgraded Effect: Draw 2 cards. Put 1 card from your Hand on top of your Draw Pile.
    public static class ThinkingAhead extends CardColorless.ThinkingAhead {
    }

    public static class ThinkingAheadP extends CardColorless.ThinkingAheadP {
    }

    // Thrumming Hatchet (Uncommon) - 1 energy, Attack
    //   Effect: Deal 11 damage. At the start of your next turn, return this to your Hand.
    //   Upgraded Effect: Deal 14 damage. At the start of your next turn, return this to your Hand.
    private static abstract class _ThrummingHatchetT extends Card {
        public _ThrummingHatchetT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        protected abstract Card createUsed();

        protected abstract Card createBase();

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(createUsed());
        }

        @Override public int onPlayTransformCardIdx(GameState state, int cardIdx) {
            return state.properties.findCardIndex(state.properties.cardDict[cardIdx].wrapAfterPlay(createUsed()));
        }

        @Override public void gamePropertiesSetup(GameState state) {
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
                    returnUsedCardToHand(state, returnTransform);
                }
            });
        }
    }

    public static class ThrummingHatchet extends _ThrummingHatchetT {
        public ThrummingHatchet() {
            super("Thrumming Hatchet", 11);
        }

        @Override protected Card createUsed() {
            return new ThrummingHatchetUsed();
        }

        @Override protected Card createBase() {
            return new ThrummingHatchet();
        }
    }

    public static class ThrummingHatchetP extends _ThrummingHatchetT {
        public ThrummingHatchetP() {
            super("Thrumming Hatchet+", 14);
        }

        @Override protected Card createUsed() {
            return new ThrummingHatchetUsedP();
        }

        @Override protected Card createBase() {
            return new ThrummingHatchetP();
        }
    }

    public static class ThrummingHatchetUsed extends Card {
        public ThrummingHatchetUsed() {
            super("Thrumming Hatchet (Used)", Card.ATTACK, 1, Card.UNCOMMON);
            damage = 11;
        }
    }

    public static class ThrummingHatchetUsedP extends Card {
        public ThrummingHatchetUsedP() {
            super("Thrumming Hatchet+ (Used)", Card.ATTACK, 1, Card.UNCOMMON);
            damage = 14;
        }
    }

    private static abstract class _UltimateDefendT extends Card {
        private final int block;

        public _UltimateDefendT(String cardName, int block) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            this.block = block;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Ultimate Defend (Uncommon) - 1 energy, Skill
    //   Effect: Gain 11 Block.
    //   Upgraded Effect: Gain 15 Block.
    public static class UltimateDefend extends _UltimateDefendT {
        public UltimateDefend() {
            super("Ultimate Defend", 11);
        }
    }

    public static class UltimateDefendP extends _UltimateDefendT {
        public UltimateDefendP() {
            super("Ultimate Defend+", 15);
        }
    }

    private static abstract class _UltimateStrikeT extends Card {
        public _UltimateStrikeT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Ultimate Strike (Uncommon) - 1 energy, Attack
    //   Effect: Deal 14 damage.
    //   Upgraded Effect: Deal 20 damage.
    public static class UltimateStrike extends _UltimateStrikeT {
        public UltimateStrike() {
            super("Ultimate Strike", 14);
        }
    }

    public static class UltimateStrikeP extends _UltimateStrikeT {
        public UltimateStrikeP() {
            super("Ultimate Strike+", 20);
        }
    }

    private static abstract class _VolleyT extends Card {
        public _VolleyT(String cardName, int damage) {
            super(cardName, Card.ATTACK, -1, Card.UNCOMMON);
            this.damage = damage;
            isXCost = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (int i = 0; i < energyUsed; i++) {
                int enemyIdx = GameStateUtils.getRandomEnemyIdx(state, RandomGenCtx.RandomEnemyGeneral);
                if (enemyIdx < 0) {
                    break;
                }
                state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(enemyIdx), damage, this);
            }
            return GameActionCtx.PLAY_CARD;
        }

        public int energyCost(GameState state) {
            return state.energy;
        }
    }

    // Volley (Uncommon) - X energy, Attack
    //   Effect: Deal 10 damage to a random enemy X times.
    //   Upgraded Effect: Deal 14 damage to a random enemy X times.
    public static class Volley extends _VolleyT {
        public Volley() {
            super("Volley", 10);
        }
    }

    public static class VolleyP extends _VolleyT {
        public VolleyP() {
            super("Volley+", 14);
        }
    }

    // **************************************************************************************************
    // *********************************************  Rare  *********************************************
    // **************************************************************************************************

    // Alchemize (Rare) - 1 energy, Skill
    //   Effect: Procure a random potion. Exhaust.
    //   Upgraded Effect (0 energy): Procure a random potion. Exhaust.
    public static class Alchemize extends CardSilent._AlchemizeT {
        public Alchemize(int basePenaltyRatio, int possibleGeneratedPotions, int healthReward) {
            super("Alchemize", 1, basePenaltyRatio, possibleGeneratedPotions, healthReward);
        }

        @Override public Card getUpgrade() {
            return new AlchemizeP(basePenaltyRatio, possibleGeneratedPotions, healthReward);
        }
    }

    public static class AlchemizeP extends CardSilent._AlchemizeT {
        public AlchemizeP(int basePenaltyRatio, int possibleGeneratedPotions, int healthReward) {
            super("Alchemize+", 0, basePenaltyRatio, possibleGeneratedPotions, healthReward);
        }

        @Override public Card getDowngrade() {
            return new Alchemize(basePenaltyRatio, possibleGeneratedPotions, healthReward);
        }
    }

    private static abstract class _AnointedT extends Card {
        public _AnointedT(String cardName, boolean retain) {
            super(cardName, Card.SKILL, 1, Card.RARE);
            exhaustWhenPlayed = true;
            this.retain = retain;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            short[] rareIdxes = new short[state.deckArrLen];
            int len = 0;
            for (int i = 0; i < state.deckArrLen; i++) {
                if (state.properties.cardDict[state.deckArr[i]].rarity == Card.RARE) {
                    rareIdxes[len++] = state.deckArr[i];
                }
            }
            if (len > 1) {
                state.setIsStochastic();
                Utils.shuffle(state, rareIdxes, len, state.getSearchRandomGen());
            }
            for (int i = len - 1; i >= 0; i--) {
                state.removeCardFromDeck(rareIdxes[i], false);
                state.addCardToHand(rareIdxes[i]);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Anointed (Rare) - 1 energy, Skill
    //   Effect: Put every Rare card from your Draw Pile into your Hand. Exhaust.
    //   Upgraded Effect: Retain. Put every Rare card from your Draw Pile into your Hand. Exhaust.
    public static class Anointed extends _AnointedT {
        public Anointed() {
            super("Anointed", false);
        }
    }

    public static class AnointedP extends _AnointedT {
        public AnointedP() {
            super("Anointed+", true);
        }
    }

    // No need to implement Beacon of Hope: Multiplayer

    private static abstract class _BeatDownT extends Card {
        private final int numAttacks;

        public _BeatDownT(String cardName, int numAttacks) {
            super(cardName, Card.SKILL, 3, Card.RARE);
            this.numAttacks = numAttacks;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] = numAttacks;
            state.addGameActionToStartOfDeque(new BeatDownContinueAction());
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("BeatDown", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 4.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }

                @Override public void onRegister(int counterIdx) {
                    state.properties.beatDownCounterIdx = counterIdx;
                }
            });
        }
    }

    // Beat Down (Rare) - 3 energy, Skill
    //   Effect: Play 3 random Attacks from your Discard Pile.
    //   Upgraded Effect: Play 4 random Attacks from your Discard Pile.
    public static class BeatDown extends _BeatDownT {
        public BeatDown() {
            super("Beat Down", 3);
        }
    }

    public static class BeatDownP extends _BeatDownT {
        public BeatDownP() {
            super("Beat Down+", 4);
        }
    }

    // Bolas (Rare) - 0 energy, Attack
    //   Effect: Deal 3 damage. At the start of your next turn, return this to your Hand.
    //   Upgraded Effect: Deal 4 damage. At the start of your next turn, return this to your Hand.
    private static abstract class _BolasT extends Card {
        public _BolasT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 0, Card.RARE);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        protected abstract Card createUsed();

        protected abstract Card createBase();

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(createUsed());
        }

        @Override public int onPlayTransformCardIdx(GameState state, int cardIdx) {
            return state.properties.findCardIndex(state.properties.cardDict[cardIdx].wrapAfterPlay(createUsed()));
        }

        @Override public void gamePropertiesSetup(GameState state) {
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
                    returnUsedCardToHand(state, returnTransform);
                }
            });
        }
    }

    public static class Bolas extends _BolasT {
        public Bolas() {
            super("Bolas", 3);
        }

        @Override protected Card createUsed() {
            return new BolasUsed();
        }

        @Override protected Card createBase() {
            return new Bolas();
        }
    }

    public static class BolasP extends _BolasT {
        public BolasP() {
            super("Bolas+", 4);
        }

        @Override protected Card createUsed() {
            return new BolasUsedP();
        }

        @Override protected Card createBase() {
            return new BolasP();
        }
    }

    public static class BolasUsed extends Card {
        public BolasUsed() {
            super("Bolas (Used)", Card.ATTACK, 0, Card.RARE);
            damage = 3;
        }
    }

    public static class BolasUsedP extends Card {
        public BolasUsedP() {
            super("Bolas+ (Used)", Card.ATTACK, 0, Card.RARE);
            damage = 4;
        }
    }

    // Calamity (Rare) - 3 energy, Power
    //   Effect: Whenever you play an Attack, add a random Attack into your Hand.
    //   Upgraded Effect (2 energy): Whenever you play an Attack, add a random Attack into your Hand.
    private static abstract class _CalamityT extends Card {
        public _CalamityT(String cardName, int energyCost) {
            super(cardName, Card.POWER, energyCost, Card.RARE);
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if ((state.properties.generateCardOptions & GameProperties.GENERATE_CARD_CALAMITY) != 0) {
                state.getCounterForWrite()[counterIdx]++;
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            if ((properties.generateCardOptions & GameProperties.GENERATE_CARD_CALAMITY) == 0) {
                return List.of();
            }
            return CardManager.getCharacterCardsByType(properties.character, Card.ATTACK, false);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Calamity", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardPlayedHandler("Calamity", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    if ((state.properties.generateCardOptions & GameProperties.GENERATE_CARD_CALAMITY) == 0) {
                        return;
                    }
                    if (state.getCounterForRead()[counterIdx] > 0 && state.properties.cardDict[cardIdx].cardType == Card.ATTACK) {
                        state.setIsStochastic();
                        for (int i = 0; i < state.getCounterForRead()[counterIdx]; i++) {
                            int randomIdx = state.getSearchRandomGen().nextInt(generatedCardIdxes.length, RandomGenCtx.RandomCardGen, new Tuple<>(state, generatedCardIdxes));
                            state.addCardToHand(state.createCard(generatedCardIdxes[randomIdx]));
                        }
                    }
                }
            });
        }
    }

    public static class Calamity extends _CalamityT {
        public Calamity() {
            super("Calamity", 3);
        }
    }

    public static class CalamityP extends _CalamityT {
        public CalamityP() {
            super("Calamity+", 2);
        }
    }

    public static abstract class _EntropyT extends Card {
        public _EntropyT(String cardName, boolean innate) {
            super(cardName, Card.POWER, 1, Card.RARE);
            this.innate = innate;
            entityProperty.selectFromHand = true;
            selectFromHandLater = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if ((state.properties.generateCardOptions & GameProperties.GENERATE_CARD_ENTROPY) == 0) {
                return GameActionCtx.PLAY_CARD;
            }
            if (state.actionCtx == GameActionCtx.PLAY_CARD) {
                state.getCounterForWrite()[counterIdx]++;
                return GameActionCtx.PLAY_CARD;
            }
            var hand = state.getHandArrForRead();
            for (int i = 0; i < state.getNumCardsInHand(); i++) {
                if (hand[i] == idx) {
                    state.setIsStochastic();
                    int randomIdx = state.getSearchRandomGen().nextInt(generatedCardIdxes.length, RandomGenCtx.RandomCardGen, new Tuple<>(state, generatedCardIdxes));
                    state.transformCard(state.getHandArrForWrite(), i, state.createCard(generatedCardIdxes[randomIdx]));
                    break;
                }
            }
            state.getCounterForWrite()[counterIdx] -= 1 << 16;
            return state.getCounterForRead()[counterIdx] < (1 << 16) ? GameActionCtx.PLAY_CARD : GameActionCtx.SELECT_CARD_HAND;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            if ((properties.generateCardOptions & GameProperties.GENERATE_CARD_ENTROPY) == 0) {
                return List.of();
            }
            return CardManager.getCharacterCards(properties.character, false);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Entropy", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] & 0xffff;
                    input[idx + 1] = state.getCounterForRead()[counterIdx] >> 16;
                    return idx + 2;
                }

                @Override public int getInputLenDelta() {
                    return 2;
                }

                @Override public void onRegister(int counterIdx) {
                    state.properties.entropyCounterIdx = counterIdx;
                }
            });
        }
    }

    // Entropy (Rare) - 1 energy, Power
    //   Effect: At the start of your turn, Transform 1 card in your Hand.
    //   Upgraded Effect: Innate. At the start of your turn, Transform 1 card in your Hand.
    public static class Entropy extends _EntropyT {
        public Entropy() {
            super("Entropy", false);
        }
    }

    public static class EntropyP extends _EntropyT {
        public EntropyP() {
            super("Entropy+", true);
        }
    }

    private static abstract class _EternalArmorT extends Card {
        private final int amount;

        public _EternalArmorT(String cardName, int amount) {
            super(cardName, Card.POWER, 3, Card.RARE);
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

    // Eternal Armor (Rare) - 3 energy, Power
    //   Effect: Gain 9 Plating.
    //   Upgraded Effect: Gain 12 Plating.
    public static class EternalArmor extends _EternalArmorT {
        public EternalArmor() {
            super("Eternal Armor", 9);
        }
    }

    public static class EternalArmorP extends _EternalArmorT {
        public EternalArmorP() {
            super("Eternal Armor+", 12);
        }
    }

    private static abstract class _GoldAxeT extends Card {
        public _GoldAxeT(String cardName, boolean retain) {
            super(cardName, Card.ATTACK, 1, Card.RARE);
            this.retain = retain;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), getBaseAttackDamage(state), this);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public int getBaseAttackDamage(GameState state) {
            return state.getCounterForRead()[counterIdx];
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("CardsPlayedCombat", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 50.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnCardPlayedHandler("GoldAxe", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    state.getCounterForWrite()[counterIdx]++;
                }
            });
        }
    }

    // Gold Axe (Rare) - 1 energy, Attack
    //   Effect: Deal damage equal to the number of cards played this combat.
    //   Upgraded Effect: Retain. Deal damage equal to the number of cards played this combat.
    public static class GoldAxe extends _GoldAxeT {
        public GoldAxe() {
            super("Gold Axe", false);
        }
    }

    public static class GoldAxeP extends _GoldAxeT {
        public GoldAxeP() {
            super("Gold Axe+", true);
        }
    }

    // Hand of Greed (Rare) - 2 energy, Attack
    //   Effect: Deal 20 damage. If Fatal, gain 20 Gold.
    //   Upgraded Effect: Deal 25 damage. If Fatal, gain 25 Gold.
    public static class HandOfGreed extends CardColorless.HandOfGreed {}

    public static class HandOfGreedP extends CardColorless.HandOfGreedP {}

    private static abstract class _HiddenGemT extends Card {
        private final int replay;
        private int[] replayTransformIdxes;

        public _HiddenGemT(String cardName, int replay) {
            super(cardName, Card.SKILL, 1, Card.RARE);
            this.replay = replay;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int count = 0;
            var deckArr = state.getDeckArrForRead();
            for (int i = 0; i < state.deckArrLen; i++) {
                if (replayTransformIdxes[deckArr[i]] >= 0) {
                    count++;
                }
            }
            if (count == 0) {
                return GameActionCtx.PLAY_CARD;
            }
            int selected = 0;
            if (count > 1) {
                state.setIsStochastic();
                selected = state.getSearchRandomGen().nextInt(count, RandomGenCtx.RandomCardGen, new Tuple<>(state, replayTransformIdxes));
            }
            for (int i = 0; i < state.deckArrLen; i++) {
                int transformIdx = replayTransformIdxes[deckArr[i]];
                if (transformIdx >= 0 && selected-- == 0) {
                    state.transformCard(state.getDeckArrForWrite(), i, transformIdx);
                    break;
                }
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return cards.stream()
                    .filter(card -> !hasReplay(card))
                    .map(card -> card.enchantReplay(replay))
                    .filter(Objects::nonNull)
                    .toList();
        }

        @Override public void gamePropertiesSetup(GameState state) {
            replayTransformIdxes = new int[state.properties.cardDict.length];
            Arrays.fill(replayTransformIdxes, -1);
            for (int i = 0; i < state.properties.cardDict.length; i++) {
                var card = state.properties.cardDict[i];
                if (!hasReplay(card)) {
                    replayTransformIdxes[i] = state.properties.findCardIndex(card.enchantReplay(replay));
                }
            }
        }

        private boolean hasReplay(Card card) {
            return card instanceof CardWrapper cw && cw.mod.replay > 0;
        }
    }

    // Hidden Gem (Rare) - 1 energy, Skill
    //   Effect: A random card in your Draw Pile without Replay gains Replay 2.
    //   Upgraded Effect: A random card in your Draw Pile without Replay gains Replay 3.
    public static class HiddenGem extends _HiddenGemT {
        public HiddenGem() {
            super("Hidden Gem", 2);
        }
    }

    public static class HiddenGemP extends _HiddenGemT {
        public HiddenGemP() {
            super("Hidden Gem+", 3);
        }
    }

    // Jackpot (Rare) - 3 energy, Attack
    //   Effect: Deal 25 damage. Add 3 random 0 energy cards into your Hand.
    //   Upgraded Effect: Deal 30 damage. Add 3 random Upgraded 0 energy cards into your Hand.
    private static abstract class _JackpotT extends Card {
        private final boolean upgraded;

        public _JackpotT(String cardName, int damage, boolean upgraded) {
            super(cardName, Card.ATTACK, 3, Card.RARE);
            this.damage = damage;
            this.upgraded = upgraded;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            if ((state.properties.generateCardOptions & GameProperties.GENERATE_CARD_JACKPOT) == 0) {
                return GameActionCtx.PLAY_CARD;
            }
            state.setIsStochastic();
            for (int i = 0; i < 3; i++) {
                int randomIdx = state.getSearchRandomGen().nextInt(generatedCardIdxes.length, RandomGenCtx.RandomCardGen, new Tuple<>(state, generatedCardIdxes));
                state.addCardToHand(state.createCard(generatedCardIdxes[randomIdx]));
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            if ((properties.generateCardOptions & GameProperties.GENERATE_CARD_JACKPOT) == 0) {
                return List.of();
            }
            var zeroCostCards = CardManager.getCharacter0CostCardsByCharacter(properties.character);
            return upgraded ? zeroCostCards.stream().map(Card::getUpgrade).filter(Objects::nonNull).toList() : zeroCostCards;
        }
    }

    public static class Jackpot extends _JackpotT {
        public Jackpot() {
            super("Jackpot", 25, false);
        }
    }

    public static class JackpotP extends _JackpotT {
        public JackpotP() {
            super("Jackpot+", 30, true);
        }
    }

    // No need to implement Knockdown: Multiplayer

    // Master of Strategy (Rare) - 0 energy, Skill
    //   Effect: Draw 3 cards. Exhaust.
    //   Upgraded Effect: Draw 4 cards. Exhaust.
    public static class MasterOfStrategy extends CardColorless.MasterOfStrategy {
    }

    public static class MasterOfStrategyP extends CardColorless.MasterOfStrategyP {
    }

    // Mayhem (Rare) - 2 energy, Power
    //   Effect: At the start of your turn, play the top card of your Draw Pile.
    //   Upgraded Effect (1 energy): At the start of your turn, play the top card of your Draw Pile.
    public static class Mayhem extends CardColorless.Mayhem {
    }

    public static class MayhemP extends CardColorless.MayhemP {
    }

    // No need to implement Mimic: Multiplayer

    private static abstract class _NostalgiaT extends Card {
        public _NostalgiaT(String cardName, int energyCost) {
            super(cardName, Card.POWER, energyCost, Card.RARE);
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Nostalgia", this, 2, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    input[idx + 1] = state.getCounterForRead()[counterIdx + 1] / 3.0f;
                    return idx + 2;
                }

                @Override public int getInputLenDelta() {
                    return 2;
                }

                @Override public void onRegister(int counterIdx) {
                    state.properties.nostalgiaCounterIdx = counterIdx + 1;
                }
            });
            state.properties.addStartOfTurnHandler("Nostalgia", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    state.getCounterForWrite()[counterIdx + 1] = state.getCounterForRead()[counterIdx];
                }
            });
        }
    }

    // My Shinies (Rare) - 1 energy, Attack
    //   Effect: Deal 1 damage for every 20 Gold you have.
    //   Upgraded Effect: Deal 1 damage for every 10 Gold you have.
    // TODO CHANGED: My Shinies (Rare) - 1 energy, Attack
    //   Effect: Deal 2 damage. Hits an additional time for every 25 Gold you have.
    //   Upgraded Effect: Deal 3 damage. Hits an additional time for every 25 Gold you have.
    private static abstract class _MyShiniesT extends Card {
        private final int goldPerDamage;

        public _MyShiniesT(String cardName, int goldPerDamage) {
            super(cardName, Card.ATTACK, 1, Card.RARE);
            this.goldPerDamage = goldPerDamage;
            entityProperty.selectEnemy = true;
            entityProperty.needToKeepTrackOfGold = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int gold = state.getCounterForRead()[state.properties.currentGoldCounterIdx];
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), gold / goldPerDamage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class MyShinies extends _MyShiniesT {
        public MyShinies() {
            super("My Shinies", 20);
        }
    }

    public static class MyShiniesP extends _MyShiniesT {
        public MyShiniesP() {
            super("My Shinies+", 10);
        }
    }

    // Nostalgia (Rare) - 1 energy, Power
    //   Effect: The first Attack or Skill you play each turn is placed on top of your Draw Pile.
    //   Upgraded Effect (0 energy): The first Attack or Skill you play each turn is placed on top of your Draw Pile.
    public static class Nostalgia extends _NostalgiaT {
        public Nostalgia() {
            super("Nostalgia", 1);
        }
    }

    public static class NostalgiaP extends _NostalgiaT {
        public NostalgiaP() {
            super("Nostalgia+", 0);
        }
    }

    // No need to implement Rally: Multiplayer

    // Rend (Rare) - 1 energy, Attack
    //   Effect: Deal 10 damage. Deals 5 additional damage for each unique debuff on the enemy.
    //   Upgraded Effect: Deal 12 damage. Deals 8 additional damage for each unique debuff on the enemy.
    private static abstract class _RendT extends Card {
        private final int damagePerDebuff;

        public _RendT(String cardName, int damage, int damagePerDebuff) {
            super(cardName, Card.ATTACK, 1, Card.RARE);
            this.damage = damage;
            this.damagePerDebuff = damagePerDebuff;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage + damagePerDebuff * enemy.getDebuffsCount(), this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class Rend extends _RendT {
        public Rend() {
            super("Rend", 10, 5);
        }
    }

    public static class RendP extends _RendT {
        public RendP() {
            super("Rend+", 12, 8);
        }
    }

    private static abstract class _RollingBoulderT extends Card {
        private final int initialDamage;

        public _RollingBoulderT(String cardName, int initialDamage) {
            super(cardName, Card.POWER, 3, Card.RARE);
            this.initialDamage = initialDamage;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] = initialDamage;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("RollingBoulder", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 100.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addStartOfTurnHandler("RollingBoulder", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    int dmg = state.getCounterForRead()[counterIdx];
                    if (dmg > 0) {
                        for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                            state.playerDoNonAttackDamageToEnemy(enemy, dmg, true);
                        }
                        state.getCounterForWrite()[counterIdx] += 5;
                    }
                }
            });
        }
    }

    // Rolling Boulder (Rare) - 3 energy, Power
    //   Effect: At the start of your turn, deal 5 damage to ALL enemies and increase this damage by 5.
    //   Upgraded Effect: At the start of your turn, deal 10 damage to ALL enemies and increase this damage by 5.
    public static class RollingBoulder extends _RollingBoulderT {
        public RollingBoulder() {
            super("Rolling Boulder", 5);
        }
    }

    public static class RollingBoulderP extends _RollingBoulderT {
        public RollingBoulderP() {
            super("Rolling Boulder+", 10);
        }
    }

    // Scrawl (Rare) - 1 energy, Skill
    //   Effect: Draw cards until your Hand is full. Exhaust.
    //   Upgraded Effect: Retain. Draw cards until your Hand is full. Exhaust.
    public static class Scrawl extends CardWatcher._ScrawlT {
        public Scrawl() {
            super("Scrawl", 1);
        }
    }

    public static class ScrawlP extends CardWatcher._ScrawlT {
        public ScrawlP() {
            super("Scrawl+", 0);
            retain = true;
        }
    }

    // Secret Technique (Rare) - 0 energy, Skill
    //   Effect: Put a Skill from your Draw Pile into your Hand. Exhaust.
    //   Upgraded Effect: Put a Skill from your Draw Pile into your Hand.
    public static class SecretTechnique extends CardColorless.SecretTechnique {
    }

    public static class SecretTechniqueP extends CardColorless.SecretTechniqueP {
    }

    // Secret Weapon (Rare) - 0 energy, Skill
    //   Effect: Put an Attack from your Draw Pile into your Hand. Exhaust.
    //   Upgraded Effect: Put an Attack from your Draw Pile into your Hand.
    public static class SecretWeapon extends CardColorless.SecretWeapon {
    }

    public static class SecretWeaponP extends CardColorless.SecretWeaponP {
    }

    private static abstract class _TheGambitT extends Card {
        private final int block;

        public _TheGambitT(String cardName, int block) {
            super(cardName, Card.SKILL, 0, Card.RARE);
            this.block = block;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.getCounterForWrite()[counterIdx] = 1;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("TheGambit", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx];
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addOnDamageHandler("TheGambit", new OnDamageHandler() {
                @Override public void handle(GameState state, Object source, boolean isAttack, int damageDealt) {
                    if (isAttack && damageDealt > 0 && state.getCounterForRead()[counterIdx] > 0) {
                        state.getPlayerForWrite().setHealth(0);
                    }
                }
            });
        }
    }

    // Splash (Rare) - 1 energy, Skill
    //   Effect: Choose 1 of 3 random Attacks from another character to add into your Hand. It's free to play this turn.
    //   Upgraded Effect: Choose 1 of 3 random Upgraded Attacks from another character to add into your Hand. It's free to play this turn.
    private static abstract class _SplashT extends Card {
        private final boolean upgraded;

        public _SplashT(String cardName, boolean upgraded) {
            super(cardName, Card.SKILL, 1, Card.RARE);
            this.upgraded = upgraded;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if ((state.properties.generateCardOptions & GameProperties.GENERATE_CARD_SPLASH) == 0) {
                return GameActionCtx.PLAY_CARD;
            }
            state.setSelect1OutOf3Idxes(generatedCardIdxes);
            return GameActionCtx.SELECT_CARD_1_OUT_OF_3;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties gameProperties, List<Card> cards) {
            if ((gameProperties.generateCardOptions & GameProperties.GENERATE_CARD_SPLASH) == 0) {
                return List.of();
            }
            return getPossibleSelect1OutOf3Cards(gameProperties);
        }

        @Override public List<Card> getPossibleSelect1OutOf3Cards(GameProperties gameProperties) {
            if ((gameProperties.generateCardOptions & GameProperties.GENERATE_CARD_SPLASH) == 0) {
                return List.of();
            }
            return getOtherCharacterAttackCardsTmp0Cost(gameProperties.character, upgraded);
        }
    }

    public static class Splash extends _SplashT {
        public Splash() {
            super("Splash", false);
        }
    }

    public static class SplashP extends _SplashT {
        public SplashP() {
            super("Splash+", true);
        }
    }

    // The Gambit (Rare) - 0 energy, Skill
    //   Effect: Gain 50 Block. If you take unblocked attack damage this combat, die.
    //   Upgraded Effect: Gain 75 Block. If you take unblocked attack damage this combat, die.
    public static class TheGambit extends _TheGambitT {
        public TheGambit() {
            super("The Gambit", 50);
        }
    }

    public static class TheGambitP extends _TheGambitT {
        public TheGambitP() {
            super("The Gambit+", 75);
        }
    }

    // **************************************************************************************************
    // ********************************************* Event  *********************************************
    // **************************************************************************************************

    private static abstract class _ByrdSwoopT extends Card {
        public _ByrdSwoopT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 0, Card.UNCOMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Byrd Swoop (Event) - 0 energy, Attack
    //   Effect: Deal 14 damage.
    //   Upgraded Effect: Deal 18 damage.
    public static class ByrdSwoop extends _ByrdSwoopT {
        public ByrdSwoop() {
            super("Byrd Swoop", 14);
        }
    }

    public static class ByrdSwoopP extends _ByrdSwoopT {
        public ByrdSwoopP() {
            super("Byrd Swoop+", 18);
        }
    }

    // Dingy Dagger (Event) - 0 energy, Attack
    //   Effect: Deal 7 damage. Can be upgraded any number of times.
    //   Upgraded Effect: Deal 11 damage. Can be upgraded any number of times.
    public static class DingyDagger extends Card {
        private static final int MAX_UPGRADES = 20;
        private final int upgrades;

        public DingyDagger() {
            this(0);
        }

        public DingyDagger(int upgrades) {
            super(upgrades == 0 ? "Dingy Dagger" : upgrades == 1 ? "Dingy Dagger+" : "Dingy Dagger+ (" + upgrades + ")", Card.ATTACK, 0, Card.UNCOMMON);
            this.upgrades = upgrades;
            damage = 7 + upgrades * 4;
            entityProperty.selectEnemy = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public Card getUpgrade() {
            return upgrades < MAX_UPGRADES ? new DingyDagger(upgrades + 1) : null;
        }

        @Override public Card getUpgrade(GameProperties properties) {
            return getUpgrade();
        }

        @Override public Card getDowngrade() {
            return upgrades > 0 ? new DingyDagger(upgrades - 1) : null;
        }

        @Override public Card getDowngrade(GameProperties properties) {
            return getDowngrade();
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            var generated = new ArrayList<Card>();
            for (Card card : cards) {
                if (card.getBaseCard() instanceof DingyDagger dagger) {
                    for (int i = dagger.upgrades + 1; i <= MAX_UPGRADES; i++) {
                        generated.add(card.wrap(new DingyDagger(i)));
                    }
                }
            }
            return generated;
        }
    }

    // Enlightenment (Event) - 0 energy, Skill
    //   Effect: Reduce the cost of ALL cards in your Hand to 1 this turn.
    //   Upgraded Effect: Reduce the cost of ALL cards in your Hand to 1 this combat.
    public static class Enlightenment extends CardColorless.Enlightenment {
    }

    public static class EnlightenmentP extends CardColorless.EnlightenmentP {
    }

    private static abstract class _ExterminateT extends Card {
        public _ExterminateT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (var enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                for (int i = 0; i < 4; i++) {
                    state.playerDoDamageToEnemy(enemy, damage, this);
                }
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Exterminate (Event) - 1 energy, Attack
    //   Effect: Deal 3 damage to ALL enemies 4 times.
    //   Upgraded Effect: Deal 4 damage to ALL enemies 4 times.
    public static class Exterminate extends _ExterminateT {
        public Exterminate() {
            super("Exterminate", 3);
        }
    }

    public static class ExterminateP extends _ExterminateT {
        public ExterminateP() {
            super("Exterminate+", 4);
        }
    }

    private static abstract class _FeedingFrenzyT extends Card {
        private final int strength;

        public _FeedingFrenzyT(String cardName, int strength) {
            super(cardName, Card.SKILL, 0, Card.UNCOMMON);
            this.strength = strength;
            entityProperty.changePlayerStrength = true;
            entityProperty.changePlayerStrengthEot = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainStrength(strength);
            state.getPlayerForWrite().applyDebuff(state, DebuffType.LOSE_STRENGTH_EOT, strength);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Feeding Frenzy (Event) - 0 energy, Skill
    //   Effect: Gain 5 Strength this turn.
    //   Upgraded Effect: Gain 7 Strength this turn.
    public static class FeedingFrenzy extends _FeedingFrenzyT {
        public FeedingFrenzy() {
            super("Feeding Frenzy", 5);
        }
    }

    public static class FeedingFrenzyP extends _FeedingFrenzyT {
        public FeedingFrenzyP() {
            super("Feeding Frenzy+", 7);
        }
    }

    // God Byrd (Event) - 0 energy, Skill
    //   Effect: At the start of your next turn, deal 30 damage to ALL enemies.
    //   Upgraded Effect: At the start of your next turn, deal 40 damage to ALL enemies.
    private static abstract class _GodByrdT extends Card {
        private final int nextTurnDamage;

        public _GodByrdT(String cardName, int nextTurnDamage) {
            super(cardName, Card.SKILL, 0, Card.UNCOMMON);
            this.nextTurnDamage = nextTurnDamage;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += nextTurnDamage;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("GodByrd", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 100.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addStartOfTurnHandler("GodByrd", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    int damage = state.getCounterForRead()[counterIdx];
                    state.getCounterForWrite()[counterIdx] = 0;
                    if (damage > 0) {
                        for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                            state.playerDoNonAttackDamageToEnemy(enemy, damage, true);
                        }
                    }
                }
            });
        }
    }

    public static class GodByrd extends _GodByrdT {
        public GodByrd() {
            super("God Byrd", 30);
        }
    }

    public static class GodByrdP extends _GodByrdT {
        public GodByrdP() {
            super("God Byrd+", 40);
        }
    }

    // Metamorphosis (Event) - 2 energy, Skill
    //   Effect: Add 3 random Attacks into your Draw Pile. They're free to play this combat. Exhaust.
    //   Upgraded Effect: Add 5 random Attacks into your Draw Pile. They're free to play this combat. Exhaust.
    public static class Metamorphosis extends CardColorless.Metamorphosis {
    }

    public static class MetamorphosisP extends CardColorless.MetamorphosisP {
    }

    private static abstract class _PeckT extends Card {
        private final int hits;

        public _PeckT(String cardName, int damage, int hits) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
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

    // Mighty Shield (Event) - 1 energy, Skill
    //   Effect: Gain 20 Block. Add 3 Dazed into your Draw Pile.
    //   Upgraded Effect: Gain 25 Block. Add 3 Dazed into your Draw Pile.
    private static abstract class _MightyShieldT extends Card {
        private final int block;

        public _MightyShieldT(String cardName, int block) {
            super(cardName, Card.SKILL, 1, Card.UNCOMMON);
            this.block = block;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            for (int i = 0; i < 3; i++) {
                state.addCardToDeckRandom(state.createCard(generatedCardIdx));
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardOther.Dazed());
        }
    }

    public static class MightyShield extends _MightyShieldT {
        public MightyShield() {
            super("Mighty Shield", 20);
        }
    }

    public static class MightyShieldP extends _MightyShieldT {
        public MightyShieldP() {
            super("Mighty Shield+", 25);
        }
    }

    // Mighty Weapon (Event) - 1 energy, Attack
    //   Effect: Deal 25 damage to ALL enemies. Add 2 Dazed into your Draw Pile.
    //   Upgraded Effect: Deal 30 damage to ALL enemies. Add 2 Dazed into your Draw Pile.
    private static abstract class _MightyWeaponT extends Card {
        public _MightyWeaponT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
            this.damage = damage;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                state.playerDoDamageToEnemy(enemy, damage, this);
            }
            for (int i = 0; i < 2; i++) {
                state.addCardToDeckRandom(state.createCard(generatedCardIdx));
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardOther.Dazed());
        }
    }

    public static class MightyWeapon extends _MightyWeaponT {
        public MightyWeapon() {
            super("Mighty Weapon", 25);
        }
    }

    public static class MightyWeaponP extends _MightyWeaponT {
        public MightyWeaponP() {
            super("Mighty Weapon+", 30);
        }
    }

    // Peck (Event) - 1 energy, Attack
    //   Effect: Deal 2 damage 3 times.
    //   Upgraded Effect: Deal 2 damage 4 times.
    public static class Peck extends _PeckT {
        public Peck() {
            super("Peck", 2, 3);
        }
    }

    public static class PeckP extends _PeckT {
        public PeckP() {
            super("Peck+", 2, 4);
        }
    }

    private static abstract class _SquashT extends Card {
        private final int vulnerable;

        public _SquashT(String cardName, int damage, int vulnerable) {
            super(cardName, Card.ATTACK, 1, Card.UNCOMMON);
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

    // Squash (Event) - 1 energy, Attack
    //   Effect: Deal 10 damage. Apply 2 Vulnerable.
    //   Upgraded Effect: Deal 12 damage. Apply 3 Vulnerable.
    public static class Squash extends _SquashT {
        public Squash() {
            super("Squash", 10, 2);
        }
    }

    public static class SquashP extends _SquashT {
        public SquashP() {
            super("Squash+", 12, 3);
        }
    }

    private static abstract class _ToricToughnessT extends Card {
        private final int block;

        public _ToricToughnessT(String cardName, int block) {
            super(cardName, Card.SKILL, 2, Card.UNCOMMON);
            this.block = block;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.playerGainBlockNextTurn(block);
            state.playerGainBlockNextNextTurn(block);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerBlockNextTurnCounter(new GameProperties.LocalCounterRegistrant());
            state.properties.registerBlockNextNextTurnCounter(this);
        }

        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            super.setCounterIdx(gameProperties, idx);
            gameProperties.blockNextNextTurnCounterIdx = idx;
        }
    }

    // Toric Toughness (Event) - 2 energy, Skill
    //   Effect: Gain 5 Block. Gain 5 Block at the start of the next 2 turns.
    //   Upgraded Effect: Gain 7 Block. Gain 7 Block at the start of the next 2 turns.
    public static class ToricToughness extends _ToricToughnessT {
        public ToricToughness() {
            super("Toric Toughness", 5);
        }
    }

    public static class ToricToughnessP extends _ToricToughnessT {
        public ToricToughnessP() {
            super("Toric Toughness+", 7);
        }
    }

    private static abstract class _MadScienceChaosT extends Card {
        public _MadScienceChaosT(String cardName, boolean innate) {
            super(cardName, Card.SKILL, 1, Card.RARE);
            this.innate = innate;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(8);
            if ((state.properties.generateCardOptions & GameProperties.GENERATE_CARD_MAD_SCIENCE_CHAOS) != 0) {
                state.setIsStochastic();
                int randomIdx = state.getSearchRandomGen().nextInt(generatedCardIdxes.length, RandomGenCtx.RandomCardGen, new Tuple<>(state, generatedCardIdxes));
                state.addCardToHand(state.createCard(generatedCardIdxes[randomIdx]));
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            if ((properties.generateCardOptions & GameProperties.GENERATE_CARD_MAD_SCIENCE_CHAOS) == 0) {
                return List.of();
            }
            return CardManager.getCharacterCardsTmp0Cost(properties.character, false);
        }
    }

    // Mad Science (Chaos) (Event) - 1 energy, Skill
    //   Effect: Gain 8 Block. Add a random card into your Hand. It's free to play this turn.
    //   Upgraded Effect: Innate. Gain 8 Block. Add a random card into your Hand. It's free to play this turn.
    public static class MadScienceChaos extends _MadScienceChaosT {
        public MadScienceChaos() {
            super("Mad Science - Chaos", false);
        }
    }

    public static class MadScienceChaosP extends _MadScienceChaosT {
        public MadScienceChaosP() {
            super("Mad Science - Chaos+", true);
        }
    }

    private static abstract class _MadScienceChokingT extends Card {
        public _MadScienceChokingT(String cardName, boolean innate) {
            super(cardName, Card.ATTACK, 1, Card.RARE);
            damage = 12;
            this.innate = innate;
            this.entityProperty.chokeEnemy = true;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            state.getEnemiesForWrite().getForWrite(idx).applyDebuff(state, DebuffType.CHOKE, 6);
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.addOnPreCardPlayedHandler("Choke", new GameEventCardHandler() {
                @Override public void handle(GameState state, int cardIdx, int lastIdx, int energyUsed, int starUsed, Class cloneSource, int cloneParentLocation) {
                    for (int i = 0; i < state.getEnemiesForRead().size(); i++) {
                        if (state.getEnemiesForRead().get(i).getChoke() > 0) {
                            state.playerDoNonAttackDamageToEnemy(state.getEnemiesForWrite().getForWrite(i), state.getEnemiesForRead().get(i).getChoke(), false);
                        }
                    }
                }
            });
        }
    }

    // Mad Science (Choking) (Event) - 1 energy, Attack
    //   Effect: Deal 12 damage. Whenever you play a card this turn, the enemy loses 6 HP.
    //   Upgraded Effect: Innate. Deal 12 damage. Whenever you play a card this turn, the enemy loses 6 HP.
    public static class MadScienceChoking extends _MadScienceChokingT {
        public MadScienceChoking() {
            super("Mad Science - Choking", false);
        }
    }

    public static class MadScienceChokingP extends _MadScienceChokingT {
        public MadScienceChokingP() {
            super("Mad Science - Choking+", true);
        }
    }

    // Mad Science (Curious) (Event) - 1 energy, Power
    //   Effect: Powers cost 1 energy less.
    //   Upgraded Effect: Innate. Powers cost 1 energy less.
    private static abstract class _MadScienceCuriousT extends Card {
        public _MadScienceCuriousT(String cardName, boolean innate) {
            super(cardName, Card.POWER, 1, Card.RARE);
            this.innate = innate;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("MadScienceCurious", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
        }

        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            super.setCounterIdx(gameProperties, idx);
            gameProperties.madScienceCuriousCounterIdx = idx;
        }
    }

    public static class MadScienceCurious extends _MadScienceCuriousT {
        public MadScienceCurious() {
            super("Mad Science - Curious", false);
        }
    }

    public static class MadScienceCuriousP extends _MadScienceCuriousT {
        public MadScienceCuriousP() {
            super("Mad Science - Curious+", true);
        }
    }

    private static abstract class _MadScienceEnergizedT extends Card {
        public _MadScienceEnergizedT(String cardName, boolean innate) {
            super(cardName, Card.SKILL, 1, Card.RARE);
            this.innate = innate;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(8);
            state.gainEnergy(2);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Mad Science (Energized) (Event) - 1 energy, Skill
    //   Effect: Gain 8 Block. Gain 2 energy.
    //   Upgraded Effect: Innate. Gain 8 Block. Gain 2 energy.
    public static class MadScienceEnergized extends _MadScienceEnergizedT {
        public MadScienceEnergized() {
            super("Mad Science - Energized", false);
        }
    }

    public static class MadScienceEnergizedP extends _MadScienceEnergizedT {
        public MadScienceEnergizedP() {
            super("Mad Science - Energized+", true);
        }
    }

    // Mad Science (Expertise) (Event) - 1 energy, Power
    //   Effect: Gain 2 Strength. Gain 2 Dexterity.
    //   Upgraded Effect: Innate. Gain 2 Strength. Gain 2 Dexterity.
    private static abstract class _MadScienceExpertiseT extends Card {
        public _MadScienceExpertiseT(String cardName, boolean innate) {
            super(cardName, Card.POWER, 1, Card.RARE);
            this.innate = innate;
            entityProperty.changePlayerStrength = true;
            entityProperty.changePlayerDexterity = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainStrength(2);
            state.getPlayerForWrite().gainDexterity(2);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class MadScienceExpertise extends _MadScienceExpertiseT {
        public MadScienceExpertise() {
            super("Mad Science - Expertise", false);
        }
    }

    public static class MadScienceExpertiseP extends _MadScienceExpertiseT {
        public MadScienceExpertiseP() {
            super("Mad Science - Expertise+", true);
        }
    }

    // Mad Science (Improvement) (Event) - 1 energy, Power
    //   Effect: At the end of combat, Upgrade a random card.
    //   Upgraded Effect: Innate. At the end of combat, Upgrade a random card.
    private static abstract class _MadScienceImprovementT extends Card {
        private final double healthRewardRatio;

        public _MadScienceImprovementT(String cardName, boolean innate, double healthRewardRatio) {
            super(cardName, Card.POWER, 1, Card.RARE);
            this.innate = innate;
            this.healthRewardRatio = healthRewardRatio;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("MadScienceImprovement", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            if (healthRewardRatio > 0) {
                state.properties.addExtraTrainingTarget("MadScienceImprovement", this, new TrainingTarget() {
                    @Override public void fillVArray(GameState state, VArray v, int isTerminal) {
                        if (isTerminal > 0) {
                            v.setVExtra(vExtraIdx, state.getCounterForRead()[counterIdx] / 10.0);
                        }
                    }

                    @Override public void updateQValues(GameState state, VArray v) {
                        if (!state.isEncounter(PredefinedEncounter.CORRUPT_HEART)) {
                            v.add(GameState.V_HEALTH_IDX, 10 * v.getVExtra(vExtraIdx) * healthRewardRatio / state.getPlayerForRead().getMaxHealth());
                        }
                    }
                });
            }
        }
    }

    public static class MadScienceImprovement extends _MadScienceImprovementT {
        public MadScienceImprovement() { this(2); }

        public MadScienceImprovement(double healthRewardRatio) {
            super("Mad Science - Improvement", false, healthRewardRatio);
        }
    }

    public static class MadScienceImprovementP extends _MadScienceImprovementT {
        public MadScienceImprovementP() { this(2); }

        public MadScienceImprovementP(double healthRewardRatio) {
            super("Mad Science - Improvement+", true, healthRewardRatio);
        }
    }

    private static abstract class _MadScienceSappingT extends Card {
        public _MadScienceSappingT(String cardName, boolean innate) {
            super(cardName, Card.ATTACK, 1, Card.RARE);
            damage = 12;
            this.innate = innate;
            this.entityProperty.vulnEnemy = true;
            this.entityProperty.weakEnemy = true;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            Enemy enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            enemy.applyDebuff(state, DebuffType.WEAK, 2);
            enemy.applyDebuff(state, DebuffType.VULNERABLE, 2);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Mad Science (Sapping) (Event) - 1 energy, Attack
    //   Effect: Deal 12 damage. Apply 2 Weak. Apply 2 Vulnerable.
    //   Upgraded Effect: Innate. Deal 12 damage. Apply 2 Weak. Apply 2 Vulnerable.
    public static class MadScienceSapping extends _MadScienceSappingT {
        public MadScienceSapping() {
            super("Mad Science - Sapping", false);
        }
    }

    public static class MadScienceSappingP extends _MadScienceSappingT {
        public MadScienceSappingP() {
            super("Mad Science - Sapping+", true);
        }
    }

    private static abstract class _MadScienceViolenceT extends Card {
        public _MadScienceViolenceT(String cardName, boolean innate) {
            super(cardName, Card.ATTACK, 1, Card.RARE);
            damage = 12;
            this.innate = innate;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            Enemy enemy = state.getEnemiesForWrite().getForWrite(idx);
            for (int i = 0; i < 3; i++) {
                state.playerDoDamageToEnemy(enemy, damage, this);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Mad Science (Violence) (Event) - 1 energy, Attack
    //   Effect: Deal 12 damage 3 times.
    //   Upgraded Effect: Innate. Deal 12 damage 3 times.
    public static class MadScienceViolence extends _MadScienceViolenceT {
        public MadScienceViolence() {
            super("Mad Science - Violence", false);
        }
    }

    public static class MadScienceViolenceP extends _MadScienceViolenceT {
        public MadScienceViolenceP() {
            super("Mad Science - Violence+", true);
        }
    }

    private static abstract class _MadScienceWisdomT extends Card {
        public _MadScienceWisdomT(String cardName, boolean innate) {
            super(cardName, Card.SKILL, 1, Card.RARE);
            this.innate = innate;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(8);
            state.draw(3);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Mad Science (Wisdom) (Event) - 1 energy, Skill
    //   Effect: Gain 8 Block. Draw 3 cards.
    //   Upgraded Effect: Innate. Gain 8 Block. Draw 3 cards.
    public static class MadScienceWisdom extends _MadScienceWisdomT {
        public MadScienceWisdom() {
            super("Mad Science - Wisdom", false);
        }
    }

    public static class MadScienceWisdomP extends _MadScienceWisdomT {
        public MadScienceWisdomP() {
            super("Mad Science - Wisdom+", true);
        }
    }

    // **************************************************************************************************
    // ********************************************* Ancient *********************************************
    // **************************************************************************************************

    // Abundance (Ancient) - 1 energy, Skill
    //   Effect: Choose 1 of 3 Upgraded Powers to add into your Hand. It's free to play this turn. Exhaust.
    //   Upgraded Effect (0 energy): Choose 1 of 3 Upgraded Powers to add into your Hand. It's free to play this turn. Exhaust.
    private static abstract class _AbundanceT extends Card {
        public _AbundanceT(String cardName, int energyCost) {
            super(cardName, Card.SKILL, energyCost, Card.RARE);
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.setSelect1OutOf3Idxes(generatedCardIdxes);
            return GameActionCtx.SELECT_CARD_1_OUT_OF_3;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return getPossibleSelect1OutOf3Cards(properties);
        }

        @Override public List<Card> getPossibleSelect1OutOf3Cards(GameProperties properties) {
            return CardManager.getCharacterCardsByType(properties.character, Card.POWER, false)
                    .stream().map(card -> CardUpgrade.getUpgrade(card, properties.character))
                    .filter(Objects::nonNull).map(card -> card.getTemporaryCostIfPossible(0)).toList();
        }
    }

    public static class Abundance extends _AbundanceT {
        public Abundance() {
            super("Abundance", 1);
        }
    }

    public static class AbundanceP extends _AbundanceT {
        public AbundanceP() {
            super("Abundance+", 0);
        }
    }

    // Apotheosis (Ancient) - 2 energy, Skill
    //   Effect: Innate. Upgrade ALL your cards. Exhaust.
    //   Upgraded Effect (1 energy): Innate. Upgrade ALL your cards. Exhaust.
    public static class Apotheosis extends CardColorless.Apotheosis {
        public Apotheosis() {
            innate = true;
        }
    }

    public static class ApotheosisP extends CardColorless.ApotheosisP {
        public ApotheosisP() {
            innate = true;
        }
    }

    // Apparition (Ancient) - 1 energy, Skill
    //   Effect: Ethereal. Gain 1 Intangible. Exhaust.
    //   Upgraded Effect: Gain 1 Intangible. Exhaust.
    public static class Apparition extends CardColorless.Apparition {
    }

    public static class ApparitionP extends CardColorless.ApparitionP {
    }

    private static abstract class _BrightestFlameT extends Card {
        private final int amount;

        public _BrightestFlameT(String cardName, int amount) {
            super(cardName, Card.SKILL, 0, Card.RARE);
            this.amount = amount;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.gainEnergy(amount);
            state.draw(amount);
            var player = state.getPlayerForWrite();
            if (player.getHealth() == player.getInBattleMaxHealth()) {
                player.setInBattleMaxHealth(player.getInBattleMaxHealth() - 2);
                player.setHealth(player.getHealth() - 2);
            } else {
                player.setInBattleMaxHealth(player.getInBattleMaxHealth() - 2);
            }
            state.getCounterForWrite()[counterIdx]++;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("BrightestFlame", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 10.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addExtraTrainingTarget("BrightestFlame", this, new TrainingTarget() {
                @Override public void fillVArray(GameState state, VArray v, int isTerminal) {
                    if (isTerminal > 0) {
                        v.setVExtra(vExtraIdx, state.getCounterForRead()[counterIdx] / 10.0);
                    } else if (isTerminal == 0) {
                        double vBF = Math.max(state.getCounterForRead()[counterIdx] / 10.0, state.getVExtra(vExtraIdx));
                        v.setVExtra(vExtraIdx, vBF);
                    }
                }

                @Override public void updateQValues(GameState state, VArray v) {
                    double vBF = v.getVExtra(vExtraIdx);
                    v.add(GameState.V_HEALTH_IDX, -10.0 * vBF / state.getPlayerForRead().getMaxHealth());
                }
            });
        }
    }

    // Brightest Flame (Ancient) - 0 energy, Skill
    //   Effect: Gain 2 energy. Draw 2 cards. Lose 2 Max HP.
    //   Upgraded Effect: Gain 3 energy. Draw 3 cards. Lose 2 Max HP.
    public static class BrightestFlame extends _BrightestFlameT {
        public BrightestFlame() {
            super("Brightest Flame", 2);
        }
    }

    public static class BrightestFlameP extends _BrightestFlameT {
        public BrightestFlameP() {
            super("Brightest Flame+", 3);
        }
    }

    // Maul (Ancient) - 1 energy, Attack
    //   Effect: Deal 5 damage twice. Increase the damage of ALL Maul cards by 2 this combat.
    //   Upgraded Effect: Deal 6 damage twice. Increase the damage of ALL Maul cards by 3 this combat.
    protected static abstract class _MaulT extends Card {
        private final int damageIncrement;

        public _MaulT(String cardName, int damage, int damageIncrement) {
            super(cardName + " (" + damage + ")", Card.ATTACK, 1, Card.RARE);
            this.damage = damage;
            this.damageIncrement = damageIncrement;
            entityProperty.selectEnemy = true;
        }

        protected abstract _MaulT create(int damage);

        protected abstract int[] getTransformIndexes(GameProperties properties);

        protected abstract void setTransformIndexes(GameProperties properties, int[] transformIndexes);

        protected abstract int[] getAfterPlayTransformIndexes(GameProperties properties);

        protected abstract void setAfterPlayTransformIndexes(GameProperties properties, int[] transformIndexes);

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            state.playerDoDamageToEnemy(enemy, damage, this);
            state.playerDoDamageToEnemy(enemy, damage, this);
            state.handArrTransform(getTransformIndexes(state.properties));
            state.discardArrTransform(getTransformIndexes(state.properties));
            state.deckArrTransform(getTransformIndexes(state.properties));
            state.exhaustArrTransform(getTransformIndexes(state.properties));
            return GameActionCtx.PLAY_CARD;
        }

        public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            var c = new ArrayList<Card>();
            for (Card card : cards) {
                if (card.getBaseCard() instanceof _MaulT maul) {
                    for (int i = maul.damage + damageIncrement; i <= GameProperties.maxMaulDamage; i += damageIncrement) {
                        c.add(card.wrapAfterPlay(maul.create(i)));
                    }
                }
            }
            return c;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            if (getTransformIndexes(state.properties) == null) {
                var transformIndexes = new int[state.properties.cardDict.length];
                Arrays.fill(transformIndexes, -1);
                for (int i = 0; i < transformIndexes.length; i++) {
                    var card = state.properties.cardDict[i].getBaseCard();
                    if (card instanceof _MaulT maul && maul.damage + damageIncrement <= GameProperties.maxMaulDamage) {
                        transformIndexes[i] = state.properties.findCardIndex(state.properties.cardDict[i].wrap(maul.create(maul.damage + damageIncrement)));
                    }
                }
                setTransformIndexes(state.properties, transformIndexes);
            }
            if (getAfterPlayTransformIndexes(state.properties) == null) {
                var transformIndexes = new int[state.properties.cardDict.length];
                Arrays.fill(transformIndexes, -1);
                for (int i = 0; i < transformIndexes.length; i++) {
                    var card = state.properties.cardDict[i].getBaseCard();
                    if (card instanceof _MaulT maul && maul.damage + damageIncrement <= GameProperties.maxMaulDamage) {
                        transformIndexes[i] = state.properties.findCardIndex(state.properties.cardDict[i].wrapAfterPlay(maul.create(maul.damage + damageIncrement)));
                    }
                }
                setAfterPlayTransformIndexes(state.properties, transformIndexes);
            }
        }

        @Override public int onPlayTransformCardIdx(GameState state, int cardIdx) {
            return getAfterPlayTransformIndexes(state.properties)[cardIdx];
        }
    }

    public static class Maul extends _MaulT {
        public Maul() {
            this(5);
        }

        public Maul(int damage) {
            super("Maul", damage, 2);
        }

        @Override protected _MaulT create(int damage) {
            return new Maul(damage);
        }

        @Override protected int[] getTransformIndexes(GameProperties properties) {
            return properties.maulTransformIndexes;
        }

        @Override protected void setTransformIndexes(GameProperties properties, int[] transformIndexes) {
            properties.maulTransformIndexes = transformIndexes;
        }

        @Override protected int[] getAfterPlayTransformIndexes(GameProperties properties) {
            return properties.maulAfterPlayTransformIndexes;
        }

        @Override protected void setAfterPlayTransformIndexes(GameProperties properties, int[] transformIndexes) {
            properties.maulAfterPlayTransformIndexes = transformIndexes;
        }

        public Card getUpgrade() {
            if (damage + 1 > GameProperties.maxMaulDamage) {
                return null;
            } else {
                return new MaulP(damage + 1);
            }
        }
    }

    public static class MaulP extends _MaulT {
        public MaulP() {
            this(6);
        }

        public MaulP(int damage) {
            super("Maul+", damage, 3);
        }

        @Override public Card getDowngrade() {
            return new Maul(damage - 1);
        }

        @Override protected _MaulT create(int damage) {
            return new MaulP(damage);
        }

        @Override protected int[] getTransformIndexes(GameProperties properties) {
            return properties.maulPTransformIndexes;
        }

        @Override protected void setTransformIndexes(GameProperties properties, int[] transformIndexes) {
            properties.maulPTransformIndexes = transformIndexes;
        }

        @Override protected int[] getAfterPlayTransformIndexes(GameProperties properties) {
            return properties.maulPAfterPlayTransformIndexes;
        }

        @Override protected void setAfterPlayTransformIndexes(GameProperties properties, int[] transformIndexes) {
            properties.maulPAfterPlayTransformIndexes = transformIndexes;
        }
    }

    private static abstract class _NeowsFuryT extends Card {
        private final int amount;

        public _NeowsFuryT(String cardName, int damage, int amount) {
            super(cardName, Card.ATTACK, 1, Card.RARE);
            this.damage = damage;
            this.amount = amount;
            this.exhaustWhenPlayed = true;
            entityProperty.selectEnemy = true;
            entityProperty.selectFromDiscard = true;
            selectFromDiscardLater = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.actionCtx == GameActionCtx.SELECT_ENEMY) {
                state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
                state.getCounterForWrite()[counterIdx] = Math.min(amount, state.getNumCardsInDiscard());
                return state.getCounterForRead()[counterIdx] > 0 ? GameActionCtx.SELECT_CARD_DISCARD : GameActionCtx.PLAY_CARD;
            }
            if (state.getNumCardsInHand() < GameState.HAND_LIMIT) {
                state.removeCardFromDiscard(idx);
                state.addCardToHand(idx);
            }
            state.getCounterForWrite()[counterIdx]--;
            if (state.getCounterForRead()[counterIdx] > 0 && state.getNumCardsInDiscard() > 0) {
                return GameActionCtx.SELECT_CARD_DISCARD;
            }
            state.getCounterForWrite()[counterIdx] = 0;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("NeowsFury", this, null);
        }
    }

    // Neow's Fury (Ancient) - 1 energy, Attack
    //   Effect: Deal 10 damage. Put up to 2 cards from your Discard Pile into your Hand. Exhaust.
    //   Upgraded Effect: Deal 14 damage. Put up to 3 cards from your Discard Pile into your Hand. Exhaust.
    public static class NeowsFury extends _NeowsFuryT {
        public NeowsFury() {
            super("Neow's Fury", 10, 2);
        }
    }

    public static class NeowsFuryP extends _NeowsFuryT {
        public NeowsFuryP() {
            super("Neow's Fury+", 14, 3);
        }
    }

    private static abstract class _RelaxT extends Card {
        private final int block;
        private final int amount;
        private final GameProperties.LocalCounterRegistrant energyRegistrant = new GameProperties.LocalCounterRegistrant();

        public _RelaxT(String cardName, int block, int amount) {
            super(cardName, Card.SKILL, 3, Card.RARE);
            this.block = block;
            this.amount = amount;
            this.exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            state.getCounterForWrite()[counterIdx] += amount;
            state.getCounterForWrite()[energyRegistrant.getCounterIdx(state.properties)] += amount;
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerDrawNextTurnCounter(this);
            state.properties.registerEnergyNextTurnCounter(state, energyRegistrant);
        }
    }

    // Relax (Ancient) - 3 energy, Skill
    //   Effect: Gain 16 Block. Next turn, draw 2 cards and gain 2 energy. Exhaust.
    //   Upgraded Effect: Gain 18 Block. Next turn, draw 3 cards and gain 3 energy. Exhaust.
    public static class Relax extends _RelaxT {
        public Relax() {
            super("Relax", 16, 2);
        }
    }

    public static class RelaxP extends _RelaxT {
        public RelaxP() {
            super("Relax+", 18, 3);
        }
    }

    // Whistle (Ancient) - 2 energy, Attack
    //   Effect: Deal 33 damage. Stun the enemy. Exhaust.
    //   Upgraded Effect: Deal 44 damage. Stun the enemy. Exhaust.
    private static abstract class _WhistleT extends Card {
        public _WhistleT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 2, Card.RARE);
            this.damage = damage;
            exhaustWhenPlayed = true;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class Whistle extends _WhistleT {
        public Whistle() {
            super("Whistle", 33);
        }
    }

    public static class WhistleP extends _WhistleT {
        public WhistleP() {
            super("Whistle+", 44);
        }
    }

    private static abstract class _WishT extends Card {
        public _WishT(String cardName, boolean retain, boolean exhaustWhenPlayed) {
            super(cardName, Card.SKILL, 0, Card.RARE);
            this.retain = retain;
            this.exhaustWhenPlayed = exhaustWhenPlayed;
            entityProperty.selectFromDeck = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.removeCardFromDeck(idx, false);
            state.addCardToHand(idx);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Wish (Ancient) - 0 energy, Skill
    //   Effect: Put a card from your Draw Pile into your Hand. Exhaust.
    //   Upgraded Effect: Retain. Put a card from your Draw Pile into your Hand. Exhaust.
    public static class Wish extends _WishT {
        public Wish() {
            super("Wish", false, true);
        }
    }

    public static class WishP extends _WishT {
        public WishP() {
            super("Wish+", true, true);
        }
    }

    // **************************************************************************************************
    // ********************************************* Token  *********************************************
    // **************************************************************************************************

    private static abstract class _FuelT extends Card {
        private final int energy;

        public _FuelT(String cardName, int energy) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.energy = energy;
            this.exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.gainEnergy(energy);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Death (Token) - 0 energy, Skill
    //   Effect: Apply 75 Doom. Exhaust.
    //   Upgraded Effect: Apply 99 Doom. Exhaust.
    // TODO CHANGED: Death (Token) - 0 energy, Skill
    //   Effect: Apply 66 Doom. Exhaust.
    //   Upgraded Effect: Apply 81 Doom. Exhaust.
    private static abstract class _DeathT extends Card {
        private final int doom;

        public _DeathT(String cardName, int doom) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.doom = doom;
            exhaustWhenPlayed = true;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getEnemiesForWrite().getForWrite(idx).applyDebuff(state, DebuffType.DOOM, doom);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class Death extends _DeathT {
        public Death() {
            super("Death", 75);
        }
    }

    public static class DeathP extends _DeathT {
        public DeathP() {
            super("Death+", 99);
        }
    }

    // Fuel (Token) - 0 energy, Skill
    //   Effect: Gain energy. Exhaust.
    //   Upgraded Effect: Gain 2 energy. Exhaust.
    public static class Fuel extends _FuelT {
        public Fuel() {
            super("Fuel", 1);
        }
    }

    public static class FuelP extends _FuelT {
        public FuelP() {
            super("Fuel+", 2);
        }
    }

    private static abstract class _GiantRockT extends Card {
        public _GiantRockT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 1, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Giant Rock (Token) - 1 energy, Attack
    //   Effect: Deal 20 damage.
    //   Upgraded Effect: Deal 24 damage.
    public static class GiantRock extends _GiantRockT {
        public GiantRock() {
            super("Giant Rock", 20);
        }
    }

    public static class GiantRockP extends _GiantRockT {
        public GiantRockP() {
            super("Giant Rock+", 24);
        }
    }

    private static abstract class _LuminesceT extends Card {
        private final int energy;

        public _LuminesceT(String cardName, int energy) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.energy = energy;
            retain = true;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.gainEnergy(energy);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Joy (Token) - 0 energy, Skill
    //   Effect: Gain energy. Draw 1 card. Exhaust.
    //   Upgraded Effect: Gain 2 energy. Draw 1 card. Exhaust.
    private static abstract class _JoyT extends Card {
        private final int energy;

        public _JoyT(String cardName, int energy) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.energy = energy;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.gainEnergy(energy);
            state.draw(1);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class Joy extends _JoyT {
        public Joy() {
            super("Joy", 1);
        }
    }

    public static class JoyP extends _JoyT {
        public JoyP() {
            super("Joy+", 2);
        }
    }

    // Judgement (Token) - 0 energy, Skill
    //   Effect: If the enemy has 30 or less HP, set their HP to 0. Exhaust.
    //   Upgraded Effect: If the enemy has 40 or less HP, set their HP to 0. Exhaust.
    private static abstract class _JudgementT extends Card {
        private final int hpThreshold;

        public _JudgementT(String cardName, int hpThreshold) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.hpThreshold = hpThreshold;
            entityProperty.selectEnemy = true;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.getEnemiesForRead().get(idx).getHealth() <= hpThreshold) {
                state.killEnemy(idx, true);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class Judgement extends _JudgementT {
        public Judgement() {
            super("Judgement", 30);
        }
    }

    public static class JudgementP extends _JudgementT {
        public JudgementP() {
            super("Judgement+", 40);
        }
    }

    // Justice (Token) - 0 energy, Attack
    //   Effect: Deal 30 damage. Exhaust.
    //   Upgraded Effect: Deal 35 damage. Exhaust.
    private static abstract class _JusticeT extends Card {
        public _JusticeT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 0, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class Justice extends _JusticeT {
        public Justice() {
            super("Justice", 30);
        }
    }

    public static class JusticeP extends _JusticeT {
        public JusticeP() {
            super("Justice+", 35);
        }
    }

    // Luminesce (Token) - 0 energy, Skill
    //   Effect: Retain. Gain 2 energy. Exhaust.
    //   Upgraded Effect: Retain. Gain 3 energy. Exhaust.
    public static class Luminesce extends _LuminesceT {
        public Luminesce() {
            super("Luminesce", 2);
        }
    }

    public static class LuminesceP extends _LuminesceT {
        public LuminesceP() {
            super("Luminesce+", 3);
        }
    }

    private static abstract class _MinionDiveBombT extends Card {
        public _MinionDiveBombT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 0, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Minion Dive Bomb (Token) - 0 energy, Attack
    //   Effect: Deal 11 damage. Exhaust.
    //   Upgraded Effect: Deal 13 damage. Exhaust.
    public static class MinionDiveBomb extends _MinionDiveBombT {
        public MinionDiveBomb() {
            super("Minion Dive Bomb", 11);
        }
    }

    public static class MinionDiveBombP extends _MinionDiveBombT {
        public MinionDiveBombP() {
            super("Minion Dive Bomb+", 13);
        }
    }

    private static abstract class _MinionSacrificeT extends Card {
        private final int block;

        public _MinionSacrificeT(String cardName, int block) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.block = block;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Minion Sacrifice (Token) - 0 energy, Skill
    //   Effect: Gain 7 Block. Exhaust.
    //   Upgraded Effect: Gain 10 Block. Exhaust.
    public static class MinionSacrifice extends _MinionSacrificeT {
        public MinionSacrifice() {
            super("Minion Sacrifice", 7);
        }
    }

    public static class MinionSacrificeP extends _MinionSacrificeT {
        public MinionSacrificeP() {
            super("Minion Sacrifice+", 10);
        }
    }

    private static abstract class _MinionStrikeT extends Card {
        public _MinionStrikeT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 0, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damage, this);
            state.draw(1);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Minion Strike (Token) - 0 energy, Attack
    //   Effect: Deal 6 damage. Draw 1 card. Exhaust.
    //   Upgraded Effect: Deal 9 damage. Draw 1 card. Exhaust.
    public static class MinionStrike extends _MinionStrikeT {
        public MinionStrike() {
            super("Minion Strike", 6);
        }
    }

    public static class MinionStrikeP extends _MinionStrikeT {
        public MinionStrikeP() {
            super("Minion Strike+", 9);
        }
    }

    // Shiv (Token) - 0 energy, Attack
    //   Effect: Deal 4 damage. Exhaust.
    //   Upgraded Effect: Deal 6 damage. Exhaust.
    public static class Shiv extends CardColorless.Shiv {
    }

    public static class ShivP extends CardColorless.ShivP {
    }

    private static abstract class _SoulT extends Card {
        private final int draws;

        public _SoulT(String cardName, int draws) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.draws = draws;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.draw(draws);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Soul (Token) - 0 energy, Skill
    //   Effect: Draw 2 cards. Exhaust.
    //   Upgraded Effect: Draw 3 cards. Exhaust.
    public static class Soul extends _SoulT {
        public Soul() {
            super("Soul", 2);
        }
    }

    public static class SoulP extends _SoulT {
        public SoulP() {
            super("Soul+", 3);
        }
    }

    private static abstract class _SovereignBladeT extends Card {
        public _SovereignBladeT(String cardName, int energyCost) {
            super(cardName, Card.ATTACK, energyCost, Card.COMMON);
            damage = 10;
            this.retain = true;
            entityProperty.selectEnemy = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int dmg = getBaseAttackDamage(state);
            if (state.hasBuff(PlayerBuff.SEEKING_EDGE)) {
                for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                    state.playerDoDamageToEnemy(enemy, dmg, this);
                }
            } else {
                state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), dmg, this);
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public int getBaseAttackDamage(GameState state) {
            return this.damage + (state.properties.forgeCounterIdx >= 0
                ? state.getCounterForRead()[state.properties.forgeCounterIdx]
                : 0);
        }
    }

    // Sovereign Blade (Token) - 2 energy, Attack
    //   Effect: Retain. Deal 10 damage.
    //   Upgraded Effect (1 energy): Retain. Deal 10 damage.
    public static class SovereignBlade extends _SovereignBladeT {
        public SovereignBlade() {
            super("Sovereign Blade", 2);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerForgeCounter();
            state.properties.sovereignBladeCardIdx = state.properties.findCardIndex(this);
        }
    }

    public static class SovereignBladeP extends _SovereignBladeT {
        public SovereignBladeP() {
            super("Sovereign Blade+", 1);
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerForgeCounter();
        }
    }

    private static abstract class _SweepingGazeT extends Card {
        public _SweepingGazeT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 0, Card.COMMON);
            this.damage = damage;
            this.ethereal = true;
            this.exhaustWhenPlayed = true;
            entityProperty.otsyAttack = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int enemyIdx = GameStateUtils.getRandomEnemyIdx(state, RandomGenCtx.RandomEnemyGeneral);
            if (enemyIdx >= 0) {
                state.otsyDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(enemyIdx), damage);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Sweeping Gaze (Token) - 0 energy, Attack
    //   Effect: Ethereal. Osty deals 10 damage to a random enemy. Exhaust.
    //   Upgraded Effect: Ethereal. Osty deals 15 damage to a random enemy. Exhaust.
    public static class SweepingGaze extends _SweepingGazeT {
        public SweepingGaze() {
            super("Sweeping Gaze", 10);
        }
    }

    public static class SweepingGazeP extends _SweepingGazeT {
        public SweepingGazeP() {
            super("Sweeping Gaze+", 15);
        }
    }

    private static abstract class _StrengthTarotT extends Card {
        private final int strength;

        _StrengthTarotT(String name, int strength) {
            super(name, Card.SKILL, 0, Card.COMMON);
            this.strength = strength;
            exhaustWhenPlayed = true;
            entityProperty.changePlayerStrength = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainStrength(strength);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Strength (Token) - 0 energy, Skill
    //   Effect: Gain 4 Strength. Exhaust.
    //   Upgraded Effect: Gain 5 Strength. Exhaust.
    public static class Strength extends _StrengthTarotT {
        public Strength() { super("Strength", 4); }
    }

    public static class StrengthP extends _StrengthTarotT {
        public StrengthP() { super("Strength+", 5); }
    }

    // Temperance (Token) - 0 energy, Skill
    //   Effect: Gain 30 Block. Exhaust.
    //   Upgraded Effect: Gain 35 Block. Exhaust.
    // TODO CHANGED: Temperance (Token) - 0 energy, Skill
    //   Effect: Gain 20 Block. Exhaust.
    //   Upgraded Effect: Gain 25 Block. Exhaust.
    private static abstract class _TemperanceT extends Card {
        private final int block;

        public _TemperanceT(String cardName, int block) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.block = block;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.playerGainBlock(block);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class Temperance extends _TemperanceT {
        public Temperance() {
            super("Temperance", 30);
        }
    }

    public static class TemperanceP extends _TemperanceT {
        public TemperanceP() {
            super("Temperance+", 35);
        }
    }

    // The Chariot (Token) - 0 energy, Attack
    //   Effect: Deal 25 damage to ALL enemies. Exhaust.
    //   Upgraded Effect: Deal 30 damage to ALL enemies. Exhaust.
    private static abstract class _TheChariotT extends Card {
        public _TheChariotT(String cardName, int damage) {
            super(cardName, Card.ATTACK, 0, Card.COMMON);
            this.damage = damage;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (Enemy enemy : state.getEnemiesForWrite().iterateOverAlive()) {
                state.playerDoDamageToEnemy(enemy, damage, this);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class TheChariot extends _TheChariotT {
        public TheChariot() {
            super("The Chariot", 25);
        }
    }

    public static class TheChariotP extends _TheChariotT {
        public TheChariotP() {
            super("The Chariot+", 30);
        }
    }

    // The Devil (Token) - 0 energy, Skill
    //   Effect: Exhaust your Hand. Play the top card of your Draw Pile for each card Exhausted this way. Exhaust.
    //   Upgraded Effect: Exhaust your Hand. Upgrade and play the top card of your Draw Pile for each card Exhausted this way. Exhaust.
    private static abstract class _TheDevilT extends Card {
        private final boolean upgradeDrawnCards;

        public _TheDevilT(String cardName, boolean upgradeDrawnCards) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.upgradeDrawnCards = upgradeDrawnCards;
            exhaustWhenPlayed = true;
            canExhaustAnyCard = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int count = state.handArrLen;
            for (int i = 0; i < count; i++) {
                state.exhaustCardFromHandByPosition(i, false);
            }
            state.updateHandArr();
            if (count > 0) {
                state.addGameActionToStartOfDeque(new TheDevilAction(count, upgradeDrawnCards));
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            if (!upgradeDrawnCards) {
                return List.of();
            }
            return cards.stream().map(card -> card.getUpgrade(properties)).filter(Objects::nonNull).toList();
        }
    }

    public static class TheDevil extends _TheDevilT {
        public TheDevil() {
            super("The Devil", false);
        }
    }

    public static class TheDevilP extends _TheDevilT {
        public TheDevilP() {
            super("The Devil+", true);
        }
    }

    // The Emperor (Token) - 0 energy, Skill
    //   Effect: Gain 7 energy. Exhaust.
    //   Upgraded Effect: Gain 9 energy. Exhaust.
    // TODO CHANGED: The Emperor (Token) - 0 energy, Skill
    //   Effect: Gain 3 energy. Exhaust.
    //   Upgraded Effect: Gain 4 energy. Exhaust.
    private static abstract class _TheEmperorT extends Card {
        private final int energy;

        public _TheEmperorT(String cardName, int energy) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.energy = energy;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.gainEnergy(energy);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class TheEmperor extends _TheEmperorT {
        public TheEmperor() {
            super("The Emperor", 7);
        }
    }

    public static class TheEmperorP extends _TheEmperorT {
        public TheEmperorP() {
            super("The Emperor+", 9);
        }
    }

    // The Empress (Token) - 0 energy, Skill
    //   Effect: Apply 3 Weak. Apply 3 Vulnerable. Exhaust.
    //   Upgraded Effect: Apply 4 Weak. Apply 4 Vulnerable. Exhaust.
    private static abstract class _TheEmpressT extends Card {
        private final int amount;

        public _TheEmpressT(String cardName, int amount) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.amount = amount;
            entityProperty.selectEnemy = true;
            entityProperty.weakEnemy = true;
            entityProperty.vulnEnemy = true;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            var enemy = state.getEnemiesForWrite().getForWrite(idx);
            enemy.applyDebuff(state, DebuffType.WEAK, amount);
            enemy.applyDebuff(state, DebuffType.VULNERABLE, amount);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class TheEmpress extends _TheEmpressT {
        public TheEmpress() {
            super("The Empress", 3);
        }
    }

    public static class TheEmpressP extends _TheEmpressT {
        public TheEmpressP() {
            super("The Empress+", 4);
        }
    }

    // The Fool (Token) - 0 energy, Skill
    //   Effect: Play 2 random cards from your Hand. Exhaust.
    //   Upgraded Effect: Play 3 random cards from your Hand. Exhaust.
    private static abstract class _TheFoolT extends Card {
        private final int numCards;

        public _TheFoolT(String cardName, int numCards) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.numCards = numCards;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.addGameActionToStartOfDeque(new TheFoolAction(numCards));
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class TheFool extends _TheFoolT {
        public TheFool() {
            super("The Fool", 2);
        }
    }

    public static class TheFoolP extends _TheFoolT {
        public TheFoolP() {
            super("The Fool+", 3);
        }
    }

    // The Hanged Man (Token) - 0 energy, Skill
    //   Effect: Lose 6 HP. Take an extra turn after this one. Exhaust.
    //   Upgraded Effect: Lose 3 HP. Take an extra turn after this one. Exhaust.
    private static abstract class _TheHangedManT extends Card {
        private final int hpLoss;

        public _TheHangedManT(String cardName, int hpLoss) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.hpLoss = hpLoss;
            exhaustWhenPlayed = true;
            entityProperty.addPossibleBuff(PlayerBuff.TAKE_ANOTHER_TURN);
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.doNonAttackDamageToPlayer(hpLoss, false, this);
            state.addBuff(PlayerBuff.TAKE_ANOTHER_TURN);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class TheHangedMan extends _TheHangedManT {
        public TheHangedMan() {
            super("The Hanged Man", 6);
        }
    }

    public static class TheHangedManP extends _TheHangedManT {
        public TheHangedManP() {
            super("The Hanged Man+", 3);
        }
    }

    // The Hermit (Token) - 0 energy, Skill
    //   Effect: Discard a card. Draw 2 cards. Discarded Curses are Exhausted. Exhaust.
    //   Upgraded Effect: Discard a card. Draw 3 cards. Discarded Curses are Exhausted. Exhaust.
    // TODO CHANGED: The Hermit (Token) - 0 energy, Skill
    //   Effect: Discard a card. Draw 3 cards. Discarded Curses are Exhausted. Exhaust.
    //   Upgraded Effect: Discard a card. Draw 4 cards. Discarded Curses are Exhausted. Exhaust.
    private static abstract class _TheHermitT extends Card {
        private final int draws;

        public _TheHermitT(String cardName, int draws) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.draws = draws;
            exhaustWhenPlayed = true;
            entityProperty.selectFromHand = true;
            selectFromHandLater = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.actionCtx == GameActionCtx.PLAY_CARD && state.handArrLen > 0) {
                return GameActionCtx.SELECT_CARD_HAND;
            }
            if (state.actionCtx == GameActionCtx.SELECT_CARD_HAND) {
                if (state.properties.cardDict[idx].cardType == Card.CURSE) {
                    state.exhaustCardFromHand(idx);
                } else {
                    state.discardCardFromHand(idx);
                }
            }
            state.draw(draws);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class TheHermit extends _TheHermitT {
        public TheHermit() {
            super("The Hermit", 2);
        }
    }

    public static class TheHermitP extends _TheHermitT {
        public TheHermitP() {
            super("The Hermit+", 3);
        }
    }

    // The Hierophant (Token) - 0 energy, Skill
    //   Effect: Add 3 random Colorless cards into your Hand. They cost 1 less energy this turn. Exhaust.
    //   Upgraded Effect: Add 4 random Colorless cards into your Hand. They cost 1 less energy this turn. Exhaust.
    // TODO CHANGED: The Hierophant (Token) - 0 energy, Skill
    //   Effect: Add 3 random Colorless cards into your Hand. Exhaust.
    //   Upgraded Effect: Add 4 random Colorless cards into your Hand. Exhaust.
    private static abstract class _TheHierophantT extends Card {
        private final int cardsToAdd;

        public _TheHierophantT(String cardName, int cardsToAdd) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.cardsToAdd = cardsToAdd;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (generatedCardIdxes == null || generatedCardIdxes.length == 0) {
                return GameActionCtx.PLAY_CARD;
            }
            for (int i = 0; i < cardsToAdd && state.handArrLen < GameState.HAND_LIMIT; i++) {
                state.setIsStochastic();
                int randomIdx = state.getSearchRandomGen().nextInt(generatedCardIdxes.length, RandomGenCtx.RandomCardGen, new Tuple<>(state, generatedCardIdxes));
                state.addCardToHand(state.createCard(generatedCardIdxes[randomIdx]));
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return CardManager.getColorless2Cards(CardManager.ColorlessCard2Pool.CARD_GENERATION).stream()
                    .map(card -> card.getTemporaryCostIfPossible(Math.max(0, card.energyCost - 1))).toList();
        }
    }

    public static class TheHierophant extends _TheHierophantT {
        public TheHierophant() {
            super("The Hierophant", 3);
        }
    }

    public static class TheHierophantP extends _TheHierophantT {
        public TheHierophantP() {
            super("The Hierophant+", 4);
        }
    }

    // The High Priestess (Token) - 0 energy, Skill
    //   Effect: Retain. Draw 4 cards. Exhaust.
    //   Upgraded Effect: Retain. Draw 5 cards. Exhaust.
    private static abstract class _TheHighPriestessT extends Card {
        private final int draws;

        public _TheHighPriestessT(String cardName, int draws) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.draws = draws;
            retain = true;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.draw(draws);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class TheHighPriestess extends _TheHighPriestessT {
        public TheHighPriestess() {
            super("The High Priestess", 4);
        }
    }

    public static class TheHighPriestessP extends _TheHighPriestessT {
        public TheHighPriestessP() {
            super("The High Priestess+", 5);
        }
    }

    // The Lovers (Token) - 0 energy, Skill
    //   Effect: Fill your Hand with random cards from other characters. Exhaust.
    //   Upgraded Effect: Fill your Hand with random upgraded cards from other characters. Exhaust.
    private static abstract class _TheLoversT extends Card {
        private final boolean upgradedCards;

        public _TheLoversT(String cardName, boolean upgradedCards) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.upgradedCards = upgradedCards;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if ((state.properties.generateCardOptions & GameProperties.GENERATE_CARD_LOVERS) == 0
                    || generatedCardIdxes == null || generatedCardIdxes.length == 0) {
                return GameActionCtx.PLAY_CARD;
            }
            while (state.handArrLen < GameState.HAND_LIMIT) {
                state.setIsStochastic();
                int randomIdx = state.getSearchRandomGen().nextInt(generatedCardIdxes.length, RandomGenCtx.RandomCardGen, new Tuple<>(state, generatedCardIdxes));
                state.addCardToHand(state.createCard(generatedCardIdxes[randomIdx]));
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            if ((properties.generateCardOptions & GameProperties.GENERATE_CARD_LOVERS) == 0) {
                return List.of();
            }
            var possibleCards = new ArrayList<Card>();
            for (CharacterEnum character : CharacterEnum.values()) {
                if (character == properties.character || character.isSts2 != properties.character.isSts2) {
                    continue;
                }
                for (Card card : CardManager.getCharacterCards(character, false)) {
                    Card generated = upgradedCards ? CardUpgrade.getUpgrade(card, character) : card;
                    if (generated != null) {
                        possibleCards.add(generated);
                    }
                }
            }
            return possibleCards;
        }
    }

    public static class TheLovers extends _TheLoversT {
        public TheLovers() {
            super("The Lovers", false);
        }
    }

    public static class TheLoversP extends _TheLoversT {
        public TheLoversP() {
            super("The Lovers+", true);
        }
    }

    // The Magician (Token) - 0 energy, Skill
    //   Effect: Gain 3 Orb Slots. Channel 3 random Orbs. Exhaust.
    //   Upgraded Effect: Gain 4 Orb Slots. Channel 4 random Orbs. Exhaust.
    private static abstract class _TheMagicianT extends Card {
        private final int orbs;

        public _TheMagicianT(String cardName, int orbs) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.orbs = orbs;
            exhaustWhenPlayed = true;
            entityProperty.orbGenerationPossible |= OrbType.LIGHTNING.mask | OrbType.FROST.mask | OrbType.DARK.mask | OrbType.PLASMA.mask | OrbType.GLASS.mask;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.gainOrbSlot(orbs);
            for (int i = 0; i < orbs; i++) {
                state.channelOrb(OrbType.getRandom(state));
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.maxNumOfOrbs = 10;
        }
    }

    public static class TheMagician extends _TheMagicianT {
        public TheMagician() {
            super("The Magician", 3);
        }
    }

    public static class TheMagicianP extends _TheMagicianT {
        public TheMagicianP() {
            super("The Magician+", 4);
        }
    }

    // The Moon (Token) - 0 energy, Skill
    //   Effect: Fill your Hand with Shivs. Exhaust.
    //   Upgraded Effect: Fill your Hand with Shivs+. Exhaust.
    private static abstract class _TheMoonT extends Card {
        private final boolean upgradedShivs;

        public _TheMoonT(String cardName, boolean upgradedShivs) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.upgradedShivs = upgradedShivs;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            while (state.handArrLen < GameState.HAND_LIMIT) {
                state.addCardToHand(state.createCard(generatedCardIdx));
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(upgradedShivs ? new ShivP() : new Shiv());
        }
    }

    public static class TheMoon extends _TheMoonT {
        public TheMoon() {
            super("The Moon", false);
        }
    }

    public static class TheMoonP extends _TheMoonT {
        public TheMoonP() {
            super("The Moon+", true);
        }
    }

    private static abstract class _TheShotT extends Card {
        _TheShotT(String name, int damage) {
            super(name, Card.ATTACK, 1, Card.COMMON);
            this.damage = damage;
            entityProperty.selectEnemy = true;
            entityProperty.canShootArrow = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int exhausted = state.properties.florescenceCounterIdx >= 0
                    ? state.getCounterForRead()[state.properties.florescenceCounterIdx] : 0;
            state.tryShootArrow(state.getEnemiesForWrite().getForWrite(idx), damage * exhausted, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // The Shot (Token) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 10 damage for each card Exhausted by Florescence.
    //   Upgraded Effect: Shoot an Arrow to deal 13 damage for each card Exhausted by Florescence.
    // TODO CHANGED: The Shot (Token) - 0 energy, Attack
    //   Effect: Shoot an Arrow to deal 20 damage. Exhaust.
    //   Upgraded Effect: Shoot an Arrow to deal 25 damage. Exhaust.
    public static class TheShot extends _TheShotT {
        public TheShot() { super("The Shot", 10); }
    }

    public static class TheShotP extends _TheShotT {
        public TheShotP() { super("The Shot+", 13); }
    }

    private static abstract class _TheStarT extends Card {
        private final int amount;
        private final GameProperties.LocalCounterRegistrant drawRegistrant = new GameProperties.LocalCounterRegistrant();

        _TheStarT(String name, int amount) {
            super(name, Card.SKILL, 0, Card.COMMON);
            this.amount = amount;
            exhaustWhenPlayed = true;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerEnergyNextTurnCounter(state, this);
            state.properties.registerDrawNextTurnCounter(drawRegistrant);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.getCounterForWrite()[counterIdx] += amount;
            state.getCounterForWrite()[drawRegistrant.getCounterIdx(state.properties)] += amount;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // The Star (Token) - 0 energy, Skill
    //   Effect: Next turn, gain 3 Energy and draw 3 cards. Exhaust.
    //   Upgraded Effect: Next turn, gain 4 Energy and draw 4 cards. Exhaust.
    // TODO CHANGED: The Star (Token) - 0 energy, Skill
    //   Effect: Next turn, gain 3 energy and draw 3 cards. Exhaust.
    //   Upgraded Effect: Next turn, gain 4 energy and draw 4 cards. Exhaust.
    public static class TheStar extends _TheStarT {
        public TheStar() { super("The Star", 3); }
    }

    public static class TheStarP extends _TheStarT {
        public TheStarP() { super("The Star+", 4); }
    }

    // The Sun (Token) - 0 energy, Skill
    //   Effect: Draw 2 cards. Gain 2 energy. Add a Soot into your Discard Pile. Exhaust.
    //   Upgraded Effect: Draw 3 cards. Gain 3 energy. Add a Soot into your Discard Pile. Exhaust.
    // TODO CHANGED: The Sun (Token) - 0 energy, Skill
    //   Effect: Draw 2 cards. Gain 2 energy. Add 2 Soot into your Draw Pile. Exhaust.
    //   Upgraded Effect: Draw 3 cards. Gain 3 energy. Add 2 Soot into your Draw Pile. Exhaust.
    private static abstract class _TheSunT extends Card {
        private final int amount;

        public _TheSunT(String cardName, int amount) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.amount = amount;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.draw(amount);
            state.gainEnergy(amount);
            state.addCardToDiscard(state.createCard(generatedCardIdx));
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            return List.of(new CardOther2.Soot());
        }
    }

    public static class TheSun extends _TheSunT {
        public TheSun() {
            super("The Sun", 2);
        }
    }

    public static class TheSunP extends _TheSunT {
        public TheSunP() {
            super("The Sun+", 3);
        }
    }

    // The Tower (Token) - 0 energy, Attack
    //   Effect: Deal 2 damage for each floor traveled. Exhaust.
    //   Upgraded Effect: Deal 3 damage for each floor traveled. Exhaust.
    // TODO CHANGED: The Tower (Token) - 0 energy, Attack
    //   Effect: Deal 1 damage for each floor traveled. Exhaust.
    //   Upgraded Effect: Deal 2 damage for each floor traveled. Exhaust.
    private static abstract class _TheTowerT extends Card {
        private final int damagePerFloor;

        public _TheTowerT(String cardName, int damagePerFloor) {
            super(cardName, Card.ATTACK, 0, Card.COMMON);
            this.damagePerFloor = damagePerFloor;
            entityProperty.selectEnemy = true;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            int floorIdx = state.properties.currentFloorCounterIdx;
            int floor = floorIdx < 0 ? 0 : state.getCounterForRead()[floorIdx];
            state.playerDoDamageToEnemy(state.getEnemiesForWrite().getForWrite(idx), damagePerFloor * floor, this);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class TheTower extends _TheTowerT {
        public TheTower() {
            super("The Tower", 2);
        }
    }

    public static class TheTowerP extends _TheTowerT {
        public TheTowerP() {
            super("The Tower+", 3);
        }
    }

    // The World (Token) - 0 energy, Skill
    //   Effect: Put 5 random cards from your Discard Pile into your Hand. Exhaust.
    //   Upgraded Effect: Put 7 random cards from your Discard Pile into your Hand. Exhaust.
    private static abstract class _TheWorldT extends Card {
        private final int cardsToReturn;

        public _TheWorldT(String cardName, int cardsToReturn) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.cardsToReturn = cardsToReturn;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            for (int i = 0; i < cardsToReturn && state.discardArrLen > 0 && state.handArrLen < GameState.HAND_LIMIT; i++) {
                int position = 0;
                if (state.discardArrLen > 1) {
                    state.setIsStochastic();
                    position = state.getSearchRandomGen().nextInt(state.discardArrLen, RandomGenCtx.RandomCardDiscard, state);
                }
                int cardIdx = state.getDiscardArrForRead()[position];
                state.removeCardFromDiscardByPosition(position);
                state.addCardToHand(cardIdx);
            }
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class TheWorld extends _TheWorldT {
        public TheWorld() {
            super("The World", 5);
        }
    }

    public static class TheWorldP extends _TheWorldT {
        public TheWorldP() {
            super("The World+", 7);
        }
    }

    // Wheel of Fortune (Token) - 0 energy, Skill
    //   Effect: Discard your Hand. Draw 7 cards. Exhaust.
    //   Upgraded Effect: Discard your Hand. Draw 9 cards. Exhaust.
    private static abstract class _WheelOfFortuneT extends Card {
        private final int draws;

        public _WheelOfFortuneT(String cardName, int draws) {
            super(cardName, Card.SKILL, 0, Card.COMMON);
            this.draws = draws;
            exhaustWhenPlayed = true;
        }

        public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.discardHand(true);
            state.draw(draws);
            return GameActionCtx.PLAY_CARD;
        }
    }

    public static class WheelOfFortune extends _WheelOfFortuneT {
        public WheelOfFortune() {
            super("Wheel of Fortune", 7);
        }
    }

    public static class WheelOfFortuneP extends _WheelOfFortuneT {
        public WheelOfFortuneP() {
            super("Wheel of Fortune+", 9);
        }
    }

}
