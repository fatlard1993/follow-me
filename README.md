# Follow Me

<a href="https://fatlard1993.github.io/ender-index/mod/github/fatlard1993/follow-me"><img src="https://fatlard1993.github.io/ender-index/badge.svg" alt="Get it on ender index"></a>

Ask to follow another player, or ask them to follow you, and once they say yes the follower rides along behind the leader without touching a key, on a creature that suits the land underneath. For a long trip, a trip taken away from the keyboard, or a small child who would otherwise be left behind at the first hill.

![A player walking across open grass with another riding along a few lengths behind on a small white mount](screenshots/riding-along.jpg)

## What it does

- **Hands off.** The follower is sat on a creature that carries them along the leader's own trail, not a straight line at them, and as the land changes the creature swaps for another.
- **Guaranteed safe.** Neither the creature nor its rider can be hurt, drown or burn, and no mob targets a rider.
- **Never left behind.** Fall far behind and the ride skips ahead along the trail; it meets the follower through a portal, catches up with a leader who teleports, and waits for one who dies.
- **Riding as.** `/follow as parrot`, `cat`, `ghastling` and more has you ride as a small creature instead of on one, seeing from it. `/follow choose` picks from a list with a picture of each.
- **Behind nobody.** For ops, `/follow nobody` is a ride with nobody to follow, that goes somewhere by itself until you take over with the movement keys. An op can put anybody on one with `/follow assign`.
- **Behind a ship.** With [Big Boats](https://github.com/fatlard1993/big-boats) installed, following somebody at the wheel of a ship puts you on a little ship of your own.

## Asking

Either way round, the one who did not ask is the one who answers: a follower agrees to be steered, a leader agrees to be followed.

- `/follow <player>` asks if you can ride along behind them.
- `/follow lead <player>` offers them a ride along behind you.
- `/follow nobody`, for ops, puts you on a ride of your own to steer (see above).
- `/follow stop` gets you off, and stops anybody riding behind you. Either of you can end it at any time.
- `/follow accept <player>` and `/follow deny <player>` answer.

The ask arrives in the notice tray with buttons to answer it, or as a clickable line in chat for a game that cannot draw the tray. It lapses after a minute. Asking again, either way, takes back the first ask.

There is a **Follow** action menu too. **Ride along** picks who by face and then how to ride, on a creature or as one, before the ask goes; **Wander**, for ops, asks how before you set off; **Give a ride** picks who; **How to ride** changes it at any time; and **Stop**.

## Learn more

- [The ride](docs/riding.md): everything a ride does and does not do, riding as a small flier, and the sloop behind a ship.
- [Behind nobody](docs/wandering.md): an op's ride of their own, left alone or steered, and its keys.
- [What carries you](docs/creatures.md): the creature for each kind of land, the flier when the leader takes to the air, and how another mod adds creatures of its own.

## For server owners

### Installing

- Minecraft, Fabric Loader, [Fabric API](https://modrinth.com/mod/fabric-api): the versions declared in this mod's `gradle.properties`.
- [Pandorical](https://github.com/fatlard1993/pandorical) on the server, and on every Java player's own game, which cannot join without it. All of it can be done with `/follow` as well.
- Optional: [Big Boats](https://github.com/fatlard1993/big-boats), for following a ship on a sloop.

### Putting players behind a leader

`/follow assign <players> <leader>`, for ops, puts one or more players behind a leader without asking, wherever they are. A player already following somebody switches to the new leader without getting off. `nobody` as the leader puts them on rides of their own instead.

### Pandorical

Pandorical is required on the server. The notice tray asks arrive in, the Follow action menu, the command help and the mod's page of the mod menu are all its. Players need Pandorical on their own game as well: a server running it turns away a Java game without it. The rides are ordinary creatures.

### Configuration

`config/follow-me.properties`, or the mod's page in the mod menu for ops:

| Setting | Default | |
|---|---|---|
| `leash` | `32` | How close, in blocks, a follower must be to the leader for an ask to start it, from 16 to 128. `/follow assign` is not held to it. |

How long an ask stands is one setting for every mod's requests, on Pandorical's page of the mod menu.
