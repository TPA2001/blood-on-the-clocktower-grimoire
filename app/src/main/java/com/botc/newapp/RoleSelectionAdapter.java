package com.botc.newapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;

public class RoleSelectionAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
    private static final int TYPE_HEADER = 0;
    private static final int TYPE_ROLE = 1;

    public static class ListItem {
        public int type;
        public String headerTitle;
        public String headerCount;
        public RoleModel role;

        public ListItem(String title, String count) {
            this.type = TYPE_HEADER;
            this.headerTitle = title;
            this.headerCount = count;
        }

        public ListItem(RoleModel role) {
            this.type = TYPE_ROLE;
            this.role = role;
        }
    }

    public interface OnRoleClickListener {
        void onRoleClick(RoleModel role);
    }

    private List<ListItem> items;
    private int targetTownsfolk, targetOutsider, targetMinion, targetDemon;
    private OnRoleClickListener onRoleClickListener;

    public RoleSelectionAdapter(List<ListItem> items) {
        this.items = items;
    }

    public void setOnRoleClickListener(OnRoleClickListener listener) {
        this.onRoleClickListener = listener;
    }

    public void setItems(List<ListItem> items) {
        this.items = items;
        notifyDataSetChanged();
    }

    public void setTargetCounts(int tf, int os, int mn, int dm) {
        this.targetTownsfolk = tf;
        this.targetOutsider = os;
        this.targetMinion = mn;
        this.targetDemon = dm;
        updateHeaderCounts();
        notifyDataSetChanged();
    }

    public void updateHeaderCounts() {
        int tf = 0, os = 0, mn = 0, dm = 0;
        for (ListItem item : items) {
            if (item.type == TYPE_ROLE && item.role.isSelected()) {
                String team = item.role.getTeam();
                if ("townsfolk".equals(team)) tf++;
                else if ("outsider".equals(team)) os++;
                else if ("minion".equals(team)) mn++;
                else if ("demon".equals(team)) dm++;
            }
        }
        for (ListItem item : items) {
            if (item.type == TYPE_HEADER) {
                if ("镇民".equals(item.headerTitle)) item.headerCount = tf + "/" + targetTownsfolk;
                else if ("外来者".equals(item.headerTitle)) item.headerCount = os + "/" + targetOutsider;
                else if ("爪牙".equals(item.headerTitle)) item.headerCount = mn + "/" + targetMinion;
                else if ("恶魔".equals(item.headerTitle)) item.headerCount = dm + "/" + targetDemon;
            }
        }
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).type;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_HEADER) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_role_header, parent, false);
            return new HeaderViewHolder(v);
        } else {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_role_selection, parent, false);
            return new RoleViewHolder(v);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        ListItem item = items.get(position);
        if (holder instanceof HeaderViewHolder) {
            HeaderViewHolder h = (HeaderViewHolder) holder;
            h.tvTitle.setText(item.headerTitle);
            h.tvCount.setText(item.headerCount);
        } else if (holder instanceof RoleViewHolder) {
            RoleViewHolder h = (RoleViewHolder) holder;
            RoleModel role = item.role;
            h.tvName.setText(role.getName());
            
            // 设置阵营名称和颜色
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
                } else if (t.contains("fabled")) {
                    teamCn = "传奇";
                    teamColor = 0xFF9370DB;
                }
            }

            if (h.tvTeam != null) {
                h.tvTeam.setText("[" + teamCn + "]");
                h.tvTeam.setTextColor(teamColor);
            }
            if (h.tvAbility != null) {
                h.tvAbility.setText(role.getDescription());
            }
            h.checkBox.setChecked(role.isSelected());
            h.viewTeamColor.setBackgroundColor(teamColor);

            ImageLoader.loadRoleIcon(h.itemView.getContext(), role, h.ivRoleIcon);

            h.itemView.setOnClickListener(v -> {
                role.setSelected(!role.isSelected());
                updateHeaderCounts();
                notifyDataSetChanged();
                if (onRoleClickListener != null) {
                    onRoleClickListener.onRoleClick(role);
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class RoleViewHolder extends RecyclerView.ViewHolder {
        TextView tvName, tvTeam, tvAbility;
        CheckBox checkBox;
        ImageView ivRoleIcon;
        View viewTeamColor;

        public RoleViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_role_name);
            tvTeam = itemView.findViewById(R.id.tv_role_team);
            tvAbility = itemView.findViewById(R.id.tv_role_ability);
            checkBox = itemView.findViewById(R.id.cb_role);
            ivRoleIcon = itemView.findViewById(R.id.iv_role_icon);
            viewTeamColor = itemView.findViewById(R.id.view_team_color);
        }
    }

    static class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle, tvCount;
        public HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_header_title);
            tvCount = itemView.findViewById(R.id.tv_header_count);
        }
    }
}
