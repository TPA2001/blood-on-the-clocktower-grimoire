package com.botc.newapp;

import java.io.Serializable;
import java.util.UUID;

public class GameRecord implements Serializable {
    private String id;
    private long saveTime;
    private String scriptName;
    private String playerStatesJson;
    private String gameLogsJson;
    private String bluffsJson;
    private boolean isExternal;
    private boolean isNight;
    private int dayCount;
    private boolean isCompleted;

    public GameRecord() {
        this.id = UUID.randomUUID().toString();
        this.saveTime = System.currentTimeMillis();
        this.isCompleted = false;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public long getSaveTime() { return saveTime; }
    public void setSaveTime(long saveTime) { this.saveTime = saveTime; }

    public String getScriptName() { return scriptName; }
    public void setScriptName(String scriptName) { this.scriptName = scriptName; }

    public String getPlayerStatesJson() { return playerStatesJson; }
    public void setPlayerStatesJson(String playerStatesJson) { this.playerStatesJson = playerStatesJson; }

    public String getGameLogsJson() { return gameLogsJson; }
    public void setGameLogsJson(String gameLogsJson) { this.gameLogsJson = gameLogsJson; }

    public String getBluffsJson() { return bluffsJson; }
    public void setBluffsJson(String bluffsJson) { this.bluffsJson = bluffsJson; }

    public boolean isExternal() { return isExternal; }
    public void setExternal(boolean external) { isExternal = external; }

    public boolean isNight() { return isNight; }
    public void setNight(boolean night) { isNight = night; }

    public int getDayCount() { return dayCount; }
    public void setDayCount(int dayCount) { this.dayCount = dayCount; }

    public boolean isCompleted() { return isCompleted; }
    public void setCompleted(boolean completed) { isCompleted = completed; }
}
