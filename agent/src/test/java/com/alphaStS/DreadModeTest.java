package com.alphaStS;

import com.alphaStS.card.CardOther2;
import com.alphaStS.enemy.Enemy;
import com.alphaStS.enemy.EnemyGlory;
import com.alphaStS.enemy.EnemyHive;
import com.alphaStS.enemy.EnemyOvergrowth;
import com.alphaStS.enemy.EnemyUnderdock;
import com.alphaStS.enemy.PredefinedEncounter;
import com.alphaStS.entity.Relic2;
import com.alphaStS.player.Player;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class DreadModeTest {
    private GameState state(PredefinedEncounter encounter, boolean dread) {
        var builder = new GameStateBuilder();
        builder.setPlayer(new Player(100, 100));
        if (dread) {
            builder.addRelic(new Relic2.DreadMode());
        }
        builder.addEnemyEncounter(encounter);
        var state = new GameState(builder);
        state.properties.enemiesEncounters.get(0).startFight(state);
        state.properties.enemyHealthRandomization.randomize(state);
        return state;
    }

    private GameState state(Enemy enemy, boolean dread) {
        var builder = new GameStateBuilder();
        builder.setPlayer(new Player(100, 100));
        if (dread) {
            builder.addRelic(new Relic2.DreadMode());
        }
        builder.addEnemyEncounter(enemy);
        var state = new GameState(builder);
        state.properties.enemiesEncounters.get(0).startFight(state);
        state.properties.enemyHealthRandomization.randomize(state);
        return state;
    }

    private Enemy enemy(GameState state, Class<? extends Enemy> type) {
        for (int i = 0; i < state.getEnemiesForRead().size(); i++) {
            if (type.isInstance(state.getEnemiesForRead().get(i))) {
                return state.getEnemiesForWrite().getForWrite(i);
            }
        }
        throw new AssertionError(type.getName());
    }

    @Test public void startingEnemiesUseDreadSetup() {
        var normalKin = state(PredefinedEncounter.THE_KIN, false);
        var dreadKin = state(PredefinedEncounter.THE_KIN, true);
        assertEquals(3, normalKin.enemiesAlive);
        assertEquals(4, dreadKin.enemiesAlive);

        assertEquals(9, enemy(state(new EnemyOvergrowth.Vantom(), false), EnemyOvergrowth.Vantom.class).getSlippery());
        assertEquals(11, enemy(state(new EnemyOvergrowth.Vantom(), true), EnemyOvergrowth.Vantom.class).getSlippery());

        var crab = state(PredefinedEncounter.KAISER_CRAB, true);
        for (Enemy claw : crab.getEnemiesForWrite().iterateOverAlive()) {
            assertEquals(14, claw.getPlating());
            assertEquals(14, claw.getBlock());
        }
    }

    @Test public void bossHealthAndDamageUseDreadValues() {
        assertEquals(292, enemy(state(new EnemyOvergrowth.CeremonialBeast(), true), EnemyOvergrowth.CeremonialBeast.class).getHealth());
        assertEquals(255, enemy(state(PredefinedEncounter.LAGAVULIN_MATRIARCH, true), EnemyUnderdock.LagavulinMatriarch.class).getHealth());
        assertEquals(361, enemy(state(PredefinedEncounter.THE_INSATIABLE, true), EnemyHive.TheInsatiable.class).getHealth());

        var normal = state(PredefinedEncounter.KAISER_CRAB, false);
        var dread = state(PredefinedEncounter.KAISER_CRAB, true);
        var normalRocket = enemy(normal, EnemyHive.Rocket.class);
        var dreadRocket = enemy(dread, EnemyHive.Rocket.class);
        assertEquals("Attack 35", normalRocket.getMoveString(normal, EnemyHive.Rocket.LASER));
        assertEquals("Attack 40", dreadRocket.getMoveString(dread, EnemyHive.Rocket.LASER));
    }

    @Test public void ceremonialBeastGainsRitualAfterPlowThreshold() {
        var normal = state(new EnemyOvergrowth.CeremonialBeast(), false);
        var dread = state(new EnemyOvergrowth.CeremonialBeast(), true);
        var normalBeast = enemy(normal, EnemyOvergrowth.CeremonialBeast.class);
        var dreadBeast = enemy(dread, EnemyOvergrowth.CeremonialBeast.class);
        normalBeast.setHealth(161);
        dreadBeast.setHealth(161);
        normalBeast.damage(1, normal);
        dreadBeast.damage(1, dread);
        for (var handler : normal.properties.startOfTurnHandlers) {
            handler.handle(normal);
        }
        for (var handler : dread.properties.startOfTurnHandlers) {
            handler.handle(dread);
        }
        assertEquals(0, normalBeast.getStrength());
        assertEquals(2, dreadBeast.getStrength());
    }

    @Test public void queenCombinesOpeningEffectsOnlyInDreadMode() {
        var normal = state(PredefinedEncounter.QUEEN, false);
        var dread = state(PredefinedEncounter.QUEEN, true);
        var normalQueen = enemy(normal, EnemyGlory.Queen.class);
        var dreadQueen = enemy(dread, EnemyGlory.Queen.class);
        normalQueen.setMove(EnemyGlory.Queen.PUPPET_STRINGS);
        dreadQueen.setMove(EnemyGlory.Queen.PUPPET_STRINGS);
        normalQueen.doMove(normal, normalQueen);
        dreadQueen.doMove(dread, dreadQueen);
        assertEquals(0, normal.getPlayerForRead().getFrail());
        assertEquals(99, dread.getPlayerForRead().getFrail());
        dreadQueen.nextMove(dread, dread.getSearchRandomGen());
        assertEquals(EnemyGlory.Queen.BURN_BRIGHT_FOR_ME, dreadQueen.getMove());
    }

    @Test public void knowledgeAndSandpitUseDreadValues() {
        var normalKnowledge = state(PredefinedEncounter.KNOWLEDGE_DEMON, false);
        var dreadKnowledge = state(PredefinedEncounter.KNOWLEDGE_DEMON, true);
        assertEquals(5, EnemyHive.KnowledgeDemon.getCurseOfKnowledgeDamage(normalKnowledge));
        assertEquals(7, EnemyHive.KnowledgeDemon.getCurseOfKnowledgeDamage(dreadKnowledge));

        var normal = state(PredefinedEncounter.THE_INSATIABLE, false);
        var dread = state(PredefinedEncounter.THE_INSATIABLE, true);
        var normalBoss = enemy(normal, EnemyHive.TheInsatiable.class);
        var dreadBoss = enemy(dread, EnemyHive.TheInsatiable.class);
        normalBoss.setMove(EnemyHive.TheInsatiable.LIQUIFY_GROUND);
        dreadBoss.setMove(EnemyHive.TheInsatiable.LIQUIFY_GROUND);
        normalBoss.doMove(normal, normalBoss);
        dreadBoss.doMove(dread, dreadBoss);
        assertEquals(4, normal.getCounterForRead()[normal.properties.sandpitCounterIdx]);
        assertEquals(3, dread.getCounterForRead()[dread.properties.sandpitCounterIdx]);
    }

    @Test public void dreadModeRespectsScenarioSelection() {
        var builder = new GameStateBuilder();
        builder.setPlayer(new Player(100, 100));
        builder.addRelic(new Relic2.DreadMode().setPreBattleScenariosEnabled(0));
        builder.addEnemyEncounter(new EnemyOvergrowth.Vantom());
        var state = new GameState(builder);

        state.preBattleScenariosChosenIdx = 1;
        state.properties.enemiesEncounters.get(0).startFight(state);
        assertEquals(9, enemy(state, EnemyOvergrowth.Vantom.class).getSlippery());

        state.preBattleScenariosChosenIdx = 0;
        state.properties.enemiesEncounters.get(0).startFight(state);
        assertEquals(11, enemy(state, EnemyOvergrowth.Vantom.class).getSlippery());
    }

    @Test public void dreadStatusesGoToSpecifiedPiles() {
        var fysh = state(new EnemyUnderdock.SoulFysh(), true);
        var soulFysh = enemy(fysh, EnemyUnderdock.SoulFysh.class);
        soulFysh.setMove(EnemyUnderdock.SoulFysh.BECKON);
        soulFysh.doMove(fysh, soulFysh);
        int beckon = fysh.properties.findCardIndex(new CardOther2.Beckon());
        assertEquals(1, GameStateUtils.getCardCount(fysh.getDeckArrForRead(), fysh.deckArrLen, beckon));
        assertEquals(1, GameStateUtils.getCardCount(fysh.getDiscardArrForRead(), fysh.discardArrLen, beckon));
        assertEquals(1, GameStateUtils.getCardCount(fysh.getHandArrForRead(), fysh.handArrLen, beckon));

        var aeonglass = state(PredefinedEncounter.AEONGLASS, true);
        var boss = enemy(aeonglass, EnemyGlory.Aeonglass.class);
        boss.setMove(EnemyGlory.Aeonglass.INCREASING_INTENSITY);
        boss.doMove(aeonglass, boss);
        int wither = aeonglass.properties.findCardIndex(new CardOther2.Wither());
        assertEquals(3, GameStateUtils.getCardCount(aeonglass.getDeckArrForRead(), aeonglass.deckArrLen, wither));
        assertEquals(0, GameStateUtils.getCardCount(aeonglass.getDiscardArrForRead(), aeonglass.discardArrLen, wither));
    }
}
