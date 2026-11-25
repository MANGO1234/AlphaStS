package com.alphaStS.card;

import com.alphaStS.*;
import com.alphaStS.enemy.EnemyHive;
import com.alphaStS.eventHandler.GameEventHandler;
import com.alphaStS.gameAction.GameActionCtx;

import java.util.ArrayList;
import java.util.List;

public class CardOther2 {
    // **************************************************************************************************
    // ********************************************* Status *********************************************
    // **************************************************************************************************

    // Amnesia (Status) - Unplayable, Status
    //   Effect: This turn, draw 2 fewer cards and lose energy.
    //   No upgrade.
    public static class Amnesia extends Card {
        public Amnesia() {
            super("Amnesia", Card.STATUS, -1, Card.COMMON);
            exhaustWhenPlayed = true;
            select1OutOf3CardEffectCard = true;
            entityProperty.addPossibleBuff(PlayerBuff.AMNESIA);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.addBuff(PlayerBuff.AMNESIA);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Beckon (Status) - 1 energy, Status
    //   Effect: At the end of your turn, if this is in your Hand, lose 6 HP.
    public static class Beckon extends Card {
        public Beckon() {
            super("Beckon", Card.STATUS, 1, Card.COMMON);
            alwaysDiscard = true;
        }

        @Override public void onDiscardEndOfTurn(GameState state, int numCardsInHand) {
            state.doNonAttackDamageToPlayer(6, false, this);
        }
    }

    // Burn (Status) - Unplayable, Status
    //   Effect: Unplayable. At the end of your turn, if this is in your Hand, take 2 damage.
    public static class Burn extends CardOther.Burn {}

    // Dazed (Status) - Unplayable, Status
    //   Effect: Unplayable. Ethereal.
    public static class Dazed extends CardOther.Dazed {}

    // Debris (Status) - 1 energy, Status
    //   Effect: Exhaust.
    public static class Debris extends Card {
        public Debris() {
            super("Debris", Card.STATUS, 1, Card.COMMON);
            exhaustWhenPlayed = true;
        }
    }

    // Disintegration (Status) - Unplayable, Status
    //   Effect: At the end of your turn, take 6/7/8 damage.
    //   No upgrade.
    public static class Disintegration extends Card {
        public Disintegration() {
            super("Disintegration", Card.STATUS, -1, Card.COMMON);
            select1OutOf3CardEffectCard = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.properties.disintegrationCounterIdx >= 0) {
                state.getCounterForWrite()[state.properties.disintegrationCounterIdx] += EnemyHive.KnowledgeDemon.getCurseOfKnowledgeDamage(state);
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Disintegration", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 24.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.addEndOfTurnHandler("Disintegration", new GameEventHandler() {
                @Override public void handle(GameState state) {
                    if (state.getCounterForRead()[counterIdx] > 0) {
                        state.doNonAttackDamageToPlayer(state.getCounterForRead()[counterIdx], true, Disintegration.this);
                    }
                }
            });
        }

        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            super.setCounterIdx(gameProperties, idx);
            gameProperties.disintegrationCounterIdx = idx;
        }
    }

    // Frantic Escape (Status) - 1 energy, Status
    //   Effect: Get farther away. Increase Sandpit by 1. Increase the cost of this card by 1.
    public static class FranticEscape extends Card {
        public FranticEscape(int energyCost) {
            super(energyCost == 1 ? "Frantic Escape" : "Frantic Escape (" + energyCost + ")", Card.STATUS, energyCost, Card.COMMON);
        }

        public FranticEscape() {
            this(1);
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.properties.sandpitCounterIdx >= 0) {
                state.getCounterForWrite()[state.properties.sandpitCounterIdx]++;
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public List<Card> getPossibleGeneratedCards(GameProperties properties, List<Card> cards) {
            var generatedCards = new ArrayList<Card>();
            for (int i = 2; i <= properties.maxFranticEscapeEnergyCost; i++) {
                generatedCards.add(getPermCostIfPossible(i));
            }
            return generatedCards;
        }

        @Override public int onPlayTransformCardIdx(GameState state, int cardIdx) {
            var card = state.properties.cardDict[cardIdx];
            return card.realEnergyCost() >= state.properties.maxFranticEscapeEnergyCost
                    ? -1
                    : state.properties.findCardIndex(card.getPermCostIfPossible(card.realEnergyCost() + 1));
        }

        @Override public Card getPermCostIfPossible(int permCost) {
            if (permCost >= 0) {
                return new FranticEscape(permCost);
            }
            return super.getPermCostIfPossible(permCost);
        }
    }

    // Infection (Status) - Unplayable, Status
    //   Effect: Unplayable. At the end of your turn, if this is in your Hand, take 3 damage.
    public static class Infection extends Card {
        public Infection() {
            super("Infection", Card.STATUS, -1, Card.COMMON);
            alwaysDiscard = true;
        }

        @Override public void onDiscardEndOfTurn(GameState state, int numCardsInHand) {
            state.doNonAttackDamageToPlayer(3, true, this);
        }
    }

    // Mind Rot (Status) - Unplayable, Status
    //   Effect: Draw 1 fewer card each turn.
    public static class MindRot extends Card {
        public MindRot() {
            super("Mind Rot", Card.STATUS, -1, Card.COMMON);
            select1OutOf3CardEffectCard = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.properties.mindRotCounterIdx >= 0) {
                state.getCounterForWrite()[state.properties.mindRotCounterIdx]++;
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("MindRot", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 5.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
        }

        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            super.setCounterIdx(gameProperties, idx);
            gameProperties.mindRotCounterIdx = idx;
        }
    }

    // Slimed draws 1 card when played, unlike STS1 which only exhausts.

    // Sadness (Status) - Unplayable, Status
    //   Effect: Unplayable. Retain.
    //   No upgrade.
    public static class Sadness extends Card {
        public Sadness() {
            super("Sadness", Card.STATUS, -1, Card.COMMON);
            exhaustWhenPlayed = true;
            retain = true;
        }
    }

    // Slimed (Status) - 1 energy, Status
    //   Effect: Draw 1 card. Exhaust.
    public static class Slimed extends Card {
        public Slimed() {
            super("Slimed", Card.STATUS, 1, Card.COMMON);
            exhaustWhenPlayed = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.draw(1);
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Sloth (Status) - Unplayable, Status
    //   Effect: You cannot play more than 3 cards each turn.
    public static class Sloth extends Card {
        public Sloth() {
            super("Sloth", Card.STATUS, -1, Card.COMMON);
            select1OutOf3CardEffectCard = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            if (state.properties.slothCounterIdx >= 0) {
                state.getCounterForWrite()[state.properties.slothCounterIdx]++;
            }
            return GameActionCtx.PLAY_CARD;
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.registerCounter("Sloth", this, new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[counterIdx] / 3.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
            state.properties.registerCardsPlayedThisTurnCounter();
        }

        @Override public void setCounterIdx(GameProperties gameProperties, int idx) {
            super.setCounterIdx(gameProperties, idx);
            gameProperties.slothCounterIdx = idx;
        }
    }

    // Soot (Status) - Unplayable, Status
    //   Effect: Unplayable.
    public static class Soot extends Card {
        public Soot() {
            super("Soot", Card.STATUS, -1, Card.COMMON);
        }
    }

    // Toxic (Status) - 1 energy, Status
    //   Effect: At the end of your turn, if this is in your Hand, take 5 damage. Exhaust.
    public static class Toxic extends Card {
        public Toxic() {
            super("Toxic", Card.STATUS, 1, Card.COMMON);
            exhaustWhenPlayed = true;
            alwaysDiscard = true;
        }

        @Override public void onDiscardEndOfTurn(GameState state, int numCardsInHand) {
            state.doNonAttackDamageToPlayer(5, true, this);
        }
    }

    // Void (Status) - Unplayable, Status
    //   Effect: Unplayable. Ethereal. Whenever you draw this card, lose energy.
    public static class Void extends CardOther.Void {}

    // Waste Away (Status) - Unplayable, Status
    //   Effect: Gain 1 less energy per turn.
    public static class WasteAway extends Card {
        public WasteAway() {
            super("Waste Away", Card.STATUS, -1, Card.COMMON);
            select1OutOf3CardEffectCard = true;
            entityProperty.changeEnergyRefill = true;
        }

        @Override public GameActionCtx play(GameState state, int idx, int energyUsed, int starUsed) {
            state.energyRefill--;
            return GameActionCtx.PLAY_CARD;
        }
    }

    // Wound (Status) - Unplayable, Status
    //   Effect: Unplayable.
    public static class Wound extends CardOther.Wound {}

    public static class KnowledgeDemonChoice extends Card {
        public KnowledgeDemonChoice() {
            super("Knowledge Demon Choice", Card.STATUS, -1, Card.COMMON);
        }

        @Override public List<Card> getPossibleSelect1OutOf3Cards(GameProperties gameProperties) {
            return List.of(new Disintegration(), new MindRot(), new Sloth(), new WasteAway());
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.knowledgeDemonChoiceCardIdx = state.properties.findCardIndex(this);
        }
    }

    public static class KnowledgeDemonDominionChoice extends Card {
        public KnowledgeDemonDominionChoice() {
            super("Knowledge Demon Dominion Choice", Card.STATUS, -1, Card.COMMON);
        }

        @Override public List<Card> getPossibleSelect1OutOf3Cards(GameProperties gameProperties) {
            return List.of(new Sloth(), new Amnesia());
        }

        @Override public void gamePropertiesSetup(GameState state) {
            state.properties.knowledgeDemonDominionChoiceCardIdx = state.properties.findCardIndex(this);
        }
    }

    // Wither (Status) - Unplayable, Status
    //   Effect: Unplayable. At the end of your turn, if this is in your Hand, take 3 damage.
    //   Upgraded Effect: Unplayable. At the end of your turn, if this is in your Hand, take 6 damage.
    public static class Wither extends Card {
        public Wither() {
            super("Wither", Card.STATUS, -1, Card.COMMON);
            alwaysDiscard = true;
        }

        @Override public void onDiscardEndOfTurn(GameState state, int numCardsInHand) {
            int wither = state.properties.aeonglassWitherCounterIdx >= 0
                    ? state.getCounterForRead()[state.properties.aeonglassWitherCounterIdx] + 1
                    : 1;
            state.doNonAttackDamageToPlayer(3 * wither, true, this);
        }
    }

    // **************************************************************************************************
    // ********************************************* Curse  *********************************************
    // **************************************************************************************************

    // Ascender's Bane (Curse) - Unplayable, Curse
    //   Effect: Unplayable. Ethereal. Eternal.
    public static class AscendersBane extends CardOther.AscendersBane {}

    // Bad Luck (Curse) - Unplayable, Curse
    //   Effect: Unplayable. At the end of your turn, if this is in your Hand, lose 13 HP. Eternal.
    public static class BadLuck extends Card {
        public BadLuck() {
            super("Bad Luck", Card.CURSE, -1, Card.COMMON);
            exhaustWhenPlayed = true;
            alwaysDiscard = true;
        }

        @Override public void onDiscardEndOfTurn(GameState state, int numCardsInHand) {
            state.doNonAttackDamageToPlayer(13, false, this);
        }
    }

    // Clumsy (Curse) - Unplayable, Curse
    //   Effect: Unplayable. Ethereal.
    public static class Clumsy extends CardOther.Clumsy {}

    // Curse of the Bell (Curse) - Unplayable, Curse
    //   Effect: Unplayable. Eternal.
    public static class CurseOfTheBell extends CardOther.CurseOfTheBell {}

    // Decay (Curse) - Unplayable, Curse
    //   Effect: Unplayable. At the end of your turn, if this is in your Hand, take 2 damage.
    public static class Decay extends CardOther.Decay {}

    // Debt (Curse) - Unplayable, Curse
    //   Effect: Unplayable. At the end of your turn, if this is in your Hand, lose 10 Gold.
    //   No upgrade.
    public static class Debt extends Card {
        public Debt() {
            super("Debt", Card.CURSE, -1, Card.COMMON);
            exhaustWhenPlayed = true;
            alwaysDiscard = true;
            entityProperty.possibleCombatRewards.add(CombatExtraReward.CombatExtraRewardType.GOLD_LOSS_REWARD);
        }

        @Override public void onDiscardEndOfTurn(GameState state, int numCardsInHand) {
            int goldIdx = state.properties.currentGoldCounterIdx;
            state.getCounterForWrite()[goldIdx] = Math.max(0, state.getCounterForRead()[goldIdx] - 10);
        }
    }

    // Doubt (Curse) - Unplayable, Curse
    //   Effect: Unplayable. At the end of your turn, if this is in your Hand, gain 1 Weak.
    public static class Doubt extends CardOther.Doubt {}

    // Enthralled (Curse) - 2 energy, Curse
    //   Effect: If this is in your Hand, it must be played before other cards. Eternal.
    public static class Enthralled extends Card {
        public Enthralled() {
            super("Enthralled", Card.CURSE, 2, Card.COMMON);
        }
    }

    // Folly (Curse) - Unplayable, Curse
    //   Effect: Unplayable. Ethereal. Innate. Eternal.
    //   No upgrade.
    public static class Folly extends Card {
        public Folly() {
            super("Folly", Card.CURSE, -1, Card.COMMON);
            ethereal = true;
            exhaustWhenPlayed = true;
            innate = true;
        }
    }

    // Greed (Curse) - Unplayable, Curse
    //   Effect: Unplayable. Eternal.
    public static class Greed extends Card {
        public Greed() {
            super("Greed", Card.CURSE, -1, Card.COMMON);
            exhaustWhenPlayed = true;
        }
    }

    // Guilty (Curse) - Unplayable, Curse
    //   Effect: Unplayable. Removed from your Deck after 5 combats.
    public static class Guilty extends Card {
        public Guilty() {
            super("Guilty", Card.CURSE, -1, Card.COMMON);
        }
    }

    // Injury (Curse) - Unplayable, Curse
    //   Effect: Unplayable.
    public static class Injury extends CardOther.Injury {}

    // Normality (Curse) - Unplayable, Curse
    //   Effect: Unplayable. You cannot play more than 3 cards this turn.
    public static class Normality extends CardOther.Normality {}

    // Poor Sleep (Curse) - Unplayable, Curse
    //   Effect: Unplayable. Retain.
    public static class PoorSleep extends Card {
        public PoorSleep() {
            super("Poor Sleep", Card.CURSE, -1, Card.COMMON);
            exhaustWhenPlayed = true;
            retain = true;
        }
    }

    // Regret (Curse) - Unplayable, Curse
    //   Effect: Unplayable. At the end of your turn, if this is in your Hand, lose 1 HP for each card in your Hand.
    public static class Regret extends CardOther.Regret {}

    // Shame (Curse) - Unplayable, Curse
    //   Effect: Unplayable. At the end of your turn, if this is in your Hand, gain 1 Frail.
    public static class Shame extends CardOther.Shame {}

    // Spore Mind (Curse) - 1 energy, Curse
    //   Effect: Exhaust.
    public static class SporeMind extends Card {
        public SporeMind() {
            super("Spore Mind", Card.CURSE, 1, Card.COMMON);
            exhaustWhenPlayed = true;
        }
    }

    // Writhe (Curse) - Unplayable, Curse
    //   Effect: Unplayable. Innate.
    public static class Writhe extends CardOther.Writhe {}

    // **************************************************************************************************
    // ********************************************* Quest  *********************************************
    // **************************************************************************************************

    // Byrdonis Egg (Quest) - Unplayable, Quest
    //   Effect: Unplayable. Can be hatched at a Rest Site.
    public static class ByrdonisEgg extends Card {
        public ByrdonisEgg() {
            super("Byrdonis Egg", Card.QUEST, -1, Card.COMMON);
        }
    }

    // Dowsing (Quest) - Unplayable, Quest
    //   Effect: Unplayable. After entering 4 more? rooms, transforms into Abundance.
    //   No upgrade.
    public static class Dowsing extends Card {
        public Dowsing() {
            super("Dowsing", Card.CURSE, -1, Card.COMMON);
            exhaustWhenPlayed = true;
        }
    }

    // Lantern Key (Quest) - Unplayable, Quest
    //   Effect: Unplayable. Unlocks a special event in the next Act.
    public static class LanternKey extends Card {
        public LanternKey() {
            super("Lantern Key", Card.QUEST, -1, Card.COMMON);
        }
    }

    // Spoils Map (Quest) - Unplayable, Quest
    //   Effect: Unplayable. Marks a site of 600 extra Gold in the next Act.
    public static class SpoilsMap extends Card {
        public SpoilsMap() {
            super("Spoils Map", Card.QUEST, -1, Card.COMMON);
        }
    }
}
