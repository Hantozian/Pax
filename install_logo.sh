#!/usr/bin/env bash
set -euo pipefail
ROOT="${1:-.}"
ROOT="$(cd "$ROOT" && pwd)"
MANIFEST="$ROOT/app/src/main/AndroidManifest.xml"
RES="$ROOT/app/src/main/res"
if [[ ! -f "$ROOT/settings.gradle.kts" || ! -f "$MANIFEST" ]]; then
  echo "Ошибка: укажи корень проекта Pax (папка с settings.gradle.kts)." >&2
  exit 1
fi
for file in \
  "$RES/mipmap-anydpi-v26/ic_launcher.xml" \
  "$RES/mipmap-anydpi-v26/ic_launcher_round.xml" \
  "$RES/drawable-nodpi/ic_launcher_foreground.png" \
  "$RES/drawable-nodpi/ic_launcher_monochrome.png" \
  "$RES/drawable/ic_launcher_background.xml"; do
  [[ -f "$file" ]] || { echo "Не найден ресурс логотипа: $file" >&2; exit 1; }
done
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
python3 - "$RES" <<'PYCODE'
from pathlib import Path
import sys
r=Path(sys.argv[1])
for name in ('ic_launcher.xml','ic_launcher_round.xml'):
    p=r/'mipmap-anydpi-v26'/name
    s=p.read_text(encoding='utf-8')
    s=s.replace('@mipmap/ic_launcher_foreground','@drawable/ic_launcher_foreground')
    s=s.replace('@mipmap/ic_launcher_monochrome','@drawable/ic_launcher_monochrome')
    p.write_text(s,encoding='utf-8')
PYCODE
echo "Логотип Pax проверен: Adaptive Icon, фон и Manifest настроены."
echo "Теперь собери новый APK и переустанови приложение, удалив старую версию."
