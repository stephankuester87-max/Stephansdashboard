package de.routinecheck.app;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.widget.RemoteViews;
import android.widget.Toast;
import org.json.JSONObject;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class RoutineWidget extends AppWidgetProvider {
    static final String MARK="de.routinecheck.widget.MARK";
    static final String ITEM="item";
    static final String DAY="day";
    static final String EXPECTED="expected";

    static List<JSONObject> scheduled(TrackerStore store,LocalDate date){
        ArrayList<JSONObject> rows=new ArrayList<>();
        for(JSONObject e:store.entries())if(TrackerStore.planned(e,date))rows.add(e);
        return rows;
    }
    static void refresh(Context context){
        AppWidgetManager manager=AppWidgetManager.getInstance(context);
        int[] ids=manager.getAppWidgetIds(new ComponentName(context,RoutineWidget.class));
        for(int id:ids)render(context,manager,id);
        if(ids.length>0)manager.notifyAppWidgetViewDataChanged(ids,R.id.widget_list);
    }
    static void render(Context context,AppWidgetManager manager,int id){
        RemoteViews v=new RemoteViews(context.getPackageName(),R.layout.widget_routine);
        LocalDate today=LocalDate.now();
        v.setTextViewText(R.id.widget_date,today.format(DateTimeFormatter.ofPattern("EEE, dd.MM.",Locale.GERMANY)));
        try{
            TrackerStore store=new TrackerStore(context);
            List<JSONObject> rows=scheduled(store,today);
            int done=0;for(JSONObject e:rows)if(TrackerStore.marked(e,today))done++;
            v.setTextViewText(R.id.widget_count,done+" / "+rows.size());
            v.setProgressBar(R.id.widget_progress,Math.max(1,rows.size()),done,false);
            v.setTextViewText(R.id.widget_empty,store.entries().isEmpty()?"Tippen, um einen Eintrag anzulegen":"Heute nichts geplant");
        }catch(Exception e){
            v.setTextViewText(R.id.widget_count,"–");
            v.setTextViewText(R.id.widget_empty,"Protokoll konnte nicht geladen werden");
        }
        Intent open=new Intent(context,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        open.setData(Uri.parse("routinecheck://open/"+id));
        PendingIntent openPending=PendingIntent.getActivity(context,id,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        v.setOnClickPendingIntent(R.id.widget_header,openPending);
        v.setOnClickPendingIntent(R.id.widget_empty,openPending);

        Intent service=new Intent(context,RoutineWidgetService.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
        service.setData(Uri.parse("routinecheck://list/"+id));
        v.setRemoteAdapter(R.id.widget_list,service);
        v.setEmptyView(R.id.widget_list,R.id.widget_empty);
        Intent mark=new Intent(context,RoutineWidget.class).setAction(MARK)
            .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id).setData(Uri.parse("routinecheck://mark/"+id));
        int flags=PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0);
        v.setPendingIntentTemplate(R.id.widget_list,PendingIntent.getBroadcast(context,id,mark,flags));
        manager.updateAppWidget(id,v);
    }

    @Override public void onUpdate(Context context,AppWidgetManager manager,int[] ids){
        for(int id:ids)render(context,manager,id);
        manager.notifyAppWidgetViewDataChanged(ids,R.id.widget_list);
    }
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,Bundle options){
        render(c,m,id);m.notifyAppWidgetViewDataChanged(id,R.id.widget_list);
    }
    @Override public void onReceive(Context c,Intent intent){
        String action=intent.getAction();
        if(MARK.equals(action)){
            LocalDate today=LocalDate.now();
            String displayed=intent.getStringExtra(DAY);
            String item=intent.getStringExtra(ITEM);
            if(today.toString().equals(displayed)&&item!=null&&intent.hasExtra(EXPECTED)){
                try{
                    TrackerStore store=new TrackerStore(c);
                    for(JSONObject e:store.entries())if(item.equals(TrackerStore.id(e))&&TrackerStore.planned(e,today)){
                        // Only accept the displayed state. Duplicate or stale taps can't undo a recent mark.
                        if(TrackerStore.marked(e,today)==intent.getBooleanExtra(EXPECTED,false))store.toggle(e,today);
                        break;
                    }
                }catch(Exception ex){Toast.makeText(c,"Speichern fehlgeschlagen",Toast.LENGTH_SHORT).show();}
            }
            refresh(c);return;
        }
        if(Intent.ACTION_DATE_CHANGED.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)
                ||Intent.ACTION_TIMEZONE_CHANGED.equals(action)||Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)){
            refresh(c);return;
        }
        super.onReceive(c,intent);
    }
}
