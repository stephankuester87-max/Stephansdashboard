package de.homescreen.dashboard;

import android.Manifest;
import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.text.InputType;
import android.view.View;
import android.widget.*;
import java.util.ArrayList;

public class SettingsActivity extends Activity {
    private LinearLayout content;
    private EditText displayName,familyLabel,token,stepGoal,startWeight,goalWeight,city,latitude,longitude,printer,printerUi;
    private CheckBox allCalendars,weatherEnabled;
    private TextView status;
    private static final int CYAN=0xff54e7f2, LIGHT=0xffe6f4f8, MUTED=0xffa4c7d2;
    private int dp(float v){return Math.round(v*getResources().getDisplayMetrics().density);}
    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        var p=Prefs.get(this);
        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        content=new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(20),dp(44),dp(20),dp(40));
        content.setBackgroundColor(0xff081018);
        scroll.addView(content);setContentView(scroll);
        label("Mein Dashboard",28,CYAN,true);
        label("Dein persönliches Homescreen-Widget",15,LIGHT,false);
        button("Widget zum Startbildschirm hinzufügen",()->{
            AppWidgetManager manager=AppWidgetManager.getInstance(this);
            if(manager.isRequestPinAppWidgetSupported()){
                if(!manager.requestPinAppWidget(new ComponentName(this,DashboardWidget.class),null,null))
                    toast("Am Startbildschirm lange drücken → Widgets → Mein Dashboard.");
            }else toast("Am Startbildschirm lange drücken → Widgets → Mein Dashboard.");
        });
        status=label("",13,MUTED,false);
        section("PERSONALISIERUNG");
        displayName=field("Dein Vorname (optional)",p.getString("display_name",""),InputType.TYPE_CLASS_TEXT);
        familyLabel=field("Namen für die Papa-Zeit (optional)",p.getString("family_label",""),InputType.TYPE_CLASS_TEXT);
        section("GOOGLE KALENDER");
        label("Kalenderdaten bleiben auf deinem Handy. Der Countdown liest einen Kalender oder Termin mit dem unten eingetragenen Namen.",13,MUTED,false);
        token=field("Name der Kinder-Termine",p.getString("children_token","Kinder"),InputType.TYPE_CLASS_TEXT);
        allCalendars=check("Auch andere sichtbare Kalender anzeigen",p.getBoolean("all_calendars",false));
        button("Kalenderzugriff erlauben",()->requestPermissions(new String[]{Manifest.permission.READ_CALENDAR},11));
        section("SAMSUNG HEALTH");
        label("In Samsung Health → Einstellungen → Health Connect die Synchronisierung der Schritte und Gewichtsdaten erlauben. Danach hier die Leserechte freigeben. Die Werte werden nicht an einen Server übertragen.",13,MUTED,false);
        button("Health-Leserechte erlauben",()->{
            ArrayList<String> missing=new ArrayList<>();
            for(String permission:new String[]{Prefs.READ_STEPS,Prefs.READ_WEIGHT})if(!HealthData.granted(this,permission))missing.add(permission);
            if(missing.isEmpty()){sync();toast("Leserechte bereits vorhanden.");}
            else requestPermissions(missing.toArray(new String[0]),12);
        });
        button("Health-Aktualisierung im Hintergrund erlauben",()->{
            if(!HealthData.granted(this,Prefs.READ_STEPS)&&!HealthData.granted(this,Prefs.READ_WEIGHT)) {toast("Zuerst Health-Leserechte erlauben.");return;}
            try{
                if(getPackageManager().getPermissionInfo(Prefs.READ_BACKGROUND,0)!=null)requestPermissions(new String[]{Prefs.READ_BACKGROUND},13);
            }catch(PackageManager.NameNotFoundException ex){toast("Auf diesem System nur beim Öffnen aktualisierbar.");}
        });
        stepGoal=field("Persönliches Schrittziel (optional)",p.getInt("step_goal",0)>0?Integer.toString(p.getInt("step_goal",0)):"",InputType.TYPE_CLASS_NUMBER);
        startWeight=field("Startgewicht in kg (optional)",p.getString("start_weight","").replace('.',','),InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        goalWeight=field("Zielgewicht in kg (optional)",p.getString("goal_weight","").replace('.',','),InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);
        label("Ohne die optionalen Ziele zeigt das Widget nur Messwerte, keine erfundenen Fortschritte.",12,MUTED,false);
        section("WETTER");
        weatherEnabled=check("Wetter von Open-Meteo abrufen",p.getBoolean("weather_enabled",false));
        label("Nur die hier eingetragenen Ortskoordinaten werden an Open-Meteo gesendet. Kein GPS-Zugriff. Trage Ort und Koordinaten selbst ein, falls gewünscht.",13,MUTED,false);
        city=field("Ortsname",p.getString("city",""),InputType.TYPE_CLASS_TEXT);
        latitude=field("Breitengrad",p.getString("latitude","").replace('.',','),InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);
        longitude=field("Längengrad",p.getString("longitude","").replace('.',','),InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED);
        section("SPARKX i7");
        label("Ohne IP öffnet die Kachel Creality Cloud. Live-Daten sind optional: Falls der Drucker eine lokale Moonraker-Schnittstelle bereitstellt, hier die private Netzwerkadresse eingeben. Keine Druckerbefehle; nur lesender Zugriff.",13,MUTED,false);
        printer=field("Moonraker-Adresse, optional",p.getString("printer_url",""),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        printer.setHint("192.168.178.42:7125");
        printerUi=field("Lokale Fluidd-Oberfläche, optional",p.getString("printer_ui",""),InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_URI);
        printerUi.setHint("192.168.178.42");
        button("Speichern und aktualisieren",()->save());
        button("Datenschutz",()->startActivity(new Intent(this,PrivacyActivity.class)));
    }
    private void save(){
        try{
            String step=stepGoal.getText().toString().trim();
            int goal=step.isEmpty()?0:Integer.parseInt(step);
            if(goal<0)throw new IllegalArgumentException("Schrittziel muss positiv sein.");
            String start=decimalOptional(startWeight),target=decimalOptional(goalWeight);
            String lat=decimal(latitude),lon=decimal(longitude);
            if(weatherEnabled.isChecked()) {
                double ld=Double.parseDouble(lat),od=Double.parseDouble(lon);
                if(!Double.isFinite(ld)||!Double.isFinite(od)||Math.abs(ld)>90||Math.abs(od)>180)throw new IllegalArgumentException("Ortskoordinaten prüfen.");
            }
            String base=NetworkData.printerBase(printer.getText().toString());
            String ui=NetworkData.printerBase(printerUi.getText().toString());
            String t=token.getText().toString().trim();
            if(t.isEmpty())t="Kinder";
            String place=city.getText().toString().trim();
            Prefs.get(this).edit().putString("display_name",displayName.getText().toString().trim()).putString("family_label",familyLabel.getText().toString().trim()).putString("children_token",t).putBoolean("all_calendars",allCalendars.isChecked())
              .putInt("step_goal",goal).putString("start_weight",start).putString("goal_weight",target)
              .putBoolean("weather_enabled",weatherEnabled.isChecked()).putString("city",place).putString("latitude",lat).putString("longitude",lon)
              .putString("printer_url",base).putString("printer_ui",ui)
              .remove("weather_at").remove("weather_value").remove("weather_highlow")
              .remove("printer_progress").remove("printer_value").remove("printer_detail").apply();
            sync();toast("Einstellungen gespeichert.");
        }catch(Exception e){toast(e.getMessage()==null?"Eingaben prüfen.":e.getMessage());}
    }
    private String decimal(EditText field){return field.getText().toString().trim().replace(',','.');}
    private String decimalOptional(EditText field){
        String s=decimal(field);if(s.isEmpty())return "";
        double d=Double.parseDouble(s);if(!Double.isFinite(d)||d<=0)throw new IllegalArgumentException("Gewicht muss positiv sein.");
        return Double.toString(d);
    }
    @Override protected void onResume(){super.onResume();sync();}
    @Override public void onRequestPermissionsResult(int code,String[] perms,int[] results){
        super.onRequestPermissionsResult(code,perms,results);sync();
    }
    private void sync(){
        if(status!=null)status.setText("Kalender: "+(checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED?"verbunden":"nicht freigegeben")+
            "  •  Health: "+(HealthData.granted(this,Prefs.READ_STEPS)||HealthData.granted(this,Prefs.READ_WEIGHT)?"freigegeben":"nicht freigegeben"));
        ContextHolder.update(this);
    }
    private static class ContextHolder {
        static void update(Activity a){
            var context=a.getApplicationContext();
            RefreshJob.EXEC.execute(()->{
                CalendarData.refresh(context);
                HealthData.refresh(context,true);
                DashboardWidget.updateAll(context);
                NetworkData.weather(context);
                NetworkData.printer(context);
                DashboardWidget.updateAll(context);
            });
        }
    }
    private void toast(String text){Toast.makeText(this,text,Toast.LENGTH_LONG).show();}
    private TextView label(String text,int size,int color,boolean bold){
        TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);v.setPadding(0,dp(5),0,dp(5));
        if(bold)v.setTypeface(Typeface.DEFAULT,Typeface.BOLD);content.addView(v);return v;
    }
    private void section(String text){TextView v=label(text,14,CYAN,true);v.setPadding(0,dp(22),0,dp(4));}
    private EditText field(String name,String value,int type){
        label(name,13,LIGHT,false);
        EditText e=new EditText(this);e.setSingleLine(true);e.setInputType(type);e.setText(value);e.setTextColor(LIGHT);e.setHintTextColor(MUTED);content.addView(e);return e;
    }
    private CheckBox check(String name,boolean checked){
        CheckBox b=new CheckBox(this);b.setText(name);b.setTextColor(LIGHT);b.setChecked(checked);content.addView(b);return b;
    }
    private void button(String text,Runnable action){
        Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setOnClickListener(v->action.run());content.addView(b,new LinearLayout.LayoutParams(-1,-2));
    }
}
