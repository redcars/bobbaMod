package bobba.mod.client.collections

import bobba.mod.client.config.CollectionsCategory
import bobba.mod.client.config.ConfigManager
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback
import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component
import java.util.Locale

/** Tidies the "Co-op Contributions" list in SkyBlock collection tooltips. */
object CoopContributions {
    private const val HEADER = "Co-op Contributions:"

    private val formatting = Regex("§.")

    // "[MVP+] Name: 94.2k", "Name: 0", "Name: 1,234"
    private val entry = Regex("^.+: ([\\d.,]+)([kKmMbB]?)$")

    private val config: CollectionsCategory get() = ConfigManager.instance.collections

    fun init() {
        ItemTooltipCallback.EVENT.register { _, _, _, lines -> edit(lines) }
    }

    private fun edit(lines: MutableList<Component>) {
        val c = config
        if (!c.hideZeroContributions && !c.showContributionShare) return
        val header = lines.indexOfFirst { plain(it) == HEADER }
        if (header < 0) return

        val rows = ArrayList<Pair<Int, Double>>()
        var i = header + 1
        while (i < lines.size) {
            val match = entry.matchEntire(plain(lines[i])) ?: break
            rows += i to amount(match.groupValues[1], match.groupValues[2])
            i++
        }
        if (rows.isEmpty()) return

        val total = rows.sumOf { it.second }
        // Backwards, so removing a line keeps the earlier indices valid.
        for ((index, value) in rows.asReversed()) {
            if (value <= 0.0) {
                if (c.hideZeroContributions) lines.removeAt(index)
            } else if (c.showContributionShare && total > 0.0) {
                val share = Component.literal(" (${percent(value / total * 100)})").withStyle(ChatFormatting.GRAY)
                lines[index] = lines[index].copy().append(share)
            }
        }
    }

    private fun plain(line: Component) = formatting.replace(line.string, "").trim()

    private fun amount(number: String, suffix: String): Double {
        val value = number.replace(",", "").toDoubleOrNull() ?: return 0.0
        return value * when (suffix.lowercase()) {
            "k" -> 1e3
            "m" -> 1e6
            "b" -> 1e9
            else -> 1.0
        }
    }

    private fun percent(value: Double) =
        if (value < 0.1) "<0.1%" else String.format(Locale.ROOT, "%.1f%%", value)
}
