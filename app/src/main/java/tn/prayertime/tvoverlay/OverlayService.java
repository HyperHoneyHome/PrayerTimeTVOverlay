package tn.prayertime.tvoverlay;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.core.app.NotificationCompat;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class OverlayService extends Service {
    public static final String ACTION_REFRESH="tn.prayertime.tvoverlay.REFRESH";
    private WindowManager wm; private LinearLayout panel; private TextView heading,prayers,foot;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Runnable ticker=new Runnable(){@Override public void run(){render(); handler.postDelayed(this,30_000);}};
    @Override public void onCreate(){super.onCreate(); startForeground(41,notification()); wm=(WindowManager)getSystemService(WINDOW_SERVICE); createPanel(); handler.post(ticker);}
    private Notification notification(){String ch="prayer_overlay_status"; if(Build.VERSION.SDK_INT>=26){NotificationChannel c=new NotificationChannel(ch,"Prayer overlay",NotificationManager.IMPORTANCE_MIN); ((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(c);} return new NotificationCompat.Builder(this,ch).setSmallIcon(android.R.drawable.ic_lock_idle_alarm).setContentTitle("PrayerTime TV Overlay").setContentText("Prayer schedule overlay is running").setOngoing(true).build();}
    private void createPanel(){
        panel=new LinearLayout(this); panel.setOrientation(LinearLayout.VERTICAL); panel.setPadding(18,10,18,10); panel.setBackgroundColor(Color.argb(220,12,29,27));
        heading=new TextView(this); heading.setTextColor(Color.rgb(226,196,128)); heading.setTextSize(14); heading.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        prayers=new TextView(this); prayers.setTextColor(Color.WHITE); prayers.setTextSize(16); prayers.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));
        foot=new TextView(this); foot.setTextColor(Color.LTGRAY); foot.setTextSize(12);
        panel.addView(heading); panel.addView(prayers); panel.addView(foot);
        if(Build.VERSION.SDK_INT>=26 && android.provider.Settings.canDrawOverlays(this)) try {wm.addView(panel,layoutParams());}catch(Exception ignored){}
        render();
    }
    private WindowManager.LayoutParams layoutParams(){
        android.content.SharedPreferences p=getSharedPreferences("ui",0); int w=p.getInt("width",900), h=p.getInt("height",116), x=p.getInt("x",0), y=p.getInt("y",22);
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(w,h,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
        int position=p.getInt("position",0); lp.gravity=Gravity.TOP|(position==1?Gravity.LEFT:position==2?Gravity.RIGHT:Gravity.CENTER_HORIZONTAL); lp.x=x; lp.y=y; return lp;
    }
    private void render(){
        if(panel==null)return;
        PrayerData d=PrayerRepository.cached(this);
        float opacity=getSharedPreferences("ui",0).getInt("opacity",86)/100f;
        GradientDrawable bg=new GradientDrawable(); bg.setColor(Color.argb((int)(255*opacity),12,29,27)); bg.setCornerRadius(18); bg.setStroke(1,Color.argb(120,226,196,128)); panel.setBackground(bg);
        int textSize=getSharedPreferences("ui",0).getInt("textSize",16); prayers.setTextSize(textSize);
        if(d==null){heading.setText("۞  PrayerTime TV  •  No schedule cached"); prayers.setText("Connect to the internet and refresh in Settings."); foot.setText("Meteo.tn data unavailable"); return;}
        String lang=getSharedPreferences("ui",0).getString("language","en");
        boolean twelve=getSharedPreferences("ui",0).getBoolean("12hour",false); String clock=LocalTime.now().format(DateTimeFormatter.ofPattern(twelve?"hh:mm a":"HH:mm",Locale.getDefault()));
        heading.setText("۞  "+d.city+"   •   "+LocalDate.now().format(DateTimeFormatter.ofPattern("EEE, dd MMM",Locale.getDefault()))+"   •   "+clock);
        String[] en={"Fajr","Dhuhr","Asr","Maghrib","Isha"}, ar={"الفجر","الظهر","العصر","المغرب","العشاء"};
        StringBuilder b=new StringBuilder(); boolean fresh=d.isForToday(); String next=fresh?nextPrayer(d):"Unavailable";
        for(int i=0;i<en.length;i++){String k=en[i]; if(!d.times.containsKey(k) || !getSharedPreferences("ui",0).getBoolean("show_"+k,true))continue; if(b.length()>0)b.append("     "); if(fresh && next.startsWith(k))b.append("◆ "); String[] fr={"Fajr","Dhuhr","Asr","Maghrib","Isha"}; b.append("ar".equals(lang)?ar[i]:"fr".equals(lang)?fr[i]:k).append("  ").append(formatTime(d.times.get(k),twelve));}
        prayers.setText(b.toString());
        String countdown=fresh?countdown(d):"";
        foot.setText((fresh && getSharedPreferences("ui",0).getBoolean("countdown",true)?"Next: "+next+"  •  "+countdown+"     ":"")+(fresh?"Updated today":"STALE CACHE — refresh required; countdown disabled"));
    }
    private String formatTime(String value,boolean twelve){try{return LocalTime.parse(value).format(DateTimeFormatter.ofPattern(twelve?"hh:mm a":"HH:mm",Locale.getDefault()));}catch(Exception e){return value;}}
    private String nextPrayer(PrayerData d){LocalTime now=LocalTime.now(); for(String k:new String[]{"Fajr","Dhuhr","Asr","Maghrib","Isha"})try{if(LocalTime.parse(d.times.get(k)).isAfter(now))return k;}catch(Exception ignored){} return "Fajr (tomorrow)";}
    private String countdown(PrayerData d){LocalDateTime now=LocalDateTime.now(), target=null; for(String k:new String[]{"Fajr","Dhuhr","Asr","Maghrib","Isha"})try{LocalDateTime t=LocalDate.now().atTime(LocalTime.parse(d.times.get(k)));if(t.isAfter(now)){target=t;break;}}catch(Exception ignored){} if(target==null)try{target=LocalDate.now().plusDays(1).atTime(LocalTime.parse(d.times.get("Fajr")));}catch(Exception e){return "—";} long s=Duration.between(now,target).getSeconds(); return String.format(Locale.US,"%02dh %02dm",s/3600,(s%3600)/60);}
    @Override public int onStartCommand(Intent i,int f,int id){if(i!=null&&ACTION_REFRESH.equals(i.getAction()))render();return START_STICKY;}
    @Override public void onDestroy(){handler.removeCallbacks(ticker);if(panel!=null&&wm!=null)try{wm.removeView(panel);}catch(Exception ignored){}super.onDestroy();}
    @Override public android.os.IBinder onBind(Intent i){return null;}
}
