package justfatlard.follow_me.gametest;

import justfatlard.follow_me.Tethers;
import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.pandorical.api.RealmApi;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.EnumSet;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Nobody rides along behind or ahead of somebody held at the gate or in a sealed world (spawn-lock's
 * pen and lobby): a ride is a way across, carried through portals and teleports. The gate and the
 * seal are stand-ins switched by the test, and the other rider is a stand-in player beside the real one.
 */
public final class NoRidesAcrossTheSeal implements FabricClientGameTest {
	private static final AtomicBoolean HELD = new AtomicBoolean();
	private static final AtomicBoolean SEALED = new AtomicBoolean();

	static {
		PandoricalApi.heldWhile(player -> HELD.get() && !(player instanceof FakePlayer));
		PandoricalApi.realms().register(new RealmApi.Realm(Identifier.fromNamespaceAndPath("follow-me-gametest", "sealed"),
			Component.literal("the sealed stand-in"), dimension -> SEALED.get() && dimension == Level.OVERWORLD,
			EnumSet.of(RealmApi.Trait.SEALED)));
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		if (!Smoke.full()) return;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			TestServerConnection connection = world.getConnection();
			connection.waitForChunksRender();
			try {
				server.runOnServer(s -> {
					ServerPlayer me = connection.getServerPlayer();
					FakePlayer other = FakePlayer.get(s.overworld());
					other.setPos(me.getX() + 2, me.getY(), me.getZ());
					check(Tethers.cannot(me, other) == null, "two players side by side could not ride along: " + Tethers.cannot(me, other));

					HELD.set(true);
					check(Tethers.cannot(me, other) != null, "somebody held at the gate could ride along behind another");
					check(Tethers.cannot(other, me) != null, "somebody held at the gate could be followed");
					HELD.set(false);

					SEALED.set(true);
					check(Tethers.cannot(me, other) != null && Tethers.cannot(other, me) != null, "a ride could start in a sealed world");
					SEALED.set(false);
					check(Tethers.cannot(me, other) == null, "a ride could not start once the seal was off");
				});
			} finally {
				HELD.set(false);
				SEALED.set(false);
			}
		}
	}

	private static void check(boolean holds, String otherwise) {
		if (!holds) throw new AssertionError(otherwise);
	}
}
