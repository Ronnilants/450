# M450 – Automation Testing

Quelle: [UEBUNGEN.md](https://gitlab.com/ch-tbz-it/Stud/m450/m450/-/blob/main/Unterlagen/automation-testing/UEBUNGEN.md)

Projekt: [`spring-boot-angular-basic/`](spring-boot-angular-basic) – Spring-Boot-Backend (Port 8081) und Angular-Frontend (Port 4200) zum Verwalten von Studenten.

## Applikation starten

Voraussetzungen: Java 17+, [Node.js](https://nodejs.org/) 18 oder 20, Google Chrome.

```bash
# 1. Backend (Terminal 1)
cd automation-testing/spring-boot-angular-basic
./mvnw spring-boot:run              # Windows: mvnw.cmd spring-boot:run

# 2. Frontend (Terminal 2)
cd automation-testing/spring-boot-angular-basic/src/main/js/my-app
npm install
npx ng serve
```

Danach im Browser: http://localhost:4200

---

## Übung 1 – REST-Schnittstelle automatisiert testen

**Tool:** [REST Assured](https://rest-assured.io/), eine Java-Bibliothek, mit der man HTTP-Requests schreiben und die Antworten prüfen kann.
Läuft zusammen mit JUnit, also automatisch bei jedem `mvn test`, z.B. in einer CI-Pipeline.

Test: [`StudentApiTest.java`](spring-boot-angular-basic/src/test/java/ch/tbz/m450/testing/tools/StudentApiTest.java)

| Test | Request | Prüfung |
|---|---|---|
| `getStudentsReturnsStartData` | `GET /students` | Status 200, JSON enthält die 5 Start-Studenten |
| `addStudentAndFindItInList` | `POST /students`, dann `GET /students` | Neuer Student ist in der Liste, E-Mail stimmt |
| `unknownUrlReturns404` | `GET /gibtsnicht` | Status 404 |

```java
given()
    .contentType(ContentType.JSON)
    .body("{\"name\": \"Testuser\", \"email\": \"testuser@tbz.ch\"}")
.when()
    .post("/students")
.then()
    .statusCode(200);
```

Spring Boot startet für den Test das Backend selbst auf einem freien Port, man muss vorher nichts starten.

```bash
./mvnw test -Dtest=StudentApiTest
```
Resultat: **3 Tests, 0 Fehler**

---

## Übung 2 – End-to-End-Test im Browser

**Tool:** [Selenium WebDriver](https://www.selenium.dev/) (Java). Selenium öffnet Chrome, klickt sich durch das GUI wie ein
echter Benutzer und prüft, was angezeigt wird. Den passenden ChromeDriver lädt Selenium automatisch.

Test: [`StudentE2ETest.java`](spring-boot-angular-basic/src/test/java/ch/tbz/m450/testing/tools/StudentE2ETest.java)

| Test | Ablauf | Prüfung |
|---|---|---|
| `listShowsStudents` | Startseite → "List Students" klicken | Tabelle zeigt "Jonas" und "ann@tbz.ch" |
| `addStudentViaForm` | "Add Students" → Name + E-Mail eingeben → Submit | Wechsel zur Liste, neuer Student ist sichtbar |
| `submitButtonDisabledWhenFormEmpty` | Formular leer öffnen | Submit-Button ist deaktiviert |

**Ausführen** (Backend und Frontend müssen laufen, siehe oben):

```bash
./mvnw test -Dtest=StudentE2ETest                  # Chrome-Fenster öffnet sich sichtbar
./mvnw test -Dtest=StudentE2ETest -Dheadless=true  # ohne sichtbares Fenster
```
Resultat: **3 Tests, 0 Fehler**

Läuft das Frontend nicht, werden die E2E-Tests **übersprungen** statt rot. So bleibt ein normales `mvn test` grün.

---

## Übung 3 – Lasttest mit JMeter

**Tool:** [Apache JMeter](https://jmeter.apache.org/) (kostenlos, Java). Testplan: [`jmeter/student-lasttest.jmx`](jmeter/student-lasttest.jmx)

### Testplan

* **50 gleichzeitige Benutzer** (Thread Group), gestartet innerhalb von 10 Sekunden
* Jeder Benutzer macht **20 Durchläufe** mit je `GET /students` und `POST /students`
* Total **2000 Requests**, jede Antwort wird auf **Status 200** geprüft (Response Assertion)

### Ausführen

```bash
# Backend muss laufen
jmeter -n -t automation-testing/jmeter/student-lasttest.jmx -l resultate.csv -e -o report
```
`-n` = ohne GUI, `-l` = Resultate speichern, `-e -o report` = HTML-Report erstellen.
Man kann die `.jmx`-Datei auch im JMeter-GUI öffnen (`jmeter.bat`) und auf ▶ Start klicken.

### Resultat

| Request | Anzahl | Ø Antwortzeit | Min | Max | 90 % unter | Fehler |
|---|---:|---:|---:|---:|---:|---:|
| GET /students | 1000 | 4.5 ms | 2 ms | 36 ms | 7 ms | 0 % |
| POST /students | 1000 | 2.4 ms | 1 ms | 12 ms | 4 ms | 0 % |
| **Total** | **2000** | **3 ms** | | | | **0 %** |

Durchsatz: ca. **200 Requests pro Sekunde**.

**Fazit:** Das Backend hält diese Last problemlos aus. `GET` wird mit der Zeit etwas langsamer, weil durch die
vielen `POST`s immer mehr Studenten in der Liste sind (über 1000) und alle bei jedem Aufruf zurückgegeben werden.
Bei sehr vielen Daten müsste man eine **Paginierung** einbauen.

### Funktionen von JMeter (Zusammenfassung)

| Funktion | Beschreibung |
|---|---|
| **Thread Group** | Simuliert Benutzer: Anzahl, Startzeit (Ramp-Up), Anzahl Durchläufe |
| **Sampler** | Der Request selbst, z.B. HTTP, JDBC (Datenbank), FTP, JMS |
| **Config Elements** | Gemeinsame Einstellungen, z.B. HTTP Request Defaults (Host/Port), Header Manager, CSV-Testdaten |
| **Assertions** | Prüfen die Antwort: Statuscode, Text, JSON-Pfad, Antwortzeit |
| **Listener** | Resultate anzeigen: Summary Report, View Results Tree, Graphen |
| **Timer** | Wartezeit zwischen Requests, damit es realistischer ist |
| **HTML-Report** | Fertiger Report mit Diagrammen (`-e -o`) |
| **CLI-Modus** | Ohne GUI ausführen (`-n`), geeignet für CI-Pipelines und grosse Lasten |

Lasttest-Arten mit JMeter: **Load Test** (normale erwartete Last), **Stress Test** (Last erhöhen, bis das System
versagt), **Spike Test** (plötzliche Lastspitze).

---

## Übersicht: verwendete Tools

| Übung | Tool | Testart | Automatisiert |
|---|---|---|---|
| 1 | REST Assured + JUnit | Funktionaler API-Test (Integration) | ✅ `mvn test` |
| 2 | Selenium + JUnit | End-to-End-Test im Browser | ✅ `mvn test` |
| 3 | JMeter | Nicht-funktionaler Lasttest | ✅ CLI |
