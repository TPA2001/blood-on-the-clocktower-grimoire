package com.botc.newapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import java.util.List;

public class PlayerStateAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private List<GrimoireItem> items;
    private OnPlayerClickListener listener;
    private OnGhostVoteClickListener ghostVoteListener;
    private OnHeaderClickListener headerClickListener;
    private boolean isNight = false;
    private boolean isCircularLayout = true;

    public interface OnPlayerClickListener {
        void onPlayerClick(int originalPosition, PlayerState state);
    }

    public interface OnHeaderClickListener {
        void onHeaderClick();
    }

    public void setOnHeaderClickListener(OnHeaderClickListener listener) {
        this.headerClickListener = listener;
    }

    public void setNightMode(boolean isNight) {
        this.isNight = isNight;
    }

    public void setCircularLayout(boolean isCircularLayout) {
        this.isCircularLayout = isCircularLayout;
    }

    public interface OnGhostVoteClickListener {
        void onGhostVoteClick(int position, PlayerState state);
    }

    public PlayerStateAdapter(List<GrimoireItem> items, OnPlayerClickListener listener) {
        this.items = items;
        this.listener = listener;
    }

    public void setOnGhostVoteClickListener(OnGhostVoteClickListener listener) {
        this.ghostVoteListener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        return items.get(position).type;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == GrimoireItem.TYPE_HEADER) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_grimoire_header, parent, false);
            return new HeaderViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_grimoire_player, parent, false);
            return new PlayerViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        GrimoireItem item = items.get(position);
        if (holder instanceof HeaderViewHolder) {
            HeaderViewHolder headerHolder = (HeaderViewHolder) holder;
            headerHolder.tvHeaderTitle.setText(item.headerTitle);
            
            int bgColor = isNight ? 
                holder.itemView.getContext().getResources().getColor(R.color.botc_primary_dark_night) : 
                holder.itemView.getContext().getResources().getColor(R.color.botc_primary_dark);
            int textColor = isNight ? 
                android.graphics.Color.WHITE : 
                holder.itemView.getContext().getResources().getColor(R.color.botc_on_primary);
                
            headerHolder.itemView.setBackgroundColor(bgColor);
            headerHolder.tvHeaderTitle.setTextColor(textColor);
            
            if (isCircularLayout) {
                headerHolder.itemView.setAlpha(1.0f);
            } else {
                headerHolder.itemView.setAlpha(1.0f);
            }
            
            headerHolder.itemView.setOnClickListener(v -> {
                if (headerClickListener != null) {
                    headerClickListener.onHeaderClick();
                }
            });
        } else if (holder instanceof PlayerViewHolder) {
            PlayerViewHolder playerHolder = (PlayerViewHolder) holder;
            PlayerState state = item.playerState;
            
            // Apply night mode to card background and text
            if (holder.itemView instanceof androidx.cardview.widget.CardView) {
                androidx.cardview.widget.CardView cardView = (androidx.cardview.widget.CardView) holder.itemView;
                int baseColor = isNight ? 
                    holder.itemView.getContext().getResources().getColor(R.color.botc_primary_night) : 
                    holder.itemView.getContext().getResources().getColor(R.color.botc_primary);
                
                cardView.setCardBackgroundColor(baseColor);
                
                // Add transparency for circular layout
                if (isCircularLayout) {
                    cardView.setAlpha(1.0f); 
                    cardView.setCardElevation(0f); // 圆形排列时去掉阴影，增加透明质感
                } else {
                    cardView.setAlpha(1.0f);
                    cardView.setCardElevation(4f); // 顺序排列时保持阴影
                }
            }

            int textColor = isNight ? 
                android.graphics.Color.WHITE : 
                holder.itemView.getContext().getResources().getColor(R.color.botc_on_primary);
            
            playerHolder.tvPlayerName.setTextColor(textColor);
            playerHolder.tvPlayerNum.setTextColor(textColor);
            playerHolder.tvMarkers.setTextColor(isNight ? 
                holder.itemView.getContext().getResources().getColor(R.color.botc_accent_night) : 
                holder.itemView.getContext().getResources().getColor(R.color.botc_accent));

            playerHolder.tvPlayerName.setText(state.name);
            playerHolder.tvRoleName.setText(state.roleName);
            playerHolder.tvPlayerNum.setText(String.valueOf(item.originalPosition + 1));
            
            // Markers display
            if (state.markers != null && !state.markers.isEmpty()) {
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < state.markers.size(); i++) {
                    sb.append(state.markers.get(i).getName());
                    if (i < state.markers.size() - 1) sb.append(", ");
                }
                playerHolder.tvMarkers.setText(sb.toString());
                playerHolder.tvMarkers.setVisibility(View.VISIBLE);
                android.util.Log.d("PlayerStateAdapter", "Setting markers for " + state.name + ": " + sb.toString());
            } else {
                playerHolder.tvMarkers.setVisibility(View.GONE);
            }

            // Alive status
            if (!state.isAlive) {
                playerHolder.ivDeathMarker.setVisibility(View.VISIBLE);
            } else {
                playerHolder.ivDeathMarker.setVisibility(View.GONE);
            }
            // Always set alpha to 1.0 as requested
            playerHolder.ivAvatar.setAlpha(1.0f);
            playerHolder.ivAvatarBg.setAlpha(1.0f);
            playerHolder.tvPlayerName.setAlpha(1.0f);
            playerHolder.tvRoleName.setAlpha(1.0f);
            playerHolder.tvMarkers.setAlpha(1.0f);
            
            // Ghost vote status (only for dead players)
            if (!state.isAlive && state.hasGhostVote) {
                playerHolder.ivGhostVote.setVisibility(View.VISIBLE);
            } else {
                playerHolder.ivGhostVote.setVisibility(View.GONE);
            }

            playerHolder.ivGhostVote.setOnClickListener(v -> {
                if (ghostVoteListener != null) {
                    ghostVoteListener.onGhostVoteClick(item.originalPosition, state);
                }
            });

            // Team color and name formatting
            if (state.team != null) {
                String team = state.team.toLowerCase();
                int teamColor = 0xFFFFFFFF;
                String teamCn = state.team;

                if (team.contains("townsfolk") || team.contains("town")) {
                    teamCn = "镇民";
                    teamColor = 0xFF4CAF50; // Green
                } else if (team.contains("outsider")) {
                    teamCn = "外来者";
                    teamColor = 0xFF2196F3; // Blue
                } else if (team.contains("minion")) {
                    teamCn = "爪牙";
                    teamColor = 0xFFF44336; // Red
                } else if (team.contains("demon")) {
                    teamCn = "恶魔";
                    teamColor = 0xFFB71C1C; // Dark Red
                } else if (team.contains("traveler")) {
                    teamCn = "旅行者";
                    teamColor = 0xFFDAA520; // Gold
                }
                
                playerHolder.tvRoleName.setText(state.roleName + " [" + teamCn + "]");
                playerHolder.tvRoleName.setTextColor(teamColor);
            } else {
                playerHolder.tvRoleName.setText(state.roleName);
                playerHolder.tvRoleName.setTextColor(textColor);
            }

            // Role Image
            RoleModel dummyRole = new RoleModel();
            dummyRole.setName(state.roleName);
            dummyRole.setImage(state.roleImage);
            dummyRole.setIcon_local(state.roleIconLocal);
            ImageLoader.loadRoleIcon(playerHolder.itemView.getContext(), dummyRole, playerHolder.ivAvatar);

            playerHolder.itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onPlayerClick(item.originalPosition, state);
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    public static class HeaderViewHolder extends RecyclerView.ViewHolder {
        TextView tvHeaderTitle;
        public HeaderViewHolder(@NonNull View itemView) {
            super(itemView);
            tvHeaderTitle = itemView.findViewById(R.id.tv_header_title);
        }
    }

    public static class PlayerViewHolder extends RecyclerView.ViewHolder {
        ImageView ivAvatar, ivAvatarBg, ivDeathMarker, ivGhostVote;
        TextView tvPlayerName, tvRoleName, tvMarkers, tvPlayerNum;

        public PlayerViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAvatarBg = itemView.findViewById(R.id.iv_player_avatar_bg);
            ivAvatar = itemView.findViewById(R.id.iv_player_avatar);
            ivDeathMarker = itemView.findViewById(R.id.iv_death_marker);
            ivGhostVote = itemView.findViewById(R.id.iv_ghost_vote);
            tvPlayerName = itemView.findViewById(R.id.tv_player_name);
            tvRoleName = itemView.findViewById(R.id.tv_role_name);
            tvMarkers = itemView.findViewById(R.id.tv_markers);
            tvPlayerNum = itemView.findViewById(R.id.tv_player_num);
        }
    }
}
