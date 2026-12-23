package tomeko.hyinfo.mixins;

//? if 1.8.9 {
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.scoreboard.IScoreObjectiveCriteria;
import net.minecraft.scoreboard.ScoreObjective;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import net.minecraft.world.WorldSettings;
import tomeko.hyinfo.utils.FormattedTextCache;

import java.util.Comparator;
import java.util.Map;
import java.util.WeakHashMap;
//?} else {
/*import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.level.GameType;
//? if >=26.4
//import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tomeko.hyinfo.config.HyInfoConfig;
import tomeko.hyinfo.location.HypixelPackets;
import tomeko.hyinfo.stats.HypixelStatsFetcher;
import tomeko.hyinfo.stats.TablistCanvas;
import tomeko.hyinfo.stats.TablistTable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Mixin(
        //? if 1.8.9
        GuiPlayerTabOverlay.class
        //? else
        //PlayerTabOverlay.class
)
abstract class TablistStatsMixin {
    @Unique
    private static final int HYINFO$MAX_PLAYERS = 80;

    //? if 1.8.9 {
    @Shadow
    private IChatComponent header;
    @Shadow
    private IChatComponent footer;

    @Shadow
    protected abstract void drawPing(int width, int x, int y, NetworkPlayerInfo info);

    @Unique
    private static final Map<NetworkPlayerInfo, FormattedTextCache[]> hyinfo$formatted = new WeakHashMap<>();

    @Inject(method = "renderPlayerlist", at = @At("HEAD"), cancellable = true)
    private void hyinfo$renderColumns(int screenWidth, Scoreboard scoreboard, ScoreObjective objective, CallbackInfo ci) {
        if (!HypixelPackets.INSTANCE.getOnHypixel()) return;

        Minecraft mc = Minecraft.getMinecraft();
        GuiPlayerTabOverlay overlay = (GuiPlayerTabOverlay) (Object) this;
        List<NetworkPlayerInfo> players = new ArrayList<>(mc.thePlayer.sendQueue.getPlayerInfoMap());
        players.sort(Comparator
                .comparing((NetworkPlayerInfo p) -> p.getGameType() == WorldSettings.GameType.SPECTATOR)
                .thenComparing(p -> p.getPlayerTeam() == null ? "" : p.getPlayerTeam().getRegisteredName())
                .thenComparing(p -> p.getGameProfile().getName()));
        if (players.size() > HYINFO$MAX_PLAYERS) players = players.subList(0, HYINFO$MAX_PLAYERS);

        boolean hearts = objective != null && objective.getRenderType() == IScoreObjectiveCriteria.EnumRenderType.HEARTS;
        List<TablistTable.Row<NetworkPlayerInfo, String>> rows = new ArrayList<>(players.size());
        boolean hasStats = false;

        for (NetworkPlayerInfo info : players) {
            IChatComponent[] cells = hyinfo$cells(info.getGameProfile().getId());
            hasStats |= cells[0] != null || cells[1] != null || cells[2] != null;

            FormattedTextCache[] caches = hyinfo$formatted.computeIfAbsent(info, key -> new FormattedTextCache[]{
                    new FormattedTextCache(1), new FormattedTextCache(1), new FormattedTextCache(1)
            });
            boolean spectator = info.getGameType() == WorldSettings.GameType.SPECTATOR;
            String name = overlay.getPlayerName(info);

            String score = null;
            String player = info.getGameProfile().getName();
            if (objective != null && !spectator && scoreboard.entityHasObjective(player, objective)) {
                score = (hearts ? "§c" : "§e") + scoreboard.getValueFromObjective(player, objective).getScorePoints();
            }

            rows.add(new TablistTable.Row<>(info, new String[]{
                    hyinfo$format(caches[0], cells[0]),
                    spectator ? "§o" + name : name,
                    score,
                    hyinfo$format(caches[1], cells[1]),
                    hyinfo$format(caches[2], cells[2])
            }, spectator));
        }

        if (!hasStats) return;
        ci.cancel();

        String[] titles = hyinfo$titles();
        if (objective != null) titles[TablistTable.SCORE] = hearts ? "§lHP" : objective.getDisplayName();

        int wrapWidth = screenWidth - 50;
        new TablistTable<>(new TablistCanvas()).draw(
                rows, titles,
                header == null ? null : mc.fontRendererObj.listFormattedStringToWidth(header.getFormattedText(), wrapWidth),
                footer == null ? null : mc.fontRendererObj.listFormattedStringToWidth(footer.getFormattedText(), wrapWidth),
                (info, x, y, width) -> drawPing(width, x, y, info),
                screenWidth, new ScaledResolution(mc).getScaledHeight()
        );
    }

    @Unique
    private static String hyinfo$format(FormattedTextCache cache, IChatComponent component) {
        if (component == null) return null;
        cache.key(0, component);
        String formatted = cache.get();
        return formatted != null ? formatted : cache.put(component.getFormattedText());
    }
    //?} else {
    /*@Shadow
    private Component header;
    @Shadow
    private Component footer;

    @Shadow
    private List<PlayerInfo> getPlayerInfos() {
        throw new AssertionError();
    }

    @Shadow
    protected abstract void extractPingIcon(GuiGraphicsExtractor graphics, int width, int x, int y, PlayerInfo info);

    @Inject(method = "extractRenderState", at = @At("HEAD"), cancellable = true)
    //? if >=26.4 {
    /^private void hyinfo$renderColumns(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || !client.options.keyPlayerList.isDown()) return;

        int screenWidth = graphics.guiWidth();
        Scoreboard scoreboard = client.level.getScoreboard();
        Objective objective = scoreboard.getDisplayObjective(DisplaySlot.LIST);
        ^///?} else {
        private void hyinfo$renderColumns(GuiGraphicsExtractor graphics, int screenWidth, Scoreboard scoreboard, Objective objective, CallbackInfo ci) {
         //?}
        if (!HypixelPackets.INSTANCE.getOnHypixel()) return;

        PlayerTabOverlay overlay = (PlayerTabOverlay) (Object) this;
        List<PlayerInfo> players = getPlayerInfos();
        if (players.size() > HYINFO$MAX_PLAYERS) players = players.subList(0, HYINFO$MAX_PLAYERS);

        boolean hearts = objective != null && objective.getRenderType() == ObjectiveCriteria.RenderType.HEARTS;
        List<TablistTable.Row<PlayerInfo, FormattedCharSequence>> rows = new ArrayList<>(players.size());
        boolean hasStats = false;

        for (PlayerInfo info : players) {
            Component[] cells = hyinfo$cells(info.getProfile().id());
            hasStats |= cells[0] != null || cells[1] != null || cells[2] != null;

            boolean spectator = info.getGameMode() == GameType.SPECTATOR;
            Component name = overlay.getNameForDisplay(info);

            FormattedCharSequence score = null;
            if (objective != null && !spectator) {
                ReadOnlyScoreInfo points = scoreboard.getPlayerScoreInfo(
                        ScoreHolder.fromGameProfile(info.getProfile()), objective);
                if (points != null) score = hyinfo$plain((hearts ? "§c" : "§e") + points.value());
            }

            rows.add(new TablistTable.Row<>(info, new FormattedCharSequence[]{
                    hyinfo$sequence(cells[0]),
                    hyinfo$sequence(name),
                    score,
                    hyinfo$sequence(cells[1]),
                    hyinfo$sequence(cells[2])
            }, spectator));
        }
        if (!hasStats) return;
        ci.cancel();

        String[] titles = hyinfo$titles();
        FormattedCharSequence[] sequences = new FormattedCharSequence[titles.length];
        for (int i = 0; i < titles.length; i++) {
            if (titles[i] != null) sequences[i] = hyinfo$plain(titles[i]);
        }
        if (objective != null) {
            sequences[TablistTable.SCORE] = hearts
                    ? hyinfo$plain("§lHP")
                    : hyinfo$sequence(objective.getDisplayName());
        }

        Minecraft mc = Minecraft.getInstance();
        int wrapWidth = screenWidth - 50;
        new TablistTable<>(new TablistCanvas(graphics)).draw(
                rows, sequences,
                header == null ? null : mc.font.split(header, wrapWidth),
                footer == null ? null : mc.font.split(footer, wrapWidth),
                (info, x, y, width) -> extractPingIcon(graphics, width, x, y, info),
                screenWidth, graphics.guiHeight()
        );
    }

    @Unique
    private static FormattedCharSequence hyinfo$sequence(Component component) {
        return component == null ? null : component.getVisualOrderText();
    }

    @Unique
    private static FormattedCharSequence hyinfo$plain(String text) {
        return Component.literal(text).getVisualOrderText();
    }
    *///?}

    @Unique
    private static String[] hyinfo$titles() {
        String[] titles = new String[5];
        titles[TablistTable.STARS] = HypixelPackets.INSTANCE.getInDuels() ? "§lDivision" : "§lStars";
        titles[TablistTable.NAME] = "§lName";
        titles[TablistTable.KDR] = HypixelPackets.INSTANCE.getInBedwars() ? "§lFKDR" : "§lKDR";
        titles[TablistTable.WLR] = "§lWLR";
        return titles;
    }

    @Unique
            //? if 1.8.9
    private static IChatComponent[] hyinfo$cells(UUID uuid) {
        //? else
        //private static Component[] hyinfo$cells(UUID uuid) {
        //? if 1.8.9
        IChatComponent[] cells = new IChatComponent[3];
        //? else
        //Component[] cells = new Component[3];

        if (uuid.version() == 1) {
            if (HyInfoConfig.INSTANCE.getShowNickedIndicatorInTablist() && !HypixelPackets.INSTANCE.getInAssassins()) {
                cells[0] = hyinfo$literal(HyInfoConfig.INSTANCE.getNickedIndicatorText());
            }
            return cells;
        }
        if (uuid.version() != 4) return cells;

        boolean bedwars = HypixelPackets.INSTANCE.getInBedwars();
        boolean skywars = HypixelPackets.INSTANCE.getInSkywars();
        boolean duels = HypixelPackets.INSTANCE.getInDuels();

        boolean bedwarsStars = bedwars && HyInfoConfig.INSTANCE.getShowBedwarsStarsInTablist();
        boolean bedwarsFkdr = bedwars && HyInfoConfig.INSTANCE.getShowBedwarsFKDRInTablist();
        boolean bedwarsWlr = bedwars && HyInfoConfig.INSTANCE.getShowBedwarsWLRInTablist();
        boolean skywarsStars = skywars && HyInfoConfig.INSTANCE.getShowSkywarsStarsInTablist();
        boolean skywarsKdr = skywars && HyInfoConfig.INSTANCE.getShowSkywarsKDRInTablist();
        boolean skywarsWlr = skywars && HyInfoConfig.INSTANCE.getShowSkywarsWLRInTablist();
        boolean duelsDivision = duels && HyInfoConfig.INSTANCE.getShowDuelsDivisionInTablist();
        boolean duelsKdr = duels && HyInfoConfig.INSTANCE.getShowDuelsKDRInTablist();
        boolean duelsWlr = duels && HyInfoConfig.INSTANCE.getShowDuelsWLRInTablist();

        if (!(bedwarsStars || bedwarsFkdr || bedwarsWlr
                || skywarsStars || skywarsKdr || skywarsWlr
                || duelsDivision || duelsKdr || duelsWlr)) return cells;

        String id = uuid.toString();
        HypixelStatsFetcher.INSTANCE.requestStats(id);

        if (HypixelStatsFetcher.INSTANCE.getRateLimitedIndicators().contains(id)) {
            if (HyInfoConfig.INSTANCE.getShowRateLimitedIndicatorInTablist()) {
                cells[0] = hyinfo$literal(HyInfoConfig.INSTANCE.getRateLimitedIndicatorText());
            }
            return cells;
        }

        HypixelStatsFetcher.CachedStats stats = HypixelStatsFetcher.INSTANCE.getCachedStats(id);
        if (bedwarsStars) hyinfo$add(cells, 0, stats.getBedwars());
        if (bedwarsFkdr) hyinfo$add(cells, 1, stats.getBedwarsFkdr());
        if (bedwarsWlr) hyinfo$add(cells, 2, stats.getBedwarsWlr());
        if (skywarsStars) hyinfo$add(cells, 0, stats.getSkywars());
        if (skywarsKdr) hyinfo$add(cells, 1, stats.getSkywarsKdr());
        if (skywarsWlr) hyinfo$add(cells, 2, stats.getSkywarsWlr());
        if (duelsDivision) hyinfo$add(cells, 0, stats.getDuels());
        if (duelsKdr) hyinfo$add(cells, 1, stats.getDuelsKdr());
        if (duelsWlr) hyinfo$add(cells, 2, stats.getDuelsWlr());
        return cells;
    }

    @Unique
            //? if 1.8.9
    private static IChatComponent hyinfo$literal(String text) {
        //? else
        //private static Component hyinfo$literal(String text) {
        //? if 1.8.9
        return new ChatComponentText(text);
        //? else
        //return Component.literal(text);
    }

    @Unique
    private static void hyinfo$add(
            //? if 1.8.9
            IChatComponent[] cells, int column, IChatComponent value
            //? else
            //Component[] cells, int column, Component value
    ) {
        if (value == null) return;
        if (cells[column] == null || !HyInfoConfig.INSTANCE.getShowMultipleStatsInTablist()) {
            cells[column] = value;
            return;
        }
        //? if 1.8.9
        cells[column] = cells[column].createCopy().appendSibling(new ChatComponentText(" ")).appendSibling(value);
        //? else
        //cells[column] = cells[column].copy().append(Component.literal(" ")).append(value);
    }
}