package com.metroharta.metrokeyboard.ui

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.metroharta.metrokeyboard.data.AppPrefs
import com.metroharta.metrokeyboard.data.KeyboardLayout
import com.metroharta.metrokeyboard.data.Repository
import com.metroharta.metrokeyboard.data.Rewards
import com.metroharta.metrokeyboard.data.ThemeSpec
import com.metroharta.metrokeyboard.ime.MetroInputMethodService

enum class MetroTab(val title: String, val icon: ImageVector) {
    HOME("Главная", Icons.Filled.Home),
    THEMES("Темы", Icons.Filled.Favorite),
    LAYOUTS("Раскладки", Icons.Filled.List),
    REWARDS("Награды", Icons.Filled.Star),
}

/** Observable UI state backed by AppPrefs; reloads when the IME updates counters or selection. */
class AppState(context: Context) {
    private val appContext = context.applicationContext
    val layouts: List<KeyboardLayout> = Repository.layouts(appContext)
    val themes: List<ThemeSpec> = Repository.themes(appContext)

    var themeId by mutableStateOf(AppPrefs.getThemeId(appContext, themes))
        private set
    var layoutId by mutableStateOf(AppPrefs.getLayoutId(appContext, layouts))
        private set
    var autocorrectEnabled by mutableStateOf(AppPrefs.isAutocorrectEnabled(appContext))
        private set
    var stats by mutableStateOf(AppPrefs.stats(appContext))
        private set

    val theme: ThemeSpec get() = themes.firstOrNull { it.id == themeId } ?: themes.first()
    val layout: KeyboardLayout get() = layouts.firstOrNull { it.id == layoutId } ?: layouts.first()

    fun reload() {
        themeId = AppPrefs.getThemeId(appContext, themes)
        layoutId = AppPrefs.getLayoutId(appContext, layouts)
        autocorrectEnabled = AppPrefs.isAutocorrectEnabled(appContext)
        stats = AppPrefs.stats(appContext)
    }

    fun selectTheme(newThemeId: String): Boolean {
        val ok = AppPrefs.setThemeId(appContext, themes, newThemeId)
        if (ok) themeId = newThemeId
        return ok
    }

    fun selectLayout(newLayoutId: String) {
        if (layouts.none { it.id == newLayoutId }) return
        AppPrefs.setLayoutId(appContext, newLayoutId)
        layoutId = newLayoutId
    }

    fun setAutocorrect(enabled: Boolean) {
        AppPrefs.setAutocorrectEnabled(appContext, enabled)
        autocorrectEnabled = enabled
    }
}

@Composable
fun MetroApp() {
    val context = LocalContext.current
    val state = remember { AppState(context) }
    var tab by remember { mutableStateOf(MetroTab.HOME) }
    val activity = context as? Activity

    SideEffect {
        if (activity != null) {
            val controller = WindowCompat.getInsetsController(activity.window, activity.window.decorView)
            val light = !state.theme.isDark
            controller.isAppearanceLightStatusBars = light
            controller.isAppearanceLightNavigationBars = light
        }
    }

    val prefs = remember { AppPrefs.prefs(context) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> state.reload() }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }

    Box(Modifier.fillMaxSize()) {
        ThemeBackground(state.theme, Modifier.matchParentSize())
        Scaffold(
            containerColor = Color.Transparent,
            bottomBar = { MetroBottomBar(tab, { tab = it }, state.theme) },
        ) { innerPadding ->
            val screenModifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
            when (tab) {
                MetroTab.HOME -> HomeScreen(state, onNavigate = { tab = it }, modifier = screenModifier)
                MetroTab.THEMES -> ThemesScreen(state, modifier = screenModifier)
                MetroTab.LAYOUTS -> LayoutsScreen(state, modifier = screenModifier)
                MetroTab.REWARDS -> RewardsScreen(state, onNavigate = { tab = it }, modifier = screenModifier)
            }
        }
    }
}

@Composable
private fun MetroBottomBar(selected: MetroTab, onSelect: (MetroTab) -> Unit, theme: ThemeSpec) {
    val barBackground = if (theme.isDark) Color(0xFF11142A).copy(alpha = 0.94f) else Color.White.copy(alpha = 0.92f)
    val barBorder = if (theme.isDark) Color.White.copy(alpha = 0.10f) else Color.White
    val shape = RoundedCornerShape(26.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp)
            .clip(shape)
            .background(barBackground)
            .border(1.dp, barBorder, shape)
            .padding(6.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        MetroTab.entries.forEach { item ->
            val active = item == selected
            val itemShape = RoundedCornerShape(20.dp)
            val foreground = if (active) theme.accentText.toColor() else mutedColor(theme)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(itemShape)
                    .background(if (active) theme.accent.toColor() else Color.Transparent)
                    .clickable { onSelect(item) }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Icon(item.icon, contentDescription = item.title, tint = foreground, modifier = Modifier.size(21.dp))
                Spacer(Modifier.height(3.dp))
                Text(
                    text = item.title,
                    color = foreground,
                    fontSize = 11.sp,
                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun HomeScreen(state: AppState, onNavigate: (MetroTab) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val theme = state.theme
    val inputMethodManager = remember(context) {
        context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    }
    val serviceComponent = remember(context) {
        ComponentName(context.packageName, MetroInputMethodService::class.java.name)
    }
    var enabled by remember { mutableStateOf(false) }
    var selected by remember { mutableStateOf(false) }

    val refreshKeyboardStatus: () -> Unit = {
        enabled = inputMethodManager.enabledInputMethodList.any { info ->
            val component = info.component
            component.packageName == serviceComponent.packageName && component.className == serviceComponent.className
        }
        val current = Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
        val component = current?.let { ComponentName.unflattenFromString(it) }
        selected = component != null &&
            component.packageName == serviceComponent.packageName &&
            component.className == serviceComponent.className
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START || event == Lifecycle.Event.ON_RESUME) refreshKeyboardStatus()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        refreshKeyboardStatus()
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val openKeyboardSettings: () -> Unit = {
        try {
            context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
        } catch (_: Exception) {
            context.startActivity(Intent(Settings.ACTION_SETTINGS))
        }
    }
    val chooseDefault: () -> Unit = {
        try {
            inputMethodManager.showInputMethodPicker()
        } catch (_: Exception) {
            openKeyboardSettings()
        }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Spacer(Modifier.height(4.dp))
        ScreenHeader(
            overline = "METRO KEYBOARD",
            title = "Клавиатура,\nкоторая работает на тебя",
            subtitle = "80 раскладок, 12 тем и бонусы за каждый набранный символ.",
            theme = theme,
        )
        HeroCard(state, onNavigate)
        KeyboardSetupCard(
            enabled = enabled,
            selected = selected,
            theme = theme,
            openKeyboardSettings = openKeyboardSettings,
            chooseDefault = chooseDefault,
        )
        AutocorrectToggle(state)
        TestField(theme)
        StatsRow(state)
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun HeroCard(state: AppState, onNavigate: (MetroTab) -> Unit) {
    val theme = state.theme
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardColor(theme))
            .border(1.dp, borderColor(theme), shape)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "ТЕКУЩАЯ ТЕМА",
                    color = theme.accent.toColor(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = theme.name,
                    color = contentColor(theme),
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Pill(
                text = if (theme.isBonus) "Бонусная" else "Бесплатная",
                background = theme.accent.toColor().copy(alpha = 0.18f),
                foreground = theme.accent.toColor(),
            )
        }
        Spacer(Modifier.height(12.dp))
        KeyboardPreview(theme, state.layout, Modifier.fillMaxWidth().height(122.dp), maxRows = 4)
        Spacer(Modifier.height(12.dp))
        Text(
            text = "${state.layout.name}  ·  ${state.layout.language}",
            color = mutedColor(theme),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GradientButton("Выбрать тему", theme, { onNavigate(MetroTab.THEMES) }, Modifier.weight(1f))
            GhostButton("Раскладки", theme, { onNavigate(MetroTab.LAYOUTS) }, Modifier.weight(1f))
        }
    }
}

@Composable
private fun KeyboardSetupCard(
    enabled: Boolean,
    selected: Boolean,
    theme: ThemeSpec,
    openKeyboardSettings: () -> Unit,
    chooseDefault: () -> Unit,
) {
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardColor(theme))
            .border(1.dp, borderColor(theme), shape)
            .padding(16.dp),
    ) {
        Text("Клавиатура по умолчанию", color = contentColor(theme), fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(4.dp))
        Text(
            "Два шага, чтобы Metro Keyboard появилась в системе.",
            color = mutedColor(theme),
            fontSize = 13.sp,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(14.dp))
        StepRow(
            number = "1",
            title = "Включить в системе",
            subtitle = if (enabled) "Клавиатура включена" else "Разрешите Metro Keyboard в списке клавиатур",
            done = enabled,
            actionLabel = if (enabled) "Открыть" else "Включить",
            onAction = openKeyboardSettings,
            theme = theme,
        )
        Spacer(Modifier.height(10.dp))
        StepRow(
            number = "2",
            title = "Выбрать по умолчанию",
            subtitle = if (selected) "Metro Keyboard — основная клавиатура" else "Выберите её в системном окне",
            done = selected,
            actionLabel = if (selected) "Сменить" else "Выбрать",
            onAction = chooseDefault,
            theme = theme,
            actionEnabled = enabled,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(theme.accent.toColor().copy(alpha = if (theme.isDark) 0.12f else 0.10f))
                .padding(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(Icons.Filled.Info, contentDescription = null, tint = theme.accent.toColor(), modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Android не позволяет приложению переключить клавиатуру без вашего участия. Подтвердите выбор в системном окне.",
                color = mutedColor(theme),
                fontSize = 12.sp,
                lineHeight = 17.sp,
            )
        }
    }
}

@Composable
private fun StepRow(
    number: String,
    title: String,
    subtitle: String,
    done: Boolean,
    actionLabel: String,
    onAction: () -> Unit,
    theme: ThemeSpec,
    actionEnabled: Boolean = true,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(if (done) theme.accent.toColor() else contentColor(theme).copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center,
        ) {
            if (done) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = theme.accentText.toColor(), modifier = Modifier.size(18.dp))
            } else {
                Text(number, color = contentColor(theme), fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = contentColor(theme), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = mutedColor(theme), fontSize = 12.sp, lineHeight = 16.sp)
        }
        Spacer(Modifier.width(8.dp))
        if (done) {
            Pill("Готово", theme.accent.toColor().copy(alpha = 0.16f), theme.accent.toColor())
        } else {
            GradientButton(actionLabel, theme, onAction, Modifier.height(38.dp), enabled = actionEnabled)
        }
    }
}

@Composable
private fun AutocorrectToggle(state: AppState) {
    val theme = state.theme
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardColor(theme))
            .border(1.dp, borderColor(theme), shape)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Автозамена", color = contentColor(theme), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.height(2.dp))
            Text(
                "Исправляет опечатки по пробелу или знаку. Каждая замена идёт в награды.",
                color = mutedColor(theme),
                fontSize = 12.sp,
                lineHeight = 16.sp,
            )
        }
        Spacer(Modifier.width(10.dp))
        val on = state.autocorrectEnabled
        val trackColor = if (on) theme.accent.toColor() else contentColor(theme).copy(alpha = 0.16f)
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(30.dp)
                .clip(RoundedCornerShape(50))
                .background(trackColor)
                .clickable { state.setAutocorrect(!on) }
                .padding(3.dp),
            contentAlignment = if (on) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (on) theme.accentText.toColor() else contentColor(theme).copy(alpha = 0.72f)),
            )
        }
    }
}

@Composable
private fun TestField(theme: ThemeSpec) {
    var text by remember { mutableStateOf("") }
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardColor(theme))
            .border(1.dp, borderColor(theme), shape)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Проверка клавиатуры", color = contentColor(theme), fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            Pill("Тест", theme.accent.toColor().copy(alpha = 0.16f), theme.accent.toColor())
        }
        Spacer(Modifier.height(8.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 76.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(contentColor(theme).copy(alpha = if (theme.isDark) 0.06f else 0.04f))
                .padding(12.dp),
            contentAlignment = Alignment.TopStart,
        ) {
            if (text.isEmpty()) {
                Text(
                    text = "Нажмите сюда и попробуйте набрать текст…",
                    color = mutedColor(theme),
                    fontSize = 15.sp,
                )
            }
            BasicTextField(
                value = text,
                onValueChange = { text = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 52.dp),
                textStyle = TextStyle(color = contentColor(theme), fontSize = 16.sp, lineHeight = 22.sp),
                cursorBrush = SolidColor(theme.accent.toColor()),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Символы и замены из этого поля тоже идут в награды.",
            color = mutedColor(theme),
            fontSize = 12.sp,
        )
    }
}

@Composable
private fun StatsRow(state: AppState) {
    val theme = state.theme
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        StatTile("Символов", formatCount(state.stats.charsTyped), "набрано", theme, Modifier.weight(1f))
        StatTile("Замен", formatCount(state.stats.wordsReplaced), "автозамен", theme, Modifier.weight(1f))
        StatTile("Тем", "${Rewards.unlockedCount(state.themes, state.stats)}/${state.themes.size}", "открыто", theme, Modifier.weight(1f))
    }
}

@Composable
private fun StatTile(label: String, value: String, caption: String, theme: ThemeSpec, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(cardColor(theme))
            .border(1.dp, borderColor(theme), shape)
            .padding(12.dp),
    ) {
        Text(label, color = mutedColor(theme), fontSize = 11.sp, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(4.dp))
        Text(
            text = value,
            color = contentColor(theme),
            fontSize = 21.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(caption, color = mutedColor(theme).copy(alpha = 0.7f), fontSize = 10.sp, maxLines = 1)
    }
}

