# Vattenpass — by DaNy Apps

Ett vattenpass i fickan, med ett **tak-läge** för proffs. Rund libell + exakt vinkel i grader, procent och förhållande (1:x). Ingen reklam, ingen spårning, **ingen nätverksbehörighet**.

## Funktioner

- **Libell (vattenpass):** lägg telefonen på ytan → bubblan visar lutningen, grön när det är i våg.
- **Vinkel:** stor gradavläsning + procent lutning och förhållande (1:x) — som takläggare räknar.
- **Frys:** håll värdet när du inte kommer åt att läsa av på plats.
- **Nolla:** kalibrera bort sensorbias på en känt plan yta (håll knappen för att återställa).

## Tak-läge

Lägg telefonen platt mot takytan. Appen visar vilka taktäckningar som klarar den uppmätta lutningen:

| Taktäckning | Riktvärde minsta lutning |
|---|---|
| Takpapp / tätskikt (tvålags) | ~3° |
| Bandtäckt plåt (dubbelfals) | ~6° |
| Profilerad plåt (TRP) | ~8–14° |
| Betong- & falsat tegelpannor | ~14° (1:4) |
| Tegelpannor, ofalsat (vingtegel) | ~22° (1:2,5) |
| Asfaltshingel | ~15° |

> ⚠️ **Riktvärden för fältbruk.** Bindande minsta lutning står alltid i tillverkarens monteringsanvisning och gällande branschregler (t.ex. AMA Hus, tätskiktsgarantier). Kontrollera alltid mot dessa innan beslut.

## Så här installerar du

APK:n byggs automatiskt i molnet — du behöver inte Android Studio.

1. Öppna repots **Releases** → **Vattenpass (senaste bygget)**.
2. Ladda ner `vattenpass.apk` på telefonen.
3. Öppna filen → tillåt *"Installera okända appar"* → **Installera**.

## Bygga själv

```bash
./build.sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

## Teknik

- Kotlin + ViewBinding (Material 3), minSdk 26, targetSdk 35.
- `TYPE_GRAVITY` (fallback: lågpassfiltrerad accelerometer) → ytans lutning från horisontalplanet.
- `BubbleView`: Canvas-ritad rund libell.
- Noll behörigheter i manifestet. Ingen `INTERNET`.

*En app av **DaNy Apps** · [danyapps.se](https://danyapps.se)*
