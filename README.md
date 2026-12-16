# Metro Keyboard

![Build Android and iOS](https://github.com/1metroharta/MetroKeyboard/actions/workflows/build.yml/badge.svg?branch=main)

<img src="docs/icon.png" width="150" alt="Иконка Metro Keyboard" align="right" />

Клавиатура для Android и iOS с красивым интерфейсом: **80 раскладок**, **12 тем** (6 бесплатных и 6 бонусных), офлайн-автозамена и награды за набор текста.

- Android: Kotlin, Jetpack Compose, собственный IME (`InputMethodService`).
- iOS: SwiftUI-приложение и расширение клавиатуры (`UIInputViewController`).
- Общие данные (раскладки, темы, словари) лежат в `shared/*.json` и встроены в оба приложения.

## Готовые файлы

| Платформа | Файл | Примечание |
|---|---|---|
| Android | [dist/MetroKeyboard-android.apk](dist/MetroKeyboard-android.apk) | Устанавливаемый APK, подписан отладочным ключом (sideload) |
| iOS | [dist/ios/MetroKeyboard-unsigned.ipa](dist/ios/MetroKeyboard-unsigned.ipa) | **Неподписанный** IPA из macOS CI. Перед установкой на iPhone его нужно подписать своим Apple ID / сертификатом |

> IPA нельзя собрать на Linux: для этого нужны macOS и Xcode. В репозитории лежит полностью готовый iOS-проект и GitHub Actions workflow `.github/workflows/build.yml`, который собирает неподписанный IPA на `macos-15` и коммитит его в `dist/ios/`. Для установки на реальный iPhone откройте `ios/MetroKeyboard.xcodeproj` в Xcode, выберите свою команду (Team) и запустите сборку на устройстве.

## Возможности

### Клавиатура
- **80 разных раскладок**: 34 латинские, 16 кириллических и 30 для других письменностей (греческий, иврит, арабский, персидский, урду, армянский, грузинский, хинди, бенгальский, тамильский, телугу, каннада, малаялам, тайский, лаосский, кхмерский, бирманский, амхарский, японская хирагана и катакана, корейская, китайский пиньинь, тибетский и другие).
- Переключение букв / цифр и символов, Shift и Caps Lock (тройное нажатие по Shift), автозаглавные буквы в начале предложения.
- Панель подсказок над клавишами.
- Поддержка раскладок из 3 и 4 рядов, динамический размер клавиш.
- Выбор раскладки сохраняется и применяется при следующем показе клавиатуры.

### Темы
- 6 бесплатных тем: Aurora, Daylight, Midnight, Mint Breeze, Sunset, Graphite.
- 6 бонусных тем: Neon Pulse, Sakura, Deep Ocean, Royal Gold, Cyber Grid, Galaxy.
- Темы меняют фон приложения, клавиши, подсказки, специальные клавиши и фон самой клавиатуры.
- Бонусные темы открываются автоматически при достижении обоих порогов.

| Тема | Символов | Замен слов |
|---|---:|---:|
| Neon Pulse | 150 | 3 |
| Sakura | 400 | 10 |
| Deep Ocean | 1 200 | 30 |
| Royal Gold | 3 000 | 70 |
| Cyber Grid | 6 000 | 150 |
| Galaxy | 12 000 | 300 |

### Награды и автозамена
- **Символы**: каждое нажатие буквы, цифры, знака или пробела в Metro Keyboard.
- **Замены слов**: автозамена по пробелу/знаку или нажатие на подсказку, если слово изменилось.
- Счётчики и открытые темы хранятся на устройстве (Android `SharedPreferences`, iOS App Group `group.com.metroharta.metrokeyboard`).
- Автозамену можно включить или выключить на главном экране.
- Встроенные словари: английский (328 слов + частые опечатки) и русский (251 слово + частые опечатки). Движок ищет опечатки на расстоянии 1–2 правок (включая перестановку соседних букв), сохраняет регистр и предлагает до 3 подсказок.
- Для остальных языков символы считаются, но автозамена не применяется: словарей для них нет.

### Выбор клавиатуры по умолчанию
- **Android**: на главном экране есть шаги «Включить в системе» и «Выбрать по умолчанию», поле для проверки набора и статус. Android не разрешает приложению переключить клавиатуру без пользователя, поэтому приложение открывает системные настройки и системное окно выбора. После подтверждения статус меняется на «Готово».
- **iOS**: Apple не даёт приложению включать клавиатуру или назначать её основной. В приложении есть пошаговая инструкция, кнопка открытия настроек и клавиша глобуса на самой клавиатуре для переключения.

## Установка

### Android
1. Скопируйте `dist/MetroKeyboard-android.apk` на телефон и откройте файл (разрешите установку из неизвестных источников).
2. Запустите **Metro Keyboard**.
3. Нажмите **Включить** и включите Metro Keyboard в списке клавиатур.
4. Вернитесь в приложение и нажмите **Выбрать** → выберите **Metro Keyboard** в системном окне.
5. Проверьте набор в поле «Проверка клавиатуры». Если поле не появилось сразу, перезапустите приложение.

APK подписан стандартным отладочным ключом Android. Для публикации в Google Play создайте собственный release-ключ и настройте `signingConfigs` в `android/app/build.gradle.kts`.

### iOS
Неподписанный IPA из `dist/ios/` не установится на iPhone напрямую. Вариант для устройства:

```bash
brew install xcodegen
cd ios
xcodegen generate
open MetroKeyboard.xcodeproj
```

В Xcode:
1. Выберите таргеты **MetroKeyboard** и **MetroKeyboardExtension** → Signing & Capabilities → выберите свою Team.
2. Замените bundle ID на свои (например, `com.yourname.metrokeyboard` и `com.yourname.metrokeyboard.extension`).
3. Добавьте App Group (например, `group.com.yourname.metrokeyboard`) в оба таргета и поменяйте `appGroupID` в `ios/Shared/Store.swift` и в обоих `.entitlements`.
4. Подключите iPhone, выберите его как устройство и нажмите Run.
5. На iPhone: **Настройки → Основные → Клавиатура → Клавиатуры → Новые клавиатуры → Metro Keyboard**.
6. В поле ввода нажмите и удерживайте значок глобуса и выберите **Metro Keyboard**. В списке клавиатур её можно перетащить на первое место.

Полное разрешение (Allow Full Access) не запрашивается: клавиатура не использует сеть и не читает буфер обмена.

## Сборка из исходников

### Android
Нужны JDK 17 и Android SDK с платформой 35 и build-tools 35.0.0.

```bash
cd android
./gradlew testDebugUnitTest assembleDebug
# APK: app/build/outputs/apk/debug/app-debug.apk
```

Или `tools/build_android.sh` — соберёт APK и скопирует его в `dist/MetroKeyboard-android.apk`.

### iOS (только macOS)
Нужны Xcode 15+ и XcodeGen.

```bash
cd ios
xcodegen generate
xcodebuild -project MetroKeyboard.xcodeproj -scheme MetroKeyboard \
  -configuration Release -destination 'generic/platform=iOS' -sdk iphoneos \
  -derivedDataPath build CODE_SIGNING_ALLOWED=NO build
```

Или `tools/build_ios.sh` для неподписанного IPA.

### Данные и иконки
```bash
python3 tools/generate_data.py     # shared/*.json + копии для Android/iOS
tools/sync_assets.sh               # только копирование JSON
python3 tools/generate_icons.py    # иконки (нужен Pillow)
```

## Структура репозитория

```
android/                 Android-приложение и IME
  app/src/main/java/com/metroharta/metrokeyboard/
    data/                модели, Repository, AppPrefs, Rewards
    core/Autocorrect.kt  движок автозамены
    ime/                 MetroInputMethodService (клавиатура)
    ui/                  Compose-интерфейс: главная, темы, раскладки, награды
ios/
  Shared/                общие Swift-модели, движок, правила наград, хранилище
  MetroKeyboard/         SwiftUI-приложение
  MetroKeyboardExtension/ расширение клавиатуры (UIKit)
  project.yml            проект XcodeGen
shared/                  канонические layouts.json, themes.json, dictionaries.json
tools/                   генераторы данных/иконок и скрипты сборки
dist/                    готовые APK и IPA
.github/workflows/       сборка Android и iOS в CI
```

## Проверка

- `cd android && ./gradlew testDebugUnitTest` — 11 JVM-тестов: 6 на автозамену, 5 на правила наград.
- `python3 tools/generate_data.py` проверяет, что раскладок ровно 80, ID и наборы рядов уникальны, тем 12.
- Android: `testDebugUnitTest` и `assembleRelease` проходят; APK проверен `apksigner` (схема подписи v2), манифест содержит IME-сервис, внутри есть JSON-ассеты. Эмулятора в среде сборки не было, поэтому ввод текста, системное окно выбора и установка на телефон вручную не проверялись.
- iOS: GitHub Actions на `macos-15` сгенерировал Xcode-проект, собрал приложение и расширение и упаковал `dist/ios/MetroKeyboard-unsigned.ipa`. В IPA есть `PlugIns/MetroKeyboardExtension.appex`, `Assets.car` и все JSON-ресурсы. IPA не подписан: установка на iPhone не проверялась, для устройства подпишите проект в Xcode.
