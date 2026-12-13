package justfatlard.follow_me.mixin;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChunkMap.class)
public interface ChunkMapAccess {
	/** Each entity's tracker, by entity id: a {@link TrackedEntityAccess}. */
	@Accessor("entityMap")
	Int2ObjectMap<?> followMe$entityMap();
}
