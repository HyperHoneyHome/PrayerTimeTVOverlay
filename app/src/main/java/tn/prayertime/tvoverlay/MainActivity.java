package tn.prayertime.tvoverlay;

import android.app.Activity;
import android.content.*;
import android.graphics.Color;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import androidx.work.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private TextView status; private EditText city;
    private android.content.SharedPreferences prefs,ui;
    @Override public void onCreate(Bundle b){super.onCreate(b);prefs=getSharedPreferences("settings",0);ui=getSharedPreferences("ui",0);buildUi();BootReceiver.schedule(this);}
    private void buildUi(){
        ScrollView scroll=new ScrollView(this); LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setPadding(32,24,32,30);root.setBackgroundColor(Color.rgb(16,26,25));scroll.addView(root);setContentView(scroll);
        TextView title=txt("۞  PrayerTime TV Overlay",26,true);root.addView(title);root.addView(txt("Official daily prayer schedule • Meteo.tn",15,false));
        status=txt("Checking overlay permission…",14,false);root.addView(status);
        Button permission=btn("Grant overlay permission");permission.setOnClickListener(v->{if(!Settings.canDrawOverlays(this))startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName())));else status.setText("Overlay permission is already granted.");});root.addView(permission);
        city=new EditText(this);city.setSingleLine(true);city.setText(prefs.getString("city","Tunis"));city.setHint("City name exactly as shown on Meteo.tn");city.setTextColor(Color.WHITE);city.setHintTextColor(Color.LTGRAY);root.addView(label("City / Ville"));root.addView(city);
        Button refresh=btn("Refresh prayer schedule now");refresh.setOnClickListener(v->refresh());root.addView(refresh);
        Button start=btn("Start overlay");start.setOnClickListener(v->startOverlay());root.addView(start);
        Button stop=btn("Stop overlay");stop.setOnClickListener(v->stopService(new Intent(this,OverlayService.class)));root.addView(stop);
        Switch auto=sw("Start overlay after device boot",prefs.getBoolean("autostart",false),v->prefs.edit().putBoolean("autostart",v).apply());root.addView(auto);
        Switch visible=sw("Show overlay",true,v->{if(v)startOverlay();else stopService(new Intent(this,OverlayService.class));});root.addView(visible);
        root.addView(label("Language / Langue"));Spinner lang=spinner(new String[]{"English","العربية","Français"});lang.setSelection(prefs.getString("language","en").equals("ar")?1:prefs.getString("language","en").equals("fr")?2:0);lang.setOnItemSelectedListener(new SimpleSelect(p->prefs.edit().putString("language",p==1?"ar":p==2?"fr":"en").apply()));root.addView(lang);
        root.addView(label("Automatic refresh interval"));Spinner interval=spinner(new String[]{"Every 6 hours","Every 12 hours","Every 24 hours"});long hours=prefs.getLong("refresh_hours",24);interval.setSelection(hours==6?0:hours==12?1:2);interval.setOnItemSelectedListener(new SimpleSelect(p->{prefs.edit().putLong("refresh_hours",p==0?6:p==1?12:24).apply();BootReceiver.schedule(this);}));root.addView(interval);
        root.addView(label("Overlay position"));Spinner pos=spinner(new String[]{"Top center","Top left","Top right"});pos.setSelection(ui.getInt("position",0));pos.setOnItemSelectedListener(new SimpleSelect(p->{ui.edit().putInt("position",p).putInt("x",p==1?30:p==2?-30:0).apply();restartIfRunning();}));root.addView(pos);
        root.addView(label("Background opacity"));root.addView(seek(35,100,ui.getInt("opacity",86),v->ui.edit().putInt("opacity",v).apply()));
        root.addView(label("Overlay width"));root.addView(seek(500,1600,ui.getInt("width",900),v->ui.edit().putInt("width",v).apply()));
        root.addView(label("Overlay height"));root.addView(seek(80,260,ui.getInt("height",116),v->ui.edit().putInt("height",v).apply()));
        root.addView(label("Text size"));root.addView(seek(12,28,ui.getInt("textSize",16),v->ui.edit().putInt("textSize",v).apply()));
        root.addView(label("Time format"));Spinner fmt=spinner(new String[]{"24-hour","12-hour"});fmt.setSelection(ui.getBoolean("12hour",false)?1:0);fmt.setOnItemSelectedListener(new SimpleSelect(p->ui.edit().putBoolean("12hour",p==1).apply()));root.addView(fmt);
        root.addView(label("Prayer times to display"));for(String k:new String[]{"Fajr","Dhuhr","Asr","Maghrib","Isha"}){final String key=k;Switch s=sw(k,ui.getBoolean("show_"+key,true),v->{ui.edit().putBoolean("show_"+key,v).apply();restartIfRunning();});root.addView(s);}
        Switch countdown=sw("Show next-prayer countdown",ui.getBoolean("countdown",true),v->{ui.edit().putBoolean("countdown",v).apply();restartIfRunning();});root.addView(countdown);
        TextView note=txt("Data source: meteo.tn. Cached data is retained when offline. If the website changes its page structure, refresh reports an error instead of inventing times. Overlay permission and boot behaviour depend on TV firmware.",13,false);note.setPadding(0,20,0,16);root.addView(note);
        Button open=btn("Open official Meteo.tn page");open.setOnClickListener(v->startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse(PrayerRepository.URL))));root.addView(open);
        status.setText(Settings.canDrawOverlays(this)?"Overlay permission granted.":"Overlay permission required. Grant it to display above other apps.");
    }
    private void refresh(){String enteredCity=city.getText().toString().trim();final String requestedCity=enteredCity.isEmpty()?"Tunis":enteredCity;prefs.edit().putString("city",requestedCity).apply();status.setText("Connecting to Meteo.tn…");io.execute(()->{try{PrayerData d=PrayerRepository.fetch(requestedCity);PrayerRepository.save(this,d);runOnUiThread(()->{status.setText("Updated successfully for "+d.city+" • "+d.date);sendRefresh();});}catch(Exception e){runOnUiThread(()->{PrayerData old=PrayerRepository.cached(this);status.setText("Refresh failed: "+e.getMessage()+"\n"+(old==null?"No cached schedule.":"Showing cached schedule from "+old.date+"."));});}});}
    private void startOverlay(){if(!Settings.canDrawOverlays(this)){status.setText("Grant overlay permission first.");startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName())));return;}Intent i=new Intent(this,OverlayService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);status.setText("Overlay start requested.");}
    private void sendRefresh(){try{startService(new Intent(this,OverlayService.class).setAction(OverlayService.ACTION_REFRESH));}catch(Exception ignored){}}
    private void restartIfRunning(){stopService(new Intent(this,OverlayService.class));if(Settings.canDrawOverlays(this)){Intent i=new Intent(this,OverlayService.class);if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);}}
    private TextView txt(String s,int size,boolean bold){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(size);if(bold)t.setTypeface(null,1);t.setPadding(0,10,0,10);return t;}
    private TextView label(String s){TextView t=txt(s,16,true);t.setTextColor(Color.rgb(220,190,125));return t;}
    private Button btn(String s){Button b=new Button(this);b.setText(s);b.setFocusable(true);b.setTextSize(16);return b;}
    private Switch sw(String s,boolean checked,java.util.function.Consumer<Boolean> cb){Switch x=new Switch(this);x.setText(s);x.setTextColor(Color.WHITE);x.setTextSize(16);x.setChecked(checked);x.setPadding(0,10,0,10);x.setOnCheckedChangeListener((b,v)->cb.accept(v));return x;}
    private Spinner spinner(String[] items){Spinner s=new Spinner(this);ArrayAdapter<String>a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,items);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);return s;}
    private SeekBar seek(int min,int max,int value,java.util.function.IntConsumer cb){SeekBar s=new SeekBar(this);s.setMax(max-min);s.setProgress(Math.max(0,Math.min(max-min,value-min)));s.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int p,boolean u){if(u)cb.accept(p+min);}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});return s;}
    private static class SimpleSelect implements android.widget.AdapterView.OnItemSelectedListener{java.util.function.IntConsumer c;SimpleSelect(java.util.function.IntConsumer c){this.c=c;}public void onItemSelected(android.widget.AdapterView<?>a,View v,int p,long id){c.accept(p);}public void onNothingSelected(android.widget.AdapterView<?>a){}}
    @Override protected void onResume(){super.onResume();if(status!=null)status.setText(Settings.canDrawOverlays(this)?"Overlay permission granted.":"Overlay permission required.");}
    @Override protected void onDestroy(){io.shutdown();super.onDestroy();}
}
