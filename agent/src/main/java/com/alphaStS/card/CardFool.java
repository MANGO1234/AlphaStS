package com.alphaStS.card;

import com.alphaStS.GameState;
import com.alphaStS.PlayerBuff;
import com.alphaStS.enums.DebuffType;
import com.alphaStS.gameAction.GameActionCtx;

public class CardFool {
    public static boolean hasArrow(GameState state) {
        return state.properties.arrowCounterIdx >= 0 && state.getCounterForRead()[state.properties.arrowCounterIdx] > 0;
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

    // TODO: Deep Stretch (Common) - 1 energy, Skill
    //   Effect: Gain 7 Stretch. Draw 1 card.
    //   Upgraded Effect: Gain 10 Stretch. Draw 1 card.

    // TODO: Heavy Shot (Common) - 2 energy, Attack
    //   Effect: Shoot an Arrow to deal 20 damage. Aim affects this card 2 times.
    //   Upgraded Effect: Shoot an Arrow to deal 25 damage. Aim affects this card 2 times.

    // TODO: Jest (Common) - 2 energy, Skill
    //   Effect: Gain 14 Block. Add 1 Sadness into your Hand.
    //   Upgraded Effect: Gain 18 Block. Add 1 Sadness into your Hand.

    // TODO: Ki Chant (Common) - 1 energy, Skill
    //   Effect: Look at the top 3 cards of your Draw Pile. Choose 1 to add to your Hand and discard the rest.
    //   Upgraded Effect: Look at the top 4 cards of your Draw Pile. Choose 1 to add to your Hand and discard the rest.

    // TODO: Ki Hop (Common) - 1 energy, Attack
    //   Effect: Deal 7 damage. If the enemy is Impaled, draw 2 cards.
    //   Upgraded Effect: Deal 8 damage. If the enemy is Impaled, draw 3 cards.

    // TODO: Ki Whip (Common) - 1 energy, Attack
    //   Effect: Deal 5 damage. Next turn, gain 2 energy.
    //   Upgraded Effect: Deal 6 damage. Next turn, gain 3 energy.

    // TODO: Mourning Blow (Common) - 0 energy, Attack
    //   Effect: Deal 10 damage. Transform this into Sadness and return it to your Hand.
    //   Upgraded Effect: Deal 15 damage. Transform this into Sadness and return it to your Hand.

    // TODO: Nock (Common) - 0 energy, Skill
    //   Effect: Gain 5 Aim.
    //   Upgraded Effect: Gain 7 Aim.

    // TODO: Quick Shot (Common) - 0 energy, Attack
    //   Effect: Shoot an Arrow to deal 10 damage.
    //   Upgraded Effect: Shoot an Arrow to deal 13 damage.

    // TODO: Rain Shot (Common) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 12 damage. Damage ALL other enemies equal to the damage dealt.
    //   Upgraded Effect: Shoot an Arrow to deal 15 damage. Damage ALL other enemies equal to the damage dealt.

    // TODO: Recall (Common) - 1 energy, Skill
    //   Effect: If the enemy is Impaled, Dislodge and put a card from your Discard Pile on top of your Draw Pile.
    //   Upgraded Effect (0 energy): If the enemy is Impaled, Dislodge and put a card from your Discard Pile on top of your Draw Pile.

    // TODO: Sorrowful Strike (Common) - 1 energy, Attack
    //   Effect: Deal 13 damage. Add 2 Sadness into your Hand.
    //   Upgraded Effect: Deal 17 damage. Add 2 Sadness into your Hand.

    // TODO: Wah Hammer (Common) - 1 energy, Attack
    //   Effect: Deal 9 damage. Deals double damage to Impaled enemies.
    //   Upgraded Effect: Deal 12 damage. Deals double damage to Impaled enemies.

    // TODO: Wah Sweep (Common) - 1 energy, Attack
    //   Effect: Deal 8 damage to ALL enemies.
    //   Upgraded Effect: Deal 11 damage to ALL enemies.

    // TODO: Wah Touch (Common) - 1 energy, Attack
    //   Effect: Deal 6 damage. Apply 1 Vulnerable.
    //   Upgraded Effect: Deal 8 damage. Apply 2 Vulnerable.

    // **************************************************************************************************
    // ********************************************* Uncommon *******************************************
    // **************************************************************************************************

    // TODO: All Is Well (Uncommon) - 1 energy, Power
    //   Effect: Whenever you create a Sadness, gain 4 Block.
    //   Upgraded Effect: Whenever you create a Sadness, gain 5 Block.

    // TODO: Anguish (Uncommon) - 1 energy, Attack
    //   Effect: Deal 6 damage. Deals 6 additional damage for each Sadness you have created this combat.
    //   Upgraded Effect: Deal 7 damage. Deals 7 additional damage for each Sadness you have created this combat.

    // TODO: Archery (Uncommon) - 1 energy, Power
    //   Effect: At the start of your turn, gain 4 Aim.
    //   Upgraded Effect: At the start of your turn, gain 5 Aim.

    // TODO: Blossom Shot (Uncommon) - 2 energy, Attack
    //   Effect: Shoot an Arrow to deal 11 damage and gain Stretch equal to the damage dealt.
    //   Upgraded Effect: Shoot an Arrow to deal 14 damage and gain Stretch equal to the damage dealt.

    // TODO: Blot out the Sky (Uncommon) - 1 energy, Skill
    //   Effect: Add a random card that can Shoot into your Hand. It's free to play this turn. Exhaust.
    //   Upgraded Effect (0 energy): Add a random card that can Shoot into your Hand. It's free to play this turn. Exhaust.

    // TODO: Brace (Uncommon) - X energy, Skill
    //   Effect: Gain 8 Aim X times.
    //   Upgraded Effect: Gain 11 Aim X times.

    // TODO: Cho Ki (Uncommon) - 1 energy, Skill
    //   Effect: Gain 8 Block. Regain any spent Stretch.
    //   Upgraded Effect: Gain 11 Block. Regain any spent Stretch.

    // TODO: Cho Limbs (Uncommon) - 2 energy, Skill
    //   Effect: Gain 5 Block twice. Costs 2 less energy if you have a Wah Melody or Ki Melody.
    //   Upgraded Effect: Gain 7 Block twice. Costs 2 less energy if you have a Wah Melody or Ki Melody.

    // No need to implement Compost: Multiplayer

    // TODO: Dislike You (Uncommon) - 1 energy, Attack
    //   Effect: Deal 8 damage. The enemy takes 50% additional damage from Shots this turn.
    //   Upgraded Effect: Deal 9 damage. The enemy takes 75% additional damage from Shots this turn.

    // No need to implement Enrapture: Multiplayer

    // TODO: Epic Retrieval (Uncommon) - 2 energy, Attack
    //   Effect: Deal 15 damage. If this Dislodges an Arrow, gain 3 energy.
    //   Upgraded Effect: Deal 20 damage. If this Dislodges an Arrow, gain 4 energy.

    // TODO: Growth (Uncommon) - 1 energy, Skill
    //   Effect: Exhaust ALL Sadness in your Hand. Gain 4 Stretch for each card Exhausted.
    //   Upgraded Effect: Exhaust ALL Sadness in your Hand. Gain 6 Stretch for each card Exhausted.

    // TODO: Harmonic Shield (Uncommon) - 1 energy, Skill
    //   Effect: Gain 5 Block for each Melody you have.
    //   Upgraded Effect: Gain 7 Block for each Melody you have.

    // TODO: Hidden Roots (Uncommon) - 1 energy, Power
    //   Effect: At the start of your turn, gain 3 Stretch.
    //   Upgraded Effect: At the start of your turn, gain 4 Stretch.

    // TODO: Hobbling Shot (Uncommon) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 13 damage and apply 1 Weak and Vulnerable.
    //   Upgraded Effect: Shoot an Arrow to deal 14 damage and apply 2 Weak and Vulnerable.

    // TODO: Ki Rest (Uncommon) - 2 energy, Skill
    //   Effect: Next turn, gain 5 energy. If you have a Wah Melody or Cho Melody, Retain your Hand this turn.
    //   Upgraded Effect: Next turn, gain 6 energy. If you have a Wah Melody or Cho Melody, Retain your Hand this turn.

    // TODO: Locked In (Uncommon) - 1 energy, Skill
    //   Effect: Put a card that can Shoot from your Draw Pile into your Hand.
    //   Upgraded Effect (0 energy): Put a card that can Shoot from your Draw Pile into your Hand.

    // TODO: Motif (Uncommon) - 2 energy, Power
    //   Effect: Whenever you gain a Melody, draw 1 card.
    //   Upgraded Effect (1 energy): Whenever you gain a Melody, draw 1 card.

    // TODO: Punch of Joy (Uncommon) - 2 energy, Attack
    //   Effect: Deal 13 damage. Transform 1 random Sadness in your Hand into Joy.
    //   Upgraded Effect: Deal 17 damage. Transform 1 random Sadness in your Hand into Joy.

    // TODO: Rapid Shot (Uncommon) - 1 energy, Attack
    //   Effect: Shoot an Arrow to deal 3 damage 3 times.
    //   Upgraded Effect: Shoot an Arrow to deal 3 damage 4 times.

    // TODO: Rhythm Strike (Uncommon) - 0 energy, Attack
    //   Effect: Deal 4 damage. Hits an additional time for each Melody you have.
    //   Upgraded Effect: Deal 5 damage. Hits an additional time for each Melody you have.

    // TODO: Rummage (Uncommon) - 1 energy, Skill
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
