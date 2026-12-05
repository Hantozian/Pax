# Логотип Pax

Логотип уже подключён к ресурсам приложения. Используется Adaptive Icon для Android 8+ и bitmap-иконки для старых версий Android.

## Что подключено

- `AndroidManifest.xml`: `android:icon="@mipmap/ic_launcher"` и `android:roundIcon="@mipmap/ic_launcher_round"`.
- `mipmap-anydpi-v26/`: adaptive icon с прозрачным белым знаком, чёрным фоном и monochrome-слоем для тематических иконок Android.
- `mipmap-*`: готовые чёрные bitmap-иконки для разных плотностей экрана.

## Установка

1. Открой в Android Studio корневую папку `Pax` — ту, где находится `settings.gradle.kts`.
2. Выполни `Build > Clean Project`.
3. Выполни `Build > Build Bundle(s) / APK(s) > Build APK(s)`.
4. Удали старую установленную версию Pax с телефона.
5. Установи новый `app/build/outputs/apk/debug/app-debug.apk`.

Если используешь терминал из корня проекта:

```bash
./gradlew --stop
./gradlew clean :app:assembleDebug
adb uninstall com.example.paxik
adb install app/build/outputs/apk/debug/app-debug.apk
```

Скрипт `./install_logo.sh .` теперь безопасно проверяет и исправляет ссылки на launcher resources. Он не копирует папку `res` саму в себя.
