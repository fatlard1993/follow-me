package justfatlard.follow_me.integration;

import java.util.Set;
import justfatlard.follow_me.api.RideCreatures;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.Version;
import net.fabricmc.loader.api.VersionParsingException;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/**
 * The suite's own creatures, ridden on where each lives: a stone giant on its mountain, a bear in
 * its woods, a shark in its sea. Each is looked up by id, so a mod that is not installed is simply
 * not there, and nothing here compiles against it. The biomes are each mod's own spawn and
 * worldgen lists, copied: keep them in step.
 *
 * <p>And the baby ender dragon's hatchlings in the End, and a baby one to ride as, once
 * {@link #DRAGONS_HOLD_STILL}: before it, a hatchling grew on its clock with a rider on, and growing
 * threw them off. Only a client with Pandorical draws one.
 */
public final class SuiteCreatures implements RideCreatures {
	@Override
	public void register(Registry registry) {
		// Mountains first: a grove has frost giants and brown bears both, and is a mountain before a wood.
		String giants = "stone-giants-justfatlard";
		on(registry, giants, "mossy_giant", Kind.GROUND, Set.of(Biomes.MEADOW, Biomes.WINDSWEPT_FOREST));
		on(registry, giants, "crag_giant", Kind.GROUND, Set.of(Biomes.WINDSWEPT_HILLS, Biomes.WINDSWEPT_GRAVELLY_HILLS));
		on(registry, giants, "peak_giant", Kind.GROUND, Set.of(Biomes.STONY_PEAKS));
		on(registry, giants, "shore_giant", Kind.GROUND, Set.of(Biomes.STONY_SHORE));
		on(registry, giants, "frost_giant", Kind.GROUND,
			Set.of(Biomes.FROZEN_PEAKS, Biomes.JAGGED_PEAKS, Biomes.SNOWY_SLOPES, Biomes.GROVE));

		// Only where nothing of Follow Me's own already suits: a dark forest keeps its wolf, a jungle its panda.
		String bears = "beets-bears-justfatlard";
		on(registry, bears, "black_bear", Kind.GROUND, Set.of(Biomes.FOREST, Biomes.BIRCH_FOREST));
		on(registry, bears, "brown_bear", Kind.GROUND,
			Set.of(Biomes.OLD_GROWTH_PINE_TAIGA, Biomes.OLD_GROWTH_SPRUCE_TAIGA));

		String dragons = "baby-ender-dragon-justfatlard";
		if (atLeast(dragons, DRAGONS_HOLD_STILL)) {
			Set<ResourceKey<Biome>> end = Set.of(Biomes.THE_END, Biomes.END_HIGHLANDS, Biomes.END_MIDLANDS,
				Biomes.SMALL_END_ISLANDS, Biomes.END_BARRENS);
			on(registry, dragons, "adolescent", Kind.GROUND, end);
			on(registry, dragons, "young_adult", Kind.FLYING, end);
			as(registry, dragons, "baby", "dragon", Kind.GROUND, "minecraft:dragon_egg");
		}

		// The warm ocean keeps its dolphin.
		on(registry, "cobble-jaws-justfatlard", "shark", Kind.FLUID,
			Set.of(Biomes.OCEAN, Biomes.DEEP_OCEAN, Biomes.LUKEWARM_OCEAN, Biomes.DEEP_LUKEWARM_OCEAN));
	}

	/** The first Baby Ender Dragon whose hatchlings neither grow nor imprint while ridden. */
	private static final String DRAGONS_HOLD_STILL = "0.1.4";

	private static boolean atLeast(String mod, String version) {
		return FabricLoader.getInstance().getModContainer(mod).map(container -> {
			try {
				return container.getMetadata().getVersion().compareTo(Version.parse(version)) >= 0;
			} catch (VersionParsingException e) {
				return false;
			}
		}).orElse(false);
	}

	@SuppressWarnings("unchecked")
	private static void as(Registry registry, String mod, String path, String name, Kind kind, String icon) {
		BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.fromNamespaceAndPath(mod, path)).ifPresent(type ->
			registry.rideAs(name, (EntityType<? extends Mob>) type, 1.0, kind, icon));
	}

	@SuppressWarnings("unchecked")
	private static void on(Registry registry, String mod, String path, Kind kind, Set<ResourceKey<Biome>> biomes) {
		var type = BuiltInRegistries.ENTITY_TYPE.getOptional(Identifier.fromNamespaceAndPath(mod, path));
		if (type.isEmpty()) return;
		registry.rideOn((EntityType<? extends Mob>) type.get(), 1.0, kind, (level, at) -> {
			if (kind == Kind.FLUID && !level.getFluidState(at).is(net.minecraft.tags.FluidTags.WATER)) return false;
			var biome = level.getBiome(at);
			for (ResourceKey<Biome> key : biomes) {
				if (biome.is(key)) return true;
			}
			return false;
		});
	}
}
