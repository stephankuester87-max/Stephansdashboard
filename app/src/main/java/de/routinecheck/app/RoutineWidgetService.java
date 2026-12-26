package de.routinecheck.app;

import android.content.Context;
import android.content.Intent;
import android.widget.RemoteViews;
import android.widget.RemoteViewsService;
import org.json.JSONObject;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class RoutineWidgetService extends RemoteViewsService {
    @Override public RemoteViewsFactory onGetViewFactory(Intent intent){
        return new Factory(getApplicationContext());
    }
    static final class Factory implements RemoteViewsFactory {
        private final Context context;
        private LocalDate date=LocalDate.now();
        private List<JSONObject> rows=new ArrayList<>();
        Factory(Context c){context=c;}
        @Override public void onCreate(){onDataSetChanged();}
        @Override public void onDataSetChanged(){
            date=LocalDate.now();
            try{rows=RoutineWidget.scheduled(new TrackerStore(context),date);}
            catch(Exception e){rows=new ArrayList<>();}
        }
        @Override public void onDestroy(){rows.clear();}
        @Override public int getCount(){return rows.size();}
        @Override public RemoteViews getViewAt(int position){
            if(position<0||position>=rows.size())return null;
            JSONObject item=rows.get(position);
            boolean marked=TrackerStore.marked(item,date);
            String name=TrackerStore.name(item);
            RemoteViews view=new RemoteViews(context.getPackageName(),R.layout.widget_routine_row);
            view.setTextViewText(R.id.widget_item_name,name);
            view.setTextViewText(R.id.widget_item_mark,marked?"✓":"○");
            view.setTextColor(R.id.widget_item_name,marked?0xff56e5cc:0xffecf4f8);
            view.setContentDescription(R.id.widget_item, name+(marked?", erfasst. Antippen zum Korrigieren.":", offen. Antippen zum Erfassen."));
            Intent fill=new Intent().putExtra(RoutineWidget.ITEM,TrackerStore.id(item))
                .putExtra(RoutineWidget.DAY,date.toString()).putExtra(RoutineWidget.EXPECTED,marked);
            view.setOnClickFillInIntent(R.id.widget_item,fill);
            return view;
        }
        @Override public RemoteViews getLoadingView(){return null;}
        @Override public int getViewTypeCount(){return 1;}
        @Override public long getItemId(int position){return position;}
        @Override public boolean hasStableIds(){return false;}
    }
}
