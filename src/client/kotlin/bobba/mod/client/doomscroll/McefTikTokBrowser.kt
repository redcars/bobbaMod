package bobba.mod.client.doomscroll

import com.cinemamod.mcef.MCEF
import com.cinemamod.mcef.MCEFBrowser
import com.cinemamod.mcef.MCEFPlatform
import com.cinemamod.mcef.listeners.MCEFCursorChangeListener
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import org.cef.CefSettings
import org.cef.browser.CefBrowser
import org.cef.handler.CefDisplayHandler
import org.cef.handler.CefDisplayHandlerAdapter
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import kotlin.math.max
import kotlin.math.roundToInt

/** [DoomscrollBrowser] backed by an MCEF (Chromium) browser on the TikTok feed. */
class McefTikTokBrowser : DoomscrollBrowser {
    private companion object {
        val logger: Logger = LoggerFactory.getLogger("bobbamod/doomscroll")

        const val URL = "https://www.tiktok.com/foryou"

        // While hidden, pause again this often: TikTok starts the next video on its own.
        const val PAUSE_REPEAT_TICKS = 10

        // CEF's cursor type for the normal arrow.
        const val CURSOR_POINTER = 0

        // Chromium's delta for one mouse wheel notch.
        const val WHEEL_NOTCH = 120.0

        // The page reports the signed-in handle as a console message with this prefix. Not via the
        // page title: Windows shows that to media apps as the track name.
        const val USER_PREFIX = "__BOBBAMOD_DOOMSCROLL_USER__:"

        // Windows media apps show this as the track name instead of the page title.
        const val MEDIA_TITLE = "Doomscrolling with BobbaMod"

        // TikTok can replace the metadata, so this runs with the other repeated scripts.
        const val MEDIA_SESSION = """
            (() => {
              if (!('mediaSession' in navigator) || navigator.mediaSession.metadata?.title === '$MEDIA_TITLE') return;
              navigator.mediaSession.metadata = new MediaMetadata({ title: '$MEDIA_TITLE' });
            })();
        """

        // The page reports how it scrolled as a console message with this prefix.
        const val SCROLL_PREFIX = "__BOBBAMOD_DOOMSCROLL_SCROLL__:"

        fun scrollScript(dir: String) = """
            (() => {
              const button = document.querySelector('[data-e2e="feed-navigation-$dir"]');
              const usable = button && !button.disabled && button.getAttribute('aria-disabled') !== 'true';
              if (usable) button.click();
              console.log('$SCROLL_PREFIX' + (usable ? 'button' : button ? 'wheel (button disabled)' : 'wheel (no button)') + ':$dir');
            })();
        """

        // The page reports whether it found the like button as a console message with this prefix.
        const val LIKE_PREFIX = "__BOBBAMOD_DOOMSCROLL_LIKE__:"

        // Several videos stay in the DOM, so pick the one nearest the middle of the view.
        const val LIKE = """
            (() => {
              const middle = innerHeight / 2;
              const distance = el => {
                const r = el.getBoundingClientRect();
                return Math.abs(r.top + r.height / 2 - middle);
              };
              const items = [...document.querySelectorAll('[data-e2e="recommend-list-item-container"], article')];
              const current = items.sort((a, b) => distance(a) - distance(b))[0] ?? document;
              // The labelled wrapper holds the real button; clicks don't travel down to it.
              const icon = current.querySelector('[data-e2e="like-icon"]');
              const labelled = current.querySelector('[aria-label^="Like video"]');
              const button = icon?.closest('button') ?? labelled?.querySelector('button') ?? labelled;
              if (button) button.click();
              console.log('$LIKE_PREFIX' + (button ? 'ok' : 'missing'));
            })();
        """

        // TikTok sets each new video's volume itself, so hook play events to keep ours.
        fun volumeScript(volume: Float) = """
            (() => {
              window.bobbaVolume = $volume;
              if (!window.bobbaVolumeHooked) {
                window.bobbaVolumeHooked = true;
                document.addEventListener('play', event => {
                  if (event.target instanceof HTMLMediaElement) event.target.volume = window.bobbaVolume;
                }, true);
              }
              document.querySelectorAll('video').forEach(video => video.volume = window.bobbaVolume);
            })();
        """

        // TikTok keeps the next video muted and unmutes it some time after it starts. For this
        // long after a video becomes current, unmute it if the last one had sound; after that,
        // follow its mute state, so TikTok's own mute button still carries over.
        const val SOUND_SETTLE_MS = 1500

        const val SOUND = """
            (() => {
              window.bobbaActive = true;
              if (window.bobbaSoundHooked) return;
              window.bobbaSoundHooked = true;
              window.bobbaSound = true;
              let current = null;
              let since = 0;
              setInterval(() => {
                if (!window.bobbaActive) return;
                const middle = innerHeight / 2;
                let best = null;
                let bestDistance = Infinity;
                document.querySelectorAll('video').forEach(video => {
                  if (video.paused) return;
                  const r = video.getBoundingClientRect();
                  const distance = Math.abs(r.top + r.height / 2 - middle);
                  if (distance < bestDistance) {
                    best = video;
                    bestDistance = distance;
                  }
                });
                if (!best) return;
                if (best !== current) {
                  current = best;
                  since = performance.now();
                }
                if (performance.now() - since < $SOUND_SETTLE_MS) {
                  if (window.bobbaSound && best.muted) best.muted = false;
                } else {
                  window.bobbaSound = !best.muted;
                }
              }, 50);
            })();
        """

        // A reload drops the play hook and the compact style, so apply both again this often while shown.
        const val REAPPLY_TICKS = 40

        // Matches TikTok's component names, not the hashed parts of its class names, which change per build.
        // TikTok crops every video to fill its card; contain shows landscape and odd sizes whole.
        const val COMPACT_CSS = """
            .bobba-compact #app-header,
            .bobba-compact [class*="DivHeaderContainer"],
            .bobba-compact [class*="DivSideNavPlaceholderContainer"],
            .bobba-compact [class*="AsideOneColumnSidebar"],
            .bobba-compact [class*="DivFixedTopContainer"],
            .bobba-compact [class*="DivFixedBottomContainer"] { display: none !important; }
            .bobba-compact [class*="DivMainContainer"] { margin: 0 !important; left: 0 !important; width: 100vw !important; max-width: none !important; }
            .bobba-compact #column-list-container { padding: 0 !important; width: 100% !important; }
            .bobba-compact [data-e2e="recommend-list-item-container"] { padding: 0 !important; }
            .bobba-compact [data-e2e="recommend-list-item-container"] [class*="DivContentFlexLayout"],
            .bobba-compact [data-e2e="feed-video"] { height: 100vh !important; max-height: none !important; }
            .bobba-compact [data-e2e="feed-video"],
            .bobba-compact [data-e2e="feed-video"] * { border-radius: 0 !important; }
            .bobba-compact [data-e2e="feed-video"] video,
            .bobba-compact [data-e2e="feed-video"] img { object-fit: contain !important; }
        """

        // The style is added once and switched by a class, so full screen can show the whole page again.
        fun compactScript(compact: Boolean) = """
            (() => {
              if (!document.getElementById('bobba-compact')) {
                const style = document.createElement('style');
                style.id = 'bobba-compact';
                style.textContent = `$COMPACT_CSS`;
                (document.head ?? document.documentElement).appendChild(style);
              }
              document.documentElement.classList.toggle('bobba-compact', $compact);
            })();
        """

        const val PAUSE_MEDIA = """
            (() => {
              // Our muting while hidden must not count as the user muting TikTok.
              window.bobbaActive = false;
              document.querySelectorAll('video').forEach(video => {
                if (!video.paused) video.dataset.bobbaWasPlaying = '1';
                if (video.dataset.bobbaWasMuted === undefined) {
                  video.dataset.bobbaWasMuted = video.muted ? '1' : '0';
                }
                video.pause();
                video.muted = true;
              });
            })();
        """

        const val RESUME_MEDIA = """
            (() => {
              document.querySelectorAll('video').forEach(video => {
                if (video.dataset.bobbaWasMuted !== undefined) {
                  video.muted = video.dataset.bobbaWasMuted === '1';
                  delete video.dataset.bobbaWasMuted;
                }
                if (video.dataset.bobbaWasPlaying === '1') {
                  delete video.dataset.bobbaWasPlaying;
                  video.play().catch(() => {});
                }
              });
            })();
        """

        const val DETECT_USER = """
            (() => {
              const profile = document.querySelector('[data-e2e="profile-icon"]');
              const anchor = profile?.closest?.('a') ?? profile?.querySelector?.('a');
              const match = anchor?.getAttribute('href')?.match(/^[/]@([^/?#]+)/);
              console.log('$USER_PREFIX' + encodeURIComponent(match?.[1] ?? ''));
            })();
        """
    }

    private var browser: MCEFBrowser? = null
    private var displayHandler: CefDisplayHandler? = null
    private var mcefCursor: MCEFCursorChangeListener? = null
    private var pixelWidth = 0
    private var pixelHeight = 0

    // The GUI area the page is drawn in; input is mapped from it.
    private var areaX = 0
    private var areaY = 0
    private var areaWidth = 1
    private var areaHeight = 1
    private var active = false
    private var inactiveTicks = 0
    private var activeTicks = 0
    private var volume = 1f
    private var compact = true
    private var lastScrollMethod: String? = null

    override var failed = false
        private set

    override var currentUser = "Detecting..."
        private set

    override val texture: Identifier?
        get() = browser?.takeIf { it.isTextureReady }?.textureIdentifier

    override fun start() {
        if (MCEF.isInitialized()) {
            create()
        } else {
            MCEF.scheduleForInit { success ->
                Minecraft.getInstance().execute {
                    if (success) {
                        create()
                    } else {
                        failed = true
                        logger.error("MCEF failed to start Chromium; Doomscroll is off")
                    }
                }
            }
        }
    }

    // The init callback can be missed if MCEF finished before start(), so keep trying.
    override fun tick() = create()

    private fun create() {
        if (browser != null || failed || !MCEF.isInitialized()) return
        val handler = object : CefDisplayHandlerAdapter() {
            override fun onConsoleMessage(
                source: CefBrowser?,
                level: CefSettings.LogSeverity?,
                message: String?,
                file: String?,
                line: Int,
            ): Boolean {
                if (source !== browser || message == null) return false
                when {
                    message.startsWith(USER_PREFIX) -> {
                        val handle = URLDecoder.decode(message.removePrefix(USER_PREFIX), StandardCharsets.UTF_8)
                        val user = if (handle.isBlank()) "Not signed in" else "@$handle"
                        Minecraft.getInstance().execute { currentUser = user }
                    }
                    message.startsWith(SCROLL_PREFIX) -> {
                        val report = message.removePrefix(SCROLL_PREFIX)
                        Minecraft.getInstance().execute { onScrollReport(report) }
                    }
                    message == LIKE_PREFIX + "missing" -> Minecraft.getInstance().execute {
                        logger.warn("Could not find TikTok's like button")
                        Minecraft.getInstance().gui.hud.setOverlayMessage(Component.literal("Couldn't find the like button"), false)
                    }
                    message.startsWith(LIKE_PREFIX) -> {}
                    else -> return false
                }
                return true
            }
        }
        MCEF.getClient().addDisplayHandler(handler)
        displayHandler = handler
        val created = MCEF.createBrowser(URL, false)
        browser = created
        // MCEF applies each page cursor change to the game window, which un-grabs the mouse in
        // game when the feed moves under it. Only the interaction screen uses the page's cursor.
        val mcefCursor = created.cursorChangeListener
        this.mcefCursor = mcefCursor
        created.setCursorChangeListener { cursor ->
            Minecraft.getInstance().execute {
                if (Minecraft.getInstance().gui.screen() is DoomscrollInteractionScreen) mcefCursor.onCursorChange(cursor)
            }
        }
        DoomscrollPanel.config.let { fitTo(it.x, it.y, it.width, it.height) }
        run(PAUSE_MEDIA)
        created.setWindowVisibility(false)
    }

    override fun fitTo(x: Int, y: Int, width: Int, height: Int) {
        areaX = x
        areaY = y
        areaWidth = max(1, width)
        areaHeight = max(1, height)
        resizePage()
    }

    private fun resizePage() {
        val page = browser ?: return
        val scale = Minecraft.getInstance().window.guiScale.toDouble()
        val width = max(1, (areaWidth * scale).roundToInt())
        val height = max(1, (areaHeight * scale).roundToInt())
        if (width == pixelWidth && height == pixelHeight) return
        pixelWidth = width
        pixelHeight = height
        page.resize(width, height)
    }

    override fun refreshCurrentUser() = run(DETECT_USER)

    override fun scrollPrevious() = scrollPage(1)

    override fun scrollNext() = scrollPage(-1)

    override fun like() = run(LIKE)

    // TikTok's feed is not a native scroller, so a wheel event often moves it partway or not at
    // all. Its own prev/next buttons always move exactly one video.
    private fun scrollPage(direction: Int) {
        run(scrollScript(if (direction < 0) "next" else "prev"))
    }

    // Runs when the page reports that its navigation buttons were missing or disabled.
    private fun wheelScroll(direction: Int) {
        val page = browser ?: return
        val x = pixelWidth / 2
        val y = pixelHeight / 2
        // Chromium sends the wheel to the hovered element, so hover the feed first.
        page.sendMouseMove(x, y)
        wheel(page, x, y, direction * max(WHEEL_NOTCH, pixelHeight.toDouble()))
    }

    private fun onScrollReport(report: String) {
        val (method, dir) = report.split(':', limit = 2).let { it[0] to it.getOrElse(1) { "" } }
        if (method != lastScrollMethod) {
            lastScrollMethod = method
            logger.info("Scrolling TikTok with: {}", method)
        }
        if (method != "button") wheelScroll(if (dir == "next") -1 else 1)
    }

    // MCEF rounds the amount up and triples it outside macOS, so pass the delta pre-divided.
    private fun wheel(page: MCEFBrowser, x: Int, y: Int, delta: Double) {
        val multiplier = if (MCEFPlatform.getPlatform().isMacOS) 1.0 else 3.0
        page.sendMouseWheel(x, y, delta / multiplier, 0)
    }

    override fun setActive(active: Boolean) {
        val page = browser ?: return
        if (active != this.active) {
            this.active = active
            inactiveTicks = 0
            if (active) {
                page.setWindowVisibility(true)
                run(volumeScript(volume))
                run(compactScript(compact))
                run(RESUME_MEDIA)
                run(SOUND)
                run(MEDIA_SESSION)
            } else {
                run(PAUSE_MEDIA)
                page.setWindowVisibility(false)
            }
        } else if (!active && ++inactiveTicks >= PAUSE_REPEAT_TICKS) {
            inactiveTicks = 0
            run(PAUSE_MEDIA)
        } else if (active && ++activeTicks >= REAPPLY_TICKS) {
            activeTicks = 0
            run(volumeScript(volume))
            run(compactScript(compact))
            run(SOUND)
            run(MEDIA_SESSION)
        }
    }

    override fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        if (clamped == this.volume) return
        this.volume = clamped
        run(volumeScript(clamped))
    }

    override fun setCompact(compact: Boolean) {
        if (compact == this.compact) return
        this.compact = compact
        run(compactScript(compact))
    }

    override fun resetCursor() {
        mcefCursor?.onCursorChange(CURSOR_POINTER)
    }

    override fun mouseMove(x: Double, y: Double) {
        browser?.sendMouseMove(pageX(x), pageY(y))
    }

    override fun mousePress(x: Double, y: Double, button: Int) {
        val page = browser ?: return
        page.sendMousePress(pageX(x), pageY(y), button)
        page.setFocus(true)
    }

    override fun mouseRelease(x: Double, y: Double, button: Int) {
        browser?.sendMouseRelease(pageX(x), pageY(y), button)
    }

    // Minecraft reports notches (±1) but Chromium expects pixels; raw notches scroll ~3px.
    override fun mouseWheel(x: Double, y: Double, amount: Double) {
        val page = browser ?: return
        wheel(page, pageX(x), pageY(y), amount * WHEEL_NOTCH)
    }

    override fun keyPress(key: Int, scanCode: Int, modifiers: Int) {
        val page = browser ?: return
        page.sendKeyPress(key, scanCode.toLong(), modifiers)
        page.setFocus(true)
    }

    override fun keyRelease(key: Int, scanCode: Int, modifiers: Int) {
        browser?.sendKeyRelease(key, scanCode.toLong(), modifiers)
    }

    override fun charTyped(codePoint: Int) {
        if (Character.isBmpCodePoint(codePoint)) browser?.sendKeyTyped(codePoint.toChar(), 0)
    }

    override fun reload() {
        browser?.loadURL(URL)
    }

    override fun close() {
        displayHandler?.let { if (MCEF.isInitialized()) MCEF.getClient().removeDisplayHandler(it) }
        displayHandler = null
        browser?.close()
        browser = null
    }

    private fun run(script: String) {
        val page = browser ?: return
        page.executeJavaScript(script, page.url ?: URL, 0)
    }

    private fun pageX(x: Double): Int {
        val relative = (x - areaX) / areaWidth
        return (relative * pixelWidth).roundToInt().coerceIn(0, max(0, pixelWidth - 1))
    }

    private fun pageY(y: Double): Int {
        val relative = (y - areaY) / areaHeight
        return (relative * pixelHeight).roundToInt().coerceIn(0, max(0, pixelHeight - 1))
    }
}
