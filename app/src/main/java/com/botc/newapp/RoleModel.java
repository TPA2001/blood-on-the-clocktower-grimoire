package com.botc.newapp;

import com.google.gson.annotations.SerializedName;
import java.io.Serializable;
import java.util.List;

public class RoleModel implements Serializable {
    private String id;
    private String name;
    private String ability;
    private String team;
    private String sch_team;
    private String firstNight;
    private String otherNight;
    private String firstNightReminder;
    private String otherNightReminder;
    private List<String> reminders;
    private List<String> remindersGlobal;
    private Object setup;
    private String image;
    private String icon_local;
    private String description;
    private boolean selected;
    private int firstNightOrder;
    private int otherNightOrder;
    private String imageUrl;

    // Getters and Setters
    public String getId() { return id; }
    public String getName() { return name; }
    public String getAbility() { return ability; }
    public String getDescription() { return description != null ? description : ability; }
    public String getTeam() { return team; }
    public String getSch_team() { return sch_team; }
    public String getFirstNight() { return firstNight; }
    public String getOtherNight() { return otherNight; }
    public String getFirstNightReminder() { return firstNightReminder; }
    public String getOtherNightReminder() { return otherNightReminder; }
    public String getImage() { return image; }
    public String getIcon_local() { return icon_local; }
    public List<String> getReminders() { return reminders; }
    public List<String> getRemindersGlobal() { return remindersGlobal; }
    public int getSetup() { 
        if (setup instanceof Number) return ((Number) setup).intValue();
        if (setup instanceof Boolean) return ((Boolean) setup) ? 1 : 0;
        if (setup instanceof String) {
            try { return Integer.parseInt((String) setup); } catch (Exception e) {}
            return "true".equalsIgnoreCase((String) setup) ? 1 : 0;
        }
        return 0; 
    }
    public boolean isSelected() { return selected; }
    public void setSelected(boolean selected) { this.selected = selected; }
    public void setId(String id) { this.id = id; }
    public void setSch_team(String sch_team) { this.sch_team = sch_team; }
    public void setDescription(String description) { this.description = description; }
    public void setTeam(String team) { this.team = team; }
    public void setName(String name) { this.name = name; }
    public void setAbility(String ability) { this.ability = ability; }
    public void setFirstNight(String firstNight) { this.firstNight = firstNight; }
    public void setOtherNight(String otherNight) { this.otherNight = otherNight; }
    public void setFirstNightReminder(String firstNightReminder) { this.firstNightReminder = firstNightReminder; }
    public void setOtherNightReminder(String otherNightReminder) { this.otherNightReminder = otherNightReminder; }
    public void setImage(String image) { this.image = image; }
    public void setIcon_local(String icon_local) { this.icon_local = icon_local; }
    public void setReminders(List<String> reminders) { this.reminders = reminders; }
    public void setRemindersGlobal(List<String> remindersGlobal) { this.remindersGlobal = remindersGlobal; }
    public int getFirstNightOrder() { return firstNightOrder; }
    public void setFirstNightOrder(int firstNightOrder) { this.firstNightOrder = firstNightOrder; }
    public int getOtherNightOrder() { return otherNightOrder; }
    public void setOtherNightOrder(int otherNightOrder) { this.otherNightOrder = otherNightOrder; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
}
