package com.ismail.videolist;

import android.app.AlertDialog;
import android.content.Intent;
import android.app.DownloadManager;
import android.net.Uri;
import android.os.Environment;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
    static final String DB = "YOUR_DB_URL/videos.json";
    static final int BG = Color.rgb(15, 23, 42), PANEL = Color.rgb(30, 41, 59);
    static final int CARD = Color.rgb(17, 24, 39), BLUE = Color.rgb(37, 99, 235);
    static final int MUTED = Color.rgb(148, 163, 184), GREEN = Color.rgb(52, 211, 153);
    final ArrayList<Video> all = new ArrayList<>(), shown = new ArrayList<>();
    final ExecutorService ex = Executors.newSingleThreadExecutor();
    final Handler ui = new Handler(Looper.getMainLooper());
    VideoAdapter adapter;
    ListView list;
    EditText search;
    TextView count, empty;
    boolean loading = false;

    static class Video {
        String key, name, url;
        long time;
        Video(String k, String n, String u, long t) { key=k; name=n; url=u; time=t; }
    }

    Runnable poll = new Runnable() {
        @Override public void run() {
            if (!isFinishing() && !loading) ex.execute(() -> fetch());
            ui.postDelayed(this, 15000);
        }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);
        buildUi();
        fetch();
    }

    int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }
    GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    TextView label(String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s); t.setTextSize(size); t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }
    LinearLayout.LayoutParams lp(int w, int h) { return new LinearLayout.LayoutParams(w < 0 ? w : dp(w), h < 0 ? h : dp(h)); }

    void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(dp(18), dp(18), dp(18), dp(10));

        LinearLayout header = new LinearLayout(this);
        header.setGravity(Gravity.CENTER_VERTICAL);
        header.setOrientation(LinearLayout.HORIZONTAL);
        TextView logo = label("▶", 23, Color.WHITE, true);
        logo.setGravity(Gravity.CENTER);
        logo.setBackground(shape(BLUE, 16));
        header.addView(logo, lp(52, 52));
        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        titleBox.setPadding(dp(12), 0, 0, 0);
        titleBox.addView(label("Video Kurdish", 23, Color.WHITE, true));
        titleBox.addView(label("ONLINE VIDEO LIBRARY", 10, MUTED, true));
        header.addView(titleBox, new LinearLayout.LayoutParams(0, -2, 1));
        TextView online = label("● ONLINE", 12, GREEN, true);
        online.setPadding(dp(12), dp(8), dp(12), dp(8));
        online.setBackground(shape(Color.rgb(6, 55, 50), 30));
        header.addView(online);
        root.addView(header, lp(-1, 60));

        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(14), dp(16), dp(14), dp(14));
        panel.setBackground(shape(PANEL, 22));
        LinearLayout.LayoutParams panelLp = lp(-1, -1);
        panelLp.topMargin = dp(18);
        root.addView(panel, panelLp);

        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        TextView heading = label("لیستی ڤیدیۆکان", 20, Color.WHITE, true);
        row.addView(heading, new LinearLayout.LayoutParams(0, -2, 1));
        count = label("0 Videos", 13, Color.WHITE, true);
        count.setPadding(dp(12), dp(7), dp(12), dp(7));
        count.setBackground(shape(Color.rgb(51, 65, 85), 24));
        row.addView(count);
        panel.addView(row, lp(-1, 42));

        search = new EditText(this);
        search.setSingleLine(true);
        search.setTextColor(Color.WHITE);
        search.setHintTextColor(MUTED);
        search.setHint("⌕  گەڕان بە ناوی ڤیدیۆ...");
        search.setTextSize(15);
        search.setPadding(dp(15), 0, dp(15), 0);
        search.setBackground(shape(CARD, 14));
        LinearLayout.LayoutParams searchLp = lp(-1, 50);
        searchLp.topMargin = dp(12);
        panel.addView(search, searchLp);
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s,int st,int c,int a) {}
            public void onTextChanged(CharSequence s,int st,int before,int count) { filter(s.toString()); }
            public void afterTextChanged(Editable e) {}
        });

        list = new ListView(this);
        list.setDivider(null);
        list.setDividerHeight(dp(10));
        list.setSelector(android.R.color.transparent);
        adapter = new VideoAdapter();
        list.setAdapter(adapter);
        LinearLayout.LayoutParams listLp = new LinearLayout.LayoutParams(-1, 0, 1);
        listLp.topMargin = dp(12);
        panel.addView(list, listLp);
        list.setOnItemClickListener((a,v,pos,id) -> {
            Video item = shown.get(pos);
            Intent in = new Intent(this, PlayerActivity.class);
            in.putExtra("url", item.url);
            in.putExtra("name", item.name);
            startActivity(in);
        });
        list.setOnItemLongClickListener((a,v,pos,id) -> {
            confirmDelete(shown.get(pos)); return true;
        });

        empty = label("هیچ ڤیدیۆیەک نەدۆزرایەوە", 15, MUTED, false);
        empty.setGravity(Gravity.CENTER);
        panel.addView(empty, lp(-1, 48));
        empty.setVisibility(View.GONE);

        Button add = new Button(this);
        add.setText("＋  زیادکردنی ڤیدیۆ");
        add.setTextSize(17);
        add.setTextColor(Color.WHITE);
        add.setAllCaps(false);
        add.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        add.setBackground(shape(BLUE, 17));
        LinearLayout.LayoutParams addLp = lp(-1, 58);
        addLp.topMargin = dp(12);
        panel.addView(add, addLp);
        add.setOnClickListener(v -> showAddDialog());
        setContentView(root);
    }

    void filter(String q) {
        shown.clear();
        String term = q.trim().toLowerCase(Locale.ROOT);
        for (Video v : all) if (v.name.toLowerCase(Locale.ROOT).contains(term)) shown.add(v);
        adapter.notifyDataSetChanged();
        empty.setVisibility(shown.isEmpty() ? View.VISIBLE : View.GONE);
    }

    void showAddDialog() {
        LinearLayout box = new LinearLayout(this);
        box.setPadding(dp(8), dp(8), dp(8), 0);
        box.setOrientation(LinearLayout.VERTICAL);
        EditText n = new EditText(this); n.setHint("ناوی ڤیدیۆ"); n.setSingleLine(true);
        EditText u = new EditText(this); u.setHint("لینکی ڕاستەوخۆ (MP4 / M3U8 / googlevideo)");
        u.setSingleLine(true); u.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        box.addView(n); box.addView(u);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("زیادکردنی ڤیدیۆ")
            .setView(box).setNegativeButton("پاشگەزبوونەوە", null)
            .setPositiveButton("زیادکردن", null).create();
        dialog.setOnShowListener(x -> dialog.getButton(-1).setOnClickListener(v -> {
            String name=n.getText().toString().trim(), url=u.getText().toString().trim();
            if (name.isEmpty() || url.isEmpty()) { toast("ناو و لینک پڕ بکەرەوە"); return; }
            if (!(url.startsWith("https://") || url.startsWith("http://"))) { toast("لینکەکە دروست نییە"); return; }
            if (isYouTubeUrl(url)) {
                new AlertDialog.Builder(this)
                    .setTitle("پێویستی بە لینکی MP4 هەیە")
                    .setMessage("ئەمە لینکی ڕاستەوخۆی YouTube ـە، نەک لینکی MP4. لە SaveFrom یان خزمەتگوزارییەکی مۆڵەتپێدراو لینکەکە بگۆڕە بۆ لینکی ڕاستەوخۆی MP4، پاشان ئەو لینکەی دروستبوو لێرە دابنێ. لینکی googlevideo کە mime=video%2Fmp4 ـی تێدایە دەتوانرێت وەک MP4 زیاد و دابگیرێت. تەنها بۆ ڤیدیۆی خۆت یان ئەوەی مۆڵەتی داگرتنت هەیە.")
                    .setNegativeButton("باشە", null)
                    .setPositiveButton("کردنەوەی SaveFrom", (d,w) -> {
                        try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://en1.savefrom.net/1-youtube-video-downloader-22wW/"))); }
                        catch (Exception e) { toast("نەتوانرا SaveFrom بکرێتەوە"); }
                    })
                    .show();
                return;
            }
            dialog.dismiss(); addItem(name,url);
        }));
        dialog.show();
    }

    boolean isYouTubeUrl(String url) {
        try {
            String host = Uri.parse(url).getHost();
            if (host == null) return false;
            host = host.toLowerCase(Locale.ROOT);
            return host.equals("youtube.com") || host.endsWith(".youtube.com")
                || host.equals("youtu.be") || host.endsWith(".youtu.be");
        } catch (Exception e) { return false; }
    }

    void addItem(String name, String url) {
        ex.execute(() -> {
            try {
                JSONObject o = new JSONObject();
                o.put("name", name); o.put("url", url); o.put("time", System.currentTimeMillis());
                http("POST", DB, o.toString());
                ui.post(() -> toast("ڤیدیۆکە بە سەرکەوتوویی زیادکرا"));
                fetch();
            } catch (Exception e) { toast("زیادکردن سەرکەوتوو نەبوو: " + e.getMessage()); }
        });
    }


    void downloadVideo(Video v) {
        if (isYouTubeUrl(v.url)) {
            new AlertDialog.Builder(this)
                .setTitle("YouTube Downloader")
                .setMessage("ئەم لینکە YouTube ـە. Video Kurdish ناتوانێت بە شێوەی ڕەسمی لینکی YouTube بگۆڕێت بۆ MP4 یان کوالێتییەکانی 360p / 720p / 1080p. ئەگەر ڤیدیۆکە هی خۆتە یان مۆڵەتی داگرتنت هەیە، لە YouTube Studio دایبگرە و پاشان وەک فایلێکی MP4 زیادیکە بۆ کتێبخانەی هاوبەش.")
                .setNegativeButton("داخستن", null)
                .setNeutralButton("کردنەوەی YouTube", (d,w) -> {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(v.url))); }
                    catch (Exception e) { toast("نەتوانرا YouTube بکرێتەوە"); }
                })
                .setPositiveButton("YouTube Studio", (d,w) -> {
                    try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://studio.youtube.com/"))); }
                    catch (Exception e) { toast("نەتوانرا YouTube Studio بکرێتەوە"); }
                })
                .show();
            return;
        }
        try {
            String clean = v.name.replaceAll("[/\\\\:*?\\\"<>|]", "_").trim();
            if (clean.isEmpty()) clean = "Video";
            String path = Uri.parse(v.url).getLastPathSegment();
            String ext = ".mp4";
            if (path != null && path.matches("(?i).*\\\\.(mp4|mkv|webm|mov|mp3|m4v|m3u8)$")) {
                ext = path.substring(path.lastIndexOf('.'));
            }
            if (!clean.toLowerCase(Locale.ROOT).endsWith(ext.toLowerCase(Locale.ROOT))) clean += ext;
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(v.url));
            request.setTitle(v.name);
            request.setDescription("Video Kurdish - Downloads");
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(true);
            request.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, clean);
            DownloadManager manager = (DownloadManager) getSystemService(DOWNLOAD_SERVICE);
            if (manager == null) throw new IllegalStateException("Download service unavailable");
            manager.enqueue(request);
            toast("داگرتن دەستی پێکرد؛ لە فۆڵدەری Downloads دەیدۆزیتەوە");
            if (v.url.toLowerCase(Locale.ROOT).contains(".m3u8")) {
                toast("ئاگاداری: لینکی HLS ـە؛ تەنها پلەیلیستەکە دادەبەزێت، نەک هەموو ڤیدیۆکە");
            }
        } catch (Exception e) {
            toast("داگرتن دەست پێ نەکرد: " + e.getMessage());
        }
    }

    void confirmDelete(Video v) {
        new AlertDialog.Builder(this)
            .setTitle("سڕینەوەی ڤیدیۆ")
            .setMessage("دڵنیایت لە سڕینەوەی «" + v.name + "»؟\nئەم کردارە لە لیستی هاوبەشیش دەیسڕێتەوە.")
            .setNegativeButton("نەخێر", (d,w) -> d.dismiss())
            .setPositiveButton("بەڵێ، بیسڕەوە", (d,w) -> deleteItem(v))
            .show();
    }

    void deleteItem(Video v) {
        ex.execute(() -> {
            try {
                http("DELETE", DB.substring(0, DB.length()-5) + "/" + v.key + ".json", null);
                ui.post(() -> toast("ڤیدیۆکە سڕایەوە"));
                fetch();
            } catch (Exception e) { toast("سڕینەوە سەرکەوتوو نەبوو: " + e.getMessage()); }
        });
    }

    void fetch() {
        if (loading) return;
        loading = true;
        try {
            String s = http("GET", DB, null).trim();
            ArrayList<Video> items = new ArrayList<>();
            if (!s.isEmpty() && !s.equals("null") && s.startsWith("{")) {
                JSONObject r = new JSONObject(s);
                Iterator<String> keys = r.keys();
                while (keys.hasNext()) {
                    String key = keys.next();
                    JSONObject o = r.optJSONObject(key);
                    if (o == null) continue;
                    String name=o.optString("name","").trim(), url=o.optString("url","").trim();
                    if (!name.isEmpty() && !url.isEmpty()) items.add(new Video(key,name,url,o.optLong("time")));
                }
            }
            Collections.sort(items, (x,y) -> Long.compare(y.time,x.time));
            ui.post(() -> {
                all.clear(); all.addAll(items); filter(search.getText().toString());
                count.setText(all.size() + (all.size()==1 ? " Video" : " Videos"));
            });
        } catch (Exception e) {
            ui.post(() -> { if (all.isEmpty()) empty.setVisibility(View.VISIBLE); });
        } finally { loading = false; }
    }

    static String http(String method, String urlStr, String body) throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(urlStr).openConnection();
        try {
            c.setRequestMethod(method); c.setConnectTimeout(12000); c.setReadTimeout(12000);
            if (body != null) {
                c.setDoOutput(true); c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
                try (OutputStream o=c.getOutputStream()) { o.write(body.getBytes("UTF-8")); }
            }
            int code=c.getResponseCode();
            InputStream in=code<400?c.getInputStream():c.getErrorStream();
            StringBuilder sb=new StringBuilder();
            if(in!=null) try(BufferedReader r=new BufferedReader(new InputStreamReader(in,"UTF-8"))) {
                String line; while((line=r.readLine())!=null) sb.append(line);
            }
            if(code>=400) throw new Exception("HTTP "+code+" "+sb);
            return sb.toString();
        } finally { c.disconnect(); }
    }

    void toast(String s) { ui.post(() -> Toast.makeText(this,s,Toast.LENGTH_LONG).show()); }

    class VideoAdapter extends BaseAdapter {
        public int getCount(){return shown.size();}
        public Object getItem(int p){return shown.get(p);}
        public long getItemId(int p){return p;}
        public View getView(int p, View cv, ViewGroup parent) {
            Video v=shown.get(p);
            LinearLayout card=new LinearLayout(MainActivity.this);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setPadding(dp(14),dp(12),dp(14),dp(12));
            card.setBackground(shape(CARD,18));
            LinearLayout text=new LinearLayout(MainActivity.this);
            text.setOrientation(LinearLayout.VERTICAL);
            TextView name=label(v.name,17,Color.WHITE,true);
            TextView subtitle=label("●  Online Video",12,MUTED,false);
            TextView hint=label("بۆ پەخشکردن کرتە بکە  •  بۆ سڕینەوە کلیکی درێژ",10,GREEN,false);
            text.addView(name); LinearLayout.LayoutParams s=lp(-1,-2); s.topMargin=dp(7); text.addView(subtitle,s);
            LinearLayout.LayoutParams h=lp(-1,-2); h.topMargin=dp(6); text.addView(hint,h);
            card.addView(text,new LinearLayout.LayoutParams(0,-2,1));
            TextView download=label("↓",22,Color.WHITE,true);
            download.setGravity(Gravity.CENTER);
            download.setContentDescription("Download " + v.name);
            download.setBackground(shape(Color.rgb(6,95,70),15));
            card.addView(download,lp(48,54));
            LinearLayout.LayoutParams playLp = lp(54,54);
            playLp.leftMargin = dp(8);
            TextView play=label("▶",22,Color.WHITE,true);
            play.setGravity(Gravity.CENTER); play.setBackground(shape(Color.rgb(51,65,85),15));
            card.addView(play,playLp);
            download.setOnClickListener(view -> downloadVideo(v));
            play.setOnClickListener(view -> {
                Intent in = new Intent(MainActivity.this, PlayerActivity.class);
                in.putExtra("url", v.url);
                in.putExtra("name", v.name);
                startActivity(in);
            });
            return card;
        }
    }

    @Override protected void onResume(){ super.onResume(); ui.removeCallbacks(poll); ui.post(poll); }
    @Override protected void onPause(){ super.onPause(); ui.removeCallbacks(poll); }
    @Override protected void onDestroy(){ super.onDestroy(); ui.removeCallbacks(poll); ex.shutdown(); }
}
