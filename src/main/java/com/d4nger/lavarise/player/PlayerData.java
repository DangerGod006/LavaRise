package com.d4nger.lavarise.player;

import java.util.UUID;

public class PlayerData {

    private final UUID uuid;
    private final String name;
    private int kills;
    private int money;
    private boolean alive;
    private long joinTimeTicks;
    private long survivalTicks;
    private boolean survivalFinalized;

    public PlayerData(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
        this.kills = 0;
        this.money = 0;
        this.alive = true;
        this.joinTimeTicks = System.currentTimeMillis();
        this.survivalTicks = 0;
        this.survivalFinalized = false;
    }

    public UUID getUuid() { return uuid; }
    public String getName() { return name; }
    public int getKills() { return kills; }
    public int getMoney() { return money; }
    public boolean isAlive() { return alive; }
    public long getJoinTimeTicks() { return joinTimeTicks; }

    public long getSurvivalTicks() {
        if (survivalFinalized || !alive) {
            return survivalTicks;
        }
        // If still alive and not finalized, calculate live
        return System.currentTimeMillis() - joinTimeTicks;
    }

    public void addKill() { kills++; }
    public void addMoney(int amount) { money += amount; }

    public void setAlive(boolean alive) {
        this.alive = alive;
        if (!alive && !survivalFinalized) {
            this.survivalTicks = System.currentTimeMillis() - joinTimeTicks;
            this.survivalFinalized = true;
        }
        if (alive) {
            // Revived - reset survival tracking
            this.survivalFinalized = false;
            this.joinTimeTicks = System.currentTimeMillis();
        }
    }

    public void setJoinTimeTicks(long ticks) {
        this.joinTimeTicks = ticks;
    }

    /**
     * Finalize survival time for still-alive players at match end
     */
    public void finalizeSurvivalTime(long endTime) {
        if (!survivalFinalized) {
            this.survivalTicks = endTime - joinTimeTicks;
            this.survivalFinalized = true;
        }
    }

    /**
     * Check if survival time has been locked in
     */
    public boolean isSurvivalFinalized() {
        return survivalFinalized;
    }
}