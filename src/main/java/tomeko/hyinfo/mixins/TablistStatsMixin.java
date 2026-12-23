package tomeko.hyinfo.mixins;

//? if 1.8.9 {
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiPlayerTabOverlay;
import net.minecraft.client.network.NetworkPlayerInfo;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import tomeko.hyinfo.utils.FormattedTextCache;

import java.util.Map;
import java.util.WeakHashMap;
//?} else {
/*import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
*///?}
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tomeko.hyinfo.config.HyInfoConfig;
import tomeko.hyinfo.location.HypixelPackets;
import tomeko.hyinfo.stats.HypixelStatsFetcher;

import java.util.UUID;

@Mixin(
        //? if 1.8.9
        GuiPlayerTabOverlay.class
        //? else
        //PlayerTabOverlay.class
)
abstract class TablistStatsMixin {
    @Unique
    private static final int HYINFO$GAP = 6;

    @Unique
    private int hyinfo$starsWidth;
    @Unique
    private int hyinfo$nameWidth;
    @Unique
    private int hyinfo$kdrWidth;
    @Unique
    private int hyinfo$wlrWidth;

    //? if 1.8.9 {
    @Unique
    private static final Map<NetworkPlayerInfo, FormattedTextCache[]> hyinfo$formatted = new WeakHashMap<>();

    @Unique
    private String[] hyinfo$pending;

    @Inject(method = "renderPlayerlist", at = @At("HEAD"))
    private void hyinfo$resetColumns(CallbackInfo ci) {
        hyinfo$starsWidth = hyinfo$nameWidth = hyinfo$kdrWidth = hyinfo$wlrWidth = 0;
        hyinfo$pending = null;
    }

    @Redirect(
            method = "renderPlayerlist",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiPlayerTabOverlay;getPlayerName(Lnet/minecraft/client/network/NetworkPlayerInfo;)Ljava/lang/String;")
    )
    private String hyinfo$captureRow(GuiPlayerTabOverlay overlay, NetworkPlayerInfo info) {
        hyinfo$pending = null;
        UUID uuid = info.getGameProfile().getId();
        if (HypixelPackets.INSTANCE.getOnHypixel()) {
            IChatComponent[] cells = hyinfo$cells(uuid);
            FormattedTextCache[] caches = hyinfo$formatted.computeIfAbsent(info, key -> new FormattedTextCache[]{
                    new FormattedTextCache(1), new FormattedTextCache(1), new FormattedTextCache(1)
            });
            hyinfo$pending = new String[]{
                    hyinfo$format(caches[0], cells[0]),
                    hyinfo$format(caches[1], cells[1]),
                    hyinfo$format(caches[2], cells[2])
            };
        }
        return overlay.getPlayerName(info);
    }

    @Unique
    private static String hyinfo$format(FormattedTextCache cache, IChatComponent component) {
        if (component == null) return null;
        cache.key(0, component);
        String formatted = cache.get();
        return formatted != null ? formatted : cache.put(component.getFormattedText());
    }

    @Redirect(
            method = "renderPlayerlist",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/FontRenderer;getStringWidth(Ljava/lang/String;)I")
    )
    private int hyinfo$rowWidth(FontRenderer font, String text) {
        int width = font.getStringWidth(text);
        String[] cells = hyinfo$pending;
        if (cells == null) return width;
        hyinfo$pending = null;

        hyinfo$nameWidth = Math.max(hyinfo$nameWidth, width);
        if (cells[0] != null) hyinfo$starsWidth = Math.max(hyinfo$starsWidth, font.getStringWidth(cells[0]));
        if (cells[1] != null) hyinfo$kdrWidth = Math.max(hyinfo$kdrWidth, font.getStringWidth(cells[1]));
        if (cells[2] != null) hyinfo$wlrWidth = Math.max(hyinfo$wlrWidth, font.getStringWidth(cells[2]));

        return hyinfo$column(hyinfo$starsWidth) + hyinfo$nameWidth + hyinfo$column(hyinfo$kdrWidth) + hyinfo$column(hyinfo$wlrWidth);
    }

    @Redirect(
            method = "renderPlayerlist",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/FontRenderer;drawStringWithShadow(Ljava/lang/String;FFI)I")
    )
    private int hyinfo$drawRow(FontRenderer font, String text, float x, float y, int color) {
        String[] cells = hyinfo$pending;
        if (cells == null) return font.drawStringWithShadow(text, x, y, color);
        hyinfo$pending = null;

        if (cells[0] != null) font.drawStringWithShadow(cells[0], x, y, color);
        float nameX = x + hyinfo$column(hyinfo$starsWidth);
        int end = font.drawStringWithShadow(text, nameX, y, color);

        float right = nameX + hyinfo$nameWidth + hyinfo$column(hyinfo$kdrWidth);
        if (cells[1] != null) font.drawStringWithShadow(cells[1], right - font.getStringWidth(cells[1]), y, color);
        right += hyinfo$column(hyinfo$wlrWidth);
        if (cells[2] != null) font.drawStringWithShadow(cells[2], right - font.getStringWidth(cells[2]), y, color);
        return end;
    }
    //?} else {
    /*@Unique
    private Component[] hyinfo$pending;

    @Inject(method = "extractRenderState", at = @At("HEAD"))
    private void hyinfo$resetColumns(CallbackInfo ci) {
        hyinfo$starsWidth = hyinfo$nameWidth = hyinfo$kdrWidth = hyinfo$wlrWidth = 0;
        hyinfo$pending = null;
    }

    @Redirect(
            method = "extractRenderState",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/PlayerTabOverlay;getNameForDisplay(Lnet/minecraft/client/multiplayer/PlayerInfo;)Lnet/minecraft/network/chat/Component;")
    )
    private Component hyinfo$captureRow(PlayerTabOverlay overlay, PlayerInfo info) {
        hyinfo$pending = null;
        UUID uuid = info.getProfile().id();
        if (HypixelPackets.INSTANCE.getOnHypixel()) {
            hyinfo$pending = hyinfo$cells(uuid);
        }
        return overlay.getNameForDisplay(info);
    }

    @Redirect(
            method = "extractRenderState",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;width(Lnet/minecraft/network/chat/FormattedText;)I")
    )
    private int hyinfo$rowWidth(Font font, FormattedText text) {
        int width = font.width(text);
        Component[] cells = hyinfo$pending;
        if (cells == null) return width;
        hyinfo$pending = null;

        hyinfo$nameWidth = Math.max(hyinfo$nameWidth, width);
        if (cells[0] != null) hyinfo$starsWidth = Math.max(hyinfo$starsWidth, font.width(cells[0].getVisualOrderText()));
        if (cells[1] != null) hyinfo$kdrWidth = Math.max(hyinfo$kdrWidth, font.width(cells[1].getVisualOrderText()));
        if (cells[2] != null) hyinfo$wlrWidth = Math.max(hyinfo$wlrWidth, font.width(cells[2].getVisualOrderText()));

        return hyinfo$column(hyinfo$starsWidth) + hyinfo$nameWidth
                + hyinfo$column(hyinfo$kdrWidth) + hyinfo$column(hyinfo$wlrWidth);
    }

    @Redirect(
            method = "extractRenderState",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;III)V")
    )
    private void hyinfo$drawRow(GuiGraphicsExtractor graphics, Font font, Component text, int x, int y, int color) {
        Component[] cells = hyinfo$pending;
        if (cells == null) {
            graphics.text(font, text, x, y, color);
            return;
        }
        hyinfo$pending = null;

        if (cells[0] != null) graphics.text(font, cells[0], x, y, color);
        int nameX = x + hyinfo$column(hyinfo$starsWidth);
        graphics.text(font, text, nameX, y, color);

        int right = nameX + hyinfo$nameWidth + hyinfo$column(hyinfo$kdrWidth);
        if (cells[1] != null) graphics.text(font, cells[1], right - font.width(cells[1].getVisualOrderText()), y, color);
        right += hyinfo$column(hyinfo$wlrWidth);
        if (cells[2] != null) graphics.text(font, cells[2], right - font.width(cells[2].getVisualOrderText()), y, color);
    }
    *///?}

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

        boolean bedwars = HypixelPackets.INSTANCE.getInBedwars() && HyInfoConfig.INSTANCE.getShowBedwarsStarsInTablist();
        boolean skywars = HypixelPackets.INSTANCE.getInSkywars() && HyInfoConfig.INSTANCE.getShowSkywarsStarsInTablist();
        boolean duels = HypixelPackets.INSTANCE.getInDuels() && HyInfoConfig.INSTANCE.getShowDuelsDivisionInTablist();
        if (!bedwars && !skywars && !duels) return cells;

        String id = uuid.toString();
        HypixelStatsFetcher.INSTANCE.requestStats(id);

        if (HypixelStatsFetcher.INSTANCE.getRateLimitedIndicators().contains(id)) {
            if (HyInfoConfig.INSTANCE.getShowRateLimitedIndicatorInTablist()) {
                cells[0] = hyinfo$literal(HyInfoConfig.INSTANCE.getRateLimitedIndicatorText());
            }
            return cells;
        }

        HypixelStatsFetcher.CachedStats stats = HypixelStatsFetcher.INSTANCE.getCachedStats(id);
        if (bedwars) {
            hyinfo$add(cells, 0, stats.getBedwars());
            hyinfo$add(cells, 1, stats.getBedwarsFkdr());
            hyinfo$add(cells, 2, stats.getBedwarsWlr());
        }
        if (skywars) {
            hyinfo$add(cells, 0, stats.getSkywars());
            hyinfo$add(cells, 1, stats.getSkywarsKdr());
            hyinfo$add(cells, 2, stats.getSkywarsWlr());
        }
        if (duels) {
            hyinfo$add(cells, 0, stats.getDuels());
            hyinfo$add(cells, 1, stats.getDuelsKdr());
            hyinfo$add(cells, 2, stats.getDuelsWlr());
        }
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

    @Unique
    private static int hyinfo$column(int width) {
        return width == 0 ? 0 : width + HYINFO$GAP;
    }
}