package com.afthalrhmn.fathom;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DownloadManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.text.TextUtils;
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

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {

    public static final String PREFS = "fathom_prefs";
    public static final String KEY_API = "api_key";
    private static final String KEYS_URL = "https://fathom.video/customize#api-access-header";

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private LinearLayout root;
    private LinearLayout listContainer;
    private TextView statusView;
    private Button refreshButton;
    private Button moreButton;
    private String nextCursor = null;
    private String shownKey = "";
    private boolean loading = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().getDecorView().setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        shownKey = apiKey();
        if (shownKey.isEmpty()) {
            showSetup();
        } else {
            showMain();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        String k = apiKey();
        if (!k.equals(shownKey)) {
            shownKey = k;
            if (k.isEmpty()) {
                showSetup();
            } else {
                showMain();
            }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        executor.shutdownNow();
    }

    private SharedPreferences prefs() {
        return getSharedPreferences(PREFS, MODE_PRIVATE);
    }

    private String apiKey() {
        return prefs().getString(KEY_API, "");
    }

    private int dp(int v) {
        return (int) TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, getResources().getDisplayMetrics());
    }

    private LinearLayout newColumn() {
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col.setPadding(dp(16), dp(24), dp(16), dp(24));
        col.setBackgroundColor(Color.WHITE);
        return col;
    }

    private void setRoot(LinearLayout col) {
        ScrollView scroll = new ScrollView(this);
        scroll.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        scroll.setFillViewport(true);
        scroll.addView(col);
        setContentView(scroll);
        root = col;
    }

    private TextView makeText(String text, int sp, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        tv.setTextColor(Color.parseColor("#111111"));
        tv.setLineSpacing(0f, 1.25f);
        tv.setGravity(Gravity.RIGHT);
        if (bold) tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(dp(4), dp(4), dp(4), dp(4));
        return tv;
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

    private Button makeHalfButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        b.setMinHeight(dp(56));
        b.setPadding(dp(4), dp(10), dp(4), dp(10));
        b.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        lp.setMargins(dp(4), dp(4), dp(4), dp(4));
        b.setLayoutParams(lp);
        return b;
    }

    private LinearLayout makeRow() {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        row.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return row;
    }

    private void setStatus(String s) {
        if (statusView != null) {
            statusView.setText(s);
        }
    }

    private void openUrl(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(i);
        } catch (Exception e) {
            Toast.makeText(this, "تعذر فتح الرابط", Toast.LENGTH_SHORT).show();
        }
    }

    private void openViewer(String title, String text) {
        Intent i = new Intent(this, ViewerActivity.class);
        i.putExtra("title", title);
        i.putExtra("text", text);
        startActivity(i);
    }

    private String friendly(Exception e) {
        String m = e.getMessage() == null ? "" : e.getMessage();
        if (m.contains("HTTP 401")) return "المفتاح غير صحيح أو منتهي الصلاحية";
        if (m.contains("HTTP 403")) return "لا توجد صلاحية للوصول إلى هذا التسجيل";
        if (m.contains("HTTP 404")) return "العنصر غير موجود";
        if (m.contains("HTTP 422")) return "لا يوجد ملف قابل للتنزيل لهذا التسجيل";
        if (m.contains("HTTP 429")) return "طلبات كثيرة، انتظر قليلا ثم أعد المحاولة";
        if (m.contains("Unable to resolve host") || m.contains("Failed to connect") || m.contains("UnknownHost") || m.contains("timeout") || m.contains("timed out")) return "تعذر الاتصال بالإنترنت";
        return "حدث خطأ، أعد المحاولة";
    }

    private void showSetup() {
        LinearLayout col = newColumn();
        col.addView(makeText("تسجيلاتي من Fathom", 26, true));

        TextView help = makeText("هذا التطبيق يعرض تسجيلاتك من Fathom على جهازك.\n\nلا يحتوي التطبيق على أي مفتاح. أدخل مفتاح Fathom API مرة واحدة وسيُحفظ على هذا الجهاز فقط.\n\nكيف تحصل على المفتاح:\n1. افتح fathom.video وسجّل الدخول.\n2. الإعدادات ← API Access.\n3. اختر Add ثم Generate API Key وانسخه.\n4. الصقه هنا واضغط حفظ والتحقق.", 19, false);
        col.addView(help);

        final EditText keyInput = new EditText(this);
        keyInput.setHint("ألصق مفتاح API هنا");
        keyInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        keyInput.setTextSize(TypedValue.COMPLEX_UNIT_SP, 19);
        keyInput.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        keyInput.setSingleLine(true);
        keyInput.setPadding(dp(12), dp(12), dp(12), dp(12));
        col.addView(keyInput);

        final TextView msg = makeText("", 18, false);
        col.addView(msg);

        Button openPage = makeButton("فتح صفحة مفاتيح Fathom");
        openPage.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openUrl(KEYS_URL); }
        });
        col.addView(openPage);

        final Button save = makeButton("حفظ والتحقق");
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                final String key = keyInput.getText().toString().trim();
                if (key.isEmpty()) {
                    msg.setText("أدخل المفتاح أولا");
                    return;
                }
                save.setEnabled(false);
                msg.setText("جارٍ التحقق من المفتاح...");
                executor.execute(new Runnable() {
                    @Override public void run() {
                        try {
                            FathomApi.get("/meetings", key);
                            mainHandler.post(new Runnable() {
                                @Override public void run() {
                                    prefs().edit().putString(KEY_API, key).apply();
                                    shownKey = key;
                                    showMain();
                                }
                            });
                        } catch (final Exception e) {
                            mainHandler.post(new Runnable() {
                                @Override public void run() {
                                    save.setEnabled(true);
                                    msg.setText("تعذر التحقق: " + friendly(e));
                                }
                            });
                        }
                    }
                });
            }
        });
        col.addView(save);

        setRoot(col);
    }

    private void showMain() {
        LinearLayout col = newColumn();
        col.addView(makeText("تسجيلاتي", 26, true));

        LinearLayout tools = makeRow();
        refreshButton = makeHalfButton("تحديث");
        Button settings = makeHalfButton("الإعدادات");
        tools.addView(refreshButton);
        tools.addView(settings);
        col.addView(tools);

        refreshButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { loadMeetings(false); }
        });
        settings.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(MainActivity.this, SettingsActivity.class));
            }
        });

        statusView = makeText("", 18, false);
        statusView.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        col.addView(statusView);

        listContainer = new LinearLayout(this);
        listContainer.setOrientation(LinearLayout.VERTICAL);
        listContainer.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        col.addView(listContainer);

        moreButton = makeButton("تحميل المزيد");
        moreButton.setVisibility(View.GONE);
        moreButton.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { loadMeetings(true); }
        });
        col.addView(moreButton);

        setRoot(col);
        loadMeetings(false);
    }

    private void loadMeetings(final boolean append) {
        final String key = apiKey();
        if (key.isEmpty()) {
            showSetup();
            return;
        }
        if (loading) return;
        loading = true;
        if (refreshButton != null) refreshButton.setEnabled(false);
        if (!append) {
            listContainer.removeAllViews();
            nextCursor = null;
            setStatus("جارٍ تحميل التسجيلات...");
        } else {
            setStatus("جارٍ تحميل المزيد...");
        }
        final String cursorParam = append ? nextCursor : null;
        executor.execute(new Runnable() {
            @Override public void run() {
                try {
                    String path = "/meetings";
                    if (cursorParam != null && !cursorParam.isEmpty()) {
                        try {
                            path = "/meetings?cursor=" + URLEncoder.encode(cursorParam, "UTF-8");
                        } catch (UnsupportedEncodingException ignored) { }
                    }
                    JSONObject res = FathomApi.get(path, key);
                    final JSONArray items = res.optJSONArray("items");
                    final String nc;
                    if (res.has("next_cursor") && !res.isNull("next_cursor")) {
                        nc = res.optString("next_cursor", "");
                    } else {
                        nc = null;
                    }
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            loading = false;
                            if (refreshButton != null) refreshButton.setEnabled(true);
                            if (items != null) {
                                for (int i = 0; i < items.length(); i++) {
                                    JSONObject m = items.optJSONObject(i);
                                    if (m != null) addMeetingCard(m);
                                }
                            }
                            if (!append && listContainer.getChildCount() == 0) {
                                listContainer.addView(makeText("لا توجد تسجيلات بعد", 19, false));
                                setStatus("لا توجد تسجيلات");
                            } else {
                                setStatus("عدد التسجيلات: " + listContainer.getChildCount());
                            }
                            nextCursor = nc;
                            if (moreButton != null) {
                                moreButton.setVisibility((nextCursor != null && !nextCursor.isEmpty()) ? View.VISIBLE : View.GONE);
                            }
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            loading = false;
                            if (refreshButton != null) refreshButton.setEnabled(true);
                            setStatus("تعذر تحميل التسجيلات: " + friendly(e));
                        }
                    });
                }
            }
        });
    }

    private String titleOf(JSONObject m) {
        String t = m.optString("title", "");
        if (TextUtils.isEmpty(t)) t = m.optString("meeting_title", "");
        if (TextUtils.isEmpty(t)) t = "تسجيل بدون عنوان";
        return t;
    }

    private String shareLinkOf(JSONObject m) {
        String s = m.optString("share_url", "");
        if (TextUtils.isEmpty(s)) s = m.optString("url", "");
        return s;
    }

    private String formatDate(String s) {
        if (s == null || s.isEmpty()) return "";
        try {
            SimpleDateFormat in = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US);
            in.setTimeZone(TimeZone.getTimeZone("UTC"));
            Date d = in.parse(s.length() > 19 ? s.substring(0, 19) : s);
            if (d == null) return s;
            SimpleDateFormat out = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US);
            out.setTimeZone(TimeZone.getDefault());
            return "التاريخ: " + out.format(d);
        } catch (Exception e) {
            return s;
        }
    }

    private void addMeetingCard(final JSONObject m) {
        final long rid = m.optLong("recording_id", 0);
        final String title = titleOf(m);
        final String date = formatDate(m.optString("created_at", ""));

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        card.setPadding(dp(12), dp(12), dp(12), dp(12));
        card.setBackgroundColor(Color.parseColor("#F2F4F7"));
        LinearLayout.LayoutParams cardLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardLp.setMargins(0, dp(6), 0, dp(12));
        card.setLayoutParams(cardLp);

        card.addView(makeText(title, 21, true));
        TextView dateView = makeText(date, 17, false);
        dateView.setTextColor(Color.parseColor("#333333"));
        card.addView(dateView);

        final TextView cardStatus = makeText("", 17, false);
        cardStatus.setTextColor(Color.parseColor("#0D47A1"));
        cardStatus.setAccessibilityLiveRegion(View.ACCESSIBILITY_LIVE_REGION_POLITE);
        card.addView(cardStatus);

        LinearLayout row1 = makeRow();
        Button watch = makeHalfButton("مشاهدة");
        Button download = makeHalfButton("تنزيل");
        row1.addView(watch);
        row1.addView(download);
        card.addView(row1);

        LinearLayout row2 = makeRow();
        Button share = makeHalfButton("مشاركة");
        Button summary = makeHalfButton("الملخص");
        row2.addView(share);
        row2.addView(summary);
        card.addView(row2);

        Button transcript = makeButton("التفريغ الكامل");
        card.addView(transcript);

        watch.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String link = shareLinkOf(m);
                if (link.isEmpty()) cardStatus.setText("لا يوجد رابط لهذا التسجيل");
                else openUrl(link);
            }
        });
        download.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startDownload(m, cardStatus); }
        });
        share.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                String link = shareLinkOf(m);
                if (link.isEmpty()) {
                    cardStatus.setText("لا يوجد رابط للمشاركة");
                } else {
                    Intent send = new Intent(Intent.ACTION_SEND);
                    send.setType("text/plain");
                    send.putExtra(Intent.EXTRA_TEXT, link);
                    startActivity(Intent.createChooser(send, "مشاركة رابط التسجيل"));
                }
            }
        });
        summary.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openSummary(m, title, cardStatus); }
        });
        transcript.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openTranscript(m, title, cardStatus); }
        });

        listContainer.addView(card);
    }

    private void openSummary(final JSONObject m, final String title, final TextView cardStatus) {
        final long rid = m.optLong("recording_id", 0);
        if (rid == 0) return;
        final String key = apiKey();
        cardStatus.setText("جارٍ جلب الملخص...");
        executor.execute(new Runnable() {
            @Override public void run() {
                try {
                    JSONObject res = FathomApi.get("/recordings/" + rid + "/summary", key);
                    String md = "";
                    JSONObject s = res.optJSONObject("summary");
                    if (s != null) md = s.optString("markdown_formatted", "");
                    if (TextUtils.isEmpty(md)) md = res.optString("markdown_formatted", "");
                    if (TextUtils.isEmpty(md)) md = "لا يوجد ملخص لهذا التسجيل";
                    final String text = md;
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            cardStatus.setText("");
                            openViewer("الملخص: " + title, text);
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            cardStatus.setText("تعذر جلب الملخص: " + friendly(e));
                        }
                    });
                }
            }
        });
    }

    private void openTranscript(final JSONObject m, final String title, final TextView cardStatus) {
        final long rid = m.optLong("recording_id", 0);
        if (rid == 0) return;
        final String key = apiKey();
        cardStatus.setText("جارٍ جلب التفريغ...");
        executor.execute(new Runnable() {
            @Override public void run() {
                try {
                    JSONObject res = FathomApi.get("/recordings/" + rid + "/transcript", key);
                    JSONArray arr = res.optJSONArray("transcript");
                    StringBuilder sb = new StringBuilder();
                    if (arr != null) {
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject seg = arr.optJSONObject(i);
                            if (seg == null) continue;
                            String ts = seg.optString("timestamp", "");
                            String who = "";
                            JSONObject sp = seg.optJSONObject("speaker");
                            if (sp != null) who = sp.optString("display_name", "");
                            String tx = seg.optString("text", "");
                            if (!ts.isEmpty()) sb.append("[").append(ts).append("] ");
                            if (!who.isEmpty()) sb.append(who).append(": ");
                            sb.append(tx).append("\n");
                        }
                    }
                    final String text = sb.length() == 0 ? "لا يوجد تفريغ لهذا التسجيل" : sb.toString();
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            cardStatus.setText("");
                            openViewer("التفريغ الكامل: " + title, text);
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            cardStatus.setText("تعذر جلب التفريغ: " + friendly(e));
                        }
                    });
                }
            }
        });
    }

    private String sizeLabel(JSONObject file) {
        if (file == null) return "";
        long b = file.optLong("file_size_bytes", 0);
        if (b <= 0) return "";
        double mb = b / (1024.0 * 1024.0);
        if (mb >= 1024) return String.format(Locale.US, "%.1f GB", mb / 1024.0);
        return String.format(Locale.US, "%.0f MB", mb);
    }

    private void startDownload(final JSONObject m, final TextView cardStatus) {
        final long rid = m.optLong("recording_id", 0);
        final String key = apiKey();
        if (rid == 0) return;
        cardStatus.setText("جارٍ طلب التنزيل من Fathom...");
        executor.execute(new Runnable() {
            @Override public void run() {
                try {
                    JSONObject res = FathomApi.post("/recordings/" + rid + "/download", key, "{}");
                    String dlId = res.optString("download_id", "");
                    String status = res.optString("status", "processing");
                    int tries = 0;
                    while ("processing".equals(status) && !dlId.isEmpty() && tries < 300) {
                        final int secs = (tries + 1) * 3;
                        mainHandler.post(new Runnable() {
                            @Override public void run() {
                                cardStatus.setText("جارٍ تجهيز التنزيل... " + secs + " ثانية");
                            }
                        });
                        try {
                            Thread.sleep(3000);
                        } catch (InterruptedException ie) {
                            break;
                        }
                        res = FathomApi.get("/recordings/" + rid + "/downloads/" + dlId, key);
                        status = res.optString("status", "processing");
                        tries++;
                    }
                    final JSONObject finalRes = res;
                    final String finalStatus = status;
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            if ("completed".equals(finalStatus)) {
                                chooseFileAndDownload(rid, finalRes, cardStatus);
                            } else if ("failed".equals(finalStatus)) {
                                String reason = finalRes.optString("failure_reason", "");
                                cardStatus.setText("فشل تجهيز التنزيل" + (reason.isEmpty() ? "" : ": " + reason));
                            } else if ("expired".equals(finalStatus)) {
                                cardStatus.setText("انتهت صلاحية رابط التنزيل، أعد المحاولة");
                            } else {
                                cardStatus.setText("ما زال Fathom يجهز التنزيل، اضغط تنزيل مرة أخرى بعد قليل");
                            }
                        }
                    });
                } catch (final Exception e) {
                    mainHandler.post(new Runnable() {
                        @Override public void run() {
                            cardStatus.setText("تعذر التنزيل: " + friendly(e));
                        }
                    });
                }
            }
        });
    }

    private void chooseFileAndDownload(final long rid, JSONObject res, final TextView cardStatus) {
        final JSONObject audio = res.optJSONObject("audio");
        final JSONObject video = res.optJSONObject("video");
        final boolean hasAudio = audio != null && !TextUtils.isEmpty(audio.optString("url", ""));
        final boolean hasVideo = video != null && !TextUtils.isEmpty(video.optString("url", ""));
        if (!hasAudio && !hasVideo) {
            cardStatus.setText("لم يعُد Fathom رابط تنزيل");
            return;
        }
        if (hasAudio && hasVideo) {
            String aSize = sizeLabel(audio);
            String vSize = sizeLabel(video);
            final String[] labels = new String[]{
                    "صوت فقط" + (aSize.isEmpty() ? "" : " (" + aSize + ")"),
                    "فيديو" + (vSize.isEmpty() ? "" : " (" + vSize + ")")
            };
            new AlertDialog.Builder(this)
                    .setTitle("اختر نوع التنزيل")
                    .setItems(labels, new DialogInterface.OnClickListener() {
                        @Override public void onClick(DialogInterface dialog, int which) {
                            if (which == 0) enqueueDownload(rid, audio, true, cardStatus);
                            else enqueueDownload(rid, video, false, cardStatus);
                        }
                    })
                    .setNegativeButton("إلغاء", null)
                    .show();
        } else if (hasAudio) {
            enqueueDownload(rid, audio, true, cardStatus);
        } else {
            enqueueDownload(rid, video, false, cardStatus);
        }
    }

    private void enqueueDownload(long rid, JSONObject file, boolean isAudio, TextView cardStatus) {
        String url = file.optString("url", "");
        String ct = file.optString("content_type", "");
        String ext = ".mp4";
        if (isAudio && !ct.contains("mp4")) ext = ".m4a";
        String fileName = "fathom_" + rid + (isAudio ? "_audio" : "_video") + ext;
        try {
            DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
            req.setTitle("Fathom " + (isAudio ? "صوت" : "فيديو") + " " + rid);
            req.setDescription("تسجيل من Fathom");
            req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName);
            DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
            if (dm == null) throw new IllegalStateException("no download manager");
            dm.enqueue(req);
            cardStatus.setText("بدأ التنزيل إلى مجلد التنزيلات: " + fileName);
            Toast.makeText(this, "بدأ التنزيل", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            cardStatus.setText("سأفتح رابط التنزيل في المتصفح");
            openUrl(url);
        }
    }
}
