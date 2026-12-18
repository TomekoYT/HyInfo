package tomeko.hyinfo.mixins;

//? if 1.8.9 {
/*import net.minecraft.client.renderer.EntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tomeko.hyinfo.event.LevelRenderEvents;
import tomeko.hyinfo.event.RenderWorldLastEvent;

@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
    @Inject(method = "renderWorldPass", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/RenderGlobal;renderBlockLayer(Lnet/minecraft/util/EnumWorldBlockLayer;DILnet/minecraft/entity/Entity;)I", ordinal = 3, shift = At.Shift.AFTER))
    private void hyinfo$afterTranslucent(int pass, float partialTicks, long finishTimeNano, CallbackInfo ci) {
        LevelRenderEvents.AFTER_TRANSLUCENT_FEATURES.invoker().onAfterTranslucent(new RenderWorldLastEvent(partialTicks));
    }
}
*///?}
