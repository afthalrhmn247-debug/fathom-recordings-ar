package com.afthalrhmn.fathom;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {

    private static final String KEYS_URL = "https://fathom.video/customize#api-access-header";
    private LinearLayout formContainer;
    private TextView statusText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col.setPadding(dp(16), dp(24), dp(16), dp(24));
        col.setBackgroundColor(Color.WHITE);

        TextView title = new TextView(this);
        title.setText("الإعدادات");
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setTextColor(Color.parseColor("#111111"));
        title.setGravity(Gravity.RIGHT);
        col.addView(title);

        statusText = new TextView(this);
        statusText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        statusText.setTextColor(Color.parseColor("#111111"));
        statusText.setGravity(Gravity.RIGHT);
        statusText.setPadding(dp(4), dp(8), dp(4), dp(8));
        statusText.setText(hasKey() ? "مفتاح Fathom API محفوظ على هذا الجهاز فقط." : "لا يوجد مفتاح محفوظ.");
        col.addView(statusText);

        Button change = makeButton("تغيير المفتاح");
        change.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { showChangeForm(col); }
        });
        col.addView(change);

        formContainer = new LinearLayout(this);
        formContainer.setOrientation(LinearLayout.VERTICAL);
        formContainer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col.addView(formContainer);

        Button delete = makeButton("حذف المفتاح من الجهاز");
        delete.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (!hasKey()) {
                    statusText.setText("لا يوجد مفتاح محفوظ.");
                    return;
                }
                new AlertDialog.Builder(SettingsActivity.this)
                        .setTitle("حذف المفتاح")
                        .setMessage("سيُحذف المفتاح من هذا الجهاز. هل أنت متأكد؟")
                        .setPositiveButton("نعم، احذف", new DialogInterface.OnClickListener() {
                            @Override public void onClick(DialogInterface d, int w) {
                                getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE).edit().remove(MainActivity.KEY_API).apply();
                                Toast.makeText(SettingsActivity.this, "تم حذف المفتاح", Toast.LENGTH_SHORT).show();
                                finish();
                            }
                        })
                        .setNegativeButton("إلغاء", null)
                        .show();
            }
        });
        col.addView(delete);

        Button openPage = makeButton("فتح صفحة مفاتيح Fathom");
        openPage.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                try {
                    startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(KEYS_URL)));
                } catch (Exception e) {
                    Toast.makeText(SettingsActivity.this, "تعذر فتح الرابط", Toast.LENGTH_SHORT).show();
                }
            }
        });
        col.addView(openPage);

        Button back = makeButton("رجوع");
        back.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { finish(); }
        });
        col.addView(back);

        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.setFillViewport(true);
        scroll.addView(col);
        setContentView(scroll);
    }

    private boolean hasKey() {
        SharedPreferences p = getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE);
        String k = p.getString(MainActivity.KEY_API, "");
        return k != null && !k.isEmpty();
    }

    private void showChangeForm(LinearLayout col) {
        formContainer.removeAllViews();

        final EditText input = new EditText(this);
        input.setHint("ألصق المفتاح الجديد هنا");
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        input.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        input.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        input.setSingleLine(true);
        input.setPadding(dp(12), dp(12), dp(12), dp(12));
        formContainer.addView(input);

        final TextView msg = new TextView(this);
        msg.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        msg.setTextColor(Color.parseColor("#0D47A1"));
        msg.setGravity(Gravity.RIGHT);
        formContainer.addView(msg);

        final Button save = makeButton("حفظ والتحقق");
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String key = input.getText().toString().trim();
                if (key.isEmpty()) {
                    msg.setText("أدخل المفتاح أولا");
                    return;
                }
                save.setEnabled(false);
                msg.setText("جارٍ التحقق من المفتاح...");
                new Thread(new Runnable() {
                    @Override public void run() {
                        try {
                            FathomApi.get("/meetings", key);
                            getSharedPreferences(MainActivity.PREFS, MODE_PRIVATE).edit().putString(MainActivity.KEY_API, key).apply();
                            runOnUiThread(new Runnable() {
                                @Override public void run() {
                                    save.setEnabled(true);
                                    input.setText("");
                                    msg.setText("تم حفظ المفتاح والتحقق منه.");
                                    statusText.setText("مفتاح Fathom API محفوظ على هذا الجهاز فقط.");
                                    Toast.makeText(SettingsActivity.this, "تم حفظ المفتاح", Toast.LENGTH_SHORT).show();
                                }
                            });
                        } catch (final Exception e) {
                            runOnUiThread(new Runnable() {
                                @Override public void run() {
                                    save.setEnabled(true);
                                    msg.setText("تعذر التحقق: تحقق من المفتاح والإنترنت");
                                }
                            });
                        }
                    }
                }).start();
            }
        });
        formContainer.addView(save);
    }

    private Button makeButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        b.setMinHeight(dp(56));
        b.setPadding(dp(8), dp(10), dp(8), dp(10));
        b.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        b.setLayoutParams(lp);
        return b;
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }
}
