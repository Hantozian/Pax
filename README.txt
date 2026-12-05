Это установщик launcher icon Pax, а не просто набор PNG. Он копирует ресурсы в правильные каталоги, удаляет старый vector foreground с тем же именем и меняет только атрибуты icon/roundIcon в AndroidManifest.xml (остальное содержимое манифеста сохраняется).

WINDOWS (PowerShell):
  Set-ExecutionPolicy -Scope Process Bypass
  .\install_logo.ps1 -ProjectRoot "C:\path\to\Pax"

LINUX / macOS:
  chmod +x ./install_logo.sh
  ./install_logo.sh /path/to/Pax

После установки в Android Studio проверь:
  app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml
  app/src/main/res/drawable-nodpi/ic_launcher_foreground.png
  app/src/main/AndroidManifest.xml: android:icon="@mipmap/ic_launcher"

Затем Build > Clean Project, Build > Build APK(s). Удали старую установленную версию Pax и установи именно свежий app/build/outputs/apk/debug/app-debug.apk. Если иконка всё ещё старая, перезапусти launcher/телефон: лаунчеры кэшируют значки.
