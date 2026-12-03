package bobba.mod.client.config

import com.google.gson.annotations.Expose
import io.github.notenoughupdates.moulconfig.annotations.ConfigEditorBoolean
import io.github.notenoughupdates.moulconfig.annotations.ConfigOption

class CollectionsCategory {
    @JvmField
    @Expose
    @ConfigOption(name = "Hide 0 contributions", desc = "In a collection's \"Co-op Contributions\", hide members who have contributed 0.")
    @ConfigEditorBoolean
    var hideZeroContributions: Boolean = true

    @JvmField
    @Expose
    @ConfigOption(name = "Show contribution %", desc = "After each member who has contributed, show their share of the co-op's total. Hypixel rounds the amounts (like 94.2k), so the % is close, not exact.")
    @ConfigEditorBoolean
    var showContributionShare: Boolean = true
}
