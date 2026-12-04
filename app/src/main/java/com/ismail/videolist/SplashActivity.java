package com.ismail.videolist;
import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.widget.*;
public class SplashActivity extends Activity {
 int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+.5f);}
 @Override public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(0xFF07111F);getWindow().setNavigationBarColor(0xFF07111F);
  android.widget.FrameLayout root=new android.widget.FrameLayout(this);root.setBackgroundColor(0xFF07111F);
  android.widget.LinearLayout center=new android.widget.LinearLayout(this);center.setOrientation(1);center.setGravity(Gravity.CENTER);
  android.widget.FrameLayout.LayoutParams cp=new android.widget.FrameLayout.LayoutParams(-1,-2,Gravity.CENTER);cp.leftMargin=dp(28);cp.rightMargin=dp(28);root.addView(center,cp);
  android.widget.ImageView logo=new android.widget.ImageView(this);logo.setImageResource(R.drawable.ic_launcher);android.widget.LinearLayout.LayoutParams lp=new android.widget.LinearLayout.LayoutParams(dp(116),dp(116));lp.gravity=Gravity.CENTER;center.addView(logo,lp);
  TextView name=new TextView(this);name.setText("VIDEO KURDISH");name.setTextColor(Color.WHITE);name.setTextSize(25);name.setTypeface(null,1);name.setGravity(Gravity.CENTER);android.widget.LinearLayout.LayoutParams np=new android.widget.LinearLayout.LayoutParams(-1,-2);np.topMargin=dp(22);center.addView(name,np);
  TextView sub=new TextView(this);sub.setText("YOUR WORLD OF ENTERTAINMENT");sub.setTextColor(0xFF67E8F9);sub.setTextSize(10);sub.setLetterSpacing(.18f);sub.setGravity(Gravity.CENTER);android.widget.LinearLayout.LayoutParams sp=new android.widget.LinearLayout.LayoutParams(-1,-2);sp.topMargin=dp(8);center.addView(sub,sp);
  TextView kurd=new TextView(this);kurd.setText("فیلم • ڤیدیۆ • پەخشی ڕاستەوخۆ");kurd.setTextColor(0xFFB8C6DC);kurd.setTextSize(13);kurd.setGravity(Gravity.CENTER);android.widget.LinearLayout.LayoutParams kp=new android.widget.LinearLayout.LayoutParams(-1,-2);kp.topMargin=dp(15);center.addView(kurd,kp);
  ProgressBar progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setIndeterminate(true);android.widget.LinearLayout.LayoutParams pp=new android.widget.LinearLayout.LayoutParams(dp(116),dp(3));pp.gravity=Gravity.CENTER;pp.topMargin=dp(34);center.addView(progress,pp);
  TextView foot=new TextView(this);foot.setText("POWERED BY VIDEO KURDISH");foot.setTextColor(0xFF64748B);foot.setTextSize(9);foot.setGravity(Gravity.CENTER);android.widget.FrameLayout.LayoutParams fp=new android.widget.FrameLayout.LayoutParams(-1,-2,Gravity.BOTTOM);fp.bottomMargin=dp(28);root.addView(foot,fp);
  setContentView(root);new Handler(Looper.getMainLooper()).postDelayed(()->{startActivity(new Intent(this,MainActivity.class));finish();},1150);
 }
}