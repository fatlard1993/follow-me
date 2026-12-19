package justfatlard.follow_me.gametest;

import com.mojang.authlib.GameProfile;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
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
import net.minecraft.world.entity.EntityTypes;

/**
 * {@code /follow as parrot} puts a rider on a parrot of its own size wearing their name, and nobody
 * else is sent the rider, who is small enough to see from the parrot and does not see it themselves;
 * {@code /follow on} puts them back on a creature that suits the land, seen again, at their own size.
 * Both mid-ride. Another mod's creatures, through the {@code follow-me} entrypoint, are ridden as
 * and ridden on as Follow Me's own are. Every creature ridden on stays within a block and a bit wide.
 */
public final class RidingAs implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		List<String> failed = new ArrayList<>();
		Smoke.run(context, "follow-me", session -> {
			AtomicReference<ServerPlayer> lea = new AtomicReference<>();
			session.onServer(s -> {
				ServerPlayer host = session.player();
				lea.set(join(s, "Lea", host));
				Tethers.wander(host);
			});
			try {
				session.waitTicks(5);
				session.onServer(s -> {
					ServerPlayer host = session.player();
					Entity on = host.getVehicle();
					if (on == null) failed.add("wandering, the rider is on nothing");
					else if (on.getBbWidth() > 1.21 || on.getBbHeight() > 1.51) {
						failed.add("ridden on, a " + on.getType().getDescriptionId() + " takes " + on.getBbWidth() + " by " + on.getBbHeight());
					}
					if (!host.broadcastToPlayer(lea.get())) failed.add("riding on a creature, the rider is hidden from Lea");
					run(s, host, "follow as parrot");
				});
				session.waitTicks(5);
				session.onServer(s -> {
					ServerPlayer host = session.player();
					Entity on = host.getVehicle();
					if (on == null || on.getType() != EntityTypes.PARROT) failed.add("riding as a parrot, the rider is on " + on);
					else if (!on.isCustomNameVisible() || !on.getCustomName().getString().equals(host.getGameProfile().name())) {
						failed.add("the parrot does not wear the rider's name");
					}
					if (host.broadcastToPlayer(lea.get())) failed.add("riding as a parrot, Lea is still sent the rider");
					if (!host.broadcastToPlayer(host)) failed.add("riding as a parrot, the rider is hidden from themselves");
					if (host.getScale() > 0.5F) failed.add("riding as a parrot, the rider is still " + host.getScale() + " their size");
				});
				boolean seesOwnParrot = session.context().computeOnClient(client ->
					client.player.getVehicle() == null || !client.player.getVehicle().isInvisible());
				if (seesOwnParrot) failed.add("riding as a parrot, the rider's own game still draws it");
				session.onServer(s -> {
					run(s, session.player(), "follow choose");
					if (!justfatlard.pandorical.api.PandoricalApi.dialogs().isOpen(session.player())) failed.add("/follow choose opens no dialog");
					justfatlard.pandorical.api.PandoricalApi.dialogs().close(session.player());
					run(s, session.player(), "follow as snowling");
				});
				session.waitTicks(5);
				session.onServer(s -> {
					Entity on = session.player().getVehicle();
					if (on == null || on.getType() != EntityTypes.SNOW_GOLEM) failed.add("riding as another mod's snowling, the rider is on " + on);
					run(s, session.player(), "follow on");
					TestCreatures.mules = true;
				});
				// Scenery changes wait a second, so a ride does not flicker at a border.
				session.waitTicks(30);
				session.onServer(s -> {
					Entity on = session.player().getVehicle();
					if (on == null || on.getType() != EntityTypes.MULE) failed.add("where another mod's mule suits, the rider is on " + on);
					TestCreatures.mules = false;
				});
				session.waitTicks(30);
				session.waitTicks(5);
				session.onServer(s -> {
					ServerPlayer host = session.player();
					Entity on = host.getVehicle();
					if (on == null || on.getType() == EntityTypes.PARROT || on.getType() == EntityTypes.MULE) failed.add("back on a creature, the rider is on " + on);
					if (!host.broadcastToPlayer(lea.get())) failed.add("back on a creature, the rider is still hidden from Lea");
					if (host.getScale() != 1F) failed.add("back on a creature, the rider is " + host.getScale() + " their size");
				});
			} finally {
				session.onServer(s -> {
					run(s, session.player(), "follow on");
					Tethers.stop(session.player());
					lea.get().connection.onDisconnect(new DisconnectionDetails(Component.literal("the test is over")));
				});
			}
		});
		if (!failed.isEmpty()) throw new AssertionError(String.join("; ", failed));
		System.out.println("[follow-me-test] riding as passed");
	}

	private static void run(MinecraftServer server, ServerPlayer player, String command) {
		server.getCommands().performPrefixedCommand(player.createCommandSourceStack(), command);
	}

	/** A player joined to the server's list beside the host, as StopsMidRide's Lea is. */
	private static ServerPlayer join(MinecraftServer server, String name, ServerPlayer near) {
		GameProfile profile = new GameProfile(UUID.randomUUID(), name);
		ServerPlayer player = new ServerPlayer(server, server.overworld(), profile, ClientInformation.createDefault());
		Connection connection = new Connection(PacketFlow.SERVERBOUND);
		new EmbeddedChannel(connection);
		server.getPlayerList().placeNewPlayer(connection, player, CommonListenerCookie.createInitial(profile, false));
		player.teleportTo(near.level(), near.getX() + 3, near.getY(), near.getZ(), java.util.Set.of(), 0F, 0F, true);
		return player;
	}
}
