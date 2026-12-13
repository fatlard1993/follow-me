package justfatlard.follow_me.mixin;

import justfatlard.follow_me.Tethers;
import net.minecraft.network.protocol.game.ServerboundPunchPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public class PunchMixin {
	@Shadow public ServerPlayer player;

	/** A rider's click at nothing in reach points, as a click on a block or a mob does. */
	@Inject(method = "handlePunch", at = @At("TAIL"))
	private void followMe$riderPoints(ServerboundPunchPacket packet, CallbackInfo ci) {
		Tethers.point(player);
	}
}
