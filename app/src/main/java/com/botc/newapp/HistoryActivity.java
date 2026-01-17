package com.botc.newapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.Serializable;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

public class HistoryActivity extends AppCompatActivity {

    private RecyclerView rvHistory;
    private TextView tvEmpty;
    private List<GameRecord> historyList = new ArrayList<>();
    private HistoryAdapter adapter;

    private LinearLayout llBatchOps;
    private CheckBox cbSelectAll;
    private Button btnBatchDelete;
    private Button btnCancelSelect;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        rvHistory = findViewById(R.id.rv_history);
        tvEmpty = findViewById(R.id.tv_empty);
        llBatchOps = findViewById(R.id.ll_batch_ops);
        cbSelectAll = findViewById(R.id.cb_select_all);
        btnBatchDelete = findViewById(R.id.btn_batch_delete);
        btnCancelSelect = findViewById(R.id.btn_cancel_select);

        findViewById(R.id.btn_back).setOnClickListener(v -> {
            if (adapter != null && adapter.isSelectionMode()) {
                exitSelectionMode();
            } else {
                finish();
            }
        });

        rvHistory.setLayoutManager(new LinearLayoutManager(this));
        
        cbSelectAll.setOnClickListener(v -> {
            if (adapter != null) {
                adapter.selectAll(cbSelectAll.isChecked());
            }
        });

        btnBatchDelete.setOnClickListener(v -> showBatchDeleteConfirm());
        btnCancelSelect.setOnClickListener(v -> exitSelectionMode());

        loadHistory();
    }

    private void exitSelectionMode() {
        if (adapter != null) {
            adapter.setSelectionMode(false);
            llBatchOps.setVisibility(View.GONE);
            cbSelectAll.setChecked(false);
        }
    }

    @Override
    public void onBackPressed() {
        if (adapter != null && adapter.isSelectionMode()) {
            exitSelectionMode();
        } else {
            super.onBackPressed();
        }
    }

    private void loadHistory() {
        SharedPreferences sp = getSharedPreferences("game_history", MODE_PRIVATE);
        String historyJson = sp.getString("history_list", "[]");
        Gson gson = new Gson();
        Type listType = new TypeToken<ArrayList<GameRecord>>(){}.getType();
        historyList = gson.fromJson(historyJson, listType);

        if (historyList.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            rvHistory.setVisibility(View.GONE);
            llBatchOps.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            rvHistory.setVisibility(View.VISIBLE);
            adapter = new HistoryAdapter(historyList, new HistoryAdapter.OnHistoryActionListener() {
                @Override
                public void onResume(GameRecord record) {
                    resumeGame(record);
                }

                @Override
                public void onDelete(GameRecord record) {
                    showDeleteConfirm(record);
                }

                @Override
                public void onView(GameRecord record) {
                    resumeGame(record); 
                }

                @Override
                public void onSelectionChanged(int selectedCount) {
                    btnBatchDelete.setText("删除所选(" + selectedCount + ")");
                    btnBatchDelete.setEnabled(selectedCount > 0);
                    cbSelectAll.setChecked(selectedCount == historyList.size() && selectedCount > 0);
                }

                @Override
                public void onEnterSelectionMode() {
                    llBatchOps.setVisibility(View.VISIBLE);
                    btnBatchDelete.setText("删除所选(1)");
                    btnBatchDelete.setEnabled(true);
                }
            });
            rvHistory.setAdapter(adapter);
        }
    }

    private void showBatchDeleteConfirm() {
        Set<String> selectedIds = adapter.getSelectedIds();
        if (selectedIds.isEmpty()) return;

        new AlertDialog.Builder(this)
                .setTitle("批量删除")
                .setMessage("确定要删除选中的 " + selectedIds.size() + " 条历史对局吗？此操作不可撤销。")
                .setPositiveButton("删除", (dialog, which) -> {
                    Iterator<GameRecord> it = historyList.iterator();
                    while (it.hasNext()) {
                        if (selectedIds.contains(it.next().getId())) {
                            it.remove();
                        }
                    }
                    saveHistory();
                    exitSelectionMode();
                    loadHistory();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void resumeGame(GameRecord record) {
        try {
            Gson gson = new Gson();
            Type listType = new TypeToken<ArrayList<PlayerState>>(){}.getType();
            ArrayList<PlayerState> playerStates = gson.fromJson(record.getPlayerStatesJson(), listType);
            ArrayList<String> gameLogs = gson.fromJson(record.getGameLogsJson(), new TypeToken<ArrayList<String>>(){}.getType());
            ArrayList<String> bluffs = gson.fromJson(record.getBluffsJson(), new TypeToken<ArrayList<String>>(){}.getType());

            Intent intent = new Intent(this, GrimoireActivity.class);
            intent.putExtra("game_id", record.getId());
            intent.putExtra("player_states", playerStates);
            intent.putExtra("game_logs", (Serializable) gameLogs);
            intent.putExtra("bluffs", bluffs);
            intent.putExtra("script_file", record.getScriptName());
            intent.putExtra("is_external", record.isExternal());
            intent.putExtra("is_night", record.isNight());
            intent.putExtra("day_count", record.getDayCount());
            intent.putExtra("is_resume", true);
            intent.putExtra("is_completed", record.isCompleted());
            startActivity(intent);
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "解析对局数据失败", Toast.LENGTH_SHORT).show();
        }
    }

    private void showDeleteConfirm(GameRecord record) {
        new AlertDialog.Builder(this)
                .setTitle("删除记录")
                .setMessage("确定要删除这条历史对局吗？此操作不可撤销。")
                .setPositiveButton("删除", (dialog, which) -> {
                    historyList.remove(record);
                    saveHistory();
                    loadHistory();
                })
                .setNegativeButton("取消", null)
                .show();
    }

    private void saveHistory() {
        SharedPreferences sp = getSharedPreferences("game_history", MODE_PRIVATE);
        sp.edit().putString("history_list", new Gson().toJson(historyList)).apply();
    }
}
