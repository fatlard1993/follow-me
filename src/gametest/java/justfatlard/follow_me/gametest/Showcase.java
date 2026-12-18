package justfatlard.follow_me.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import justfatlard.follow_me.Tethers;
import justfatlard.pandorical.api.PandoricalApi;
import justfatlard.pandorical.gametest.Pictures;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.network.Connection;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.world.phys.Vec3;

/**
 * The picture for the readme: a player walking across open grass with another riding along a few
 * lengths behind on a creature, seen from in front of the leader.
 */
public final class Showcase implements FabricClientGameTest {
	private static final long SEED = 20261218L;
	/** How far the leader walks before stopping, and how far a tick. */
	private static final int STEPS = 120;
	private static final double STRIDE = 0.2;

	@Override
	public void runTest(ClientGameTestContext context) {
		// Only a picture comes of this, so without -Ppictures its world is not built at all.
		if (!Pictures.wanted()) return;
		try (TestSingleplayerContext world = Pictures.world(context, SEED)) {
			TestServerContext server = world.getServer();
			TestServerConnection connection = world.getConnection();
			server.waitFor(s -> PandoricalApi.isAvailable(connection.getServerPlayer()));
			Pictures.stage(context, server, Pictures.MORNING);

			BlockPos lawn = server.computeOnServer(s -> {
				BlockPos spawn = connection.getServerPlayer().blockPosition();
				BlockPos flat = Pictures.flattest(s.overworld(), spawn, "minecraft:plains", 600, 40);
				return flat == null ? spawn : flat;
			});
			Pictures.look(server, Vec3.atBottomCenterOf(lawn).add(0, 4, -8), Vec3.atBottomCenterOf(lawn));
			Pictures.settle(context, connection);
			BlockPos start = server.computeOnServer(s -> {
				ServerLevel level = s.overworld();
				BlockPos ground = Pictures.ground(level, lawn.getX(), lawn.getZ() - (int) (STEPS * STRIDE / 2));
				Pictures.clearAround(level, ground.south((int) (STEPS * STRIDE / 2)), 20, 8);
				return ground;
			});
			server.runCommand("gamemode survival @a");
			server.runCommand("tp @a %.2f %d %.2f 0 10".formatted(start.getX() + 0.5, start.getY(), start.getZ() + 0.5));
			context.waitTicks(10);

			AtomicReference<ServerPlayer> lea = new AtomicReference<>();
			server.runOnServer(s -> {
				ServerPlayer host = connection.getServerPlayer();
				lea.set(join(s, "Lea", start));
				if (!Tethers.start(lea.get(), host, true)) throw new AssertionError("the ride did not start");
			});
			try {
				// The leader walks south across the grass, a little side to side, and stops; Lea rides along behind.
				for (int step = 1; step <= STEPS; step++) {
					int at = step;
					server.runOnServer(s -> {
						ServerLevel level = s.overworld();
						double x = start.getX() + 0.5 + Math.sin(at / 25.0) * 1.5;
						double z = start.getZ() + 0.5 + at * STRIDE;
						BlockPos feet = Pictures.ground(level, (int) Math.floor(x), (int) Math.floor(z));
						ServerPlayer host = connection.getServerPlayer();
						host.teleportTo(level, x, feet.getY(), z, Set.of(), 0F, 0F, true);
						host.setOnGround(true);
					});
					context.waitTick();
				}
				context.waitTicks(80);
				// Turned a little off the trail, so the camera in front of the leader does not have them
				// square in front of the rider behind.
				server.runOnServer(s -> {
					ServerPlayer host = connection.getServerPlayer();
					host.teleportTo(s.overworld(), host.getX(), host.getY(), host.getZ(), Set.of(), 28F, 8F, true);
				});
				context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
				context.waitTicks(10);
				Pictures.shoot(context, connection, "riding-along");
				context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
			} finally {
				server.runOnServer(s -> {
					Tethers.stop(lea.get());
					lea.get().connection.onDisconnect(new DisconnectionDetails(Component.literal("the picture is taken")));
				});
			}
		}
	}

	/** A player joined to the server's list, standing a few blocks behind {@code at}, as RidingAs' Lea is. */
	private static ServerPlayer join(MinecraftServer server, String name, BlockPos at) {
		GameProfile profile = new GameProfile(UUID.randomUUID(), name);
		ServerPlayer player = new ServerPlayer(server, server.overworld(), profile, ClientInformation.createDefault());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, CommonListenerCookie.createInitial(profile, false));
		player.teleportTo(server.overworld(), at.getX() + 0.5, at.getY(), at.getZ() - 3.5, Set.of(), 0F, 0F, true);
		return player;
	}
}
