package drained.sleeptimer.core

enum class Lang { AZ, EN }

/** Current UI language. Set from Store; read by every screen, notification and tile. */
object Loc {
    @Volatile
    var lang: Lang = Lang.EN

    /** true = system font, false = bundled Minecraftia. */
    @Volatile
    var systemFont: Boolean = false
}

/** Every user-visible string: Azerbaijani first, English second. */
enum class S(private val az: String, private val en: String) {
    ACTIVE_CHANNEL("Aktiv taymer", "Active timer"),
    WARNING_CHANNEL("Xəbərdarlıq", "Warning"),
    DONE_CHANNEL("Taymer bitdi", "Timer finished"),
    PAUSED_SUFFIX("fasilə", "paused"),
    NOTIF_PAUSE("Fasilə", "Pause"),
    NOTIF_RESUME("Davam", "Resume"),
    NOTIF_CANCEL("Ləğv et", "Cancel"),
    NOTIF_SET_TIME("Vaxt yaz", "Set time"),
    NOTIF_INPUT_HINT("30, 1:30, +10, -5", "30, 1:30, +10, -5"),
    MINUS5("−5 dəq", "−5 min"),
    PLUS5("+5 dəq", "+5 min"),
    WARN_TITLE("%d dəqiqə qaldı", "%d min left"),
    MEDIA_STILL("Media hələ oxuya bilər", "Media may still be playing"),
    TIMER_DONE("Taymer bitdi", "Timer finished"),
    TILE_TEMPLATE_LABEL("dTimer şablon %d", "dTimer template %d"),

    INTRO_HEAD("Quick Settings düyməsini əlavə etmək üçün:", "To add the Quick Settings button:"),
    INTRO_STEPS(
        "1. Ekranın yuxarısından iki dəfə aşağı çəkin.\n2. Redaktə (qələm) düyməsinə toxunun.\n3. dTimer düyməsini aktiv hissəyə sürükləyin.",
        "1. Swipe down twice from the top of the screen.\n2. Tap the edit (pencil) button.\n3. Drag the dTimer tile into the active area.",
    ),
    CONTINUE("Davam et", "Continue"),
    NOTIF_OFF(
        "Bildirişlər bağlıdır. Taymer işləyir, amma görünmür. Aç",
        "Notifications are off. The timer runs but is hidden. Open",
    ),
    INPUT_HINT("Vaxt yazın: 30, 1:30, 45s", "Type a time: 30, 1:30, 45s"),
    SET_TYPED("Yazılan vaxtı təyin et", "Set the typed time"),
    PAUSE("Fasilə", "Pause"),
    RESUME("Davam", "Resume"),
    RESET("Sıfırla", "Reset"),
    CANCEL_BTN("Ləğv et", "Cancel"),
    CONFIRM("Təsdiq et", "Confirm"),
    PAUSED_LABEL("Fasilə", "Paused"),
    DONE_LABEL("Bitdi", "Finished"),
    HOUR("saat", "hour"),
    MINUTE("dəqiqə", "minute"),
    SECOND("saniyə", "second"),
    MEDIA_STOP("Media: Stop", "Media: Stop"),
    MEDIA_PAUSE("Media: Pause", "Media: Pause"),
    END_SILENT("Sonda: səssiz", "At end: silent"),
    END_NOTIFY("Sonda: bildir", "At end: notify"),
    START("Başlat", "Start"),
    TEMPLATES("Şablonlar", "Templates"),
    SETTINGS("Ayarlar", "Settings"),
    BACK("Geri", "Back"),
    NO_TEMPLATES("Hələ şablon yoxdur.", "No templates yet."),
    DEFAULT_TAG(", standart", ", default"),
    BUTTON_TAG(", düymə %d", ", button %d"),
    NEW_TEMPLATE("Yeni şablon", "New template"),
    EDIT("Redaktə", "Edit"),
    MORE("Daha çox", "More"),
    UP("Yuxarı", "Up"),
    DOWN("Aşağı", "Down"),
    COPY("Kopyala", "Copy"),
    UNSET_DEFAULT("Standartı götür", "Remove default"),
    SET_DEFAULT("Standart et", "Set default"),
    DELETE("Sil", "Delete"),
    TEMPLATE_TITLE("Şablon", "Template"),
    NAME("Ad", "Name"),
    HOURS("Saat", "Hours"),
    MINUTES("Dəqiqə", "Minutes"),
    SECONDS("Saniyə", "Seconds"),
    DESCRIPTION("Təsvir (istəyə bağlı)", "Description (optional)"),
    TILE_NONE("Quick Settings düyməsi: yoxdur", "Quick Settings button: none"),
    TILE_NUM("Quick Settings düyməsi: %d", "Quick Settings button: %d"),
    SAVE("Yadda saxla", "Save"),
    DEFAULT_DURATION("Standart müddət (dəqiqə)", "Default duration (minutes)"),
    W1("1 dəqiqə qalmış xəbərdarlıq", "Warning 1 minute before end"),
    W5("5 dəqiqə qalmış xəbərdarlıq", "Warning 5 minutes before end"),
    W10("10 dəqiqə qalmış xəbərdarlıq", "Warning 10 minutes before end"),
    WARN_SOUND("Xəbərdarlıq səsi", "Warning sound"),
    WARN_VIB("Xəbərdarlıq vibrasiyası", "Warning vibration"),
    END_VIB("Bitəndə vibrasiya", "Vibrate when finished"),
    MEDIA_LABEL("Media girişi: %s", "Media access: %s"),
    MEDIA_ON("aktiv", "on"),
    MEDIA_OFF("deaktiv", "off"),
    MEDIA_DESC(
        "Aktiv media sessiyalarını birbaşa dayandırmağa imkan verir. Bu icazə istəyə bağlıdır. Bildirişlərin məzmunu oxunmur.",
        "Lets the app pause active media sessions directly. Optional. Notification contents are not read.",
    ),
    MEDIA_OPEN("Media girişi ayarını aç", "Open media access settings"),
    BATTERY_TITLE("Batareya optimizasiyası", "Battery optimization"),
    BATTERY_LABEL("Vəziyyət: %s", "Status: %s"),
    BATT_ON("məhdudiyyət aktivdir", "restriction is on"),
    BATT_OFF("məhdudiyyət yoxdur", "no restriction"),
    BATTERY_WHY(
        "Ekran söndükdə Android tətbiqləri məhdudlaşdırır (Doze). Bu, taymerin vaxtında bitməsinə mane ola bilər. İstisna dTimer-in fon işini sistem tərəfindən gecikdirilməsinin qarşısını alır. Tətbiq fon işini yalnız taymer aktiv olanda görür.",
        "When the screen is off, Android restricts apps (Doze). This can delay the timer end. Excluding dTimer stops the system from holding back its background work. The app only does background work while a timer is active.",
    ),
    BATTERY_OPEN("Batareya ayarını aç", "Open battery settings"),
    AUTOSTART_TITLE("Avtomatik başlatma", "Autostart"),
    AUTOSTART_WHY(
        "Xiaomi, Huawei, Oppo, Vivo və bəzi digər markalarda sistem tətbiqi arxa fonda səssizcə dayandıra bilər. Avtomatik başlatma icazəsi dTimer-in yenidən işə düşməsinə və reboundan sonra taymerin bərpa olunmasına imkan verir. Əgər telefonunuzda bu ekran tapılmasa, tətbiq məlumatları açılacaq.",
        "On Xiaomi, Huawei, Oppo, Vivo and some other brands, the system can silently stop apps in the background. Autostart lets dTimer start again and restore the timer after a reboot. If your phone has no such screen, the app details page opens instead.",
    ),
    AUTOSTART_OPEN("Avtomatik başlatma ayarını aç", "Open autostart settings"),
    NOTIF_SETTINGS("Bildiriş ayarları", "Notification settings"),
    TEMPLATES_NOTE(
        "Şablon düymələri (1–4) Quick Settings redaktorundan əlavə olunur.",
        "Template buttons (1–4) are added from the Quick Settings editor.",
    ),
    EXPORT("İxrac", "Export"),
    IMPORT("İdxal", "Import"),
    EXPORTED("İxrac edildi", "Exported"),
    EXPORT_FAIL("İxrac alınmadı", "Export failed"),
    IMPORTED("İdxal edildi", "Imported"),
    IMPORT_FAIL("Fayl düzgün deyil", "Invalid file"),
    TIME_HINT("Dəqiqə və ya 1:30", "Minutes or 1:30"),
    SET_TIME_BTN("Vaxtı təyin et", "Set time"),
    CLOSE("Bağla", "Close"),
    FONT_SYSTEM("Sistem fontunu istifadə et", "Use system font"),
    ADD_WIDGET("Widget əlavə et", "Add widget"),
    WIDGET_UNSUPPORTED(
        "Bu launcher widget yerləşdirməyi dəstəkləmir. Widget siyahısından əlavə edin.",
        "This launcher cannot place widgets directly. Add it from the widget list.",
    ),
    SETUP_NOTE("Bunları sonra Ayarlardan dəyişə bilərsiniz.", "You can change these later in Settings.");

    val text: String get() = if (Loc.lang == Lang.EN) en else az

    fun fmt(vararg args: Any): String = text.format(*args)
}
