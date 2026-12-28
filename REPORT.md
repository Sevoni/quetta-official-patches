# Quetta Browser 2.2.8 — Morphe patches

Target: `net.quetta.browser.official`, version `2.2.8` (versionCode `1560327`), `arm64-v8a`, minSdk 29.

## Готовые файлы

| Файл | Что это |
|---|---|
| `quetta-patches-1.0.0.mpp` | Собранный бандл патчей (его добавляют в Morphe Manager / Morphe Desktop) |
| `QuettaBrowser-2.2.8-156032-arm64-v8a-patched.apk` | Исходный APK, пропатченный всеми 8 патчами через Morphe Desktop CLI 2.9.0, подписан (v2), zipaligned. Package: `net.quetta.browser.clone` — ставится рядом с обычной Quetta |
| `signing/` | Сохранённый ключ подписи (`morphe.keystore`), сертификат (`morphe-cert.pem`) и инструкция `README.md` — чтобы будущие обновления клона ставились поверх без потери данных |
| `patches/`, `extensions/` | Исходники патчей (Kotlin) и extension (Java) |
| `README.md`, `PATCHES.md`, `RELEASE.md` | Описание репозитория, список патчей и чек-лист релиза на GitHub / Morphe |

## Патчи (все включены по умолчанию)

### 1. Remove splash logo
* Тема `ChromeTabbedActivity` (`0x7f1504b7` → … → `0x7f1504bd` в values-v31/v33) задаёт `android:windowSplashScreenAnimatedIcon` = drawable `0x7f0903c9`.
* Этот drawable состоит из двух файлов: `res/BBG` (xhdpi, 384×384, webp) и `res/gP8` (xxhdpi, 576×576, webp) — красная «Q» Quetta.
* Патч подменяет оба файла на полностью прозрачные lossless WebP того же размера (34 и 58 байт). На Android 12+ при запуске остаётся только фон сплэша без логотипа.
* Логотип на стартовой странице (настройка «Show Quetta logo», `cloakShowQuettaLogo`) не трогался — он отключается штатным переключателем в настройках стартовой страницы.

### 2. Remove trackers and analytics
Отключены все найденные контуры сбора/отправки данных:
* **Своя аналитика Quetta (Mixpanel через `bcp.quetta.net` + зеркало в Firebase)** и **отчётность о сбоях (Sentry `online-sentry.quetta.work` + Firebase Crashlytics)**:
  * `ht.a(Context)` — три `getBoolean("cloak_report_crash_enable"/"cloak_report_daily_enable"/"cloak_report_analytics_enable", true)` принудительно обнуляются → `r15.b=false`, `r15.d=false`, `r15.e=false`, `nx4.e(false)`; `gt.run()` больше не инициализирует Firebase-проект Quetta (`nx4.c` остаётся `null`).
  * `pn1.b(Context)` → всегда `false` (гейт crash-репортинга).
  * `sm4.a(Context)` и `sm4.b(Throwable)` → no-op (Sentry/Crashlytics-репортер не стартует и не отправляет исключения).
  * `org.chromium.cloak.crash.a.f(...)` → no-op (конструктор краш-репортера).
  * `MinidumpUploadServiceImpl.f()` и `a(Intent)`, `ChromeMinidumpUploadJobService.onStartJob/onStopJob` → no-op/`false` (загрузка нативных minidump в Sentry не планируется и не выполняется).
  * `xlf.c/d/e/f/g` → no-op (Java-гистограммы Chromium UMA больше не пишутся).
* **Манифест**:
  * добавлены/выставлены флаги `firebase_analytics_collection_deactivated=true`, `firebase_analytics_collection_enabled=false`, `google_analytics_adid_collection_enabled=false`, `firebase_crashlytics_collection_enabled=false`, `firebase_sessions_enabled=false`;
  * удалены компоненты `com.google.firebase.iid.FirebaseInstanceIdReceiver`, `com.google.firebase.messaging.FirebaseMessagingService`, `com.google.android.gms.measurement.AppMeasurementReceiver/Service/JobService`.
  * `ComponentDiscoveryService` и сервисы `datatransport` намеренно оставлены: они нужны Chromium-хелперу `FcmBridge` (создаёт фиктивный FirebaseApp `ChromeFcmApp` с конфигом `unused-project-id`), а без них этот путь мог бы упасть. Реальной аналитики/краш-репортинга через них нет: Firebase не инициализируется, флаги сбора выставлены в false.

### 3. Remove debug info
* `DevToolsServer.a()` → no-op: `N.VJZZ` (включение remote debugging / DevTools-сервера) больше не вызывается.
* `DevToolsServer.checkDebugPermission(II)` → `false`.
* `DevToolsActivity.launchDevToolsActivity(WebContents)` → no-op.
* `com.safebrowser.cloak.dev.DevActivity.o2()` → сразу `finish()` (скрытый экран разработчика закрывается, не строит UI).
* Из манифеста удалено разрешение `net.quetta.browser.official.permission.DEBUG` («Debug web pages»).

### 4. Disable player brightness/volume swipes
Затронуты оба встроенных плеера:
* **Полноэкранный плеер поверх веб-видео** (`FullscreenGestureLayout` + `cka`): в `cka.onScroll` вертикальные жесты записывали в `FullscreenGestureLayout.e0` значения `1` (яркость) и `2` (громкость). Теперь они пишут `0` (жест не распознан), горизонтальная перемотка (`3`) не тронута.
* **Нативный ExoPlayer-плеер** (`QuettaVideoPlayActivity` / `LocalVideoPlayActivity`, `yfq` + `wee`/`xee`): в `wee.onScroll` `vee.BRIGHTNESS` и `vee.VOLUME` заменены на `vee.NONE`; `vee.PROGRESS` (горизонтальная перемотка) не тронут.

### 5. Accumulate double-tap seek
* В обоих плеерах даблтап по левой/правой трети по-прежнему перематывает на ±10 c (`videoInterface.fastSeekByTime(±10)` в веб-плеере, `kgq.h()/g()` → ExoPlayer `e99` ±10 000 мс в нативном). Это сохраняет накопление позиции (10 + 10 + 10 = 30 c от начала серии).
* Вместо штатной статичной иконки «10» (`FastSeekWrapperView.a()/b()`) оба `onDoubleTap` вызывают `app.quetta.extension.SeekGesturePatch.onDoubleTap(view, ±1)`.
* Логика extension:
  * одинаковое направление и пауза между даблтапами ≤ **1000 мс** → счётчик увеличивается: показывается `+10 с`, `+20 с`, `+30 с`, …;
  * пауза > 1000 мс или смена направления → счёт начинается заново с 10;
  * 1000 мс выбраны не случайно: ровно столько (1 c) штатный `FastSeekWrapperView` держал свою иконку на экране.
* Индикатор — собственный TextView-«пилюля» (`▶▶ +20 с` / `◀◀ −20 с`) поверх контента активности: полупрозрачный фон `#4D000000` (30% чёрного), белый жирный текст 16sp, скругление 20dp. Расположение: по вертикальному центру экрана, центр таблетки на 75% ширины при перемотке вперёд и на 25% при перемотке назад. Скрывается через 1 c; не кликабельный, фокус не забирает.

### 7. Remove rate us popup
* Автоматический попап «Enjoy Quetta? / Could you support us with a 5-star rating? It would help us a lot!» показывается на стартовой странице из `m25.b(Context, g25)` (вызывается из обоих вариантов NTP: `c25.q()` и `bz4.q()`). Флаг показа `cloakNeedShowRateUsDialogSwitch` выставляется в `q75.f()` из меню видео/файлов (`djq`, `cp4`), а `q75.c()` проверяет кулдаун и `CloakRateCount`.
* Патч делает `m25.b(...)` no-op (`return-void` в начале) — попап больше никогда не показывается.
* Ручной пункт «Rate Us» в настройках (`l75` — экран оценки со звёздами, Play In-App Review, переход в Play Store) не тронут — он открывается только по нажатию пользователя.

### 8. Remove default browser promo from menu
* Настоящее меню «трёх точек» в Quetta — это нижний Cloak-лист (`ld5`, layout `0x7f0e01cd`). В нём над списком пунктов показывается плашка «Set Quetta As Default Browser» (`R.id.setAsDefaultBrowser` = `0x7f0111cc`, текст `0x7f140bf6`) с иконкой; её видимость выставляется в `ld5.onViewCreated` после проверки `a2l.a(context, z) == z1l.NOT_DEFAULT` (на веб-страницах, пока Quetta не браузер по умолчанию).
* В `ld5.onViewCreated` ветка «показывать» делает `const/4 v4, 0x0; goto :setVisibility` и перепрыгивает всё, что вставлено перед `setVisibility`. Патч заменяет этот `const/4 v4, 0x0` на `const/16 v4, 0x8` (GONE); вторая ветка уже содержит `const/16 v4, 0x8`. Теперь обе ветки передают в `setVisibility` значение 8 — плашка скрыта всегда, а разделитель над ней остаётся (следующая проверка `getVisibility()` видит 8 и показывает разделитель).
* Дополнительно в Chromium-меню (`ibo.g()`) есть отдельная строка «Make Quetta default» с иконкой (`ibo.N()`, `0x7f141206`), показываемая под условием `ibo.Z()`; патч также делает `ibo.Z()` всегда `false`.
* Строка «Set Quetta As Default Browser» в настройках (`defaultBrowser` в layout `0x7f0e0159`, `td5`/`ae5`) и другие места не затронуты.

### 6. Clone app
* Меняет `package` в манифесте на `net.quetta.browser.clone` (настраивается опцией `packageName`, по умолчанию `net.quetta.browser.clone`). Патчер вместе с манифестом переименовывает пакет и в `resources.arsc` (`Package name=net.quetta.browser.clone`).
* Имя в лаунчере и `versionCode` остаются штатными: `Quetta` и `1560327`.
* Вместе с пакетом переименовываются:
  * объявленные приложением разрешения (`permission.*`, `TOS_ACKED`, `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`) и соответствующие `<uses-permission>`;
  * ссылки на эти разрешения в компонентах (`android:permission` у 52 process-сервисов Chromium и т.п.);
  * `android:authorities` всех 10 провайдеров (12 authority-значений, включая `ChromeBrowserProvider;browser;` и остальные);
  * `android:taskAffinity` (`…ChromeTabbedActivity2`).
* Код Chromium/Quetta в основном строит authorities/разрешения из `Context.getPackageName()`, поэтому переименование манифеста согласовано с рантаймом. Единственная строковая константа со старым пакетом в dex — `net.quetta.browser.official@2.2.8+1560327` в `ChromeMinidumpUploadJobService` (этот сервис отключён патчем аналитики).
* Установка: клон ставится отдельным приложением рядом с оригиналом; профиль у него свой (закладки, входы, настройки не общие с обычной Quetta). Штатное самообновление клона, скорее всего, не сработает (другая подпись/пакет) — это ожидаемо для клона.
* Если нужно несколько клонов — задайте разные значения опции `packageName` при патчинге.

## Проверка

В окружении сборки нет подключённого устройства/эмулятора, поэтому полная **runtime-проверка не выполнялась**. Что проверено:

* **static**: проект собирается (`gradlew :patches:generatePatchesList :patches:buildAndroid`, `checkAndroidApi`/AnimalSniffer проходит); все патчи компилируются, extension собирается в `extension.mpe`.
* **packaging**:
  * Morphe Desktop CLI 2.9.0 с `--validate`: `success=true`, `appliedPatches` = все 8, `failedPatches=[]`, `PATCHING/REBUILDING/SIGNING` — success.
  * Клон: `manifest package = net.quetta.browser.clone`, `versionCode = 1560327`, `application-label = Quetta`, `resources.arsc Package name = net.quetta.browser.clone`, вхождений `net.quetta.browser.official` в манифесте — 0; все 5 permission-деклараций, 52 ссылки `android:permission`, 12 authorities и taskAffinity переименованы.
  * `apksigner verify` — OK (APK Signature Scheme v2), `zipalign -c -P 16 4` — OK, `aapt2 dump badging` — манифест читается.
  * `res/BBG` и `res/gP8` в выходном APK — webp 384×384 и 576×576, все каналы RGBA = 0 (полностью прозрачные).
  * Манифест: `permission.DEBUG` отсутствует; 5 tracker-компонентов удалены; 5 meta-data флагов на месте.
  * DEX (`work/verify_dex.py`, 0 ошибок): `cka.onScroll` пишет `0` в `e0` для вертикальных веток и `3` для горизонтальной; `cka.onDoubleTap` и `wee.onDoubleTap` вызывают `SeekGesturePatch.onDoubleTap` с `-1`/`+1` вместо `FastSeekWrapperView.a()/b()`; `wee.onScroll` больше не читает `BRIGHTNESS`/`VOLUME` (2×`NONE`, `PROGRESS` на месте); `ht.a` обнуляет 3 результата `getBoolean`; `pn1.b` возвращает `false`; `sm4.a/b`, `crash.a.f`, `MinidumpUploadServiceImpl.f/a`, `xlf.c/d/e/f/g`, `DevToolsServer.a`, `launchDevToolsActivity` начинаются с `return-void`; `onStartJob/onStopJob/checkDebugPermission` возвращают `false`; `DevActivity.o2` вызывает `finish()`; `ld5.onViewCreated` в обеих ветках перед `setVisibility` плашки `setAsDefaultBrowser` содержит `const/16 v4, 0x8` (2×GONE, `const/4 v4, 0` нет); `ibo.Z` возвращает `false`; класс `app.quetta.extension.SeekGesturePatch` присутствует в `classes4.dex`.
* **runtime**: на устройстве пользователя подтверждено, что в сборке с `versionCode 1560327` плашка «Установить Quetta в качестве браузера по умолчанию» в меню «трёх точек» исчезла. Остальные патчи на устройстве не проверялись в этом окружении; что стоит проверить: запуск (нет логотипа), настройки → «Help Improve Quetta» (переключатели теперь ни на что не влияют), строка «Set Quetta As Default Browser» в настройках осталась, двойные тапы в обоих плеерах (счётчик 10→20→30 и сброс через ~1 c), вертикальные свайпы в плеерах (яркость/громкость не меняются), `chrome://inspect`/`adb` (отладка не включается).

## Пересборка

```powershell
$env:ANDROID_HOME='C:\Android\Sdk'
.\gradlew.bat :patches:generatePatchesList :patches:buildAndroid
# результат: patches/build/libs/patches-1.0.0.mpp

java -Xmx5g -jar work\tools\morphe-desktop-2.9.0-all.jar patch `
  QuettaBrowser-2.2.8-156032-arm64-v8a.apk `
  -p patches\build\libs\patches-1.0.0.mpp `
  -o work\out\quetta-patched.apk --validate `
  --keystore=signing\morphe.keystore --keystore-entry-alias=morphe `
  --keystore-password=<пароль из signing\README.md> --keystore-entry-password=<пароль из signing\README.md>
```

Ключ подписи и его параметры сохранены в `signing/` (см. `signing/README.md`) — всегда используй его,
чтобы новые сборки ставились поверх уже установленного клона.
