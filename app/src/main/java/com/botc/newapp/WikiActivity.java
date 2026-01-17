package com.botc.newapp;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WikiActivity extends AppCompatActivity {

    private RecyclerView rvWikiRoles, rvWikiRules, rvWikiScripts;
    private TextView tvTabRoles, tvTabRules, tvTabScripts;
    private EditText etSearch;
    private List<RoleModel> allRoles = new ArrayList<>();
    private List<RoleModel> filteredRoles = new ArrayList<>();
    private List<String> allRules = new ArrayList<>();
    private List<String> filteredRules = new ArrayList<>();
    private List<ScriptModel> allScripts = new ArrayList<>();
    private List<ScriptModel> filteredScripts = new ArrayList<>();
    private int currentTab = 0;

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
        setContentView(R.layout.activity_wiki);

        rvWikiRoles = findViewById(R.id.rv_wiki_roles);
        rvWikiRules = findViewById(R.id.rv_wiki_rules);
        rvWikiScripts = findViewById(R.id.rv_wiki_scripts);
        
        tvTabRoles = findViewById(R.id.tv_tab_roles);
        tvTabRules = findViewById(R.id.tv_tab_rules);
        tvTabScripts = findViewById(R.id.tv_tab_scripts);
        etSearch = findViewById(R.id.et_search);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        setupTabs();
        setupSearch();
        loadWikiData();
        loadRulesData();
        loadScriptsData();
        setupRecyclerViews();
    }

    private void setupTabs() {
        tvTabRoles.setOnClickListener(v -> switchTab(0));
        tvTabRules.setOnClickListener(v -> switchTab(1));
        tvTabScripts.setOnClickListener(v -> switchTab(2));
    }

    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                filterData(s.toString());
            }
        });
    }

    private void filterData(String query) {
        String lowerQuery = query.toLowerCase().trim();

        if (lowerQuery.isEmpty()) {
            filteredRoles.clear();
            filteredRoles.addAll(allRoles);
            filteredRules.clear();
            filteredRules.addAll(allRules);
            filteredScripts.clear();
            filteredScripts.addAll(allScripts);
        } else {
            filteredRoles.clear();
            for (RoleModel role : allRoles) {
                if (role.getName() != null && role.getName().toLowerCase().contains(lowerQuery)) {
                    filteredRoles.add(role);
                }
            }

            filteredRules.clear();
            for (String rule : allRules) {
                if (rule.toLowerCase().contains(lowerQuery)) {
                    filteredRules.add(rule);
                }
            }

            filteredScripts.clear();
            for (ScriptModel script : allScripts) {
                if ((script.getName() != null && script.getName().toLowerCase().contains(lowerQuery)) ||
                    (script.getAuthor() != null && script.getAuthor().toLowerCase().contains(lowerQuery))) {
                    filteredScripts.add(script);
                }
            }
        }

        if (rvWikiRoles.getAdapter() != null) {
            rvWikiRoles.getAdapter().notifyDataSetChanged();
        }
        if (rvWikiRules.getAdapter() != null) {
            rvWikiRules.getAdapter().notifyDataSetChanged();
        }
        if (rvWikiScripts.getAdapter() != null) {
            rvWikiScripts.getAdapter().notifyDataSetChanged();
        }
    }

    private void switchTab(int index) {
        currentTab = index;
        tvTabRoles.setTextColor(index == 0 ? 0xFFFFD700 : 0xFFFFFFFF);
        tvTabRoles.setBackgroundColor(index == 0 ? 0x40FFFFFF : 0x00000000);
        tvTabRoles.setTypeface(null, index == 0 ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        rvWikiRoles.setVisibility(index == 0 ? View.VISIBLE : View.GONE);

        tvTabRules.setTextColor(index == 1 ? 0xFFFFD700 : 0xFFFFFFFF);
        tvTabRules.setBackgroundColor(index == 1 ? 0x40FFFFFF : 0x00000000);
        tvTabRules.setTypeface(null, index == 1 ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        rvWikiRules.setVisibility(index == 1 ? View.VISIBLE : View.GONE);

        tvTabScripts.setTextColor(index == 2 ? 0xFFFFD700 : 0xFFFFFFFF);
        tvTabScripts.setBackgroundColor(index == 2 ? 0x40FFFFFF : 0x00000000);
        tvTabScripts.setTypeface(null, index == 2 ? android.graphics.Typeface.BOLD : android.graphics.Typeface.NORMAL);
        rvWikiScripts.setVisibility(index == 2 ? View.VISIBLE : View.GONE);
    }

    private void loadRulesData() {
        try {
            String[] files = getAssets().list("rules");
            if (files != null) {
                for (String file : files) {
                    if (file.endsWith(".md")) {
                        allRules.add(file);
                    }
                }
            }
            filteredRules.clear();
            filteredRules.addAll(allRules);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadScriptsData() {
        try {
            String[] files = getAssets().list("scripts_json");
            if (files != null) {
                for (String file : files) {
                    if (file.endsWith(".json")) {
                        ScriptModel script = loadScriptJson(file);
                        if (script != null) {
                            allScripts.add(script);
                        }
                    }
                }
            }
            
            List<ScriptModel> officialScripts = new ArrayList<>();
            List<ScriptModel> otherScripts = new ArrayList<>();
            
            java.util.Set<String> officialScriptFilenames = new java.util.HashSet<>(java.util.Arrays.asList("暗流涌动.json", "梦殒春宵.json"));
            
            for (ScriptModel script : allScripts) {
                if (officialScriptFilenames.contains(script.getFileName())) {
                    officialScripts.add(script);
                } else {
                    otherScripts.add(script);
                }
            }
            
            allScripts.clear();
            allScripts.addAll(officialScripts);
            allScripts.addAll(otherScripts);
            
            filteredScripts.clear();
            filteredScripts.addAll(allScripts);
            
            if (rvWikiScripts.getAdapter() != null) {
                rvWikiScripts.getAdapter().notifyDataSetChanged();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private ScriptModel loadScriptJson(String fileName) {
        java.io.InputStream is = null;
        java.io.BufferedReader reader = null;
        try {
            is = getAssets().open("scripts_json/" + fileName);
            java.io.PushbackInputStream pis = new java.io.PushbackInputStream(is, 3);
            byte[] bom = new byte[3];
            int readCount = pis.read(bom, 0, 3);
            if (readCount == 3 && bom[0] == (byte) 0xEF && bom[1] == (byte) 0xBB && bom[2] == (byte) 0xBF) {
            } else if (readCount != -1) {
                pis.unread(bom, 0, readCount);
            }
            reader = new java.io.BufferedReader(new java.io.InputStreamReader(pis, "UTF-8"));

            Gson gson = new Gson();
            com.google.gson.JsonElement root = com.google.gson.JsonParser.parseReader(reader);

            if (root != null && root.isJsonArray()) {
                com.google.gson.JsonArray array = root.getAsJsonArray();
                for (com.google.gson.JsonElement element : array) {
                    com.google.gson.JsonObject obj = element.getAsJsonObject();
                    if (obj.has("id") && "_meta".equals(obj.get("id").getAsString())) {
                        ScriptModel script = new ScriptModel();
                        script.setName(obj.has("name") ? obj.get("name").getAsString() : "");
                        script.setAuthor(obj.has("author") ? obj.get("author").getAsString() : "");
                        script.setLogo(obj.has("logo") ? obj.get("logo").getAsString() : "");
                        script.setFileName(fileName);
                        script.setExternal(false);
                        return script;
                    }
                }
            }
        } catch (Exception e) {
            android.util.Log.e("WikiActivity", "加载剧本JSON失败: " + fileName + " - " + e.getMessage());
        } finally {
            try {
                if (reader != null) reader.close();
                if (is != null) is.close();
            } catch (Exception ignored) {}
        }
        return null;
    }

    private void setupRecyclerViews() {
        filteredRoles.clear();
        filteredRoles.addAll(allRoles);
        filteredRules.clear();
        filteredRules.addAll(allRules);
        filteredScripts.clear();
        filteredScripts.addAll(allScripts);

        rvWikiRoles.setLayoutManager(new LinearLayoutManager(this));
        rvWikiRoles.setAdapter(new WikiAdapter(filteredRoles));

        rvWikiRules.setLayoutManager(new LinearLayoutManager(this));
        rvWikiRules.setAdapter(new SimpleTextAdapter(filteredRules, "rules"));

        rvWikiScripts.setLayoutManager(new LinearLayoutManager(this));
        rvWikiScripts.setAdapter(new ScriptAdapter(filteredScripts));
    }

    private class SimpleTextAdapter extends RecyclerView.Adapter<SimpleTextAdapter.ViewHolder> {
        private List<String> items;
        private String type;

        public SimpleTextAdapter(List<String> items, String type) {
            this.items = items;
            this.type = type;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_script, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            String item = items.get(position);
            String displayName = item.replace(".md", "");
            holder.tvName.setText(displayName);

            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(WikiActivity.this, WikiDetailActivity.class);
                intent.putExtra("type", type);
                intent.putExtra("name", item);
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return items.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tv_script_name);
            }
        }
    }

    private class ScriptAdapter extends RecyclerView.Adapter<ScriptAdapter.ViewHolder> {
        private List<ScriptModel> scripts;

        public ScriptAdapter(List<ScriptModel> scripts) {
            this.scripts = scripts;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_script, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            ScriptModel script = scripts.get(position);
            holder.tvName.setText(script.getName());
            if (holder.tvAuthor != null) {
                holder.tvAuthor.setText("作者: " + script.getAuthor());
            }

            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(WikiActivity.this, ScriptDetailActivity.class);
                intent.putExtra("script_json", new Gson().toJson(script));
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return scripts.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvAuthor;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tv_script_name);
                tvAuthor = itemView.findViewById(R.id.tv_script_author);
            }
        }
    }

    private void loadWikiData() {
        allRoles.clear();
        loadFromPath("functional_json/all_roles.json", false);
        if (allRoles.isEmpty()) {
            File file = new File(getExternalFilesDir(null), "data/roles/all_roles.json");
            if (file.exists()) {
                loadFromPath(file.getAbsolutePath(), true);
            }
        }

        if (!allRoles.isEmpty()) {
            // Sort roles by team
            Collections.sort(allRoles, (r1, r2) -> {
                Map<String, Integer> teamOrder = new HashMap<>();
                teamOrder.put("townsfolk", 1);
                teamOrder.put("outsider", 2);
                teamOrder.put("minion", 3);
                teamOrder.put("demon", 4);
                teamOrder.put("traveler", 5);
                int order1 = teamOrder.getOrDefault(r1.getTeam(), 6);
                int order2 = teamOrder.getOrDefault(r2.getTeam(), 6);
                if (order1 != order2) return Integer.compare(order1, order2);
                return (r1.getName() != null ? r1.getName() : "").compareTo(r2.getName() != null ? r2.getName() : "");
            });
        } else {
            android.util.Log.w("WikiActivity", "未能加载百科数据文件");
        }
    }

    private void loadFromPath(String path, boolean isExternal) {
        InputStream is = null;
        java.io.BufferedReader reader = null;
        try {
            String encoding = "UTF-8";
            if (isExternal) {
                encoding = getFileEncoding(path);
                is = new FileInputStream(path);
            } else {
                is = getAssets().open(path);
            }

            if ("UTF-8".equalsIgnoreCase(encoding)) {
                java.io.PushbackInputStream pis = new java.io.PushbackInputStream(is, 3);
                byte[] bom = new byte[3];
                int readCount = pis.read(bom, 0, 3);
                if (readCount == 3 && bom[0] == (byte) 0xEF && bom[1] == (byte) 0xBB && bom[2] == (byte) 0xBF) {
                    // BOM skipped
                } else if (readCount != -1) {
                    pis.unread(bom, 0, readCount);
                }
                reader = new java.io.BufferedReader(new java.io.InputStreamReader(pis, "UTF-8"));
            } else {
                reader = new java.io.BufferedReader(new java.io.InputStreamReader(is, encoding));
            }

            Gson gson = new Gson();
            com.google.gson.JsonElement root = com.google.gson.JsonParser.parseReader(reader);

            if (root != null) {
                if (root.isJsonArray()) {
                    com.google.gson.JsonArray array = root.getAsJsonArray();
                    for (com.google.gson.JsonElement element : array) {
                        RoleModel role = gson.fromJson(element, RoleModel.class);
                        if (role != null && role.getName() != null) allRoles.add(role);
                    }
                } else if (root.isJsonObject()) {
                    Type mapType = new TypeToken<Map<String, Map<String, List<RoleModel>>>>() {}.getType();
                    Map<String, Map<String, List<RoleModel>>> scriptMap = gson.fromJson(root, mapType);
                    if (scriptMap != null) {
                        processWikiMap(scriptMap);
                    }
                }
            }
        } catch (Exception e) {
            android.util.Log.e("WikiActivity", "从路径加载百科失败: " + path + " - " + e.getMessage());
        } finally {
            try {
                if (reader != null) reader.close();
                if (is != null) is.close();
            } catch (Exception ignored) {}
        }
    }

    private String getFileEncoding(String filePath) {
        java.io.BufferedInputStream bis = null;
        try {
            bis = new java.io.BufferedInputStream(new FileInputStream(filePath));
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

    private void processWikiMap(Map<String, Map<String, List<RoleModel>>> scriptMap) {
        for (Map.Entry<String, Map<String, List<RoleModel>>> scriptEntry : scriptMap.entrySet()) {
            Map<String, List<RoleModel>> teamMap = scriptEntry.getValue();
            for (Map.Entry<String, List<RoleModel>> teamEntry : teamMap.entrySet()) {
                String teamName = teamEntry.getKey();
                String teamKey = "";
                if (teamName.contains("镇民")) teamKey = "townsfolk";
                else if (teamName.contains("外来者")) teamKey = "outsider";
                else if (teamName.contains("爪牙")) teamKey = "minion";
                else if (teamName.contains("恶魔")) teamKey = "demon";
                else if (teamName.contains("旅行者")) teamKey = "traveler";
                
                List<RoleModel> roles = teamEntry.getValue();
                for (RoleModel role : roles) {
                    if (role.getTeam() == null || role.getTeam().isEmpty()) {
                        role.setTeam(teamKey);
                    }
                    allRoles.add(role);
                }
            }
        }
    }

    private class WikiAdapter extends RecyclerView.Adapter<WikiAdapter.ViewHolder> {
        private List<RoleModel> roles;

        public WikiAdapter(List<RoleModel> roles) {
            this.roles = roles;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_role_selection, parent, false);
            return new ViewHolder(v);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            RoleModel role = roles.get(position);
            holder.tvName.setText(role.getName());
            
            String team = role.getTeam();
            String teamCn = "未知";
            int teamColor = 0xFFAAAAAA;

            if (team != null) {
                String t = team.toLowerCase();
                if (t.contains("townsfolk") || t.contains("town")) {
                    teamCn = "镇民";
                    teamColor = 0xFF4CAF50;
                } else if (t.contains("outsider")) {
                    teamCn = "外来者";
                    teamColor = 0xFF2196F3;
                } else if (t.contains("minion")) {
                    teamCn = "爪牙";
                    teamColor = 0xFFF44336;
                } else if (t.contains("demon")) {
                    teamCn = "恶魔";
                    teamColor = 0xFFB71C1C;
                } else if (t.contains("traveler")) {
                    teamCn = "旅行者";
                    teamColor = 0xFFDAA520;
                }
            }
            
            holder.tvTeam.setText("[" + teamCn + "]");
            holder.tvTeam.setTextColor(teamColor);

            if (holder.tvAbility != null) {
                holder.tvAbility.setText(role.getDescription());
            }
            
            holder.checkBox.setVisibility(View.GONE);

            // Load icon
            ImageLoader.loadRoleIcon(holder.itemView.getContext(), role, holder.ivIcon);

            holder.itemView.setOnClickListener(v -> {
                Intent intent = new Intent(WikiActivity.this, WikiDetailActivity.class);
                intent.putExtra("role_json", new Gson().toJson(role));
                startActivity(intent);
            });
        }

        @Override
        public int getItemCount() {
            return roles.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvTeam, tvAbility;
            ImageView ivIcon;
            View checkBox;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tv_role_name);
                tvTeam = itemView.findViewById(R.id.tv_role_team);
                tvAbility = itemView.findViewById(R.id.tv_role_ability);
                ivIcon = itemView.findViewById(R.id.iv_role_icon);
                checkBox = itemView.findViewById(R.id.cb_role);
            }
        }
    }
}