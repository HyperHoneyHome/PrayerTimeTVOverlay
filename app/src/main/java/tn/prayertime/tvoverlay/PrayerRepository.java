package tn.prayertime.tvoverlay;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.json.JSONObject;
import java.io.IOException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Fetches the official page and parses only explicit times found in its returned HTML.
 * No astronomical fallback is used. If the source layout changes, parsing fails closed. */
public final class PrayerRepository {
    public static final String URL="https://www.meteo.tn/fr/heures-prieres";
    private static final String PREF="prayer_cache", KEY="latest";
    private PrayerRepository() {}

    public static PrayerData fetch(String city) throws IOException {
        Connection.Response response=Jsoup.connect(URL).userAgent("Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120 Safari/537.36")
                .timeout(20000).followRedirects(true).ignoreHttpErrors(false).execute();
        Document doc=response.parse();
        // The INM page uses form controls for its location/date selectors. Try a city option
        // only when the returned HTML actually exposes one; never invent query parameter names.
        Element citySelect=null;
        for(Element s:doc.select("select")) {
            String hint=(s.attr("name")+" "+s.attr("id")+" "+s.parent().text()).toLowerCase(Locale.ROOT);
            if(hint.contains("ville") || hint.contains("city") || hint.contains("gouvernorat") || hint.contains("localite")) { citySelect=s; break; }
        }
        if(citySelect!=null && !TextUtils.isEmpty(city)) {
            Element chosen=null;
            for(Element opt:citySelect.select("option")) if(opt.text().trim().equalsIgnoreCase(city.trim())) { chosen=opt; break; }
            if(chosen!=null) {
                Element form=citySelect.closest("form");
                if(form!=null) {
                    Connection c=Jsoup.connect(form.absUrl("action").isEmpty()?URL:form.absUrl("action"))
                            .userAgent("Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120 Safari/537.36").timeout(20000);
                    for(Element input:form.select("input[name], select[name], textarea[name]")) {
                        String val=input.hasAttr("value")?input.attr("value"):input.select("option[selected]").attr("value");
                        if(input.equals(citySelect)) val=chosen.attr("value");
                        if(val!=null && !val.isEmpty()) c.data(input.attr("name"),val);
                    }
                    response=(form.attr("method").equalsIgnoreCase("post")?c.method(Connection.Method.POST):c.method(Connection.Method.GET)).execute();
                    doc=response.parse();
                }
            }
        }
        String text=doc.body()==null?doc.text():doc.body().text();
        LinkedHashMap<String,String> times=new LinkedHashMap<>();
        put(times,"Fajr",find(text,"AL\\s*SOBH|FAJR|الفجر"));
        put(times,"Dhuhr",find(text,"AL\\s*DHOHR|DHUHR|الظهر"));
        put(times,"Asr",find(text,"AL\\s*ASR|ASR|العصر"));
        put(times,"Maghrib",find(text,"AL\\s*MAGHREB|MAGHRIB|المغرب"));
        put(times,"Isha",find(text,"AL\\s*ICHA|ISHA|العشاء"));
        if(times.size()!=5) throw new IOException("Meteo.tn response did not contain all five recognizable prayer times. No new data was saved.");
        String actualCity=city;
        if(citySelect!=null) { String selected=citySelect.select("option[selected]").text(); if(!selected.isEmpty()) actualCity=selected; }
        return new PrayerData(actualCity, LocalDate.now().toString(), times);
    }
    private static void put(LinkedHashMap<String,String> m,String key,String value){ if(value!=null)m.put(key,value); }
    private static String find(String text,String label) {
        Pattern p=Pattern.compile("(?:"+label+")\\s*(?:à\\s*partir\\s*de)?\\s*[:：-]?\\s*([01]?\\d|2[0-3])\\s*[:hH.]\\s*([0-5]\\d)",Pattern.CASE_INSENSITIVE|Pattern.UNICODE_CASE);
        Matcher m=p.matcher(text); return m.find()?String.format(Locale.US,"%02d:%02d",Integer.parseInt(m.group(1)),Integer.parseInt(m.group(2))):null;
    }
    public static void save(Context c,PrayerData d) throws Exception { c.getSharedPreferences(PREF,0).edit().putString(KEY,d.toJson().toString()).apply(); }
    public static PrayerData cached(Context c) {
        try { String s=c.getSharedPreferences(PREF,0).getString(KEY,null); return s==null?null:PrayerData.fromJson(new JSONObject(s)); }
        catch(Exception e){ return null; }
    }
}
