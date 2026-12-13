package justfatlard.follow_me.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import justfatlard.follow_me.Rides;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerPlayer.class)
public class ServerPlayerMixin {
	/** Riding as a creature, nobody else is sent the rider: only the creature, wearing their name. */
	@ModifyReturnValue(method = "broadcastToPlayer", at = @At("RETURN"))
	private boolean followMe$unseenRidingAs(boolean original, @Local(argsOnly = true) ServerPlayer viewer) {
		ServerPlayer self = (ServerPlayer) (Object) this;
		return original && (viewer == self || !Rides.ridingAs(self));
	}
}
