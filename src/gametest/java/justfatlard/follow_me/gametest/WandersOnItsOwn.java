package justfatlard.follow_me.gametest;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import justfatlard.follow_me.Tethers;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.phys.Vec3;

/** A ride behind nobody, with no key touched, takes its rider somewhere by itself. */
public final class WandersOnItsOwn implements FabricClientGameTest {
	/** Three seconds at a trot is twenty blocks; a quarter of that is going somewhere. */
	private static final double SOMEWHERE = 5;

	@Override
	public void runTest(ClientGameTestContext context) {
		List<String> failed = new ArrayList<>();
		Smoke.run(context, "follow-me", session -> {
			AtomicReference<Vec3> start = new AtomicReference<>();
			session.onServer(s -> {
				start.set(session.player().position());
				if (!Tethers.wander(session.player())) failed.add("the ride did not start");
			});
			try {
				session.waitTicks(60);
				session.onServer(s -> {
					Vec3 at = session.player().position();
					double gone = Math.hypot(at.x - start.get().x, at.z - start.get().z);
					if (gone < SOMEWHERE) failed.add("left alone for three seconds, the ride went " + String.format("%.1f", gone) + " blocks");
				});
			} finally {
				session.onServer(s -> Tethers.stop(session.player()));
			}
		});
		if (!failed.isEmpty()) throw new AssertionError(String.join("; ", failed));
		System.out.println("[follow-me-test] wanders on its own passed");
	}
}
