package com.botc.newapp;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.widget.ImageView;
import com.bumptech.glide.Glide;
import java.io.IOException;
import java.io.InputStream;

public class ImageLoader {
    public static void loadRoleIcon(Context context, RoleModel role, ImageView imageView) {
        if (role == null) {
            imageView.setImageResource(R.drawable.tx);
            return;
        }

        String localPath = role.getIcon_local();
        if (localPath == null || localPath.isEmpty()) {
            // If icon_local is missing, try to infer it from name
            String safeName = role.getName();
            if (safeName != null) {
                // Replace invalid characters with _ to match download_icons.py
                safeName = safeName.replaceAll("[\\\\/*?:\"<>|]", "_");
                localPath = "icons/" + safeName + ".png";
            }
        }
        
        String remoteUrl = role.getImage();

        loadRoleIcon(context, localPath, remoteUrl, imageView);
    }

    public static void loadRoleIcon(Context context, String localPath, String remoteUrl, ImageView imageView) {
        if (localPath != null && !localPath.isEmpty()) {
            try {
                String[] extensions = {".png", ".jpg", ".jpeg", ".gif"};
                String basePath = localPath;
                if (!basePath.startsWith("icons/") && !basePath.contains("/")) {
                    basePath = "icons/" + basePath;
                }
                if (basePath.contains(".")) {
                    basePath = basePath.substring(0, basePath.lastIndexOf("."));
                }
                
                boolean found = false;
                for (String ext : extensions) {
                    String pathWithExt = basePath + ext;
                    try (InputStream is = context.getAssets().open(pathWithExt)) {
                        Bitmap bitmap = BitmapFactory.decodeStream(is);
                        if (bitmap != null) {
                            imageView.setImageBitmap(bitmap);
                            found = true;
                            break;
                        }
                    } catch (IOException ignored) {}
                }

                if (found) return;

            } catch (Exception e) {
                android.util.Log.e("ImageLoader", "加载本地图标失败: " + e.getMessage());
            }
        }

        if (remoteUrl != null && !remoteUrl.isEmpty()) {
            Glide.with(context)
                .load(remoteUrl)
                .placeholder(R.drawable.tx)
                .error(R.drawable.tx)
                .into(imageView);
        } else {
            imageView.setImageResource(R.drawable.tx);
        }
    }

    public static void loadImage(Context context, String url, ImageView imageView) {
        if (url != null && !url.isEmpty()) {
            Glide.with(context)
                .load(url)
                .placeholder(R.drawable.tx)
                .error(R.drawable.tx)
                .into(imageView);
        } else {
            imageView.setImageResource(R.drawable.tx);
        }
    }
}
