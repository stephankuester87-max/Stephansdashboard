package de.homescreen.dashboard;

import android.Manifest;
import android.content.ContentUris;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract.Instances;
import android.provider.CalendarContract.Calendars;
import java.util.HashMap;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Locale;

final class CalendarData {
    static void refresh(Context c) {
        var p = Prefs.get(c);
        var edit = p.edit().remove("event1").remove("event2").remove("event3").remove("children_value").remove("children_detail");
        if (c.checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) {
            edit.apply(); return;
        }
        ZoneId zone = ZoneId.systemDefault();
        Instant now = Instant.now();
        LocalDate today = LocalDate.now(zone);
        Uri.Builder b = Instances.CONTENT_URI.buildUpon();
        ContentUris.appendId(b,today.minusDays(2).atStartOfDay(zone).toInstant().toEpochMilli());
        ContentUris.appendId(b,today.plusDays(366).atStartOfDay(zone).toInstant().toEpochMilli());
        String token = p.getString("children_token","Kinder").trim().toLowerCase(Locale.GERMAN);
        ArrayList<String> entries = new ArrayList<>();
        long childDays = Long.MAX_VALUE;
        boolean active = false;
        HashMap<Long,String> visibleCalendars=new HashMap<>();
        try (Cursor cal=c.getContentResolver().query(Calendars.CONTENT_URI,
                new String[]{Calendars._ID,Calendars.CALENDAR_DISPLAY_NAME,Calendars.ACCOUNT_TYPE,Calendars.VISIBLE},
                null,null,null)) {
            if(cal!=null)while(cal.moveToNext()){
                if(cal.getInt(3)==0)continue;
                if(!p.getBoolean("all_calendars",false)&&!"com.google".equals(cal.getString(2)))continue;
                visibleCalendars.put(cal.getLong(0),cal.getString(1));
            }
        }catch(Exception e){
            edit.putString("event1","Kalender nicht verfügbar").putString("children_value","–").putString("children_detail","Kalender prüfen").apply();
            return;
        }
        String[] columns = {Instances.BEGIN,Instances.END,Instances.TITLE,Instances.CALENDAR_ID,Instances.ALL_DAY};
        try (Cursor cursor = c.getContentResolver().query(b.build(), columns, null, null, "begin ASC")) {
            if (cursor != null) while (cursor.moveToNext()) {
                long calId=cursor.getLong(3);
                if(!visibleCalendars.containsKey(calId))continue;
                long begin = cursor.getLong(0), end = cursor.getLong(1);
                String title = cursor.getString(2), name = visibleCalendars.get(calId);
                if (title==null || title.isBlank()) title="Termin";
                boolean allDay = cursor.getInt(4)==1;
                ZoneId eventZone=allDay?ZoneOffset.UTC:zone;
                LocalDate startDay = Instant.ofEpochMilli(begin).atZone(eventZone).toLocalDate();
                LocalDate endDay = Instant.ofEpochMilli(end).atZone(eventZone).toLocalDate();
                boolean ongoing = allDay ? !today.isBefore(startDay) && today.isBefore(endDay)
                        : begin <= now.toEpochMilli() && end > now.toEpochMilli();
                boolean future = allDay ? !startDay.isBefore(today) : begin >= now.toEpochMilli();
                boolean isChild = !token.isEmpty() && ((name!=null && name.toLowerCase(Locale.GERMAN).equals(token)) ||
                        title.toLowerCase(Locale.GERMAN).contains(token));
                if (isChild) {
                    if (ongoing) active=true;
                    else if (future) childDays=Math.min(childDays,ChronoUnit.DAYS.between(today,startDay));
                }
                if ((ongoing || future) && entries.size()<3) {
                    ZonedDateTime dt=Instant.ofEpochMilli(begin).atZone(eventZone);
                    String fmt=dt.format(DateTimeFormatter.ofPattern(allDay?"dd.MM.":"dd.MM. HH:mm",Locale.GERMANY));
                    entries.add(fmt+"  "+title.replace('\n',' '));
                }
            }
            if (active) edit.putString("children_value","Papa-Zeit ♥").putString("children_detail",p.getString("family_label","").isBlank()?"Gemeinsame Zeit":p.getString("family_label",""));
            else if (childDays!=Long.MAX_VALUE) edit.putString("children_value",childDays==0?"Heute!":childDays==1?"Noch 1 Tag":"Noch "+childDays+" Tage").putString("children_detail","bis zur Papa-Zeit");
            else edit.putString("children_value","Kein Termin").putString("children_detail","Kinder-Kalender prüfen");
            if (entries.isEmpty()) entries.add("Keine Termine gefunden");
            for (int i=0;i<entries.size();i++) edit.putString("event"+(i+1),entries.get(i));
        } catch (Exception ex) {
            edit.putString("event1","Kalender nicht verfügbar").putString("children_value","–").putString("children_detail","Kalender prüfen");
        }
        edit.apply();
    }
}
