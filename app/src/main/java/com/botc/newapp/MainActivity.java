package com.botc.newapp;

import android.app.Activity;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MainActivity extends AppCompatActivity {

    private static final int PICK_JSON_FILE = 1;
    private RecyclerView rvScripts;
    private Button btnNext, btnGrimoireStart, btnWiki, btnImportScript, btnClearCache, btnAbout, btnHistory, btnPlayerRecord;
    private ImageButton btnMusicToggle;
    private EditText etScriptSearch;
    private View llScriptSelector;
    private android.widget.ProgressBar pbLoading;
    private List<ScriptModel> scripts = new java.util.concurrent.CopyOnWriteArrayList<>();
    private List<ScriptModel> filteredScripts = new java.util.concurrent.CopyOnWriteArrayList<>();
    private ScriptModel selectedScript;
    private ScriptAdapter adapter;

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
            setContentView(R.layout.activity_main);

            rvScripts = findViewById(R.id.rv_scripts);
            btnNext = findViewById(R.id.btn_next);
            btnGrimoireStart = findViewById(R.id.btn_grimoire_start);
            btnWiki = findViewById(R.id.btn_wiki);
            btnImportScript = findViewById(R.id.btn_import_script);
            btnClearCache = findViewById(R.id.btn_clear_cache);
            btnAbout = findViewById(R.id.btn_about);
            btnHistory = findViewById(R.id.btn_history);
            btnPlayerRecord = findViewById(R.id.btn_player_record);
            btnMusicToggle = findViewById(R.id.btn_music_toggle);
            etScriptSearch = findViewById(R.id.et_script_search);
            llScriptSelector = findViewById(R.id.ll_script_selector);
            pbLoading = findViewById(R.id.pb_loading);

            setupRecyclerView();
            setupScriptSearch();
            
            // 异步初始化和加载剧本
            new Thread(() -> {
                runOnUiThread(() -> {
                    if (pbLoading != null) pbLoading.setVisibility(View.VISIBLE);
                });
                
                initOfficialScripts();
                loadScriptFiles();
                
                runOnUiThread(() -> {
                    if (pbLoading != null) pbLoading.setVisibility(View.GONE);
                });
            }).start();

            updateMusicToggleUI();

            btnMusicToggle.setOnClickListener(v -> {
                MusicManager mm = MusicManager.getInstance(this);
                mm.setMusicEnabled(this, !mm.isMusicEnabled());
                updateMusicToggleUI();
            });

            btnHistory.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, HistoryActivity.class);
                startActivity(intent);
            });

            btnPlayerRecord.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, PlayerRecordActivity.class);
                startActivity(intent);
            });

            btnGrimoireStart.setOnClickListener(v -> {
                llScriptSelector.setVisibility(View.VISIBLE);
                if (findViewById(R.id.iv_logo) != null) {
                    findViewById(R.id.iv_logo).setVisibility(View.GONE);
                }
            });

            btnWiki.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, WikiActivity.class);
                startActivity(intent);
            });

            btnImportScript.setOnClickListener(v -> {
                openFilePicker();
            });

            btnClearCache.setOnClickListener(v -> {
                clearAppCache();
            });

            btnAbout.setOnClickListener(v -> {
                Intent intent = new Intent(MainActivity.this, AboutActivity.class);
                startActivity(intent);
            });

            findViewById(R.id.iv_close_selector).setOnClickListener(v -> {
                llScriptSelector.setVisibility(View.GONE);
                if (findViewById(R.id.iv_logo) != null) {
                    findViewById(R.id.iv_logo).setVisibility(View.VISIBLE);
                }
            });

            btnNext.setOnClickListener(v -> {
                if (selectedScript != null) {
                    Intent intent = new Intent(MainActivity.this, RoleSelectionActivity.class);
                    intent.putExtra("script_file", selectedScript.getFileName());
                    intent.putExtra("is_external", selectedScript.isExternal());
                    startActivity(intent);
                } else {
                    Toast.makeText(this, "请先选择一个剧本", Toast.LENGTH_SHORT).show();
                }
            });
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "启动失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void updateMusicToggleUI() {
        if (btnMusicToggle != null) {
            boolean enabled = MusicManager.getInstance(this).isMusicEnabled();
            btnMusicToggle.setImageResource(enabled ? 
                android.R.drawable.ic_lock_silent_mode_off : 
                android.R.drawable.ic_lock_silent_mode);
        }
    }

    private void clearAppCache() {
        try {
            File cacheDir = getCacheDir();
            if (cacheDir != null && cacheDir.isDirectory()) {
                deleteDir(cacheDir);
            }
            File externalCacheDir = getExternalCacheDir();
            if (externalCacheDir != null && externalCacheDir.isDirectory()) {
                deleteDir(externalCacheDir);
            }
            Toast.makeText(this, "缓存已清理", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(this, "清理失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private boolean deleteDir(File dir) {
        if (dir != null && dir.isDirectory()) {
            String[] children = dir.list();
            for (int i = 0; i < children.length; i++) {
                boolean success = deleteDir(new File(dir, children[i]));
                if (!success) {
                    return false;
                }
            }
            return dir.delete();
        } else if (dir != null && dir.isFile()) {
            return dir.delete();
        } else {
            return false;
        }
    }

    private void openFilePicker() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("application/json");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        startActivityForResult(Intent.createChooser(intent, "选择剧本文件"), PICK_JSON_FILE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_JSON_FILE && resultCode == Activity.RESULT_OK && data != null) {
            Uri uri = data.getData();
            if (uri != null) {
                importScript(uri);
            }
        }
    }

    private void importScript(Uri uri) {
        try {
            File scriptsDir = new File(getExternalFilesDir(null), "scripts");
            if (!scriptsDir.exists()) {
                scriptsDir.mkdirs();
            }

            String fileName = "imported_" + System.currentTimeMillis() + ".json";
            File destFile = new File(scriptsDir, fileName);

            InputStream is = getContentResolver().openInputStream(uri);
            OutputStream os = new FileOutputStream(destFile);
            byte[] buffer = new byte[1024];
            int length;
            while ((length = is.read(buffer)) > 0) {
                os.write(buffer, 0, length);
            }
            os.flush();
            os.close();
            is.close();

            Toast.makeText(this, "剧本导入成功", Toast.LENGTH_SHORT).show();
            loadScriptFiles(); // Reload list
        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "导入失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void initOfficialScripts() {
        try {
            File scriptsDir = new File(getExternalFilesDir(null), "scripts");
            if (!scriptsDir.exists()) {
                scriptsDir.mkdirs();
            }

            String[] officialFiles = getAssets().list("scripts_json");
            if (officialFiles != null) {
                for (String fileName : officialFiles) {
                    File destFile = new File(scriptsDir, fileName);
                    if (!destFile.exists()) {
                        // 如果外部存储不存在该剧本，从 assets 复制过去
                        copyAssetFile("scripts_json/" + fileName, destFile);
                        android.util.Log.i("MainActivity", "已初始化官方剧本: " + fileName);
                    }
                }
            }
        } catch (IOException e) {
            e.printStackTrace();
            android.util.Log.e("MainActivity", "初始化官方剧本失败", e);
        }
    }

    private void copyAssetFile(String assetPath, File destFile) throws IOException {
        InputStream is = null;
        OutputStream os = null;
        try {
            is = getAssets().open(assetPath);
            os = new FileOutputStream(destFile);
            byte[] buffer = new byte[1024];
            int length;
            while ((length = is.read(buffer)) > 0) {
                os.write(buffer, 0, length);
            }
            os.flush();
        } finally {
            if (os != null) os.close();
            if (is != null) is.close();
        }
    }

    private void setupRecyclerView() {
        rvScripts.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(this));
        adapter = new ScriptAdapter(filteredScripts, script -> {
            selectedScript = script;
            btnNext.setEnabled(true);
            btnNext.setAlpha(1.0f);
        });
        rvScripts.setAdapter(adapter);
    }

    private void setupScriptSearch() {
        etScriptSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                filterScripts(s.toString());
            }
        });
    }

    private void filterScripts(String query) {
        String lowerQuery = query.toLowerCase().trim();

        if (lowerQuery.isEmpty()) {
            filteredScripts.clear();
            filteredScripts.addAll(scripts);
        } else {
            filteredScripts.clear();
            for (ScriptModel script : scripts) {
                if ((script.getName() != null && script.getName().toLowerCase().contains(lowerQuery)) ||
                    (script.getAuthor() != null && script.getAuthor().toLowerCase().contains(lowerQuery))) {
                    filteredScripts.add(script);
                }
            }
        }

        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }
    }

    private void loadScriptFiles() {
        try {
            scripts.clear();
            
            // 统一从外部存储的 scripts 目录加载所有剧本
            File scriptsDir = new File(getExternalFilesDir(null), "scripts");
            if (scriptsDir.exists()) {
                File[] files = scriptsDir.listFiles((dir, name) -> name.endsWith(".json"));
                if (files != null) {
                    for (File file : files) {
                        loadScriptData(file.getAbsolutePath(), true);
                    }
                }
            }

            if (adapter != null) {
                // 排序逻辑
                java.util.Collections.sort(scripts, (s1, s2) -> {
                    java.util.Map<String, Integer> orderMap = new java.util.HashMap<>();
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
                
                filteredScripts.clear();
                filteredScripts.addAll(scripts);
                
                runOnUiThread(() -> adapter.notifyDataSetChanged());
            }
            
            if (scripts.isEmpty()) {
                runOnUiThread(() -> {
                    Toast.makeText(this, "未找到任何剧本文件，请检查 assets/scripts_json 目录", Toast.LENGTH_LONG).show();
                });
            }
        } catch (Exception e) {
            e.printStackTrace();
            runOnUiThread(() -> {
                Toast.makeText(this, "初始化加载失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            });
        }
    }

    private String getFileEncoding(String filePath) {
        java.io.BufferedInputStream bis = null;
        try {
            bis = new java.io.BufferedInputStream(new java.io.FileInputStream(filePath));
            byte[] buffer = new byte[4096];
            int length = bis.read(buffer);
            if (length <= 0) return "UTF-8";

            // Check for BOM
            if (length >= 3 && buffer[0] == (byte) 0xEF && buffer[1] == (byte) 0xBB && buffer[2] == (byte) 0xBF) return "UTF-8";
            if (length >= 2 && buffer[0] == (byte) 0xFF && buffer[1] == (byte) 0xFE) return "Unicode";
            if (length >= 2 && buffer[0] == (byte) 0xFE && buffer[1] == (byte) 0xFF) return "UTF-16BE";

            // If no BOM, check if it's valid UTF-8
            if (isUtf8(buffer, length)) {
                return "UTF-8";
            }
            return "GBK"; // Fallback to GBK for Chinese environment
        } catch (Exception e) {
            return "UTF-8";
        } finally {
            if (bis != null) {
                try { bis.close(); } catch (Exception e) {}
            }
        }
    }

    private boolean isUtf8(byte[] buffer, int length) {
        int i = 0;
        while (i < length) {
            int b = buffer[i] & 0xFF;
            if (b < 0x80) {
                i++;
                continue;
            }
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

    private void loadScriptData(String fileName, boolean isExternal) {
        try {
            byte[] content;
            if (isExternal) {
                try (InputStream fileIs = new FileInputStream(fileName)) {
                    content = readAllBytes(fileIs);
                }
            } else {
                try (InputStream assetIs = getAssets().open(fileName)) {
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

            Gson gson = new Gson();
            com.google.gson.JsonElement rootElement = com.google.gson.JsonParser.parseString(json);
            
            if (rootElement != null) {
                ScriptModel script = null;
                
                if (rootElement.isJsonArray()) {
                    com.google.gson.JsonArray array = rootElement.getAsJsonArray();
                    for (com.google.gson.JsonElement element : array) {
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
                    } else {
                        // 可能是另一种格式，比如以剧本名作为键的对象
                        for (java.util.Map.Entry<String, com.google.gson.JsonElement> entry : obj.entrySet()) {
                            if (entry.getValue().isJsonObject()) {
                                com.google.gson.JsonObject subObj = entry.getValue().getAsJsonObject();
                                if (subObj.has("id") && "_meta".equals(subObj.get("id").getAsString())) {
                                    script = gson.fromJson(subObj, ScriptModel.class);
                                    break;
                                } else if (subObj.has("镇民") || subObj.has("外来者") || subObj.has("爪牙") || subObj.has("恶魔")) {
                                    // 找到剧本名
                                    script = new ScriptModel();
                                    script.setName(entry.getKey());
                                    script.setAuthor("未知");
                                    break;
                                }
                            }
                        }
                    }
                }

                if (script == null) {
                    script = new ScriptModel();
                    String cleanName = new File(fileName).getName().replace(".json", "");
                    script.setName(cleanName);
                    script.setAuthor("未知");
                    android.util.Log.i("MainActivity", "剧本文件缺失 _meta 信息，使用文件名作为名称: " + fileName);
                }

                script.setFileName(fileName);
                script.setExternal(isExternal);
                
                if (script.getName() == null || script.getName().isEmpty()) {
                    String cleanName = new File(fileName).getName().replace(".json", "");
                    script.setName(cleanName);
                }
                
                if (script.getAuthor() == null || script.getAuthor().isEmpty()) {
                    script.setAuthor("未知");
                }
                
                scripts.add(script);
            }
        } catch (Exception e) {
            android.util.Log.e("MainActivity", "解析剧本失败: " + fileName, e);
        }
    }

    private byte[] readAllBytes(InputStream is) throws IOException {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int n;
        while ((n = is.read(buffer)) != -1) bos.write(buffer, 0, n);
        return bos.toByteArray();
    }

    @Override
    public void onBackPressed() {
        if (llScriptSelector.getVisibility() == View.VISIBLE) {
            llScriptSelector.setVisibility(View.GONE);
            if (findViewById(R.id.iv_logo) != null) {
                findViewById(R.id.iv_logo).setVisibility(View.VISIBLE);
            }
        } else {
            super.onBackPressed();
        }
    }
}
