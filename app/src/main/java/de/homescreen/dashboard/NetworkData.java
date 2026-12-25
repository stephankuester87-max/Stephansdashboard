package de.homescreen.dashboard;

import android.content.Context;
import java.net.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.json.JSONObject;

final class NetworkData {
    private static JSONObject json(String address) throws Exception {
        HttpURLConnection conn=(HttpURLConnection)new URL(address).openConnection();
        conn.setConnectTimeout(3500); conn.setReadTimeout(3500);
        conn.setInstanceFollowRedirects(false);
        try {
            if(conn.getResponseCode()!=200) throw new IOException("HTTP "+conn.getResponseCode());
            try (InputStream input=conn.getInputStream(); ByteArrayOutputStream out=new ByteArrayOutputStream()) {
                byte[] buffer=new byte[4096]; int n;
                while((n=input.read(buffer))!=-1) {
                    if(out.size()+n>1000000) throw new IOException("Response too large");
                    out.write(buffer,0,n);
                }
                return new JSONObject(out.toString(StandardCharsets.UTF_8.name()));
            }
        } finally { conn.disconnect(); }
    }
    static void weather(Context c) {
        var p=Prefs.get(c);
        if(!p.getBoolean("weather_enabled",false)) {
            p.edit().remove("weather_value").remove("weather_highlow").remove("weather_at").apply(); return;
        }
        try {
            double lat=Double.parseDouble(p.getString("latitude",""));
            double lon=Double.parseDouble(p.getString("longitude",""));
            if(!Double.isFinite(lat)||!Double.isFinite(lon)||Math.abs(lat)>90||Math.abs(lon)>180) throw new IllegalArgumentException();
            String url=String.format(Locale.US,"https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f&current=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=1",lat,lon);
            JSONObject root=json(url), current=root.getJSONObject("current"), daily=root.getJSONObject("daily");
            int code=current.getInt("weather_code");
            String symbol=code==0?"☀":code<=3?"☁":code<=48?"≋":code<=67?"☂":code<=77?"❄":code<=82?"☂":code<=86?"❄":"⚡";
            String val=symbol+" "+Math.round(current.getDouble("temperature_2m"))+"°";
            String highlow="↑ "+Math.round(daily.getJSONArray("temperature_2m_max").getDouble(0))+"°  ↓ "+Math.round(daily.getJSONArray("temperature_2m_min").getDouble(0))+"°";
            p.edit().putString("weather_value",val).putString("weather_highlow",highlow).putLong("weather_at",System.currentTimeMillis()).apply();
        }catch(Exception ex){ /* show last result with stale state */ }
    }
    // Only private IPv4 addresses are accepted for optional unencrypted local printer access.
    static String printerBase(String input) {
        String s=input.trim(); if(s.isEmpty()) return "";
        if(!s.contains("://")) s="http://"+s;
        try {
            URI uri=URI.create(s);
            String host=uri.getHost();
            if(host==null || uri.getRawUserInfo()!=null || uri.getQuery()!=null || uri.getFragment()!=null ||
               (!"http".equals(uri.getScheme())&&!"https".equals(uri.getScheme())) ||
               (!uri.getPath().isEmpty()&&!"/".equals(uri.getPath()))) throw new IllegalArgumentException();
            String[] octets=host.split("\\.");
            if(octets.length!=4) throw new IllegalArgumentException();
            int[] n=new int[4];
            for(int i=0;i<4;i++){ if(!octets[i].matches("[0-9]{1,3}"))throw new IllegalArgumentException(); n[i]=Integer.parseInt(octets[i]);if(n[i]>255)throw new IllegalArgumentException(); }
            if(!(n[0]==10||n[0]==192&&n[1]==168||n[0]==172&&n[1]>=16&&n[1]<=31)) throw new IllegalArgumentException();
            return uri.getScheme()+"://"+host+(uri.getPort()==-1?"":":"+uri.getPort());
        }catch(Exception ex){throw new IllegalArgumentException("Nur eine lokale IP, z. B. 192.168.178.42:7125, eingeben.");}
    }
    static void printer(Context c) {
        var p=Prefs.get(c);
        String base=p.getString("printer_url","");
        var editor=p.edit().remove("printer_progress").remove("printer_value").remove("printer_detail");
        if(base.isEmpty()) {editor.apply();return;}
        try {
            JSONObject status=json(printerBase(base)+"/printer/objects/query?print_stats&display_status&virtual_sdcard&extruder&heater_bed")
                .getJSONObject("result").getJSONObject("status");
            JSONObject stats=status.optJSONObject("print_stats"), virtual=status.optJSONObject("virtual_sdcard"), display=status.optJSONObject("display_status");
            String state=stats==null?"":stats.optString("state","");
            double fraction=virtual==null?Double.NaN:virtual.optDouble("progress",Double.NaN);
            if(!Double.isFinite(fraction)&&display!=null)fraction=display.optDouble("progress",Double.NaN);
            int pct=Double.isFinite(fraction)?(int)Math.round(Math.max(0,Math.min(1,fraction))*100):0;
            String value;
            if("printing".equals(state)) value=Double.isFinite(fraction)?pct+" %":"Druck läuft";
            else if("paused".equals(state))value="Pausiert";
            else if("complete".equals(state)){value="Fertig";pct=100;}
            else if("error".equals(state))value="Druckfehler";
            else if("cancelled".equals(state))value="Abgebrochen";
            else {value="Bereit";pct=0;}
            String detail="";
            if("printing".equals(state)&&fraction>0.01&&fraction<1&&stats!=null) {
                double elapsed=stats.optDouble("print_duration",0);
                if(elapsed>0){long minutes=Math.round(elapsed*(1-fraction)/fraction/60);detail="ca. "+(minutes/60)+"h "+(minutes%60)+"m · ";}
            }
            JSONObject ext=status.optJSONObject("extruder"), bed=status.optJSONObject("heater_bed");
            if(ext!=null && Double.isFinite(ext.optDouble("temperature"))) detail+=Math.round(ext.optDouble("temperature"))+"°";
            if(bed!=null && Double.isFinite(bed.optDouble("temperature"))) detail+=" / "+Math.round(bed.optDouble("temperature"))+"°";
            editor.putInt("printer_progress",pct).putString("printer_value",value).putString("printer_detail",detail.isBlank()?"LAN verbunden":detail);
        }catch(Exception ex){editor.putString("printer_value","Offline").putString("printer_detail","LAN / Schnittstelle prüfen");}
        editor.apply();
    }
}
