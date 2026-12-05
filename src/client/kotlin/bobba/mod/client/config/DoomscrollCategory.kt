package bobba.mod.client.config

import com.google.gson.annotations.Expose
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorBoolean
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorButton
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorSlider
import io.github.notenoughupdates.moulconfig.annotations.ConfigOption

class DoomscrollCategory {
    @JvmField
    @Expose
    @ConfigOption(
        name = "Show TikTok overlay",
        desc = "Show a TikTok panel while you play. Turns off each time you join a server. Needs the MCEF mod by Keksuccino (not MCEF Modern, which can't play TikTok videos), which downloads Chromium (about 150 MB) the first time it starts.\n" +
            "Keys (change them in Controls, under BobbaMod Doomscroll): P show/hide, O click and type in TikTok, Page Up/Down previous/next video, Home like.",
    )
    @ConfigEditorBoolean
    var showOverlay: Boolean = false

    @JvmField
    @Expose
    @ConfigOption(name = "Volume", desc = "TikTok's volume, in percent. Game sounds are not affected.")
    @ConfigEditorSlider(minValue = 0f, maxValue = 100f, minStep = 1f)
    var volume: Int = 100

    @Suppress("unused")
    @JvmField
    @Expose(serialize = false, deserialize = false)
    @ConfigOption(name = "Sign in", desc = "Open TikTok full screen, so its sign-in and puzzle checks are big enough to do. " +
        "Signing in with the QR code and your phone's TikTok app usually skips the puzzle.")
    @ConfigEditorButton(runnableId = BobbaConfig.RUN_DOOMSCROLL_SIGN_IN, buttonText = "Open")
    var signInButton: Int = 0

    @Suppress("unused")
    @JvmField
    @Expose(serialize = false, deserialize = false)
    @ConfigOption(name = "Move and resize", desc = "Drag the panel to move it and its pink corner to resize it. While clicked into TikTok, the small bar at its top moves it too.")
    @ConfigEditorButton(runnableId = BobbaConfig.RUN_DOOMSCROLL_LAYOUT, buttonText = "Open")
    var layoutButton: Int = 0

    @Suppress("unused")
    @JvmField
    @Expose(serialize = false, deserialize = false)
    @ConfigOption(name = "Reload TikTok", desc = "Load the TikTok feed again, for example after signing in.")
    @ConfigEditorButton(runnableId = BobbaConfig.RUN_DOOMSCROLL_RELOAD, buttonText = "Reload")
    var reloadButton: Int = 0

    // Panel bounds in GUI pixels; set by the layout screen.
    @JvmField
    @Expose
    var x: Int = 16

    @JvmField
    @Expose
    var y: Int = 16

    @JvmField
    @Expose
    var width: Int = 112

    @JvmField
    @Expose
    var height: Int = 224
}
