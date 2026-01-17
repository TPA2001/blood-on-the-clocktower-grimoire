package com.botc.newapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

    public interface OnHistoryActionListener {
        void onResume(GameRecord record);
        void onDelete(GameRecord record);
        void onView(GameRecord record);
        void onSelectionChanged(int selectedCount);
        void onEnterSelectionMode();
    }

    private List<GameRecord> records;
    private OnHistoryActionListener listener;
    private SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault());
    
    private boolean isSelectionMode = false;
    private Set<String> selectedIds = new HashSet<>();

    public HistoryAdapter(List<GameRecord> records, OnHistoryActionListener listener) {
        this.records = records;
        this.listener = listener;
    }

    public void setSelectionMode(boolean selectionMode) {
        if (this.isSelectionMode != selectionMode) {
            this.isSelectionMode = selectionMode;
            if (!selectionMode) {
                selectedIds.clear();
            }
            notifyDataSetChanged();
        }
    }

    public boolean isSelectionMode() {
        return isSelectionMode;
    }

    public void selectAll(boolean selectAll) {
        selectedIds.clear();
        if (selectAll) {
            for (GameRecord record : records) {
                selectedIds.add(record.getId());
            }
        }
        notifyDataSetChanged();
        if (listener != null) {
            listener.onSelectionChanged(selectedIds.size());
        }
    }

    public Set<String> getSelectedIds() {
        return selectedIds;
    }

    private String cleanScriptName(String scriptName) {
        if (scriptName == null) return "";
        // 去除路径
        String name = new File(scriptName).getName();
        // 去除 .json 后缀
        if (name.toLowerCase().endsWith(".json")) {
            name = name.substring(0, name.length() - 5);
        }
        return name;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_history, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        GameRecord record = records.get(position);
        holder.tvScriptName.setText(cleanScriptName(record.getScriptName()));
        holder.tvSaveTime.setText("保存时间: " + sdf.format(new Date(record.getSaveTime())));
        holder.tvGameInfo.setText("第 " + record.getDayCount() + " " + (record.isNight() ? "夜" : "天"));
        
        if (record.isCompleted()) {
            holder.tvStatus.setText("已完成");
            holder.tvStatus.setBackgroundResource(android.R.drawable.button_onoff_indicator_off);
            holder.btnAction.setText("查看回顾");
        } else {
            holder.tvStatus.setText("进行中");
            holder.tvStatus.setBackgroundResource(R.drawable.bt);
            holder.btnAction.setText("继续游戏");
        }

        // 处理选择模式 UI
        if (isSelectionMode) {
            holder.cbSelect.setVisibility(View.VISIBLE);
            holder.cbSelect.setChecked(selectedIds.contains(record.getId()));
            holder.btnDelete.setVisibility(View.GONE);
            holder.btnAction.setEnabled(false);
            holder.btnAction.setAlpha(0.5f);
        } else {
            holder.cbSelect.setVisibility(View.GONE);
            holder.btnDelete.setVisibility(View.VISIBLE);
            holder.btnAction.setEnabled(true);
            holder.btnAction.setAlpha(1.0f);
        }

        holder.itemView.setOnClickListener(v -> {
            if (isSelectionMode) {
                toggleSelection(record.getId());
            } else {
                if (record.isCompleted()) {
                    listener.onView(record);
                } else {
                    listener.onResume(record);
                }
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (!isSelectionMode) {
                setSelectionMode(true);
                toggleSelection(record.getId());
                if (listener != null) {
                    listener.onEnterSelectionMode();
                }
                return true;
            }
            return false;
        });

        holder.cbSelect.setOnClickListener(v -> toggleSelection(record.getId()));

        holder.btnAction.setOnClickListener(v -> {
            if (record.isCompleted()) {
                listener.onView(record);
            } else {
                listener.onResume(record);
            }
        });

        holder.btnDelete.setOnClickListener(v -> listener.onDelete(record));
    }

    private void toggleSelection(String id) {
        if (selectedIds.contains(id)) {
            selectedIds.remove(id);
        } else {
            selectedIds.add(id);
        }
        notifyDataSetChanged();
        if (listener != null) {
            listener.onSelectionChanged(selectedIds.size());
        }
    }

    @Override
    public int getItemCount() {
        return records.size();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvScriptName, tvStatus, tvSaveTime, tvGameInfo;
        Button btnDelete, btnAction;
        CheckBox cbSelect;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvScriptName = itemView.findViewById(R.id.tv_script_name);
            tvStatus = itemView.findViewById(R.id.tv_status);
            tvSaveTime = itemView.findViewById(R.id.tv_save_time);
            tvGameInfo = itemView.findViewById(R.id.tv_game_info);
            btnDelete = itemView.findViewById(R.id.btn_delete);
            btnAction = itemView.findViewById(R.id.btn_action);
            cbSelect = itemView.findViewById(R.id.cb_select);
        }
    }
}
