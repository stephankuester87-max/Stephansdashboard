# Mein Dashboard

Natives Android-Homescreen-Widget (Android 14+) mit dunklen Neon-Kacheln für Uhrzeit, Wetter, Akku, Kalender, Familien-Countdown, Health Connect und einen optionalen Moonraker-kompatiblen 3D-Drucker. Alle persönlichen Angaben werden lokal auf dem Gerät eingerichtet.

## Einrichtung
1. APK aus dem erfolgreichen Actions-Lauf herunterladen, entpacken und auf Android installieren.
2. App „Mein Dashboard“ öffnen und die gewünschten Berechtigungen für Kalender und Health Connect erteilen.
3. In Samsung Health den Datenaustausch mit Health Connect für Schritte und Gewicht aktivieren.
4. Name, Familienbezeichnung, Kalenderkennung und optionale Ziele in der App einstellen.
5. Optional Wetter aktivieren und Ortskoordinaten eintragen. Drucker-Fortschritt benötigt einen erreichbaren Moonraker-Endpunkt im eigenen WLAN; sonst öffnet die Kachel Creality Cloud.
6. Speichern und Widget auf dem Startbildschirm hinzufügen. Das genaue Format hängt vom Launcher-Raster ab.

Die App speichert persönliche Daten ausschließlich lokal. Wetteranfragen und optionale lokale lesende Druckeranfragen werden separat eingerichtet. Keine Analyse-SDKs. Hintergrundaktualisierungen werden von Android geplant und können sich verzögern. Die Drucker-Kompatibilität ist abhängig von Modell, Firmware und lokaler Schnittstelle.

## Entwicklung
Android Gradle Plugin 8.7.3, Gradle 8.9, Java 17, Android SDK 35. GitHub Actions baut eine debug-signierte Test-APK.
