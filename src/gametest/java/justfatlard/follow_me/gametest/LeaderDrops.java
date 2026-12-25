package justfatlard.follow_me.gametest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.net.ServerSocket;
import java.util.Properties;
import java.util.UUID;
import java.util.function.Supplier;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import justfatlard.follow_me.Tethers;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Whoever rides behind a player whose connection drops is set down where that player was, and the ride
 * is gone. Moving them is the server's own thread's to do, so the ride is as it was while that is held.
 */
public final class LeaderDrops implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		if (!Smoke.full()) return;
		try (TestDedicatedServerContext server = context.worldBuilder().createServer(onFreePort())) {
			TestDedicatedServerConnection connection = server.connect();
			connection.waitForChunksRender();
			ServerPlayer leader = server.computeOnServer(s -> connection.getServerPlayer());
			ServerPlayer rider = server.computeOnServer(s -> {
				ServerPlayer joined = join(s, "Lea");
				Vec3 beside = leader.position().add(2, 0, 0);
				joined.teleportTo(beside.x, beside.y, beside.z);
				check(Tethers.start(joined, leader, true), "the ride did not start");
				return joined;
			});
			context.waitTicks(30);
			Entity mount = server.computeOnServer(s -> rider.getVehicle());
			check(mount != null, "the rider was never put on a ride: the scene is wrong");
			Vec3 at = server.computeOnServer(s -> leader.position());

			String wrong = dropHeld(context, server, leader, () ->
				Tethers.carried(rider) && rider.getVehicle() == mount ? null : "the ride was ended off the server's thread");
			server.runOnServer(s -> {
				check(!Tethers.carried(rider) && rider.getVehicle() == null, "the rider is still on the ride with nobody ahead");
				check(mount.isRemoved(), "the ride is still in the world");
				check(rider.position().distanceTo(at) < 3, "the rider was left at " + rider.position() + ", not by " + at);
				rider.connection.onDisconnect(new DisconnectionDetails(Component.literal("the test is over")));
			});
			check(wrong == null, wrong);
		}
		System.out.println("[follow-me test] PASSED LeaderDrops");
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

	/**
	 * Cuts the player's connection while the server's own thread is held, and gives what was wrong by the
	 * end of the hold, or null. What the drop does off that thread is done by then; what waits for it is not.
	 */
	private static @Nullable String dropHeld(ClientGameTestContext context, TestDedicatedServerContext server,
			ServerPlayer player, Supplier<@Nullable String> undone) {
		String wrong = server.computeOnServer(s -> {
			Minecraft.getInstance().getConnection().getConnection().disconnect(Component.literal("cut"));
			for (int i = 0; i < 100 && player.connection.isAcceptingMessages(); i++) sleep(50);
			check(!player.connection.isAcceptingMessages(), "the server never saw the connection drop: the scene is wrong");
			sleep(500);
			return undone.get();
		});
		context.waitFor(client -> client.level == null);
		context.waitTicks(20);
		context.setScreen(TitleScreen::new);
		server.runOnServer(s -> check(!s.getPlayerList().getPlayers().contains(player), "the player is still on"));
		return wrong;
	}

	private static void sleep(long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException e) {
			throw new AssertionError(e);
		}
	}

	/** Not the default port: a real server may be running beside the test. */
	private static Properties onFreePort() {
		Properties properties = new Properties();
		try (ServerSocket socket = new ServerSocket(0)) {
			properties.setProperty("server-port", String.valueOf(socket.getLocalPort()));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return properties;
	}

	private static void check(boolean ok, String complaint) {
		if (!ok) throw new AssertionError(complaint);
	}
}
