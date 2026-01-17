package com.botc.newapp;

import java.util.List;

public class ScriptModel {
    private String id;
    private String name;
    private String description;
    private String author;
    private String logo;
    private List<State> state;
    private String fileName;
    private boolean isExternal;

    public void setFileName(String fileName) { this.fileName = fileName; }
    public String getFileName() { return fileName; }
    public void setExternal(boolean external) { this.isExternal = external; }
    public boolean isExternal() { return isExternal; }

    public static class State {
        private String stateName;
        private String stateDesc;
        
        public String getStateName() { return stateName; }
        public String getStateDesc() { return stateDesc; }
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }
    public String getLogo() { return logo; }
    public void setLogo(String logo) { this.logo = logo; }
}
