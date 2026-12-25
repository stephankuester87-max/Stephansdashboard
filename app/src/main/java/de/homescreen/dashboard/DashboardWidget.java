package de.homescreen.dashboard;

import android.Manifest;
import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.os.BatteryManager;
import android.widget.RemoteViews;
import java.text.NumberFormat;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public class DashboardWidget extends AppWidgetProvider {
    static final String[] QUOTES={"Kleine Schritte zählen.","Mach heute etwas, das dir guttut.","Genieße die kleinen Momente.","Zeit füreinander ist wertvoll.","Ein neuer Tag, eine neue Chance.","Dein Tempo ist genau richtig.","Heute ist ein guter Tag für eine Pause.","Sei stolz auf deinen Weg."};
    @Override public void onUpdate(Context c,AppWidgetManager m,int[] ids) {
        for(int id:ids) render(c,m,id);
        RefreshJob.schedule(c);
    }
    @Override public void onAppWidgetOptionsChanged(Context c,AppWidgetManager m,int id,android.os.Bundle options){render(c,m,id);}
    @Override public void onDisabled(Context c){RefreshJob.cancel(c);}
    static void updateAll(Context c){
        AppWidgetManager m=AppWidgetManager.getInstance(c);
        for(int id:m.getAppWidgetIds(new ComponentName(c,DashboardWidget.class)))render(c,m,id);
    }
    private static void click(Context c,RemoteViews v,int view,String target,int widgetId){
        Intent i=new Intent(c,RouteActivity.class).setAction("de.homescreen.dashboard.OPEN."+target)
            .putExtra("target",target).setData(android.net.Uri.parse("homescreendashboard://"+target+"/"+widgetId));
        v.setOnClickPendingIntent(view,PendingIntent.getActivity(c,widgetId*31+view,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
    }
    static void render(Context c, AppWidgetManager m, int id) {
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.dashboard_widget);
        var p=Prefs.get(c);
        LocalTime time=LocalTime.now();
        v.setTextViewText(R.id.greeting,(time.getHour()<5?"Gute Nacht":time.getHour()<11?"Guten Morgen":time.getHour()<18?"Hallo":"Guten Abend")+(p.getString("display_name","").isBlank()?"":", "+p.getString("display_name","")));
        BatteryManager bm=c.getSystemService(BatteryManager.class);
        int battery=bm==null?-1:bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
        v.setTextViewText(R.id.battery,battery<0||battery>100?"– %":battery+" %");
        long age=System.currentTimeMillis()-p.getLong("weather_at",0);
        v.setTextViewText(R.id.weather_value,p.getBoolean("weather_enabled",false)&&age<7200000?p.getString("weather_value","– °C"):"– °C");
        String city=Prefs.city(c);
        v.setTextViewText(R.id.weather_detail,p.getBoolean("weather_enabled",false)&&age<7200000?city+" · "+p.getString("weather_highlow",""):city);
        boolean calendar=c.checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED;
        v.setTextViewText(R.id.children_value,calendar?p.getString("children_value","–"):"–");
        v.setTextViewText(R.id.children_detail,calendar?p.getString("children_detail","Wird geladen"):"Kalender verbinden");
        int[] events={R.id.event_1,R.id.event_2,R.id.event_3};
        for(int i=0;i<events.length;i++)v.setTextViewText(events[i],calendar?p.getString("event"+(i+1),i==0?"Wird geladen…":""):i==0?"Kalender verbinden":"");
        boolean stepPermission=HealthData.granted(c,Prefs.READ_STEPS);
        boolean hasSteps=stepPermission&&p.contains("steps")&&LocalDate.now().toString().equals(p.getString("steps_day",""));
        long steps=p.getLong("steps",0);
        int goal=p.getInt("step_goal",0);
        NumberFormat nf=NumberFormat.getIntegerInstance(Locale.GERMANY);
        v.setTextViewText(R.id.steps_value,hasSteps?nf.format(steps):"–");
        String stepsTime=p.getLong("steps_at",0)>0?Instant.ofEpochMilli(p.getLong("steps_at",0)).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm")):"";
        v.setTextViewText(R.id.steps_detail,hasSteps?(goal>0?"von "+nf.format(goal)+"\n":"")+"Stand "+stepsTime:stepPermission?"Keine Daten":"Health verbinden");
        v.setImageViewBitmap(R.id.steps_ring,ring(hasSteps&&goal>0?steps/(double)goal:Double.NaN,Color.parseColor("#32E8F7")));
        boolean weightPermission=HealthData.granted(c,Prefs.READ_WEIGHT);
        double kg=parse(p.getString("weight",""));
        double start=parse(p.getString("start_weight","")), target=parse(p.getString("goal_weight",""));
        boolean hasWeight=weightPermission&&Double.isFinite(kg)&&System.currentTimeMillis()-p.getLong("weight_at",0)<Duration.ofDays(30).toMillis();
        v.setTextViewText(R.id.weight_value,hasWeight?String.format(Locale.GERMANY,"%.1f kg",kg):"– kg");
        String weightDetail=weightPermission?"Keine Daten":"Health verbinden";
        if(hasWeight){
            String day=Instant.ofEpochMilli(p.getLong("weight_at",0)).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("dd.MM."));
            weightDetail=Double.isFinite(start)?String.format(Locale.GERMANY,"%+.1f kg · %s",kg-start,day):"Messung "+day;
            if(Double.isFinite(target))weightDetail+="\nZiel "+String.format(Locale.GERMANY,"%.1f",target)+" kg";
        }
        v.setTextViewText(R.id.weight_detail,weightDetail);
        v.setImageViewBitmap(R.id.weight_ring,ring(hasWeight&&Double.isFinite(start)&&Double.isFinite(target)&&start!=target?(kg-start)/(target-start):Double.NaN,Color.parseColor("#2FE9A5")));
        v.setTextViewText(R.id.printer_value,p.getString("printer_value","Creality Cloud"));
        v.setTextViewText(R.id.printer_detail,p.getString("printer_detail","Tippen zum Öffnen"));
        v.setProgressBar(R.id.printer_progress,100,p.getInt("printer_progress",0),false);
        v.setTextViewText(R.id.motivation,QUOTES[Math.floorMod(LocalDate.now().toEpochDay(),QUOTES.length)]);
        click(c,v,R.id.header,"setup",id);click(c,v,R.id.setup,"setup",id);click(c,v,R.id.clock_card,"clock",id);
        click(c,v,R.id.weather_card,"weather",id);click(c,v,R.id.battery_card,"battery",id);
        click(c,v,R.id.children_card,"children",id);click(c,v,R.id.calendar_card,"calendar",id);
        click(c,v,R.id.steps_card,"health",id);click(c,v,R.id.weight_card,"health",id);
        click(c,v,R.id.printer_card,"printer",id);
        m.updateAppWidget(id,v);
    }
    static double parse(String x){try{return Double.parseDouble(x);}catch(Exception e){return Double.NaN;}}
    static Bitmap ring(double progress,int color) {
        int size=108;
        Bitmap bmp=Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(bmp);Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(10);paint.setStrokeCap(Paint.Cap.ROUND);
        RectF rect=new RectF(10,10,size-10,size-10);paint.setColor(Color.parseColor("#294653"));canvas.drawOval(rect,paint);
        if(Double.isFinite(progress)){
            double pct=Math.max(0,Math.min(1,progress)); paint.setColor(color);
            canvas.drawArc(rect,-90,(float)(360*pct),false,paint);
        }
        paint.setStyle(Paint.Style.FILL);paint.setColor(Color.WHITE);paint.setTextAlign(Paint.Align.CENTER);paint.setTypeface(Typeface.create("sans-serif",Typeface.BOLD));paint.setTextSize(25);
        String label=Double.isFinite(progress)?Math.round(Math.max(0,Math.min(1,progress))*100)+"%":"–";
        canvas.drawText(label,size/2f,size/2f-(paint.ascent()+paint.descent())/2,paint);
        return bmp;
    }
}
