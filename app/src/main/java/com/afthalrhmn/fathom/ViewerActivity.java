package com.afthalrhmn.fathom;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class ViewerActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        String t = getIntent().getStringExtra("title");
        final String title = t == null ? "" : t;
        String x = getIntent().getStringExtra("text");
        final String body = x == null ? "" : x;

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col.setPadding(dp(16), dp(24), dp(16), dp(24));
        col.setBackgroundColor(Color.WHITE);

        TextView titleView = new TextView(this);
        titleView.setText(title);
        titleView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        titleView.setTypeface(Typeface.DEFAULT_BOLD);
        titleView.setTextColor(Color.parseColor("#111111"));
        titleView.setGravity(Gravity.RIGHT);
        col.addView(titleView);

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button copy = new Button(this);
        copy.setText("نسخ النص");
        copy.setAllCaps(false);
        copy.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        copy.setMinHeight(dp(56));
        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp1.setMargins(dp(4), dp(8), dp(4), dp(8));
        copy.setLayoutParams(lp1);
        row.addView(copy);

        Button share = new Button(this);
        share.setText("مشاركة النص");
        share.setAllCaps(false);
        share.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        share.setMinHeight(dp(56));
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp2.setMargins(dp(4), dp(8), dp(4), dp(8));
        share.setLayoutParams(lp2);
        row.addView(share);
        col.addView(row);

        Button back = new Button(this);
        back.setText("رجوع");
        back.setAllCaps(false);
        back.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        back.setMinHeight(dp(56));
        LinearLayout.LayoutParams lp3 = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp3.setMargins(dp(4), dp(4), dp(4), dp(12));
        back.setLayoutParams(lp3);
        col.addView(back);

        TextView textView = new TextView(this);
        textView.setText(body);
        textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        textView.setTextColor(Color.parseColor("#111111"));
        textView.setTextIsSelectable(true);
        textView.setLineSpacing(0f, 1.3f);
        textView.setGravity(Gravity.RIGHT);
        col.addView(textView);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.setFillViewport(true);
        scroll.addView(col);
        setContentView(scroll);

        copy.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
                if (cm != null) {
                    cm.setPrimaryClip(ClipData.newPlainText("Fathom", body));
                    Toast.makeText(ViewerActivity.this, "تم نسخ النص", Toast.LENGTH_SHORT).show();
                }
            }
        });
        share.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                Intent send = new Intent(Intent.ACTION_SEND);
                send.setType("text/plain");
                send.putExtra(Intent.EXTRA_SUBJECT, title);
                send.putExtra(Intent.EXTRA_TEXT, body);
                startActivity(Intent.createChooser(send, "مشاركة النص"));
            }
        });
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }
}
