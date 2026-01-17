package com.botc.newapp;

import java.io.Serializable;
import java.util.HashMap;
import java.util.Map;

public class PlayerRecord implements Serializable {
    private String playerName = "";
    private String possibleRoles = "选择身份";
    private int maxNight = 1;
    private Map<Integer, String> nightNotes = new HashMap<>();

    public PlayerRecord() {}

    public int getMaxNight() {
        return maxNight;
    }

    public void setMaxNight(int maxNight) {
        this.maxNight = maxNight;
    }

    public String getPlayerName() {
        return playerName;
    }

    public void setPlayerName(String playerName) {
        this.playerName = playerName;
    }

    public String getPossibleRoles() {
        return possibleRoles;
    }

    public void setPossibleRoles(String possibleRoles) {
        this.possibleRoles = possibleRoles;
    }

    public String getNoteForNight(int night) {
        String note = nightNotes.get(night);
        return note != null ? note : "";
    }

    public void setNoteForNight(int night, String note) {
        nightNotes.put(night, note);
    }
}
