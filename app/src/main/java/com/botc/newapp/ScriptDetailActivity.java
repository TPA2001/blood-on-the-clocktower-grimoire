package com.botc.newapp;

import android.content.Intent;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ScriptDetailActivity extends AppCompatActivity {

    private ScriptModel script;
    private List<RoleModel> roles = new ArrayList<>();
    private List<RoleModel> firstNightRoles = new ArrayList<>();
    private List<RoleModel> otherNightRoles = new ArrayList<>();
    private Map<String, List<String>> jinxMap = new HashMap<>();
    private LinearLayout contentContainer;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_script_detail);

        contentContainer = findViewById(R.id.script_content_container);

        findViewById(R.id.btn_back).setOnClickListener(v -> finish());

        String scriptJson = getIntent().getStringExtra("script_json");
        if (scriptJson != null) {
            script = new Gson().fromJson(scriptJson, ScriptModel.class);
            loadScriptData();
            displayScript();
        }
    }

    private void loadScriptData() {
        try {
            InputStream is;
            if (script.isExternal()) {
                is = new java.io.FileInputStream(script.getFileName());
            } else {
                is = getAssets().open("scripts_json/" + script.getFileName());
            }
            InputStreamReader reader = new InputStreamReader(is, "UTF-8");
            JsonArray jsonArray = com.google.gson.JsonParser.parseReader(reader).getAsJsonArray();

            for (JsonElement element : jsonArray) {
                JsonObject obj = element.getAsJsonObject();
                if (obj.has("id") && "_meta".equals(obj.get("id").getAsString())) {
                    continue;
                }

                RoleModel role = new RoleModel();
                role.setId(obj.has("id") ? obj.get("id").getAsString() : "");
                role.setName(obj.has("name") ? obj.get("name").getAsString() : "");
                role.setTeam(obj.has("team") ? obj.get("team").getAsString() : "");
                role.setDescription(obj.has("ability") ? obj.get("ability").getAsString() : "");
                role.setImageUrl(obj.has("image") ? obj.get("image").getAsString() : "");

                if (obj.has("firstNight") && obj.get("firstNight").getAsInt() > 0) {
                    role.setFirstNightOrder(obj.get("firstNight").getAsInt());
                }
                if (obj.has("otherNight") && obj.get("otherNight").getAsInt() > 0) {
                    role.setOtherNightOrder(obj.get("otherNight").getAsInt());
                }

                roles.add(role);
            }

            Collections.sort(roles, (r1, r2) -> {
                Map<String, Integer> teamOrder = new HashMap<>();
                teamOrder.put("townsfolk", 1);
                teamOrder.put("outsider", 2);
                teamOrder.put("minion", 3);
                teamOrder.put("demon", 4);
                int order1 = teamOrder.getOrDefault(r1.getTeam(), 5);
                int order2 = teamOrder.getOrDefault(r2.getTeam(), 5);
                if (order1 != order2) return Integer.compare(order1, order2);
                return (r1.getName() != null ? r1.getName() : "").compareTo(r2.getName() != null ? r2.getName() : "");
            });

            for (RoleModel role : roles) {
                if (role.getFirstNightOrder() > 0) {
                    firstNightRoles.add(role);
                }
                if (role.getOtherNightOrder() > 0) {
                    otherNightRoles.add(role);
                }
            }

            Collections.sort(firstNightRoles, Comparator.comparingInt(RoleModel::getFirstNightOrder));
            Collections.sort(otherNightRoles, Comparator.comparingInt(RoleModel::getOtherNightOrder));

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void displayScript() {
        TextView tvTitle = findViewById(R.id.tv_script_title);
        TextView tvAuthor = findViewById(R.id.tv_script_author);
        ImageView ivLogo = findViewById(R.id.iv_script_logo);

        tvTitle.setText(script.getName());
        tvAuthor.setText("作者: " + script.getAuthor());

        if (script.getLogo() != null && !script.getLogo().isEmpty()) {
            ImageLoader.loadImage(this, script.getLogo(), ivLogo);
        } else {
            ivLogo.setVisibility(View.GONE);
        }

        contentContainer.removeAllViews();

        addSectionTitle("镇民");
        addTeamRoles("townsfolk");

        addSectionTitle("外来者");
        addTeamRoles("outsider");

        addSectionTitle("爪牙");
        addTeamRoles("minion");

        addSectionTitle("恶魔");
        addTeamRoles("demon");

        addSectionTitle("首个夜晚");
        addNightRoles(firstNightRoles);

        addSectionTitle("其他夜晚");
        addNightRoles(otherNightRoles);
    }

    private void addSectionTitle(String title) {
        TextView tvTitle = new TextView(this);
        tvTitle.setText(title);
        tvTitle.setTextSize(18);
        tvTitle.setTypeface(null, Typeface.BOLD);
        tvTitle.setTextColor(getResources().getColor(R.color.botc_accent));
        tvTitle.setPadding(16, 24, 16, 12);
        contentContainer.addView(tvTitle);
    }

    private void addNightRoles(List<RoleModel> nightRoles) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(16, 8, 16, 16);

        for (RoleModel role : nightRoles) {
            View roleView = createRoleView(role);
            layout.addView(roleView);
        }

        contentContainer.addView(layout);
    }

    private void addTeamRoles(String team) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(16, 8, 16, 16);

        for (RoleModel role : roles) {
            if (team.equals(role.getTeam())) {
                View roleView = createRoleView(role);
                layout.addView(roleView);
            }
        }

        contentContainer.addView(layout);
    }

    private View createRoleView(RoleModel role) {
        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setPadding(12, 12, 12, 12);
        layout.setBackgroundColor(getResources().getColor(R.color.botc_bg_card));
        layout.setPadding(16, 16, 16, 16);

        ImageView ivIcon = new ImageView(this);
        LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(80, 80);
        iconParams.setMargins(0, 0, 16, 0);
        ivIcon.setLayoutParams(iconParams);
        ImageLoader.loadRoleIcon(this, role, ivIcon);

        LinearLayout textLayout = new LinearLayout(this);
        textLayout.setOrientation(LinearLayout.VERTICAL);
        LinearLayout.LayoutParams textParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1);
        textLayout.setLayoutParams(textParams);

        TextView tvName = new TextView(this);
        tvName.setText(role.getName());
        tvName.setTextSize(16);
        tvName.setTypeface(null, Typeface.BOLD);
        tvName.setTextColor(getTeamColor(role.getTeam()));

        TextView tvAbility = new TextView(this);
        tvAbility.setText(role.getDescription());
        tvAbility.setTextSize(14);
        tvAbility.setTextColor(getResources().getColor(R.color.botc_on_primary_hint));
        tvAbility.setPadding(0, 8, 0, 0);

        textLayout.addView(tvName);
        textLayout.addView(tvAbility);

        for (RoleModel otherRole : roles) {
            if (!otherRole.getName().equals(role.getName())) {
                String jinxDescription = JinxManager.getInstance().getJinxDescription(role.getName(), otherRole.getName());
                if (!jinxDescription.isEmpty()) {
                    TextView tvJinx = new TextView(this);
                    tvJinx.setText("相克: " + otherRole.getName() + " - " + jinxDescription);
                    tvJinx.setTextSize(12);
                    tvJinx.setTextColor(getResources().getColor(R.color.team_minion));
                    tvJinx.setPadding(0, 4, 0, 0);
                    textLayout.addView(tvJinx);
                }
            }
        }

        layout.addView(ivIcon);
        layout.addView(textLayout);

        return layout;
    }

    private int getTeamColor(String team) {
        if (team == null) return getResources().getColor(R.color.botc_on_primary_hint);
        switch (team.toLowerCase()) {
            case "townsfolk":
                return getResources().getColor(R.color.team_townsfolk);
            case "outsider":
                return getResources().getColor(R.color.team_outsider);
            case "minion":
                return getResources().getColor(R.color.team_minion);
            case "demon":
                return getResources().getColor(R.color.team_demon);
            case "traveler":
                return getResources().getColor(R.color.team_traveler);
            case "fabled":
                return getResources().getColor(R.color.team_fabled);
            default:
                return getResources().getColor(R.color.botc_on_primary_hint);
        }
    }
}
