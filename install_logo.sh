#!/usr/bin/env bash
set -euo pipefail
ROOT="${1:-.}"
ROOT="$(cd "$ROOT" && pwd)"
PATCH_DIR="$(cd "$(dirname "$0")" && pwd)"
MANIFEST="$ROOT/app/src/main/AndroidManifest.xml"
RES="$ROOT/app/src/main/res"
if [[ ! -f "$ROOT/settings.gradle.kts" || ! -f "$MANIFEST" ]]; then
  echo "Ошибка: укажи корень проекта Pax (папка с settings.gradle.kts)." >&2
  exit 1
fi
mkdir -p "$RES"
cp -R "$PATCH_DIR/app/src/main/res/." "$RES/"
# Удаляем шаблонный вектор с тем же resource name: он мог подменять PNG foreground.
rm -f "$RES/drawable/ic_launcher_foreground.xml"
python3 - "$MANIFEST" <<'PYCODE'
from pathlib import Path
import re, sys
p = Path(sys.argv[1])
s = p.read_text(encoding='utf-8')
for attr, value in (("icon", "@mipmap/ic_launcher"), ("roundIcon", "@mipmap/ic_launcher_round")):
    pattern = rf'android:{attr}\s*=\s*"[^"]*"'
    replacement = f'android:{attr}="{value}"'
    if re.search(pattern, s):
        s = re.sub(pattern, replacement, s, count=1)
    else:
        m = re.search(r'<application\b', s)
        if not m:
            raise SystemExit('В AndroidManifest.xml не найден тег <application>.')
        s = s[:m.end()] + f'\n        {replacement}' + s[m.end():]
p.write_text(s, encoding='utf-8')
PYCODE
echo "Логотип Pax установлен в launcher resources."
echo "Проверь android:icon и android:roundIcon в $MANIFEST."
echo "Теперь выполни Clean Project и Build APK(s), удали старое приложение и установи свежий APK."
