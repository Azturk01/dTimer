package drained.sleeptimer.ui

import android.Manifest
import android.app.NotificationManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import drained.sleeptimer.data.Store
import drained.sleeptimer.media.MediaStopper
import drained.sleeptimer.timer.TimerController
import drained.sleeptimer.widget.WidgetReceiver

class MainActivity : ComponentActivity() {
    /** Bumped whenever something outside Compose changes, so the screens re-read it. */
    private var version by mutableIntStateOf(0)
    private val changed: () -> Unit = { version++ }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(Color.BLACK)
        enableEdgeToEdge(bars, bars)
        TimerController.init(this)
        val store = Store(this)
        if (savedInstanceState == null) askNotifications()
        setContent { App(this, store, version) }
    }

    override fun onStart() {
        super.onStart()
        TimerController.observe(changed)
    }

    /** Also runs after the permission dialog and after returning from system settings. */
    override fun onResume() {
        super.onResume()
        TimerController.sync()
        version++
    }

    override fun onStop() {
        TimerController.remove(changed)
        super.onStop()
    }

    fun notificationsAllowed() =
        getSystemService(NotificationManager::class.java).areNotificationsEnabled()

    fun hasMediaAccess() = MediaStopper.hasAccess(this)

    fun batteryUnrestricted() =
        getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(packageName)

    private fun askNotifications() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
    }

    fun openNotificationSettings() =
        open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))

    fun openMediaAccess() = open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))

    fun openBattery() = open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))

    fun openAppDetails() =
        open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))

    fun openUrl(url: String) = open(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    /**
     * Android has no public autostart API. Known OEM screens are tried in order;
     * if none opens on this phone, the app details page is shown instead.
     */
    fun openAutostart() {
        for ((pkg, cls) in AUTOSTART_SCREENS) {
            val intent = Intent().setComponent(ComponentName(pkg, cls))
            if (runCatching { startActivity(intent) }.isSuccess) return
        }
        openAppDetails()
    }

    /** Asks the launcher to place the widget. Returns false when the launcher cannot do it. */
    fun addWidget(): Boolean {
        val mgr = getSystemService(AppWidgetManager::class.java) ?: return false
        if (!mgr.isRequestPinAppWidgetSupported) return false
        return mgr.requestPinAppWidget(ComponentName(this, WidgetReceiver::class.java), null, null)
    }

    private fun open(i: Intent) {
        runCatching { startActivity(i) }
    }

    companion object {
        private val AUTOSTART_SCREENS = listOf(
            "com.miui.securitycenter" to "com.miui.permcenter.autostart.AutoStartManagementActivity",
            "com.huawei.systemmanager" to "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity",
            "com.huawei.systemmanager" to "com.huawei.systemmanager.optimize.process.ProtectActivity",
            "com.coloros.safecenter" to "com.coloros.safecenter.permission.startup.StartupAppListActivity",
            "com.oppo.safe" to "com.oppo.safe.permission.startup.StartupAppListActivity",
            "com.vivo.permissionmanager" to "com.vivo.permissionmanager.activity.BgStartUpManagerActivity",
            "com.asus.mobilemanager" to "com.asus.mobilemanager.autostart.AutoStartActivity",
        )
    }
}
