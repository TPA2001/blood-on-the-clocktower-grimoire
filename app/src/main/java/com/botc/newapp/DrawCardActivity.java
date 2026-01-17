package com.botc.newapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.FrameLayout;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.HashMap;
import java.util.Map;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Type;

public class DrawCardActivity extends AppCompatActivity {

    private String scriptFileName;
    private boolean isExternal;
    private List<String> rolePool = new ArrayList<>();
    private List<PlayerState> playerStates = new ArrayList<>();
    private int currentPlayerIndex = 0;
    private int totalPlayers = 0;
    private int startPlayerNum = 1;

    private TextView tvPlayerInfo;
    private GridView gvCards;
    private FrameLayout flResultDialog;
    private ImageView ivRoleIcon;
    private TextView tvRoleName, tvRoleDescription, tvBluffs;
    private Button btnConfirm, btnStartGame;

    private List<String> bluffs = new ArrayList<>();
    private Map<String, RoleModel> roleDataMap = new HashMap<>();
    private List<String> gridCards = new ArrayList<>();
    private CardAdapter cardAdapter;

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
        setContentView(R.layout.activity_draw_card);

        scriptFileName = getIntent().getStringExtra("script_file");
        isExternal = getIntent().getBooleanExtra("is_external", false);
        if (scriptFileName == null) {
            finish();
            return;
        }
        
        startPlayerNum = getIntent().getIntExtra("start_player", 1);
        ArrayList<String> roles = getIntent().getStringArrayListExtra("selected_roles");
        if (roles != null) {
            rolePool.addAll(roles);
            Collections.shuffle(rolePool); // Re-enable shuffle for manual drawing
            totalPlayers = rolePool.size();
        }

        loadRoleData();

        ArrayList<String> bluffList = getIntent().getStringArrayListExtra("bluffs");
        if (bluffList != null) {
            bluffs.addAll(bluffList);
        }

        tvPlayerInfo = findViewById(R.id.tv_player_info);
        gvCards = findViewById(R.id.gv_cards);
        flResultDialog = findViewById(R.id.fl_result_dialog);
        ivRoleIcon = findViewById(R.id.iv_role_icon);
        tvRoleName = findViewById(R.id.tv_role_name);
        tvRoleDescription = findViewById(R.id.tv_role_description);
        tvBluffs = findViewById(R.id.tv_bluffs);
        btnConfirm = findViewById(R.id.btn_confirm);
        btnStartGame = findViewById(R.id.btn_start_game);

        // 初始化网格卡片
        for (int i = 0; i < totalPlayers; i++) {
            gridCards.add("TX.png");
        }
        cardAdapter = new CardAdapter(this, gridCards);
        gvCards.setAdapter(cardAdapter);

        gvCards.setOnItemClickListener((parent, view, position, id) -> {
            if ("TX.png".equals(gridCards.get(position))) {
                drawCard(position);
            }
        });

        btnConfirm.setOnClickListener(v -> {
            flResultDialog.setVisibility(View.GONE);
            currentPlayerIndex++;
            if (currentPlayerIndex < totalPlayers) {
                updateUI();
            } else {
                tvPlayerInfo.setText("所有玩家已完成抽卡");
                gvCards.setVisibility(View.GONE);
                btnStartGame.setVisibility(View.VISIBLE);
            }
        });

        btnStartGame.setOnClickListener(v -> {
            Intent intent = new Intent(this, AdjustRolesActivity.class);
            intent.putExtra("script_file", scriptFileName);
            intent.putExtra("is_external", isExternal);
            intent.putExtra("player_states", new ArrayList<>(playerStates));
            intent.putStringArrayListExtra("bluffs", new ArrayList<>(bluffs));
            intent.putExtra("selected_travelers", getIntent().getSerializableExtra("selected_travelers"));
            
            // Also pass the pool for re-randomize
            ArrayList<String> selectedRoles = getIntent().getStringArrayListExtra("selected_roles");
            if (selectedRoles != null) {
                ArrayList<RoleModel> pool = new ArrayList<>();
                for (String rName : selectedRoles) {
                    if (roleDataMap.containsKey(rName)) {
                        pool.add(roleDataMap.get(rName));
                    }
                }
                intent.putExtra("selected_roles_pool", pool);
            }

            startActivity(intent);
            finish();
        });

        updateUI();
    }

    private void drawCard(int position) {
        String roleName = rolePool.get(currentPlayerIndex);
        gridCards.set(position, roleName + ".png");
        cardAdapter.notifyDataSetChanged();

        int displayPlayerNum = (startPlayerNum + currentPlayerIndex);
        if (displayPlayerNum > totalPlayers) {
            displayPlayerNum -= totalPlayers;
        }

        PlayerState ps = new PlayerState();
        ps.setName("玩家 " + displayPlayerNum);
        ps.setRole(roleName);
        
        // 补充角色详细信息
        RoleModel role = roleDataMap.get(roleName);
        if (role != null) {
            ps.roleAbility = role.getAbility();
            ps.roleImage = role.getImage();
            ps.roleIconLocal = role.getIcon_local();
            ps.team = role.getTeam();
            ps.isGood = !"minion".equals(ps.team) && !"demon".equals(ps.team);
        }
        
        playerStates.add(ps);

        showResultDialog(ps.getName(), roleName);
    }

    private void showResultDialog(String playerName, String roleName) {
        RoleModel role = roleDataMap.get(roleName);
        if (role != null) {
            tvRoleName.setText(role.getName());
            tvRoleDescription.setText(role.getDescription());
            
            // 设置图标
            ImageLoader.loadRoleIcon(this, role, ivRoleIcon);

            // 恶魔伪装逻辑
            if ("demon".equals(role.getTeam()) && !bluffs.isEmpty()) {
                StringBuilder sb = new StringBuilder("恶魔的伪装: ");
                for (int i = 0; i < bluffs.size(); i++) {
                    sb.append(bluffs.get(i));
                    if (i < bluffs.size() - 1) sb.append(" / ");
                }
                tvBluffs.setText(sb.toString());
                tvBluffs.setVisibility(View.VISIBLE);
            } else {
                tvBluffs.setVisibility(View.GONE);
            }
        } else {
            tvRoleName.setText(roleName);
            tvRoleDescription.setText("");
            ivRoleIcon.setImageResource(R.drawable.tx);
            tvBluffs.setVisibility(View.GONE);
        }

        flResultDialog.setVisibility(View.VISIBLE);
    }

    private void updateUI() {
        int displayPlayerNum = (startPlayerNum + currentPlayerIndex);
        if (displayPlayerNum > totalPlayers) {
            displayPlayerNum -= totalPlayers;
        }
        tvPlayerInfo.setText("请玩家 " + displayPlayerNum + " (第 " + (currentPlayerIndex + 1) + " 位) 选择一张卡片");
    }

    private void loadRoleData() {
        InputStream is = null;
        java.io.BufferedReader reader = null;
        try {
            if (isExternal) {
                is = new FileInputStream(scriptFileName);
            } else {
                is = getAssets().open(scriptFileName);
            }
            reader = new java.io.BufferedReader(new java.io.InputStreamReader(is, "UTF-8"));

            Gson gson = new Gson();
            Type listType = new TypeToken<List<com.google.gson.JsonObject>>(){}.getType();
            List<com.google.gson.JsonObject> rawList = gson.fromJson(reader, listType);

            if (rawList != null) {
                for (com.google.gson.JsonObject obj : rawList) {
                    try {
                        if (obj.has("id")) {
                            String id = obj.get("id").getAsString();
                            if (!"_meta".equals(id)) {
                                RoleModel role = gson.fromJson(obj, RoleModel.class);
                                if (role != null && role.getName() != null) {
                                    roleDataMap.put(role.getName(), role);
                                }
                            }
                        }
                    } catch (Exception ignored) {}
                }
            }
        } catch (IOException e) {
            android.util.Log.e("DrawCardActivity", "加载剧本数据失败", e);
        } finally {
            try {
                if (reader != null) reader.close();
                if (is != null) is.close();
            } catch (IOException e) {
                e.printStackTrace();
            }
        }
    }
}