package de.homescreen.dashboard;

import android.app.Activity;
import android.os.Bundle;
import android.widget.ScrollView;
import android.widget.TextView;

public class PrivacyActivity extends Activity {
    @Override protected void onCreate(Bundle b){
        super.onCreate(b);
        TextView text=new TextView(this);
        text.setPadding(32,100,32,48);text.setTextColor(0xffe6f4f8);text.setTextSize(17);
        text.setText("Datenschutz\n\n"+
        "Mein Dashboard liest nach deiner Freigabe Kalendertermine, das zuletzt verfügbare Gewicht (letzte 30 Tage) und die aggregierte Schrittzahl des heutigen Tages aus Health Connect. Die App schreibt nichts in Health Connect oder den Kalender. "+
        "Diese Werte und die Einstellungen werden lokal im privaten App-Speicher gespeichert und auf deinem Startbildschirm angezeigt. Android und der verwendete Launcher verwalten die Widget-Anzeige. Die App enthält keine Analyse- oder Werbe-SDKs.\n\n"+
        "Falls aktiviert, fragt das Widget Wetterdaten bei Open-Meteo ab. Dabei werden nur die eingestellten Ortskoordinaten und die gewöhnlichen technischen Verbindungsdaten übermittelt. "+
        "Falls eine lokale Drucker-IP eingetragen ist, wird der Drucker per lesendem HTTP(S)-Aufruf abgefragt. Keine Kalender- oder Gesundheitsdaten werden dafür weitergegeben.\n\n"+
        "Du kannst die Rechte jederzeit in Android-Einstellungen bzw. Health Connect widerrufen oder alle lokalen App-Daten über Android löschen. Bei Deinstallation werden die privaten Daten der App entfernt.");
        ScrollView scroll=new ScrollView(this);scroll.addView(text);setContentView(scroll);
    }
}
