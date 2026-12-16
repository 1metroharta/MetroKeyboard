#!/usr/bin/env python3
"""Generate shared JSON data for Metro Keyboard (Android + iOS).

Outputs:
  shared/layouts.json
  shared/themes.json
  shared/dictionaries.json
  android/app/src/main/assets/*.json
  ios/Shared/Resources/*.json (copied by tools/sync_assets.sh)
"""
from __future__ import annotations

import json
import os
import shutil
from collections import OrderedDict
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def L(lid, name, native, language, group, locale, rows, autocorrect=False):
    return OrderedDict(
        id=lid,
        name=name,
        native=native,
        language=language,
        group=group,
        locale=locale,
        autocorrect=autocorrect,
        rows=rows,
    )


LATIN = [
    L("en_qwerty", "English QWERTY", "English", "Английский", "Латиница", "en", ["qwertyuiop", "asdfghjkl", "zxcvbnm"], True),
    L("en_dvorak", "English Dvorak", "English", "Английский", "Латиница", "en", ["',.pyfgcrl", "aoeuidhtns", ";qjkxbmwvz"]),
    L("en_colemak", "English Colemak", "English", "Английский", "Латиница", "en", ["qwfpgjluy;", "arstdhneio", "zxcvbkm"]),
    L("en_workman", "English Workman", "English", "Английский", "Латиница", "en", ["qdrwbjfup;", "ashtgyneoi", "zxcmvk"]),
    L("en_colemak_dh", "English Colemak DH", "English", "Английский", "Латиница", "en", ["qwfpgjluy;", "arstdhneio", "zxcdvmb"]),
    L("en_norman", "English Norman", "English", "Английский", "Латиница", "en", ["qwdfpmjkl;", "asetgyuior", "zxcvbhn"]),
    L("fr_azerty", "Français AZERTY", "Français", "Французский", "Латиница", "fr", ["azertyuiop", "qsdfghjklm", "wxcvbn"]),
    L("fr_bepo", "Français BÉPO", "Français", "Французский", "Латиница", "fr", ["bépoèdc:z", "auie,tsrnm", "vdljqgfh"]),
    L("de_qwertz", "Deutsch QWERTZ", "Deutsch", "Немецкий", "Латиница", "de", ["qwertzuiopü", "asdfghjklöä", "yxcvbnmß"]),
    L("de_swiss", "Schweizer QWERTZ", "Deutsch (CH)", "Немецкий", "Латиница", "de", ["qwertzuiopü", "asdfghjklöä", "yxcvbnm"]),
    L("de_neo", "Deutsch Neo", "Deutsch", "Немецкий", "Латиница", "de", ["xvlcwkhgfqß", "uiaoesnrtd", "pzbm,.:"]),
    L("es_qwerty", "Español QWERTY", "Español", "Испанский", "Латиница", "es", ["qwertyuiop", "asdfghjklñ", "zxcvbnm"]),
    L("es_latam", "Español Latinoamérica", "Español (LatAm)", "Испанский", "Латиница", "es", ["qwertyuiop", "asdfghjklñ", "zxcvbnm,"]),
    L("pt_abnt", "Português ABNT", "Português (BR)", "Португальский", "Латиница", "pt", ["qwertyuiop", "asdfghjklç", "zxcvbnm"]),
    L("pt_portugal", "Português Portugal", "Português", "Португальский", "Латиница", "pt", ["qwertyuiop", "asdfghjklç", "zxcvbnm,"]),
    L("it_qwerty", "Italiano QWERTY", "Italiano", "Итальянский", "Латиница", "it", ["qwertyuiop", "asdfghjklò", "zxcvbnm"]),
    L("be_azerty", "Belgique AZERTY", "Français (BE)", "Французский", "Латиница", "fr", ["azertyuiop", "qsdfghjklmù", "wxcvbn"]),
    L("ch_fr", "Suisse Romand", "Français (CH)", "Французский", "Латиница", "fr", ["qwertzuiopè", "asdfghjkléà", "yxcvbnmç"]),
    L("pl_qwerty", "Polski QWERTY", "Polski", "Польский", "Латиница", "pl", ["qwertyuiop", "asdfghjkl;", "zxcvbnm,"]),
    L("cs_qwertz", "Čeština QWERTZ", "Čeština", "Чешский", "Латиница", "cs", ["qwertzuiopú", "asdfghjklů§", "yxcvbnm,.-"]),
    L("sk_qwertz", "Slovenčina QWERTZ", "Slovenčina", "Словацкий", "Латиница", "sk", ["qwertzuiopú", "asdfghjklôä", "yxcvbnm,.-"]),
    L("hu_qwertz", "Magyar QWERTZ", "Magyar", "Венгерский", "Латиница", "hu", ["qwertzuiopőú", "asdfghjkléáű", "íyxcvbnm,.-"]),
    L("ro_qwerty", "Română QWERTY", "Română", "Румынский", "Латиница", "ro", ["qwertyuiopă", "asdfghjklșț", "zxcvbnm"]),
    L("hr_qwertz", "Hrvatski QWERTZ", "Hrvatski", "Хорватский", "Латиница", "hr", ["qwertzuiopšđ", "asdfghjklčćž", "yxcvbnm"]),
    L("da_qwerty", "Dansk QWERTY", "Dansk", "Датский", "Латиница", "da", ["qwertyuiopå", "asdfghjklæø", "zxcvbnm"]),
    L("no_qwerty", "Norsk QWERTY", "Norsk", "Норвежский", "Латиница", "no", ["qwertyuiopå", "asdfghjkløæ", "zxcvbnm"]),
    L("sv_qwerty", "Svenska QWERTY", "Svenska", "Шведский", "Латиница", "sv", ["qwertyuiopå", "asdfghjklöä", "zxcvbnm"]),
    L("is_qwerty", "Íslenska QWERTY", "Íslenska", "Исландский", "Латиница", "is", ["qwertyuiopð", "asdfghjklæö", "zxcvbnmþ"]),
    L("et_qwerty", "Eesti QWERTY", "Eesti", "Эстонский", "Латиница", "et", ["qwertyuiopü", "asdfghjklöä", "zxcvbnmõ"]),
    L("lt_qwerty", "Lietuvių QWERTY", "Lietuvių", "Литовский", "Латиница", "lt", ["qwertyuiopų", "asdfghjklšč", "zxcvbnm"]),
    L("tr_qwerty", "Türkçe Q", "Türkçe", "Турецкий", "Латиница", "tr", ["qwertyuıopğ", "asdfghjklşi", "zxcvbnmöç"]),
    L("tr_f", "Türkçe F", "Türkçe", "Турецкий", "Латиница", "tr", ["fgğrhtyuıop", "şsdaeinokl", "lçzmbv"]),
    L("az_latin", "Azərbaycanca", "Azərbaycanca", "Азербайджанский", "Латиница", "az", ["qüertyuiopö", "asdfgĥjklı", "zxcvbnmçş"]),
    L("uz_latin", "Oʻzbekcha", "Oʻzbekcha", "Узбекский", "Латиница", "uz", ["qwertyuiopʻ", "asdfghjklʼ", "zxcvbnm"]),
]

CYRILLIC = [
    L("ru_jcuken", "Русская ЙЦУКЕН", "Русский", "Русский", "Кириллица", "ru", ["йцукенгшщзхъ", "фывапролджэ", "ячсмитьбю."], True),
    L("ru_alpha", "Русская алфавитная", "Русский", "Русский", "Кириллица", "ru", ["абвгдеёжзи", "йклмнопрст", "уфхцчшщъы", "ьэюя"]),
    L("uk_jcuken", "Українська ЙЦУКЕН", "Українська", "Украинский", "Кириллица", "uk", ["йцукенгшщзхї", "фівапролджє", "ячсмитьбюґ"]),
    L("be_cyr", "Беларуская", "Беларуская", "Белорусский", "Кириллица", "be", ["йцукенгшўзх", "фывапролджэ", "ячсмітьбю"]),
    L("bg_phonetic", "Българска фонетична", "Български", "Болгарский", "Кириллица", "bg", ["йцукенгшщзхъ", "фхвапролджэ", "ячсмитьбю"]),
    L("sr_cyr", "Српска ћирилица", "Српски", "Сербский", "Кириллица", "sr", ["љњертзуиопш", "асидфгхјклч", "жѕцвбнмђ"]),
    L("mk_cyr", "Македонска", "Македонски", "Македонский", "Кириллица", "mk", ["љењртѕуиопш", "асидфгхјклч", "жзџцвбнмѓ"]),
    L("kk_cyr", "Қазақша", "Қазақша", "Казахский", "Кириллица", "kk", ["әіңғүұқөһ", "йцукенгшщзхъ", "фывапролджэ", "ячсмитьбю"]),
    L("ky_cyr", "Кыргызча", "Кыргызча", "Киргизский", "Кириллица", "ky", ["өүң", "йцукенгшщзхъ", "фывапролджэ", "ячсмитьбю"]),
    L("mn_cyr", "Монгол хэл", "Монгол", "Монгольский", "Кириллица", "mn", ["фцужэнгшүзх", "ывапролджэ", "ячсмитьбю"]),
    L("tg_cyr", "Тоҷикӣ", "Тоҷикӣ", "Таджикский", "Кириллица", "tg", ["ғқҳӣӯҷ", "йцукенгшщзхъ", "фывапролджэ", "ячсмитьбю"]),
    L("tt_cyr", "Татарча", "Татарча", "Татарский", "Кириллица", "tt", ["әөүҗңһ", "йцукенгшщзхъ", "фывапролджэ", "ячсмитьбю"]),
    L("ba_cyr", "Башҡортса", "Башҡортса", "Башкирский", "Кириллица", "ba", ["әөүҙҫңһ", "йцукенгшщзхъ", "фывапролджэ", "ячсмитьбю"]),
    L("cv_cyr", "Чӑвашла", "Чӑвашла", "Чувашский", "Кириллица", "cv", ["ӑӗҫӳйцукенгш", "щзхъфывапро", "лджэячсмить"]),
    L("ce_cyr", "Нохчийн мотт", "Нохчийн", "Чеченский", "Кириллица", "ce", ["ӏйцукенгшщз", "хъфывапролд", "жэячсмитьбю"]),
    L("os_cyr", "Ирон ӕвзаг", "Ирон", "Осетинский", "Кириллица", "os", ["ӕйцукенгшщз", "хъфывапролд", "жэячсмитьбю"]),
]

OTHER = [
    L("el_greek", "Ελληνικά", "Ελληνικά", "Греческий", "Другие", "el", [";ςερτυθιοπ", "ασδφγηξκλ", "ζχψωβνμ"]),
    L("he_hebrew", "עברית", "עברית", "Иврит", "Другие", "he", ["קראטוןםפ", "שדגכעיחלךף", "זסבהנמצתץ"]),
    L("ar_arabic", "العربية", "العربية", "Арабский", "Другие", "ar", ["ضصثقفغعهخحج", "شسيبلاتنمكط", "ئءؤرلاىةوزظ"]),
    L("ar_pc", "العربية الموسعة", "العربية", "Арабский", "Другие", "ar", ["ضصثقفغعهخحجد", "شسيبلاتنمكط", "ئءؤرلاىةوزظ"]),
    L("fa_persian", "فارسی", "فارسی", "Персидский", "Другие", "fa", ["ضصثقفغعهخحج", "شسیبلاتنمکگ", "ظطزرذدپو"]),
    L("ur_urdu", "اردو", "اردو", "Урду", "Другие", "ur", ["طصھدٹپتبجح", "موسفکاگہرے", "قفقغشزذو"]),
    L("hy_armenian", "Հայերեն", "Հայերեն", "Армянский", "Другие", "hy", ["էթփձջւևռտը", "ասդֆքհճկլ", "ցգվբնմշ"]),
    L("ka_georgian", "ქართული", "ქართული", "Грузинский", "Другие", "ka", ["ქწერტყუთშზ", "ასდფგჰჯკლ", "ზხცვბნმ"]),
    L("hi_devanagari", "हिन्दी इनस्क्रिप्ट", "हिन्दी", "Хинди", "Другие", "hi", ["ौैाीूबहगदजड", "ोे्िुपरकतचट", "ंमनवलसय"]),
    L("mr_devanagari", "मराठी वर्णमाला", "मराठी", "Маратхи", "Другие", "mr", ["अआइईउऊऋएऐओऔ", "कखगघङचछजझञ", "टठडढणतथदधन", "पफबभमयरलवश"]),
    L("ne_devanagari", "नेपाली वर्णमाला", "नेपाली", "Непальский", "Другие", "ne", ["ऋॠऌॐअआइईउऊ", "कखगघङचछजझञ", "टठडढणतथदधन", "पफबभमयरलवश"]),
    L("bn_bengali", "বাংলা", "বাংলা", "Бенгальский", "Другие", "bn", ["ৌৈাীূবহগদজড", "োে্িুপরকতচট", "ংমনবলসয"]),
    L("pa_gurmukhi", "ਪੰਜਾਬੀ", "ਪੰਜਾਬੀ", "Панджаби", "Другие", "pa", ["ੌੈਾੀੂਬਹਗਦਜਡ", "ੋੇ੍ਿਪਰਕਤਚਟ", "ੰਮਨਵਲਸਯ"]),
    L("gu_gujarati", "ગુજરાતી", "ગુજરાતી", "Гуджарати", "Другие", "gu", ["ૌૈાીૂબહગદજડ", "ોે્િુપરકતચટ", "ંમનવલસય"]),
    L("or_odia", "ଓଡ଼ିଆ", "ଓଡ଼ିଆ", "Ория", "Другие", "or", ["ୌୈାୀୂବହଗଦଜଡ", "ୋେ୍ିୁପରକତଚଟ", "ଂମନଵଲସଯ"]),
    L("ta_tamil", "தமிழ்", "தமிழ்", "Тамильский", "Другие", "ta", ["ௌைாீூபஹகதஜட", "ோே்ிுபரகதசட", "ஂமநவலஸய"]),
    L("te_telugu", "తెలుగు", "తెలుగు", "Телугу", "Другие", "te", ["ౌైాీూబహగదజడ", "ోే్ిుపరకతచట", "ంమనవలసయ"]),
    L("kn_kannada", "ಕನ್ನಡ", "ಕನ್ನಡ", "Каннада", "Другие", "kn", ["ೌೈಾೀೂಬಹಗದಜಡ", "ೋೇ್ಿುಪರಕತಚಟ", "ಂಮನವಲಸಯ"]),
    L("ml_malayalam", "മലയാളം", "മലയാളം", "Малаялам", "Другие", "ml", ["ൌൈാീൂബഹഗദജഡ", "ോേ്ിുപരകതചട", "ംമനവലസയ"]),
    L("si_sinhala", "සිංහල වර්ණමාලාව", "සිංහල", "Сингальский", "Другие", "si", ["අආඇඈඉඊඋඌඑඒ", "කඛගඝඞචඡජඣඤ", "ටඨඩඪණතථදධන", "පඵබභමයරලවසහ"]),
    L("th_thai", "ไทย Kedmanee", "ไทย", "Тайский", "Другие", "th", ["ๆไำพะัีรนยบล", "ฟหกดเ้่าสวง", "ผปแอืทมใฝ"]),
    L("lo_lao", "ລາວ", "ລາວ", "Лаосский", "Другие", "lo", ["ົ້່າຳພະິີຮນຍ", "ບລຟຫກດເແໂສວງ", "ຜປຝອິືທມໃຝ"]),
    L("km_khmer", "ខ្មែរ អក្សរក្រម", "ខ្មែរ", "Кхмерский", "Другие", "km", ["កខគឃងចឆជឈញ", "ដឋឌឍណតថទធន", "បផពភមយរលវស", "ហឡអឣឤឥឦឧឨឩ"]),
    L("my_burmese", "မြန်မာ", "မြန်မာ", "Бирманский", "Другие", "my", ["ဆတနမအဟဂါကစ", "ေျိ့်ြုူးဖ", "ထခလဘသညယပ"]),
    L("am_amharic", "አማርኛ", "አማርኛ", "Амхарский", "Другие", "am", ["ሀለሐመሠረሰሸቀ", "በተቸኀነኘአከኸወ", "ዐዘዠየደጀገጠጨፀ"]),
    L("ja_hiragana", "日本語 ひらがな", "日本語", "Японский", "Другие", "ja", ["あいうえおかきくけこ", "さしすせそたちつてと", "なにぬねのはひふへほ"]),
    L("ja_katakana", "日本語 カタカナ", "日本語", "Японский", "Другие", "ja", ["アイウエオカキクケコ", "サシスセソタチツテト", "ナニヌネノハヒフヘホ"]),
    L("ko_hangul", "한국어 두벌식", "한국어", "Корейский", "Другие", "ko", ["ㅂㅈㄷㄱㅅㅛㅕㅑㅐㅔ", "ㅁㄴㅇㄹㅎㅗㅓㅏㅣ", "ㅋㅌㅊㅍㅠㅜㅡ"]),
    L("zh_pinyin", "中文 拼音", "中文", "Китайский", "Другие", "zh", ["qwertyuiopü", "asdfghjkl", "zxcvbnm"]),
    L("bo_tibetan", "བོད་ཡིག", "བོད་ཡིག", "Тибетский", "Другие", "bo", ["ཀཁགངཅཆཇཉཏཐ", "དནཔཕབམཙཚཛཝ", "ཞཟའཡརལཤསཧཨ"]),
]

LAYOUTS = LATIN + CYRILLIC + OTHER
assert len(LATIN) == 34, len(LATIN)
assert len(CYRILLIC) == 16, len(CYRILLIC)
assert len(OTHER) == 30, len(OTHER)
assert len(LAYOUTS) == 80, len(LAYOUTS)
assert len({l["id"] for l in LAYOUTS}) == 80, "layout ids must be unique"
assert len({tuple(l["rows"]) for l in LAYOUTS}) == 80, "layout rows must be unique"
for l in LAYOUTS:
    for row in l["rows"]:
        assert len(row) >= 3, (l["id"], row)
        assert len(row) <= 12, (l["id"], row, len(row))


def T(tid, name, description, is_bonus, req_chars, req_repl, is_dark, ornament,
      bg_start, bg_end, bg_accent, keyboard_bg, key_bg, key_pressed, key_text,
      accent, accent_text, special_key, special_text, suggestion_bg, suggestion_text):
    return OrderedDict(
        id=tid, name=name, description=description, isBonus=is_bonus,
        requiredChars=req_chars, requiredReplacements=req_repl, isDark=is_dark,
        ornament=ornament, backgroundStart=bg_start, backgroundEnd=bg_end,
        backgroundAccent=bg_accent, keyboardBackground=keyboard_bg,
        keyBackground=key_bg, keyPressed=key_pressed, keyText=key_text,
        accent=accent, accentText=accent_text, specialKey=special_key,
        specialKeyText=special_text, suggestionBackground=suggestion_bg,
        suggestionText=suggestion_text,
    )


THEMES = [
    T("aurora", "Aurora", "Полярное сияние: глубокий синий и бирюза", False, 0, 0, True, "aurora",
      "#0B1026", "#12304A", "#6D5DFB", "#0E1730", "#1E2B4D", "#5BE7E0", "#F4F7FF",
      "#5BE7E0", "#04222A", "#16213D", "#A9BCEB", "#152342", "#D7E4FF"),
    T("daylight", "Daylight", "Светлая тема: чистый холст и индиго", False, 0, 0, False, "sun",
      "#EEF2FF", "#DCEBFF", "#60A5FA", "#F7F9FF", "#FFFFFF", "#C7D2FE", "#1E1B4B",
      "#4F46E5", "#FFFFFF", "#E0E7FF", "#4338CA", "#E8EEFF", "#312E81"),
    T("midnight", "Midnight", "Почти чёрный фон и мягкий фиолетовый", False, 0, 0, True, "stars",
      "#05060A", "#121324", "#7C3AED", "#0D0E18", "#1F2133", "#A78BFA", "#F5F3FF",
      "#A78BFA", "#190B36", "#161826", "#B6B4D6", "#17192A", "#D9D6F5"),
    T("mint", "Mint Breeze", "Свежая мята для светлого дня", False, 0, 0, False, "leaves",
      "#E7FBF4", "#D2F4E7", "#34D399", "#F3FFFA", "#FFFFFF", "#A7F3D0", "#083D30",
      "#0F9D76", "#FFFFFF", "#D5F5E8", "#0B6B54", "#E1F8EF", "#0B5A47"),
    T("sunset", "Sunset", "Тёплый закат: вишня и золото", False, 0, 0, True, "sunset",
      "#2B0B22", "#6B1D2B", "#FF5C7A", "#2A0F22", "#4A1D36", "#FFB35C", "#FFF4EA",
      "#FFB35C", "#3B1406", "#381428", "#F2B8A2", "#3D162D", "#FFD9C7"),
    T("graphite", "Graphite", "Строгий графит без лишних деталей", False, 0, 0, True, "grid",
      "#111214", "#24272D", "#9CA3AF", "#17191D", "#2B2F36", "#E5E7EB", "#F9FAFB",
      "#E5E7EB", "#111214", "#20242A", "#C5CAD3", "#1E2228", "#DDE1E7"),
    T("neon", "Neon Pulse", "Неоновая ночь: розовый и электрик", True, 150, 3, True, "neon",
      "#080014", "#1A0033", "#00F0FF", "#10001F", "#260A45", "#00F0FF", "#FDEBFF",
      "#FF2ED4", "#26001F", "#1B0736", "#FFA6EC", "#1A0633", "#FFD1F6"),
    T("sakura", "Sakura", "Нежные лепестки и розовый шёлк", True, 400, 10, False, "petals",
      "#FFF1F5", "#FFD9E6", "#FB7185", "#FFF7FA", "#FFFFFF", "#FBCFE0", "#5B1233",
      "#E84A8A", "#FFFFFF", "#FFE0EB", "#B4245F", "#FFE8F0", "#8C1D4D"),
    T("ocean", "Deep Ocean", "Глубина океана и лунная волна", True, 1200, 30, True, "waves",
      "#021B2E", "#064663", "#22D3EE", "#05243A", "#0E3A57", "#4DD8FF", "#EAF9FF",
      "#4DD8FF", "#022331", "#082F49", "#9BDCF5", "#0A3149", "#C9EEFF"),
    T("gold", "Royal Gold", "Королевское золото на тёмном бархате", True, 3000, 70, True, "crown",
      "#1A1205", "#3A2808", "#F59E0B", "#1B1408", "#3B2C12", "#FFD166", "#FFF7E0",
      "#FFD166", "#2B1A03", "#2A1F0C", "#EACB8B", "#2A200C", "#FFE8B0"),
    T("cyber", "Cyber Grid", "Матрица: кислотный зелёный и бирюза", True, 6000, 150, True, "circuit",
      "#02120F", "#052B25", "#00E5FF", "#041A16", "#0B2E27", "#39FF88", "#E8FFF4",
      "#39FF88", "#012015", "#07231E", "#8BF5C1", "#08241E", "#B9FFE0"),
    T("galaxy", "Galaxy", "Космос, туманности и звёздная пыль", True, 12000, 300, True, "galaxy",
      "#0A0424", "#2B0B4D", "#8B5CF6", "#10072E", "#28124F", "#FF8AE2", "#FFF0FF",
      "#FF8AE2", "#2D0430", "#1C0C3D", "#D9B8FF", "#1C0D40", "#F4D8FF"),
]
assert len(THEMES) == 12
assert len({t["id"] for t in THEMES}) == 12
assert sum(1 for t in THEMES if t["isBonus"]) == 6

EN_WORDS = """
a about above after again against all also always am an and another any apple are around as ask at away back bad
be because been before being below between big both but by call came can cannot come could day did different do does
done don't down during each early eat either end enough even ever every example eye face fact family far feel few find
first follow food for form found four friend from full game gave get girl give go good got great group grow had half
hand happen happy hard has have he head hear help her here high him his hold home hope hour house how however i if
important in into is it its just keep kind knew know land large last late later learn leave left less let life light
like line little live long look made make man many may me mean might mile mind miss more morning most mother move much
must my name near need never new next night no not nothing now number of off often old on once one only open or other
our out over own page paper part pass people perhaps person picture place plant play point put question quickly quite
rain ran read ready real really right river road room run said same saw say school sea second see seem sentence set
several she should show side small so some something sometimes soon sound start state still stop story study such sure
sun system table take talk tell than that the their them then there these they thing think this those though thought
three through time to today together too took tree try turn two under until up upon us use usually very walk want
warm was watch water way we wear week well went were what when where which while white who whole why will wind with
without word work world would write year yes yet you young your
the and for are but not you all any can had her was one our out day get has him his how man new now old see two way who
boy did its let put say she too use dad mom
""".split()
RU_WORDS = """
а без более больше будет будто бы был была были было быть в вам вас ваш вдруг ведь весь вдоль во вот все всегда всего
всех всю вы где да даже два для до другой его ее ей еще если есть еще ж же жизнь за здесь и из или им иногда их к как
какая какой когда конечно кто куда ли лучше между меня мне много может можно мой моя мы на над надо наш не него нее
нет ни нибудь никогда ним них ничего но ну о об один она они опять от перед по под после потом потому почти при про
просто раз разве с сам свой себе себя сейчас со совсем так такой там тебя тем теперь то тогда того тоже той только
том тут ты у уже хорошо хоть чего человек чем через что чтоб чтобы чуть эти этого этой этом этот эту я
привет пока спасибо пожалуйста здравствуйте доброе утро день вечер ночь как дела хорошо отлично нормально извините
простите помощь домой работать работа делать сделать говорить сказать знать хотеть мочь видеть идти ехать любить
жить думать понимать ждать смотреть слушать читать писать купить дать взять найти потерять открыть закрыть
сегодня завтра вчера сейчас утром днем вечером ночью время год месяц неделя час минута секунда
мама папа брат сестра друг друзья семья город страна мир вода еда хлеб молоко кофе чай дом школа университет
книга телефон компьютер интернет музыка фильм игра новости погода солнце дождь снег ветер тепло холодно
клавиатура тема раскладка слово буква текст сообщение письмо экран телефон приложение
""".split()
# Remove duplicates, keep the most frequent word first so it wins distance ties.
def dedupe(seq):
    seen = set()
    out = []
    for w in seq:
        if w.lower() not in seen:
            seen.add(w.lower())
            out.append(w)
    return out


EN_WORDS = dedupe(EN_WORDS)
RU_WORDS = dedupe(RU_WORDS)

EN_CORRECTIONS = {
    "teh": "the", "adn": "and", "nad": "and", "hte": "the", "thier": "their", "recieve": "receive",
    "recieved": "received", "definately": "definitely", "seperate": "separate", "wierd": "weird",
    "becuase": "because", "becasue": "because", "freind": "friend", "occured": "occurred",
    "untill": "until", "wich": "which", "taht": "that", "thsi": "this", "jsut": "just",
    "wnat": "want", "waht": "what", "knwo": "know", "liek": "like", "beacuse": "because",
    "accomodate": "accommodate", "arguement": "argument", "calender": "calendar",
    "embarass": "embarrass", "goverment": "government", "neccessary": "necessary",
    "occassion": "occasion", "publically": "publicly", "tommorow": "tomorrow",
    "tommorrow": "tomorrow", "writting": "writing", "dont": "don't", "cant": "can't",
    "wont": "won't", "isnt": "isn't", "arent": "aren't", "wasnt": "wasn't", "werent": "weren't",
    "hasnt": "hasn't", "havent": "haven't", "hadnt": "hadn't", "didnt": "didn't",
    "doesnt": "doesn't", "couldnt": "couldn't", "shouldnt": "shouldn't", "wouldnt": "wouldn't",
    "im": "I'm", "ive": "I've", "id": "I'd", "ill": "I'll", "youre": "you're", "youve": "you've",
    "theyre": "they're", "weve": "we've", "thats": "that's", "whats": "what's", "hes": "he's",
    "shes": "she's", "lets": "let's", "its": "it's", "i": "I", "ok": "okay", "okey": "okay",
    "helo": "hello", "hallo": "hello", "helllo": "hello", "pleese": "please", "plese": "please",
    "thanx": "thanks", "thx": "thanks", "thankyou": "thank you", "becouse": "because",
}
RU_CORRECTIONS = {
    "првиет": "привет", "превет": "привет", "привте": "привет", "зделать": "сделать",
    "зделал": "сделал", "исчо": "ещё", "кароче": "короче", "ваще": "вообще", "вабще": "вообще",
    "сейчас": "сейчас", "сичас": "сейчас", "щас": "сейчас", "пожалуста": "пожалуйста",
    "пожалуйсто": "пожалуйста", "пажалуйста": "пожалуйста", "спосибо": "спасибо",
    "спасиба": "спасибо", "извени": "извини", "извените": "извините", "извеняюсь": "извиняюсь",
    "сабака": "собака", "малако": "молоко", "харашо": "хорошо", "харашый": "хороший",
    "севодня": "сегодня", "завтро": "завтра", "вчира": "вчера", "чилавек": "человек",
    "канешно": "конечно", "наверно": "наверное", "тока": "только", "токо": "только",
    "скока": "сколько", "скоко": "сколько", "сколко": "сколько",
    "програма": "программа", "клава": "клавиатура",
    "саобщение": "сообщение", "сообшение": "сообщение",
    "руский": "русский", "руская": "русская", "руские": "русские", "англиский": "английский",
    "фотка": "фотография", "телифон": "телефон",
    "кампьютер": "компьютер", "кампютер": "компьютер",
    "нимагу": "не могу", "низнаю": "не знаю", "незнаю": "не знаю", "нехочу": "не хочу",
    "ие": "и", "ив": "в", "ис": "с", "ктото": "кто-то", "чтото": "что-то",
}
# keep only entries that are actually useful corrections
EN_CORRECTIONS = {k: v for k, v in EN_CORRECTIONS.items() if k != v}
RU_CORRECTIONS = {k: v for k, v in RU_CORRECTIONS.items() if k != v}

DICTIONARIES = OrderedDict(
    en=OrderedDict(words=EN_WORDS, corrections=OrderedDict(EN_CORRECTIONS)),
    ru=OrderedDict(words=RU_WORDS, corrections=OrderedDict(RU_CORRECTIONS)),
)


def dump(path: Path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    print(f"wrote {path.relative_to(ROOT)}")


def main():
    dump(ROOT / "shared/layouts.json", LAYOUTS)
    dump(ROOT / "shared/themes.json", THEMES)
    dump(ROOT / "shared/dictionaries.json", DICTIONARIES)
    assets = ROOT / "android/app/src/main/assets"
    assets.mkdir(parents=True, exist_ok=True)
    for name in ("layouts.json", "themes.json", "dictionaries.json"):
        shutil.copyfile(ROOT / "shared" / name, assets / name)
        print(f"copied -> {assets.relative_to(ROOT)}/{name}")
    ios_resources = ROOT / "ios/Shared/Resources"
    ios_resources.mkdir(parents=True, exist_ok=True)
    for name in ("layouts.json", "themes.json", "dictionaries.json"):
        shutil.copyfile(ROOT / "shared" / name, ios_resources / name)
        print(f"copied -> {ios_resources.relative_to(ROOT)}/{name}")
    print(f"layouts={len(LAYOUTS)} themes={len(THEMES)} en_words={len(EN_WORDS)} ru_words={len(RU_WORDS)}")


if __name__ == "__main__":
    main()
