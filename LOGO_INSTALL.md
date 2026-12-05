# Установка логотипа Pax

В проекте логотип подключён непосредственно к launcher resources, а не просто хранится отдельной картинкой.

## Проверка исходников

В `app/src/main/AndroidManifest.xml` должны быть указаны:

```xml
android:icon="@mipmap/ic_launcher"
android:roundIcon="@mipmap/ic_launcher_round"
```

Adaptive icons Android 8+ находятся в `app/src/main/res/mipmap-anydpi-v26/` и используют:
- `@drawable/ic_launcher_background` — чёрный фон;
- `@drawable/ic_launcher_foreground` — прозрачный белый знак;
- `@drawable/ic_launcher_monochrome` — слой для themed icons.

Для Android 7.1 и старше подготовлены bitmap-иконки в пяти папках `mipmap-*`.

## Как проверить после сборки

1. В Android Studio открой именно корневую папку `Pax` (там, где `settings.gradle.kts`).
2. Убедись, что в Project view выбран именно этот проект и активен модуль `app`.
3. Выполни `Build > Clean Project`, затем `Build > Assemble Project` или `Build > Build APK(s)`.
4. Удали прежнюю версию Pax с телефона. Это важно: лаунчеры часто кэшируют старые иконки.
5. Установи именно свежий `app/build/outputs/apk/debug/app-debug.apk` из открытого проекта.
6. Если у приложения несколько копий/профилей, удали старую копию и установи APK в тот же профиль.

## Самый надёжный способ проверить установленный пакет

В терминале Android Studio с подключённым телефоном:

```bash
adb uninstall com.example.paxik
./gradlew :app:assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

На Windows PowerShell последняя команда такая же, а Gradle запускай через `gradlew.bat`.

Важно: один только `Pax_logo_preview.png` не управляет иконкой приложения. Её определяют ресурсы `mipmap` и значения `android:icon`/`android:roundIcon` в manifest.
