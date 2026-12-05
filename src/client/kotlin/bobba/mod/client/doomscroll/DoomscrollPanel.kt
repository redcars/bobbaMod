package bobba.mod.client.doomscroll

import bobba.mod.client.config.ConfigManager
import bobba.mod.client.config.DoomscrollCategory
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.renderer.RenderPipelines
import kotlin.math.max
import kotlin.math.min

/** The Doomscroll panel's bounds and drawing: the TikTok page with a small drag bar over its top. GUI pixels. */
object DoomscrollPanel {
    private const val HANDLE_WIDTH = 40
    private const val HANDLE_HEIGHT = 5
    private const val HANDLE_TOP = 3

    // Grabbable a little beyond the drawn bar, which is too thin to hit reliably.
    private const val HANDLE_GRAB_MARGIN = 4

    private const val MIN_WIDTH = 80
    private const val MIN_HEIGHT = 160
    private const val SCREEN_MARGIN = 8

    private val BORDER_EDITING = 0xFFFF365D.toInt()
    private val HANDLE = 0xB0FFFFFF.toInt()
    private val HANDLE_EDITING = 0xFFFF365D.toInt()
    private val PLACEHOLDER = 0xE6101010.toInt()
    private val TEXT = 0xFFF2F2F2.toInt()

    val config: DoomscrollCategory get() = ConfigManager.instance.doomscroll

    fun isOverContent(x: Double, y: Double) =
        x >= config.x && x < config.x + config.width && y >= config.y && y < config.y + config.height

    fun isOverHandle(x: Double, y: Double): Boolean {
        val left = handleLeft() - HANDLE_GRAB_MARGIN
        val right = handleLeft() + handleWidth() + HANDLE_GRAB_MARGIN
        return x >= left && x < right && y >= config.y && y < config.y + HANDLE_TOP + HANDLE_HEIGHT + HANDLE_GRAB_MARGIN
    }

    private fun handleWidth() = min(HANDLE_WIDTH, config.width)

    private fun handleLeft() = config.x + (config.width - handleWidth()) / 2

    /** Keeps the panel on screen and within its minimum size. */
    fun clampTo(screenWidth: Int, screenHeight: Int) {
        val c = config
        val maxWidth = max(1, screenWidth - SCREEN_MARGIN * 2)
        val maxHeight = max(1, screenHeight - SCREEN_MARGIN * 2)
        c.width = c.width.coerceIn(min(MIN_WIDTH, maxWidth), maxWidth)
        c.height = c.height.coerceIn(min(MIN_HEIGHT, maxHeight), maxHeight)
        val maxX = max(SCREEN_MARGIN, screenWidth - c.width - SCREEN_MARGIN)
        val maxY = max(SCREEN_MARGIN, screenHeight - c.height - SCREEN_MARGIN)
        c.x = c.x.coerceIn(min(SCREEN_MARGIN, maxX), maxX)
        c.y = c.y.coerceIn(min(SCREEN_MARGIN, maxY), maxY)
    }

    /** [handle] shows the drag bar, which only works while a screen has the mouse. */
    fun draw(graphics: GuiGraphicsExtractor, editing: Boolean, handle: Boolean = editing) {
        val c = config
        clampTo(graphics.guiWidth(), graphics.guiHeight())
        if (editing) graphics.fill(c.x - 1, c.y - 1, c.x + c.width + 1, c.y + c.height + 1, BORDER_EDITING)
        drawPage(graphics, c.x, c.y, c.width, c.height)
        if (handle) {
            val top = c.y + HANDLE_TOP
            graphics.fill(handleLeft(), top, handleLeft() + handleWidth(), top + HANDLE_HEIGHT, if (editing) HANDLE_EDITING else HANDLE)
        }
    }

    /** Draws the TikTok page in this area and points the browser's size and input at it. */
    fun drawPage(graphics: GuiGraphicsExtractor, x: Int, y: Int, width: Int, height: Int) {
        val browser = Doomscroll.browser
        browser?.fitTo(x, y, width, height)
        val texture = browser?.texture
        if (texture != null) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0f, 0f, width, height, width, height)
            return
        }
        graphics.fill(x, y, x + width, y + height, PLACEHOLDER)
        val status = when {
            browser == null -> "Install MCEF to use this"
            browser.failed -> "Chromium failed to start"
            else -> "Starting Chromium..."
        }
        graphics.text(Minecraft.getInstance().font, status, x + 8, y + 16, TEXT, true)
    }
}
