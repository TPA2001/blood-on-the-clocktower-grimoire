package com.botc.newapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.EditText;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class RoleSelectionActivity extends AppCompatActivity {

    private String scriptFileName;
    private boolean isExternal;
    private ScriptModel scriptMeta;
    private List<RoleModel> allRoles = new ArrayList<>();
    private List<RoleModel> selectedRoles = new ArrayList<>();
    private List<RoleModel> selectedTravelers = new ArrayList<>();
    private List<RoleSelectionAdapter.ListItem> listItems = new ArrayList<>();

    private RecyclerView rvRoles;
    private RoleSelectionAdapter roleAdapter;
    private TextView tvPlayerCount, tvComposition;
    private int playerCount = 5;

    // Bluff UI
    private ImageView ivBluff1, ivBluff2, ivBluff3;
    private TextView tvBluff1, tvBluff2, tvBluff3;
    private View btnAddBluff;
    private RoleModel bluff1, bluff2, bluff3;

    // Basic composition counts
    private int townsfolkCount = 3;
    private int outsiderCount = 0;
    private int minionCount = 1;
    private int demonCount = 1;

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
        try {
            setContentView(R.layout.activity_role_selection);

            scriptFileName = getIntent().getStringExtra("script_file");
            isExternal = getIntent().getBooleanExtra("is_external", false);
            if (scriptFileName == null) {
                Toast.makeText(this, "未指定剧本文件", Toast.LENGTH_SHORT).show();
                finish();
                return;
            }

            rvRoles = findViewById(R.id.rv_roles);
            tvPlayerCount = findViewById(R.id.tv_player_count);
            tvComposition = findViewById(R.id.tv_composition);
            ImageView ivPlus = findViewById(R.id.iv_plus);
            ImageView ivMinus = findViewById(R.id.iv_minus);

            // Bluff setup
            ivBluff1 = findViewById(R.id.iv_bluff1);
            ivBluff2 = findViewById(R.id.iv_bluff2);
            ivBluff3 = findViewById(R.id.iv_bluff3);
            tvBluff1 = findViewById(R.id.tv_bluff1);
            tvBluff2 = findViewById(R.id.tv_bluff2);
            tvBluff3 = findViewById(R.id.tv_bluff3);
            btnAddBluff = findViewById(R.id.btn_add_bluff);
            View btnRandomRoles = findViewById(R.id.btn_random_roles);

            btnAddBluff.setOnClickListener(v -> showBluffSelectionDialog());
            if (btnRandomRoles != null) {
                btnRandomRoles.setOnClickListener(v -> randomlySelectRoles());
            }

            View.OnClickListener bluffClickListener = v -> showBluffSelectionDialog();

            if (findViewById(R.id.ll_bluff1) != null) findViewById(R.id.ll_bluff1).setOnClickListener(bluffClickListener);
            if (findViewById(R.id.ll_bluff2) != null) findViewById(R.id.ll_bluff2).setOnClickListener(bluffClickListener);
            if (findViewById(R.id.ll_bluff3) != null) findViewById(R.id.ll_bluff3).setOnClickListener(bluffClickListener);
            if (ivBluff1 != null) ivBluff1.setOnClickListener(bluffClickListener);
            if (ivBluff2 != null) ivBluff2.setOnClickListener(bluffClickListener);
            if (ivBluff3 != null) ivBluff3.setOnClickListener(bluffClickListener);

            setupRecyclerView();
            loadScriptData();
            updateComposition();
            updateBluffUI();

            if (ivPlus != null) {
                ivPlus.setOnClickListener(v -> {
                    if (playerCount < 15) {
                        playerCount++;
                        updateComposition();
                    } else {
                        Toast.makeText(this, "人数最高为15", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            if (ivMinus != null) {
                ivMinus.setOnClickListener(v -> {
                    if (playerCount > 5) {
                        playerCount--;
                        updateComposition();
                    } else {
                        Toast.makeText(this, "人数最低为5", Toast.LENGTH_SHORT).show();
                    }
                });
            }

            View btnStart = findViewById(R.id.btn_start);
            if (btnStart != null) {
                btnStart.setOnClickListener(v -> {
                    if (!validateSelection()) {
                        return;
                    }
                    showStartPlayerDialog();
                });
            }

            View btnRandom = findViewById(R.id.btn_random);
            if (btnRandom != null) {
                btnRandom.setOnClickListener(v -> {
                    if (selectedRoles.size() == 0) {
                        randomlySelectRoles();
                    }
                    if (!validateSelection()) {
                        return;
                    }
                    performRandomAssignment(1);
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "加载失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void showStartPlayerDialog() {
        final EditText et = new EditText(this);
        et.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        et.setText("1");
        new AlertDialog.Builder(this)
            .setTitle("请确认首个抽角色的玩家号")
            .setView(et)
            .setPositiveButton("确定", (dialog, which) -> {
                String val = et.getText().toString();
                int startPlayer = 1;
                try {
                    startPlayer = Integer.parseInt(val);
                } catch (Exception e) {}
                
                if (startPlayer > playerCount) {
                    Toast.makeText(this, "初始玩家号不能大于总人数", Toast.LENGTH_SHORT).show();
                    return;
                }
                
                Intent intent = new Intent(this, DrawCardActivity.class);
                intent.putExtra("script_file", scriptFileName);
                intent.putExtra("is_external", isExternal);
                intent.putExtra("start_player", startPlayer);
                ArrayList<String> roleNames = new ArrayList<>();
                for (RoleModel r : selectedRoles) roleNames.add(r.getName());
                intent.putStringArrayListExtra("selected_roles", roleNames);
                
                ArrayList<String> bluffNames = new ArrayList<>();
                if (bluff1 != null) bluffNames.add(bluff1.getName());
                if (bluff2 != null) bluffNames.add(bluff2.getName());
                if (bluff3 != null) bluffNames.add(bluff3.getName());
                intent.putStringArrayListExtra("bluffs", bluffNames);
                intent.putExtra("selected_travelers", new ArrayList<>(selectedTravelers));
                
                startActivity(intent);
            })
            .setNegativeButton("取消", null)
            .show();
    }

    private void performRandomAssignment(int startPlayer) {
        List<RoleModel> shuffledRoles = new ArrayList<>(selectedRoles);
        java.util.Collections.shuffle(shuffledRoles); // Re-enable shuffle to ensure variety

        ArrayList<PlayerState> playerStates = new ArrayList<>();
        ArrayList<String> playerNames = new ArrayList<>();
        ArrayList<String> finalRoles = new ArrayList<>();

        for (int i = 0; i < playerCount; i++) {
            int displayPlayerNum = (startPlayer + i);
            if (displayPlayerNum > playerCount) {
                displayPlayerNum -= playerCount;
            }
            
            RoleModel role = shuffledRoles.get(i);
            PlayerState ps = new PlayerState();
            ps.setName("玩家 " + displayPlayerNum);
            ps.setRole(role.getName());
            ps.roleAbility = role.getAbility();
            ps.roleImage = role.getImage();
            ps.roleIconLocal = role.getIcon_local();
            ps.team = role.getTeam();
            ps.isGood = !"minion".equals(ps.team) && !"demon".equals(ps.team);
            
            playerStates.add(ps);
            playerNames.add(ps.getName());
            finalRoles.add(ps.getRole());
        }

        Intent intent = new Intent(this, AdjustRolesActivity.class);
        intent.putExtra("script_file", scriptFileName);
        intent.putExtra("is_external", isExternal);
        intent.putExtra("player_states", playerStates);
        intent.putExtra("selected_roles_pool", new ArrayList<>(selectedRoles));
        
        ArrayList<String> bluffNames = new ArrayList<>();
        if (bluff1 != null) bluffNames.add(bluff1.getName());
        if (bluff2 != null) bluffNames.add(bluff2.getName());
        if (bluff3 != null) bluffNames.add(bluff3.getName());
        intent.putStringArrayListExtra("bluffs", bluffNames);
        intent.putExtra("selected_travelers", new ArrayList<>(selectedTravelers));

        startActivity(intent);
    }

    private void updateComposition() {
        // Standard BotC composition
        switch (playerCount) {
            case 5: townsfolkCount = 3; outsiderCount = 0; minionCount = 1; demonCount = 1; break;
            case 6: townsfolkCount = 3; outsiderCount = 1; minionCount = 1; demonCount = 1; break;
            case 7: townsfolkCount = 5; outsiderCount = 0; minionCount = 1; demonCount = 1; break;
            case 8: townsfolkCount = 5; outsiderCount = 1; minionCount = 1; demonCount = 1; break;
            case 9: townsfolkCount = 5; outsiderCount = 2; minionCount = 1; demonCount = 1; break;
            case 10: townsfolkCount = 7; outsiderCount = 0; minionCount = 2; demonCount = 1; break;
            case 11: townsfolkCount = 7; outsiderCount = 1; minionCount = 2; demonCount = 1; break;
            case 12: townsfolkCount = 7; outsiderCount = 2; minionCount = 2; demonCount = 1; break;
            case 13: townsfolkCount = 9; outsiderCount = 0; minionCount = 3; demonCount = 1; break;
            case 14: townsfolkCount = 9; outsiderCount = 1; minionCount = 3; demonCount = 1; break;
            case 15: townsfolkCount = 9; outsiderCount = 2; minionCount = 3; demonCount = 1; break;
        }
        
        tvPlayerCount.setText("当前玩家: " + playerCount + " 人");
        tvComposition.setText("标准配置: " + townsfolkCount + "民 " + outsiderCount + "外 " + minionCount + "爪 " + demonCount + "魔");
        
        if (roleAdapter != null) {
            roleAdapter.setTargetCounts(townsfolkCount, outsiderCount, minionCount, demonCount);
        }
    }

    private boolean validateSelection() {
        int tf = 0, os = 0, mn = 0, dm = 0, tv = 0;
        selectedRoles.clear();
        selectedTravelers.clear();
        
        for (RoleModel role : allRoles) {
            if (role.isSelected()) {
                String team = role.getTeam();
                if ("traveler".equals(team)) {
                    tv++;
                    selectedTravelers.add(role);
                } else {
                    selectedRoles.add(role);
                    if ("townsfolk".equals(team)) tf++;
                    else if ("outsider".equals(team)) os++;
                    else if ("minion".equals(team)) mn++;
                    else if ("demon".equals(team)) dm++;
                }
            }
        }

        int totalSelected = selectedRoles.size();
        if (totalSelected != playerCount) {
            Toast.makeText(this, "请选择正好 " + playerCount + " 个基础角色 (当前已选 " + totalSelected + " 个)", Toast.LENGTH_SHORT).show();
            return false;
        }

        if (tf != townsfolkCount || os != outsiderCount || mn != minionCount || dm != demonCount) {
            Toast.makeText(this, "提醒：基础角色配置与标准配置不符", Toast.LENGTH_SHORT).show();
        }
        return true;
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
            return "UTF-8"; // Default to UTF-8 for modern JSON files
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
        allRoles.clear();
        
        // 1. Load all known roles into master maps
        Map<String, RoleModel> masterRoleMap = new HashMap<>();
        Map<String, RoleModel> idMap = new HashMap<>();
        Gson gson = new Gson();
        
        // Load from assets
        // 第一步：先从 functional_json 加载所有标准角色到 masterRoleMap
        String[] assetDirs = {"functional_json"};
        for (String dir : assetDirs) {
            try {
                String[] files = getAssets().list(dir);
                if (files != null) {
                    for (String fileName : files) {
                        if (fileName.endsWith(".json")) {
                            String fullPath = dir + "/" + fileName;
                            try (InputStream is = getAssets().open(fullPath)) {
                                loadRolesFromInputStream(is, gson, masterRoleMap, idMap);
                            } catch (Exception e) {
                                android.util.Log.e("RoleSelectionActivity", "Failed to load asset file: " + fullPath, e);
                            }
                        }
                    }
                }
            } catch (IOException e) {
                android.util.Log.e("RoleSelectionActivity", "Failed to list assets in " + dir, e);
            }
        }

        // 2. Load the script file
        try {
            byte[] content;
            if (isExternal) {
                try (InputStream fileIs = new FileInputStream(scriptFileName)) {
                    content = readAllBytes(fileIs);
                }
            } else {
                try (InputStream assetIs = getAssets().open(scriptFileName)) {
                    content = readAllBytes(assetIs);
                }
            }

            String json;
            if (isUtf8(content, content.length)) {
                int offset = 0;
                if (content.length >= 3 && content[0] == (byte)0xEF && content[1] == (byte)0xBB && content[2] == (byte)0xBF) {
                    offset = 3;
                }
                json = new String(content, offset, content.length - offset, "UTF-8");
            } else {
                json = new String(content, "GBK");
            }

            com.google.gson.JsonElement rootElement = com.google.gson.JsonParser.parseString(json);

            if (rootElement != null) {
                if (rootElement.isJsonArray()) {
                    // Official format: Array of objects or strings
                    for (com.google.gson.JsonElement element : rootElement.getAsJsonArray()) {
                        if (element.isJsonObject()) {
                            processRoleElement(element.getAsJsonObject(), gson, masterRoleMap, idMap);
                        } else if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                            String roleIdOrName = element.getAsString();
                            if ("_meta".equals(roleIdOrName)) continue;
                            
                            RoleModel master = masterRoleMap.get(roleIdOrName);
                            if (master == null) {
                                master = idMap.get(roleIdOrName.toLowerCase());
                            }
                            if (master != null) {
                                RoleModel role = copyRole(master);
                                allRoles.add(role);
                            }
                        }
                    }
                } else if (rootElement.isJsonObject()) {
                    com.google.gson.JsonObject obj = rootElement.getAsJsonObject();
                    
                    // Format 1: { "Script Name": { "镇民": [...], ... } }
                    // Format 2: { "镇民": [...], ... }
                    // Format 3: { "id": "_meta", "roles": [...] }
                    
                    boolean processed = false;
                    
                    // Check for nested script structure
                    for (java.util.Map.Entry<String, com.google.gson.JsonElement> entry : obj.entrySet()) {
                        if (entry.getValue().isJsonObject()) {
                            com.google.gson.JsonObject scriptObj = entry.getValue().getAsJsonObject();
                            if (scriptObj.has("镇民") || scriptObj.has("外来者") || scriptObj.has("爪牙") || scriptObj.has("恶魔") ||
                                scriptObj.has("townsfolk") || scriptObj.has("outsider") || scriptObj.has("minion") || scriptObj.has("demon")) {
                                if (obj.entrySet().size() == 1) setTitle(entry.getKey());
                                processCategorizedJsonObject(scriptObj, gson, masterRoleMap, idMap);
                                processed = true;
                            }
                        }
                    }
                    
                    if (!processed) {
                        // Check if root is categorized
                        if (obj.has("镇民") || obj.has("外来者") || obj.has("爪牙") || obj.has("恶魔") ||
                            obj.has("townsfolk") || obj.has("outsider") || obj.has("minion") || obj.has("demon")) {
                            processCategorizedJsonObject(obj, gson, masterRoleMap, idMap);
                            processed = true;
                        }
                    }
                    
                    if (!processed) {
                        // Generic object handling: look for arrays and process them
                        if (obj.has("id") && "_meta".equals(obj.get("id").getAsString())) {
                            processRoleElement(obj, gson, masterRoleMap, idMap);
                        }
                        
                        for (java.util.Map.Entry<String, com.google.gson.JsonElement> entry : obj.entrySet()) {
                            if (entry.getValue().isJsonArray()) {
                                for (com.google.gson.JsonElement element : entry.getValue().getAsJsonArray()) {
                                    if (element.isJsonObject()) {
                                        processRoleElement(element.getAsJsonObject(), gson, masterRoleMap, idMap);
                                    } else if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                                        String roleIdOrName = element.getAsString();
                                        if ("_meta".equals(roleIdOrName)) continue;
                                        RoleModel master = masterRoleMap.get(roleIdOrName);
                                        if (master == null) master = idMap.get(roleIdOrName.toLowerCase());
                                        if (master != null) allRoles.add(copyRole(master));
                                    }
                                }
                            }
                        }
                    }
                }

                // Sort roles by team
                Collections.sort(allRoles, (r1, r2) -> {
                    Map<String, Integer> teamOrder = new HashMap<>();
                    teamOrder.put("townsfolk", 1);
                    teamOrder.put("outsider", 2);
                    teamOrder.put("minion", 3);
                    teamOrder.put("demon", 4);
                    teamOrder.put("traveler", 5);
                    teamOrder.put("legendary", 6);
                    int ord1 = teamOrder.getOrDefault(r1.getTeam() != null ? r1.getTeam().toLowerCase() : "", 99);
                    int ord2 = teamOrder.getOrDefault(r2.getTeam() != null ? r2.getTeam().toLowerCase() : "", 99);
                    if (ord1 != ord2) return Integer.compare(ord1, ord2);
                    return (r1.getName() != null ? r1.getName() : "").compareTo(r2.getName() != null ? r2.getName() : "");
                });

                buildListItems();
                if (roleAdapter != null) roleAdapter.notifyDataSetChanged();
                
                android.util.Log.d("RoleSelectionActivity", "Successfully loaded " + allRoles.size() + " roles from " + scriptFileName);
            }
        } catch (Exception e) {
            android.util.Log.e("RoleSelectionActivity", "加载剧本角色失败: " + scriptFileName, e);
            runOnUiThread(() -> Toast.makeText(this, "解析剧本失败: " + e.getMessage(), Toast.LENGTH_SHORT).show());
        }
    }

    private RoleModel copyRole(RoleModel master) {
        RoleModel role = new RoleModel();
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
        return role;
    }

    private void processCategorizedJsonObject(com.google.gson.JsonObject obj, Gson gson, Map<String, RoleModel> masterMap, Map<String, RoleModel> idMap) {
        for (java.util.Map.Entry<String, com.google.gson.JsonElement> entry : obj.entrySet()) {
            if (entry.getValue().isJsonArray()) {
                String teamKey = entry.getKey().toLowerCase();
                String team = null;
                if (teamKey.contains("镇民") || teamKey.contains("townsfolk")) team = "townsfolk";
                else if (teamKey.contains("外来者") || teamKey.contains("outsider")) team = "outsider";
                else if (teamKey.contains("爪牙") || teamKey.contains("minion")) team = "minion";
                else if (teamKey.contains("恶魔") || teamKey.contains("demon")) team = "demon";
                else if (teamKey.contains("旅行者") || teamKey.contains("traveler")) team = "traveler";
                else if (teamKey.contains("传奇") || teamKey.contains("说书人") || teamKey.contains("fabled")) team = "legendary";

                for (com.google.gson.JsonElement el : entry.getValue().getAsJsonArray()) {
                    if (el.isJsonObject()) {
                        processRoleElement(el.getAsJsonObject(), gson, masterMap, idMap);
                    } else if (el.isJsonPrimitive() && el.getAsJsonPrimitive().isString()) {
                        String roleName = el.getAsString();
                        RoleModel master = masterMap.get(roleName);
                        if (master == null) master = idMap.get(roleName.toLowerCase());
                        
                        RoleModel role;
                        if (master != null) {
                            role = copyRole(master);
                        } else {
                            role = new RoleModel();
                            role.setName(roleName);
                        }
                        if (role.getTeam() == null) role.setTeam(team);
                        if (role.getTeam() != null) allRoles.add(role);
                    }
                }
            }
        }
    }

    private void loadRolesFromInputStream(InputStream is, Gson gson, Map<String, RoleModel> masterRoleMap, Map<String, RoleModel> idMap) throws IOException {
        byte[] content = readAllBytes(is);
        String json;
        if (isUtf8(content, content.length)) {
            // Check for BOM and skip it if present
            int offset = 0;
            if (content.length >= 3 && content[0] == (byte)0xEF && content[1] == (byte)0xBB && content[2] == (byte)0xBF) {
                offset = 3;
            }
            json = new String(content, offset, content.length - offset, "UTF-8");
        } else {
            json = new String(content, "GBK");
        }
        
        com.google.gson.JsonElement root = com.google.gson.JsonParser.parseString(json);
        if (root.isJsonArray()) {
            for (com.google.gson.JsonElement el : root.getAsJsonArray()) {
                parseAndAddRoleToMasterMap(el, gson, masterRoleMap, idMap, null);
            }
        } else if (root.isJsonObject()) {
            parseNestedJsonObjectToMasterMap(root.getAsJsonObject(), gson, masterRoleMap, idMap, null);
        }
    }

    private byte[] readAllBytes(InputStream is) throws IOException {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int n;
        while ((n = is.read(buffer)) != -1) bos.write(buffer, 0, n);
        return bos.toByteArray();
    }

    private boolean isUtf8(byte[] buffer, int length) {
        int i = 0;
        while (i < length) {
            int b = buffer[i] & 0xFF;
            if (b < 0x80) { i++; continue; }
            int nBytes;
            if ((b & 0xE0) == 0xC0) nBytes = 2;
            else if ((b & 0xF0) == 0xE0) nBytes = 3;
            else if ((b & 0xF8) == 0xF0) nBytes = 4;
            else return false;
            if (i + nBytes > length) break;
            for (int j = 1; j < nBytes; j++) {
                if ((buffer[i + j] & 0xC0) != 0x80) return false;
            }
            i += nBytes;
        }
        return true;
    }

    private void parseAndAddRoleToMasterMap(com.google.gson.JsonElement el, Gson gson, Map<String, RoleModel> masterMap, Map<String, RoleModel> idMap, String team) {
        if (!el.isJsonObject()) return;
        RoleModel r = gson.fromJson(el, RoleModel.class);
        if (r != null && r.getName() != null) {
            if (r.getTeam() == null && team != null) {
                r.setTeam(team);
            }
            String id = r.getId();
            if (id == null || !id.equals("_meta")) {
                // Add to masterMap by name
                RoleModel existing = masterMap.get(r.getName());
                if (existing == null || 
                   ((existing.getFirstNight() == null || "0".equals(existing.getFirstNight())) && 
                     r.getFirstNight() != null && !"0".equals(r.getFirstNight()))) {
                    masterMap.put(r.getName(), r);
                }
                
                // Add to idMap by ID if ID exists
                if (id != null && idMap != null) {
                    idMap.put(id.toLowerCase(), r);
                }
            }
        }
    }

    private void parseNestedJsonObjectToMasterMap(com.google.gson.JsonObject obj, Gson gson, Map<String, RoleModel> masterMap, Map<String, RoleModel> idMap, String currentTeam) {
        for (java.util.Map.Entry<String, com.google.gson.JsonElement> entry : obj.entrySet()) {
            String key = entry.getKey();
            com.google.gson.JsonElement value = entry.getValue();
            
            String team = currentTeam;
            if (key.equals("镇民")) team = "townsfolk";
            else if (key.equals("外来者")) team = "outsider";
            else if (key.equals("爪牙")) team = "minion";
            else if (key.equals("恶魔")) team = "demon";
            else if (key.equals("旅行者")) team = "traveler";

            if (value.isJsonArray()) {
                for (com.google.gson.JsonElement el : value.getAsJsonArray()) {
                    parseAndAddRoleToMasterMap(el, gson, masterMap, idMap, team);
                }
            } else if (value.isJsonObject()) {
                parseNestedJsonObjectToMasterMap(value.getAsJsonObject(), gson, masterMap, idMap, team);
            }
        }
    }

    private void processRoleElement(com.google.gson.JsonObject obj, Gson gson, Map<String, RoleModel> masterMap, Map<String, RoleModel> idMap) {
        String id = obj.has("id") ? obj.get("id").getAsString() : null;
        String name = obj.has("name") ? obj.get("name").getAsString() : null;
        
        if ("_meta".equals(id)) {
            if (obj.has("name")) setTitle(obj.get("name").getAsString());
        } else if (id != null || name != null) {
            RoleModel role = gson.fromJson(obj, RoleModel.class);
            if (role != null) {
                if (role.getName() == null) role.setName(name);
                if (role.getId() == null) role.setId(id);
                
                // If team is null but sch_team exists, map it
                if (role.getTeam() == null && role.getSch_team() != null) {
                    String schTeam = role.getSch_team();
                    if (schTeam.contains("镇民")) role.setTeam("townsfolk");
                    else if (schTeam.contains("外来者")) role.setTeam("outsider");
                    else if (schTeam.contains("爪牙")) role.setTeam("minion");
                    else if (schTeam.contains("恶魔")) role.setTeam("demon");
                    else if (schTeam.contains("旅行者")) role.setTeam("traveler");
                    else if (schTeam.contains("传奇") || schTeam.contains("说书人")) role.setTeam("legendary");
                }

                // Enrich with master data
                RoleModel master = null;
                if (role.getName() != null) master = masterMap.get(role.getName());
                
                if (master == null && role.getId() != null && idMap != null) {
                    master = idMap.get(role.getId().toLowerCase());
                }
                
                if (master == null && role.getId() != null) {
                    // Fallback to linear search if idMap is not enough (should not happen if idMap is complete)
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
                
                if (role.getTeam() != null) {
                    allRoles.add(role);
                }
            }
        }
    }

    private void buildListItems() {
        listItems.clear();
        String currentTeam = "";
        for (RoleModel role : allRoles) {
            String team = role.getTeam();
            if (!team.equals(currentTeam)) {
                currentTeam = team;
                String headerTitle = "未知";
                if ("townsfolk".equals(team)) headerTitle = "镇民";
                else if ("outsider".equals(team)) headerTitle = "外来者";
                else if ("minion".equals(team)) headerTitle = "爪牙";
                else if ("demon".equals(team)) headerTitle = "恶魔";
                else if ("traveler".equals(team)) headerTitle = "旅行者";
                listItems.add(new RoleSelectionAdapter.ListItem(headerTitle, "0/0"));
            }
            listItems.add(new RoleSelectionAdapter.ListItem(role));
        }
    }

    private void setupRecyclerView() {
        roleAdapter = new RoleSelectionAdapter(listItems);
        roleAdapter.setTargetCounts(townsfolkCount, outsiderCount, minionCount, demonCount);
        rvRoles.setLayoutManager(new LinearLayoutManager(this));
        rvRoles.setAdapter(roleAdapter);
    }

    private void randomlySelectRoles() {
        if (allRoles.isEmpty()) return;

        // Reset all selections first
        for (RoleModel r : allRoles) {
            r.setSelected(false);
        }

        // Categorize roles
        List<RoleModel> townsfolk = new ArrayList<>();
        List<RoleModel> outsiders = new ArrayList<>();
        List<RoleModel> minions = new ArrayList<>();
        List<RoleModel> demons = new ArrayList<>();

        for (RoleModel r : allRoles) {
            String team = r.getTeam();
            if ("townsfolk".equals(team)) townsfolk.add(r);
            else if ("outsider".equals(team)) outsiders.add(r);
            else if ("minion".equals(team)) minions.add(r);
            else if ("demon".equals(team)) demons.add(r);
        }

        // Randomly pick required number from each category
        pickRandom(townsfolk, townsfolkCount);
        pickRandom(outsiders, outsiderCount);
        pickRandom(minions, minionCount);
        pickRandom(demons, demonCount);

        // --- NEW: Also randomly pick 3 bluffs from remaining Townsfolk and Outsiders ---
        List<RoleModel> remainingGoodRoles = new ArrayList<>();
        for (RoleModel r : townsfolk) if (!r.isSelected()) remainingGoodRoles.add(r);
        for (RoleModel r : outsiders) if (!r.isSelected()) remainingGoodRoles.add(r);
        
        Collections.shuffle(remainingGoodRoles);
        bluff1 = remainingGoodRoles.size() > 0 ? remainingGoodRoles.get(0) : null;
        bluff2 = remainingGoodRoles.size() > 1 ? remainingGoodRoles.get(1) : null;
        bluff3 = remainingGoodRoles.size() > 2 ? remainingGoodRoles.get(2) : null;
        updateBluffUI();
        // ----------------------------------------------------------------------------

        // Notify adapter
        if (roleAdapter != null) {
            roleAdapter.updateHeaderCounts();
            roleAdapter.notifyDataSetChanged();
        }
        
        Toast.makeText(this, "已根据配置随机选取角色", Toast.LENGTH_SHORT).show();
    }

    private void pickRandom(List<RoleModel> pool, int count) {
        if (pool.isEmpty() || count <= 0) return;
        List<RoleModel> shuffled = new ArrayList<>(pool);
        java.util.Collections.shuffle(shuffled);
        for (int i = 0; i < Math.min(count, shuffled.size()); i++) {
            shuffled.get(i).setSelected(true);
        }
    }

    private void showBluffSelectionDialog() {
        if (allRoles.isEmpty()) return;

        // Categorize roles: absent vs present (excluding travelers)
        List<RoleModel> availableRoles = new ArrayList<>();
        for (RoleModel r : allRoles) {
            if (!"traveler".equals(r.getTeam())) {
                availableRoles.add(r);
            }
        }

        final String[] roleNames = new String[availableRoles.size()];
        final boolean[] checkedItems = new boolean[availableRoles.size()];
        final List<String> currentBluffNames = new ArrayList<>();
        if (bluff1 != null) currentBluffNames.add(bluff1.getName());
        if (bluff2 != null) currentBluffNames.add(bluff2.getName());
        if (bluff3 != null) currentBluffNames.add(bluff3.getName());

        for (int i = 0; i < availableRoles.size(); i++) {
            RoleModel r = availableRoles.get(i);
            String displayName = r.getName();
            if (r.isSelected()) {
                displayName += " (在场)";
            }
            roleNames[i] = displayName;
            if (currentBluffNames.contains(r.getName())) {
                checkedItems[i] = true;
            }
        }

        new AlertDialog.Builder(this)
            .setTitle("选择恶魔伪装 (最多3个)")
            .setMultiChoiceItems(roleNames, checkedItems, (dialog, which, isChecked) -> {
                RoleModel role = availableRoles.get(which);
                if (isChecked && role.isSelected()) {
                    Toast.makeText(this, "提醒: " + role.getName() + " 是在场角色", Toast.LENGTH_SHORT).show();
                }
                
                checkedItems[which] = isChecked;
                int count = 0;
                for (boolean b : checkedItems) if (b) count++;
                
                if (count > 3 && isChecked) {
                    Toast.makeText(this, "最多只能选择3个伪装角色", Toast.LENGTH_SHORT).show();
                    checkedItems[which] = false;
                    ((AlertDialog) dialog).getListView().setItemChecked(which, false);
                }
            })
            .setPositiveButton("确定", (dialog, which) -> {
                List<RoleModel> selected = new ArrayList<>();
                for (int i = 0; i < checkedItems.length; i++) {
                    if (checkedItems[i]) {
                        selected.add(availableRoles.get(i));
                    }
                }
                
                bluff1 = selected.size() > 0 ? selected.get(0) : null;
                bluff2 = selected.size() > 1 ? selected.get(1) : null;
                bluff3 = selected.size() > 2 ? selected.get(2) : null;
                
                updateBluffUI();
            })
            .setNegativeButton("取消", null)
            .show();
    }

    private void showClearBluffDialog() {
        String[] options = {"清除伪装 1", "清除伪装 2", "清除伪装 3", "取消"};
        new AlertDialog.Builder(this)
            .setTitle("清除哪个伪装？")
            .setItems(options, (dialog, which) -> {
                if (which == 0) bluff1 = null;
                else if (which == 1) bluff2 = null;
                else if (which == 2) bluff3 = null;
                updateBluffUI();
            })
            .show();
    }

    private void setBluff(RoleModel role) {
        if (bluff1 == null) bluff1 = role;
        else if (bluff2 == null) bluff2 = role;
        else if (bluff3 == null) bluff3 = role;
        else {
            bluff3 = role;
        }
        updateBluffUI();
    }

    private void updateBluffUI() {
        updateSingleBluffUI(bluff1, ivBluff1, tvBluff1, 1);
        updateSingleBluffUI(bluff2, ivBluff2, tvBluff2, 2);
        updateSingleBluffUI(bluff3, ivBluff3, tvBluff3, 3);
    }

    private void updateSingleBluffUI(RoleModel role, ImageView iv, TextView tv, int slot) {
        if (iv == null || tv == null) return;
        if (role == null) {
            iv.setImageResource(R.drawable.bk1);
            tv.setText("");
        } else {
            tv.setText(role.getName());
            ImageLoader.loadRoleIcon(this, role, iv);
        }
    }
}
