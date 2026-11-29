package com.alphaStS.enemy;

import com.alphaStS.EntityProperty;
import com.alphaStS.GameProperties;
import com.alphaStS.GameState;
import com.alphaStS.GameStateUtils;
import com.alphaStS.card.Card;

import java.io.PrintStream;
import java.util.List;
import java.util.Objects;

public abstract class EnemyReadOnly implements GameProperties.TrainingTargetRegistrant {
    public static class EnemyProperties implements Cloneable {
        public int numOfMoves;
        public int maxHealth;
        public int origMaxHealth; // during randomization, property cloning can be set to change origHealth and hasBurningHealthBuff for that battle
        public int actNumber;
        protected boolean hasBurningHealthBuff = false;
        public boolean isElite = false;
        public boolean isBoss = false;
        public boolean isMinion = false;
        public EntityProperty entityProperty = new EntityProperty();
        public boolean canGainStrength = false;
        public boolean canBeStunned = false;
        public boolean canLoseStrengthEot = false;
        public boolean canLoseDexterityEot = false;
        public boolean canLoseFocusEot = false;
        public boolean canGainRegeneration = false;
        public boolean canHeal = false;
        public boolean canGainMetallicize = false;
        public boolean canGainPlating = false;
        public boolean canGainPlatedArmor = false;
        public boolean canGainBlock = false;
        public boolean hasBurningEliteBuff = false;
        public boolean hasArtifact = false;
        public boolean useLast2MovesForMoveSelection;
        public boolean isAct3;
        public boolean reactChangeEnemy;
        public int generatedCardIdx = -1; // when getPossibleGeneratedCards return 1 card, this is the card index for it
        public int[] generatedCardIdxes; // when getPossibleGeneratedCards returns non-empty list, this is the card indexes for each card in the order of the list
        public int[] generatedCardReverseIdxes; // given a cardIdx, return the index of it in generatedCardIdxes (-1 otherwise)

        public EnemyProperties(int numOfMoves, boolean useLast2MovesForMoveSelection) {
            this.numOfMoves = numOfMoves;
            this.useLast2MovesForMoveSelection = useLast2MovesForMoveSelection;
        }

        public void applyBurningEliteBuff() {
            hasBurningEliteBuff= true;
            canGainMetallicize = true;
            canGainRegeneration = true;
            maxHealth = (int) (maxHealth * 1.25);
        }

        public boolean hasBurningEliteBuff() {
            return hasBurningEliteBuff;
        }

        public EnemyProperties clone() {
            try {
                return (EnemyProperties) super.clone();
            } catch (CloneNotSupportedException e) {
                throw new RuntimeException(e);
            }
        }
    }

    public EnemyProperties properties;
    protected int health;
    protected int maxHealthInBattle;
    protected int block;
    protected int strength;
    protected int vulnerable;
    protected int weak;
    protected int artifact;
    protected int poison;
    protected int regeneration;
    protected int metallicize;
    protected int plating;
    protected int platedArmor;
    protected int loseStrengthEot;
    protected int corpseExplosion;
    protected int choke;
    protected int lockOn;
    protected int talkToTheHand;
    protected int mark;
    protected int doom;
    protected int debilitate;
    protected int sicEm;
    protected int hang;
    protected int doomPerCard;
    protected int powderedDemise;
    protected int beetleJuice;
    protected int conqueror;
    protected int dislikeYou;
    protected int hitByAttack;
    protected int impaled;
    protected int impaledProgress;
    protected int slippery;
    protected int move = -1;
    protected int lastMove = -1;
    int vExtraIdx = -1;
    public boolean startDead;

    public EnemyReadOnly startDead() {
        startDead = true;
        return this;
    }

    public boolean isStartDead(GameState state) {
        return startDead;
    }

    public boolean canSelfRevive(GameState state) {
        return false;
    }

    public void interactiveModePrint(GameState state, PrintStream out) {}

    public EnemyReadOnly(int health, int numOfMoves, boolean useLast2MovesForMoveSelection) {
        this.health = health;
        this.maxHealthInBattle = health;
        properties = new EnemyProperties(numOfMoves, useLast2MovesForMoveSelection);
        properties.maxHealth = health;
        properties.origMaxHealth = health;
    }

    public EnemyReadOnly(EnemyReadOnly other) {
        this.properties = other.properties;
        this.startDead = other.startDead;
    }

    public abstract void doMove(GameState state, EnemyReadOnly self);
    public abstract Enemy copy();
    public abstract String getMoveString(GameState state, int move);

    public void setupGeneratedCardIndexes(GameProperties gameProperties) {
        List<Card> possibleCards = getPossibleGeneratedCards(gameProperties, List.of(gameProperties.cardDict));
        var result = GameStateUtils.setupGeneratedCardIndexes(possibleCards, gameProperties);
        properties.generatedCardIdx = result.v1();
        properties.generatedCardIdxes = result.v2();
        properties.generatedCardReverseIdxes = result.v3();
    }

    public void setVExtraIdx(GameProperties gameProperties, int idx) {
        vExtraIdx = idx;
    }

    public void gamePropertiesSetup(GameState state) {}
    public List<Card> getPossibleGeneratedCards(GameProperties prop, List<Card> cards) { return List.of(); }
    public void react(GameState state, Card card) {}
    public int getNNInputLen(GameProperties prop) { return 0; }
    public String getNNInputDesc(GameProperties prop) { return null; }
    public int writeNNInput(GameProperties prop, float[] input, int idx) { return 0; }

    public String getMoveString(GameState state) {
        return getMoveString(state, this.move);
    }

    public String getLastMoveString(GameState state) {
        return getMoveString(state, this.lastMove);
    }

    public abstract String getName();

    protected void copyFieldsFrom(Enemy other) {
        properties = other.properties;
        health = other.health;
        maxHealthInBattle = other.maxHealthInBattle;
        block = other.block;
        strength = other.strength;
        vulnerable = other.vulnerable;
        weak = other.weak;
        artifact = other.artifact;
        poison = other.poison;
        impaled = other.impaled;
        impaledProgress = other.impaledProgress;
        slippery = other.slippery;
        loseStrengthEot = other.loseStrengthEot;
        regeneration = other.regeneration;
        metallicize = other.metallicize;
        plating = other.plating;
        platedArmor = other.platedArmor;
        corpseExplosion = other.corpseExplosion;
        choke = other.choke;
        lockOn = other.lockOn;
        talkToTheHand = other.talkToTheHand;
        mark = other.mark;
        doom = other.doom;
        debilitate = other.debilitate;
        sicEm = other.sicEm;
        hang = other.hang;
        doomPerCard = other.doomPerCard;
        powderedDemise = other.powderedDemise;
        beetleJuice = other.beetleJuice;
        conqueror = other.conqueror;
        dislikeYou = other.dislikeYou;
        hitByAttack = other.hitByAttack;
        move = other.move;
        lastMove = other.lastMove;
    }

    public int getHealth() {
        return health;
    }

    public int getMaxHealthInBattle() {
        return maxHealthInBattle;
    }

    public int getBlock() {
        return block;
    }

    public int getStrength() {
        return strength;
    }

    public int getSlippery() {
        return slippery;
    }

    public int getLoseStrengthEot() {
        return loseStrengthEot;
    }

    public int getHitByAttack() {
        return hitByAttack;
    }

    public int getImpaled() {
        return impaled;
    }

    public int getImpaledProgress() {
        return impaledProgress;
    }

    public int getVulnerable() {
        return vulnerable;
    }

    public int getWeak() {
        return weak;
    }

    public int getRegeneration() {
        return regeneration;
    }

    public int getMetallicize() {
        return metallicize;
    }

    public int getPlating() {
        return plating;
    }

    public int getPlatedArmor() {
        return platedArmor;
    }

    public int getArtifact() {
        return artifact;
    }

    public int getPoison() {
        return poison;
    }

    public int getCorpseExplosion() {
        return corpseExplosion;
    }

    public int getChoke() {
        return choke;
    }

    public int getLockOn() {
        return lockOn;
    }

    public int getTalkToTheHand() {
        return talkToTheHand;
    }

    public int getSicEm() {
        return sicEm;
    }

    public int getMark() {
        return mark;
    }

    public int getDoom() {
        return doom;
    }

    public int getDebilitate() {
        return debilitate;
    }

    public int getHang() {
        return hang;
    }

    public int getDoomPerCard() {
        return doomPerCard;
    }

    public int getPowderedDemise() {
        return powderedDemise;
    }

    public int getBeetleJuice() {
        return beetleJuice;
    }

    public int getConqueror() {
        return conqueror;
    }

    public int getDislikeYou() {
        return dislikeYou;
    }

    public int getDebuffsCount() {
        int count = 0;
        if (strength != 0) count++;
        if (vulnerable > 0) count++;
        if (weak > 0) count++;
        if (poison > 0) count++;
        if (regeneration > 0) count++;
        if (metallicize > 0) count++;
        if (plating > 0) count++;
        if (platedArmor > 0) count++;
        if (loseStrengthEot > 0) count++;
        if (corpseExplosion > 0) count++;
        if (choke > 0) count++;
        if (lockOn > 0) count++;
        if (talkToTheHand > 0) count++;
        if (mark > 0) count++;
        if (doom > 0) count++;
        if (debilitate > 0) count++;
        if (sicEm > 0) count++;
        if (hang > 0) count++;
        if (doomPerCard > 0) count++;
        if (powderedDemise > 0) count++;
        if (beetleJuice > 0) count++;
        if (conqueror > 0) count++;
        if (dislikeYou > 0) count++;
        return count;
    }

    public boolean hasBurningHealthBuff() {
        return properties.hasBurningHealthBuff;
    }

    public int getMove() {
        return move;
    }

    public int getLastMove() {
        return lastMove;
    }

    public boolean isAlive() {
        return health > 0;
    }

    public boolean isTargetable() {
        return health > 0;
    }

    public String toString(GameState state) {
        String str = this.getName() + "{hp=" + health;
        if (strength != 0) {
            str += ", str=" + strength;
        }
        if (loseStrengthEot != 0) {
            str += ", gainStrEot=" + -loseStrengthEot;
        }
        if (move >= 0) {
            if (state.properties.isRunicDomeEnabled(state)) {
                str += ", lastMove=" + getMoveString(state);
            } else {
                str += ", move=" + getMoveString(state);
            }
            if (properties.useLast2MovesForMoveSelection) {
                if (lastMove >= 0) {
                    str += " [prev=" + getLastMoveString(state) + "]";
                }
            }
        }
        if (block > 0) {
            str += ", block=" + block;
        }
        if (vulnerable > 0) {
            str += ", vuln=" + vulnerable;
        }
        if (weak > 0) {
            str += ", weak=" + weak;
        }
        if (artifact > 0) {
            str += ", art=" + artifact;
        }
        if (poison > 0) {
            str += ", poison=" + poison;
        }
        if (regeneration > 0) {
            str += ", regen=" + regeneration;
        }
        if (metallicize > 0) {
            str += ", metallicize=" + metallicize;
        }
        if (plating > 0) {
            str += ", plating=" + plating;
        }
        if (platedArmor > 0) {
            str += ", platedArmor=" + platedArmor;
        }
        if (corpseExplosion > 0) {
            str += ", corpseExplosion=" + corpseExplosion;
        }
        if (choke > 0) {
            str += ", choke=" + choke;
        }
        if (lockOn > 0) {
            str += ", lockOn=" + lockOn;
        }
        if (talkToTheHand > 0) {
            str += ", talkToTheHand=" + talkToTheHand;
        }
        if (mark > 0) {
            str += ", mark=" + mark;
        }
        if (doom > 0) {
            str += ", doom=" + doom;
        }
        if (debilitate > 0) {
            str += ", debilitate=" + debilitate;
        }
        if (sicEm > 0) {
            str += ", sicEm=" + sicEm;
        }
        if (conqueror > 0) {
            str += ", conqueror=" + conqueror;
        }
        if (dislikeYou > 0) {
            str += ", dislikeYou=" + dislikeYou;
        }
        if (slippery > 0) {
            str += ", slippery=" + slippery;
        }
        return str + '}';
    }

    public String toString() {
        String str = this.getName() + "{hp=" + health;
        if (strength != 0) {
            str += ", str=" + strength;
        }
        if (loseStrengthEot != 0) {
            str += ", gainStrEot=" + -loseStrengthEot;
        }
        if (move >= 0) {
            str += ", move=" + move;
        }
        if (block > 0) {
            str += ", block=" + block;
        }
        if (vulnerable > 0) {
            str += ", vuln=" + vulnerable;
        }
        if (weak > 0) {
            str += ", weak=" + weak;
        }
        if (artifact > 0) {
            str += ", art=" + artifact;
        }
        if (poison > 0) {
            str += ", poison=" + poison;
        }
        if (regeneration > 0) {
            str += ", regen=" + regeneration;
        }
        if (metallicize > 0) {
            str += ", metallicize=" + metallicize;
        }
        if (plating > 0) {
            str += ", plating=" + plating;
        }
        if (platedArmor > 0) {
            str += ", platedArmor=" + platedArmor;
        }
        if (corpseExplosion > 0) {
            str += ", corpseExplosion=" + corpseExplosion;
        }
        if (choke > 0) {
            str += ", choke=" + choke;
        }
        if (lockOn > 0) {
            str += ", lockOn=" + lockOn;
        }
        if (talkToTheHand > 0) {
            str += ", talkToTheHand=" + talkToTheHand;
        }
        if (mark > 0) {
            str += ", mark=" + mark;
        }
        if (doom > 0) {
            str += ", doom=" + doom;
        }
        if (sicEm > 0) {
            str += ", sicEm=" + sicEm;
        }
        if (hang > 0) {
            str += ", hang=" + hang;
        }
        if (doomPerCard > 0) {
            str += ", doomPerCard=" + doomPerCard;
        }
        if (powderedDemise > 0) {
            str += ", powderedDemise=" + powderedDemise;
        }
        if (beetleJuice > 0) {
            str += ", beetleJuice=" + beetleJuice;
        }
        if (conqueror > 0) {
            str += ", conqueror=" + conqueror;
        }
        if (dislikeYou > 0) {
            str += ", dislikeYou=" + dislikeYou;
        }
        return str + '}';
    }

    @Override public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        Enemy enemy = (Enemy) o;
        if (health == 0 && health == enemy.health) {
            return true;
        }
        return health == enemy.health && maxHealthInBattle == enemy.maxHealthInBattle && move == enemy.move && lastMove == enemy.lastMove && block == enemy.block &&
                strength == enemy.strength && vulnerable == enemy.vulnerable && weak == enemy.weak && artifact == enemy.artifact &&
                poison == enemy.poison && impaled == enemy.impaled && impaledProgress == enemy.impaledProgress && slippery == enemy.slippery && loseStrengthEot == enemy.loseStrengthEot && corpseExplosion == enemy.corpseExplosion &&
                choke == enemy.choke && lockOn == enemy.lockOn && talkToTheHand == enemy.talkToTheHand && mark == enemy.mark && doom == enemy.doom &&
                debilitate == enemy.debilitate && sicEm == enemy.sicEm && plating == enemy.plating && conqueror == enemy.conqueror && dislikeYou == enemy.dislikeYou;
    }

    @Override public int hashCode() {
        return Objects.hash(health, block, strength, vulnerable, weak, artifact, poison, impaled, impaledProgress, slippery, doom, debilitate, plating, conqueror, dislikeYou, move, lastMove);
    }
}
