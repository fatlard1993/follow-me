# What carries you

By what is underfoot first, then where you are:

| Where | Ride |
|---|---|
| Lava, and most of the Nether | Strider |
| The End | Happy ghast |
| Warm and lukewarm oceans | Dolphin |
| Other water | Nautilus |
| Crimson forest | Hoglin |
| Soul sand valley | Skeleton horse |
| Lush caves | Giant axolotl |
| Other caves and underground | Sniffer |
| Mushroom fields | Mooshroom |
| Desert | Camel, or a camel husk at night |
| Badlands | Giant armadillo |
| Cherry grove | Big pink pig |
| Snow | Polar bear |
| Jungle | Panda |
| Swamp | Giant frog |
| Pale garden | Zombie horse |
| Flower forest | Giant rabbit |
| Meadow, sunflower plains | Donkey |
| Dark forest | Big wolf |
| Taiga | Giant fox |
| Beach | Giant turtle |
| Savanna, windswept hills | Llama |
| Mountains | Big goat |
| Anywhere else | Horse |

When the leader glides, flies or climbs, or crosses a drop, the ride takes to the air instead:

| Where | Flier |
|---|---|
| The Nether, the End | Happy ghast |
| Caves and underground | Giant bat |
| Jungle | Giant parrot |
| Flower forest, meadow, sunflower plains, cherry grove | Giant bee |
| Snow, mountains, windswept hills | Giant allay |
| Anywhere else | Baby happy ghast |

## With the rest of the suite

When these mods are installed, their creatures carry you where they live, ahead of the tables above:

| Mod | Where | Ride |
|---|---|---|
| [Stone Giants](https://github.com/fatlard1993/stone-giants) | Meadow, windswept forest | Mossy giant |
| | Windswept hills | Crag giant |
| | Stony peaks | Peak giant |
| | Stony shore | Shore giant |
| | Frozen and jagged peaks, snowy slopes, grove | Frost giant |
| [Beets Bears](https://github.com/fatlard1993/beets-bears) | Forest, birch forest | Black bear |
| | Old growth taiga | Brown bear |
| [Cobble Jaws](https://github.com/fatlard1993/cobble-jaws) | Ocean, deep ocean, lukewarm oceans | Shark |
| [Baby Ender Dragon](https://github.com/fatlard1993/baby-ender-dragon) 0.1.4 or later | The End | Adolescent dragon, or a young adult in the air |

Each is cut down to a block and a bit across like everything else, giants included. Baby Ender Dragon also adds a baby dragon to ride as, `/follow as dragon`. Only a game with Pandorical draws its dragons, so a player without it sees nothing where one rides.

## For mod makers

Another mod adds creatures through the `follow-me` entrypoint. It compiles against `RideCreatures`, and still runs without Follow Me installed:

```json
"entrypoints": { "follow-me": ["com.example.mymod.MyRides"] },
"suggests": { "follow-me": "*" }
```

```java
public final class MyRides implements RideCreatures {
	@Override
	public void register(Registry registry) {
		// Ridden on where it suits, ahead of Follow Me's own choice for the place.
		registry.rideOn(MyEntities.MOOSE, 1.0, Kind.GROUND, (level, at) -> level.getBiome(at).is(MyBiomes.BOREAL));
		// Ridden as: /follow as wisp, and a button in the choice of how to ride.
		registry.rideAs("wisp", MyEntities.WISP, 1.0, Kind.FLYING, "mymod:wisp_spawn_egg");
	}
}
```

A `GROUND` creature is asked about on land, a `FLUID` one inside water or lava, and a `FLYING` one when the ride takes to the air; of several that suit, the first registered wins. Follow Me moves the creature itself, with no AI, gravity or physics, and nothing can hurt it, so it only has to look right. The question of where it suits is asked every tick of a ride, so keep it cheap. Names to ride as are one lowercase word, and a name already taken is left out with a warning in the log.
