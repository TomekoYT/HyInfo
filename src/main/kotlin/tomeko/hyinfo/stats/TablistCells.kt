package tomeko.hyinfo.stats

//? if 1.8.9 {
import net.minecraft.util.ChatComponentText
import net.minecraft.util.IChatComponent as Component
//?} else {
/*import net.minecraft.network.chat.Component
*///?}
import tomeko.hyinfo.config.HyInfoConfig
import tomeko.hyinfo.location.HypixelPackets
import java.util.UUID

object TablistCells {
    fun cells(entityUUID: UUID, entityName: String): Array<Component?> {
        val cells = arrayOfNulls<Component>(3)
        val config = HyInfoConfig

        var uuid = entityUUID

        if (uuid.version() == 1) {
            if (config.showNickedIndicatorInTablist && !HypixelPackets.inAssassins) {
                cells[0] = literal(config.nickedIndicatorText)
            }
            return cells
        }

        if (uuid.version() != 4) {
            uuid = MojangFetcher.getUuid(entityName) ?: return cells
        }

        val bedwars = HypixelPackets.inBedwars
        val skywars = HypixelPackets.inSkywars
        val duels = HypixelPackets.inDuels

        val bedwarsStars = bedwars && config.showBedwarsStarsInTablist
        val bedwarsFkdr = bedwars && config.showBedwarsFKDRInTablist
        val bedwarsWlr = bedwars && config.showBedwarsWLRInTablist
        val skywarsStars = skywars && config.showSkywarsStarsInTablist
        val skywarsKdr = skywars && config.showSkywarsKDRInTablist
        val skywarsWlr = skywars && config.showSkywarsWLRInTablist
        val duelsDivision = duels && config.showDuelsDivisionInTablist
        val duelsKdr = duels && config.showDuelsKDRInTablist
        val duelsWlr = duels && config.showDuelsWLRInTablist

        if (!(bedwarsStars || bedwarsFkdr || bedwarsWlr ||
                    skywarsStars || skywarsKdr || skywarsWlr ||
                    duelsDivision || duelsKdr || duelsWlr)
        ) return cells

        if (HyInfoConfig.cheatersFetcherEnabled) {
            when (CheatersFetcher.check(uuid)) {
                CheatersFetcher.Status.PENDING -> return cells
                CheatersFetcher.Status.CHEATER -> {
                    if (config.showCheaterIndicatorInTablist) {
                        cells[0] = literal(config.cheaterIndicatorText)
                    }
                    return cells
                }

                CheatersFetcher.Status.CLEAN -> Unit
            }
        }

        val id = uuid.toString()
        HypixelStatsFetcher.requestStats(id)

        if (id in HypixelStatsFetcher.rateLimitedIndicators) {
            if (config.showRateLimitedIndicatorInTablist) {
                cells[0] = literal(config.rateLimitedIndicatorText)
            }
            return cells
        }

        (val bedwars1 = bedwars, val skywars1 = skywars, val duels1 = duels, val bedwarsFkdr1 = bedwarsFkdr, val bedwarsWlr1 = bedwarsWlr, val skywarsKdr1 = skywarsKdr, val skywarsWlr1 = skywarsWlr, val duelsKdr1 = duelsKdr, val duelsWlr1 = duelsWlr) = HypixelStatsFetcher.getCachedStats(
            id
        )
        if (bedwarsStars) add(cells, 0, bedwars1)
        if (bedwarsFkdr && !duelsKdr) add(cells, 1, bedwarsFkdr1)
        if (bedwarsWlr && !duelsWlr) add(cells, 2, bedwarsWlr1)
        if (skywarsStars) add(cells, 0, skywars1)
        if (skywarsKdr && !duelsKdr) add(cells, 1, skywarsKdr1)
        if (skywarsWlr && !duelsWlr) add(cells, 2, skywarsWlr1)
        if (duelsDivision) add(cells, 0, duels1)
        if (duelsKdr) add(cells, 1, duelsKdr1)
        if (duelsWlr) add(cells, 2, duelsWlr1)
        return cells
    }

    val fancyActive: Boolean
        get() = HypixelPackets.onHypixel && HyInfoConfig.useFancyTablist &&
                (HypixelPackets.inBedwars || HypixelPackets.inSkywars || HypixelPackets.inDuels) &&
                (!HypixelPackets.inLobby || HyInfoConfig.useFancyTablistInLobby)

    fun prefix(uuid: UUID, name: String): Component? {
        val showsStars = (HypixelPackets.inBedwars && HyInfoConfig.showBedwarsStarsInTablist) ||
                (HypixelPackets.inSkywars && HyInfoConfig.showSkywarsStarsInTablist) ||
                (HypixelPackets.inDuels && HyInfoConfig.showDuelsDivisionInTablist)
        if (uuid.version() != 1 && !showsStars) return null
        return cells(uuid, name)[0]
    }

    private fun literal(text: String): Component =
        //? if 1.8.9
        ChatComponentText(text)
    //? else
    //Component.literal(text)

    private fun add(cells: Array<Component?>, column: Int, value: Component?) {
        if (value == null) return
        val old = cells[column]
        if (old == null || !HyInfoConfig.showMultipleStatsInTablist) {
            cells[column] = value
            return
        }
        //? if 1.8.9
        cells[column] = old.createCopy().appendSibling(ChatComponentText(" ")).appendSibling(value)
        //? else
        //cells[column] = old.copy().append(" ").append(value)
    }
}