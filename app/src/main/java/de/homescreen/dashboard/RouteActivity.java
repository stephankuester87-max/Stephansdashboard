package de.homescreen.dashboard;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.AlarmClock;
import android.provider.CalendarContract;
import android.provider.Settings;

public class RouteActivity extends Activity {
    private boolean open(Intent i) {
        if(i==null)return false;
        try{i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);startActivity(i);return true;}
        catch(ActivityNotFoundException|SecurityException ex){return false;}
    }
    private boolean pkg(String name){return open(getPackageManager().getLaunchIntentForPackage(name));}
    private boolean url(String value){return open(new Intent(Intent.ACTION_VIEW,Uri.parse(value)));}
    private void setup(){open(new Intent(this,SettingsActivity.class));}
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        String target=getIntent().getStringExtra("target");
        if(target==null)target="setup";
        switch(target){
            case "clock":
                if(!open(new Intent(AlarmClock.ACTION_SHOW_ALARMS).setPackage("com.sec.android.app.clockpackage")) &&
                   !open(new Intent(AlarmClock.ACTION_SHOW_ALARMS)) && !pkg("com.sec.android.app.clockpackage"))setup();
                break;
            case "children":case "calendar":
                if(!pkg("com.google.android.calendar") &&
                   !open(new Intent(Intent.ACTION_VIEW,CalendarContract.CONTENT_URI)))setup();
                break;
            case "health":
                if(!pkg("com.sec.android.app.shealth") && !open(new Intent("android.health.connect.action.HEALTH_HOME_SETTINGS")))setup();
                break;
            case "weather":
                if(!pkg("com.sec.android.daemonapp") &&
                    !url("https://www.google.com/search?q="+Uri.encode("Wetter "+Prefs.city(this))))setup();
                break;
            case "battery":
                if(!pkg("com.samsung.android.lool")&&!open(new Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)))setup();
                break;
            case "printer":
                String base=Prefs.get(this).getString("printer_ui","");
                // Web UI is optional; when absent, use installed Creality Cloud.
                if(!base.isBlank()&&url(base))break;
                if(!pkg("com.cxsw.sdprinter")&&!url("https://www.crealitycloud.com/"))setup();
                break;
            default:setup();
        }
        finish();
    }
}
