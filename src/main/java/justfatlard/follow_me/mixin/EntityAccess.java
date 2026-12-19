package justfatlard.follow_me.mixin;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Entity.class)
public interface EntityAccess {
	@Accessor("DATA_SHARED_FLAGS_ID")
	static EntityDataAccessor<Byte> followMe$sharedFlags() {
		throw new AssertionError();
	}
}
