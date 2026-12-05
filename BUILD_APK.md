# Как собрать APK Pax

В архиве проект находится в папке `Pax/`. Открывать нужно именно эту папку — ту, в которой лежат `settings.gradle.kts`, `build.gradle.kts` и `gradlew`.

## 1. Подготовить Android Studio

1. Установи актуальную стабильную Android Studio, поддерживающую Android Gradle Plugin 9.3.
2. Распакуй архив проекта в удобную папку.
3. В Android Studio выбери **Open** и укажи папку `Pax/`.
4. Открой **Tools → SDK Manager** и установи **Android SDK Platform 37**. Если Android Studio предложит установить необходимые Build Tools, согласись.
5. Открой **File → Settings → Build, Execution, Deployment → Build Tools → Gradle** (на macOS: Android Studio → Settings) и выбери **Gradle JDK 17**. Можно использовать Embedded JDK Android Studio, если он версии 17.
6. Нажми **Sync Project with Gradle Files** и дождись завершения синхронизации. Для первой синхронизации нужен интернет: Gradle Wrapper использует Gradle 9.5.0, а проект загружает плагины и зависимости.

Проект уже содержит `gradlew`, `gradlew.bat` и `gradle/wrapper/gradle-wrapper.properties`; вручную менять версию Gradle не нужно.

## 2. Быстро собрать APK для установки на телефон

1. В Android Studio открой меню **Build**.
2. Выбери **Build Bundle(s) / APK(s) → Build APK(s)**. В некоторых версиях Android Studio пункт может называться **Generate Bundle(s) / APK(s) → Generate APK(s)**.
3. Дождись сообщения об успешной сборке и нажми **Locate** в уведомлении.
4. Готовый debug APK находится по пути:

   `app/build/outputs/apk/debug/app-debug.apk`

Этот APK подписывается debug-ключом Android Studio и подходит для установки и тестирования на собственном устройстве. Не используй его как релизный APK для публикации.

### Установка на телефон

1. Передай `app-debug.apk` на телефон (USB, облако или мессенджер).
2. Открой APK через приложение «Файлы».
3. Android может попросить разрешить установку приложений из этого источника. Разреши её для приложения, которым открываешь APK, и повтори установку.

## 3. Собрать подписанный Release APK

1. Выбери **Build → Generate Signed Bundle / APK**.
2. Выбери **APK** и нажми **Next**.
3. В поле **Module** выбери `app`.
4. В блоке **Key store path** нажми **Create new**, если у тебя ещё нет ключа подписи.
5. Создай keystore и заполни путь, пароли, Key alias и срок действия. Сохрани файл keystore и пароли в надёжном месте.
6. Нажми **Next**, выбери вариант **release** и заверши мастер кнопкой **Create** или **Finish**.
7. После сборки Android Studio покажет уведомление с кнопкой **Locate**. Обычно APK находится здесь:

   `app/build/outputs/apk/release/`

**Важно:** не теряй keystore и пароли. Обновление уже установленного release-приложения должно быть подписано тем же ключом. Без прежнего ключа Android не установит новую сборку поверх старой как обычное обновление.

## 4. Сборка из терминала (необязательно)

Из корневой папки `Pax/` выполни:

Linux / macOS:

```bash
./gradlew :app:assembleDebug
```

Windows PowerShell / CMD:

```bat
gradlew.bat :app:assembleDebug
```

Результат появится в `app/build/outputs/apk/debug/app-debug.apk`.

Для release-варианта без настроенной подписи можно выполнить `:app:assembleRelease`, но полученный APK может быть неподписанным. Для установки и распространения используй мастер **Generate Signed Bundle / APK**.


## 5. Если на телефоне осталась старая иконка

Проверь, что launcher resources из `app/src/main/res` заменены логотипом, а старый шаблонный файл `drawable/ic_launcher_foreground.xml` удалён. Затем выполни `Build → Clean Project`, `Build → Rebuild Project`, удали старую Pax с телефона и установи новый APK. Подробные пути есть в `LOGO_INSTALL.md`.
