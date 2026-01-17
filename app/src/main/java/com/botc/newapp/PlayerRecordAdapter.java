package com.botc.newapp;

import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class PlayerRecordAdapter extends RecyclerView.Adapter<PlayerRecordAdapter.ViewHolder> {

    private List<PlayerRecord> records;
    private OnRolePickerClickListener rolePickerListener;
    private OnAddNightListener addNightListener;
    private OnNoteChangedListener noteChangedListener;

    public interface OnNoteChangedListener {
        void onNoteChanged();
    }

    public interface OnRolePickerClickListener {
        void onRolePickerClick(int position, PlayerRecord record);
    }

    public interface OnAddNightListener {
        void onAddNight(int position, PlayerRecord record);
    }

    public PlayerRecordAdapter(List<PlayerRecord> records, 
                               OnRolePickerClickListener rolePickerListener,
                               OnAddNightListener addNightListener) {
        this.records = records;
        this.rolePickerListener = rolePickerListener;
        this.addNightListener = addNightListener;
    }

    public void setOnNoteChangedListener(OnNoteChangedListener listener) {
        this.noteChangedListener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_player_record, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        PlayerRecord record = records.get(position);
        
        holder.tvIndex.setText(String.valueOf(position + 1));
        
        // Name
        holder.etName.removeTextChangedListener(holder.nameWatcher);
        holder.etName.setText(record.getPlayerName());
        holder.nameWatcher = new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override
            public void afterTextChanged(Editable s) {
                record.setPlayerName(s.toString());
            }
        };
        holder.etName.addTextChangedListener(holder.nameWatcher);
        
        // Roles
        holder.tvPossibleRoles.setText(record.getPossibleRoles());
        holder.tvPossibleRoles.setOnClickListener(v -> {
            if (rolePickerListener != null) {
                rolePickerListener.onRolePickerClick(position, record);
            }
        });

        // Night Notes
        holder.llNightNotesContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(holder.itemView.getContext());
        
        for (int i = 1; i <= record.getMaxNight(); i++) {
            final int night = i;
            View nightView = inflater.inflate(R.layout.item_night_note, holder.llNightNotesContainer, false);
            TextView tvLabel = nightView.findViewById(R.id.tv_night_label);
            EditText etNote = nightView.findViewById(R.id.et_night_note);
            
            tvLabel.setText("第" + night + "夜");
            etNote.setText(record.getNoteForNight(night));
            
            etNote.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {
                    if (noteChangedListener != null && count != after) {
                        noteChangedListener.onNoteChanged();
                    }
                }
                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override
                public void afterTextChanged(Editable s) {
                    record.setNoteForNight(night, s.toString());
                }
            });

            setupQuickTag(nightView.findViewById(R.id.btn_tag_claim), etNote, "跳身份", record, night);
            setupQuickTag(nightView.findViewById(R.id.btn_tag_bluff), etNote, "穿衣服", record, night);
            setupQuickTag(nightView.findViewById(R.id.btn_tag_good), etNote, "金水", record, night);
            setupQuickTag(nightView.findViewById(R.id.btn_tag_bad), etNote, "查杀", record, night);
            setupQuickTag(nightView.findViewById(R.id.btn_tag_night_death), etNote, "夜死", record, night);
            setupQuickTag(nightView.findViewById(R.id.btn_tag_executed), etNote, "处决", record, night);
            setupQuickTag(nightView.findViewById(R.id.btn_tag_status), etNote, "醉/中", record, night);
            setupQuickTag(nightView.findViewById(R.id.btn_tag_trust), etNote, "信", record, night);
            setupQuickTag(nightView.findViewById(R.id.btn_tag_doubt), etNote, "存疑", record, night);
            setupQuickTag(nightView.findViewById(R.id.btn_tag_distrust), etNote, "不信", record, night);
            
            holder.llNightNotesContainer.addView(nightView);
        }

        holder.btnAddNightNote.setOnClickListener(v -> {
            if (addNightListener != null) {
                addNightListener.onAddNight(position, record);
            }
        });
    }

    private void setupQuickTag(View btn, EditText etNote, String tag, PlayerRecord record, int night) {
        if (btn == null) return;
        btn.setOnClickListener(v -> {
            String currentText = etNote.getText().toString();
            if (currentText.isEmpty()) {
                etNote.setText(tag + " ");
            } else {
                if (currentText.endsWith(" ")) {
                    etNote.setText(currentText + tag + " ");
                } else {
                    etNote.setText(currentText + " " + tag + " ");
                }
            }
            etNote.setSelection(etNote.getText().length());
        });
    }

    @Override
    public int getItemCount() {
        return records.size();
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvIndex, tvPossibleRoles;
        EditText etName;
        LinearLayout llNightNotesContainer;
        Button btnAddNightNote;
        TextWatcher nameWatcher;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvIndex = itemView.findViewById(R.id.tv_player_index);
            tvPossibleRoles = itemView.findViewById(R.id.tv_possible_roles);
            etName = itemView.findViewById(R.id.et_player_name);
            llNightNotesContainer = itemView.findViewById(R.id.ll_night_notes_container);
            btnAddNightNote = itemView.findViewById(R.id.btn_add_night_note);
        }
    }
}
