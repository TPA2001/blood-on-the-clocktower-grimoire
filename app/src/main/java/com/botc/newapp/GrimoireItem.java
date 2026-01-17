package com.botc.newapp;

public class GrimoireItem {
    public static final int TYPE_HEADER = 0;
    public static final int TYPE_PLAYER = 1;

    public int type;
    public String headerTitle;
    public PlayerState playerState;
    public int originalPosition = -1; // Position in the original playerStates list

    public GrimoireItem(String headerTitle) {
        this.type = TYPE_HEADER;
        this.headerTitle = headerTitle;
    }

    public GrimoireItem(PlayerState playerState, int originalPosition) {
        this.type = TYPE_PLAYER;
        this.playerState = playerState;
        this.originalPosition = originalPosition;
    }
}
