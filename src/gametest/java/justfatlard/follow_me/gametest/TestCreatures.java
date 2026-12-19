package justfatlard.follow_me.gametest;

import justfatlard.follow_me.api.RideCreatures;
import net.minecraft.world.entity.EntityTypes;

/** Creatures as another mod would add them: a snow golem to ride as, and a mule to ride on when {@link #mules} says. */
public final class TestCreatures implements RideCreatures {
	static volatile boolean mules;

	@Override
	public void register(Registry registry) {
		registry.rideAs("snowling", EntityTypes.SNOW_GOLEM, 0.5, Kind.GROUND, "minecraft:snow_golem_spawn_egg");
		registry.rideOn(EntityTypes.MULE, 1.0, Kind.GROUND, (level, at) -> mules);
	}
}
