package com.metroharta.metrokeyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metroharta.metrokeyboard.data.KeyboardLayout
import com.metroharta.metrokeyboard.data.Rewards
import com.metroharta.metrokeyboard.data.Stats
import com.metroharta.metrokeyboard.data.ThemeSpec

// ---------------------------------------------------------------------------------------------
// Themes
// ---------------------------------------------------------------------------------------------

@Composable
fun ThemesScreen(state: AppState, modifier: Modifier = Modifier) {
    val theme = state.theme
    Column(modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(4.dp))
        ScreenHeader(
            overline = "ГАРДЕРОБ КЛАВИАТУРЫ",
            title = "Темы",
            subtitle = "6 бесплатных и 6 бонусных. Бонусные открываются за набранные символы и замены слов.",
            theme = theme,
        )
        Spacer(Modifier.height(14.dp))
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            items(state.themes, key = { it.id }) { item ->
                ThemeCard(item, state)
            }
        }
    }
}

@Composable
private fun ThemeCard(item: ThemeSpec, state: AppState) {
    val ui = state.theme
    val unlocked = Rewards.isUnlocked(item, state.stats)
    val selected = item.id == state.themeId
    val shape = RoundedCornerShape(24.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardColor(ui))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) ui.accent.toColor() else borderColor(ui),
                shape = shape,
            )
            .clickable(enabled = unlocked) { state.selectTheme(item.id) }
            .padding(14.dp),
    ) {
        Box(Modifier.fillMaxWidth().height(108.dp)) {
            KeyboardPreview(item, state.layout, Modifier.fillMaxSize(), maxRows = 4)
            Row(
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (selected) {
                    Pill("Выбрано", item.accent.toColor(), item.accentText.toColor())
                }
                if (item.isBonus) {
                    if (unlocked) {
                        Pill("Открыта", item.accent.toColor(), item.accentText.toColor())
                    } else {
                        Pill("Бонус", Color.Black.copy(alpha = 0.5f), Color.White)
                    }
                } else {
                    Pill("Бесплатно", Color.Black.copy(alpha = 0.42f), Color.White)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = item.name,
                    color = contentColor(ui),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(item.description, color = mutedColor(ui), fontSize = 13.sp, lineHeight = 18.sp)
            }
            if (selected) {
                Spacer(Modifier.width(10.dp))
                Box(
                    modifier = Modifier.size(28.dp).clip(CircleShape).background(ui.accent.toColor()),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Check, contentDescription = "Выбрано", tint = ui.accentText.toColor(), modifier = Modifier.size(18.dp))
                }
            } else if (!unlocked) {
                Spacer(Modifier.width(10.dp))
                Icon(Icons.Filled.Lock, contentDescription = "Закрыто", tint = mutedColor(ui), modifier = Modifier.size(20.dp))
            }
        }
        if (item.isBonus && !unlocked) {
            Spacer(Modifier.height(10.dp))
            RequirementProgress(item, state.stats, ui)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Layouts
// ---------------------------------------------------------------------------------------------

@Composable
fun LayoutsScreen(state: AppState, modifier: Modifier = Modifier) {
    val theme = state.theme
    var query by remember { mutableStateOf("") }
    var group by remember { mutableStateOf("Все") }
    val groups = remember(state.layouts) {
        listOf(
            "Все" to state.layouts.size,
            "Латиница" to state.layouts.count { it.group == "Латиница" },
            "Кириллица" to state.layouts.count { it.group == "Кириллица" },
            "Другие" to state.layouts.count { it.group == "Другие" },
        )
    }
    val filtered = remember(query, group, state.layouts) {
        val q = query.trim().lowercase()
        state.layouts.filter { layout ->
            val matchesGroup = group == "Все" || layout.group == group
            val matchesQuery = q.isEmpty() ||
                layout.name.lowercase().contains(q) ||
                layout.native.lowercase().contains(q) ||
                layout.language.lowercase().contains(q) ||
                layout.locale.lowercase().contains(q) ||
                layout.id.lowercase().contains(q) ||
                layout.rows.any { it.lowercase().contains(q) }
            matchesGroup && matchesQuery
        }
    }

    Column(modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(4.dp))
        ScreenHeader(
            overline = "80 РАСКЛАДОК",
            title = "Раскладки",
            subtitle = "Латиница, кириллица и другие письменности. Найдите свою по названию, языку или букве.",
            theme = theme,
        )
        Spacer(Modifier.height(12.dp))
        SearchField(query, { query = it }, theme)
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            groups.forEach { (name, count) ->
                FilterChip("$name · $count", selected = group == name, theme = theme) { group = name }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (filtered.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Ничего не найдено. Попробуйте другой запрос.", color = mutedColor(theme), fontSize = 14.sp)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(9.dp),
                contentPadding = PaddingValues(bottom = 20.dp),
            ) {
                items(filtered, key = { it.id }) { layout ->
                    LayoutCard(
                        layout = layout,
                        selected = layout.id == state.layoutId,
                        theme = theme,
                        onClick = { state.selectLayout(layout.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SearchField(query: String, onQueryChange: (String) -> Unit, theme: ThemeSpec) {
    val shape = RoundedCornerShape(16.dp)
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = TextStyle(color = contentColor(theme), fontSize = 15.sp),
        cursorBrush = SolidColor(theme.accent.toColor()),
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(cardColor(theme))
                    .border(1.dp, borderColor(theme), shape)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = mutedColor(theme), modifier = Modifier.size(19.dp))
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text("Поиск: язык, название, буква…", color = mutedColor(theme), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    innerTextField()
                }
            }
        },
    )
}

@Composable
private fun FilterChip(text: String, selected: Boolean, theme: ThemeSpec, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = Modifier
            .clip(shape)
            .background(if (selected) theme.accent.toColor() else cardColor(theme))
            .border(1.dp, if (selected) Color.Transparent else borderColor(theme), shape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = if (selected) theme.accentText.toColor() else contentColor(theme),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
private fun LayoutCard(
    layout: KeyboardLayout,
    selected: Boolean,
    theme: ThemeSpec,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardColor(theme))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) theme.accent.toColor() else borderColor(theme),
                shape = shape,
            )
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(theme.accent.toColor().copy(alpha = if (theme.isDark) 0.18f else 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = layout.locale.take(2).uppercase(),
                color = theme.accent.toColor(),
                fontSize = 13.sp,
                fontWeight = FontWeight.ExtraBold,
            )
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = layout.name,
                    color = contentColor(theme),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Pill(
                    text = layout.group,
                    background = contentColor(theme).copy(alpha = 0.08f),
                    foreground = mutedColor(theme),
                )
            }
            Spacer(Modifier.height(2.dp))
            Text(
                text = "${layout.native} · ${layout.language} · ${layout.rows.size} ряда",
                color = mutedColor(theme),
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(7.dp))
            KeycapStrip(layout.sample, theme, maxKeys = 7)
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(if (selected) theme.accent.toColor() else Color.Transparent)
                .border(1.5.dp, if (selected) theme.accent.toColor() else mutedColor(theme).copy(alpha = 0.5f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(Icons.Filled.Check, contentDescription = "Выбрано", tint = theme.accentText.toColor(), modifier = Modifier.size(16.dp))
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Rewards
// ---------------------------------------------------------------------------------------------

@Composable
fun RewardsScreen(state: AppState, onNavigate: (MetroTab) -> Unit, modifier: Modifier = Modifier) {
    val theme = state.theme
    val stats = state.stats
    val bonus = remember(state.themes) { state.themes.filter { it.isBonus } }
    Column(modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        Spacer(Modifier.height(4.dp))
        ScreenHeader(
            overline = "НАГРАДЫ ЗА НАБОР",
            title = "Твои бонусы",
            subtitle = "Каждый символ и каждое слово, исправленное автозаменой, приближают новую тему.",
            theme = theme,
        )
        Spacer(Modifier.height(12.dp))
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(11.dp),
            contentPadding = PaddingValues(bottom = 20.dp),
        ) {
            item { RewardsHeroCard(state, stats, theme) }
            item {
                Text(
                    text = "БОНУСНЫЕ ТЕМЫ",
                    color = theme.accent.toColor(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                    modifier = Modifier.padding(top = 6.dp, bottom = 1.dp),
                )
            }
            items(bonus, key = { it.id }) { item ->
                BonusThemeCard(item, stats, state, theme, onNavigate)
            }
            item { RewardsInfoNote(theme) }
        }
    }
}

@Composable
private fun RewardsHeroCard(state: AppState, stats: Stats, theme: ThemeSpec) {
    val unlocked = Rewards.unlockedCount(state.themes, stats)
    val next = Rewards.nextLockedBonus(state.themes, stats)
    val shape = RoundedCornerShape(26.dp)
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
                    text = "КОЛЛЕКЦИЯ",
                    color = theme.accent.toColor(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.6.sp,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Открыто $unlocked из ${state.themes.size} тем",
                    color = contentColor(theme),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                )
            }
            Box(
                modifier = Modifier.size(42.dp).clip(CircleShape).background(theme.accent.toColor()),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.Star, contentDescription = null, tint = theme.accentText.toColor(), modifier = Modifier.size(23.dp))
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigCounter(formatCount(stats.charsTyped), "символов набрано", theme, Modifier.weight(1f))
            BigCounter(formatCount(stats.wordsReplaced), "слов заменено", theme, Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = "Автозамена исправила ${formatCount(stats.autocorrectAccepted)} слов",
            color = mutedColor(theme),
            fontSize = 12.sp,
        )
        Spacer(Modifier.height(12.dp))
        ProgressBar(unlocked.toFloat() / state.themes.size.toFloat(), theme, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        if (next != null) {
            Text(
                text = "Следующая цель — «${next.name}»",
                color = contentColor(theme),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(8.dp))
            RequirementProgress(next, stats, theme)
        } else {
            Text(
                text = "Все бонусные темы открыты. Отличная работа!",
                color = contentColor(theme),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun BigCounter(value: String, label: String, theme: ThemeSpec, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(contentColor(theme).copy(alpha = 0.06f))
            .padding(12.dp),
    ) {
        Text(
            text = value,
            color = contentColor(theme),
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(2.dp))
        Text(label, color = mutedColor(theme), fontSize = 11.sp, lineHeight = 15.sp)
    }
}

@Composable
private fun RequirementProgress(item: ThemeSpec, stats: Stats, theme: ThemeSpec) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        RequirementLine(
            label = "Символы",
            value = "${formatCount(minOf(stats.charsTyped, item.requiredChars.toLong()))} / ${formatCount(item.requiredChars.toLong())}",
            progress = Rewards.charsProgress(item, stats),
            theme = theme,
        )
        RequirementLine(
            label = "Замены слов",
            value = "${formatCount(minOf(stats.wordsReplaced, item.requiredReplacements.toLong()))} / ${formatCount(item.requiredReplacements.toLong())}",
            progress = Rewards.replacementsProgress(item, stats),
            theme = theme,
        )
    }
}

@Composable
private fun RequirementLine(label: String, value: String, progress: Float, theme: ThemeSpec) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = mutedColor(theme), fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            Text(value, color = contentColor(theme), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(5.dp))
        ProgressBar(progress, theme, Modifier.fillMaxWidth())
    }
}

@Composable
private fun BonusThemeCard(
    item: ThemeSpec,
    stats: Stats,
    state: AppState,
    theme: ThemeSpec,
    onNavigate: (MetroTab) -> Unit,
) {
    val unlocked = Rewards.isUnlocked(item, stats)
    val selected = state.themeId == item.id
    val shape = RoundedCornerShape(22.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardColor(theme))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) theme.accent.toColor() else borderColor(theme),
                shape = shape,
            )
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(item.name, color = contentColor(theme), fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(2.dp))
                Text(item.description, color = mutedColor(theme), fontSize = 12.sp, lineHeight = 17.sp)
            }
            Spacer(Modifier.width(10.dp))
            if (unlocked) {
                if (selected) {
                    Pill("Выбрана", theme.accent.toColor(), theme.accentText.toColor())
                } else {
                    GradientButton(
                        text = "Выбрать",
                        theme = theme,
                        onClick = { if (state.selectTheme(item.id)) onNavigate(MetroTab.THEMES) },
                        modifier = Modifier.height(38.dp),
                    )
                }
            } else {
                Pill("Закрыто", contentColor(theme).copy(alpha = 0.08f), mutedColor(theme))
            }
        }
        if (!unlocked) {
            Spacer(Modifier.height(10.dp))
            RequirementProgress(item, stats, theme)
        } else if (!selected) {
            Spacer(Modifier.height(8.dp))
            Text("Тема открыта и доступна во вкладке «Темы».", color = mutedColor(theme), fontSize = 12.sp)
        }
    }
}

@Composable
private fun RewardsInfoNote(theme: ThemeSpec) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardColor(theme))
            .border(1.dp, borderColor(theme), shape)
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(Icons.Filled.Info, contentDescription = null, tint = theme.accent.toColor(), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Символы считаются при каждом нажатии буквы, цифры, знака или пробела в Metro Keyboard. Замены — когда автозамена или подсказка исправила слово. Прогресс хранится только на этом устройстве.",
            color = mutedColor(theme),
            fontSize = 12.sp,
            lineHeight = 17.sp,
        )
    }
}
