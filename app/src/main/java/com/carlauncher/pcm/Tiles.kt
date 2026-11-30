package com.carlauncher.pcm

import android.content.ComponentName
import android.content.Intent
import android.content.pm.ResolveInfo
import android.net.Uri
import android.provider.AlarmClock
import android.provider.Settings

/** One installed app that has a launcher entry. */
class AppEntry(
    val label: String,
    val component: ComponentName,
    val info: ResolveInfo
)

/**
 * One tile on the home screen.
 *
 * The head unit's factory apps have unknown package names, so a tile is matched
 * to an app by its LABEL: the first keyword that is found in an app's name wins.
 * If nothing matches, [fallback] (a standard Android intent) is tried.
 * Any tile can also be re-assigned by long-pressing it.
 */
class TileDef(
    val id: String,
    val label: String,
    val icon: String,
    val keywords: List<String>,
    val exclude: List<String> = emptyList(),
    val fallback: (() -> Intent)? = null
)

object Tiles {

    val page1: List<TileDef> = listOf(
        TileDef("radio", "Radio", Icons.RADIO,
            listOf("radio", "tuner")),
        TileDef("music", "Music", Icons.MUSIC,
            listOf("music", "spotify", "media player"),
            fallback = { Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_MUSIC) }),
        TileDef("phone", "Phone", Icons.PHONE,
            listOf("bluetooth phone", "bt phone", "btphone", "phone", "dialer"),
            fallback = { Intent(Intent.ACTION_DIAL) }),
        TileDef("carplay", "CarPlay", Icons.CARPLAY,
            listOf("carplay", "zlink", "autokit", "auto kit", "android auto", "link")),
        TileDef("car", "Car", Icons.CAR,
            listOf("canbus", "can bus", "can pro", "vehicle", "car info", "car set", "car"),
            exclude = listOf("carplay", "car play", "launcher")),
        TileDef("bluetooth", "Bluetooth", Icons.BLUETOOTH,
            listOf("bluetooth"),
            fallback = { Intent(Settings.ACTION_BLUETOOTH_SETTINGS) }),
        TileDef("settings", "Settings", Icons.SETTINGS,
            emptyList(),
            fallback = { Intent(Settings.ACTION_SETTINGS) }),
        TileDef("apps", "Apps", Icons.APPS,
            emptyList())
    )

    val page2: List<TileDef> = listOf(
        TileDef("browser", "Browser", Icons.BROWSER,
            listOf("browser", "chrome", "firefox"),
            fallback = { Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com")) }),
        TileDef("calculator", "Calculator", Icons.CALCULATOR,
            listOf("calculator"),
            fallback = { Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALCULATOR) }),
        TileDef("clock", "Clock", Icons.CLOCK,
            listOf("clock"),
            fallback = { Intent(AlarmClock.ACTION_SHOW_ALARMS) }),
        TileDef("equalizer", "Equalizer", Icons.EQUALIZER,
            listOf("equalizer", "sound", "audio")),
        TileDef("files", "Files", Icons.FILES,
            listOf("file manager", "file explorer", "files", "explorer")),
        TileDef("gallery", "Gallery", Icons.GALLERY,
            listOf("gallery", "photos", "album"),
            fallback = { Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_GALLERY) }),
        TileDef("steering", "Steering wheel", Icons.STEERING,
            listOf("steering", "swc", "wheel")),
        TileDef("video", "Video", Icons.VIDEO,
            listOf("video"))
    )

    val pages: List<List<TileDef>> = listOf(page1, page2)

    val car: TileDef = page1.first { it.id == "car" }
}
