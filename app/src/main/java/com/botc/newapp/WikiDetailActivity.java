package com.botc.newapp;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.gson.Gson;
import java.io.File;

public class WikiDetailActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wiki_detail);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        String type = getIntent().getStringExtra("type");
        if (type != null) {
            String name = getIntent().getStringExtra("name");
            displayOther(type, name);
        } else {
            String roleJson = getIntent().getStringExtra("role_json");
            if (roleJson != null) {
                RoleModel role = new Gson().fromJson(roleJson, RoleModel.class);
                displayRole(role);
            }
        }
    }

    private void displayOther(String type, String name) {
        TextView tvName = findViewById(R.id.tv_detail_name);
        TextView tvTeam = findViewById(R.id.tv_detail_team);
        TextView tvDescription = findViewById(R.id.tv_detail_description);
        ImageView ivIcon = findViewById(R.id.iv_detail_icon);

        tvName.setText(name.replace(".md", ""));
        tvTeam.setText(type.equals("rules") ? "游戏规则" : "剧本详情");
        ivIcon.setVisibility(View.GONE);

        try {
            String path = "";
            if (type.equals("rules")) {
                path = "rules/" + name;
            } else {
                path = "scripts/" + name + "/" + name + ".md";
            }
            
            java.io.InputStream is = getAssets().open(path);
            
            // 处理 BOM (Byte Order Mark)
            java.io.PushbackInputStream pis = new java.io.PushbackInputStream(is, 3);
            byte[] bom = new byte[3];
            int readCount = pis.read(bom, 0, 3);
            if (readCount == 3 && bom[0] == (byte)0xEF && bom[1] == (byte)0xBB && bom[2] == (byte)0xBF) {
                // 是 UTF-8 BOM，不需要 push back
            } else if (readCount != -1) {
                pis.unread(bom, 0, readCount);
            }

            java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(pis, "UTF-8"));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line).append("\n");
            }
            reader.close();
            is.close();
            String content = sb.toString();
            
            // Basic markdown-like cleaning
            content = content.replace("## ", "\n")
                           .replace("# ", "\n")
                           .replace("**", "")
                           .replace("- ", "\n• ");
            
            tvDescription.setText(content);
        } catch (Exception e) {
            tvDescription.setText("加载内容失败: " + e.getMessage());
        }
    }

    private void displayRole(RoleModel role) {
        TextView tvName = findViewById(R.id.tv_detail_name);
        TextView tvTeam = findViewById(R.id.tv_detail_team);
        TextView tvDescription = findViewById(R.id.tv_detail_description);
        ImageView ivIcon = findViewById(R.id.iv_detail_icon);

        tvName.setText(role.getName());
        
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
        
        tvTeam.setText("[" + teamCn + "]");
        tvTeam.setTextColor(teamColor);

        // Simple markdown-like replacement for basic display
        String desc = role.getDescription();
        if (desc != null) {
            desc = desc.replace("## ", "").replace("**", "");
            tvDescription.setText(desc);
        }

        ImageLoader.loadRoleIcon(this, role, ivIcon);
    }
}