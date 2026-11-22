package com.alphaStS;

import com.alphaStS.enemy.PredefinedEncounter;
import com.alphaStS.eventHandler.GameEventHandler;

public class CombatExtraReward {
    public enum CombatExtraRewardType {
        GOLD_REWARD,
        GOLD_LOSS_REWARD
    }

    private double[] rewardScaling = new double[CombatExtraRewardType.values().length];

    public void setExtraReward(CombatExtraRewardType rewardType, double scaling) {
        double currentScaling = rewardScaling[rewardType.ordinal()];
        if (currentScaling != 0 && currentScaling != scaling) {
            throw new IllegalArgumentException("Conflicting combat extra reward scaling for " + rewardType);
        }
        rewardScaling[rewardType.ordinal()] = scaling;
    }

    public double getExtraReward(CombatExtraRewardType rewardType) {
        return rewardScaling[rewardType.ordinal()];
    }

    public void gamePropertiesSetup(GameState state, GameStateBuilder builder) {
        boolean hasGoldReward = state.properties.anyEntityProperty.possibleCombatRewards.contains(CombatExtraRewardType.GOLD_REWARD)
                || state.properties.anyEntityProperty.possibleCombatRewards.contains(CombatExtraRewardType.GOLD_LOSS_REWARD);
        if (hasGoldReward || state.properties.anyEntityProperty.needToKeepTrackOfGold) {
            if (hasGoldReward && builder.getGoldGainRewardRatio() > 0) {
                setExtraReward(CombatExtraRewardType.GOLD_REWARD, 1.0 / builder.getGoldGainRewardRatio());
            }
            int startGold = builder.getStartOfCombatGold();
            if (startGold < 0 && !hasGoldReward) {
                startGold = 0;
            }
            setupGoldTracking(state, startGold, hasGoldReward);
        }
    }

    private void setupGoldTracking(GameState state, int startOfCombatGold, boolean hasGoldReward) {
        if (startOfCombatGold < 0) {
            throw new IllegalStateException("Gold rewards require setStartOfCombatGold");
        }
        if (hasGoldReward) {
            double healthRewardRatio = getExtraReward(CombatExtraRewardType.GOLD_REWARD);
            state.properties.addExtraTrainingTarget("GoldReward", new GameProperties.TrainingTargetRegistrant() {
                @Override public void setVExtraIdx(GameProperties properties, int idx) {
                    properties.goldRewardVExtraIdx = idx;
                }
            }, new TrainingTarget() {
                @Override public void fillVArray(GameState state, VArray v, int isTerminal) {
                    if (isTerminal > 0) {
                        v.setVExtra(state.properties.goldRewardVExtraIdx, getCurrentGoldReward(state) / 100.0);
                    } else if (isTerminal == 0) {
                        double vGold = clampGoldRewardPrediction(state, state.getVExtra(state.properties.goldRewardVExtraIdx));
                        v.setVExtra(state.properties.goldRewardVExtraIdx, vGold);
                    }
                }

                @Override public void updateQValues(GameState state, VArray v) {
                    if (!state.isEncounter(PredefinedEncounter.CORRUPT_HEART)) {
                        double vGold = clampGoldRewardPrediction(state, v.getVExtra(state.properties.goldRewardVExtraIdx));
                        v.add(GameState.V_HEALTH_IDX, 100 * Math.max(0, vGold) * healthRewardRatio / state.getPlayerForRead().getMaxHealth());
                    }
                }
            });
        }
        state.properties.registerCounter("CurrentGold", new GameProperties.CounterRegistrant() {
            @Override public void setCounterIdx(GameProperties gp, int idx) { gp.currentGoldCounterIdx = idx; }
            @Override public int getCounterIdx(GameProperties gp) { return gp.currentGoldCounterIdx; }
        }, new GameProperties.NetworkInputHandler() {
            @Override public int addToInput(GameState state, float[] input, int idx) {
                input[idx] = getCurrentGoldReward(state) / 100.0f;
                return idx + 1;
            }

            @Override public int getInputLenDelta() {
                return 1;
            }
        }, true);
        state.properties.registerCounter("StartOfCombatGold", new GameProperties.CounterRegistrant() {
            @Override public void setCounterIdx(GameProperties gp, int idx) { gp.startOfCombatGoldCounterIdx = idx; }
            @Override public int getCounterIdx(GameProperties gp) { return gp.startOfCombatGoldCounterIdx; }
        }, null, true);
        if (state.properties.anyEntityProperty.needToKeepTrackOfGold) {
            state.properties.addNNInputHandler("CurrentGoldBalance", new GameProperties.NetworkInputHandler() {
                @Override public int addToInput(GameState state, float[] input, int idx) {
                    input[idx] = state.getCounterForRead()[state.properties.currentGoldCounterIdx] / 100.0f;
                    return idx + 1;
                }

                @Override public int getInputLenDelta() {
                    return 1;
                }
            });
        }
        state.properties.addStartOfBattleHandler("GoldTracking", new GameEventHandler() {
            @Override public void handle(GameState state) {
                state.getCounterForWrite()[state.properties.startOfCombatGoldCounterIdx] = startOfCombatGold;
                if (state.isFirstEncounter()) {
                    state.getCounterForWrite()[state.properties.currentGoldCounterIdx] = startOfCombatGold;
                }
            }
        });
    }

    static double clampGoldRewardPrediction(GameState state, double value) {
        int minGoldReward = 0;
        if (state.getNonExhaustCount("Debt") > 0) {
            minGoldReward = -state.getCounterForRead()[state.properties.startOfCombatGoldCounterIdx];
        }
        int maxGoldReward = getCurrentGoldReward(state) + getMaxPossibleGoldReward(state, true);
        return Math.max(minGoldReward / 100.0, Math.min(maxGoldReward / 100.0, value));
    }

    public static int getCurrentGoldReward(GameState state) {
        return state.getCounterForRead()[state.properties.currentGoldCounterIdx] - state.getCounterForRead()[state.properties.startOfCombatGoldCounterIdx];
    }

    public static int getMaxPossibleGoldReward(GameState state, boolean checkEndOfGame) {
        if (state.properties.currentGoldCounterIdx < 0) {
            return 0;
        }
        if (checkEndOfGame && state.isTerminal() != 0) {
            return 0;
        }
        return getMaxPossibleGoldRewardRemaining(state);
    }

    public static int getMaxPossibleGoldRewardRemaining(GameState state) {
        return getMaxPossibleHandOfGreedRemaining(state, false)
                + 40 * state.getNonExhaustCount("Royalties")
                + 30 * state.getNonExhaustCount("Wish")
                + 30 * state.getNonExhaustCount("I Wish For Gold");
    }

    public static int getMaxPossibleHandOfGreedRemaining(GameState state, boolean checkEndOfGame) {
        if (state.properties.currentGoldCounterIdx < 0) {
            return 0;
        }
        if (checkEndOfGame && state.isTerminal() != 0) {
            return 0;
        }
        int nonUpgrade = state.getNonExhaustCount("Hand of Greed");
        boolean canUpgrade = false; // todo
        if (!canUpgrade) {
            int upgrade = state.getNonExhaustCount("Hand of Greed+");
            if (upgrade > 0) {
                canUpgrade = true;
            }
        }
        if (nonUpgrade == 0) {
            return 0;
        }
        return canUpgrade ? 25 * state.enemiesAlive : 20 * state.enemiesAlive;
    }
}
