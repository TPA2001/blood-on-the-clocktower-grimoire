package com.botc.newapp;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.card.MaterialCardView;
import java.util.List;

public class ScriptAdapter extends RecyclerView.Adapter<ScriptAdapter.ViewHolder> {

    private List<ScriptModel> scripts;
    private OnScriptClickListener listener;
    private int selectedPosition = -1;

    public interface OnScriptClickListener {
        void onScriptClick(ScriptModel script);
    }

    public ScriptAdapter(List<ScriptModel> scripts, OnScriptClickListener listener) {
        this.scripts = scripts;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_script, parent, false);
        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        ScriptModel script = scripts.get(position);
        holder.tvName.setText(script.getName());
        holder.tvAuthor.setText("作者: " + (script.getAuthor() != null ? script.getAuthor() : "未知"));
        
        if (holder.itemView instanceof MaterialCardView) {
            MaterialCardView card = (MaterialCardView) holder.itemView;
            if (selectedPosition == position) {
                card.setStrokeColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.botc_accent));
                card.setStrokeWidth(6); 
                card.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.botc_primary_dark));
            } else {
                card.setStrokeColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.botc_primary_dark));
                card.setStrokeWidth(2);
                card.setCardBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.botc_bg_card));
            }
        }

        holder.itemView.setOnClickListener(v -> {
            int oldPos = selectedPosition;
            selectedPosition = holder.getAdapterPosition();
            notifyItemChanged(oldPos);
            notifyItemChanged(selectedPosition);
            listener.onScriptClick(script);
        });
    }

    @Override
    public int getItemCount() {
        return scripts.size();
    }

    public void resetSelection() {
        selectedPosition = -1;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvAuthor;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_script_name);
            tvAuthor = itemView.findViewById(R.id.tv_script_author);
        }
    }
}
