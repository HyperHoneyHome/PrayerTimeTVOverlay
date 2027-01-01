package tn.prayertime.tvoverlay;

import android.content.Context;
import android.content.Intent;
import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;
import java.io.IOException;

public class RefreshWorker extends Worker {
    public RefreshWorker(@NonNull Context c,@NonNull WorkerParameters p){super(c,p);}
    @NonNull @Override public Result doWork(){
        String city=getApplicationContext().getSharedPreferences("settings",0).getString("city","Tunis");
        try { PrayerData d=PrayerRepository.fetch(city); if(!d.isComplete())return Result.failure(); PrayerRepository.save(getApplicationContext(),d);
            return Result.success();
        } catch(IOException e){return getRunAttemptCount()<3?Result.retry():Result.failure();} catch(Exception e){return Result.failure();}
    }
}
