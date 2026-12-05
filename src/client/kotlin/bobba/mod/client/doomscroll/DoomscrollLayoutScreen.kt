package bobba.mod.client.doomscroll

import bobba.mod.client.config.ConfigManager
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW
import kotlin.math.roundToInt

/** Shows the Doomscroll panel where it sits in game: drag it to move, drag the corner to resize. */
class DoomscrollLayoutScreen(private val parent: Screen?) : Screen(Component.literal("Doomscroll Layout")) {
    private companion object {
        const val HANDLE_SIZE = 24
        const val USER_REFRESH_TICKS = 40
        val HANDLE = 0xE0FF365D.toInt()
        val HANDLE_MARK = 0xFFFFFFFF.toInt()
        val TEXT = 0xFFFFFFFF.toInt()
    }

    private enum class Drag { NONE, MOVE, RESIZE }

    private var drag = Drag.NONE
    private var grabX = 0.0
    private var grabY = 0.0
    private var ticks = 0

    override fun init() {
        Doomscroll.browser?.refreshCurrentUser()
    }

    override fun tick() {
        if (++ticks % USER_REFRESH_TICKS == 0) Doomscroll.browser?.refreshCurrentUser()
    }

    override fun extractBackground(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        // In game, keep the world visible so the panel can be placed against it.
        if (minecraft.level == null) super.extractBackground(graphics, mouseX, mouseY, delta)
    }

    override fun extractRenderState(graphics: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, delta: Float) {
        super.extractRenderState(graphics, mouseX, mouseY, delta)
        DoomscrollPanel.draw(graphics, editing = true)

        val c = DoomscrollPanel.config
        val right = c.x + c.width
        val bottom = c.y + c.height
        graphics.fill(right - HANDLE_SIZE, bottom - HANDLE_SIZE, right, bottom, HANDLE)
        graphics.fill(right - 18, bottom - 4, right - 4, bottom - 2, HANDLE_MARK)
        graphics.fill(right - 12, bottom - 8, right - 4, bottom - 6, HANDLE_MARK)
        graphics.fill(right - 6, bottom - 12, right - 4, bottom - 10, HANDLE_MARK)

        val user = Doomscroll.browser?.currentUser ?: "MCEF not installed"
        graphics.text(font, "TikTok account: $user", 8, height - 26, TEXT, true)
        graphics.text(font, "Drag the panel to move  |  Drag the pink corner to resize  |  Esc: save and close", 8, height - 14, TEXT, true)
    }

    private fun isOverHandle(x: Double, y: Double): Boolean {
        val c = DoomscrollPanel.config
        return x >= c.x + c.width - HANDLE_SIZE && x < c.x + c.width &&
            y >= c.y + c.height - HANDLE_SIZE && y < c.y + c.height
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        if (event.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) return super.mouseClicked(event, doubleClick)
        val c = DoomscrollPanel.config
        drag = when {
            isOverHandle(event.x, event.y) -> Drag.RESIZE
            DoomscrollPanel.isOverContent(event.x, event.y) -> Drag.MOVE
            else -> return super.mouseClicked(event, doubleClick)
        }
        grabX = event.x - c.x
        grabY = event.y - c.y
        return true
    }

    override fun mouseDragged(event: MouseButtonEvent, dx: Double, dy: Double): Boolean {
        val c = DoomscrollPanel.config
        when (drag) {
            Drag.NONE -> return super.mouseDragged(event, dx, dy)
            Drag.MOVE -> {
                c.x = (event.x - grabX).roundToInt()
                c.y = (event.y - grabY).roundToInt()
            }
            Drag.RESIZE -> {
                c.width = (event.x - c.x).roundToInt()
                c.height = (event.y - c.y).roundToInt()
            }
        }
        DoomscrollPanel.clampTo(width, height)
        return true
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        if (drag == Drag.NONE) return super.mouseReleased(event)
        drag = Drag.NONE
        ConfigManager.save()
        return true
    }

    override fun onClose() {
        ConfigManager.save()
        minecraft.gui.setScreen(parent)
    }

    override fun isPauseScreen() = false
}
