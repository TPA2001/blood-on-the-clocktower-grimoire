package com.botc.newapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Stack;

public class PlayerRecordActivity extends AppCompatActivity {

    private View llSelectionPhase, llRecordPhase;
    private RecyclerView rvScripts, rvPlayerRecords;
    private TextView tvPlayerCount, tvTitle;
    private Button btnStartRecord;
    private View btnGlobalUndo;

    private List<ScriptModel> scripts = new ArrayList<>();
    private List<ScriptModel> allScripts = new ArrayList<>();
    private ScriptAdapter scriptAdapter;
    private ScriptModel selectedScript;
    private int playerCount = 12;

    private EditText etScriptSearch;

    private List<PlayerRecord> playerRecords = new ArrayList<>();
    private PlayerRecordAdapter recordAdapter;
    private List<RoleModel> scriptRoles = new ArrayList<>();

    private Stack<String> globalHistory = new Stack<>();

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
        setContentView(R.layout.activity_player_record);

        initViews();
        setupSelectionPhase();
        loadScripts();
    }

    private void initViews() {
        llSelectionPhase = findViewById(R.id.ll_selection_phase);
        llRecordPhase = findViewById(R.id.ll_record_phase);
        rvScripts = findViewById(R.id.rv_scripts);
        rvPlayerRecords = findViewById(R.id.rv_player_records);
        tvPlayerCount = findViewById(R.id.tv_player_count);
        tvTitle = findViewById(R.id.tv_title);
        btnStartRecord = findViewById(R.id.btn_start_record);
        btnGlobalUndo = findViewById(R.id.btn_global_undo);
        etScriptSearch = findViewById(R.id.et_script_search);

        etScriptSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterScripts(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });

        findViewById(R.id.btn_back).setOnClickListener(v -> onBackPressed());
        btnGlobalUndo.setOnClickListener(v -> undoGlobalAction());
        findViewById(R.id.btn_minus_players).setOnClickListener(v -> {
            if (playerCount > 5) {
                playerCount--;
                tvPlayerCount.setText(String.valueOf(playerCount));
            }
        });
        findViewById(R.id.btn_plus_players).setOnClickListener(v -> {
            if (playerCount < 20) {
                playerCount++;
                tvPlayerCount.setText(String.valueOf(playerCount));
            }
        });

        btnStartRecord.setOnClickListener(v -> startRecording());

        findViewById(R.id.btn_add_night_all).setOnClickListener(v -> {
            saveGlobalHistory();
            for (PlayerRecord record : playerRecords) {
                record.setMaxNight(record.getMaxNight() + 1);
            }
            recordAdapter.notifyDataSetChanged();
        });

        findViewById(R.id.btn_view_script).setOnClickListener(v -> showScriptViewDialog());
    }

    private void showScriptViewDialog() {
        if (selectedScript == null) {
            Toast.makeText(this, "请先选择剧本", Toast.LENGTH_SHORT).show();
            return;
        }

        // Use the internal ScriptDetailActivity instead of browser
        Intent intent = new Intent(this, ScriptDetailActivity.class);
        intent.putExtra("script_json", new Gson().toJson(selectedScript));
        startActivity(intent);
    }

    private void setupSelectionPhase() {
        rvScripts.setLayoutManager(new LinearLayoutManager(this));
        scriptAdapter = new ScriptAdapter(scripts, script -> {
            selectedScript = script;
            btnStartRecord.setEnabled(true);
            btnStartRecord.setAlpha(1.0f);
        });
        rvScripts.setAdapter(scriptAdapter);
    }

    private void filterScripts(String query) {
        scripts.clear();
        if (query.isEmpty()) {
            scripts.addAll(allScripts);
        } else {
            String lowerQuery = query.toLowerCase();
            for (ScriptModel script : allScripts) {
                if (script.getName() != null && script.getName().toLowerCase().contains(lowerQuery)) {
                    scripts.add(script);
                }
            }
        }
        scriptAdapter.resetSelection();
        scriptAdapter.notifyDataSetChanged();
        btnStartRecord.setEnabled(false);
        btnStartRecord.setAlpha(0.5f);
    }

    private void loadScripts() {
        new Thread(() -> {
            List<ScriptModel> loadedScripts = new ArrayList<>();
            File scriptsDir = new File(getExternalFilesDir(null), "scripts");
            if (scriptsDir.exists()) {
                File[] files = scriptsDir.listFiles((dir, name) -> name.endsWith(".json"));
                if (files != null) {
                    for (File file : files) {
                        ScriptModel script = loadScriptData(file.getAbsolutePath(), true);
                        if (script != null) {
                            loadedScripts.add(script);
                        }
                    }
                }
            }

            // Sorting logic similar to MainActivity
            java.util.Collections.sort(loadedScripts, (s1, s2) -> {
                Map<String, Integer> orderMap = new HashMap<>();
                orderMap.put("暗流涌动", 1);
                orderMap.put("黯月初升", 2);
                orderMap.put("梦殒春宵", 3);
                orderMap.put("华灯初上", 4);
                
                String name1 = s1.getName() != null ? s1.getName() : "";
                String name2 = s2.getName() != null ? s2.getName() : "";
                
                int order1 = orderMap.getOrDefault(name1, 999);
                int order2 = orderMap.getOrDefault(name2, 999);
                
                if (order1 != order2) {
                    return Integer.compare(order1, order2);
                }
                return name1.compareTo(name2);
            });

            runOnUiThread(() -> {
                allScripts.clear();
                allScripts.addAll(loadedScripts);
                scripts.clear();
                scripts.addAll(loadedScripts);
                scriptAdapter.notifyDataSetChanged();
            });
        }).start();
    }

    private ScriptModel loadScriptData(String fileName, boolean isExternal) {
        try {
            byte[] content;
            try (InputStream fileIs = new FileInputStream(fileName)) {
                content = readAllBytes(fileIs);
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

            Gson gson = new Gson();
            com.google.gson.JsonElement rootElement = com.google.gson.JsonParser.parseString(json);
            
            if (rootElement != null) {
                ScriptModel script = null;
                if (rootElement.isJsonArray()) {
                    for (com.google.gson.JsonElement element : rootElement.getAsJsonArray()) {
                        if (element.isJsonObject()) {
                            com.google.gson.JsonObject obj = element.getAsJsonObject();
                            if (obj.has("id") && "_meta".equals(obj.get("id").getAsString())) {
                                script = gson.fromJson(obj, ScriptModel.class);
                                break;
                            }
                        }
                    }
                } else if (rootElement.isJsonObject()) {
                    com.google.gson.JsonObject obj = rootElement.getAsJsonObject();
                    if (obj.has("id") && "_meta".equals(obj.get("id").getAsString())) {
                        script = gson.fromJson(obj, ScriptModel.class);
                    }
                }

                if (script == null) {
                    script = new ScriptModel();
                    script.setName(new File(fileName).getName().replace(".json", ""));
                }
                script.setFileName(fileName);
                script.setExternal(isExternal);
                return script;
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private void startRecording() {
        if (selectedScript == null) return;

        llSelectionPhase.setVisibility(View.GONE);
        llRecordPhase.setVisibility(View.VISIBLE);
        btnGlobalUndo.setVisibility(View.VISIBLE);
        tvTitle.setText("记录中: " + selectedScript.getName());

        playerRecords.clear();
        for (int i = 0; i < playerCount; i++) {
            playerRecords.add(new PlayerRecord());
        }

        rvPlayerRecords.setLayoutManager(new LinearLayoutManager(this));
        recordAdapter = new PlayerRecordAdapter(
            playerRecords, 
            (position, record) -> {
                saveGlobalHistory();
                showRolePickerDialog(position, record);
            },
            (position, record) -> {
                saveGlobalHistory();
                record.setMaxNight(record.getMaxNight() + 1);
                recordAdapter.notifyItemChanged(position);
            }
        );
        recordAdapter.setOnNoteChangedListener(() -> saveGlobalHistory());
        rvPlayerRecords.setAdapter(recordAdapter);

        loadScriptRoles();
    }

    private void loadScriptRoles() {
        new Thread(() -> {
            try {
                byte[] content;
                try (InputStream fileIs = new FileInputStream(selectedScript.getFileName())) {
                    content = readAllBytes(fileIs);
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

                Gson gson = new Gson();
                com.google.gson.JsonElement rootElement = com.google.gson.JsonParser.parseString(json);
                List<RoleModel> roles = new ArrayList<>();

                if (rootElement.isJsonArray()) {
                    Type listType = new TypeToken<List<RoleModel>>() {}.getType();
                    List<RoleModel> list = gson.fromJson(rootElement, listType);
                    for (RoleModel r : list) {
                        if (r.getId() != null && !"_meta".equals(r.getId())) {
                            roles.add(r);
                        }
                    }
                }

                // Also load travelers and common roles if needed, but for record board, script roles are usually enough
                runOnUiThread(() -> {
                    scriptRoles.clear();
                    scriptRoles.addAll(roles);
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    private void saveGlobalHistory() {
        List<PlayerRecord> copy = new ArrayList<>();
        Gson gson = new Gson();
        for (PlayerRecord record : playerRecords) {
            // Shallow copy is enough for state, but we need deep for notes
            String json = gson.toJson(record);
            copy.add(gson.fromJson(json, PlayerRecord.class));
        }
        String globalState = gson.toJson(copy);
        
        if (!globalHistory.isEmpty() && globalHistory.peek().equals(globalState)) {
            return;
        }
        
        if (globalHistory.size() >= 15) {
            globalHistory.remove(0);
        }
        globalHistory.push(globalState);
    }

    private void undoGlobalAction() {
        if (globalHistory.isEmpty()) {
            Toast.makeText(this, "没有可以撤销的操作", Toast.LENGTH_SHORT).show();
            return;
        }
        
        String previousState = globalHistory.pop();
        Type listType = new TypeToken<ArrayList<PlayerRecord>>(){}.getType();
        List<PlayerRecord> restoredRecords = new Gson().fromJson(previousState, listType);
        
        playerRecords.clear();
        playerRecords.addAll(restoredRecords);
        recordAdapter.notifyDataSetChanged();
        
        Toast.makeText(this, "已撤销上次全局操作", Toast.LENGTH_SHORT).show();
    }

    private void showRolePickerDialog(int position, PlayerRecord record) {
        if (scriptRoles.isEmpty()) {
            Toast.makeText(this, "剧本角色未加载", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] roleNames = new String[scriptRoles.size()];
        for (int i = 0; i < scriptRoles.size(); i++) {
            roleNames[i] = scriptRoles.get(i).getName();
        }

        new AlertDialog.Builder(this)
            .setTitle("选择身份")
            .setItems(roleNames, (dialog, which) -> {
                record.setPossibleRoles(roleNames[which]);
                recordAdapter.notifyItemChanged(position);
            })
            .show();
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
}
