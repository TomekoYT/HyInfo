package tomeko.hyinfo.mixins;

//? if 1.8.9 {
/*import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import tomeko.hyinfo.teammates.ApolloTeams;

// Reads Lunar Client Apollo packets (the lunar:apollo channel) on 1.8.9, where there is no Fabric networking API.
// Injected after the packet is moved to the client thread, and without consuming the payload.
@Mixin(NetHandlerPlayClient.class)
abstract class ApolloPayloadMixin {
    @Inject(method = "handleCustomPayload", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/PacketThreadUtil;checkThreadAndEnqueue(Lnet/minecraft/network/Packet;Lnet/minecraft/network/INetHandler;Lnet/minecraft/util/IThreadListener;)V", shift = At.Shift.AFTER))
    private void hyinfo$onCustomPayload(S3FPacketCustomPayload packet, CallbackInfo ci) {
        if (!ApolloTeams.CHANNEL.equals(packet.getChannelName())) return;

        PacketBuffer data = packet.getBufferData();
        byte[] bytes = new byte[data.readableBytes()];
        data.getBytes(data.readerIndex(), bytes);
        ApolloTeams.handle(bytes);
    }
}
*///?}
