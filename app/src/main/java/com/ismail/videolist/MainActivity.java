package com.ismail.videolist;

import android.app.*;
import android.content.*;
import android.app.DownloadManager;
import android.net.Uri;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.text.*;
import android.view.*;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public class MainActivity extends AppCompatActivity {
 static final String DB="YOUR_DB_URL/videos.json";
 static final int BG=Color.rgb(8,11,20), PANEL=Color.rgb(19,25,39), CARD=Color.rgb(25,33,49), BLUE=Color.rgb(59,130,246), MUTED=Color.rgb(151,163,184), GREEN=Color.rgb(52,211,153);
 final ArrayList<Video> all=new ArrayList<>(), shown=new ArrayList<>();
 final ExecutorService ex=Executors.newSingleThreadExecutor(); final Handler ui=new Handler(Looper.getMainLooper());
 VideoAdapter adapter; ListView list; EditText search; TextView count,empty; String filterMode="all";
 android.content.SharedPreferences prefs;
 static class Video { String key,name,url,thumb; long time; Video(String k,String n,String u,String th,long t){key=k;name=n;url=u;thumb=th;time=t;} }
 @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("vk_local",0);getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);buildUi();fetch();}
 int dp(float n){return (int)(n*getResources().getDisplayMetrics().density+.5f);}
 GradientDrawable shape(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
 TextView label(String s,int z,int c,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextSize(z);t.setTextColor(c);if(bold)t.setTypeface(null,1);return t;}
 LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
 void buildUi(){
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setPadding(dp(16),dp(12),dp(16),dp(8));root.setBackgroundColor(BG);
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
  TextView logo=label("▶",24,Color.WHITE,true);logo.setGravity(17);logo.setBackground(shape(BLUE,16));header.addView(logo,lp(48,48));
  LinearLayout titles=new LinearLayout(this);titles.setOrientation(1);titles.setPadding(dp(11),0,0,0);titles.addView(label("VIDEO KURDISH",20,Color.WHITE,true));titles.addView(label("YOUR ENTERTAINMENT HUB",9,MUTED,true));header.addView(titles,new LinearLayout.LayoutParams(0,-2,1));
  TextView live=label("● LIVE TV",12,GREEN,true);live.setPadding(dp(13),dp(10),dp(13),dp(10));live.setBackground(shape(Color.rgb(9,55,48),30));header.addView(live);live.setOnClickListener(v->startActivity(new Intent(this,LiveTvActivity.class)));root.addView(header,lp(-1,54));
  TextView hero=label("دنیای ڤیدیۆ و تەلەڤیزیۆن",21,Color.WHITE,true);LinearLayout.LayoutParams hp=lp(-1,-2);hp.topMargin=dp(20);root.addView(hero,hp);
  TextView sub=label("کتێبخانەی ئۆنلاین • هاوبەش و بەردەوام",12,MUTED,false);root.addView(sub,lp(-1,24));
  LinearLayout tabs=new LinearLayout(this);tabs.setPadding(dp(4),dp(4),dp(4),dp(4));tabs.setBackground(shape(PANEL,14));String[][] opts={{"هەموو","all"},{"دڵخوازەکان","fav"},{"بینراوەکان","history"}};
  for(String[] o:opts){TextView b=label(o[0],12,Color.WHITE,true);b.setGravity(17);b.setPadding(dp(10),dp(10),dp(10),dp(10));b.setBackground(shape(CARD,11));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(40),1);p.setMargins(dp(3),0,dp(3),0);tabs.addView(b,p);b.setOnClickListener(v->{filterMode=o[1];filter(search.getText().toString());for(int i=0;i<tabs.getChildCount();i++)tabs.getChildAt(i).setBackground(shape(i==Arrays.asList(opts).indexOf(o)?BLUE:CARD,11));});}
  LinearLayout.LayoutParams tp=lp(-1,48);tp.topMargin=dp(14);root.addView(tabs,tp);
  search=new EditText(this);search.setSingleLine(true);search.setTextColor(Color.WHITE);search.setHintTextColor(MUTED);search.setHint("⌕  گەڕان بە ناو...");search.setTextSize(14);search.setPadding(dp(14),0,dp(14),0);search.setBackground(shape(PANEL,14));LinearLayout.LayoutParams sp=lp(-1,48);sp.topMargin=dp(12);root.addView(search,sp);
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int c){filter(s.toString());}public void afterTextChanged(Editable e){}});
  LinearLayout row=new LinearLayout(this);row.setGravity(Gravity.CENTER_VERTICAL);TextView heading=label("کتێبخانەی ڤیدیۆ",17,Color.WHITE,true);row.addView(heading,new LinearLayout.LayoutParams(0,-2,1));count=label("0",12,GREEN,true);row.addView(count);LinearLayout.LayoutParams rp=lp(-1,38);rp.topMargin=dp(8);root.addView(row,rp);
  list=new ListView(this);list.setDivider(null);list.setDividerHeight(dp(9));list.setSelector(android.R.color.transparent);adapter=new VideoAdapter();list.setAdapter(adapter);root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  empty=label("هیچ ڤیدیۆیەک نییە",14,MUTED,false);empty.setGravity(17);root.addView(empty,lp(-1,40));
  Button add=new Button(this);add.setText("＋  زیادکردنی ڤیدیۆ");add.setAllCaps(false);add.setTextColor(Color.WHITE);add.setTextSize(15);add.setBackground(shape(BLUE,16));LinearLayout.LayoutParams ap=lp(-1,52);ap.topMargin=dp(8);root.addView(add,ap);add.setOnClickListener(v->showAddDialog());
  setContentView(root);
 }
 void filter(String q){shown.clear();String term=q.toLowerCase(Locale.ROOT).trim();for(Video v:all){boolean ok=v.name.toLowerCase(Locale.ROOT).contains(term);if(filterMode.equals("fav"))ok &= prefs.getBoolean("fav_"+v.key,false);if(filterMode.equals("history"))ok &= prefs.getLong("pos_"+v.key,0)>0;if(ok)shown.add(v);}adapter.notifyDataSetChanged();empty.setVisibility(shown.isEmpty()?View.VISIBLE:View.GONE);count.setText(shown.size()+" / "+all.size());}
 void showAddDialog(){LinearLayout box=new LinearLayout(this);box.setPadding(dp(8),dp(8),dp(8),0);box.setOrientation(1);EditText n=new EditText(this);n.setHint("ناوی ڤیدیۆ");EditText u=new EditText(this);u.setHint("لینکی MP4 / M3U8 / googlevideo");EditText th=new EditText(this);th.setHint("لینکی وێنە (Thumbnail) - ئارەزوومەندانە");box.addView(n);box.addView(u);box.addView(th);AlertDialog d=new AlertDialog.Builder(this).setTitle("زیادکردنی ڤیدیۆ").setView(box).setNegativeButton("داخستن",null).setPositiveButton("زیادکردن",null).create();d.setOnShowListener(x->d.getButton(-1).setOnClickListener(v->{String name=n.getText().toString().trim(),url=u.getText().toString().trim(),thumb=th.getText().toString().trim();if(name.isEmpty()||url.isEmpty()){toast("ناو و لینک پڕ بکەرەوە");return;}if(!url.startsWith("http://")&&!url.startsWith("https://")){toast("لینکەکە دروست نییە");return;}if(isYouTube(url)){new AlertDialog.Builder(this).setMessage("تکایە لینکی ڕاستەوخۆی MP4 لە خزمەتگوزارییەکی مۆڵەتپێدراو وەربگرە و لێرە دایبنێ.").setPositiveButton("باشە",null).show();return;}d.dismiss();addItem(name,url,thumb);}));d.show();}
 boolean isYouTube(String u){try{String h=Uri.parse(u).getHost();return h!=null&&(h.equals("youtube.com")||h.endsWith(".youtube.com")||h.equals("youtu.be"));}catch(Exception e){return false;}}
 void addItem(String n,String u,String th){ex.execute(()->{try{JSONObject o=new JSONObject();o.put("name",n);o.put("url",u);o.put("thumbnail",th);o.put("time",System.currentTimeMillis());http("POST",DB,o.toString());ui.post(()->toast("بە سەرکەوتوویی زیادکرا"));fetch();}catch(Exception e){toast("هەڵە: "+e.getMessage());}});}
 void fetch(){ex.execute(()->{try{String s=http("GET",DB,null).trim();ArrayList<Video> items=new ArrayList<>();if(s.startsWith("{")){JSONObject r=new JSONObject(s);Iterator<String> it=r.keys();while(it.hasNext()){String k=it.next();JSONObject o=r.optJSONObject(k);if(o==null)continue;String n=o.optString("name","").trim(),u=o.optString("url","").trim();if(!n.isEmpty()&&!u.isEmpty())items.add(new Video(k,n,u,o.optString("thumbnail",""),o.optLong("time")));}}Collections.sort(items,(a,b)->Long.compare(b.time,a.time));ui.post(()->{all.clear();all.addAll(items);filter(search.getText().toString());});}catch(Exception e){ui.post(()->toast("پەیوەندی بە کتێبخانەکەوە سەرکەوتوو نەبوو"));}});}
 void play(Video v){long pos=prefs.getLong("pos_"+v.key,0);prefs.edit().putString("last_key",v.key).putString("last_name",v.name).putString("last_url",v.url).putLong("last_pos",pos).apply();Intent i=new Intent(this,PlayerActivity.class);i.putExtra("url",v.url);i.putExtra("name",v.name);i.putExtra("resume",pos);i.putExtra("video_key",v.key);startActivity(i);}
 void download(Video v){try{String name=v.name.replaceAll("[/\\\\:*?\"<>|]","_");DownloadManager.Request r=new DownloadManager.Request(Uri.parse(v.url));r.setTitle(v.name);r.setDescription("Video Kurdish");r.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);r.setAllowedOverMetered(true);r.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,name+".mp4");((DownloadManager)getSystemService(DOWNLOAD_SERVICE)).enqueue(r);toast("داگرتن دەستی پێکرد");}catch(Exception e){toast("نەتوانرا دابگیرێت");}}
 void delete(Video v){new AlertDialog.Builder(this).setTitle("سڕینەوە").setMessage("دڵنیایت لە سڕینەوەی "+v.name+" لە لیستی هاوبەش؟").setNegativeButton("نەخێر",null).setPositiveButton("بەڵێ",(d,w)->ex.execute(()->{try{http("DELETE",DB.substring(0,DB.length()-5)+"/"+v.key+".json",null);fetch();}catch(Exception e){toast("سڕینەوە سەرکەوتوو نەبوو");}})).show();}
 static String http(String method,String u,String body)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();try{c.setRequestMethod(method);c.setConnectTimeout(15000);c.setReadTimeout(20000);if(body!=null){c.setDoOutput(true);c.setRequestProperty("Content-Type","application/json");try(OutputStream o=c.getOutputStream()){o.write(body.getBytes("UTF-8"));}}int code=c.getResponseCode();InputStream in=code<400?c.getInputStream():c.getErrorStream();ByteArrayOutputStream b=new ByteArrayOutputStream();if(in!=null){byte[] buf=new byte[8192];int n;while((n=in.read(buf))>0)b.write(buf,0,n);}if(code>=400)throw new Exception("HTTP "+code);return b.toString("UTF-8");}finally{c.disconnect();}}
 void toast(String s){ui.post(()->Toast.makeText(this,s,Toast.LENGTH_LONG).show());}
 class VideoAdapter extends BaseAdapter{
  public int getCount(){return shown.size();}public Object getItem(int p){return shown.get(p);}public long getItemId(int p){return p;}
  public View getView(int p,View cv,ViewGroup parent){Video v=shown.get(p);LinearLayout card=new LinearLayout(MainActivity.this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(dp(10),dp(9),dp(10),dp(9));card.setBackground(shape(CARD,17));
   FrameLayout thumb=new FrameLayout(MainActivity.this);thumb.setBackground(shape(Color.rgb(38,52,76),13));TextView play=label("▶",23,Color.WHITE,true);play.setGravity(17);thumb.addView(play,new FrameLayout.LayoutParams(-1,-1));card.addView(thumb,lp(108,76));
   LinearLayout info=new LinearLayout(MainActivity.this);info.setOrientation(1);info.setPadding(dp(11),0,dp(5),0);TextView name=label(v.name,14,Color.WHITE,true);name.setMaxLines(2);info.addView(name);TextView meta=label("● ONLINE VIDEO",9,GREEN,true);LinearLayout.LayoutParams mp=lp(-1,-2);mp.topMargin=dp(6);info.addView(meta,mp);card.addView(info,new LinearLayout.LayoutParams(0,-2,1));
   TextView fav=label(prefs.getBoolean("fav_"+v.key,false)?"★":"☆",22,Color.YELLOW,true);fav.setGravity(17);card.addView(fav,lp(35,42));fav.setOnClickListener(w->{prefs.edit().putBoolean("fav_"+v.key,!prefs.getBoolean("fav_"+v.key,false)).apply();filter(search.getText().toString());});
   TextView dl=label("↓",20,Color.WHITE,true);dl.setGravity(17);card.addView(dl,lp(34,42));dl.setOnClickListener(w->download(v));
   card.setOnClickListener(w->play(v));card.setOnLongClickListener(w->{delete(v);return true;});
   if(v.thumb!=null&&!v.thumb.isEmpty())loadThumb(v.thumb,thumb,play);
   return card;
  }
 }
 void loadThumb(String url,FrameLayout box,TextView fallback){ex.execute(()->{try{HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(5000);c.setReadTimeout(5000);Bitmap b=BitmapFactory.decodeStream(c.getInputStream());c.disconnect();if(b!=null)ui.post(()->{ImageView im=new ImageView(this);im.setImageBitmap(b);im.setScaleType(ImageView.ScaleType.CENTER_CROP);box.addView(im,0,new FrameLayout.LayoutParams(-1,-1));fallback.setVisibility(View.GONE);});}catch(Exception ignored){}});}
 @Override protected void onResume(){super.onResume();fetch();}
 @Override protected void onDestroy(){super.onDestroy();ex.shutdown();}
}