package com.ismail.videolist;
import android.app.*;import android.content.*;import android.content.pm.ActivityInfo;import android.graphics.Color;import android.graphics.drawable.GradientDrawable;import android.net.Uri;import android.os.*;import android.view.*;import android.widget.*;import androidx.appcompat.app.AppCompatActivity;import androidx.core.view.WindowCompat;import androidx.core.view.WindowInsetsCompat;import androidx.core.view.WindowInsetsControllerCompat;import androidx.media3.common.MediaItem;import androidx.media3.common.Player;import androidx.media3.common.util.UnstableApi;import androidx.media3.exoplayer.ExoPlayer;import androidx.media3.ui.PlayerView;import org.json.*;import java.net.*;import java.io.*;import java.util.*;import java.util.concurrent.*;
@UnstableApi public class PlayerActivity extends AppCompatActivity{
 static final String CHANNELS="https://raw.githubusercontent.com/quranofficial/tv-stream-manager/main/channels.json",RUNTIME="https://raw.githubusercontent.com/quranofficial/tv-stream-manager/main/runtime.json";
 ExoPlayer player;PlayerView pv;FrameLayout root,overlay;LinearLayout top,bottom;TextView title,subtitle,brightnessLabel,currentTime,totalTime;SeekBar timeline;boolean draggingTimeline=false;String key="",name="",channelId="",source="";boolean live=false,fullscreen=false,controlsVisible=true;float brightness=.65f;int channelIndex=-1;final Handler ui=new Handler(Looper.getMainLooper());final ExecutorService ex=Executors.newSingleThreadExecutor();final ArrayList<Channel> channels=new ArrayList<>();final Runnable hideControls=()->showControls(false);final Runnable progressTick=new Runnable(){public void run(){updateTimeline();if(!live&&player!=null)ui.postDelayed(this,500);}};
 static class Channel{String id,name,genre;int order;Channel(String i,String n,String g,int o){id=i;name=n;genre=g;order=o;}}
 int dp(float x){return(int)(x*getResources().getDisplayMetrics().density+.5f);}GradientDrawable bg(int c,int r){GradientDrawable d=new GradientDrawable();d.setColor(c);d.setCornerRadius(dp(r));return d;}
 TextView btn(String s){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(14);t.setTypeface(null,1);t.setGravity(Gravity.CENTER);t.setPadding(dp(11),dp(9),dp(11),dp(9));t.setBackground(bg(0xCC172033,12));t.setFocusable(true);t.setFocusableInTouchMode(false);return t;}
 @Override protected void onCreate(Bundle b){super.onCreate(b);source=getIntent().getStringExtra("url");live=getIntent().getBooleanExtra("live",false);key=getIntent().getStringExtra("video_key");name=getIntent().getStringExtra("name");if(name==null)name=live?"LIVE TV":"Video Kurdish";channelId=getIntent().getStringExtra("channel_id");if(source==null||source.trim().isEmpty()){finish();return;}if(isYouTubeUrl(source)){try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(source)));}catch(Exception ignored){}finish();return;}brightness=getPreferences(0).getFloat("brightness",.65f);buildPlayer();if(live)loadChannels();}
 void buildPlayer(){
  root=new FrameLayout(this);root.setBackgroundColor(Color.BLACK);
  pv=new PlayerView(this);pv.setBackgroundColor(Color.BLACK);pv.setUseController(false);pv.setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING);pv.setKeepScreenOn(true);
  root.addView(pv,new FrameLayout.LayoutParams(-1,-1));
  overlay=new FrameLayout(this);root.addView(overlay,new FrameLayout.LayoutParams(-1,-1));
  top=new LinearLayout(this);top.setGravity(Gravity.CENTER_VERTICAL);top.setPadding(dp(10),dp(8),dp(10),dp(8));top.setBackground(bg(0xB8000000,18));
  FrameLayout.LayoutParams tp=new FrameLayout.LayoutParams(-1,-2,Gravity.TOP);tp.setMargins(dp(10),dp(10),dp(10),0);overlay.addView(top,tp);
  TextView back=btn("‹");top.addView(back,new LinearLayout.LayoutParams(dp(42),dp(42)));back.setOnClickListener(v->finish());
  LinearLayout names=new LinearLayout(this);names.setOrientation(1);names.setPadding(dp(10),0,dp(8),0);
  title=new TextView(this);title.setText(name);title.setTextColor(-1);title.setTextSize(15);title.setTypeface(null,1);title.setMaxLines(1);
  subtitle=new TextView(this);subtitle.setText(live?"● LIVE":"VIDEO");subtitle.setTextColor(0xFF34D399);subtitle.setTextSize(10);
  names.addView(title);names.addView(subtitle);top.addView(names,new LinearLayout.LayoutParams(0,-2,1));
  if(live){TextView list=btn("☷");top.addView(list,new LinearLayout.LayoutParams(dp(42),dp(42)));list.setOnClickListener(v->showChannelList());}
  bottom=new LinearLayout(this);bottom.setOrientation(1);bottom.setPadding(dp(14),dp(12),dp(14),dp(12));bottom.setBackground(bg(0xD9000000,20));
  FrameLayout.LayoutParams bp=new FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);bp.setMargins(dp(10),0,dp(10),dp(12));overlay.addView(bottom,bp);
  if(!live){
   LinearLayout timeRow=new LinearLayout(this);timeRow.setGravity(Gravity.CENTER_VERTICAL);
   currentTime=new TextView(this);currentTime.setText("00:00");currentTime.setTextColor(-1);currentTime.setTextSize(11);
   totalTime=new TextView(this);totalTime.setText("--:--");totalTime.setTextColor(0xFFCBD5E1);totalTime.setTextSize(11);
   timeRow.addView(currentTime,new LinearLayout.LayoutParams(0,-2,1));timeRow.addView(totalTime);bottom.addView(timeRow);
   timeline=new SeekBar(this);timeline.setMax(1000);timeline.setPadding(0,dp(2),0,dp(2));
   bottom.addView(timeline,new LinearLayout.LayoutParams(-1,dp(34)));
   timeline.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){
    public void onProgressChanged(SeekBar b,int p,boolean from){if(from&&player!=null){long d=player.getDuration();if(d>0)currentTime.setText(formatTime(d*p/1000));}}
    public void onStartTrackingTouch(SeekBar b){draggingTimeline=true;ui.removeCallbacks(hideControls);}
    public void onStopTrackingTouch(SeekBar b){if(player!=null){long d=player.getDuration();if(d>0)player.seekTo(d*b.getProgress()/1000);}draggingTimeline=false;showControls(true);}
   });
  }
  LinearLayout controls=new LinearLayout(this);controls.setGravity(Gravity.CENTER);controls.setOrientation(LinearLayout.HORIZONTAL);
  if(live){TextView prev=btn("⏮");controls.addView(prev,new LinearLayout.LayoutParams(0,dp(48),1));prev.setOnClickListener(v->switchChannel(-1));}
  if(!live){TextView back10=btn("↶\n10");controls.addView(back10,new LinearLayout.LayoutParams(0,dp(52),1));back10.setOnClickListener(v->seekBy(-10000));}
  TextView volume=btn("🔊");controls.addView(volume,new LinearLayout.LayoutParams(0,dp(52),1));volume.setOnClickListener(v->showAudioSettings());
  TextView play=btn("▶");play.setTextSize(22);play.setBackground(bg(0xFF6D28D9,28));LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(0,dp(56),1.25f);pp.setMargins(dp(5),0,dp(5),0);controls.addView(play,pp);
  play.setOnClickListener(v->{if(player==null)return;if(player.isPlaying()){player.pause();play.setText("▶");}else{player.play();play.setText("Ⅱ");}showControls(true);});
  if(!live){TextView forward10=btn("10\n↷");controls.addView(forward10,new LinearLayout.LayoutParams(0,dp(52),1));forward10.setOnClickListener(v->seekBy(10000));}
  TextView speed=btn("1.0×");controls.addView(speed,new LinearLayout.LayoutParams(0,dp(52),1));speed.setOnClickListener(v->cycleSpeed(speed));
  TextView fs=btn("⛶");controls.addView(fs,new LinearLayout.LayoutParams(0,dp(52),1));fs.setOnClickListener(v->setFs(!fullscreen));
  if(live){TextView next=btn("⏭");controls.addView(next,new LinearLayout.LayoutParams(0,dp(48),1));next.setOnClickListener(v->switchChannel(1));}
  bottom.addView(controls);
  setContentView(root);
  root.setOnClickListener(v->showControls(!controlsVisible));pv.setOnClickListener(v->showControls(!controlsVisible));
  player=new ExoPlayer.Builder(this).build();pv.setPlayer(player);
  player.addListener(new Player.Listener(){
   @Override public void onIsPlayingChanged(boolean playing){play.setText(playing?"Ⅱ":"▶");}
   @Override public void onPlaybackStateChanged(int state){if(state==Player.STATE_ENDED&&!live&&key!=null&&!key.isEmpty())getSharedPreferences("vk_local",0).edit().remove("pos_"+key).apply();}
   @Override public void onPlayerError(androidx.media3.common.PlaybackException e){Toast.makeText(PlayerActivity.this,"کێشە لە پەخش: "+e.getMessage(),Toast.LENGTH_LONG).show();}
  });
  player.setMediaItem(MediaItem.fromUri(source));player.prepare();
  if(!live)ui.post(progressTick);
  if(!live&&key!=null&&!key.isEmpty()){long pos=getSharedPreferences("vk_local",0).getLong("pos_"+key,getIntent().getLongExtra("resume",0));if(pos>0)player.seekTo(pos);}
  player.play();showControls(true);
 }
 void cycleSpeed(TextView button){if(player==null)return;float[] rates={0.5f,0.75f,1f,1.25f,1.5f,2f};float current=player.getPlaybackParameters().speed;int next=0;for(int i=0;i<rates.length;i++)if(Math.abs(rates[i]-current)<0.02f){next=(i+1)%rates.length;break;}player.setPlaybackSpeed(rates[next]);button.setText(rates[next]+"×");showControls(true);}
 void showAudioSettings(){
  LinearLayout panel=new LinearLayout(this);panel.setOrientation(1);panel.setPadding(dp(18),dp(8),dp(18),dp(4));
  TextView vl=new TextView(this);vl.setText("دەنگ");vl.setTextColor(Color.WHITE);panel.addView(vl);
  SeekBar vol=new SeekBar(this);vol.setMax(100);android.media.AudioManager am=(android.media.AudioManager)getSystemService(AUDIO_SERVICE);int max=am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC),now=am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC);vol.setProgress(max==0?0:now*100/max);panel.addView(vol);
  vol.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean u){if(u)am.setStreamVolume(android.media.AudioManager.STREAM_MUSIC,Math.round(max*p/100f),0);}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
  TextView bl=new TextView(this);bl.setText("ڕووناکی شاشە");bl.setTextColor(Color.WHITE);panel.addView(bl);
  SeekBar bri=new SeekBar(this);bri.setMax(100);bri.setProgress(Math.round(brightness*100));panel.addView(bri);
  bri.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean u){if(u){brightness=Math.max(.08f,p/100f);WindowManager.LayoutParams a=getWindow().getAttributes();a.screenBrightness=brightness;getWindow().setAttributes(a);getPreferences(0).edit().putFloat("brightness",brightness).apply();}}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});
  new AlertDialog.Builder(this).setTitle("ڕێکخستنی پلەیەر").setView(panel).setPositiveButton("تەواو",null).show();showControls(true);
 }
 String formatTime(long ms){if(ms<0||ms==androidx.media3.common.C.TIME_UNSET)return "00:00";long sec=ms/1000;long h=sec/3600,m=(sec%3600)/60,r=sec%60;return h>0?String.format(Locale.US,"%d:%02d:%02d",h,m,r):String.format(Locale.US,"%02d:%02d",m,r);}
 void seekBy(long delta){if(player==null||live)return;long d=player.getDuration();if(d==androidx.media3.common.C.TIME_UNSET||d<=0)return;long p=Math.max(0,Math.min(d,player.getCurrentPosition()+delta));player.seekTo(p);updateTimeline();showControls(true);}
 void updateTimeline(){if(live||player==null||timeline==null||draggingTimeline)return;long d=player.getDuration(),p=player.getCurrentPosition();if(d<=0||d==androidx.media3.common.C.TIME_UNSET){currentTime.setText(formatTime(Math.max(0,p)));totalTime.setText("--:--");return;}timeline.setProgress((int)Math.min(1000,p*1000/d));currentTime.setText(formatTime(p));totalTime.setText(formatTime(d));}
 void showControls(boolean show){controlsVisible=show;overlay.setVisibility(show?View.VISIBLE:View.GONE);ui.removeCallbacks(hideControls);if(show)ui.postDelayed(hideControls,6500);}
 void setFs(boolean on){fullscreen=on;WindowInsetsControllerCompat c=WindowCompat.getInsetsController(getWindow(),getWindow().getDecorView());if(on){setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);c.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);c.hide(WindowInsetsCompat.Type.systemBars());}else{setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);c.show(WindowInsetsCompat.Type.systemBars());}showControls(true);}
 void changeBrightness(float delta){brightness=Math.max(.08f,Math.min(1f,brightness+delta));WindowManager.LayoutParams p=getWindow().getAttributes();p.screenBrightness=brightness;getWindow().setAttributes(p);getPreferences(0).edit().putFloat("brightness",brightness).apply();Toast.makeText(this,"ڕووناکی: "+Math.round(brightness*100)+"%",Toast.LENGTH_SHORT).show();showControls(true);}
 void loadChannels(){ex.execute(()->{try{HttpURLConnection c=(HttpURLConnection)new URL(CHANNELS).openConnection();c.setConnectTimeout(10000);c.setReadTimeout(15000);InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] buf=new byte[8192];int count;while((count=in.read(buf))>0)out.write(buf,0,count);String s=out.toString("UTF-8");in.close();c.disconnect();JSONArray a=new JSONObject(s).optJSONArray("data");ArrayList<Channel> tmp=new ArrayList<>();if(a!=null)for(int i=0;i<a.length();i++){JSONObject o=a.optJSONObject(i);if(o!=null)tmp.add(new Channel(o.optString("id"),o.optString("name"),o.optString("genre"),o.optInt("order",9999)));}tmp.sort(Comparator.comparingInt(x->x.order));ui.post(()->{channels.clear();channels.addAll(tmp);for(int i=0;i<channels.size();i++)if(channels.get(i).id.equals(channelId)){channelIndex=i;break;}});}catch(Exception ignored){}});}
 String httpGet(String u)throws Exception{HttpURLConnection c=(HttpURLConnection)new URL(u).openConnection();try{c.setConnectTimeout(12000);c.setReadTimeout(18000);int code=c.getResponseCode();InputStream in=code<400?c.getInputStream():c.getErrorStream();ByteArrayOutputStream b=new ByteArrayOutputStream();if(in!=null){byte[] z=new byte[8192];int n;while((n=in.read(z))>0)b.write(z,0,n);}if(code>=400)throw new Exception("HTTP "+code);return b.toString("UTF-8");}finally{c.disconnect();}}
 void switchChannel(int step){if(!live||channels.isEmpty())return;if(channelIndex<0)channelIndex=0;int next=(channelIndex+step+channels.size())%channels.size();openChannel(channels.get(next),next);}
 void openChannel(Channel ch,int idx){Toast.makeText(this,"پەیوەندی بە "+ch.name+" ...",Toast.LENGTH_SHORT).show();ex.execute(()->{try{JSONObject rt=new JSONObject(httpGet(RUNTIME));String base=rt.optString("base_url","").replaceAll("/+$",""),access=rt.optString("access_key","");JSONObject data=new JSONObject(httpGet(base+"/source/"+Uri.encode(ch.id)+"?key="+Uri.encode(access)));String relay=data.optString("relay_url","");if(relay.isEmpty())throw new Exception("Relay URL missing");ui.post(()->{channelIndex=idx;channelId=ch.id;name=ch.name;title.setText(name);subtitle.setText("● LIVE • "+(idx+1)+"/"+channels.size());player.setMediaItem(MediaItem.fromUri(relay));player.prepare();player.play();showControls(true);});}catch(Exception e){ui.post(()->Toast.makeText(this,"ئەم کەناڵە ئێستا بەردەست نییە",Toast.LENGTH_LONG).show());}});}
 void showChannelList(){if(channels.isEmpty()){Toast.makeText(this,"لیستی کەناڵەکان هێشتا بارنەکراوە",Toast.LENGTH_SHORT).show();return;}String[] labels=new String[channels.size()];for(int i=0;i<channels.size();i++)labels[i]=((i==channelIndex)?"▶ ":"")+channels.get(i).name+"  •  "+channels.get(i).genre;new AlertDialog.Builder(this).setTitle("هەموو کەناڵەکانی Live TV").setItems(labels,(d,w)->openChannel(channels.get(w),w)).setNegativeButton("داخستن",null).show();}
 boolean isYouTubeUrl(String u){try{String h=Uri.parse(u).getHost();if(h==null)return false;h=h.toLowerCase(Locale.ROOT);return h.equals("youtube.com")||h.endsWith(".youtube.com")||h.equals("youtu.be")||h.endsWith(".youtu.be");}catch(Exception e){return false;}}
 @Override public boolean dispatchKeyEvent(KeyEvent e){if(e.getAction()==KeyEvent.ACTION_DOWN){int k=e.getKeyCode();if(k==KeyEvent.KEYCODE_CHANNEL_UP||k==KeyEvent.KEYCODE_DPAD_UP||k==KeyEvent.KEYCODE_MEDIA_PREVIOUS){if(live){switchChannel(-1);return true;}}if(k==KeyEvent.KEYCODE_CHANNEL_DOWN||k==KeyEvent.KEYCODE_DPAD_DOWN||k==KeyEvent.KEYCODE_MEDIA_NEXT){if(live){switchChannel(1);return true;}}if(k==KeyEvent.KEYCODE_MENU){if(live)showChannelList();else showControls(true);return true;}if(!live&&(k==KeyEvent.KEYCODE_DPAD_LEFT||k==KeyEvent.KEYCODE_MEDIA_REWIND)){seekBy(-10000);return true;}if(!live&&(k==KeyEvent.KEYCODE_DPAD_RIGHT||k==KeyEvent.KEYCODE_MEDIA_FAST_FORWARD)){seekBy(10000);return true;}if(k==KeyEvent.KEYCODE_DPAD_CENTER||k==KeyEvent.KEYCODE_ENTER){showControls(true);if(player!=null){if(player.isPlaying())player.pause();else player.play();}return true;}if(k==KeyEvent.KEYCODE_BACK&&fullscreen){setFs(false);return true;}}return super.dispatchKeyEvent(e);}
 @Override protected void onPause(){super.onPause();savePosition();if(player!=null)player.pause();}
 void savePosition(){if(!live&&player!=null&&key!=null&&!key.isEmpty()){long p=player.getCurrentPosition();if(p>0)getSharedPreferences("vk_local",0).edit().putLong("pos_"+key,p).apply();}}
 @Override protected void onStop(){super.onStop();if(player!=null)player.pause();}
 @Override protected void onDestroy(){savePosition();super.onDestroy();ui.removeCallbacks(hideControls);ui.removeCallbacks(progressTick);ex.shutdown();if(player!=null){player.release();player=null;}}
}