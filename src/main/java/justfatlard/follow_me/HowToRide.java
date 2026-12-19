package justfatlard.follow_me;

import java.util.ArrayList;
import java.util.List;
import justfatlard.pandorical.api.Capabilities;
import justfatlard.pandorical.api.DialogApi;
import justfatlard.pandorical.api.PandoricalApi;
import net.minecraft.server.level.ServerPlayer;

/**
 * How to ride, asked on the way into a ride: on a creature that suits the land, or as one of the
 * creatures to ride as. The answer stays with the player for every ride after, as
 * {@code /follow as} and {@code /follow on} leave it.
 */
final class HowToRide {
	private HowToRide() {}

	private static final String NOW = "#5CC85C";

	/**
	 * The choice, then {@code then} once it is made. Walking away chooses nothing and does nothing.
	 * A player without Pandorical's screens is not asked, and goes on as they last chose.
	 */
	static void ask(ServerPlayer player, String title, Runnable then) {
		if (!PandoricalApi.hasCapability(player, Capabilities.SCREENS)) {
			then.run();
			return;
		}
		Rides.Theme current = Rides.chosen(player);
		List<Rides.Theme> guises = Rides.Theme.guises();
		List<DialogApi.Choice> choices = new ArrayList<>();
		for (Rides.Theme theme : guises) {
			choices.add(new DialogApi.Choice("As " + Rides.article(theme) + " " + theme.shortName(), theme == current ? NOW : null, theme.icon));
		}
		DialogApi.Dialog dialog = new DialogApi.Dialog(title, "How do you want to ride?", null,
			new DialogApi.Choice("On a creature that suits the land", current == null ? NOW : null, null),
			new DialogApi.Icon("minecraft:saddle", 1), choices);
		PandoricalApi.dialogs().open(player, dialog, (who, index) -> {
			if (index == DialogApi.WALKED_AWAY || index > guises.size()) return;
			Rides.Theme as = index == 0 ? null : guises.get(index - 1);
			choose(who, as);
			then.run();
		});
	}

	/** Chosen, and told so. */
	static void choose(ServerPlayer player, Rides.Theme as) {
		Rides.choose(player, as);
		Main.say(player, as == null ? "Riding on a creature that suits the land" : label(as) + "; /follow on to ride on a creature again");
	}

	static String label(Rides.Theme theme) {
		return "Riding as " + Rides.article(theme) + " " + theme.shortName();
	}
}
