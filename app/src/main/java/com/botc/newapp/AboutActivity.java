package com.botc.newapp;

import android.os.Bundle;
import android.widget.ImageButton;
import android.widget.ImageView;
import androidx.appcompat.app.AppCompatActivity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import java.io.InputStream;

public class AboutActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);

        ImageButton btnBack = findViewById(R.id.btn_back);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        // 加载支付宝收款码
        ImageView ivDonation = findViewById(R.id.iv_donation);
        if (ivDonation != null) {
            try {
                InputStream is = getAssets().open("scripts/zfb.jpg");
                Bitmap bitmap = BitmapFactory.decodeStream(is);
                ivDonation.setImageBitmap(bitmap);
                is.close();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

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
}
