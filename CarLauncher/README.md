# Car Launcher (PCM-stílusú, angol nyelvű)

Egyszerű, könnyű Android launcher 1024×600-as fejegységekre (Skoda Octavia II, Raise-PQ / Q92 típus).
Sötét, gyári jellegű felület, narancs kiemeléssel. Nincs benne animáció és elmosás, hogy a 4× Cortex-A7
processzoron se akadozzon. A gyári launchert nem törli, bármikor vissza lehet váltani rá.

## 1. Az APK elkészítése (Android Studio nélkül)

1. Készíts egy ingyenes fiókot a github.com oldalon.
2. Hozz létre egy új, **privát** tárolót (New repository), például `car-launcher` néven.
3. Töltsd fel ennek a mappának **a teljes tartalmát** (Add file → Upload files). A `.github` mappának is
   fel kell kerülnie. Ha a böngésző nem engedi a rejtett mappát, használd a GitHub Desktop programot.
4. A tároló tetején nyisd meg az **Actions** fület. A "Build APK" magától elindul, kb. 3–5 percig tart.
5. Ha lefutott (zöld pipa), kattints a futásra, és alul az **Artifacts** alatt töltsd le a
   `CarLauncher-apk` fájlt. Ez egy zip, benne van az `app-release.apk`.

Ha piros X jelenik meg, nyisd meg a hibás lépést, másold ki a hibaüzenetet, és küldd el, kijavítom.

**Android Studióval:** nyisd meg a mappát (File → Open), várd meg a szinkront, aztán
Build → Build APK(s). Az APK az `app/build/outputs/apk/release/` mappába kerül.

## 2. Telepítés a fejegységre

1. Másold az `app-release.apk` fájlt egy pendrive-ra, és dugd a fejegységbe.
2. A gyári fájlkezelővel nyisd meg és telepítsd. Ha kéri, engedélyezd az ismeretlen forrásból való telepítést.
3. Telepítés után nyomd meg a gyári **Home** gombot. Az Android megkérdezi, melyik launchert használja:
   válaszd a **Car Launcher**t, és ha van, a **Mindig** lehetőséget.

## 3. Visszaváltás a gyári launcherre

Beállítások → Alkalmazások → Alapértelmezett alkalmazások → Kezdőképernyő (Home app), itt válaszd vissza a gyárit.
Vagy töröld az alapértelmezettséget a Car Launcher alkalmazás adatai alatt (Alapértelmezések törlése).

## 4. Használat

- **Csempék:** a kezdőképernyő két oldalból áll (balra-jobbra húzással vagy a nyilakkal lapozhatsz).
- **Az első indításnál** a csempék a gyári appokat a **nevük** alapján keresik meg (pl. a "Radio" csempe egy
  "radio" nevű appot). Ha egy csempe halvány, vagy rossz appot nyit meg, **nyomd hosszan**, és válaszd ki
  a listából a megfelelő appot. A választás megmarad.
- **Apps:** az összes telepített alkalmazás, a gyáriak is.
- **Alsó sor:** Car, hang le/fel, előző/lejátszás/következő, és a kijelző elsötétítése (érintésre visszajön).
  A hangerő és a zenevezérlés a telefon/zenelejátszó felé megy. Ha a hangerő a MCU-n keresztül működik, és
  ez a gomb nem hat rá, a gyári gombokat használd.

## 5. Testreszabás

- Színek: `app/src/main/java/com/carlauncher/pcm/Theme.kt` (a narancs kiemelés a `ACCENT`).
- Felső sáv ki/be: `Config.SHOW_TOP_BAR` ugyanebben a fájlban.
- Csempék és a keresőszavaik: `Tiles.kt`.
