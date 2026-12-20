package justfatlard.follow_me;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Collection;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import net.minecraft.commands.CommandPermissionLevels;
/**
 * {@code /follow <player>} asks to ride along behind them, {@code /follow lead <player>} offers
 * them a ride behind you, {@code /follow nobody} puts an op on a ride of their own to steer,
 * {@code /follow stop} ends any of them. {@code /follow as <creature>} rides as a small flier
 * rather than on a creature, and {@code /follow on} rides on one again: before a ride or during it.
 * {@code /follow choose} asks which in a dialog, and {@code choose <player>} and {@code choose nobody}
 * ask it on the way into a ride. {@code accept} and {@code deny}
 * answer an ask. {@code assign}, for ops, puts players behind a leader without asking.
 */
public final class FollowCommands {
	private FollowCommands() {}

	private interface Pair {
		void run(ServerPlayer self, ServerPlayer other);
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("follow")
			.then(Commands.literal("stop").executes(context -> {
				Tethers.stop(context.getSource().getPlayerOrException());
				return 1;
			}))
			.then(as())
			.then(Commands.literal("on").executes(context -> {
				HowToRide.choose(context.getSource().getPlayerOrException(), null);
				return 1;
			}))
			.then(Commands.literal("choose")
				.executes(context -> {
					HowToRide.ask(context.getSource().getPlayerOrException(), "How to ride", () -> {});
					return 1;
				})
				.then(Commands.literal("nobody").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(context -> {
					ServerPlayer self = context.getSource().getPlayerOrException();
					HowToRide.ask(self, "Wander", () -> Tethers.wander(self));
					return 1;
				}))
				.then(Commands.argument("player", EntityArgument.player()).executes(context -> pair(context, (self, other) ->
					HowToRide.ask(self, "Ride along behind " + Tethers.name(other), () -> {
						if (!other.isRemoved()) Asks.send(self, other, Asks.Way.FOLLOW);
					})))))
			// A ride behind nobody is a mount that cannot be hurt, goes anywhere and flies: an op's,
			// to hand out with assign. Behind somebody it is a lift, and that somebody said yes.
			.then(Commands.literal("nobody").requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS)).executes(context ->
				Tethers.wander(context.getSource().getPlayerOrException()) ? 1 : 0))
			.then(Commands.literal("lead").then(Commands.argument("player", EntityArgument.player())
				.executes(context -> pair(context, (self, other) -> Asks.send(self, other, Asks.Way.LEAD)))))
			.then(Commands.literal("accept").then(Commands.argument("player", EntityArgument.player())
				.executes(context -> pair(context, Asks::accept))))
			.then(Commands.literal("deny").then(Commands.argument("player", EntityArgument.player())
				.executes(context -> pair(context, Asks::deny))))
			.then(Commands.literal("assign")
				.requires(Commands.hasPermission(CommandPermissionLevels.LEVEL_GAMEMASTERS))
				.then(Commands.argument("followers", EntityArgument.players())
					.then(Commands.literal("nobody").executes(FollowCommands::assignNobody))
					.then(Commands.argument("leader", EntityArgument.player())
						.executes(FollowCommands::assign))))
			.then(Commands.argument("player", EntityArgument.player())
				.executes(context -> pair(context, (self, other) -> Asks.send(self, other, Asks.Way.FOLLOW)))));
	}

	/** {@code /follow as <creature>}: one literal each, so each is a button of its own. */
	private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> as() {
		var as = Commands.literal("as");
		for (Rides.Theme theme : Rides.Theme.guises()) {
			as.then(Commands.literal(theme.shortName()).executes(context -> {
				HowToRide.choose(context.getSource().getPlayerOrException(), theme);
				return 1;
			}));
		}
		return as;
	}

	private static int pair(CommandContext<CommandSourceStack> context, Pair action) throws CommandSyntaxException {
		action.run(context.getSource().getPlayerOrException(), EntityArgument.getPlayer(context, "player"));
		return 1;
	}

	/** Each one put on a ride of their own to steer, wherever they are. */
	private static int assignNobody(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		int started = 0;
		for (ServerPlayer rider : EntityArgument.getPlayers(context, "followers")) {
			if (Tethers.wander(rider)) started++;
		}
		int count = started;
		context.getSource().sendSuccess(() -> Component.literal(
			count + (count == 1 ? " player is" : " players are") + " wandering on a ride of their own"), true);
		return count;
	}

	/** Each one put on a ride behind the leader, wherever they are, in the order given. */
	private static int assign(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
		Collection<ServerPlayer> followers = EntityArgument.getPlayers(context, "followers");
		ServerPlayer leader = EntityArgument.getPlayer(context, "leader");
		int started = 0;
		for (ServerPlayer follower : followers) {
			if (follower == leader) continue;
			if (Tethers.start(follower, leader, false)) started++;
		}
		int count = started;
		context.getSource().sendSuccess(() -> Component.literal(
			count + (count == 1 ? " player is" : " players are") + " riding along behind " + Tethers.name(leader)), true);
		return count;
	}
}
