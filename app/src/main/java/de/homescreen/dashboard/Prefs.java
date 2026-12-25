package de.homescreen.dashboard;

import android.content.Context;
import android.content.SharedPreferences;

final class Prefs {
    static SharedPreferences get(Context c) { return c.getSharedPreferences("dashboard", Context.MODE_PRIVATE); }
    static String city(Context c) { String value=get(c).getString("city",""); return value.isBlank()?"Wetter":value; }
    static int stepGoal(Context c) { return Math.max(1,get(c).getInt("step_goal",0)); }
    static final String READ_STEPS = "android.permission.health.READ_STEPS";
    static final String READ_WEIGHT = "android.permission.health.READ_WEIGHT";
    static final String READ_BACKGROUND = "android.permission.health.READ_HEALTH_DATA_IN_BACKGROUND";
    private Prefs() {}
}
