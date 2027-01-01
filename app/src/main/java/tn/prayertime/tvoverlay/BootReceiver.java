package tn.prayertime.tvoverlay;

import android.content.*;
import android.os.Build;
import android.provider.Settings;
import androidx.work.*;
import java.util.concurrent.TimeUnit;

public class BootReceiver extends BroadcastReceiver {
    @Override public void onReceive(Context c,Intent i){
        if(!Intent.ACTION_BOOT_COMPLETED.equals(i.getAction()))return;
        schedule(c);
        if(c.getSharedPreferences("settings",0).getBoolean("autostart",false)&&Settings.canDrawOverlays(c)){
            Intent s=new Intent(c,OverlayService.class); try{if(Build.VERSION.SDK_INT>=26)c.startForegroundService(s);else c.startService(s);}catch(Exception ignored){}
        }
    }
    static void schedule(Context c){long hours=c.getSharedPreferences("settings",0).getLong("refresh_hours",24); PeriodicWorkRequest r=new PeriodicWorkRequest.Builder(RefreshWorker.class,Math.max(6,hours),TimeUnit.HOURS).setConstraints(new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()).build(); WorkManager.getInstance(c).enqueueUniquePeriodicWork("daily_prayer_refresh",ExistingPeriodicWorkPolicy.UPDATE,r);}
}
