package com.botc.newapp;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;
import java.util.List;

public class CardAdapter extends BaseAdapter {
    private Context context;
    private List<String> cards;

    public CardAdapter(Context context, List<String> cards) {
        this.context = context;
        this.cards = cards;
    }

    @Override
    public int getCount() {
        return cards.size();
    }

    @Override
    public Object getItem(int position) {
        return cards.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(android.R.layout.simple_list_item_1, parent, false);
            // 这里我们手动创建一个简单的布局来显示卡片背部
            ImageView iv = new ImageView(context);
            int size = (int) (80 * context.getResources().getDisplayMetrics().density);
            iv.setLayoutParams(new ViewGroup.LayoutParams(size, size));
            iv.setPadding(8, 8, 8, 8);
            iv.setScaleType(ImageView.ScaleType.FIT_CENTER);
            iv.setImageResource(R.drawable.tx); // 使用 tx 作为卡片背部
            convertView = iv;
        }
        
        ImageView iv = (ImageView) convertView;
        String cardStatus = cards.get(position);
        if ("TX.png".equals(cardStatus)) {
            iv.setImageResource(R.drawable.tx);
            iv.setAlpha(1.0f);
        } else {
            iv.setImageResource(R.drawable.bk1); // 已抽走的显示边框
            iv.setAlpha(0.3f);
        }
        
        return convertView;
    }
}
