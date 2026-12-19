package justfatlard.follow_me.api;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

/**
 * Creatures another mod adds to the ride: ones to ride on where they suit the place, and ones to
 * ride as, offered beside the parrot and the bat.
 *
 * <pre>{@code
 * "entrypoints": { "follow-me": ["com.example.mymod.MyRides"] },
 * "suggests": { "follow-me": "*" }
 * }</pre>
 *
 * <p>Asked once, the first time a ride or a command needs to know, which is after every mod has
 * initialised, so the entity types it names are registered by then. A creature is moved by Follow
 * Me along the trail with no AI, gravity or physics, can't be hurt, and is put away when the ride
 * changes; it only has to look right.
 */
public interface RideCreatures {
	String ENTRYPOINT = "follow-me";

	void register(Registry registry);

	/** How a creature keeps to the trail. */
	enum Kind {
		/** Walks on whatever is under the trail. */
		GROUND,
		/** Swims or wades the trail as it is: water, lava. */
		FLUID,
		/** Flies the trail as it is, up ladders and off cliffs. */
		FLYING
	}

	/** Whether a place suits a creature. Asked every tick of a ride, so keep it cheap. */
	@FunctionalInterface
	interface Where {
		boolean suits(ServerLevel level, BlockPos at);
	}

	interface Registry {
		/**
		 * Ridden on wherever {@code where} says, ahead of Follow Me's own choice for the place: a
		 * {@code FLUID} creature is asked about inside water or lava, a {@code FLYING} one when the
		 * ride takes to the air, a {@code GROUND} one everywhere else. Of several that suit, the first
		 * registered wins.
		 *
		 * @param scale how much bigger to draw it, for a creature too small to sit on; it is held to
		 *              a block and a bit across however big this is
		 */
		void rideOn(EntityType<? extends Mob> type, double scale, Kind kind, Where where);

		/**
		 * Offered to ride as: {@code /follow as <name>}, and an answer in the choice of how to ride.
		 * The rider is hidden from everybody else and sees from the creature; it wears their name.
		 *
		 * @param name one lowercase word, what a player calls it; a name already taken is left out
		 * @param icon an item id for its button, usually its spawn egg
		 */
		void rideAs(String name, EntityType<? extends Mob> type, double scale, Kind kind, String icon);
	}
}
