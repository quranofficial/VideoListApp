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
  getWindow().setStatusBarColor(Color.rgb(7,12,24));getWindow().setNavigationBarColor(Color.rgb(7,12,24));
  LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(Color.rgb(7,12,24));root.setPadding(dp(18),dp(10),dp(18),dp(10));
  LinearLayout header=new LinearLayout(this);header.setGravity(Gravity.CENTER_VERTICAL);
  TextView mark=label("V",23,Color.WHITE,true);mark.setGravity(17);mark.setBackground(shape(Color.rgb(99,102,241),16));header.addView(mark,lp(46,46));
  LinearLayout brand=new LinearLayout(this);brand.setOrientation(1);brand.setPadding(dp(11),0,0,0);brand.addView(label("VIDEO KURDISH",17,Color.WHITE,true));brand.addView(label("YOUR ONLINE CINEMA",9,MUTED,true));header.addView(brand,new LinearLayout.LayoutParams(0,-2,1));
  TextView live=label("●  LIVE TV",11,GREEN,true);live.setGravity(17);live.setPadding(dp(13),dp(10),dp(13),dp(10));live.setBackground(shape(Color.rgb(13,55,51),30));header.addView(live);live.setOnClickListener(v->startActivity(new Intent(this,LiveTvActivity.class)));root.addView(header,lp(-1,52));
  ScrollView topScroll=new ScrollView(this);topScroll.setFillViewport(false);LinearLayout content=new LinearLayout(this);content.setOrientation(1);
  LinearLayout hero=new LinearLayout(this);hero.setOrientation(1);hero.setPadding(dp(19),dp(18),dp(19),dp(17));GradientDrawable heroBg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xFF3730A3,0xFF172554,0xFF0F766E});heroBg.setCornerRadius(dp(22));hero.setBackground(heroBg);LinearLayout.LayoutParams hp=lp(-1,132);hp.topMargin=dp(17);content.addView(hero,hp);
  TextView eyebrow=label("KURDISH ENTERTAINMENT",9,0xFFC7D2FE,true);hero.addView(eyebrow);
  TextView welcome=label("سەردانی جیهانی ڤیدیۆ بکە",20,Color.WHITE,true);LinearLayout.LayoutParams wp=lp(-1,-2);wp.topMargin=dp(8);hero.addView(welcome,wp);
  TextView desc=label("فیلم و ڤیدیۆ و پەخشی ڕاستەوخۆ لە یەک شوێن",11,0xFFE0E7FF,false);LinearLayout.LayoutParams dp0=lp(-1,-2);dp0.topMargin=dp(5);hero.addView(desc,dp0);
  LinearLayout quick=new LinearLayout(this);quick.setGravity(Gravity.CENTER_VERTICAL);LinearLayout.LayoutParams qp=lp(-1,42);qp.topMargin=dp(12);content.addView(quick,qp);
  TextView library=label("▶  کتێبخانە",12,Color.WHITE,true);library.setGravity(17);library.setBackground(shape(CARD,13));quick.addView(library,new LinearLayout.LayoutParams(0,-1,1));
  TextView liveQuick=label("◉  پەخشی ڕاستەوخۆ",12,Color.WHITE,true);liveQuick.setGravity(17);liveQuick.setBackground(shape(Color.rgb(13,72,63),13));LinearLayout.LayoutParams lqp=new LinearLayout.LayoutParams(0,-1,1);lqp.setMargins(dp(8),0,0,0);quick.addView(liveQuick,lqp);liveQuick.setOnClickListener(v->startActivity(new Intent(this,LiveTvActivity.class)));
  LinearLayout searchBox=new LinearLayout(this);searchBox.setGravity(Gravity.CENTER_VERTICAL);searchBox.setPadding(dp(12),0,dp(12),0);searchBox.setBackground(shape(PANEL,14));TextView glass=label("⌕",23,MUTED,true);searchBox.addView(glass,lp(30,-2));
  search=new EditText(this);search.setSingleLine(true);search.setTextColor(Color.WHITE);search.setHintTextColor(MUTED);search.setHint("گەڕان بە ناوی ڤیدیۆ...");search.setTextSize(14);search.setBackgroundColor(Color.TRANSPARENT);search.setPadding(dp(5),0,0,0);searchBox.addView(search,new LinearLayout.LayoutParams(0,-1,1));LinearLayout.LayoutParams sbp=lp(-1,48);sbp.topMargin=dp(14);content.addView(searchBox,sbp);
  search.addTextChangedListener(new TextWatcher(){public void beforeTextChanged(CharSequence s,int st,int c,int a){}public void onTextChanged(CharSequence s,int st,int before,int c){filter(s.toString());}public void afterTextChanged(Editable e){}});
  LinearLayout tabs=new LinearLayout(this);tabs.setPadding(dp(4),dp(4),dp(4),dp(4));tabs.setBackground(shape(PANEL,14));String[][] opts={{"هەموو","all"},{"دڵخواز","fav"},{"بەردەوامکردن","history"}};
  for(int x=0;x<opts.length;x++){final String[] o=opts[x];TextView t=label(o[0],12,x==0?Color.WHITE:MUTED,true);t.setGravity(17);t.setBackground(shape(x==0?BLUE:Color.TRANSPARENT,11));LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(40),1);p.setMargins(dp(2),0,dp(2),0);tabs.addView(t,p);t.setOnClickListener(v->{filterMode=o[1];for(int i=0;i<tabs.getChildCount();i++){TextView z=(TextView)tabs.getChildAt(i);boolean on=z==t;z.setBackground(shape(on?BLUE:Color.TRANSPARENT,11));z.setTextColor(on?Color.WHITE:MUTED);}filter(search.getText().toString());});}
  LinearLayout.LayoutParams tp=lp(-1,48);tp.topMargin=dp(12);content.addView(tabs,tp);
  topScroll.addView(content);root.addView(topScroll,lp(-1,-2));
  LinearLayout section=new LinearLayout(this);section.setGravity(Gravity.CENTER_VERTICAL);TextView heading=label("تازەترین ڤیدیۆکان",17,Color.WHITE,true);section.addView(heading,new LinearLayout.LayoutParams(0,-2,1));count=label("0",11,GREEN,true);section.addView(count);LinearLayout.LayoutParams rp=lp(-1,38);rp.topMargin=dp(7);root.addView(section,rp);
  list=new ListView(this);list.setClipToPadding(false);list.setPadding(0,dp(3),0,dp(6));list.setDivider(null);list.setDividerHeight(dp(10));list.setSelector(android.R.color.transparent);adapter=new VideoAdapter();list.setAdapter(adapter);root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
  empty=label("هێشتا هیچ ڤیدیۆیەک زیاد نەکراوە",13,MUTED,false);empty.setGravity(17);root.addView(empty,lp(-1,36));
  Button add=new Button(this);add.setText("＋   زیادکردنی ڤیدیۆ");add.setAllCaps(false);add.setTextColor(Color.WHITE);add.setTextSize(14);add.setElevation(dp(4));add.setBackground(shape(BLUE,15));LinearLayout.LayoutParams ap=lp(-1,50);ap.topMargin=dp(7);root.addView(add,ap);add.setOnClickListener(v->showAddDialog());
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
  public View getView(int p,View cv,ViewGroup parent){Video v=shown.get(p);
   LinearLayout card=new LinearLayout(MainActivity.this);card.setGravity(Gravity.CENTER_VERTICAL);card.setPadding(dp(10),dp(10),dp(10),dp(10));card.setBackground(shape(CARD,17));
   FrameLayout thumb=new FrameLayout(MainActivity.this);thumb.setBackground(shape(Color.rgb(39,49,75),13));TextView play=label("▶",21,Color.WHITE,true);play.setGravity(17);thumb.addView(play,new FrameLayout.LayoutParams(-1,-1));card.addView(thumb,lp(112,78));
   LinearLayout info=new LinearLayout(MainActivity.this);info.setOrientation(1);info.setPadding(dp(12),dp(2),dp(4),dp(2));
   TextView name=label(v.name,14,Color.WHITE,true);name.setMaxLines(2);info.addView(name);
   TextView meta=label("VIDEO  •  ONLINE",9,0xFF6EE7B7,true);LinearLayout.LayoutParams mp=lp(-1,-2);mp.topMargin=dp(7);info.addView(meta,mp);
   long pos=prefs.getLong("pos_"+v.key,0);if(pos>0){TextView resume=label("▶  بەردەوامبە لە بینین",10,0xFFA5B4FC,false);LinearLayout.LayoutParams rp=lp(-1,-2);rp.topMargin=dp(5);info.addView(resume,rp);}
   card.addView(info,new LinearLayout.LayoutParams(0,-2,1));
   LinearLayout actions=new LinearLayout(MainActivity.this);actions.setOrientation(1);actions.setGravity(Gravity.CENTER);
   TextView fav=label(prefs.getBoolean("fav_"+v.key,false)?"★":"☆",21,0xFFFBBF24,true);fav.setGravity(17);actions.addView(fav,lp(32,35));fav.setOnClickListener(w->{prefs.edit().putBoolean("fav_"+v.key,!prefs.getBoolean("fav_"+v.key,false)).apply();filter(search.getText().toString());});
   TextView dl=label("↓",19,Color.WHITE,true);dl.setGravity(17);actions.addView(dl,lp(32,35));dl.setOnClickListener(w->download(v));card.addView(actions,lp(32,-2));
   card.setOnClickListener(w->play(v));card.setOnLongClickListener(w->{delete(v);return true;});if(v.thumb!=null&&!v.thumb.isEmpty())loadThumb(v.thumb,thumb,play);return card;
  }
 }
 void loadThumb(String url,FrameLayout box,TextView fallback){ex.execute(()->{try{HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();c.setConnectTimeout(5000);c.setReadTimeout(5000);Bitmap b=BitmapFactory.decodeStream(c.getInputStream());c.disconnect();if(b!=null)ui.post(()->{ImageView im=new ImageView(this);im.setImageBitmap(b);im.setScaleType(ImageView.ScaleType.CENTER_CROP);box.addView(im,0,new FrameLayout.LayoutParams(-1,-1));fallback.setVisibility(View.GONE);});}catch(Exception ignored){}});}
 @Override protected void onResume(){super.onResume();fetch();}
 @Override protected void onDestroy(){super.onDestroy();ex.shutdown();}
}