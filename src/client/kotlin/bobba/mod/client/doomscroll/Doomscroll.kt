package bobba.mod.client.doomscroll

import bobba.mod.client.config.ConfigManager
import com.mojang.blaze3d.platform.InputConstants
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements
import net.fabricmc.loader.api.FabricLoader
import net.minecraft.client.KeyMapping
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.screens.ChatScreen
import net.minecraft.client.gui.screens.Screen
import net.minecraft.resources.Identifier
import org.lwjgl.glfw.GLFW

/**
 * A TikTok feed in a movable panel on the HUD (ported from minecraft-doomscroll). Needs the MCEF
 * mod; without it only the settings and layout screen work. Render thread only.
 */
object Doomscroll {
    /** Null when MCEF isn't installed. */
    val browser: DoomscrollBrowser? = if (FabricLoader.getInstance().isModLoaded("mcef")) McefTikTokBrowser() else null

    private lateinit var toggleKey: KeyMapping
    lateinit var interactKey: KeyMapping
        private set
    private lateinit var previousKey: KeyMapping
    private lateinit var nextKey: KeyMapping
    private lateinit var likeKey: KeyMapping

    private val config get() = ConfigManager.instance.doomscroll

    fun init() {
        val browser = browser ?: return
        val category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("bobbamod", "doomscroll"))
        fun key(name: String, default: Int) =
            KeyMappingHelper.registerKeyMapping(KeyMapping("key.bobbamod.doomscroll.$name", InputConstants.Type.KEYSYM, default, category))
        toggleKey = key("toggle", GLFW.GLFW_KEY_P)
        interactKey = key("interact", GLFW.GLFW_KEY_O)
        previousKey = key("previous", GLFW.GLFW_KEY_PAGE_UP)
        nextKey = key("next", GLFW.GLFW_KEY_PAGE_DOWN)
        likeKey = key("like", GLFW.GLFW_KEY_HOME)

        // Under chat, so messages stay readable over the feed.
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("bobbamod", "doomscroll")) { graphics, _ ->
            val mc = Minecraft.getInstance()
            if (config.showOverlay && mc.level != null && showsHud(mc.gui.screen())) DoomscrollPanel.draw(graphics, editing = false)
        }
        // Starts hidden each time you join, so it never plays by surprise.
        ClientPlayConnectionEvents.JOIN.register { _, _, _ -> config.showOverlay = false }
        ClientTickEvents.END_CLIENT_TICK.register { tick(it, browser) }
        ClientLifecycleEvents.CLIENT_STOPPING.register { browser.close() }
        browser.start()
    }

    private fun tick(mc: Minecraft, browser: DoomscrollBrowser) {
        browser.tick()

        while (toggleKey.consumeClick()) {
            config.showOverlay = !config.showOverlay
            ConfigManager.save()
        }
        // Keys only count while no screen is open; the interaction screen closes itself on this key.
        while (interactKey.consumeClick()) {
            if (mc.level == null) continue
            config.showOverlay = true
            ConfigManager.save()
            mc.gui.setScreen(DoomscrollInteractionScreen(browser))
        }

        val screen = mc.gui.screen()
        val interacting = screen is DoomscrollInteractionScreen
        // The interaction screen also serves sign-in from settings, where the overlay may be off.
        val active = interacting || (config.showOverlay && mc.level != null && showsHud(screen))
        browser.setVolume(config.volume / 100f)
        // Full screen is for signing in, which needs TikTok's own menus and log-in button.
        browser.setCompact((screen as? DoomscrollInteractionScreen)?.fullScreen != true)
        browser.setActive(active)

        // Drain presses made while hidden, so they don't all fire once the panel is shown.
        val scrolls = !interacting && active
        while (previousKey.consumeClick()) if (scrolls) browser.scrollPrevious()
        while (nextKey.consumeClick()) if (scrolls) browser.scrollNext()
        while (likeKey.consumeClick()) if (scrolls) browser.like()
    }

    // Chat keeps the feed on screen and playing; any other screen hides and pauses it.
    private fun showsHud(screen: Screen?) = screen == null || screen is ChatScreen

    fun openSignIn() {
        val browser = browser ?: return
        val mc = Minecraft.getInstance()
        mc.execute { mc.gui.setScreen(DoomscrollInteractionScreen(browser, fullScreen = true, parent = mc.gui.screen())) }
    }

    fun openLayout() {
        val mc = Minecraft.getInstance()
        mc.execute { mc.gui.setScreen(DoomscrollLayoutScreen(mc.gui.screen())) }
    }
}
