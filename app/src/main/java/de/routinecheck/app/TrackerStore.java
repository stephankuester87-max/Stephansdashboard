package de.routinecheck.app;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

final class TrackerStore {
    static final Locale DE=Locale.GERMANY;
    static final String[] SHORT_DAYS={"Mo","Di","Mi","Do","Fr","Sa","So"};
    static final String[] LONG_DAYS={"Montag","Dienstag","Mittwoch","Donnerstag","Freitag","Samstag","Sonntag"};
    private final SharedPreferences prefs;
    private final Context context;
    private JSONObject root;
    TrackerStore(Context context) {
        this.context=context.getApplicationContext();
        prefs=context.getSharedPreferences("routine_records_v1",Context.MODE_PRIVATE);
        String stored=prefs.getString("records","");
        try {
            root=stored.isEmpty()?new JSONObject().put("entries",new JSONArray()):new JSONObject(stored);
            if(root.optJSONArray("entries")==null) throw new JSONException("Invalid records");
        } catch(JSONException e){ throw new IllegalStateException("Gespeicherte Einträge konnten nicht gelesen werden.",e); }
    }
    List<JSONObject> entries(){
        ArrayList<JSONObject> out=new ArrayList<>();
        JSONArray entries=root.optJSONArray("entries");
        for(int i=0;i<entries.length();i++){JSONObject e=entries.optJSONObject(i);if(e!=null)out.add(e);}
        return out;
    }
    static String name(JSONObject e){return e.optString("name","Eintrag");}
    static String id(JSONObject e){return e.optString("id");}
    static LocalDate created(JSONObject e){try{return LocalDate.parse(e.optString("created"));}catch(Exception x){return LocalDate.now();}}
    static boolean existsOn(JSONObject e,LocalDate d){return !d.isBefore(created(e));}
    static boolean marked(JSONObject e,LocalDate d) {
        JSONObject m=e.optJSONObject("marks");return m!=null&&m.optBoolean(d.toString(),false);
    }
    static boolean[] days(JSONObject e,LocalDate date){
        boolean[] result=new boolean[7];
        JSONArray arr=e.optJSONArray("schedules");
        if(arr==null)return result;
        String best="";
        for(int i=0;i<arr.length();i++){
            JSONObject revision=arr.optJSONObject(i);
            if(revision==null)continue;
            String from=revision.optString("from");
            if(from.compareTo(date.toString())<=0&&from.compareTo(best)>=0){
                best=from;Arrays.fill(result,false);
                JSONArray d=revision.optJSONArray("days");
                if(d!=null)for(int j=0;j<d.length();j++){int n=d.optInt(j,0);if(n>=1&&n<=7)result[n-1]=true;}
            }
        }
        return result;
    }
    static boolean planned(JSONObject e,LocalDate d){return existsOn(e,d)&&days(e,d)[d.getDayOfWeek().getValue()-1];}
    static String rhythm(JSONObject e,LocalDate date){return rhythm(days(e,date));}
    static String rhythm(boolean[] day){
        int count=0,last=-1;for(int i=0;i<7;i++)if(day[i]){count++;last=i;}
        if(count==7)return "Täglich";
        if(count==1)return "Wöchentlich · "+LONG_DAYS[last];
        if(count==0)return "Kein Rhythmus";
        StringJoiner j=new StringJoiner(", ");for(int i=0;i<7;i++)if(day[i])j.add(SHORT_DAYS[i]);
        return j.toString();
    }
    void add(String name,boolean[] day,LocalDate start) {
        try {
            JSONObject e=new JSONObject().put("id",UUID.randomUUID().toString()).put("name",name)
                .put("created",start.toString()).put("marks",new JSONObject()).put("schedules",new JSONArray());
            putSchedule(e,day,start);
            root.getJSONArray("entries").put(e);save();
        }catch(JSONException x){throw new IllegalStateException(x);}
    }
    void edit(JSONObject e,String name,boolean[] day,LocalDate today){
        try {
            e.put("name",name);
            if(!Arrays.equals(days(e,today),day))putSchedule(e,day,today);
            save();
        }catch(JSONException x){throw new IllegalStateException(x);}
    }
    private void putSchedule(JSONObject e,boolean[] days,LocalDate date)throws JSONException{
        JSONArray revisions=e.getJSONArray("schedules"),newRevisions=new JSONArray(),values=new JSONArray();
        for(int i=0;i<revisions.length();i++){
            JSONObject s=revisions.getJSONObject(i);
            if(!s.optString("from").equals(date.toString()))newRevisions.put(s);
        }
        for(int i=0;i<7;i++)if(days[i])values.put(i+1);
        newRevisions.put(new JSONObject().put("from",date.toString()).put("days",values));
        e.put("schedules",newRevisions);
    }
    void toggle(JSONObject e,LocalDate d){
        if(!existsOn(e,d)||d.isAfter(LocalDate.now()))return;
        try{
            JSONObject m=e.optJSONObject("marks");if(m==null){m=new JSONObject();e.put("marks",m);}
            if(marked(e,d))m.remove(d.toString());else m.put(d.toString(),true);
            save();
        }catch(JSONException x){throw new IllegalStateException(x);}
    }
    void delete(JSONObject item){
        try{
            JSONArray next=new JSONArray();
            for(JSONObject e:entries())if(!id(item).equals(id(e)))next.put(e);
            root.put("entries",next);save();
        }catch(JSONException x){throw new IllegalStateException(x);}
    }
    private void save(){
        // commit keeps every tap durable, even if the app immediately closes.
        if(!prefs.edit().putString("records",root.toString()).commit())throw new IllegalStateException("Speichern fehlgeschlagen.");
        try{RoutineWidget.refresh(context);}catch(RuntimeException ignored){/* data is already saved */}
    }
}
