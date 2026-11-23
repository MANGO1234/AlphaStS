package com.alphaStS.player;

import com.alphaStS.*;
import com.alphaStS.entity.Potion;
import com.alphaStS.enums.DebuffType;
import com.alphaStS.gameAction.GameActionCtx;

public class Player extends PlayerReadOnly {
    public Player(int health, int maxHealth, int inBattleMaxHealth) {
        super(health, maxHealth, inBattleMaxHealth);
    }

    public Player(int health, int maxHealth) {
        super(health, maxHealth);
    }

    public Player(Player other) {
        super(other);
    }

    public int damage(GameState state, int n) {
        int startHealth = health;
        int dmg = Math.max(0, n - block);
        if (dmg > 0 && state.properties.otsyHPCounterIdx >= 0 && state.getCounterForRead()[state.properties.otsyHPCounterIdx] > 0) {
            int absorbed = Math.min(state.getCounterForRead()[state.properties.otsyHPCounterIdx], dmg);
            state.getCounterForWrite()[state.properties.otsyHPCounterIdx] -= absorbed;
            for (var handler : state.properties.onOtsyLosesHPHandlers) {
                handler.handle(state, absorbed);
            }
            if (state.getCounterForRead()[state.properties.otsyHPCounterIdx] == 0) {
                state.getCounterForWrite()[state.properties.otsyMaxHPCounterIdx] = 0;
                for (var handler : state.properties.onOtsyDeathHandlers) {
                    handler.handle(state);
                }
            }
            dmg -= absorbed;
        }
        if (dmg <= 5 && dmg >= 2 && state.properties.torii != null && state.properties.torii.isRelicEnabledInScenario(state)) {
            dmg = 1;
        }
        if (dmg > 0 && state.properties.tungstenRod != null && state.properties.tungstenRod.isRelicEnabledInScenario(state)) {
            dmg -= 1;
        }
        if (dmg > 0 && state.properties.bufferCounterIdx >= 0 && state.getCounterForRead()[state.properties.bufferCounterIdx] > 0) {
            dmg = 0;
            state.getCounterForWrite()[state.properties.bufferCounterIdx]--;
        }
        if (state.properties.beatingRemnantCounterIdx >= 0 && state.properties.beatingRemnant != null && state.properties.beatingRemnant.isRelicEnabledInScenario(state)) {
            int hpLost = state.getCounterForRead()[state.properties.beatingRemnantCounterIdx];
            dmg = Math.max(0, Math.min(dmg, 20 - hpLost));
        }
        health -= dmg;
        block = Math.max(0, block - n);
        if (state.properties.platedArmorCounterIdx >= 0 && state.getCounterForRead()[state.properties.platedArmorCounterIdx] > 0 && dmg > 0) {
            state.getCounterForWrite()[state.properties.platedArmorCounterIdx]--;
        }
        if (health < 0) {
            health = 0;
        }
        int dmgDealt = startHealth - health;
        if (state.properties.beatingRemnantCounterIdx >= 0 && state.properties.beatingRemnant != null && state.properties.beatingRemnant.isRelicEnabledInScenario(state)) {
            state.getCounterForWrite()[state.properties.beatingRemnantCounterIdx] += dmgDealt;
        }
        if (health == 0) {
            tryReviveWithFairyInABottle(state);
        }
        if (dmgDealt > 0) {
            accumulatedDamage += dmgDealt;
        }
        return dmgDealt;
    }

    public int nonAttackDamage(GameState state, int n, boolean blockable) {
        int startHealth = health;
        if (blockable) {
            int dmg = Math.max(0, n - block);
            if (dmg > 0 && state.properties.tungstenRod != null && state.properties.tungstenRod.isRelicEnabledInScenario(state)) {
                dmg -= 1;
            }
            if (n > block && state.properties.bufferCounterIdx >= 0 && state.getCounterForRead()[state.properties.bufferCounterIdx] > 0) {
                dmg = 0;
                state.getCounterForWrite()[state.properties.bufferCounterIdx]--;
            }
            if (state.properties.beatingRemnantCounterIdx >= 0 && state.properties.beatingRemnant != null && state.properties.beatingRemnant.isRelicEnabledInScenario(state)) {
                int hpLost = state.getCounterForRead()[state.properties.beatingRemnantCounterIdx];
                dmg = Math.max(0, Math.min(dmg, 20 - hpLost));
            }
            health -= dmg;
            block = Math.max(0, block - n);
        } else {
            int dmg = n;
            if (dmg > 0 && state.properties.tungstenRod != null && state.properties.tungstenRod.isRelicEnabledInScenario(state)) {
                dmg -= 1;
            }
            if (dmg >= 0 && state.properties.bufferCounterIdx >= 0 && state.getCounterForRead()[state.properties.bufferCounterIdx] > 0) {
                dmg = 0;
                state.getCounterForWrite()[state.properties.bufferCounterIdx]--;
            }
            if (state.properties.beatingRemnantCounterIdx >= 0 && state.properties.beatingRemnant != null && state.properties.beatingRemnant.isRelicEnabledInScenario(state)) {
                int hpLost = state.getCounterForRead()[state.properties.beatingRemnantCounterIdx];
                dmg = Math.max(0, Math.min(dmg, 20 - hpLost));
            }
            health -= dmg;
        }
        if (health < 0) {
            health = 0;
        }
        int dmgDealt = startHealth - health;
        if (state.properties.beatingRemnantCounterIdx >= 0 && state.properties.beatingRemnant != null && state.properties.beatingRemnant.isRelicEnabledInScenario(state)) {
            state.getCounterForWrite()[state.properties.beatingRemnantCounterIdx] += dmgDealt;
        }
        if (health == 0) {
            tryReviveWithFairyInABottle(state);
        }
        if (dmgDealt > 0) {
            accumulatedDamage += dmgDealt;
        }
        return dmgDealt;
    }

    private void tryReviveWithFairyInABottle(GameState state) {
        for (int i = 0; i < state.properties.potions.size(); i++) {
            if (state.potionUsable(i) && state.properties.potions.get(i) instanceof Potion.FairyInABottle) {
                state.getPotionsStateForWrite()[i * 3] = 0;
                state.properties.potions.get(i).use(state, -1);
                break;
            }
        }
    }

    public void kill(GameState state, boolean tryRevive) {
        health = 0;
        if (tryRevive) {
            tryReviveWithFairyInABottle(state);
        }
    }

    public int heal(int n) {
        int healed = Math.min(n, getInBattleMaxHealth() - health);
        health += healed;
        return healed;
    }

    public int gainBlock(int n) {
        block += n;
        if (block > 999) {
            block = 999;
        }
        return n;
    }

    public int gainBlockNextTurn(int n, GameState state) {
        state.getCounterForWrite()[state.properties.blockNextTurnCounterIdx] += n;
        return n;
    }

    public int gainBlockNextNextTurn(int n, GameState state) {
        state.getCounterForWrite()[state.properties.blockNextNextTurnCounterIdx] += n;
        return n;
    }

    public void gainBlockNotFromCardPlay(int n, GameState state) {
        if (state.properties.shadowmeldCounterIdx >= 0) {
            n *= (1 + state.getCounterForRead()[state.properties.shadowmeldCounterIdx]);
        }
        block += n;
        if (block > 999) {
            block = 999;
        }
    }

    public void gainStrength(int n) {
        strength += n;
        strength = Math.min(999, Math.max(-999, strength));
    }

    public void gainDexterity(int n) {
        dexterity += n;
        dexterity = Math.min(999, Math.max(-999, dexterity));
    }

    public void applyDebuff(GameState state, DebuffType type, int n) {
        if (n == 0) {
            return;
        }
        if (state.properties.ginger != null && state.properties.ginger.isRelicEnabledInScenario(state) && type == DebuffType.WEAK) {
            return;
        } else if (state.properties.turnip != null && state.properties.turnip.isRelicEnabledInScenario(state) && type == DebuffType.FRAIL) {
            return;
        }
        if (artifact > 0) {
            artifact--;
            return;
        }
        // add 1 to some debuff so they don't get cleared after enemies do their move
        switch (type) {
        case VULNERABLE -> this.vulnerable += state.getActionCtx() == GameActionCtx.BEGIN_TURN && this.vulnerable == 0 ? n + 1 : n;
        case WEAK -> this.weak += state.getActionCtx() == GameActionCtx.BEGIN_TURN && this.weak == 0 ? n + 1 : n;
        case FRAIL -> this.frail += state.getActionCtx() == GameActionCtx.BEGIN_TURN && this.frail == 0 ? n + 1 : n;
        case LOSE_STRENGTH -> this.gainStrength(-n);
        case LOSE_DEXTERITY -> this.gainDexterity(-n);
        case LOSE_STRENGTH_EOT -> this.loseStrengthEot += n;
        case LOSE_THORN_EOT -> this.loseThornEot += n;
        case LOSE_DEXTERITY_EOT -> this.loseDexterityEot += n;
        case LOSE_FOCUS_EOT -> this.loseFocusEot += n;
        case LOSE_DEXTERITY_PER_TURN -> state.getCounterForWrite()[state.properties.loseDexterityPerTurnCounterIdx] += n;
        case NO_MORE_CARD_DRAW -> state.addBuff(PlayerBuff.NO_CARD_DRAW_FOR_THE_TURN);
        case ENTANGLED -> state.addBuff(PlayerBuff.ENTANGLED);
        case HEX -> state.addBuff(PlayerBuff.HEX);
        case SPECTRAL_KNIGHT_HEX -> state.addBuff(PlayerBuff.SPECTRAL_KNIGHT_HEX);
        case LOSE_FOCUS -> state.gainFocus(-n);
        case LOSE_FOCUS_PER_TURN -> state.getCounterForWrite()[state.properties.loseFocusPerTurnCounterIdx] += n;
        case LOSE_ENERGY_PER_TURN -> state.getCounterForWrite()[state.properties.loseEnergyPerTurnCounterIdx] += n;
        case CONSTRICTED -> state.getCounterForWrite()[state.properties.constrictedCounterIdx] += n;
        case DRAW_REDUCTION -> state.getCounterForWrite()[state.properties.drawReductionCounterIdx] += n;
        case NO_BLOCK_FROM_CARDS -> state.getCounterForWrite()[state.properties.noMoreBlockFromCardsCounterIdx] += n;
        case SNECKO -> state.getCounterForWrite()[state.properties.sneckoDebuffCounterIdx] = 1;
        case TENDER -> state.addBuff(PlayerBuff.TENDER);
        case DOOM -> state.getCounterForWrite()[state.properties.playerDoomCounterIdx] += n;
        case DOOM_PER_TURN -> state.getCounterForWrite()[state.properties.doomPerTurnCounterIdx] += n;
        }
    }

    public void preEndTurn(GameState state) {
        state.removeBuff(PlayerBuff.NO_CARD_DRAW_FOR_THE_TURN);
        if (weak > 0) {
            weak -= 1;
        }
        if (frail > 0) {
            frail -= 1;
        }
    }

    public void endTurn(GameState state) {
        if (vulnerable > 0) {
            vulnerable -= 1;
        }
        state.removeBuff(PlayerBuff.ENTANGLED);
        if (state.properties.noMoreBlockFromCardsCounterIdx >= 0 &&
                state.getCounterForRead()[state.properties.noMoreBlockFromCardsCounterIdx] > 0) {
            state.getCounterForWrite()[state.properties.noMoreBlockFromCardsCounterIdx]--;
        }
        if (loseStrengthEot > 0) {
            applyDebuff(state, DebuffType.LOSE_STRENGTH, loseStrengthEot);
        }
        if (loseThornEot > 0 && state.properties.hasCounter("Thorn")) {
            int thornCounterIdx = state.properties.getCounterIdx("Thorn");
            state.getCounterForWrite()[thornCounterIdx] = Math.max(0, state.getCounterForRead()[thornCounterIdx] - loseThornEot);
        }
        if (loseDexterityEot > 0) {
            applyDebuff(state, DebuffType.LOSE_DEXTERITY, loseDexterityEot);
        }
        if (loseFocusEot > 0) {
            state.gainFocus(-loseFocusEot);
        }
        loseStrengthEot = 0;
        loseThornEot = 0;
        loseDexterityEot = 0;
        loseFocusEot = 0;
        if (state.hasBuff(PlayerBuff.BARRICADE)) {
        } else if (state.properties.blurCounterIdx >= 0 && state.getCounterForRead()[state.properties.blurCounterIdx] > 0) {
            state.getCounterForWrite()[state.properties.blurCounterIdx]--;
        } else {
            int retained = 0;
            if (state.turnNum == 1 && state.properties.diamondDiadem != null
                    && state.properties.diamondDiadem.isRelicEnabledInScenario(state)) {
                retained = block;
            }
            if (state.properties.calipers != null && state.properties.calipers.isRelicEnabledInScenario(state)) {
                retained = Math.max(retained, Math.max(block - 15, 0));
            }
            if (state.properties.sturdyClamp != null && state.properties.sturdyClamp.isRelicEnabledInScenario(state)) {
                retained = Math.max(retained, Math.min(block, 10));
            }
            block = retained;
        }
    }

    public void gainArtifact(int n) {
        artifact += n;
    }

    public void setHealth(int hp) {
        health = hp;
    }

    public void setOrigHealth(int hp) {
        origHealth = hp;
        health = hp;
    }

    public void setInBattleMaxHealth(int maxHealth) {
        this.inBattleMaxHealth = maxHealth;
        this.health = Math.min(maxHealth, this.health);
    }

    public void setAccumulatedDamage(int health) {
        this.accumulatedDamage = health;
    }

    public void removeAllDebuffs(GameState state) {
        vulnerable = 0;
        weak = 0;
        frail = 0;
        state.removeBuff(PlayerBuff.NO_CARD_DRAW_FOR_THE_TURN);
        state.removeBuff(PlayerBuff.HEX);
        state.removeBuff(PlayerBuff.ENTANGLED);
        state.removeBuff(PlayerBuff.SPECTRAL_KNIGHT_HEX);
        loseStrengthEot = 0;
        loseThornEot = 0;
        loseDexterityEot = 0;
        loseFocusEot = 0;
        if (strength < 0) {
            strength = 0;
        }
        if (dexterity < 0) {
            dexterity = 0;
        }
        if (state.properties.noMoreBlockFromCardsCounterIdx >= 0) {
            state.getCounterForWrite()[state.properties.noMoreBlockFromCardsCounterIdx] = 0;
        }
        if (state.properties.loseDexterityPerTurnCounterIdx >= 0) {
            state.getCounterForWrite()[state.properties.loseDexterityPerTurnCounterIdx] = 0;
        }
        if (state.properties.loseFocusPerTurnCounterIdx >= 0) {
            state.getCounterForWrite()[state.properties.loseFocusPerTurnCounterIdx] = 0;
        }
        if (state.properties.constrictedCounterIdx >= 0) {
            state.getCounterForWrite()[state.properties.constrictedCounterIdx] = 0;
        }
        if (state.properties.drawReductionCounterIdx >= 0) {
            state.getCounterForWrite()[state.properties.drawReductionCounterIdx] = 0;
        }
        if (state.properties.sneckoDebuffCounterIdx >= 0) {
            state.getCounterForWrite()[state.properties.sneckoDebuffCounterIdx] = 0;
        }
    }
}
