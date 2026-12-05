package bobba.mod.client.doomscroll

import bobba.mod.client.config.ConfigManager
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW
import kotlin.math.roundToInt

/**
 * Sends mouse and keyboard input to the TikTok page while the game keeps running behind it. Full
 * screen makes TikTok's sign-in and puzzle checks big enough to do.
 */
class DoomscrollInteractionScreen(
    private val browser: DoomscrollBrowser,
    fullScreen: Boolean = false,
    private val parent: Screen? = null,
) : Screen(Component.literal("Doomscroll")) {
    private companion object {
        const val HINT_BAR_HEIGHT = 20
        val HINT_COLOR = 0xFFFFFFFF.toInt()
        val HINT_BAR = 0xFF101010.toInt()
    }

    var fullScreen = fullScreen
        private set

    // Set while a click that started on the page is held, so its release goes there too.
    private var pagePressed = false

    // Set while the drag bar is held; the grab offset keeps the panel from jumping to the cursor.
    private var moving = false
    private var grabX = 0.0
    private var grabY = 0.0

    override fun extractBackground(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        if (minecraft.level == null) super.extractBackground(graphics, mouseX, mouseY, delta)
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        super.extractRenderState(graphics, mouseX, mouseY, delta)
        if (fullScreen) {
            DoomscrollPanel.drawPage(graphics, 0, 0, width, pageHeight())
            graphics.fill(0, pageHeight(), width, height, HINT_BAR)
        } else {
            DoomscrollPanel.draw(graphics, editing = false, handle = true)
        }
        val interact = Doomscroll.interactKey.translatedKeyMessage.string
        val size = if (fullScreen) "small" else "full screen"
        val drag = if (fullScreen) "" else "Drag the top bar to move  |  "
        val hint = "Click and type in TikTok  |  ${drag}F5: reload  |  F6: $size  |  $interact or Esc: back"
        graphics.text(font, hint, 8, height - 14, HINT_COLOR, true)
    }

    private fun pageHeight() = height - HINT_BAR_HEIGHT

    private fun isOverPage(x: Double, y: Double) =
        if (fullScreen) x >= 0 && x < width && y >= 0 && y < pageHeight() else DoomscrollPanel.isOverContent(x, y)

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        if (!fullScreen && event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT && DoomscrollPanel.isOverHandle(event.x, event.y)) {
            moving = true
            grabX = event.x - DoomscrollPanel.config.x
            grabY = event.y - DoomscrollPanel.config.y
            return true
        }
        if (!isOverPage(event.x, event.y)) return super.mouseClicked(event, doubleClick)
        browser.mousePress(event.x, event.y, event.button())
        pagePressed = true
        return true
    }

    override fun mouseDragged(event: MouseButtonEvent, dx: Double, dy: Double): Boolean {
        if (!moving) return super.mouseDragged(event, dx, dy)
        val c = DoomscrollPanel.config
        c.x = (event.x - grabX).roundToInt()
        c.y = (event.y - grabY).roundToInt()
        DoomscrollPanel.clampTo(width, height)
        return true
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        if (moving) {
            moving = false
            ConfigManager.save()
            return true
        }
        if (!pagePressed) return super.mouseReleased(event)
        browser.mouseRelease(event.x, event.y, event.button())
        pagePressed = false
        return true
    }

    // Moves during a held click go to the page even off its edge, so puzzle sliders keep tracking.
    override fun mouseMoved(x: Double, y: Double) {
        if (!moving && (pagePressed || isOverPage(x, y))) browser.mouseMove(x, y)
        super.mouseMoved(x, y)
    }

    override fun mouseScrolled(x: Double, y: Double, scrollX: Double, scrollY: Double): Boolean {
        if (!isOverPage(x, y)) return super.mouseScrolled(x, y, scrollX, scrollY)
        browser.mouseWheel(x, y, scrollY)
        return true
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        when {
            event.key == GLFW.GLFW_KEY_ESCAPE || Doomscroll.interactKey.matches(event) -> onClose()
            event.key == GLFW.GLFW_KEY_F5 -> browser.reload()
            event.key == GLFW.GLFW_KEY_F6 -> fullScreen = !fullScreen
            else -> browser.keyPress(event.key, event.scancode, event.modifiers)
        }
        return true
    }

    override fun keyReleased(event: KeyEvent): Boolean {
        browser.keyRelease(event.key, event.scancode, event.modifiers)
        return true
    }

    override fun charTyped(event: CharacterEvent): Boolean {
        browser.charTyped(event.codepoint)
        return true
    }

    // Before the next screen sets up the mouse, so a hidden page cursor doesn't carry over.
    override fun removed() {
        browser.resetCursor()
        super.removed()
    }

    override fun onClose() {
        minecraft.gui.setScreen(parent)
    }

    override fun isPauseScreen() = false
}
