package justfatlard.follow_me.gametest;

import java.util.List;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.resources.Identifier;

/**
 * This mod loads, its mixins bind, and a world comes up with it installed.
 *
 * <p>At the full level it also checks the puff a ride appears in loads as a composed sound of its
 * own, in place of a chicken's egg plop that would say a chicken was there.
 */
public final class SmokeTest implements FabricClientGameTest {

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, "follow-me", session -> {
			// Pandorical's client classes are not on this test's compile path, so it is asked by name.
			var id = Identifier.fromNamespaceAndPath("follow-me", "poof");
			Object composed = context.computeOnClient(client -> call(strands(), null, "composed", id));
			if (composed == null) throw new AssertionError("the ride's poof was not loaded as a composed sound");
			for (Object named : (List<?>) call(composed.getClass(), composed, "sounds")) {
				if (context.computeOnClient(client -> client.getSoundManager().getSoundEvent((Identifier) named)) == null) {
					throw new AssertionError("the ride's poof names " + named + ", which the game has no sound for");
				}
			}
		});
	}

	private static Class<?> strands() {
		try {
			return Class.forName("justfatlard.pandorical.client.ambience.Strands");
		} catch (ClassNotFoundException e) {
			throw new AssertionError("Pandorical has no Strands to ask for composed sounds", e);
		}
	}

	private static Object call(Class<?> type, Object on, String method, Object... args) {
		try {
			for (var each : type.getMethods()) {
				if (each.getName().equals(method) && each.getParameterCount() == args.length) return each.invoke(on, args);
			}
		} catch (ReflectiveOperationException e) {
			throw new AssertionError("could not ask Pandorical's " + type.getSimpleName() + "." + method, e);
		}
		throw new AssertionError("Pandorical's " + type.getSimpleName() + " has no " + method);
	}
}
