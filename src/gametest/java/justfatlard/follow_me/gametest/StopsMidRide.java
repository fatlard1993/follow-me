package justfatlard.follow_me.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import justfatlard.follow_me.Tethers;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A ride stopped while it is under way, by either end, really stops: the rider is off it, on the
 * client too, set down beside the leader rather than left where the creature was, and the creature
 * is gone rather than carrying on along the trail or standing about with nobody on it. Likewise a
 * ride steered by its own rider, stopped while the rider still holds forward.
 *
 * <p>The leader is a second player on the server's list, joined as a connection would be and walked
 * along by the test a few blocks a second, so the ride under the real player is moving when it is
 * stopped.
 */
public final class StopsMidRide implements FabricClientGameTest {
	private static final double STEP = 0.3;

	@Override
	public void runTest(ClientGameTestContext context) {
		List<String> failed = new ArrayList<>();
		Smoke.run(context, "follow-me", session -> {
			AtomicReference<ServerPlayer> lea = new AtomicReference<>();
			session.onServer(s -> {
				ServerPlayer host = session.player();
				ServerPlayer leader = join(s, "Lea");
				lea.set(leader);
				walk(leader, host.position().add(3, 0, 0));
			});
			try {
				behind(session, lea.get(), "the follower stops", host -> Tethers.stop(host), failed);
				behind(session, lea.get(), "the leader stops", host -> Tethers.stop(lea.get()), failed);
				wandering(session, failed);
			} finally {
				session.context().getInput().releaseKey(options -> options.keyUp);
				session.onServer(s -> {
					Tethers.stop(session.player());
					leave(lea.get());
				});
			}
		});
		if (!failed.isEmpty()) throw new AssertionError(String.join("; ", failed));
		System.out.println("[follow-me-test] stops mid-ride passed");
	}

	/** The real player rides behind Lea while she walks off, and the ride is stopped under way. */
	private static void behind(Smoke.Session session, ServerPlayer lea, String how, Consumer<ServerPlayer> stop,
			List<String> failed) {
		AtomicReference<Boolean> started = new AtomicReference<>();
		session.onServer(s -> {
			ServerPlayer host = session.player();
			walk(lea, host.position().add(3, 0, 0));
			started.set(Tethers.start(host, lea, true));
		});
		if (!started.get()) {
			failed.add(how + ": the ride did not start");
			return;
		}
		Moving moving = underWay(session, () -> walk(lea, lea.position().add(STEP, 0, 0)));
		if (!moving.check(how, failed)) return;

		AtomicReference<Vec3> leaderAt = new AtomicReference<>();
		session.onServer(s -> {
			leaderAt.set(lea.position());
			stop.accept(session.player());
		});
		// She walks on: a ride still tied to her would carry on after her.
		for (int i = 0; i < 20; i++) {
			session.onServer(s -> walk(lea, lea.position().add(STEP, 0, 0)));
			session.waitTicks(1);
		}
		stopped(session, moving, how, failed);
		session.onServer(s -> {
			Vec3 at = session.player().position();
			if (flat(at, leaderAt.get()) > 3) {
				failed.add(how + ": the rider was left " + String.format("%.1f", flat(at, leaderAt.get()))
					+ " blocks from where the leader stood, not set down beside her");
			}
		});
	}

	/** The real player rides behind nobody, holding forward, and gets off while still holding it. */
	private static void wandering(Smoke.Session session, List<String> failed) {
		String how = "a wandering ride stops";
		AtomicReference<Boolean> started = new AtomicReference<>();
		session.onServer(s -> started.set(Tethers.wander(session.player())));
		if (!started.get()) {
			failed.add(how + ": the ride did not start");
			return;
		}
		session.waitTicks(5);
		session.context().getInput().holdKey(options -> options.keyUp);
		Moving moving = underWay(session, () -> {});
		if (moving.check(how, failed)) {
			session.onServer(s -> Tethers.stop(session.player()));
			session.waitTicks(20);
			stopped(session, moving, how, failed);
		}
		session.context().getInput().releaseKey(options -> options.keyUp);
	}

	/** What the ride was doing just before it was stopped. */
	private record Moving(Entity mount, double lastStep) {
		boolean check(String how, List<String> failed) {
			if (mount == null) {
				failed.add(how + ": the rider was never put on a ride");
				return false;
			}
			if (lastStep < 0.05) {
				failed.add(how + ": the ride was not moving when it came to be stopped (last step "
					+ String.format("%.3f", lastStep) + ")");
				return false;
			}
			return true;
		}
	}

	/** Forty ticks under way, the step taken each tick, and the ride as it moves at the end. */
	private static Moving underWay(Smoke.Session session, Runnable step) {
		AtomicReference<Vec3> before = new AtomicReference<>();
		AtomicReference<Moving> moving = new AtomicReference<>(new Moving(null, 0));
		for (int i = 0; i < 40; i++) {
			session.onServer(s -> {
				step.run();
				Entity mount = session.player().getVehicle();
				if (mount == null) return;
				Vec3 at = mount.position();
				double moved = before.get() == null ? 0 : flat(at, before.get());
				before.set(at);
				moving.set(new Moving(mount, moved));
			});
			session.waitTicks(1);
		}
		return moving.get();
	}

	/** Off the ride on both sides, the ride gone, and nothing left carrying anybody. */
	private static void stopped(Smoke.Session session, Moving moving, String how, List<String> failed) {
		session.onServer(s -> {
			ServerPlayer host = session.player();
			if (Tethers.carried(host)) failed.add(how + ": the rider is still tied to a ride");
			if (host.getVehicle() != null) failed.add(how + ": the rider is still sat on " + host.getVehicle());
			if (!moving.mount().isRemoved()) {
				failed.add(how + ": the ride is still in the world, at " + moving.mount().blockPosition());
			}
			List<Entity> left = host.level().getEntities((Entity) null, new AABB(host.blockPosition()).inflate(64),
				entity -> entity.entityTags().contains("follow-me.ride"));
			if (!left.isEmpty()) failed.add(how + ": " + left.size() + " ride(s) left about with nobody on them");
		});
		boolean seated = session.context().computeOnClient(client -> client.player != null && client.player.isPassenger());
		if (seated) failed.add(how + ": the rider's own game still has them sat on the ride");
	}

	private static double flat(Vec3 a, Vec3 b) {
		return Math.hypot(a.x - b.x, a.z - b.z);
	}

	/** Lea to here, on her feet: what her own game would tell the server as she walks. */
	private static void walk(ServerPlayer lea, Vec3 to) {
		lea.teleportTo(lea.level(), to.x, to.y, to.z, Set.of(), -90F, 0F, true);
		lea.setOnGround(true);
	}

	/** A player joined to the server's list as a connection would be, as Pandorical's ServerSmoke does. */
	private static ServerPlayer join(MinecraftServer server, String name) {
		GameProfile profile = new GameProfile(UUID.randomUUID(), name);
		ServerPlayer player = new ServerPlayer(server, server.overworld(), profile, ClientInformation.createDefault());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, CommonListenerCookie.createInitial(profile, false));
		return player;
	}

	private static void leave(ServerPlayer player) {
		if (player == null || player.level().getServer().getPlayerList().getPlayer(player.getUUID()) == null) return;
		player.connection.onDisconnect(new DisconnectionDetails(Component.literal("the test is over")));
	}
}
