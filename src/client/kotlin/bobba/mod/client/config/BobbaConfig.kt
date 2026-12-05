package bobba.mod.client.config

import bobba.mod.client.doomscroll.Doomscroll
import com.google.gson.annotations.Expose
import io.github.notenoughupdates.moulconfig.Config
import io.github.notenoughupdates.moulconfig.annotations.Category

class BobbaConfig : Config() {
    @JvmField
    @Expose
    @Category(name = "Watchlist", desc = "Settings for the player watchlist")
    var watchlist: WatchlistCategory = WatchlistCategory()

    @JvmField
    @Expose
    @Category(name = "Keybinds", desc = "Bind keys to commands or chat messages")
    var keybinds: KeybindsCategory = KeybindsCategory()

    @JvmField
    @Expose
    @Category(name = "Party", desc = "Actions when players join your party")
    var party: PartyCategory = PartyCategory()

    @JvmField
    @Expose
    @Category(name = "Overlays", desc = "Pictures and GIFs on your screen")
    var overlays: OverlaysCategory = OverlaysCategory()

    @JvmField
    @Expose
    @Category(name = "Scoreboard", desc = "Hide lines, resize and restyle the sidebar")
    var scoreboard: ScoreboardCategory = ScoreboardCategory()

    @JvmField
    @Expose
    @Category(name = "Players", desc = "Resize players and make them see-through")
    var players: PlayersCategory = PlayersCategory()

    @JvmField
    @Expose
    @Category(name = "World", desc = "Your own time of day and weather")
    var world: WorldCategory = WorldCategory()

    @JvmField
    @Expose
    @Category(name = "Collections", desc = "Co-op contributions in collection tooltips")
    var collections: CollectionsCategory = CollectionsCategory()

    @JvmField
    @Expose
    @Category(name = "Doomscroll", desc = "A TikTok feed on your screen while you play")
    var doomscroll: DoomscrollCategory = DoomscrollCategory()

    @JvmField
    @Expose
    @Category(name = "Kuudra", desc = "Kuudra boss and lair tweaks")
    var kuudra: KuudraCategory = KuudraCategory()

    @JvmField
    @Expose
    @Category(name = "Random Media", desc = "Audio and video that play at random times")
    var randomMedia: RandomMediaCategory = RandomMediaCategory()

    @JvmField
    @Expose
    @Category(name = "API", desc = "External API integration settings")
    var api: ApiCategory = ApiCategory()

    @JvmField
    @Expose
    @Category(name = "About", desc = "Version info and update settings")
    var about: AboutCategory = AboutCategory()

    override fun executeRunnable(runnableId: Int) {
        when (runnableId) {
            RUN_DOOMSCROLL_LAYOUT -> Doomscroll.openLayout()
            RUN_DOOMSCROLL_RELOAD -> Doomscroll.browser?.reload()
            RUN_DOOMSCROLL_SIGN_IN -> Doomscroll.openSignIn()
        }
    }

    companion object {
        // Ids for @ConfigEditorButton options, handled in executeRunnable.
        const val RUN_DOOMSCROLL_LAYOUT = 1
        const val RUN_DOOMSCROLL_RELOAD = 2
        const val RUN_DOOMSCROLL_SIGN_IN = 3
    }
}
