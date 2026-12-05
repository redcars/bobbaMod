package bobba.mod.client.doomscroll

import net.minecraft.resources.Identifier

/**
 * The TikTok page shown in the Doomscroll panel. Only [McefTikTokBrowser] implements it, and it is
 * only created when MCEF is installed, so nothing else touches MCEF classes. Render thread only.
 * Screen coordinates are GUI pixels.
 */
interface DoomscrollBrowser {
    /** MCEF reported that Chromium could not start. */
    val failed: Boolean

    /** The page's current frame, or null until the first one is ready. */
    val texture: Identifier?

    /** The signed-in TikTok handle, or a short status while unknown. */
    val currentUser: String

    fun start()

    fun tick()

    /** Sizes the page to this GUI area at the current GUI scale and maps input onto it. */
    fun fitTo(x: Int, y: Int, width: Int, height: Int)

    /** Sets the page's video volume, 0 to 1. */
    fun setVolume(volume: Float)

    /** Hides TikTok's menus and margins so the video fills the panel; off shows the whole page. */
    fun setCompact(compact: Boolean)

    fun refreshCurrentUser()

    fun scrollPrevious()

    fun scrollNext()

    /** Toggles the like on the video in view, as clicking its heart would. */
    fun like()

    /** Plays while the panel is in use, otherwise pauses and mutes the page. */
    fun setActive(active: Boolean)

    /** Restores the normal cursor, which the page may have hidden or changed. */
    fun resetCursor()

    fun mouseMove(x: Double, y: Double)

    fun mousePress(x: Double, y: Double, button: Int)

    fun mouseRelease(x: Double, y: Double, button: Int)

    fun mouseWheel(x: Double, y: Double, amount: Double)

    fun keyPress(key: Int, scanCode: Int, modifiers: Int)

    fun keyRelease(key: Int, scanCode: Int, modifiers: Int)

    fun charTyped(codePoint: Int)

    fun reload()

    fun close()
}
