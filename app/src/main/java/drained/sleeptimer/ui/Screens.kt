package drained.sleeptimer.ui

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import drained.sleeptimer.R
import drained.sleeptimer.core.Lang
import drained.sleeptimer.core.Loc
import drained.sleeptimer.core.S
import drained.sleeptimer.core.Status
import drained.sleeptimer.core.Template
import drained.sleeptimer.core.Templates
import drained.sleeptimer.core.TimeText
import drained.sleeptimer.data.Store
import drained.sleeptimer.timer.TimerController
import drained.sleeptimer.widget.Widgets
import kotlinx.coroutines.delay
import java.util.UUID

private val Fg = Color.White
private val Dim = Color(0xFFA0A0A0)
private val Line = Color(0xFF303030)
private val Off = Color(0xFF555555)
private val Minecraft = FontFamily(Font(R.font.minecraftia))

/** The app font, or the system font when the user chose that in Settings. */
private val Pixel: FontFamily get() = if (Loc.systemFont) FontFamily.Default else Minecraft

private const val ROW = 52 // fixed heights keep the layout still when the language changes

@Composable
private fun Label(text: String, size: TextUnit = 16.sp, color: Color = Fg, modifier: Modifier = Modifier) =
    BasicText(text, modifier, TextStyle(fontFamily = Pixel, color = color, fontSize = size))

@Composable
private fun Btn(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    filled: Boolean = false,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed && enabled) 0.96f else 1f, tween(120), label = "scale")
    val bg by animateColorAsState(if (filled) Fg else Color.Black, tween(220), label = "bg")
    val fg by animateColorAsState(
        when {
            filled -> Color.Black
            enabled -> Fg
            else -> Off
        },
        tween(220),
        label = "fg",
    )
    Box(
        modifier
            .height(ROW.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .background(bg)
            .border(1.dp, Line)
            .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text,
            style = TextStyle(fontFamily = Pixel, color = fg, fontSize = 16.sp, textAlign = TextAlign.Center),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun Buttons(content: @Composable RowScope.() -> Unit) =
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), content = content)

@Composable
private fun Field(value: String, hint: String, numeric: Boolean = false, onChange: (String) -> Unit) {
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = TextStyle(fontFamily = Pixel, color = Fg, fontSize = 18.sp),
        cursorBrush = SolidColor(Fg),
        keyboardOptions = KeyboardOptions(keyboardType = if (numeric) KeyboardType.Number else KeyboardType.Text),
        modifier = Modifier.fillMaxWidth().height(ROW.dp).border(1.dp, Line).padding(horizontal = 14.dp),
        decorationBox = { inner ->
            Box(Modifier.fillMaxSize(), Alignment.CenterStart) {
                if (value.isEmpty()) {
                    BasicText(
                        hint,
                        style = TextStyle(fontFamily = Pixel, color = Dim, fontSize = 18.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                inner()
            }
        },
    )
}

@Composable
private fun Toggle(text: String, on: Boolean, onChange: (Boolean) -> Unit) {
    val box by animateColorAsState(if (on) Fg else Color.Black, tween(220), label = "toggle")
    Row(
        Modifier.fillMaxWidth().height(ROW.dp).clickable { onChange(!on) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            text,
            Modifier.weight(1f),
            TextStyle(fontFamily = Pixel, color = Fg, fontSize = 16.sp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Box(Modifier.size(20.dp).border(1.dp, Fg).background(box))
    }
}

@Composable
private fun LangToggle(onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clickable(onClick = onClick), Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.ic_globe),
            contentDescription = null,
            colorFilter = ColorFilter.tint(Fg),
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun Page(
    title: String,
    back: (() -> Unit)?,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (back != null) BackHandler(onBack = back)
    Box(Modifier.fillMaxSize().background(Color.Black).safeDrawingPadding().imePadding(), Alignment.TopCenter) {
        Column(
            Modifier.widthIn(max = 520.dp).fillMaxWidth().verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(Modifier.height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                BasicText(
                    title, Modifier.weight(1f),
                    TextStyle(fontFamily = Pixel, color = Fg, fontSize = 24.sp, fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                action?.invoke()
                if (back != null) {
                    Label(S.BACK.text, color = Dim, modifier = Modifier.clickable(onClick = back).padding(12.dp))
                }
            }
            content()
        }
    }
}

private fun firstScreen(store: Store): String = when {
    !store.flag("seenIntro") -> "intro"
    !store.flag("seenSetup") -> "setup"
    else -> "main"
}

@Composable
fun App(host: MainActivity, store: Store, version: Int) {
    var screen by rememberSaveable { mutableStateOf(firstScreen(store)) }
    var edits by remember { mutableIntStateOf(0) }
    val tick = version + edits                      // reading both makes outside changes recompose
    val refresh: () -> Unit = { edits++ }
    AnimatedContent(
        targetState = screen,
        transitionSpec = {
            (fadeIn(tween(280)) + slideInHorizontally(tween(280)) { it / 10 }) togetherWith
                (fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { -it / 10 })
        },
        label = "screens",
    ) { target ->
        when (target) {
            "intro" -> Intro { store.setFlag("seenIntro", true); screen = "setup" }
            "setup" -> Setup(host) { store.setFlag("seenSetup", true); screen = "main" }
            "templates" -> TemplatesScreen(store, tick, refresh) { screen = "main" }
            "settings" -> SettingsScreen(host, store, tick, refresh) { screen = "main" }
            else -> Main(host, store, tick, refresh) { screen = it }
        }
    }
}

@Composable
private fun Intro(done: () -> Unit) = Page("dTimer", null) {
    Label(S.INTRO_HEAD.text)
    Label(S.INTRO_STEPS.text, color = Dim)
    Btn(S.CONTINUE.text, Modifier.fillMaxWidth(), filled = true, onClick = done)
}

/** First run only: battery optimization and autostart, both explained before the app is used. */
@Composable
private fun Setup(host: MainActivity, done: () -> Unit) = Page("dTimer", null) {
    SectionTitle(S.BATTERY_TITLE.text)
    Label(S.BATTERY_WHY.text, 14.sp, Dim)
    Btn(S.BATTERY_OPEN.text, Modifier.fillMaxWidth()) { host.openBattery() }
    SectionTitle(S.AUTOSTART_TITLE.text)
    Label(S.AUTOSTART_WHY.text, 14.sp, Dim)
    Btn(S.AUTOSTART_OPEN.text, Modifier.fillMaxWidth()) { host.openAutostart() }
    Label(S.SETUP_NOTE.text, 14.sp, Dim)
    Btn(S.CONTINUE.text, Modifier.fillMaxWidth(), filled = true, onClick = done)
}

@Composable
private fun Main(host: MainActivity, store: Store, version: Int, refresh: () -> Unit, go: (String) -> Unit) {
    val state = TimerController.state
    var left by remember { mutableLongStateOf(TimerController.remaining()) }
    LaunchedEffect(version, state) {
        while (true) {
            left = TimerController.remaining()
            delay(200)
        }
    }
    var draft by rememberSaveable { mutableStateOf(store.quickSeconds()) }
    var text by rememberSaveable { mutableStateOf("") }
    var confirmCancel by remember { mutableStateOf(false) }
    var stopMedia by remember { mutableStateOf(store.flag("stopMedia")) }
    var silentEnd by remember { mutableStateOf(store.flag("silentFinish")) }
    LaunchedEffect(confirmCancel) { if (confirmCancel) { delay(3000); confirmCancel = false } }
    val typed = TimeText.parse(text)

    fun step(delta: Long) {
        text = ""
        draft = (draft + delta).coerceIn(0, 359999)
    }

    Page(
        title = "dTimer",
        back = null,
        action = {
            LangToggle {
                store.lang = if (store.lang == Lang.AZ) Lang.EN else Lang.AZ
                TimerController.sync()
                Widgets.refresh(host)
                refresh()
            }
        },
    ) {
        if (!host.notificationsAllowed()) {
            Btn(S.NOTIF_OFF.text, Modifier.fillMaxWidth()) { host.openNotificationSettings() }
        }
        Spacer(Modifier.height(20.dp))
        BasicText(
            TimeText.format(if (state.active) left else (typed?.takeIf { it.sign == 0 }?.ms ?: draft * 1000)),
            Modifier.fillMaxWidth(),
            TextStyle(fontFamily = Pixel, color = Fg, fontSize = 44.sp, textAlign = TextAlign.Center),
            maxLines = 1,
        )
        Box(Modifier.fillMaxWidth().height(22.dp), Alignment.Center) {
            Label(
                when (state.status) {
                    Status.PAUSED -> S.PAUSED_LABEL.text
                    Status.COMPLETED -> S.DONE_LABEL.text
                    else -> ""
                },
                14.sp,
                Dim,
            )
        }
        Field(text, S.INPUT_HINT.text) { text = it }

        if (state.active) {
            Btn(S.SET_TYPED.text, Modifier.fillMaxWidth(), enabled = typed != null) {
                typed?.let {
                    if (it.sign == 0) TimerController.setDuration(it.ms) else TimerController.adjust(it.sign * it.ms)
                    text = ""
                }
            }
            Buttons {
                listOf(-5L, -1L, 1L, 5L).forEach { m ->
                    Btn(if (m > 0) "+$m" else "$m", Modifier.weight(1f)) { TimerController.adjust(m * 60_000) }
                }
            }
            Buttons {
                Btn(
                    if (state.status == Status.PAUSED) S.RESUME.text else S.PAUSE.text,
                    Modifier.weight(1f), filled = true,
                ) {
                    if (state.status == Status.PAUSED) TimerController.resume() else TimerController.pause()
                }
                Btn(S.RESET.text, Modifier.weight(1f)) { TimerController.reset() }
                Btn(if (confirmCancel) S.CONFIRM.text else S.CANCEL_BTN.text, Modifier.weight(1f)) {
                    if (confirmCancel) TimerController.cancel()
                    confirmCancel = !confirmCancel
                }
            }
        } else {
            listOf(3600L to S.HOUR.text, 60L to S.MINUTE.text, 1L to S.SECOND.text).forEach { (unit, name) ->
                Buttons {
                    Btn("−", Modifier.weight(1f)) { step(-unit) }
                    Btn(name, Modifier.weight(2f), enabled = false) {}
                    Btn("+", Modifier.weight(1f)) { step(unit) }
                }
            }
            Buttons {
                Btn(if (stopMedia) S.MEDIA_STOP.text else S.MEDIA_PAUSE.text, Modifier.weight(1f)) {
                    stopMedia = !stopMedia
                    store.setFlag("stopMedia", stopMedia)
                }
                Btn(if (silentEnd) S.END_SILENT.text else S.END_NOTIFY.text, Modifier.weight(1f)) {
                    silentEnd = !silentEnd
                    store.setFlag("silentFinish", silentEnd)
                }
            }
            val ms = if (text.isEmpty()) draft * 1000 else typed?.takeIf { it.sign == 0 }?.ms ?: 0L
            Btn(S.START.text, Modifier.fillMaxWidth(), enabled = ms >= 1000, filled = true) {
                TimerController.start(ms)
                text = ""
            }
        }
        Spacer(Modifier.height(12.dp))
        Buttons {
            Btn(S.TEMPLATES.text, Modifier.weight(1f)) { go("templates") }
            Btn(S.SETTINGS.text, Modifier.weight(1f)) { go("settings") }
        }
    }
}

@Composable
private fun TemplatesScreen(store: Store, version: Int, refresh: () -> Unit, back: () -> Unit) {
    var editing by remember { mutableStateOf<Template?>(null) }
    var menu by remember { mutableStateOf("") }
    val list = remember(version) { store.templates }

    fun save(new: List<Template>) {
        store.templates = new
        refresh()
        drained.sleeptimer.tile.Tiles.refresh(store.appContext)
    }

    val current = editing
    if (current != null) {
        Editor(current, { editing = null }) { save(Templates.upsert(list, it)); editing = null }
        return
    }
    Page(S.TEMPLATES.text, back) {
        Btn(S.NEW_TEMPLATE.text, Modifier.fillMaxWidth(), filled = true) {
            editing = Template(UUID.randomUUID().toString(), "", 1800)
        }
        if (list.isEmpty()) Label(S.NO_TEMPLATES.text, color = Dim)
        list.forEach { t ->
            val isDefault = t.id == store.defaultTemplateId
            Column(
                Modifier.fillMaxWidth().border(1.dp, Line).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Label(t.name, 18.sp)
                Label(
                    TimeText.format(t.seconds * 1000) +
                        (if (isDefault) S.DEFAULT_TAG.text else "") +
                        (if (t.tileSlot > 0) S.BUTTON_TAG.fmt(t.tileSlot) else ""),
                    color = Dim,
                )
                if (t.description.isNotEmpty()) Label(t.description, 14.sp, Dim)
                Buttons {
                    Btn(S.START.text, Modifier.weight(1f), enabled = !TimerController.state.active) {
                        TimerController.start(t.seconds * 1000); back()
                    }
                    Btn(S.EDIT.text, Modifier.weight(1f)) { editing = t }
                    Btn(S.MORE.text, Modifier.weight(1f)) { menu = if (menu == t.id) "" else t.id }
                }
                if (menu == t.id) {
                    Buttons {
                        Btn(S.UP.text, Modifier.weight(1f)) { save(Templates.move(list, t.id, -1)) }
                        Btn(S.DOWN.text, Modifier.weight(1f)) { save(Templates.move(list, t.id, 1)) }
                        Btn(S.COPY.text, Modifier.weight(1f)) { save(Templates.copy(list, t.id, UUID.randomUUID().toString())) }
                    }
                    Buttons {
                        Btn(if (isDefault) S.UNSET_DEFAULT.text else S.SET_DEFAULT.text, Modifier.weight(1f)) {
                            store.defaultTemplateId = if (isDefault) "" else t.id
                            save(list)
                        }
                        Btn(S.DELETE.text, Modifier.weight(1f)) { save(list.filter { it.id != t.id }); menu = "" }
                    }
                }
            }
        }
    }
}

@Composable
private fun Editor(t: Template, back: () -> Unit, save: (Template) -> Unit) {
    var name by rememberSaveable { mutableStateOf(t.name) }
    var h by rememberSaveable { mutableStateOf((t.seconds / 3600).toString()) }
    var m by rememberSaveable { mutableStateOf((t.seconds / 60 % 60).toString()) }
    var s by rememberSaveable { mutableStateOf((t.seconds % 60).toString()) }
    var description by rememberSaveable { mutableStateOf(t.description) }
    var slot by rememberSaveable { mutableIntStateOf(t.tileSlot) }
    fun num(v: String): Long = if (v.isEmpty()) 0L else v.toLongOrNull() ?: -1L
    val hours = num(h)
    val minutes = num(m)
    val secs = num(s)
    val total = if (hours in 0L..99L && minutes in 0L..59L && secs in 0L..59L) {
        hours * 3600 + minutes * 60 + secs
    } else 0L

    Page(S.TEMPLATE_TITLE.text, back) {
        Field(name, S.NAME.text) { name = it.take(60) }
        Label(S.HOURS.text, color = Dim)
        Field(h, "0", numeric = true) { h = it.take(2) }
        Label(S.MINUTES.text, color = Dim)
        Field(m, "0", numeric = true) { m = it.take(2) }
        Label(S.SECONDS.text, color = Dim)
        Field(s, "0", numeric = true) { s = it.take(2) }
        Field(description, S.DESCRIPTION.text) { description = it.take(200) }
        Btn(if (slot == 0) S.TILE_NONE.text else S.TILE_NUM.fmt(slot), Modifier.fillMaxWidth()) {
            slot = (slot + 1) % (Templates.SLOTS + 1)
        }
        Btn(S.SAVE.text, Modifier.fillMaxWidth(), enabled = name.isNotBlank() && total > 0, filled = true) {
            save(Template(t.id, name.trim(), total, description.trim(), slot))
        }
    }
}

/**
 * A switch whose state lives in this composable, so it changes on the same frame it is tapped.
 * The value is still written to preferences, which is where the rest of the app reads it.
 */
@Composable
private fun FlagRow(store: Store, key: String, text: String, version: Int, onChanged: () -> Unit) {
    val default = Store.FLAGS.firstOrNull { it.first == key }?.second ?: false
    var on by remember(key, version) { mutableStateOf(store.flag(key, default)) }
    Toggle(text, on) { newValue ->
        on = newValue
        store.setFlag(key, newValue)
        TimerController.sync()
        Widgets.refresh(store.appContext)
        onChanged()
    }
}

@Composable
private fun SectionTitle(text: String) = Label(text, 18.sp, modifier = Modifier.padding(top = 8.dp))

@Composable
private fun SettingsScreen(host: MainActivity, store: Store, version: Int, refresh: () -> Unit, back: () -> Unit) {
    var duration by remember(version) { mutableStateOf("${store.defaultSeconds / 60}") }
    fun toast(t: String) = Toast.makeText(host, t, Toast.LENGTH_SHORT).show()
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                host.contentResolver.openOutputStream(uri)!!.use { it.write(store.export().toByteArray()) }
            }.onSuccess { toast(S.EXPORTED.text) }.onFailure { toast(S.EXPORT_FAIL.text) }
        }
    }
    val importer = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val bytes = host.contentResolver.openInputStream(uri)!!.use { it.readBytes() }
                require(bytes.size <= 200_000)
                store.import(String(bytes, Charsets.UTF_8))
            }.onSuccess {
                toast(S.IMPORTED.text)
                Widgets.refresh(host)
                drained.sleeptimer.tile.Tiles.refresh(store.appContext)
                refresh()
            }.onFailure { toast(S.IMPORT_FAIL.text) }
        }
    }

    val batteryRestricted = !host.batteryUnrestricted()

    Page(S.SETTINGS.text, back) {
        Label(S.DEFAULT_DURATION.text, color = Dim)
        Field(duration, "30", numeric = true) {
            duration = it.take(4)
            duration.toLongOrNull()?.takeIf { v -> v in 1..5999 }?.let { v -> store.defaultSeconds = v * 60 }
        }
        FlagRow(store, "warn1", S.W1.text, version, refresh)
        FlagRow(store, "warn5", S.W5.text, version, refresh)
        FlagRow(store, "warn10", S.W10.text, version, refresh)
        FlagRow(store, "warnSound", S.WARN_SOUND.text, version, refresh)
        FlagRow(store, "warnVibrate", S.WARN_VIB.text, version, refresh)
        FlagRow(store, "endVibrate", S.END_VIB.text, version, refresh)
        FlagRow(store, "systemFont", S.FONT_SYSTEM.text, version, refresh)

        SectionTitle(S.BATTERY_TITLE.text)
        Label(S.BATTERY_LABEL.fmt(if (batteryRestricted) S.BATT_ON.text else S.BATT_OFF.text), 14.sp, Dim)
        Label(S.BATTERY_WHY.text, 14.sp, Dim)
        Btn(S.BATTERY_OPEN.text, Modifier.fillMaxWidth()) { host.openBattery() }

        SectionTitle(S.AUTOSTART_TITLE.text)
        Label(S.AUTOSTART_WHY.text, 14.sp, Dim)
        Btn(S.AUTOSTART_OPEN.text, Modifier.fillMaxWidth()) { host.openAutostart() }

        SectionTitle(S.MEDIA_LABEL.fmt(if (host.hasMediaAccess()) S.MEDIA_ON.text else S.MEDIA_OFF.text))
        Label(S.MEDIA_DESC.text, 14.sp, Dim)
        Btn(S.MEDIA_OPEN.text, Modifier.fillMaxWidth()) { host.openMediaAccess() }

        Btn(S.NOTIF_SETTINGS.text, Modifier.fillMaxWidth()) { host.openNotificationSettings() }
        Btn(S.ADD_WIDGET.text, Modifier.fillMaxWidth()) {
            if (!host.addWidget()) toast(S.WIDGET_UNSUPPORTED.text)
        }
        Label(S.TEMPLATES_NOTE.text, 14.sp, Dim)
        Buttons {
            Btn(S.EXPORT.text, Modifier.weight(1f)) { export.launch("dtimer-backup.json") }
            Btn(S.IMPORT.text, Modifier.weight(1f)) {
                importer.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            }
        }

        Spacer(Modifier.height(16.dp))
        BasicText(
            "azturk01",
            Modifier.fillMaxWidth().padding(vertical = 12.dp).clickable { host.openUrl("https://github.com/azturk01") },
            TextStyle(
                fontFamily = Pixel,
                color = Dim,
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                textDecoration = TextDecoration.Underline,
            ),
        )
    }
}
