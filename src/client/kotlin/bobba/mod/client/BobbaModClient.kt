package bobba.mod.client

import bobba.mod.client.collections.CoopContributions
import bobba.mod.client.config.ConfigCommand
import bobba.mod.client.config.ConfigManager
import bobba.mod.client.doomscroll.Doomscroll
import bobba.mod.client.keybinds.KeybindCommands
import bobba.mod.client.keybinds.KeybindHandler
import bobba.mod.client.keybinds.Keybinds
import bobba.mod.client.kuudra.KuudraFace
import bobba.mod.client.kuudra.KuudraLair
import bobba.mod.client.media.random.RandomMedia
import bobba.mod.client.overlay.ImageOverlays
import bobba.mod.client.overlay.OverlayHud
import bobba.mod.client.party.PartyDetection
import bobba.mod.client.scoreboard.CustomScoreboard
import bobba.mod.client.party.TestPartyCommand
import bobba.mod.client.presence.ServerPresenceDetection
import bobba.mod.client.presence.TestPresenceCommand
import bobba.mod.client.skyblock.AutoPresetSwitcher
import bobba.mod.client.skyblock.SkyblockLocation
import bobba.mod.client.skyblock.TestIslandCommand
import bobba.mod.client.update.UpdateChecker
import bobba.mod.client.watchlist.Watchlist
import bobba.mod.client.watchlist.WatchlistCommands
import bobba.mod.client.watchlist.WatchlistRefresher
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.loader.api.FabricLoader

object BobbaModClient : ClientModInitializer {
	override fun onInitializeClient() {
		ConfigManager.init()
		Watchlist.load()
		Keybinds.load()
		ImageOverlays.load()
		WatchlistCommands.register()
		ConfigCommand.register()
		KeybindCommands.register()
		PartyDetection.init()
		ServerPresenceDetection.init()
		WatchlistRefresher.init()
		UpdateChecker.init()
		KeybindHandler.init()
		AutoPresetSwitcher.init()
		SkyblockLocation.init()
		OverlayHud.init()
		KuudraFace.init()
		KuudraLair.init()
		RandomMedia.init()
		CustomScoreboard.init()
		CoopContributions.init()
		Doomscroll.init()

		if (FabricLoader.getInstance().isDevelopmentEnvironment) {
			TestPartyCommand.register()
			TestPresenceCommand.register()
			TestIslandCommand.register()
		}
	}
}