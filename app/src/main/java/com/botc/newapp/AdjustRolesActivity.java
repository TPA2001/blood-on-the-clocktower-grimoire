package com.botc.newapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.botc.newapp.MusicManager;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class AdjustRolesActivity extends AppCompatActivity {

    private ArrayList<PlayerState> playerStates;
    private ArrayList<RoleModel> selectedRolesPool; // This will now represent the "original" pool but we can pick from all
    private List<RoleModel> allRolesInScript = new ArrayList<>();
    private String scriptFileName;
    private boolean isExternal;
    private ArrayList<String> bluffs;
    private ArrayList<RoleModel> selectedTravelers;

    private RecyclerView rvPlayers;
    private AdjustRolesAdapter adapter;

    // Bluff UI
    private ImageView ivBluff1, ivBluff2, ivBluff3;
    private TextView tvBluff1, tvBluff2, tvBluff3;
    private View btnAddBluff;

    @Override
    protected void onResume() {
        super.onResume();
        MusicManager.getInstance(this).startMusic(this);
    }

    @Override
    protected void onPause() {
        super.onPause();
        MusicManager.getInstance(this).pauseMusic();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_adjust_roles);

        playerStates = (ArrayList<PlayerState>) getIntent().getSerializableExtra("player_states");
        selectedRolesPool = (ArrayList<RoleModel>) getIntent().getSerializableExtra("selected_roles_pool");
        scriptFileName = getIntent().getStringExtra("script_file");
        isExternal = getIntent().getBooleanExtra("is_external", false);
        bluffs = getIntent().getStringArrayListExtra("bluffs");
        if (bluffs == null) bluffs = new ArrayList<>();
        while (bluffs.size() < 3) bluffs.add("");
        selectedTravelers = (ArrayList<RoleModel>) getIntent().getSerializableExtra("selected_travelers");

        loadScriptData();

        rvPlayers = findViewById(R.id.rv_adjust_players);
        rvPlayers.setLayoutManager(new LinearLayoutManager(this));
        adapter = new AdjustRolesAdapter();
        rvPlayers.setAdapter(adapter);

        // Bluff setup
        ivBluff1 = findViewById(R.id.iv_bluff1);
        ivBluff2 = findViewById(R.id.iv_bluff2);
        ivBluff3 = findViewById(R.id.iv_bluff3);
        tvBluff1 = findViewById(R.id.tv_bluff1);
        tvBluff2 = findViewById(R.id.tv_bluff2);
        tvBluff3 = findViewById(R.id.tv_bluff3);
        btnAddBluff = findViewById(R.id.btn_add_bluff);

        if (btnAddBluff != null) {
            btnAddBluff.setOnClickListener(v -> showBluffSelectionDialog());
        }

        View.OnClickListener bluffClickListener = v -> showBluffSelectionDialog();

        if (findViewById(R.id.ll_bluff1) != null) findViewById(R.id.ll_bluff1).setOnClickListener(bluffClickListener);
        if (findViewById(R.id.ll_bluff2) != null) findViewById(R.id.ll_bluff2).setOnClickListener(bluffClickListener);
        if (findViewById(R.id.ll_bluff3) != null) findViewById(R.id.ll_bluff3).setOnClickListener(bluffClickListener);
        if (ivBluff1 != null) ivBluff1.setOnClickListener(bluffClickListener);
        if (ivBluff2 != null) ivBluff2.setOnClickListener(bluffClickListener);
        if (ivBluff3 != null) ivBluff3.setOnClickListener(bluffClickListener);

        updateBluffUI();

        findViewById(R.id.btn_re_random).setOnClickListener(v -> reRandomize());
        findViewById(R.id.btn_confirm_start).setOnClickListener(v -> startGame());
    }

    private String getFileEncoding(String filePath) {
        java.io.BufferedInputStream bis = null;
        try {
            bis = new java.io.BufferedInputStream(new java.io.FileInputStream(filePath));
            bis.mark(4);
            byte[] bom = new byte[3];
            int read = bis.read(bom);
            bis.reset();
            if (read >= 3 && bom[0] == (byte) 0xEF && bom[1] == (byte) 0xBB && bom[2] == (byte) 0xBF) {
                return "UTF-8";
            }
            if (read >= 2 && bom[0] == (byte) 0xFF && bom[1] == (byte) 0xFE) {
                return "Unicode";
            }
            if (read >= 2 && bom[0] == (byte) 0xFE && bom[1] == (byte) 0xFF) {
                return "UTF-16BE";
            }
            if (read >= 2 && bom[0] == (byte) 0xFF && bom[1] == (byte) 0xFF) {
                return "UTF-16LE";
            }
            return "GBK";
        } catch (Exception e) {
            e.printStackTrace();
            return "UTF-8";
        } finally {
            if (bis != null) {
                try {
                    bis.close();
                } catch (java.io.IOException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    private void loadScriptData() {
        if (scriptFileName == null) return;
        allRolesInScript.clear();
        
        // 1. Load all known roles into a master map
        java.util.Map<String, RoleModel> masterRoleMap = new java.util.HashMap<>();
        com.google.gson.Gson gson = new com.google.gson.Gson();
        
        // Load from assets
        String[] assetDirs = {"functional_json", "scripts_json"};
        for (String dir : assetDirs) {
            try {
                String[] files = getAssets().list(dir);
                if (files != null) {
                    for (String fileName : files) {
                        if (fileName.endsWith(".json")) {
                            String fullPath = dir + "/" + fileName;
                            try (InputStream is = getAssets().open(fullPath)) {
                                loadRolesFromInputStream(is, gson, masterRoleMap);
                            } catch (Exception e) {
                                android.util.Log.e("AdjustRolesActivity", "Failed to load asset file: " + fullPath, e);
                            }
                        }
                    }
                }
            } catch (java.io.IOException e) {
                android.util.Log.e("AdjustRolesActivity", "Failed to list assets in " + dir, e);
            }
        }

        // Load from external storage
        java.io.File scriptsDir = new java.io.File(getExternalFilesDir(null), "scripts");
        if (scriptsDir.exists()) {
            java.io.File[] files = scriptsDir.listFiles((dir, name) -> name.endsWith(".json"));
            if (files != null) {
                for (java.io.File file : files) {
                    try (InputStream is = new java.io.FileInputStream(file)) {
                        loadRolesFromInputStream(is, gson, masterRoleMap);
                    } catch (Exception e) {
                        android.util.Log.e("AdjustRolesActivity", "Failed to load external file: " + file.getAbsolutePath(), e);
                    }
                }
            }
        }

        // 2. Load the script file
        InputStream is = null;
        java.io.BufferedReader reader = null;
        try {
            String encoding = "UTF-8";
            if (isExternal) {
                encoding = getFileEncoding(scriptFileName);
                is = new java.io.FileInputStream(scriptFileName);
            } else {
                is = getAssets().open(scriptFileName);
            }

            if ("UTF-8".equalsIgnoreCase(encoding)) {
                java.io.PushbackInputStream pis = new java.io.PushbackInputStream(is, 3);
                byte[] bom = new byte[3];
                int readCount = pis.read(bom, 0, 3);
                if (!(readCount == 3 && bom[0] == (byte) 0xEF && bom[1] == (byte) 0xBB && bom[2] == (byte) 0xBF)) {
                    if (readCount != -1) pis.unread(bom, 0, readCount);
                }
                reader = new java.io.BufferedReader(new java.io.InputStreamReader(pis, "UTF-8"));
            } else {
                reader = new java.io.BufferedReader(new java.io.InputStreamReader(is, encoding));
            }

            com.google.gson.JsonElement rootElement = com.google.gson.JsonParser.parseReader(reader);

            if (rootElement != null) {
                if (rootElement.isJsonArray()) {
                    for (com.google.gson.JsonElement element : rootElement.getAsJsonArray()) {
                        if (element.isJsonObject()) {
                            processRoleElement(element.getAsJsonObject(), gson, masterRoleMap);
                        } else if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                            String roleName = element.getAsString();
                            RoleModel master = masterRoleMap.get(roleName);
                            if (master == null) {
                                // Fallback: Try to find by ID
                                for (RoleModel m : masterRoleMap.values()) {
                                    if (roleName.equalsIgnoreCase(m.getId())) {
                                        master = m;
                                        break;
                                    }
                                }
                            }
                            if (master != null) {
                                RoleModel role = new RoleModel();
                                // Copy from master
                                role.setId(master.getId());
                                role.setName(master.getName());
                                role.setTeam(master.getTeam());
                                role.setAbility(master.getAbility());
                                role.setFirstNight(master.getFirstNight());
                                role.setOtherNight(master.getOtherNight());
                                role.setFirstNightReminder(master.getFirstNightReminder());
                                role.setOtherNightReminder(master.getOtherNightReminder());
                                role.setImage(master.getImage());
                                role.setIcon_local(master.getIcon_local());
                                role.setReminders(master.getReminders());
                                role.setRemindersGlobal(master.getRemindersGlobal());
                                if (role.getTeam() != null && !role.getTeam().equals("traveler") && !role.getTeam().equals("fabled")) {
                                    allRolesInScript.add(role);
                                }
                            }
                        }
                    }
                } else if (rootElement.isJsonObject()) {
                    com.google.gson.JsonObject obj = rootElement.getAsJsonObject();
                    
                    // Check if it's the "characters list" format
                    boolean isCharacterListFormat = false;
                    for (java.util.Map.Entry<String, com.google.gson.JsonElement> entry : obj.entrySet()) {
                        if (entry.getValue().isJsonObject()) {
                            com.google.gson.JsonObject scriptObj = entry.getValue().getAsJsonObject();
                            if (scriptObj.has("镇民") || scriptObj.has("外来者") || scriptObj.has("爪牙") || scriptObj.has("恶魔")) {
                                isCharacterListFormat = true;
                                for (java.util.Map.Entry<String, com.google.gson.JsonElement> teamEntry : scriptObj.entrySet()) {
                                    if (teamEntry.getValue().isJsonArray()) {
                                        for (com.google.gson.JsonElement nameEl : teamEntry.getValue().getAsJsonArray()) {
                                            String roleName = nameEl.getAsString();
                                            RoleModel role = new RoleModel();
                                            RoleModel masterRole = masterRoleMap.get(roleName);
                                            if (masterRole == null) {
                                                // Fallback: Try to find by ID
                                                for (RoleModel m : masterRoleMap.values()) {
                                                    if (roleName.equalsIgnoreCase(m.getId())) {
                                                        masterRole = m;
                                                        break;
                                                    }
                                                }
                                            }
                                            
                                            if (masterRole != null) {
                                                role.setId(masterRole.getId());
                                                role.setName(masterRole.getName());
                                                role.setTeam(masterRole.getTeam());
                                                role.setAbility(masterRole.getAbility());
                                                role.setImage(masterRole.getImage());
                                                role.setIcon_local(masterRole.getIcon_local());
                                                role.setFirstNight(masterRole.getFirstNight());
                                                role.setOtherNight(masterRole.getOtherNight());
                                                role.setFirstNightReminder(masterRole.getFirstNightReminder());
                                                role.setOtherNightReminder(masterRole.getOtherNightReminder());
                                                role.setReminders(masterRole.getReminders());
                                                role.setRemindersGlobal(masterRole.getRemindersGlobal());
                                            } else {
                                                role.setName(roleName);
                                            }
                                            
                                            String teamKey = teamEntry.getKey().toLowerCase();
                                            if (teamKey.contains("镇民") || teamKey.contains("townsfolk")) role.setTeam("townsfolk");
                                            else if (teamKey.contains("外来者") || teamKey.contains("outsider")) role.setTeam("outsider");
                                            else if (teamKey.contains("爪牙") || teamKey.contains("minion")) role.setTeam("minion");
                                            else if (teamKey.contains("恶魔") || teamKey.contains("demon")) role.setTeam("demon");
                                            else if (teamKey.contains("旅行者") || teamKey.contains("traveler")) role.setTeam("traveler");
                                            else if (teamKey.contains("传奇") || teamKey.contains("说书人") || teamKey.contains("fabled")) role.setTeam("legendary");
                                            
                                            if (role.getTeam() != null && !role.getTeam().equals("traveler") && !role.getTeam().equals("legendary")) {
                                                allRolesInScript.add(role);
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!isCharacterListFormat) {
                        if (obj.has("id")) {
                            processRoleElement(obj, gson, masterRoleMap);
                        }
                        for (java.util.Map.Entry<String, com.google.gson.JsonElement> entry : obj.entrySet()) {
                            if (entry.getValue().isJsonArray()) {
                                for (com.google.gson.JsonElement element : entry.getValue().getAsJsonArray()) {
                                    if (element.isJsonObject()) {
                                        processRoleElement(element.getAsJsonObject(), gson, masterRoleMap);
                                    }
                                }
                            }
                        }
                    }
                }

                // Sort allRolesInScript by team then name
                java.util.Collections.sort(allRolesInScript, (r1, r2) -> {
                    int t1 = getTeamOrder(r1.getTeam());
                    int t2 = getTeamOrder(r2.getTeam());
                    if (t1 != t2) return t1 - t2;
                    return (r1.getName() != null ? r1.getName() : "").compareTo(r2.getName() != null ? r2.getName() : "");
                });
            }
        } catch (Exception e) {
            android.util.Log.e("AdjustRolesActivity", "加载剧本失败: " + scriptFileName, e);
        } finally {
            try {
                if (reader != null) reader.close();
                if (is != null) is.close();
            } catch (java.io.IOException e) { e.printStackTrace(); }
        }
    }

    private void loadRolesFromInputStream(InputStream is, com.google.gson.Gson gson, java.util.Map<String, RoleModel> masterRoleMap) throws java.io.IOException {
        java.io.PushbackInputStream pis = new java.io.PushbackInputStream(is, 3);
        byte[] bom = new byte[3];
        int readCount = pis.read(bom, 0, 3);
        if (!(readCount == 3 && bom[0] == (byte) 0xEF && bom[1] == (byte) 0xBB && bom[2] == (byte) 0xBF)) {
            if (readCount != -1) pis.unread(bom, 0, readCount);
        }
        java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(pis, "UTF-8"));
        com.google.gson.JsonElement root = com.google.gson.JsonParser.parseReader(reader);
        if (root.isJsonArray()) {
            for (com.google.gson.JsonElement el : root.getAsJsonArray()) {
                parseAndAddRoleToMasterMap(el, gson, masterRoleMap);
            }
        } else if (root.isJsonObject()) {
            parseNestedJsonObjectToMasterMap(root.getAsJsonObject(), gson, masterRoleMap);
        }
    }

    private void parseAndAddRoleToMasterMap(com.google.gson.JsonElement el, com.google.gson.Gson gson, java.util.Map<String, RoleModel> masterMap) {
        if (!el.isJsonObject()) return;
        RoleModel r = gson.fromJson(el, RoleModel.class);
        if (r != null && r.getName() != null) {
            String id = r.getId();
            if (id == null || !id.equals("_meta")) {
                RoleModel existing = masterMap.get(r.getName());
                if (existing == null || 
                   ((existing.getFirstNight() == null || "0".equals(existing.getFirstNight())) && 
                     r.getFirstNight() != null && !"0".equals(r.getFirstNight()))) {
                    masterMap.put(r.getName(), r);
                }
            }
        }
    }

    private void parseNestedJsonObjectToMasterMap(com.google.gson.JsonObject obj, com.google.gson.Gson gson, java.util.Map<String, RoleModel> masterMap) {
        for (java.util.Map.Entry<String, com.google.gson.JsonElement> entry : obj.entrySet()) {
            com.google.gson.JsonElement value = entry.getValue();
            if (value.isJsonArray()) {
                for (com.google.gson.JsonElement el : value.getAsJsonArray()) {
                    parseAndAddRoleToMasterMap(el, gson, masterMap);
                }
            } else if (value.isJsonObject()) {
                parseNestedJsonObjectToMasterMap(value.getAsJsonObject(), gson, masterMap);
            }
        }
    }

    private void processRoleElement(com.google.gson.JsonObject obj, com.google.gson.Gson gson, java.util.Map<String, RoleModel> masterMap) {
        String id = obj.has("id") ? obj.get("id").getAsString() : null;
        String name = obj.has("name") ? obj.get("name").getAsString() : null;
        
        if (!"_meta".equals(id) && (id != null || name != null)) {
            RoleModel role = gson.fromJson(obj, RoleModel.class);
            if (role != null) {
                if (role.getName() == null) role.setName(name);
                if (role.getId() == null) role.setId(id);
                
                if (role.getTeam() == null && role.getSch_team() != null) {
                    String schTeam = role.getSch_team();
                    if (schTeam.contains("镇民")) role.setTeam("townsfolk");
                    else if (schTeam.contains("外来者")) role.setTeam("outsider");
                    else if (schTeam.contains("爪牙")) role.setTeam("minion");
                    else if (schTeam.contains("恶魔")) role.setTeam("demon");
                    else if (schTeam.contains("旅行者")) role.setTeam("traveler");
                    else if (schTeam.contains("传奇") || schTeam.contains("说书人")) role.setTeam("legendary");
                }

                RoleModel master = null;
                if (role.getName() != null) master = masterMap.get(role.getName());
                
                if (master == null && role.getId() != null) {
                    for (RoleModel m : masterMap.values()) {
                        if (role.getId().equalsIgnoreCase(m.getId())) {
                            master = m;
                            break;
                        }
                    }
                }
                
                if (master != null) {
                    if (role.getName() == null) role.setName(master.getName());
                    if (role.getTeam() == null) role.setTeam(master.getTeam());
                    if (role.getAbility() == null) role.setAbility(master.getAbility());
                    if (role.getFirstNight() == null || role.getFirstNight().isEmpty()) role.setFirstNight(master.getFirstNight());
                    if (role.getOtherNight() == null || role.getOtherNight().isEmpty()) role.setOtherNight(master.getOtherNight());
                    if (role.getFirstNightReminder() == null) role.setFirstNightReminder(master.getFirstNightReminder());
                    if (role.getOtherNightReminder() == null) role.setOtherNightReminder(master.getOtherNightReminder());
                    if (role.getImage() == null) role.setImage(master.getImage());
                    if (role.getIcon_local() == null) role.setIcon_local(master.getIcon_local());
                    if (role.getReminders() == null) role.setReminders(master.getReminders());
                    if (role.getRemindersGlobal() == null) role.setRemindersGlobal(master.getRemindersGlobal());
                }
                
                if (role.getTeam() != null && !role.getTeam().equals("traveler") && !role.getTeam().equals("fabled") && !role.getTeam().equals("legendary")) {
                    allRolesInScript.add(role);
                }
            }
        }
    }

    private int getTeamOrder(String team) {
        if ("townsfolk".equals(team)) return 1;
        if ("outsider".equals(team)) return 2;
        if ("minion".equals(team)) return 3;
        if ("demon".equals(team)) return 4;
        return 5;
    }

    private void reRandomize() {
        if (selectedRolesPool == null || selectedRolesPool.isEmpty()) return;
        List<RoleModel> shuffled = new ArrayList<>(selectedRolesPool);
        Collections.shuffle(shuffled);
        for (int i = 0; i < playerStates.size(); i++) {
            if (i < shuffled.size()) {
                RoleModel role = shuffled.get(i);
                PlayerState ps = playerStates.get(i);
                updatePlayerWithRole(ps, role);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void updatePlayerWithRole(PlayerState ps, RoleModel role) {
        ps.setRole(role.getName());
        ps.roleAbility = role.getAbility();
        ps.roleImage = role.getImage();
        ps.roleIconLocal = role.getIcon_local();
        ps.team = role.getTeam();
        ps.isGood = !"minion".equals(ps.team) && !"demon".equals(ps.team);
    }

    private void startGame() {
        Intent intent = new Intent(this, GrimoireActivity.class);
        intent.putExtra("script_file", scriptFileName);
        intent.putExtra("is_external", isExternal);
        intent.putExtra("player_states", playerStates);
        
        ArrayList<String> playerNames = new ArrayList<>();
        ArrayList<String> finalRoles = new ArrayList<>();
        for (PlayerState ps : playerStates) {
            playerNames.add(ps.getName());
            finalRoles.add(ps.getRole());
        }
        intent.putStringArrayListExtra("player_names", playerNames);
        intent.putStringArrayListExtra("final_roles", finalRoles);
        intent.putStringArrayListExtra("bluffs", bluffs);
        intent.putExtra("selected_travelers", selectedTravelers);

        startActivity(intent);
        finish();
    }

    private void updateBluffUI() {
        if (bluffs == null) bluffs = new ArrayList<>(java.util.Arrays.asList("", "", ""));
        while (bluffs.size() < 3) bluffs.add("");

        updateSingleBluff(bluffs.get(0), ivBluff1, tvBluff1);
        updateSingleBluff(bluffs.get(1), ivBluff2, tvBluff2);
        updateSingleBluff(bluffs.get(2), ivBluff3, tvBluff3);
    }

    private void updateSingleBluff(String roleName, ImageView iv, TextView tv) {
        if (iv == null || tv == null) return;
        if (roleName == null || roleName.isEmpty()) {
            iv.setImageResource(R.drawable.bk1);
            tv.setText("");
            return;
        }

        tv.setText(roleName);
        // Find role model for icon
        RoleModel found = null;
        for (RoleModel r : allRolesInScript) {
            if (roleName.equals(r.getName())) {
                found = r;
                break;
            }
        }

        if (found != null) {
            ImageLoader.loadRoleIcon(this, found, iv);
        } else {
            iv.setImageResource(R.drawable.bk1);
        }
    }

    private void showBluffSelectionDialog() {
        if (allRolesInScript.isEmpty()) return;

        // Get roles currently assigned to players
        List<String> assignedRoles = new ArrayList<>();
        for (PlayerState ps : playerStates) assignedRoles.add(ps.getRole());

        final String[] roleNames = new String[allRolesInScript.size()];
        final boolean[] checkedItems = new boolean[allRolesInScript.size()];
        
        // Initial state of check boxes
        for (int i = 0; i < allRolesInScript.size(); i++) {
            RoleModel r = allRolesInScript.get(i);
            String displayName = r.getName();
            if (assignedRoles.contains(r.getName())) {
                displayName += " (在场)";
            }
            roleNames[i] = displayName;
            if (bluffs.contains(r.getName())) {
                checkedItems[i] = true;
            }
        }

        new AlertDialog.Builder(this)
            .setTitle("选择恶魔伪装 (最多3个)")
            .setMultiChoiceItems(roleNames, checkedItems, (dialog, which, isChecked) -> {
                RoleModel role = allRolesInScript.get(which);
                if (isChecked && assignedRoles.contains(role.getName())) {
                    Toast.makeText(this, "提醒: " + role.getName() + " 是在场角色", Toast.LENGTH_SHORT).show();
                }

                checkedItems[which] = isChecked;
                // Count currently selected
                int count = 0;
                for (boolean b : checkedItems) if (b) count++;
                
                if (count > 3 && isChecked) {
                    Toast.makeText(this, "最多只能选择3个伪装角色", Toast.LENGTH_SHORT).show();
                    checkedItems[which] = false;
                    ((AlertDialog) dialog).getListView().setItemChecked(which, false);
                }
            })
            .setPositiveButton("确定", (dialog, which) -> {
                bluffs.clear();
                for (int i = 0; i < checkedItems.length; i++) {
                    if (checkedItems[i]) {
                        bluffs.add(allRolesInScript.get(i).getName());
                    }
                }
                while (bluffs.size() < 3) bluffs.add("");
                updateBluffUI();
            })
            .setNegativeButton("取消", null)
            .show();
    }

    private void showRolePicker(int playerIndex) {
        if (allRolesInScript.isEmpty()) {
            Toast.makeText(this, "剧本角色加载失败", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] roleNames = new String[allRolesInScript.size()];
        for (int i = 0; i < allRolesInScript.size(); i++) {
            RoleModel r = allRolesInScript.get(i);
            String teamCn = "";
            if ("townsfolk".equals(r.getTeam())) teamCn = "[镇]";
            else if ("outsider".equals(r.getTeam())) teamCn = "[外]";
            else if ("minion".equals(r.getTeam())) teamCn = "[爪]";
            else if ("demon".equals(r.getTeam())) teamCn = "[魔]";
            roleNames[i] = teamCn + " " + r.getName();
        }

        new AlertDialog.Builder(this)
            .setTitle("为 " + playerStates.get(playerIndex).getName() + " 分配任意角色")
            .setItems(roleNames, (dialog, which) -> {
                RoleModel newRole = allRolesInScript.get(which);
                PlayerState ps = playerStates.get(playerIndex);
                updatePlayerWithRole(ps, newRole);
                adapter.notifyDataSetChanged();
            })
            .show();
    }

    private class AdjustRolesAdapter extends RecyclerView.Adapter<AdjustRolesAdapter.ViewHolder> {

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_adjust_role, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            PlayerState ps = playerStates.get(position);
            holder.tvPlayerName.setText(ps.getName());
            holder.tvRoleName.setText(ps.getRole());
            
            String team = ps.team;
            String teamCn = "未知";
            int teamColor = 0xFFAAAAAA;
            if (team != null) {
                String t = team.toLowerCase();
                if (t.contains("townsfolk") || t.contains("town")) {
                    teamCn = "镇民";
                    teamColor = 0xFF4CAF50; // Green
                } else if (t.contains("outsider")) {
                    teamCn = "外来者";
                    teamColor = 0xFF2196F3; // Blue
                } else if (t.contains("minion")) {
                    teamCn = "爪牙";
                    teamColor = 0xFFF44336; // Red
                } else if (t.contains("demon")) {
                    teamCn = "恶魔";
                    teamColor = 0xFFB71C1C; // Dark Red
                } else if (t.contains("traveler")) {
                    teamCn = "旅行者";
                    teamColor = 0xFFDAA520; // Gold
                }
            }
            holder.tvRoleTeam.setText("[" + teamCn + "]");
            holder.tvRoleTeam.setTextColor(teamColor);

            RoleModel dummyRole = new RoleModel();
            dummyRole.setName(ps.getRole());
            dummyRole.setImage(ps.roleImage);
            dummyRole.setIcon_local(ps.roleIconLocal);
            ImageLoader.loadRoleIcon(holder.itemView.getContext(), dummyRole, holder.ivRoleIcon);

            holder.itemView.setOnClickListener(v -> showRolePicker(position));
        }

        @Override
        public int getItemCount() {
            return playerStates.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvPlayerName, tvRoleName, tvRoleTeam;
            ImageView ivRoleIcon;

            ViewHolder(View itemView) {
                super(itemView);
                tvPlayerName = itemView.findViewById(R.id.tv_player_name);
                tvRoleName = itemView.findViewById(R.id.tv_role_name);
                tvRoleTeam = itemView.findViewById(R.id.tv_role_team);
                ivRoleIcon = itemView.findViewById(R.id.iv_role_icon);
            }
        }
    }
}
