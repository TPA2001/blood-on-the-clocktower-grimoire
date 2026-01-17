package com.botc.newapp;

import android.os.Bundle;
import android.content.SharedPreferences;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import androidx.annotation.NonNull;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.CheckBox;
import androidx.cardview.widget.CardView;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;
import java.util.UUID;
import java.util.ArrayList;
import java.io.Serializable;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.Stack;

public class GrimoireActivity extends AppCompatActivity {

    private RecyclerView rvPlayers;
    private PlayerStateAdapter adapter;
    private List<PlayerState> playerStates = new ArrayList<>();
    private View infoPanel, displayPanel, vDimBackground, infoConfigPanel, vNightShield, overviewPanel, rlHeader, llBottomActions;
    private TextView tvPlayerName, tvRoleAbility, tvScriptName, tvOverviewContent, tvOverviewStats, tvDisplayText, tvConfigRoleName, tvInfoRoleTeam;
    private View cvRoleAbility;
    private EditText etCustomDisplayText;
    private TextView tvDisplayRole1, tvDisplayRole2, tvDisplayRole3;
    private View llDisplayRole1, llDisplayRole2, llDisplayRole3;
    private ImageView ivDisplayRole1, ivDisplayRole2, ivDisplayRole3, ivDisplayMarker;
    private Button btnToggleDeath, btnAddMarker, btnNominate, btnExecute, btnChangeRole, btnRemovePlayer, btnAddTraveler;
    private Button btnNightAction, btnNextDay, btnFirstNight, btnOtherNight, btnCloseDisplay, btnFinishGame;
    private Button btnResetConfig, btnStartDisplay, btnShowLogs, btnUndo;
    private Button btnFirstNightOrder, btnOtherNightOrder;
    private ImageButton btnClosePanel, btnCloseConfig;
    private RecyclerView rvMarkerOptions, rvRoleOptions, rvPlayerOptions;
    private RecyclerView rvNightActionsInDialog; // 记录弹窗中的RecyclerView以刷新状态
    private AlertDialog nightActionsDialog; // 记录夜晚行动顺序弹窗实例
    
    private int layoutMode = 0; // 0: Circular, 1: Horizontal Sequential, 2: Vertical Sequential
    private Set<String> completedNightActions = new HashSet<>(); // 记录本晚已展示的行动项
    private NightActionData lastAutoFilledAction; // 记录最后一次自动填充的行动项
    
    private Stack<GrimoireSnapshot> undoStack = new Stack<>();

    private static class GrimoireSnapshot {
        List<PlayerState> playerStates;
        List<RoleModel> playerRoles;
        boolean isNight;
        int dayCount;
        List<String> gameLogs;
        boolean isCompleted;
        Set<String> completedNightActions;

        GrimoireSnapshot(List<PlayerState> playerStates, List<RoleModel> playerRoles, boolean isNight, int dayCount, 
                        List<String> gameLogs, boolean isCompleted, Set<String> completedNightActions) {
            this.playerStates = new ArrayList<>();
            for (PlayerState p : playerStates) {
                this.playerStates.add(p.copy());
            }
            this.playerRoles = new ArrayList<>(playerRoles);
            this.isNight = isNight;
            this.dayCount = dayCount;
            this.gameLogs = new ArrayList<>(gameLogs);
            this.isCompleted = isCompleted;
            this.completedNightActions = new HashSet<>(completedNightActions);
        }
    }

    private void saveState() {
        if (undoStack.size() >= 20) { // Limit stack size
            undoStack.remove(0);
        }
        undoStack.push(new GrimoireSnapshot(playerStates, playerRoles, isNight, dayCount, gameLogs, isCompleted, completedNightActions));
    }

    private void undo() {
        if (undoStack.isEmpty()) {
            Toast.makeText(this, "没有可撤销的操作", Toast.LENGTH_SHORT).show();
            return;
        }
        
        GrimoireSnapshot snapshot = undoStack.pop();
        
        this.playerStates.clear();
        for (PlayerState p : snapshot.playerStates) {
            this.playerStates.add(p.copy());
        }
        this.playerRoles.clear();
        this.playerRoles.addAll(snapshot.playerRoles);
        this.isNight = snapshot.isNight;
        this.dayCount = snapshot.dayCount;
        this.gameLogs.clear();
        this.gameLogs.addAll(snapshot.gameLogs);
        this.isCompleted = snapshot.isCompleted;
        this.completedNightActions.clear();
        this.completedNightActions.addAll(snapshot.completedNightActions);
        
        // Refresh UI
        buildGrimoireItems();
        adapter.notifyDataSetChanged();
        updatePhaseUI();
        updateOverview();
        
        // Hide panels if open
        if (infoPanel != null) infoPanel.setVisibility(View.GONE);
        if (infoConfigPanel != null) infoConfigPanel.setVisibility(View.GONE);
        if (displayPanel != null) displayPanel.setVisibility(View.GONE);
        if (vDimBackground != null) vDimBackground.setVisibility(View.GONE);
        if (vNightShield != null && !isNight) vNightShield.setVisibility(View.GONE);
        
        Toast.makeText(this, "已撤销上次操作", Toast.LENGTH_SHORT).show();
    }
    
    private MarkerAdapter markerAdapter;
    private RoleAdapter roleAdapter;
    private PlayerOptionAdapter playerOptionAdapter;

    private List<RoleModel> allTravelerRoles = new ArrayList<>();

    private String currentGameId;

    private String selectedMarkerImage = "";
    private List<RoleModel> selectedRolesForDisplay = new ArrayList<>();

    private PlayerState selectedPlayer;
    private int selectedPosition = -1;
    private List<RoleModel> allRolesInScript = new ArrayList<>();
    private Map<String, RoleModel> masterRoleMap = new HashMap<>();
    private List<RoleModel> playerRoles = new ArrayList<>();
    private List<RoleModel> scriptTravelerRoles = new ArrayList<>();

    public List<RoleModel> getPlayerRoles() {
        return playerRoles;
    }
    private List<String> bluffNames = new ArrayList<>();
    private List<String> globalReminders = new ArrayList<>();
    private String scriptFileName;
    private String scriptDisplayName;
    private boolean isExternal;

    private boolean isNight = true;
    private int dayCount = 1;
    
    private List<String> gameLogs = new ArrayList<>();
    private boolean isCompleted = false;

    private void insertTextAtCursor(String text) {
        if (etCustomDisplayText == null) return;
        
        int start = etCustomDisplayText.getSelectionStart();
        int end = etCustomDisplayText.getSelectionEnd();
        
        if (start < 0) {
            // 没有光标，直接追加
            etCustomDisplayText.append(text);
        } else {
            // 在光标处插入
            etCustomDisplayText.getText().replace(Math.min(start, end), Math.max(start, end), text);
        }
    }

    private void addGameLog(String message) {
        String timePrefix = isNight ? "[第" + dayCount + "夜] " : "[第" + dayCount + "天] ";
        String log = timePrefix + message;
        gameLogs.add(log);
        android.util.Log.d("GameLog", log);
    }

    private void showGameLogsDialog() {
        if (gameLogs.isEmpty()) {
            Toast.makeText(this, "目前还没有任何游戏记录", Toast.LENGTH_SHORT).show();
            return;
        }
        
        StringBuilder sb = new StringBuilder();
        for (int i = gameLogs.size() - 1; i >= 0; i--) {
            sb.append(gameLogs.get(i)).append("\n\n");
        }
        
        View dialogView = getLayoutInflater().inflate(android.R.layout.select_dialog_item, null);
        TextView textView = new TextView(this);
        textView.setText(sb.toString());
        textView.setPadding(40, 40, 40, 40);
        textView.setTextSize(14);
        textView.setTextColor(android.graphics.Color.BLACK);
        
        androidx.core.widget.NestedScrollView scrollView = new androidx.core.widget.NestedScrollView(this);
        scrollView.addView(textView);

        new AlertDialog.Builder(this)
                .setTitle("游戏过程记录 (最新在最前)")
                .setView(scrollView)
                .setPositiveButton("确定", null)
                .setNeutralButton("清空记录", (dialog, which) -> {
                    gameLogs.clear();
                    Toast.makeText(this, "游戏记录已清空", Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private List<GrimoireItem> grimoireItems = new ArrayList<>();

    private void setupRecyclerViewLayout() {
        GridLayoutManager layoutManager = new GridLayoutManager(this, 2);
        layoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override
            public int getSpanSize(int position) {
                if (adapter != null && adapter.getItemViewType(position) == GrimoireItem.TYPE_HEADER) {
                    return 2;
                }
                return 1;
            }
        });
        rvPlayers.setLayoutManager(layoutManager);
    }

    private void buildGrimoireItems() {
        grimoireItems.clear();
        
        if (layoutMode == 0) {
            // Circular arrangement in 2 columns:
            // Left column: 1, 2, 3...
            // Right column: N, N-1, N-2...
            
            grimoireItems.add(new GrimoireItem("座次表 (圆形排列)"));
            
            int n = playerStates.size();
            int rows = (n + 1) / 2;
            
            for (int i = 0; i < rows; i++) {
                // Left item (Player i+1)
                grimoireItems.add(new GrimoireItem(playerStates.get(i), i));
                
                // Right item (Player n-i)
                int rightIdx = n - 1 - i;
                if (rightIdx > i) {
                    grimoireItems.add(new GrimoireItem(playerStates.get(rightIdx), rightIdx));
                }
            }
        } else if (layoutMode == 1) {
            // Horizontal Sequential arrangement in 2 columns (1, 2 \n 3, 4...)
            grimoireItems.add(new GrimoireItem("座次表 (横向顺序)"));
            for (int i = 0; i < playerStates.size(); i++) {
                grimoireItems.add(new GrimoireItem(playerStates.get(i), i));
            }
        } else {
            // Vertical Sequential arrangement in 2 columns (1, 6 \n 2, 7...)
            grimoireItems.add(new GrimoireItem("座次表 (纵向顺序)"));
            int n = playerStates.size();
            int rows = (n + 1) / 2;
            for (int i = 0; i < rows; i++) {
                // Column 1
                grimoireItems.add(new GrimoireItem(playerStates.get(i), i));
                // Column 2
                int secondColIdx = i + rows;
                if (secondColIdx < n) {
                    grimoireItems.add(new GrimoireItem(playerStates.get(secondColIdx), secondColIdx));
                }
            }
        }
    }

    private void updatePhaseUI() {
        btnNextDay.setText(isNight ? "进入白天" : "进入夜晚");
        
        int bgColor = isNight ? getResources().getColor(R.color.botc_primary_dark_night) : getResources().getColor(R.color.botc_primary_dark);
        int textColor = isNight ? getResources().getColor(R.color.botc_on_primary_night) : getResources().getColor(R.color.botc_on_primary);
        int accentColor = isNight ? getResources().getColor(R.color.botc_accent_night) : getResources().getColor(R.color.botc_accent);
        int btnDrawable = isNight ? R.drawable.btn_modern_night : R.drawable.btn_modern;

        if (rlHeader != null) {
            rlHeader.setBackgroundColor(bgColor);
        }
        if (llBottomActions != null) {
            llBottomActions.setBackgroundColor(bgColor);
        }
        if (overviewPanel != null) {
            if (overviewPanel instanceof androidx.cardview.widget.CardView) {
                ((androidx.cardview.widget.CardView)overviewPanel).setCardBackgroundColor(
                    isNight ? getResources().getColor(R.color.botc_primary_night) : getResources().getColor(R.color.botc_primary)
                );
            }
        }

        // Update all major buttons
        Button[] buttons = {
            btnFirstNight, btnShowLogs, btnUndo, btnOtherNight,
            btnAddTraveler, btnNightAction, btnNextDay, btnFinishGame,
            btnToggleDeath, btnAddMarker, btnNominate, btnExecute,
            btnChangeRole, btnRemovePlayer, btnFirstNightOrder, btnOtherNightOrder
        };
        for (Button btn : buttons) {
            if (btn != null) {
                btn.setBackgroundResource(btnDrawable);
                btn.setTextColor(textColor);
                btn.setBackgroundTintList(null); // 清除可能存在的 Tint，以显示 Drawable 自身的颜色
            }
        }

        // Update info panel background
        if (infoPanel != null) {
            View innerLayout = infoPanel.findViewById(R.id.bg_info_layout);
            if (innerLayout != null) {
                innerLayout.setBackgroundResource(isNight ? R.drawable.bg_app_night : R.drawable.bg_app);
            }
            // Update text colors in info panel
            if (tvPlayerName != null) tvPlayerName.setTextColor(isNight ? getResources().getColor(R.color.botc_accent_night) : getResources().getColor(R.color.botc_accent));
            if (tvInfoRoleTeam != null) {
                // Keep team color or update if needed, here we just ensure it's visible
            }
            if (tvRoleAbility != null) tvRoleAbility.setTextColor(textColor);
            if (cvRoleAbility instanceof CardView) {
                ((CardView) cvRoleAbility).setCardBackgroundColor(
                    isNight ? getResources().getColor(R.color.botc_primary_night) : getResources().getColor(R.color.botc_primary)
                );
            }
        }

        // Update adapter
        if (adapter != null) {
            adapter.setNightMode(isNight);
            adapter.notifyDataSetChanged();
        }

        // Update background based on day/night
        View grimoireRoot = findViewById(R.id.grimoire_root);
        if (grimoireRoot != null) {
            grimoireRoot.setBackgroundResource(isNight ? R.drawable.ywcj : R.drawable.btcj);
        }

        if (tvScriptName != null) {
            tvScriptName.setTextColor(textColor);
            String displayName = scriptDisplayName;
            if (displayName == null || displayName.isEmpty()) {
                displayName = new java.io.File(scriptFileName).getName().replace(".json", "");
            }
            String dayText = isNight ? "第 " + dayCount + " 晚" : "第 " + dayCount + " 天";
            String fullText = dayText + "\n" + displayName;
            if (isCompleted) {
                fullText += " (已结束)";
            }
            tvScriptName.setText(fullText);
        }

        if (tvOverviewStats != null) {
            tvOverviewStats.setTextColor(textColor);
        }
        if (tvOverviewContent != null) {
            tvOverviewContent.setTextColor(accentColor);
        }
    }

    private void updateOverview() {
        if (tvOverviewStats == null || tvOverviewContent == null) return;
        
        // Count survival
        int aliveTownsfolk = 0;
        int aliveOutsiders = 0;
        int aliveMinions = 0;
        int aliveDemons = 0;
        int aliveTravelers = 0;
        int totalAlive = 0;
        
        for (PlayerState p : playerStates) {
            if (p.isAlive) {
                totalAlive++;
                String team = p.team != null ? p.team.trim().toLowerCase() : "";
                if ("townsfolk".equals(team)) aliveTownsfolk++;
                else if ("outsider".equals(team)) aliveOutsiders++;
                else if ("minion".equals(team)) aliveMinions++;
                else if ("demon".equals(team)) aliveDemons++;
                else if ("traveler".equals(team)) aliveTravelers++;
            }
        }

        StringBuilder sbStats = new StringBuilder();
        sbStats.append(String.format("存活: %d/%d  ( 镇:%d  外:%d  爪:%d  魔:%d", 
            totalAlive, playerStates.size(), aliveTownsfolk, aliveOutsiders, aliveMinions, aliveDemons));
        if (aliveTravelers > 0) {
            sbStats.append(String.format("  旅:%d", aliveTravelers));
        }
        sbStats.append(" )");
        tvOverviewStats.setText(sbStats.toString());

        if (!bluffNames.isEmpty()) {
            StringBuilder sb = new StringBuilder("恶魔伪装: ");
            for (int i = 0; i < bluffNames.size(); i++) {
                sb.append(bluffNames.get(i));
                if (i < bluffNames.size() - 1) sb.append(" / ");
            }
            tvOverviewContent.setText(sb.toString());
            tvOverviewContent.setVisibility(View.VISIBLE);
        } else {
            tvOverviewContent.setVisibility(View.GONE);
        }
    }

    private void showChangeRoleDialog() {
        if (allRolesInScript.isEmpty()) return;
        
        // 合并剧本角色和旅行者角色供选择
        List<RoleModel> combinedRoles = new ArrayList<>(allRolesInScript);
        if (!allTravelerRoles.isEmpty()) {
            combinedRoles.addAll(allTravelerRoles);
        }

        String[] items = new String[combinedRoles.size()];
        for (int i = 0; i < combinedRoles.size(); i++) {
            items[i] = combinedRoles.get(i).getName();
        }
        
        new AlertDialog.Builder(this)
                .setTitle("更换角色 (" + selectedPlayer.name + ")")
                .setItems(items, (dialog, which) -> {
                    saveState();
                    RoleModel newRole = combinedRoles.get(which);
                    String oldRoleName = selectedPlayer.roleName;
                    selectedPlayer.roleName = newRole.getName();
                    selectedPlayer.roleAbility = newRole.getAbility();
                    selectedPlayer.roleImage = newRole.getImage();
                    selectedPlayer.roleIconLocal = newRole.getIcon_local();
                    selectedPlayer.team = newRole.getTeam();
                    
                    addGameLog("为" + selectedPlayer.name + "分配了角色: " + newRole.getName() + " (原角色: " + oldRoleName + ")");
                    
                    // Update playerRoles list as well if needed
                    if (selectedPosition < playerRoles.size()) {
                        playerRoles.set(selectedPosition, newRole);
                    }
                    
                    buildGrimoireItems(); // Re-group if team changed
                    adapter.notifyDataSetChanged();
                    showInfoPanel(selectedPlayer);
                    updateOverview();
                })
                .show();
    }

    private void showAddTravelerDialog() {
        String[] categories = {"剧本中的旅行者", "全部旅行者"};
        new AlertDialog.Builder(this)
                .setTitle("选择旅行者来源")
                .setItems(categories, (dialog, which) -> {
                    if (which == 0) {
                        showTravelerSelectionDialog("剧本中的旅行者", getTravelersFromScript());
                    } else {
                        showTravelerSelectionDialog("全部旅行者", allTravelerRoles);
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private List<RoleModel> getTravelersFromScript() {
        if (!scriptTravelerRoles.isEmpty()) {
            return scriptTravelerRoles;
        }
        List<RoleModel> travelers = new ArrayList<>();
        for (RoleModel role : allRolesInScript) {
            if ("traveler".equals(role.getTeam())) {
                travelers.add(role);
            }
        }
        return travelers;
    }

    private void showTravelerSelectionDialog(String title, List<RoleModel> roles) {
        if (roles.isEmpty()) {
            Toast.makeText(this, "未找到相关的旅行者角色", Toast.LENGTH_SHORT).show();
            return;
        }

        String[] names = new String[roles.size()];
        for (int i = 0; i < roles.size(); i++) {
            names[i] = roles.get(i).getName();
        }

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setItems(names, (dialog, which) -> {
                    addTravelerDirectly(roles.get(which));
                })
                .setNegativeButton("返回", (dialog, which) -> showAddTravelerDialog())
                .show();
    }

    private void addTravelerDirectly(RoleModel role) {
        saveState();
        int travelerCount = 0;
        for (PlayerState p : playerStates) {
            if ("traveler".equals(p.team)) travelerCount++;
        }
        String name = "旅行者 " + (travelerCount + 1);

        PlayerState newTraveler = new PlayerState(
                name,
                role.getName(),
                role.getAbility(),
                role.getImage(),
                role.getIcon_local(),
                role.getTeam()
        );

        playerStates.add(newTraveler);
        playerRoles.add(role);

        addGameLog("添加了旅行者: " + name + " (" + role.getName() + ")");
        buildGrimoireItems();
        adapter.notifyDataSetChanged();
        updateOverview();
        Toast.makeText(this, "已添加旅行者: " + name, Toast.LENGTH_SHORT).show();
    }

    private void showRemovePlayerDialog() {
        if (selectedPlayer == null) return;

        new AlertDialog.Builder(this)
                .setTitle("移除玩家")
                .setMessage("确定要从本局游戏中移除玩家 " + selectedPlayer.name + " (" + selectedPlayer.roleName + ") 吗？")
                .setPositiveButton("确定移除", (dialog, which) -> {
                    saveState();
                    String removedName = selectedPlayer.name;
                    String removedRole = selectedPlayer.roleName;
                    
                    playerStates.remove(selectedPlayer);
                    if (selectedPosition >= 0 && selectedPosition < playerRoles.size()) {
                        playerRoles.remove(selectedPosition);
                    }
                    
                    addGameLog("移除了玩家: " + removedName + " (" + removedRole + ")");
                    
                    selectedPlayer = null;
                    selectedPosition = -1;
                    infoPanel.setVisibility(View.GONE);
                    vDimBackground.setVisibility(View.GONE);
                    
                    buildGrimoireItems();
                    adapter.notifyDataSetChanged();
                    updateOverview();
                    Toast.makeText(this, "已移除玩家: " + removedName, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    @Override
    public void onBackPressed() {
        if (displayPanel.getVisibility() == View.VISIBLE) {
            if (isNight) {
                showNightActionsDialog();
                displayPanel.setVisibility(View.GONE);
            } else {
                displayPanel.setVisibility(View.GONE);
                infoConfigPanel.setVisibility(View.VISIBLE);
                if (vNightShield != null) vNightShield.setVisibility(View.GONE);
            }
            return;
        }
        if (infoConfigPanel.getVisibility() == View.VISIBLE) {
            if (isNight) {
                showNightActionsDialog();
                infoConfigPanel.setVisibility(View.GONE);
            } else {
                infoConfigPanel.setVisibility(View.GONE);
                if (vNightShield != null) vNightShield.setVisibility(View.GONE);
            }
            return;
        }
        
        // 如果行动顺序弹窗正在显示，返回键应先关闭它并隐藏遮罩
        if (nightActionsDialog != null && nightActionsDialog.isShowing()) {
            nightActionsDialog.dismiss();
            if (vNightShield != null) vNightShield.setVisibility(View.GONE);
            return;
        }

        if (infoPanel.getVisibility() == View.VISIBLE) {
            infoPanel.setVisibility(View.GONE);
            vDimBackground.setVisibility(View.GONE);
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("退出本局游戏")
                .setMessage("确定要退出当前对局吗？进度将会保存。")
                .setPositiveButton("退出", (dialog, which) -> super.onBackPressed())
                .setNegativeButton("取消", null)
                .show();
    }

    @Override
    protected void onResume() {
        super.onResume();
        MusicManager.getInstance(this).startMusic(this);
    }

    @Override
    protected void onPause() {
        super.onPause();
        saveGameState();
        MusicManager.getInstance(this).pauseMusic();
    }

    private void saveGameState() {
        if (isCompleted) return;
        try {
            SharedPreferences sp = getSharedPreferences("game_history", MODE_PRIVATE);
            String historyJson = sp.getString("history_list", "[]");
            Gson gson = new Gson();
            Type listType = new TypeToken<ArrayList<GameRecord>>(){}.getType();
            ArrayList<GameRecord> historyList = gson.fromJson(historyJson, listType);

            GameRecord currentRecord = null;
            for (GameRecord record : historyList) {
                if (record.getId().equals(currentGameId)) {
                    currentRecord = record;
                    break;
                }
            }

            if (currentRecord == null) {
                currentRecord = new GameRecord();
                currentRecord.setId(currentGameId);
                historyList.add(0, currentRecord);
            }

            currentRecord.setSaveTime(System.currentTimeMillis());
            currentRecord.setScriptName(scriptFileName);
            currentRecord.setPlayerStatesJson(gson.toJson(playerStates));
            currentRecord.setGameLogsJson(gson.toJson(gameLogs));
            currentRecord.setBluffsJson(gson.toJson(bluffNames));
            currentRecord.setExternal(isExternal);
            currentRecord.setNight(isNight);
            currentRecord.setDayCount(dayCount);

            SharedPreferences.Editor editor = sp.edit();
            editor.putString("history_list", gson.toJson(historyList));
            editor.putBoolean("has_ongoing_game", !currentRecord.isCompleted());
            editor.apply();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showFinishGameDialog() {
        new AlertDialog.Builder(this)
                .setTitle("结束对局")
                .setMessage("确定要结束本局游戏吗？结束后对局将移至历史记录且不可继续。")
                .setPositiveButton("结束", (dialog, which) -> finishGame())
                .setNegativeButton("取消", null)
                .show();
    }

    private void finishGame() {
        try {
            SharedPreferences sp = getSharedPreferences("game_history", MODE_PRIVATE);
            String historyJson = sp.getString("history_list", "[]");
            Gson gson = new Gson();
            Type listType = new TypeToken<ArrayList<GameRecord>>(){}.getType();
            ArrayList<GameRecord> historyList = gson.fromJson(historyJson, listType);

            boolean found = false;
            for (GameRecord record : historyList) {
                if (record.getId().equals(currentGameId)) {
                    record.setCompleted(true);
                    record.setSaveTime(System.currentTimeMillis());
                    record.setPlayerStatesJson(gson.toJson(playerStates));
                    record.setGameLogsJson(gson.toJson(gameLogs));
                    record.setBluffsJson(gson.toJson(bluffNames));
                    record.setNight(isNight);
                    record.setDayCount(dayCount);
                    found = true;
                    break;
                }
            }

            if (!found) {
                GameRecord record = new GameRecord();
                record.setId(currentGameId);
                record.setScriptName(scriptFileName);
                record.setPlayerStatesJson(gson.toJson(playerStates));
                record.setGameLogsJson(gson.toJson(gameLogs));
                record.setBluffsJson(gson.toJson(bluffNames));
                record.setExternal(isExternal);
                record.setNight(isNight);
                record.setDayCount(dayCount);
                record.setCompleted(true);
                historyList.add(0, record);
            }

            sp.edit().putString("history_list", gson.toJson(historyList)).apply();
            Toast.makeText(this, "对局已结束", Toast.LENGTH_SHORT).show();
            finish();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            setContentView(R.layout.activity_grimoire);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "界面加载失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        scriptFileName = getIntent().getStringExtra("script_file");
        isExternal = getIntent().getBooleanExtra("is_external", false);
        currentGameId = getIntent().getStringExtra("game_id");
        if (currentGameId == null) {
            currentGameId = UUID.randomUUID().toString();
        }

        List<PlayerState> passedStates = null;
        try {
            passedStates = (List<PlayerState>) getIntent().getSerializableExtra("player_states");
        } catch (Exception e) {
            e.printStackTrace();
            android.util.Log.e("GrimoireActivity", "获取 player_states 失败: " + e.getMessage());
            Toast.makeText(this, "玩家数据解析失败: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
        
        List<String> finalRoleNames = getIntent().getStringArrayListExtra("final_roles");
        List<String> playerNamesExtra = getIntent().getStringArrayListExtra("player_names");
        List<String> bluffs = getIntent().getStringArrayListExtra("bluffs");
        if (bluffs != null) {
            bluffNames.addAll(bluffs);
        }

        if (scriptFileName == null) {
            Toast.makeText(this, "错误: 未能获取剧本文件", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        boolean isResume = getIntent().getBooleanExtra("is_resume", false);
        if (isResume) {
            List<String> logs = (List<String>) getIntent().getSerializableExtra("game_logs");
            if (logs != null) {
                gameLogs.clear();
                gameLogs.addAll(logs);
            }
            isNight = getIntent().getBooleanExtra("is_night", true);
            dayCount = getIntent().getIntExtra("day_count", 1);
        } else {
            // 新游戏，记录初始信息
            addGameLog("==== 建立游戏 ====");
            if (bluffNames != null && !bluffNames.isEmpty()) {
                StringBuilder bluffsLog = new StringBuilder("不在场角色 (恶魔伪装): ");
                for (int i = 0; i < bluffNames.size(); i++) {
                    bluffsLog.append(bluffNames.get(i));
                    if (i < bluffNames.size() - 1) bluffsLog.append("、");
                }
                addGameLog(bluffsLog.toString());
            }
        }
        isCompleted = getIntent().getBooleanExtra("is_completed", false);

        List<RoleModel> selectedTravelers = (List<RoleModel>) getIntent().getSerializableExtra("selected_travelers");
        if (selectedTravelers != null) {
            scriptTravelerRoles.addAll(selectedTravelers);
        }

        if (passedStates != null) {
            loadScriptData();
            playerStates.addAll(passedStates);
            mapRolesFromStates(passedStates);
            
            // 如果是新游戏，记录角色分配
            if (!isResume) {
                for (PlayerState ps : playerStates) {
                    addGameLog(ps.name + " 成为 " + ps.roleName);
                }
            }
        } else if (finalRoleNames != null) {
            loadScriptData();
            mapRoles(finalRoleNames);
            // Initialize PlayerStates from playerRoles
            for (int i = 0; i < playerRoles.size(); i++) {
                RoleModel role = playerRoles.get(i);
                String pName = (playerNamesExtra != null && i < playerNamesExtra.size()) 
                    ? playerNamesExtra.get(i) : "玩家 " + (i + 1);
                
                PlayerState ps = new PlayerState(
                    pName, 
                    role.getName(), 
                    role.getAbility(), 
                    role.getImage(), 
                    role.getIcon_local(),
                    role.getTeam()
                );
                playerStates.add(ps);
                addGameLog(pName + " 成为 " + role.getName());
            }
        } else {
            Toast.makeText(this, "错误: 未能获取玩家数据", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        rvPlayers = findViewById(R.id.rv_players);
        infoPanel = findViewById(R.id.info_panel);
        tvPlayerName = findViewById(R.id.tv_player_name);
        tvInfoRoleTeam = findViewById(R.id.tv_info_role_team);
        tvRoleAbility = findViewById(R.id.tv_role_ability);
        cvRoleAbility = findViewById(R.id.cv_role_ability);
        btnUndo = findViewById(R.id.btn_undo);

        btnToggleDeath = findViewById(R.id.btn_toggle_death);
        btnAddMarker = findViewById(R.id.btn_add_marker);
        btnNominate = findViewById(R.id.btn_nominate);
        btnExecute = findViewById(R.id.btn_execute);
        btnChangeRole = findViewById(R.id.btn_change_role);
        btnRemovePlayer = findViewById(R.id.btn_remove_player);
        btnAddTraveler = findViewById(R.id.btn_add_traveler);
        btnClosePanel = findViewById(R.id.btn_close_panel);
        btnNightAction = findViewById(R.id.btn_night_action);
        btnNextDay = findViewById(R.id.btn_next_day);
        btnFinishGame = findViewById(R.id.btn_finish_game);
        btnFirstNight = findViewById(R.id.btn_first_night);
        btnOtherNight = findViewById(R.id.btn_other_night);
        btnFirstNightOrder = findViewById(R.id.btn_first_night_order);
        btnOtherNightOrder = findViewById(R.id.btn_other_night_order);
        tvScriptName = findViewById(R.id.tv_script_name);
        tvOverviewContent = findViewById(R.id.tv_overview_content);
        tvOverviewStats = findViewById(R.id.tv_overview_stats);
        overviewPanel = findViewById(R.id.overview_panel);
        rlHeader = findViewById(R.id.rl_header);
        llBottomActions = findViewById(R.id.ll_bottom_actions);
        vDimBackground = findViewById(R.id.v_dim_background);
        vNightShield = findViewById(R.id.v_night_shield);
        
        displayPanel = findViewById(R.id.display_panel);
        ivDisplayRole1 = findViewById(R.id.iv_display_role1);
        ivDisplayRole2 = findViewById(R.id.iv_display_role2);
        ivDisplayRole3 = findViewById(R.id.iv_display_role3);
        tvDisplayRole1 = findViewById(R.id.tv_display_role1);
        tvDisplayRole2 = findViewById(R.id.tv_display_role2);
        tvDisplayRole3 = findViewById(R.id.tv_display_role3);
        llDisplayRole1 = findViewById(R.id.ll_display_role1);
        llDisplayRole2 = findViewById(R.id.ll_display_role2);
        llDisplayRole3 = findViewById(R.id.ll_display_role3);
        ivDisplayMarker = findViewById(R.id.iv_display_marker);
        tvDisplayText = findViewById(R.id.tv_display_text);
        btnCloseDisplay = findViewById(R.id.btn_close_display);

        infoConfigPanel = findViewById(R.id.info_config_panel);
        btnCloseConfig = findViewById(R.id.btn_close_config);
        btnResetConfig = findViewById(R.id.btn_reset_config);
        btnStartDisplay = findViewById(R.id.btn_start_display);
        btnShowLogs = findViewById(R.id.btn_show_logs);
        etCustomDisplayText = findViewById(R.id.et_custom_display_text);
        rvMarkerOptions = findViewById(R.id.rv_marker_options);
        rvRoleOptions = findViewById(R.id.rv_role_options);
        rvPlayerOptions = findViewById(R.id.rv_player_options);
        tvConfigRoleName = findViewById(R.id.tv_config_role_name);

        if (isCompleted) {
            btnNextDay.setVisibility(View.GONE);
            btnFinishGame.setVisibility(View.GONE);
            btnNightAction.setVisibility(View.GONE);
        }

        buildGrimoireItems();
        updateOverview();
        adapter = new PlayerStateAdapter(grimoireItems, (originalPosition, state) -> {
            selectedPosition = originalPosition;
            selectedPlayer = state;
            showInfoPanel(state);
        });
        adapter.setCircularLayout(layoutMode == 0);
        adapter.setOnHeaderClickListener(() -> {
            layoutMode = (layoutMode + 1) % 3;
            buildGrimoireItems();
            adapter.setCircularLayout(layoutMode == 0);
            adapter.notifyDataSetChanged();
            updatePhaseUI();
        });
        adapter.setOnGhostVoteClickListener((position, state) -> {
            if (isCompleted) return;
            saveState();
            state.hasGhostVote = !state.hasGhostVote;
            adapter.notifyDataSetChanged();
        });
        
        setupRecyclerViewLayout();
        rvPlayers.setAdapter(adapter);

        updatePhaseUI();

        btnUndo.setOnClickListener(v -> undo());

        btnToggleDeath.setOnClickListener(v -> {
            if (selectedPlayer != null && selectedPosition != -1) {
                saveState();
                selectedPlayer.isAlive = !selectedPlayer.isAlive;
                addGameLog(selectedPlayer.name + (selectedPlayer.isAlive ? " 复活了" : " 死亡了"));
                if (!selectedPlayer.isAlive) {
                    selectedPlayer.hasGhostVote = true; // Give ghost vote when player dies
                }
                btnToggleDeath.setText(selectedPlayer.isAlive ? "标记死亡" : "复活玩家");
                adapter.notifyDataSetChanged(); 
                updateOverview();
            }
        });

        btnAddMarker.setOnClickListener(v -> {
            if (selectedPlayer != null) {
                showMarkerDialog();
            }
        });

        btnNominate.setOnClickListener(v -> {
            if (selectedPlayer != null) {
                showNominationDialog(selectedPlayer);
            }
        });

        btnExecute.setOnClickListener(v -> {
            if (selectedPlayer != null) {
                new AlertDialog.Builder(this)
                        .setTitle("确认处决")
                .setMessage("确定要处决玩家 " + selectedPlayer.name + " 吗？\n(处决将标记死亡并计入掘墓人信息)")
                .setPositiveButton("处决", (dialog, which) -> {
                    saveState();
                    if (selectedPlayer.isAlive) {
                        selectedPlayer.isAlive = false;
                        selectedPlayer.hasGhostVote = true;
                    }
                    addGameLog("处决了 " + selectedPlayer.name + " (" + selectedPlayer.roleName + ")");
                            adapter.notifyDataSetChanged();
                            updateOverview();
                            infoPanel.setVisibility(View.GONE);
                            vDimBackground.setVisibility(View.GONE);
                            Toast.makeText(this, selectedPlayer.name + " 已被处决", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("取消", null)
                        .show();
            }
        });

        btnChangeRole.setOnClickListener(v -> {
            if (selectedPlayer != null) {
                showChangeRoleDialog();
            }
        });

        btnRemovePlayer.setOnClickListener(v -> {
            if (selectedPlayer != null) {
                showRemovePlayerDialog();
            }
        });

        btnAddTraveler.setOnClickListener(v -> {
            showAddTravelerDialog();
        });

        btnShowLogs.setOnClickListener(v -> {
            showGameLogsDialog();
        });

        btnClosePanel.setOnClickListener(v -> {
            infoPanel.setVisibility(View.GONE);
            vDimBackground.setVisibility(View.GONE);
        });
        
        vDimBackground.setOnClickListener(v -> {
            infoPanel.setVisibility(View.GONE);
            vDimBackground.setVisibility(View.GONE);
        });

        btnNightAction.setOnClickListener(v -> {
            showInfoConfigPanel();
        });

        btnCloseConfig.setOnClickListener(v -> {
            infoConfigPanel.setVisibility(View.GONE);
            if (isNight) {
                showNightActionsDialog();
            } else {
                if (vNightShield != null) {
                    vNightShield.setVisibility(View.GONE);
                }
            }
        });
        
        btnResetConfig.setOnClickListener(v -> {
            if (etCustomDisplayText != null) {
                etCustomDisplayText.setText("");
            }
            selectedMarkerImage = "";
            selectedRolesForDisplay.clear();
            updateConfigOptions();
        });

        btnStartDisplay.setOnClickListener(v -> {
            String currentText = etCustomDisplayText != null ? etCustomDisplayText.getText().toString().trim() : "";
            if (currentText.isEmpty() && selectedRolesForDisplay.isEmpty()) {
                Toast.makeText(this, "请选择要展示的信息或角色", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // 记录该行动已完成
            if (lastAutoFilledAction != null) {
                saveState();
                completedNightActions.add(lastAutoFilledAction.roleName);
                // 如果行动顺序弹窗还开着，刷新它的列表状态
                if (rvNightActionsInDialog != null && rvNightActionsInDialog.getAdapter() != null) {
                    rvNightActionsInDialog.getAdapter().notifyDataSetChanged();
                }
            }
            
            infoConfigPanel.setVisibility(View.GONE);
            showDisplayPanel();
        });

        if (btnShowLogs != null) {
            btnShowLogs.setOnClickListener(v -> showGameLogsDialog());
        }

        btnFinishGame.setOnClickListener(v -> showFinishGameDialog());
        btnFirstNight.setOnClickListener(v -> {
            showNightActionsDialog(true);
        });

        btnOtherNight.setOnClickListener(v -> {
            showNightActionsDialog(false);
        });

        btnCloseDisplay.setOnClickListener(v -> {
            if (isNight) {
                // 夜晚展示完成后，自动回到行动顺序列表
                // 优化：先打开新弹窗，再隐藏旧面板，避免闪烁背景
                showNightActionsDialog();
                displayPanel.setVisibility(View.GONE);
            } else {
                // 非夜晚则回到配置面板
                infoConfigPanel.setVisibility(View.VISIBLE);
                displayPanel.setVisibility(View.GONE);
            }
        });
        
        btnNextDay.setOnClickListener(v -> {
            String title = isNight ? "进入白天" : "进入夜晚";
            String message = isNight ? "确认进入白天吗？" : "确认进入夜晚吗？";
            new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(message)
                .setPositiveButton("确认", (d, w) -> {
                    saveState();
                    if (!isNight) {
                        dayCount++;
                    }
                    isNight = !isNight;
                    if (isNight) {
                        completedNightActions.clear();
                    }
                    addGameLog("进入了 " + (isNight ? "第 " + dayCount + " 夜" : "第 " + dayCount + " 天"));
                    updatePhaseUI();
                    if (isNight) {
                        showNightActionsDialog();
                    } else {
                        // 进入白天时，移除遮罩
                        if (vNightShield != null) {
                            vNightShield.setVisibility(View.GONE);
                        }
                    }
                })
                .setNegativeButton("取消", null)
                .show();
        });

        // 保存初始状态，以便能够撤销到最开始
        saveState();
    }

    private void showNominationDialog(PlayerState target) {
        // List of players who can nominate
        List<String> playerNames = new ArrayList<>();
        for (PlayerState p : playerStates) {
            playerNames.add(p.name);
        }
        String[] items = playerNames.toArray(new String[0]);
        
        new AlertDialog.Builder(this)
                .setTitle("谁发起了提名？")
                .setItems(items, (dialog, which) -> {
                    saveState();
                    String nominator = items[which];
                    target.markers.add(new MarkerModel("被提名", "", nominator));
                    addGameLog(nominator + " 提名了 " + target.name + " (" + target.roleName + ")");
                    adapter.notifyDataSetChanged();
                    Toast.makeText(this, nominator + " 提名了 " + target.roleName, Toast.LENGTH_SHORT).show();
                })
                .show();
    }

    private void showAllRolesDialog() {
        StringBuilder sb = new StringBuilder();
        
        // Count survival
        int aliveTownsfolk = 0;
        int aliveOutsiders = 0;
        int aliveMinions = 0;
        int aliveDemons = 0;
        int totalAlive = 0;
        
        for (PlayerState p : playerStates) {
            if (p.isAlive) {
                totalAlive++;
                String team = p.team;
                if ("townsfolk".equals(team)) aliveTownsfolk++;
                else if ("outsider".equals(team)) aliveOutsiders++;
                else if ("minion".equals(team)) aliveMinions++;
                else if ("demon".equals(team)) aliveDemons++;
            }
        }

        sb.append("【当前存活统计】\n");
        sb.append("总人数: ").append(totalAlive).append(" / ").append(playerRoles.size()).append("\n");
        sb.append("镇民: ").append(aliveTownsfolk).append(" | ");
        sb.append("外来者: ").append(aliveOutsiders).append(" | ");
        sb.append("爪牙: ").append(aliveMinions).append(" | ");
        sb.append("恶魔: ").append(aliveDemons).append("\n\n");

        if (!bluffNames.isEmpty()) {
            sb.append("【恶魔的伪装】\n");
            for (int i = 0; i < bluffNames.size(); i++) {
                sb.append(bluffNames.get(i));
                if (i < bluffNames.size() - 1) sb.append(" / ");
            }
            sb.append("\n\n");
        }

        sb.append("【玩家角色列表】\n");
        for (int i = 0; i < playerStates.size(); i++) {
            PlayerState p = playerStates.get(i);
            sb.append(i + 1).append(". ").append(p.roleName);
            if (!p.isAlive) {
                sb.append(" (已死亡)");
            }
            sb.append("\n");
        }

        new AlertDialog.Builder(this)
                .setTitle("本局魔典信息")
                .setMessage(sb.toString())
                .setPositiveButton("确定", null)
                .show();
    }

    private void showInfoPanel(PlayerState state) {
        if (state == null) return;
        
        infoPanel.setVisibility(View.VISIBLE);
        vDimBackground.setVisibility(View.VISIBLE);
        tvPlayerName.setText(state.name);
        if (state.roleAbility != null && !state.roleAbility.isEmpty()) {
            tvRoleAbility.setText(state.roleAbility);
            if (cvRoleAbility != null) cvRoleAbility.setVisibility(View.VISIBLE);
        } else {
            if (cvRoleAbility != null) cvRoleAbility.setVisibility(View.GONE);
        }
        btnToggleDeath.setText(state.isAlive ? "标记死亡" : "复活玩家");

        ImageView ivIcon = findViewById(R.id.iv_info_role_icon);
        if (ivIcon != null) {
            // Re-construct RoleModel for ImageLoader
            RoleModel dummyRole = new RoleModel();
            dummyRole.setName(state.roleName);
            dummyRole.setImage(state.roleImage);
            dummyRole.setIcon_local(state.roleIconLocal);
            dummyRole.setTeam(state.team);
            ImageLoader.loadRoleIcon(this, dummyRole, ivIcon);
        }

        TextView tvTeam = findViewById(R.id.tv_info_role_team);
        if (tvTeam != null) {
            String teamCn = getTeamCn(state.team);
            int teamColor = getTeamColor(state.team);
            tvTeam.setText("[" + teamCn + "]");
            tvTeam.setTextColor(teamColor);
        }

        if (isCompleted) {
            btnToggleDeath.setEnabled(false);
            btnToggleDeath.setAlpha(0.5f);
            btnAddMarker.setEnabled(false);
            btnAddMarker.setAlpha(0.5f);
            btnNominate.setEnabled(false);
            btnNominate.setAlpha(0.5f);
            btnChangeRole.setEnabled(false);
            btnChangeRole.setAlpha(0.5f);
            btnFirstNight.setEnabled(false);
            btnFirstNight.setAlpha(0.5f);
            btnOtherNight.setEnabled(false);
            btnOtherNight.setAlpha(0.5f);
        } else {
            btnToggleDeath.setEnabled(true);
            btnToggleDeath.setAlpha(1.0f);
            btnAddMarker.setEnabled(true);
            btnAddMarker.setAlpha(1.0f);
            btnNominate.setEnabled(true);
            btnNominate.setAlpha(1.0f);
            btnChangeRole.setEnabled(true);
            btnChangeRole.setAlpha(1.0f);
            btnFirstNight.setEnabled(true);
            btnFirstNight.setAlpha(1.0f);
            btnOtherNight.setEnabled(true);
            btnOtherNight.setAlpha(1.0f);
        }
    }

    private void showMarkerDialog() {
        if (selectedPlayer == null || selectedPosition == -1 || selectedPosition >= playerRoles.size()) return;

        RoleModel selectedRole = playerRoles.get(selectedPosition);
        List<String> allReminders = new ArrayList<>();
        // 1. Role specific reminders
        if (selectedRole != null && selectedRole.getReminders() != null) {
            allReminders.addAll(selectedRole.getReminders());
        }
        
        // 2. Global reminders (Poisoned, Drunk, etc.)
        for (String gr : globalReminders) {
            if (!allReminders.contains(gr)) {
                allReminders.add(gr);
            }
        }
        
        // Add some default global ones if list is empty
        if (allReminders.isEmpty()) {
            allReminders.add("中毒");
            allReminders.add("醉酒");
        }
        
        // Ensure specific role markers are available
        if (!allReminders.contains("被认为是邪恶势力")) {
            allReminders.add("被认为是邪恶势力");
        }
        if (!allReminders.contains("被当作恶魔")) {
            allReminders.add("被当作恶魔");
        }
        
        // Add more common status markers
        String[] commonStatuses = {
            "中毒", "醉酒", "被保护", "今晚死亡", "无法投票", 
            "疯子", "已发起提名", "已发起投票"
        };
        for (String status : commonStatuses) {
            if (!allReminders.contains(status)) {
                allReminders.add(status);
            }
        }

        String[] items = allReminders.toArray(new String[0]);
        new AlertDialog.Builder(this)
                .setTitle("选择标记 (" + selectedPlayer.roleName + ")")
                .setItems(items, (dialog, which) -> {
                    saveState();
                    String markerName = items[which];
                    // Check if marker already exists, if so remove it (toggle behavior)
                    boolean removed = false;
                    for (int i = 0; i < selectedPlayer.markers.size(); i++) {
                        if (selectedPlayer.markers.get(i).getName().equals(markerName)) {
                            selectedPlayer.markers.remove(i);
                            removed = true;
                            break;
                        }
                    }
                    if (!removed) {
                        selectedPlayer.markers.add(new MarkerModel(markerName, "", selectedPlayer.roleName));
                        addGameLog("为" + selectedPlayer.name + "添加了标记: " + markerName);
                    } else {
                        addGameLog("移除了" + selectedPlayer.name + "的标记: " + markerName);
                    }
                    adapter.notifyDataSetChanged();
                })
                .setNeutralButton("自定义", (dialog, which) -> {
                    showCustomMarkerDialog();
                })
                .show();
    }

    private void showCustomMarkerDialog() {
        android.widget.EditText et = new android.widget.EditText(this);
        new AlertDialog.Builder(this)
                .setTitle("输入自定义标记内容")
                .setView(et)
                .setPositiveButton("确定", (dialog, which) -> {
                    String markerName = et.getText().toString().trim();
                    if (!markerName.isEmpty()) {
                        saveState();
                        selectedPlayer.markers.add(new MarkerModel(markerName, "", "Custom"));
                        addGameLog("为" + selectedPlayer.name + "添加了自定义标记: " + markerName);
                        adapter.notifyDataSetChanged();
                    }
                })
                .setNegativeButton("取消", null)
                .show();
    }

    public static class NightActionData {
        public String roleName;
        public String reminder;
        public int order;
        public List<String> playersInPlay = new ArrayList<>();
        public List<String> markersInfo = new ArrayList<>();
        public boolean isInPlay = false;

        public NightActionData(String roleName, String reminder, int order) {
            this.roleName = roleName;
            this.reminder = reminder;
            this.order = order;
        }
    }

    private List<NightActionData> currentNightActions = new ArrayList<>();

    private void showNightActionsDialog(boolean isFirstNight) {
        // 进入夜晚模式或打开弹窗时，激活物理遮罩，彻底杜绝魔典露出
        if (vNightShield != null) {
            vNightShield.setVisibility(View.VISIBLE);
            vNightShield.bringToFront();
        }
        
        prepareNightActions(isFirstNight);

        if (currentNightActions.isEmpty()) {
            Toast.makeText(this, "当前夜晚没有行动", Toast.LENGTH_SHORT).show();
            return;
        }

        View dialogView = getLayoutInflater().inflate(R.layout.dialog_night_actions, null);
        RecyclerView rvActions = dialogView.findViewById(R.id.rv_night_actions);
        Button btnClose = dialogView.findViewById(R.id.btn_close_night_actions);
        TextView tvTitle = dialogView.findViewById(R.id.tv_night_dialog_title);
        CheckBox cbFilter = dialogView.findViewById(R.id.cb_filter_in_play);

        tvTitle.setText(isFirstNight ? "首夜行动顺序" : "非首夜行动顺序");

        nightActionsDialog = new AlertDialog.Builder(this, R.style.OpaqueDialog)
                .setView(dialogView)
                .create();

        // 优化：在对话框显示后再隐藏配置面板，防止闪烁魔典背景
        nightActionsDialog.setOnShowListener(dialog -> {
            if (infoConfigPanel != null && infoConfigPanel.getVisibility() == View.VISIBLE) {
                infoConfigPanel.setVisibility(View.GONE);
            }
        });

        rvActions.setLayoutManager(new LinearLayoutManager(this));
        rvNightActionsInDialog = rvActions; // 保存引用
        
        // 创建适配器，支持过滤
        final List<NightActionData> allActions = new ArrayList<>(currentNightActions);
        final List<NightActionData> filteredActions = new ArrayList<>();
        
        // 默认开启“只显示在场”过滤
        cbFilter.setChecked(true);
        for (NightActionData action : allActions) {
            if (action.isInPlay) {
                filteredActions.add(action);
            }
        }
        
        final NightActionAdapter adapter = new NightActionAdapter(filteredActions);
        rvActions.setAdapter(adapter);

        cbFilter.setOnCheckedChangeListener((buttonView, isChecked) -> {
            filteredActions.clear();
            if (isChecked) {
                for (NightActionData action : allActions) {
                    if (action.isInPlay) {
                        filteredActions.add(action);
                    }
                }
            } else {
                filteredActions.addAll(allActions);
            }
            adapter.notifyDataSetChanged();
        });

        nightActionsDialog.setOnDismissListener(dialog -> {
            // 无论是不是夜晚，只要关闭了行动顺序弹窗，且当前没有在配置或展示，就隐藏遮罩
            if (infoConfigPanel.getVisibility() != View.VISIBLE && displayPanel.getVisibility() != View.VISIBLE) {
                if (vNightShield != null) {
                    vNightShield.setVisibility(View.GONE);
                }
            }
        });

        btnClose.setOnClickListener(v -> {
            if (nightActionsDialog != null) {
                nightActionsDialog.dismiss();
            }
        });

        nightActionsDialog.show();
    }

    private class NightActionAdapter extends RecyclerView.Adapter<NightActionAdapter.ViewHolder> {
        private List<NightActionData> actions;

        NightActionAdapter(List<NightActionData> actions) {
            this.actions = actions;
        }

        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = getLayoutInflater().inflate(R.layout.item_night_action, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            NightActionData action = actions.get(position);
            
            // 检查是否已展示
            boolean isCompleted = completedNightActions.contains(action.roleName);
            
            // 按照要求：不管是否完成或在场，统一显示效果
            holder.tvTagInfo.setText(action.roleName);
            holder.tvTagInfo.setVisibility(View.VISIBLE);
            
            // 隐藏原来的角色名，因为它已经作为标签显示在左上角了
            holder.tvRoleName.setVisibility(View.GONE);
            
            holder.tvPlayerInfo.setVisibility(View.VISIBLE);
            
            // 已完成的项亮度降低（半透明）
            if (isCompleted) {
                holder.itemView.setAlpha(0.4f);
            } else {
                holder.itemView.setAlpha(1.0f);
            }
            
            // 填充玩家信息（如果有）
            if (action.playersInPlay != null && !action.playersInPlay.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < action.playersInPlay.size(); i++) {
                    sb.append(action.playersInPlay.get(i));
                    if (i < action.playersInPlay.size() - 1) sb.append(", ");
                }
                holder.tvPlayerInfo.setText(sb.toString());
            } else {
                holder.tvPlayerInfo.setText(""); // 或者不显示任何内容
            }
            
            holder.tvReminder.setText(action.reminder);

            if (!action.markersInfo.isEmpty()) {
                holder.tvMarkerTips.setVisibility(View.VISIBLE);
                StringBuilder sb = new StringBuilder("【标记提示】");
                for (String info : action.markersInfo) {
                    sb.append("\n• ").append(info);
                }
                holder.tvMarkerTips.setText(sb.toString());
            } else {
                holder.tvMarkerTips.setVisibility(View.GONE);
            }

            // 添加点击事件：自动填充并跳转到配置界面（而非直接展示）
            holder.itemView.setOnClickListener(v -> {
                autoFillInfoConfig(action);
                showInfoConfigPanel(); // 跳转到配置界面，让说书人确认后再展示
                
                // 优化：使用 postDelayed 延迟关闭弹窗，确保配置界面已经渲染完成，避免闪烁魔典背景
                v.postDelayed(() -> {
                    if (nightActionsDialog != null && nightActionsDialog.isShowing()) {
                        nightActionsDialog.dismiss();
                    }
                }, 100);
            });
        }

        private void autoFillInfoConfig(NightActionData action) {
        lastAutoFilledAction = action; // 记录最后一次自动填充的行动项
        if (tvConfigRoleName != null) {
            tvConfigRoleName.setText("正在配置: " + action.roleName);
        }
        // 重置之前的选择
        if (etCustomDisplayText != null) {
            etCustomDisplayText.setText("");
        }
        selectedRolesForDisplay.clear();
        
        String autoText = "";

        if ("爪牙信息".equals(action.roleName)) {
            // 查找恶魔玩家
            String demonInfo = "";
            for (int i = 0; i < playerStates.size(); i++) {
                PlayerState ps = playerStates.get(i);
                if ("demon".equals(ps.team)) {
                    demonInfo = (i + 1) + "号是恶魔";
                    RoleModel demonRole = masterRoleMap.get(ps.roleName);
                    if (demonRole != null) {
                        selectedRolesForDisplay.add(demonRole);
                    }
                    break;
                }
            }
            autoText = demonInfo.isEmpty() ? "他是恶魔" : demonInfo;
        } else if ("恶魔信息".equals(action.roleName)) {
            // 查找所有爪牙
            List<PlayerState> minionsInPlay = new ArrayList<>();
            for (PlayerState ps : playerStates) {
                if ("minion".equals(ps.team)) {
                    minionsInPlay.add(ps);
                }
            }
            
            StringBuilder demonInfo = new StringBuilder();
            if (!minionsInPlay.isEmpty()) {
                demonInfo.append("你的爪牙是：\n");
                for (int i = 0; i < minionsInPlay.size(); i++) {
                    PlayerState m = minionsInPlay.get(i);
                    // 找到该玩家在原始列表中的位置（1-based）
                    int pIdx = -1;
                    for (int j = 0; j < playerStates.size(); j++) {
                        if (playerStates.get(j) == m) {
                            pIdx = j + 1;
                            break;
                        }
                    }
                    demonInfo.append(pIdx).append("号");
                    if (i < minionsInPlay.size() - 1) demonInfo.append("、");
                }
            } else {
                demonInfo.append("本局你没有爪牙");
            }

            // 恶魔伪装逻辑：展示不在场的角色
            if (!bluffNames.isEmpty()) {
                demonInfo.append("\n\n不在场的角色：\n");
                for (int i = 0; i < bluffNames.size(); i++) {
                    String bluffName = bluffNames.get(i);
                    demonInfo.append(bluffName);
                    if (i < bluffNames.size() - 1) demonInfo.append("、");
                    
                    // 优先自动选中伪装角色图标
                    RoleModel bluffRole = masterRoleMap.get(bluffName);
                    if (bluffRole != null && selectedRolesForDisplay.size() < 3) {
                        boolean alreadyAdded = false;
                        for (RoleModel r : selectedRolesForDisplay) {
                            if (r.getName().equals(bluffRole.getName())) {
                                alreadyAdded = true;
                                break;
                            }
                        }
                        if (!alreadyAdded) {
                            selectedRolesForDisplay.add(bluffRole);
                        }
                    }
                }
            }
            
            // 如果展示位还没满，且有爪牙，可以把爪牙的角色图标也加上
            if (selectedRolesForDisplay.size() < 3 && !minionsInPlay.isEmpty()) {
                for (PlayerState m : minionsInPlay) {
                    if (selectedRolesForDisplay.size() >= 3) break;
                    RoleModel minionRole = masterRoleMap.get(m.roleName);
                    if (minionRole != null) {
                        boolean alreadyAdded = false;
                        for (RoleModel r : selectedRolesForDisplay) {
                            if (r.getName().equals(minionRole.getName())) {
                                alreadyAdded = true;
                                break;
                            }
                        }
                        if (!alreadyAdded) {
                            selectedRolesForDisplay.add(minionRole);
                        }
                    }
                }
            }
            autoText = demonInfo.toString();
        } else if ("洗衣妇".equals(action.roleName)) {
            // 洗衣妇：得知两名玩家和一个镇民角色，其中一人是该角色。
            List<PlayerState> townsfolkInPlay = new ArrayList<>();
            for (PlayerState ps : playerStates) {
                if ("townsfolk".equals(ps.team)) townsfolkInPlay.add(ps);
            }

            if (!townsfolkInPlay.isEmpty()) {
                PlayerState target = townsfolkInPlay.get(new java.util.Random().nextInt(townsfolkInPlay.size()));
                List<PlayerState> others = new ArrayList<>(playerStates);
                others.remove(target);
                PlayerState other = others.get(new java.util.Random().nextInt(others.size()));
                
                List<PlayerState> pair = new ArrayList<>(java.util.Arrays.asList(target, other));
                java.util.Collections.shuffle(pair);
                
                autoText = pair.get(0).name + " 和 " + pair.get(1).name + " 中有一人是 " + target.roleName;
                RoleModel role = masterRoleMap.get(target.roleName);
                if (role != null) selectedRolesForDisplay.add(role);
            } else {
                autoText = "（错误：场上没有镇民）";
            }
        } else if ("图书管理员".equals(action.roleName)) {
            // 图书管理员：得知两名玩家和一个外来者角色，其中一人是该角色；或者得知没有外来者。
            List<PlayerState> outsidersInPlay = new ArrayList<>();
            for (PlayerState ps : playerStates) {
                if ("outsider".equals(ps.team)) outsidersInPlay.add(ps);
            }

            if (outsidersInPlay.isEmpty()) {
                autoText = "本局没有外来者在场";
            } else {
                // 随机选一个在场外来者
                PlayerState target = outsidersInPlay.get(new java.util.Random().nextInt(outsidersInPlay.size()));
                // 再随机选一个非该玩家的其他玩家
                List<PlayerState> others = new ArrayList<>(playerStates);
                others.remove(target);
                PlayerState other = others.get(new java.util.Random().nextInt(others.size()));
                
                // 决定展示顺序
                List<PlayerState> pair = new ArrayList<>(java.util.Arrays.asList(target, other));
                java.util.Collections.shuffle(pair);
                
                autoText = pair.get(0).name + " 和 " + pair.get(1).name + " 中有一人是 " + target.roleName;
                
                // 自动选中该外来者角色图标
                RoleModel role = masterRoleMap.get(target.roleName);
                if (role != null) selectedRolesForDisplay.add(role);
            }
        } else if ("调查员".equals(action.roleName)) {
            // 调查员：得知两名玩家和一个爪牙角色，其中一人是该角色。
            List<PlayerState> minionsInPlay = new ArrayList<>();
            for (PlayerState ps : playerStates) {
                if ("minion".equals(ps.team)) minionsInPlay.add(ps);
            }

            if (!minionsInPlay.isEmpty()) {
                PlayerState target = minionsInPlay.get(new java.util.Random().nextInt(minionsInPlay.size()));
                List<PlayerState> others = new ArrayList<>(playerStates);
                others.remove(target);
                PlayerState other = others.get(new java.util.Random().nextInt(others.size()));
                
                List<PlayerState> pair = new ArrayList<>(java.util.Arrays.asList(target, other));
                java.util.Collections.shuffle(pair);
                
                autoText = pair.get(0).name + " 和 " + pair.get(1).name + " 中有一人是 " + target.roleName;
                RoleModel role = masterRoleMap.get(target.roleName);
                if (role != null) selectedRolesForDisplay.add(role);
            } else {
                autoText = "（错误：场上没有爪牙）";
            }
        } else if ("厨师".equals(action.roleName)) {
            // 厨师：得知邻座邪恶玩家的对数。
            int pairs = 0;
            int n = playerStates.size();
            for (int i = 0; i < n; i++) {
                PlayerState p1 = playerStates.get(i);
                PlayerState p2 = playerStates.get((i + 1) % n);
                if (isEvil(p1) && isEvil(p2)) {
                    pairs++;
                }
            }
            autoText = "邻座邪恶玩家对数：" + pairs;
        } else if ("共情者".equals(action.roleName)) {
            // 共情者：得知两名存活邻座中邪恶玩家的人数。
            // 找到该玩家的位置
            int selfIdx = -1;
            for (int i = 0; i < playerStates.size(); i++) {
                if (action.roleName.equals(playerStates.get(i).roleName)) {
                    selfIdx = i;
                    break;
                }
            }
            
            if (selfIdx != -1) {
                int n = playerStates.size();
                int evilCount = 0;
                // 找左边第一个活人
                for (int i = 1; i < n; i++) {
                    PlayerState p = playerStates.get((selfIdx - i + n) % n);
                    if (p.isAlive) {
                        if (isEvil(p)) evilCount++;
                        break;
                    }
                }
                // 找右边第一个活人
                for (int i = 1; i < n; i++) {
                    PlayerState p = playerStates.get((selfIdx + i) % n);
                    if (p.isAlive) {
                        if (isEvil(p)) evilCount++;
                        break;
                    }
                }
                autoText = "邻座邪恶玩家人数：" + evilCount;
            }
        } else if ("掘墓人".equals(action.roleName)) {
            // 掘墓人：得知今天被处决玩家的角色
            // 从日志中查找今天的处决记录
            String todayPrefix = "[第" + dayCount + "天]";
            String executedPlayer = null;
            String executedRole = null;
            
            for (String log : gameLogs) {
                if (log.contains(todayPrefix) && log.contains("处决了")) {
                    // 日志格式为 "[第x天] 处决了 xxx (角色)"
                    int startIndex = log.indexOf("处决了 ");
                    if (startIndex != -1) {
                        String sub = log.substring(startIndex + 4);
                        int roleStart = sub.lastIndexOf(" ("); // 从后往前找，防止名字里带括号
                        if (roleStart != -1) {
                            executedPlayer = sub.substring(0, roleStart);
                            int roleEnd = sub.lastIndexOf(")");
                            if (roleEnd != -1 && roleEnd > roleStart + 2) {
                                executedRole = sub.substring(roleStart + 2, roleEnd);
                            }
                        }
                    }
                }
            }
            
            if (executedRole != null) {
                autoText = "今天死于处决的玩家是 " + executedPlayer + "，他的角色是：" + executedRole;
                RoleModel role = masterRoleMap.get(executedRole);
                if (role != null) selectedRolesForDisplay.add(role);
            } else {
                autoText = "今天没有人死于处决，或者未记录处决信息。";
            }
        } else if ("守鸦人".equals(action.roleName)) {
            autoText = "今晚你想查看哪位玩家的角色？";
            RoleModel role = masterRoleMap.get("守鸦人");
            if (role != null) selectedRolesForDisplay.add(role);
        } else if ("占卜师".equals(action.roleName)) {
            autoText = "今晚你要查验哪两名玩家？";
        } else if ("陌客".equals(action.roleName) || "间谍".equals(action.roleName)) {
            // 陌客/间谍：可能会被当作其他阵营
            autoText = action.reminder;
        } else if ("圣徒".equals(action.roleName)) {
            autoText = "如果你死于处决，你的阵营落败。";
        } else if ("贞洁者".equals(action.roleName)) {
            autoText = "当你首次被提名时，如果提名你的玩家是镇民，他立刻被处决。";
        } else if ("猎手".equals(action.roleName)) {
            autoText = "每局游戏限一次，你可以在白天时公开选择一名玩家：如果他是恶魔，他死亡。";
        } else if ("僧侣".equals(action.roleName)) {
            autoText = "让僧侣选择除自己外的一名玩家。标记那名玩家被保护。";
        } else if ("投毒者".equals(action.roleName)) {
            autoText = "让投毒者选择一名玩家。标记那名玩家中毒。";
        } else if ("小恶魔".equals(action.roleName)) {
            autoText = "小恶魔今晚选择杀害哪位玩家？";
        } else if ("管家".equals(action.roleName)) {
            autoText = "让管家选择一名玩家。标记那名玩家为他的主人。";
        } else if ("红唇女郎".equals(action.roleName)) {
            autoText = "如果存活玩家不少于5人且恶魔死亡，你将成为新的恶魔。";
        } else if ("神谕者".equals(action.roleName)) {
            // 神谕者：得知当前已死亡的邪恶玩家数量
            int deadEvilCount = 0;
            for (PlayerState ps : playerStates) {
                if (!ps.isAlive && isEvil(ps)) {
                    deadEvilCount++;
                }
            }
            autoText = "当前已死亡的邪恶玩家数量为：" + deadEvilCount;
        } else if ("城镇公告员".equals(action.roleName)) {
            // 城镇公告员：得知今天是否有爪牙发起提名
            boolean minionNominated = false;
            String todayPrefix = "[第" + dayCount + "天]";
            for (String log : gameLogs) {
                if (log.contains(todayPrefix) && log.contains(" 提名了 ")) {
                    // 日志格式: [第1天] 玩家A 提名了 玩家B (角色)
                    int startIndex = log.indexOf("] ") + 2;
                    int endIndex = log.indexOf(" 提名了 ");
                    if (startIndex != -1 && endIndex != -1) {
                        String nominatorName = log.substring(startIndex, endIndex).trim();
                        // 查找该提名的玩家是否是爪牙
                        for (PlayerState ps : playerStates) {
                            if (ps.name.equals(nominatorName) && "minion".equalsIgnoreCase(ps.team)) {
                                minionNominated = true;
                                break;
                            }
                        }
                    }
                }
                if (minionNominated) break;
            }
            autoText = "今天有爪牙发起提名吗？" + (minionNominated ? "是" : "否");
        } else if ("花艺师".equals(action.roleName)) {
            autoText = "恶魔今天投票了吗？";
        } else if ("哲学家".equals(action.roleName)) {
            autoText = "你想获得哪个角色的能力？(该角色将醉酒)";
        } else if ("艺术家".equals(action.roleName)) {
            autoText = "你可以向说书人提一个可以用'是'、'否'或'我不知道'回答的问题。";
        } else if ("裁缝".equals(action.roleName)) {
            autoText = "选择两名玩家（除你自己外），得知他们是否属于同一阵营。";
        } else if ("博学家".equals(action.roleName)) {
            autoText = "今天说书人将告诉你两条信息，一条为真，一条为假。";
        } else if ("杂耍艺人".equals(action.roleName)) {
            autoText = "在你的第一个白天，猜测至多5名玩家的角色。明天晚上你会得知猜对了多少个。";
        } else if ("蛇发女妖".equals(action.roleName)) {
            autoText = "选择一名玩家。如果是恶魔，你们交换身份，原恶魔中毒。";
        } else if ("祖母".equals(action.roleName)) {
            // 尝试查找孙辈标记
            String grandchildName = null;
            String grandchildRole = null;
            for (PlayerState ps : playerStates) {
                for (MarkerModel mm : ps.markers) {
                    if ("孙辈".equals(mm.getName())) {
                        grandchildName = ps.name;
                        grandchildRole = ps.roleName;
                        break;
                    }
                }
                if (grandchildName != null) break;
            }
            if (grandchildName != null) {
                autoText = "你的孙辈是 " + grandchildName + "，他的角色是：" + grandchildRole;
                RoleModel role = masterRoleMap.get(grandchildRole);
                if (role != null) selectedRolesForDisplay.add(role);
            } else {
                autoText = "你的孙辈是哪位玩家？他的角色是什么？";
            }
        } else if ("赌徒".equals(action.roleName)) {
            autoText = "你今晚要猜测哪位玩家是什么角色？(猜错你将死亡)";
        } else if ("驱魔人".equals(action.roleName)) {
            autoText = "你选择了哪位玩家？(如果选择了恶魔，恶魔当晚无法杀人，且会得知你是驱魔人)";
        } else if ("造谣者".equals(action.roleName)) {
            autoText = "请发表你的公开言论。如果言论属实，今晚将有一名玩家死亡。";
        } else if ("魔鬼代言人".equals(action.roleName)) {
            autoText = "请选择一名玩家。他今天不会死于处决。";
        } else {
            // 对于普通角色，自动填入其技能提示文字
            autoText = action.reminder;
            // 自动选中该角色图标
            RoleModel role = masterRoleMap.get(action.roleName);
            if (role != null) {
                selectedRolesForDisplay.add(role);
            }
        }
        
        if (etCustomDisplayText != null) {
            etCustomDisplayText.setText(autoText);
            // 将光标移至末尾
            etCustomDisplayText.setSelection(autoText.length());
        }
    }

        private boolean isEvil(PlayerState ps) {
            if (ps == null || ps.team == null) return false;
            String t = ps.team.trim().toLowerCase();
            return "minion".equals(t) || "demon".equals(t);
        }

        @Override
        public int getItemCount() {
            return actions.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvRoleName, tvPlayerInfo, tvReminder, tvMarkerTips, tvTagInfo;

            ViewHolder(View itemView) {
                super(itemView);
                tvRoleName = itemView.findViewById(R.id.tv_role_name);
                tvPlayerInfo = itemView.findViewById(R.id.tv_player_info);
                tvReminder = itemView.findViewById(R.id.tv_reminder);
                tvMarkerTips = itemView.findViewById(R.id.tv_marker_tips);
                tvTagInfo = itemView.findViewById(R.id.tv_tag_info);
            }
        }
    }

    private void showNightActionsDialog() {
        boolean isFirstNight = (dayCount == 1 && isNight);
        showNightActionsDialog(isFirstNight);
    }

    private void showInfoConfigPanel() {
        if (vNightShield != null) {
            vNightShield.setVisibility(View.VISIBLE);
            vNightShield.bringToFront();
        }
        infoConfigPanel.setVisibility(View.VISIBLE);
        infoConfigPanel.bringToFront();
        if (markerAdapter == null) {
            setupConfigAdapters();
        }
        updateConfigOptions();
        
        // 统计各阵营人数用于验证
        int t=0, o=0, m=0, d=0, tr=0, lg=0, other=0;
        for (RoleModel r : allRolesInScript) {
            String team = r.getTeam() != null ? r.getTeam().trim().toLowerCase() : "";
            if ("townsfolk".equals(team)) t++;
            else if ("outsider".equals(team)) o++;
            else if ("minion".equals(team)) m++;
            else if ("demon".equals(team)) d++;
            else if ("traveler".equals(team)) tr++;
            else if ("legendary".equals(team)) lg++;
            else other++;
        }
        if (!allRolesInScript.isEmpty()) {
            Toast.makeText(this, String.format("剧本已加载: %d角色 (镇:%d 外:%d 爪:%d 魔:%d 旅:%d 传:%d)", 
                allRolesInScript.size(), t, o, m, d, tr, lg), Toast.LENGTH_SHORT).show();
        }
    }

    private void setupConfigAdapters() {
        rvMarkerOptions.setLayoutManager(new GridLayoutManager(this, 3));
        markerAdapter = new MarkerAdapter();
        rvMarkerOptions.setAdapter(markerAdapter);
        rvMarkerOptions.setNestedScrollingEnabled(false);
        rvMarkerOptions.setHasFixedSize(false);

        rvRoleOptions.setLayoutManager(new GridLayoutManager(this, 3));
        roleAdapter = new RoleAdapter();
        rvRoleOptions.setAdapter(roleAdapter);
        rvRoleOptions.setNestedScrollingEnabled(false);
        rvRoleOptions.setHasFixedSize(false);

        rvPlayerOptions.setLayoutManager(new GridLayoutManager(this, 3));
        playerOptionAdapter = new PlayerOptionAdapter();
        rvPlayerOptions.setAdapter(playerOptionAdapter);
        rvPlayerOptions.setNestedScrollingEnabled(false);
        rvPlayerOptions.setHasFixedSize(false);
    }

    private class MarkerAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        String[] markers = {
            // 基础信息
            "你是：", "你的阵营是：", "他是：", "他们是：", 
            "你是善良的", "你是邪恶的",
            
            // 角色侦测 (洗衣妇、图书馆、调查员、占卜师等)
            "这两名玩家中有一人是：", "这两人中有一人是恶魔", 
            "是恶魔吗？", "是爪牙吗？", "这两人都不是", "这两人都是",
            
            // 计数信息 (厨师、共情者、守望者等)
            "邻座邪恶玩家对数：", "邻座邪恶玩家人数：", 
            "场上[阵营]玩家数量：", "这三人中有一人是恶魔",
            
            // 状态变更 (酒鬼、中毒、技能变动)
            "你被当作：", "你被认为是：", "你已中毒", "你已醉酒", 
            "你的技能已失效", "你的技能已恢复", "你变成了[角色/阵营]",
            
            // 夜晚事件 (处决、死亡、复活)
            "今晚没有人死亡", "今晚死亡的是：", "被处决的玩家是：",
            "该角色已死亡", "该角色已复活", "他由于你的能力死亡",
            
            // 提示与动作
            "你想：", "你选择：", "提示：", "提名了"
        };

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            Button btn = new Button(parent.getContext());
            btn.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 120));
            btn.setTextSize(12);
            btn.setAllCaps(false);
            return new RecyclerView.ViewHolder(btn) {};
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            Button btn = (Button) holder.itemView;
            String marker = markers[position];
            btn.setText(marker);
            
            String currentText = etCustomDisplayText != null ? etCustomDisplayText.getText().toString() : "";
            boolean isSelected = !currentText.isEmpty() && currentText.startsWith(marker);
            btn.setBackgroundResource(isSelected ? R.drawable.bt : R.drawable.an);
            
            btn.setOnClickListener(v -> {
                String textInEt = etCustomDisplayText.getText().toString();
                if (textInEt.isEmpty()) {
                    etCustomDisplayText.setText(marker);
                    etCustomDisplayText.setSelection(marker.length());
                } else {
                    // 智能插入逻辑：如果当前末尾没有标点且不是以空格结尾，先加个空格或标点
                    if (!textInEt.endsWith("：") && !textInEt.endsWith("、") && !textInEt.endsWith(" ")) {
                        if (marker.startsWith("是") || marker.startsWith("中有")) {
                            insertTextAtCursor(marker);
                        } else {
                            insertTextAtCursor(" " + marker);
                        }
                    } else {
                        insertTextAtCursor(marker);
                    }
                }
            });
        }

        @Override
        public int getItemCount() { return markers.length; }
    }

    private class RoleAdapter extends RecyclerView.Adapter<RoleAdapter.RoleViewHolder> {
        
        class RoleViewHolder extends RecyclerView.ViewHolder {
            ImageView iv;
            TextView tv;
            LinearLayout layout;
            
            RoleViewHolder(View itemView) {
                super(itemView);
                layout = (LinearLayout) itemView;
                iv = itemView.findViewById(R.id.iv_role_icon);
                tv = itemView.findViewById(R.id.tv_role_name);
            }
        }

        @NonNull
        @Override
        public RoleViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = android.view.LayoutInflater.from(parent.getContext()).inflate(R.layout.item_config_role, parent, false);
            return new RoleViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull RoleViewHolder holder, int position) {
            RoleModel role = allRolesInScript.get(position);
            loadImageToView(role, holder.iv);
            holder.tv.setText(role.getName());
            
            boolean isSelectedForDisplay = false;
            for (RoleModel r : selectedRolesForDisplay) {
                if (r.getName().equals(role.getName())) {
                    isSelectedForDisplay = true;
                    break;
                }
            }
            
            // 检查角色名称是否也在展示文字中
            String currentFullText = etCustomDisplayText != null ? etCustomDisplayText.getText().toString() : "";
            boolean isMentionedInText = !currentFullText.isEmpty() && currentFullText.contains(role.getName());
            
            if (isSelectedForDisplay) {
                holder.layout.setBackgroundResource(R.drawable.bt); // 选中用于图标展示
            } else if (isMentionedInText) {
                holder.layout.setBackgroundResource(R.drawable.an); // 选中用于文字追加 (浅色标识)
                holder.layout.setAlpha(0.8f);
            } else {
                holder.layout.setBackgroundResource(0);
                holder.layout.setAlpha(1.0f);
            }
            
            holder.layout.setOnClickListener(v -> {
                String currentText = etCustomDisplayText != null ? etCustomDisplayText.getText().toString() : "";
                
                // 如果当前文字以某些前缀结尾，或者包含“是”，则倾向于追加角色名
                if (!currentText.isEmpty() && 
                    (currentText.endsWith("是") || currentText.endsWith("：") || currentText.endsWith("、") || currentText.contains("是"))) {
                    
                    if (isMentionedInText) {
                        // 移除逻辑 (简单替换)
                        String newText = currentText.replace(" " + role.getName(), "")
                                                   .replace("、" + role.getName(), "")
                                                   .replace("：" + role.getName(), "：")
                                                   .replace(role.getName(), "");
                        etCustomDisplayText.setText(newText);
                        etCustomDisplayText.setSelection(newText.length());
                    } else {
                        // 追加逻辑
                        if (currentText.endsWith("是")) {
                            insertTextAtCursor("：" + role.getName());
                        } else if (currentText.endsWith("：") || currentText.endsWith("、")) {
                            insertTextAtCursor(role.getName());
                        } else {
                            // 如果包含“是”但不是以标点结尾，智能补全
                            if (!currentText.endsWith(" ")) {
                                insertTextAtCursor("、" + role.getName());
                            } else {
                                insertTextAtCursor(role.getName());
                            }
                        }
                    }
                } else {
                    // 否则走原有的图标选择逻辑
                    boolean currentlySelected = false;
                    int selectedIdx = -1;
                    for (int i = 0; i < selectedRolesForDisplay.size(); i++) {
                        if (selectedRolesForDisplay.get(i).getName().equals(role.getName())) {
                            currentlySelected = true;
                            selectedIdx = i;
                            break;
                        }
                    }
                    
                    if (currentlySelected) {
                        selectedRolesForDisplay.remove(selectedIdx);
                    } else if (selectedRolesForDisplay.size() < 3) {
                        selectedRolesForDisplay.add(role);
                    } else {
                        Toast.makeText(GrimoireActivity.this, "最多只能选择三个角色图标", Toast.LENGTH_SHORT).show();
                    }
                }
                updateConfigOptions();
            });
        }

        @Override
        public int getItemCount() { return allRolesInScript.size(); }
    }

    private class PlayerOptionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            Button btn = new Button(parent.getContext());
            btn.setLayoutParams(new ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 120));
            btn.setTextSize(12);
            btn.setAllCaps(false);
            btn.setPadding(4, 0, 4, 0);
            return new RecyclerView.ViewHolder(btn) {};
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            Button btn = (Button) holder.itemView;
            PlayerState player = playerStates.get(position);
            String status = player.isAlive ? "活着" : "已死";
            String displayName = (position + 1) + "号 " + status + " " + player.name;
            btn.setText(displayName);
            
            String playerName = player.name;
            String currentText = etCustomDisplayText != null ? etCustomDisplayText.getText().toString() : "";
            
            // 精确判断是否选中
            boolean isSelected = false;
            if (!currentText.isEmpty()) {
                if (currentText.contains("：")) {
                    String[] parts = currentText.split("：", 2);
                    if (parts.length > 1) {
                        String[] names = parts[1].split("、");
                        for (String n : names) {
                            String cleanName = n.trim();
                            if (cleanName.equals(playerName) || cleanName.endsWith(" " + playerName)) {
                                isSelected = true;
                                break;
                            }
                        }
                    }
                } else if (currentText.equals(playerName) || currentText.endsWith(" " + playerName)) {
                    isSelected = true;
                }
            }

            btn.setBackgroundResource(isSelected ? R.drawable.bt : R.drawable.an);
            
            final boolean finalIsSelected = isSelected;
            btn.setOnClickListener(v -> {
                String currentFullText = etCustomDisplayText.getText().toString();
                String currentStatus = player.isAlive ? "活着" : "已死";
                String nameToUse = (position + 1) + "号 " + currentStatus + " " + playerName;
                
                if (finalIsSelected) {
                    // 移除逻辑
                    String newText = currentFullText;
                    if (currentFullText.equals(nameToUse) || currentFullText.equals(playerName)) {
                        newText = "";
                    } else if (currentFullText.contains("：")) {
                        String[] parts = currentFullText.split("：", 2);
                        String base = parts[0];
                        String namesStr = parts.length > 1 ? parts[1] : "";
                        List<String> nameList = new ArrayList<>(java.util.Arrays.asList(namesStr.split("、")));
                        
                        List<String> newList = new ArrayList<>();
                        for (String n : nameList) {
                            String trimmed = n.trim();
                            if (!trimmed.equals(nameToUse) && !trimmed.equals(playerName) && !trimmed.isEmpty()) {
                                newList.add(trimmed);
                            }
                        }
                        
                        if (newList.isEmpty()) {
                            newText = base;
                        } else {
                            StringBuilder sb = new StringBuilder(base).append("：");
                            for (int i = 0; i < newList.size(); i++) {
                                sb.append(newList.get(i));
                                if (i < newList.size() - 1) sb.append("、");
                            }
                            newText = sb.toString();
                        }
                    } else {
                        newText = "";
                    }
                    etCustomDisplayText.setText(newText);
                    etCustomDisplayText.setSelection(newText.length());
                } else {
                    // 追加逻辑
                    if (currentFullText.isEmpty()) {
                        etCustomDisplayText.setText(nameToUse);
                        etCustomDisplayText.setSelection(nameToUse.length());
                    } else if (currentFullText.contains("：")) {
                        insertTextAtCursor("、" + nameToUse);
                    } else if (currentFullText.contains("号") || currentFullText.contains(" ")) {
                        insertTextAtCursor("、" + nameToUse);
                    } else {
                        // 如果是 marker 开头，加冒号
                        insertTextAtCursor("：" + nameToUse);
                    }
                }
                updateConfigOptions();
            });
        }

        @Override
        public int getItemCount() { return playerStates.size(); }
    }

    private void updateConfigOptions() {
        if (markerAdapter != null) markerAdapter.notifyDataSetChanged();
        if (roleAdapter != null) roleAdapter.notifyDataSetChanged();
        if (playerOptionAdapter != null) playerOptionAdapter.notifyDataSetChanged();
    }

    private void showDisplayPanel() {
        String finalDisplayText = etCustomDisplayText != null ? etCustomDisplayText.getText().toString().trim() : "";
        
        if (!finalDisplayText.isEmpty()) {
            addGameLog("向玩家展示信息: " + finalDisplayText);
        } else if (!selectedRolesForDisplay.isEmpty()) {
            StringBuilder roles = new StringBuilder();
            for (int i = 0; i < selectedRolesForDisplay.size(); i++) {
                roles.append(selectedRolesForDisplay.get(i).getName());
                if (i < selectedRolesForDisplay.size() - 1) roles.append("、");
            }
            addGameLog("向玩家展示角色图标: " + roles.toString());
        }
        displayCombinedInformation(finalDisplayText);
    }

    private void displayCombinedInformation(String textToDisplay) {
        // 进入展示模式，完全遮挡背景
        if (vNightShield != null) {
            vNightShield.setVisibility(View.VISIBLE);
            vNightShield.bringToFront();
        }
        displayPanel.setVisibility(View.VISIBLE);
        displayPanel.bringToFront();
        
        // 按照用户要求，不再展示 D*.png 背景图，但保留文字展示
        ivDisplayMarker.setVisibility(View.GONE);
        tvDisplayText.setText(textToDisplay);
        
        // 动态调整字体大小：如果文字过长或行数较多，适当减小字体
        int lineCount = textToDisplay.split("\n").length;
        if (textToDisplay.length() > 40 || lineCount > 4) {
            tvDisplayText.setTextSize(22);
        } else if (textToDisplay.length() > 20 || lineCount > 2) {
            tvDisplayText.setTextSize(28);
        } else if (textToDisplay.length() > 10) {
            tvDisplayText.setTextSize(32);
        } else {
            tvDisplayText.setTextSize(38);
        }
        
        // 重置所有角色显示区域
        llDisplayRole1.setVisibility(View.GONE);
        llDisplayRole2.setVisibility(View.GONE);
        llDisplayRole3.setVisibility(View.GONE);

        int size = selectedRolesForDisplay.size();
        if (size == 1) {
            // 只有一个角色时，显示在中间
            llDisplayRole2.setVisibility(View.VISIBLE);
            RoleModel role = selectedRolesForDisplay.get(0);
            loadImageToView(role, ivDisplayRole2);
            tvDisplayRole2.setText(role.getName() + "\n[" + getTeamCn(role.getTeam()) + "]");
        } else if (size == 2) {
            // 两个角色时，显示在左右
            llDisplayRole1.setVisibility(View.VISIBLE);
            llDisplayRole3.setVisibility(View.VISIBLE);
            
            RoleModel role1 = selectedRolesForDisplay.get(0);
            loadImageToView(role1, ivDisplayRole1);
            tvDisplayRole1.setText(role1.getName() + "\n[" + getTeamCn(role1.getTeam()) + "]");
            
            RoleModel role2 = selectedRolesForDisplay.get(1);
            loadImageToView(role2, ivDisplayRole3);
            tvDisplayRole3.setText(role2.getName() + "\n[" + getTeamCn(role2.getTeam()) + "]");
        } else if (size == 3) {
            // 三个角色全显示
            llDisplayRole1.setVisibility(View.VISIBLE);
            llDisplayRole2.setVisibility(View.VISIBLE);
            llDisplayRole3.setVisibility(View.VISIBLE);
            
            RoleModel role1 = selectedRolesForDisplay.get(0);
            loadImageToView(role1, ivDisplayRole1);
            tvDisplayRole1.setText(role1.getName() + "\n[" + getTeamCn(role1.getTeam()) + "]");
            
            RoleModel role2 = selectedRolesForDisplay.get(1);
            loadImageToView(role2, ivDisplayRole2);
            tvDisplayRole2.setText(role2.getName() + "\n[" + getTeamCn(role2.getTeam()) + "]");
            
            RoleModel role3 = selectedRolesForDisplay.get(2);
            loadImageToView(role3, ivDisplayRole3);
            tvDisplayRole3.setText(role3.getName() + "\n[" + getTeamCn(role3.getTeam()) + "]");
        }
    }

    private String getTeamCn(String team) {
         if (team == null) return "未知";
         String t = team.toLowerCase();
         if (t.contains("townsfolk") || t.contains("town")) return "镇民";
         if (t.contains("outsider")) return "外来者";
         if (t.contains("minion")) return "爪牙";
         if (t.contains("demon")) return "恶魔";
         if (t.contains("traveler")) return "旅行者";
         return team;
     }

     private int getTeamColor(String team) {
         if (team == null) return 0xFFAAAAAA;
         String t = team.toLowerCase();
         if (t.contains("townsfolk") || t.contains("town")) return 0xFF4CAF50;
         if (t.contains("outsider")) return 0xFF2196F3;
         if (t.contains("minion")) return 0xFFF44336;
         if (t.contains("demon")) return 0xFFB71C1C;
         if (t.contains("traveler")) return 0xFFDAA520;
         return 0xFFAAAAAA;
     }

    private void loadImageToView(RoleModel role, ImageView imageView) {
        ImageLoader.loadRoleIcon(this, role, imageView);
    }

    private void prepareNightActions(boolean isFirstNight) {
        currentNightActions.clear();
        
        // Map to quickly find players by their roles
        Map<String, List<PlayerState>> roleToPlayers = new HashMap<>();
        for (PlayerState p : playerStates) {
            if (p.roleName != null) {
                if (!roleToPlayers.containsKey(p.roleName)) {
                    roleToPlayers.put(p.roleName, new ArrayList<>());
                }
                roleToPlayers.get(p.roleName).add(p);
            }
        }

        List<NightActionData> items = new ArrayList<>();
        
        // Find evil players and bluffs for special info entries
        List<String> minionPlayers = new ArrayList<>();
        String demonPlayer = "未知";
        boolean isPoppyGrowerAlive = false;
        for (PlayerState ps : playerStates) {
            if ("minion".equals(ps.team)) {
                minionPlayers.add(ps.name);
            } else if ("demon".equals(ps.team)) {
                demonPlayer = ps.name;
            }
            if (ps.isAlive && ("罂粟种植者".equals(ps.roleName) || "Poppy Grower".equals(ps.roleName))) {
                isPoppyGrowerAlive = true;
            }
        }

        // Add special entries with their fixed positions from oldapp logic
        if (isFirstNight) {
            NightActionData dusk = new NightActionData("黄昏", "检查所有玩家是否闭上眼睛。部分旅行者和传奇角色会在这时行动。（官员、窃贼、学徒、咖啡师）", 0);
            dusk.isInPlay = true;
            items.add(dusk);
            
            if (playerStates.size() >= 5) {
                StringBuilder minionInfoDesc = new StringBuilder();
                if (isPoppyGrowerAlive) {
                    minionInfoDesc.append("【跳过 - 罂粟种植者在场】");
                }
                minionInfoDesc.append("唤醒所有爪牙：展示“他是恶魔”信息标记。指向恶魔（" + demonPlayer + "）。");
                minionInfoDesc.append("如果下方的其他对爪牙暴露的角色在场，不要让爪牙入睡，而是一并给出相关信息后再让爪牙入睡。");
                
                NightActionData minionInfo = new NightActionData("爪牙信息", minionInfoDesc.toString(), 11);
                minionInfo.isInPlay = !isPoppyGrowerAlive;
                items.add(minionInfo);
                
                StringBuilder demonInfoDesc = new StringBuilder();
                if (isPoppyGrowerAlive) {
                    demonInfoDesc.append("【跳过 - 罂粟种植者在场】");
                }
                demonInfoDesc.append("唤醒恶魔：展示“他们是你的爪牙”信息标记。指向所有爪牙（");
                if (minionPlayers.isEmpty()) {
                    demonInfoDesc.append("无");
                } else {
                    for (int i = 0; i < minionPlayers.size(); i++) {
                        demonInfoDesc.append(minionPlayers.get(i));
                        if (i < minionPlayers.size() - 1) demonInfoDesc.append(", ");
                    }
                }
                demonInfoDesc.append("）。展示“这些角色不在场”信息标记。展示三个不在场的善良角色（");
                if (bluffNames.isEmpty()) {
                    demonInfoDesc.append("未设置伪装角色");
                } else {
                    for (int i = 0; i < bluffNames.size(); i++) {
                        demonInfoDesc.append(bluffNames.get(i));
                        if (i < bluffNames.size() - 1) demonInfoDesc.append(", ");
                    }
                }
                demonInfoDesc.append("）。如果其他对恶魔暴露的角色在场，不要让恶魔入睡，而是一并给出相关信息后再让恶魔入睡。");

                NightActionData demonInfo = new NightActionData("恶魔信息", demonInfoDesc.toString(), 12);
                demonInfo.isInPlay = !isPoppyGrowerAlive;
                items.add(demonInfo);
            }
            
            NightActionData dawn = new NightActionData("黎明", "等待数秒。让所有玩家睁眼。", 1000);
            dawn.isInPlay = true;
            items.add(dawn);
        } else {
            NightActionData dusk = new NightActionData("黄昏", "检查所有玩家是否闭上眼睛。部分旅行者和传奇角色会在这时行动。（官员、窃贼、学徒、咖啡师）", 0);
            dusk.isInPlay = true;
            items.add(dusk);
            
            NightActionData infoStart = new NightActionData("信息类角色行动开始", "如果是一项首夜会获取信息的能力，且在游戏中途由于角色变化或获得能力而导致该能力需要在非首夜触发，则该能力会在此时被触发。如果有多项能力在同一个夜晚被触发，则由说书人来决定这些能力的触发顺序。", 870);
            infoStart.isInPlay = true;
            items.add(infoStart);
            
            NightActionData dawn = new NightActionData("黎明", "等待数秒。让所有玩家睁眼。", 1000);
            dawn.isInPlay = true;
            items.add(dawn);
        }

        // 获取所有具有夜晚行动的角色（无论是否在场）
        Set<RoleModel> rolesToConsider = new HashSet<>(allRolesInScript);

        // Add roles that have night actions
        for (RoleModel r : rolesToConsider) {
            String valStr = isFirstNight ? r.getFirstNight() : r.getOtherNight();
            if (valStr != null && !valStr.equals("0") && !valStr.isEmpty()) {
                try {
                    int val = Integer.parseInt(valStr);
                    String reminder = isFirstNight ? r.getFirstNightReminder() : r.getOtherNightReminder();
                    NightActionData item = new NightActionData(r.getName(), reminder, val);
                    
                    // Check if this role is in play
                    if (roleToPlayers.containsKey(r.getName())) {
                        item.isInPlay = true;
                        for (PlayerState p : roleToPlayers.get(r.getName())) {
                            item.playersInPlay.add(p.name + (p.isAlive ? "" : " (亡)"));
                        }
                    }
                    
                    // Add marker info
                    for (PlayerState p : playerStates) {
                        for (MarkerModel m : p.markers) {
                            if (r.getName().equals(m.getOwnerRoleName())) {
                                item.markersInfo.add(p.name + ": " + m.getName());
                            }
                        }
                    }
                    
                    // Add to list. The adapter handles alpha for non-in-play roles.
                    items.add(item);
                } catch (NumberFormatException e) {
                    // Ignore roles with invalid order values
                }
            }
        }

        // Sort by order (Stable sort ensures fixed items stay before roles with same order)
        Collections.sort(items, (a, b) -> Integer.compare(a.order, b.order));
        currentNightActions.addAll(items);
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
        allRolesInScript.clear();
        allTravelerRoles.clear();
        scriptTravelerRoles.clear();
        globalReminders.clear();
        masterRoleMap.clear();

        Gson gson = new Gson();

        // 1. Load all known roles into a master map
        // Load from Assets
        String[] dirs = {"functional_json", "scripts_json"};
        for (String dir : dirs) {
            try {
                String[] files = getAssets().list(dir);
                if (files != null) {
                    for (String fileName : files) {
                        if (fileName.endsWith(".json")) {
                            String fullPath = dir + "/" + fileName;
                            try (InputStream is = getAssets().open(fullPath)) {
                                loadRolesFromInputStream(is, gson, masterRoleMap);
                            } catch (Exception e) {
                                android.util.Log.e("GrimoireActivity", "Failed to load asset: " + fullPath, e);
                            }
                        }
                    }
                }
            } catch (IOException e) {
                android.util.Log.e("GrimoireActivity", "Failed to list assets in " + dir, e);
            }
        }

        // Load from External Storage
        java.io.File externalDir = new java.io.File(getExternalFilesDir(null), "scripts");
        if (externalDir.exists() && externalDir.isDirectory()) {
            java.io.File[] files = externalDir.listFiles((dir, name) -> name.endsWith(".json"));
            if (files != null) {
                for (java.io.File file : files) {
                    try (InputStream is = new java.io.FileInputStream(file)) {
                        loadRolesFromInputStream(is, gson, masterRoleMap);
                    } catch (Exception e) {
                        android.util.Log.e("GrimoireActivity", "Failed to load external file: " + file.getAbsolutePath(), e);
                    }
                }
            }
        }

        // Populate allTravelerRoles from masterRoleMap
        for (RoleModel r : masterRoleMap.values()) {
            if ("traveler".equals(r.getTeam())) {
                allTravelerRoles.add(r);
            }
        }

        // 2. Load the script file
        java.io.BufferedReader reader = null;
        InputStream is = null;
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
                    // Official format: Array of objects or strings
                    for (com.google.gson.JsonElement element : rootElement.getAsJsonArray()) {
                        if (element.isJsonObject()) {
                            processRoleElement(element.getAsJsonObject(), gson, masterRoleMap);
                        } else if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
                            String roleNameOrId = element.getAsString();
                            RoleModel master = masterRoleMap.get(roleNameOrId);
                            if (master == null) {
                                // Try ID lookup
                                for (RoleModel m : masterRoleMap.values()) {
                                    if (roleNameOrId.equalsIgnoreCase(m.getId())) {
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
                                allRolesInScript.add(role);
                                if ("traveler".equals(role.getTeam())) {
                                    scriptTravelerRoles.add(role);
                                }
                            }
                        }
                    }
                } else if (rootElement.isJsonObject()) {
                    com.google.gson.JsonObject obj = rootElement.getAsJsonObject();

                    // Check if it's the "characters list" format (Map<String, Map<String, List<String>>>)
                    boolean isCharacterListFormat = false;
                    for (java.util.Map.Entry<String, com.google.gson.JsonElement> entry : obj.entrySet()) {
                        if (entry.getValue().isJsonObject()) {
                            com.google.gson.JsonObject scriptObj = entry.getValue().getAsJsonObject();
                            // Case-insensitive team names in both Chinese and English
                            boolean hasTownsfolk = hasTeamKey(scriptObj, "镇民", "townsfolk");
                            boolean hasOutsider = hasTeamKey(scriptObj, "外来者", "outsider");
                            boolean hasMinion = hasTeamKey(scriptObj, "爪牙", "minion");
                            boolean hasDemon = hasTeamKey(scriptObj, "恶魔", "demon");

                            if (hasTownsfolk || hasOutsider || hasMinion || hasDemon) {
                                isCharacterListFormat = true;
                                scriptDisplayName = entry.getKey();
                                for (java.util.Map.Entry<String, com.google.gson.JsonElement> teamEntry : scriptObj.entrySet()) {
                                    if (teamEntry.getValue().isJsonArray()) {
                                        for (com.google.gson.JsonElement nameEl : teamEntry.getValue().getAsJsonArray()) {
                                            String roleNameOrId = nameEl.getAsString();
                                            RoleModel role = new RoleModel();
                                            RoleModel masterRole = masterRoleMap.get(roleNameOrId);
                                            if (masterRole == null) {
                                                // Try ID lookup
                                                for (RoleModel m : masterRoleMap.values()) {
                                                    if (roleNameOrId.equalsIgnoreCase(m.getId())) {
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
                                                role.setName(roleNameOrId);
                                            }

                                            String teamKey = teamEntry.getKey().toLowerCase();
                                            if (teamKey.contains("镇民") || teamKey.contains("townsfolk")) role.setTeam("townsfolk");
                                            else if (teamKey.contains("外来者") || teamKey.contains("outsider")) role.setTeam("outsider");
                                            else if (teamKey.contains("爪牙") || teamKey.contains("minion")) role.setTeam("minion");
                                            else if (teamKey.contains("恶魔") || teamKey.contains("demon")) role.setTeam("demon");
                                            else if (teamKey.contains("旅行者") || teamKey.contains("traveler")) role.setTeam("traveler");
                                            else if (teamKey.contains("传奇") || teamKey.contains("说书人") || teamKey.contains("fabled") || teamKey.contains("legendary")) role.setTeam("legendary");

                                            if (role.getTeam() != null) {
                                                allRolesInScript.add(role);
                                                if ("traveler".equals(role.getTeam())) {
                                                    scriptTravelerRoles.add(role);
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (!isCharacterListFormat) {
                        // Other formats (e.g., meta + list of roles)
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
            }

            // Final sorting
            Collections.sort(allRolesInScript, (r1, r2) -> {
                Map<String, Integer> teamOrderMap = new HashMap<>();
                teamOrderMap.put("townsfolk", 1);
                teamOrderMap.put("outsider", 2);
                teamOrderMap.put("minion", 3);
                teamOrderMap.put("demon", 4);
                teamOrderMap.put("traveler", 5);
                teamOrderMap.put("legendary", 6);
                int ord1 = teamOrderMap.getOrDefault(r1.getTeam() != null ? r1.getTeam().toLowerCase() : "", 99);
                int ord2 = teamOrderMap.getOrDefault(r2.getTeam() != null ? r2.getTeam().toLowerCase() : "", 99);
                if (ord1 != ord2) return Integer.compare(ord1, ord2);
                return (r1.getName() != null ? r1.getName() : "").compareTo(r2.getName() != null ? r2.getName() : "");
            });

            if (tvScriptName != null) updatePhaseUI();

        } catch (Exception e) {
            android.util.Log.e("GrimoireActivity", "加载剧本失败: " + scriptFileName, e);
        } finally {
            try {
                if (reader != null) reader.close();
                if (is != null) is.close();
            } catch (IOException e) { e.printStackTrace(); }
        }
    }

    private void loadRolesFromInputStream(InputStream is, Gson gson, Map<String, RoleModel> masterRoleMap) throws IOException {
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

    private boolean hasTeamKey(com.google.gson.JsonObject obj, String... keys) {
        for (String key : keys) {
            if (obj.has(key)) return true;
            // Also check for lowercase versions
            for (String objKey : obj.keySet()) {
                if (objKey.equalsIgnoreCase(key)) return true;
            }
        }
        return false;
    }

    private void parseAndAddRoleToMasterMap(com.google.gson.JsonElement el, Gson gson, Map<String, RoleModel> masterMap) {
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

    private void parseNestedJsonObjectToMasterMap(com.google.gson.JsonObject obj, Gson gson, Map<String, RoleModel> masterMap) {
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

    private void processRoleElement(com.google.gson.JsonObject obj, Gson gson, Map<String, RoleModel> masterMap) {
        String id = obj.has("id") ? obj.get("id").getAsString() : null;
        String name = obj.has("name") ? obj.get("name").getAsString() : null;
        
        if ("_meta".equals(id)) {
            if (obj.has("name")) scriptDisplayName = obj.get("name").getAsString();
        } else if (id != null || name != null) {
            RoleModel role = gson.fromJson(obj, RoleModel.class);
            if (role != null) {
                // Use name if ID is missing or ID if name is missing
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
                
                if (master == null && role.getId() != null) {
                    // Try matching by ID
                    for (RoleModel m : masterMap.values()) {
                        if (role.getId().equalsIgnoreCase(m.getId())) {
                            master = m;
                            break;
                        }
                    }
                }
                
                if (master != null) {
                    // Merge logic: use script role info if present, otherwise use master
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
                    allRolesInScript.add(role);
                    if ("traveler".equals(role.getTeam())) {
                        scriptTravelerRoles.add(role);
                    }
                }
            }
        }
    }

    private void mapRoles(List<String> finalRoleNames) {
        playerRoles.clear();
        Map<String, RoleModel> roleMap = new HashMap<>();
        for (RoleModel r : allRolesInScript) {
            roleMap.put(r.getName(), r);
        }
        
        addGameLog("游戏开始，初始角色分配完成：");
        int count = 1;
        for (String name : finalRoleNames) {
            RoleModel r = roleMap.get(name);
            if (r != null) {
                playerRoles.add(r);
                addGameLog(count + "号位: " + r.getName());
            }
            count++;
        }
    }

    private void mapRolesFromStates(List<PlayerState> states) {
        playerRoles.clear();
        Map<String, RoleModel> roleMap = new HashMap<>();
        for (RoleModel r : allRolesInScript) {
            roleMap.put(r.getName(), r);
        }

        for (PlayerState state : states) {
            RoleModel r = roleMap.get(state.roleName);
            if (r != null) {
                playerRoles.add(r);
            } else {
                // Add a dummy RoleModel to keep indices aligned
                RoleModel dummy = new RoleModel();
                // We can't set private fields easily without setters, 
                // but we can at least avoid IndexOutOfBounds
                playerRoles.add(dummy);
            }
        }
    }
}
