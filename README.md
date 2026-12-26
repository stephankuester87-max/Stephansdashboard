# Routine-Check
Ein einfaches, lokales Routineprotokoll für Android 8+. Nutzer erstellen eigene Einträge mit täglichen, wöchentlichen oder individuellen Wochentagen. Das Protokoll wird pro Datum gespeichert, ist korrigierbar und kann in der Wochenübersicht geprüft werden. Der Rhythmus ist eine frei eingetragene Dokumentation, keine Empfehlung. Änderungen am Rhythmus gelten ab dem Änderungsdatum.

Keine Internetberechtigung, keine Accounts und keine Analyse-SDKs. Alle Einträge verbleiben im privaten lokalen App-Speicher. Eine Deinstallation löscht sie.

Build: AGP 8.7.3, SDK 35, Gradle 8.9, Java 17. GitHub Actions erstellt eine unsignierte Release-APK, die anschließend lokal und außerhalb des Repositories mit einem dauerhaft gespeicherten privaten Schlüssel signiert wird. Die Version 2 verwendet eine getrennte Anwendungs-ID, damit sie neben der ursprünglichen Test-App installiert werden kann.

Das Startbildschirm-Widget zeigt die für heute geplanten Einträge und erlaubt das direkte Markieren und Korrigieren. Namen und Protokolle bleiben auf dem Gerät; das Widget zeigt sie auf dem Startbildschirm an.
