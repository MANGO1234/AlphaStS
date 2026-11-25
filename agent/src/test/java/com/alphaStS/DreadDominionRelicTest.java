package com.alphaStS;

import com.alphaStS.card.CardOther2;
import com.alphaStS.enemy.Enemy;
import com.alphaStS.enemy.EnemyOvergrowth;
import com.alphaStS.enemy.EnemyUnderdock;
import com.alphaStS.entity.Relic;
import com.alphaStS.entity.Relic2;
import com.alphaStS.player.Player;
import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class DreadDominionRelicTest {
    private GameState state(Relic relic, Enemy enemy) {
        var builder = new GameStateBuilder();
        builder.setPlayer(new Player(40, 40));
        if (relic != null) builder.addRelic(relic);
        builder.addEnemyEncounter(enemy);
        return new GameState(builder);
    }

    private void startBattle(GameState state) {
        for (var handler : state.properties.startOfBattleHandlers) {
            handler.handle(state);
        }
    }

    @Test public void kinAppliesBothDebuffs() {
        var state = state(new Relic2.DreadTheKinDominionRelic(), new EnemyUnderdock.Toadpole());
        startBattle(state);
        assertEquals(2, state.getPlayerForRead().getWeak());
        assertEquals(2, state.getPlayerForRead().getFrail());
    }

    @Test public void ceremonialBeastStrengthStartsOnTurnOne() {
        var state = state(new Relic2.DreadCeremonialBeastDominionRelic(), new EnemyUnderdock.Toadpole());
        state.turnNum = 1;
        for (var handler : state.properties.startOfTurnHandlers) handler.handle(state);
        assertEquals(1, state.getEnemiesForRead().get(0).getStrength());
    }

    @Test public void vantomSlipperyLimitsDamageAndIsCopied() {
        var baseline = state(null, new EnemyUnderdock.Toadpole());
        var state = state(new Relic2.DreadVantomDominionRelic(), new EnemyUnderdock.Toadpole());
        assertEquals(baseline.properties.inputLen + 1, state.properties.inputLen);
        startBattle(state);
        var enemy = state.getEnemiesForWrite().getForWrite(0);
        assertEquals(1, enemy.getSlippery());
        assertEquals(1, enemy.damage(10, state));
        assertEquals(0, enemy.copy().getSlippery());
    }

    @Test public void vantomGivesElitesTwoSlippery() {
        var state = state(new Relic2.DreadVantomDominionRelic(), new EnemyOvergrowth.BygoneEffigy());
        startBattle(state);
        assertEquals(2, state.getEnemiesForRead().get(0).getSlippery());
    }

    @Test public void waterfallGiantExplodesOnDeath() {
        var state = state(new Relic2.DreadWaterfallGiantDominionRelic(), new EnemyUnderdock.Toadpole());
        state.killEnemy(0, true);
        assertEquals(37, state.getPlayerForRead().getHealth());
        var eliteState = state(new Relic2.DreadWaterfallGiantDominionRelic(), new EnemyUnderdock.SkulkingColony());
        eliteState.killEnemy(0, true);
        assertEquals(33, eliteState.getPlayerForRead().getHealth());
    }

    @Test public void soulFyshAddsBeckonToDrawPile() {
        var state = state(new Relic2.DreadSoulFyshDominionRelic(), new EnemyUnderdock.Toadpole());
        startBattle(state);
        int beckonIdx = state.properties.findCardIndex(new CardOther2.Beckon());
        assertEquals(1, GameStateUtils.getCardCount(state.getDeckArrForRead(), state.deckArrLen, beckonIdx));
    }

    @Test public void lagavulinMatriarchDebuffsOnlyAtFirstTurnEnd() {
        var state = state(new Relic2.DreadLagavulinMatriarchDominionRelic(), new EnemyUnderdock.Toadpole());
        state.turnNum = 1;
        for (var handler : state.properties.endOfTurnHandlers) handler.handle(state);
        assertEquals(-1, state.getPlayerForRead().getStrength());
        assertEquals(-1, state.getPlayerForRead().getDexterity());
        state.turnNum = 2;
        for (var handler : state.properties.endOfTurnHandlers) handler.handle(state);
        assertEquals(-1, state.getPlayerForRead().getStrength());
    }
}
