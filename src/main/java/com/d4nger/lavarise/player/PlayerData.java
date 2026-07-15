package com.d4nger.lavarise.player;

import java.util.UUID;

/* JADX INFO: loaded from: DG_LavaRise-1.0.0.jar:com/d4nger/lavarise/player/PlayerData.class */
public class PlayerData {
    private final UUID uuid;
    private final String name;
    private int kills = 0;
    private int money = 0;
    private boolean alive = true;
    private long joinTimeTicks = System.currentTimeMillis();
    private long survivalTicks = 0;
    private boolean survivalFinalized = false;

    public PlayerData(UUID uuid, String name) {
        this.uuid = uuid;
        this.name = name;
    }

    public UUID getUuid() {
        return this.uuid;
    }

    public String getName() {
        return this.name;
    }

    public int getKills() {
        return this.kills;
    }

    public int getMoney() {
        return this.money;
    }

    public boolean isAlive() {
        return this.alive;
    }

    public long getJoinTimeTicks() {
        return this.joinTimeTicks;
    }

    public long getSurvivalTicks() {
        if (this.survivalFinalized || !this.alive) {
            return this.survivalTicks;
        }
        return System.currentTimeMillis() - this.joinTimeTicks;
    }

    public void addKill() {
        this.kills++;
    }

    public void addMoney(int amount) {
        this.money += amount;
    }

    public void setAlive(boolean alive) {
        this.alive = alive;
        if (!alive && !this.survivalFinalized) {
            this.survivalTicks = System.currentTimeMillis() - this.joinTimeTicks;
            this.survivalFinalized = true;
        }
        if (alive) {
            this.survivalFinalized = false;
            this.joinTimeTicks = System.currentTimeMillis();
        }
    }

    public void setJoinTimeTicks(long ticks) {
        this.joinTimeTicks = ticks;
    }

    public void finalizeSurvivalTime(long endTime) {
        if (!this.survivalFinalized) {
            this.survivalTicks = endTime - this.joinTimeTicks;
            this.survivalFinalized = true;
        }
    }

    public boolean isSurvivalFinalized() {
        return this.survivalFinalized;
    }
}
