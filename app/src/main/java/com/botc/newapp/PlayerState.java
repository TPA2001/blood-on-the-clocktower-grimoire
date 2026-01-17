package com.botc.newapp;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class PlayerState implements Serializable {
    private static final long serialVersionUID = 1L;
    public String name;
    public String roleName;
    public String roleAbility;
    public String roleImage;
    public String roleIconLocal;
    public String team;
    public boolean isAlive = true;
    public boolean hasGhostVote = true; // For dead players
    public boolean isGood = true; // true = good, false = evil
    public List<MarkerModel> markers = new ArrayList<>();

    public PlayerState() {
    }

    public PlayerState(String name, String roleName, String roleAbility, String roleImage, String roleIconLocal, String team) {
        this.name = name;
        this.roleName = roleName;
        this.roleAbility = roleAbility;
        this.roleImage = roleImage;
        this.roleIconLocal = roleIconLocal;
        this.team = team;
        
        // Initial alignment based on team
        this.isGood = !"minion".equals(team) && !"demon".equals(team);
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getRole() { return roleName; }
    public void setRole(String roleName) { this.roleName = roleName; }
    public PlayerState copy() {
        PlayerState copy = new PlayerState();
        copy.name = this.name;
        copy.roleName = this.roleName;
        copy.roleAbility = this.roleAbility;
        copy.roleImage = this.roleImage;
        copy.roleIconLocal = this.roleIconLocal;
        copy.team = this.team;
        copy.isAlive = this.isAlive;
        copy.hasGhostVote = this.hasGhostVote;
        copy.isGood = this.isGood;
        copy.markers = new ArrayList<>();
        if (this.markers != null) {
            for (MarkerModel marker : this.markers) {
                copy.markers.add(marker.copy());
            }
        }
        return copy;
    }
}
