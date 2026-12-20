package dev.granite.graniteskills.common.mana;

import dev.granite.graniteskills.api.mana.ManaAbility;

public class ManaAbilityData {

    private final ManaAbility manaAbility;
    private int cooldown;
    private boolean ready;
    private boolean activated;
    /** Ticks remaining while {@link #activated}; decremented by {@code FabricTimerCountdown}. */
    private int activeTicksRemaining;
    /** Ticks remaining in the pre-use ready stance; decremented by {@code FabricTimerCountdown}. */
    private int readyTicksRemaining;
    private int errorTimer;

    public ManaAbilityData(ManaAbility manaAbility) {
        this.manaAbility = manaAbility;
    }

    public ManaAbility getManaAbility() {
        return manaAbility;
    }

    public int getCooldown() {
        return cooldown;
    }

    public void setCooldown(int cooldown) {
        this.cooldown = cooldown;
    }

    public boolean isReady() {
        return ready;
    }

    public void setReady(boolean ready) {
        this.ready = ready;
        if (!ready) {
            this.readyTicksRemaining = 0;
        }
    }

    public int getReadyTicksRemaining() {
        return readyTicksRemaining;
    }

    public void setReadyTicksRemaining(int readyTicksRemaining) {
        this.readyTicksRemaining = Math.max(0, readyTicksRemaining);
    }

    public boolean isActivated() {
        return activated;
    }

    public void setActivated(boolean activated) {
        this.activated = activated;
        if (!activated) {
            this.activeTicksRemaining = 0;
        }
    }

    public int getActiveTicksRemaining() {
        return activeTicksRemaining;
    }

    public void setActiveTicksRemaining(int activeTicksRemaining) {
        this.activeTicksRemaining = Math.max(0, activeTicksRemaining);
    }

    /** Marks the mana ability active and seeds sidebar / timer duration (game ticks). */
    public void beginActive(int durationTicks) {
        this.ready = false;
        this.readyTicksRemaining = 0;
        this.activated = true;
        this.activeTicksRemaining = Math.max(0, durationTicks);
    }

    /** Ends the active effect window without clearing post-use cooldown. */
    public void endActive() {
        this.activated = false;
        this.activeTicksRemaining = 0;
    }

    public int getErrorTimer() {
        return errorTimer;
    }

    public void setErrorTimer(int errorTimer) {
        this.errorTimer = errorTimer;
    }

}
