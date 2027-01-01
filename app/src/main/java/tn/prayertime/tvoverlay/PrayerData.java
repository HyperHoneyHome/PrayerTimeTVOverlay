package tn.prayertime.tvoverlay;

import org.json.JSONException;
import org.json.JSONObject;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

public class PrayerData {
    public final String city, date;
    public final LinkedHashMap<String,String> times;
    public PrayerData(String city, String date, LinkedHashMap<String,String> times) {
        this.city=city; this.date=date; this.times=times;
    }
    public JSONObject toJson() throws JSONException {
        JSONObject o=new JSONObject(); o.put("city",city); o.put("date",date);
        JSONObject t=new JSONObject(); for(Map.Entry<String,String> e:times.entrySet()) t.put(e.getKey(),e.getValue());
        o.put("times",t); return o;
    }
    public static PrayerData fromJson(JSONObject o) throws JSONException {
        JSONObject t=o.getJSONObject("times"); LinkedHashMap<String,String> m=new LinkedHashMap<>();
        for(String k:new String[]{"Fajr","Dhuhr","Asr","Maghrib","Isha"}) if(t.has(k)) m.put(k,t.getString(k));
        return new PrayerData(o.getString("city"),o.getString("date"),m);
    }
    public boolean isForToday(){ return LocalDate.now().toString().equals(date); }
    public boolean isComplete(){ return times.size()==5; }
}
