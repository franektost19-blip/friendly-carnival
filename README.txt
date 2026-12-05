Reelcraft - mod Fabric 1.21.4
X = start nagrywania, Prawy Alt = stop, F8 = menu (FPS, rozdzielczosc, folder z nagraniami).
Powiadomienia pojawiaja sie w prawym dolnym rogu. Plik MP4 laduje w .minecraft/videos/.
Ustawienia zapisuja sie w .minecraft/config/reelcraft.properties.
Nagrywanie zaczyna sie ~2 s po wcisnieciu X, zeby powiadomienie nie wpadlo do wideo.

Budowanie:
1. Zainstaluj JDK 21.
2. Wejdz na https://fabricmc.net/develop/template/ , wygeneruj projekt dla 1.21.4
   i skopiuj z niego pliki gradlew, gradlew.bat oraz folder gradle/ do tego folderu.
3. W tym folderze: ./gradlew build   (Windows: gradlew build)
4. Gotowy mod: build/libs/reelcraft-1.2.0.jar -> do .minecraft/mods/ (razem z Fabric Loader i Fabric API).
