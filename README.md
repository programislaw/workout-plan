# Plan ćwiczeń – iPhone + Spring Boot

## Backend (`backend/`)
Java 17+, Spring Boot 3, H2 (plik `backend/data/`). Katalog 24 ćwiczeń siłowych ładuje się przy pierwszym starcie.

```
cd backend
mvn spring-boot:run     # http://localhost:8080
mvn test
```
(Maven musi działać na JDK 17+; tu `JAVA_HOME` wskazuje JDK 8, więc ustaw go na `C:\Program Files\Java\jdk-21`.)

| Metoda | Ścieżka | Opis |
|---|---|---|
| GET | `/api/days` | 7 dni + liczba ćwiczeń |
| GET | `/api/days/{MONDAY..SUNDAY}/entries` | ćwiczenia dnia |
| POST | `/api/days/{day}/entries` | `{exerciseId, sets, reps, weightKg}` |
| DELETE | `/api/entries/{id}` | usuń ćwiczenie z planu |
| GET | `/api/exercises` | katalog ćwiczeń (ikona, nazwa, partia) |

## Frontend React (`web/`, React 19.0.0, Vite 6, TypeScript 5.7)
```
cd web
npm install
npm run dev     # http://localhost:5173 (proxy /api -> localhost:8080)
```
Te same ekrany co w iOS: dni z licznikiem → ćwiczenia dnia (usuwanie) → „Dodaj” z katalogu (wyszukiwarka, serie, powtórzenia, ciężar).

## Aplikacja iOS (`ios/`, SwiftUI, iOS 16+)
Wymaga Maca z Xcode (budowanie na Windows nie jest możliwe).

```
brew install xcodegen
cd ios && xcodegen      # generuje WorkoutPlan.xcodeproj
open WorkoutPlan.xcodeproj
```
Albo: nowy projekt iOS App w Xcode (SwiftUI) i wrzuć pliki z `ios/WorkoutPlan/`; w Info.plist dodaj `NSAppTransportSecurity → NSAllowsLocalNetworking = YES`.

Adres serwera: `APIConfig.baseURL` w `APIClient.swift`. Symulator: `localhost`; prawdziwy iPhone: IP komputera w tej samej sieci Wi‑Fi (np. `http://192.168.1.10:8080/api`).

Ekrany: lista dni z licznikiem → lista ćwiczeń dnia (ikona, nazwa, serie × powtórzenia, ciężar; przesunięcie = usuń) → „+” = wybór z katalogu (wyszukiwarka, grupy mięśniowe) i podanie serii, powtórzeń i ciężaru.
