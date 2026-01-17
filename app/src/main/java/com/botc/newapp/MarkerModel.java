package com.botc.newapp;

import java.io.Serializable;

public class MarkerModel implements Serializable {
    private static final long serialVersionUID = 1L;
    private String name;
    private String image;
    private String ownerRoleName;

    public MarkerModel(String name, String image, String ownerRoleName) {
        this.name = name;
        this.image = image;
        this.ownerRoleName = ownerRoleName;
    }

    public String getName() { return name; }
    public String getImage() { return image; }
    public String getOwnerRoleName() { return ownerRoleName; }
    public MarkerModel copy() {
        return new MarkerModel(this.name, this.image, this.ownerRoleName);
    }
}
