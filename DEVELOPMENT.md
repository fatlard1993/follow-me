# Follow Me - Development Guide

For what the mod is and how it plays, see [README.md](README.md).

## Installation

Install server-side alongside its declared dependencies (see `fabric.mod.json`); connecting clients need only Pandorical. Version targets live in `gradle.properties` (Minecraft, loader, Fabric API) and `fabric.mod.json` (Java).

## Building

`./gradlew build` builds the jar into `build/libs`.

`python3 generate_icon.py` regenerates the mod menu icon from the vanilla jar.

## How the riding works

`Tethers.java` keeps who follows whom and the leader's trail: a crumb every half block, marked standable when the leader was on their feet and aloft when they were gliding, flying or climbing.

`Rides.java` carries the follower along it: a mob with no AI, no gravity and no physics, spawned unsaddled so the rider never controls it, snapped along the trail each tick by the server. A swap spawns the new mob and seats the rider on it before the old one is discarded. Trail gaps over 12 blocks (teleports, respawns) are jumped rather than flown through; skips over 32 blocks teleport the rider so their client loads the landing. The view drift sends small relative `ClientboundPlayerRotationPacket` nudges, and stops whenever the rider's own rotation changes by more than the last nudge can explain.

A tether with no leader is a wanderer: `Rides.wander` moves the ride from the rider's own movement keys (`ServerPlayer.getLastClientInput()`, sent by the client even while seated) instead of along a trail, with its own small collision checks against blocks, then seats it through the same `settle` as a carried ride. With no key held for `ROAM_IDLE` ticks (and from the start), `Rides.roam` presses keys for it instead: forward toward `Ride.bound`, a point 48 to 128 blocks off within 60 degrees of its heading, jump for a while when it has not moved for a few ticks, sneak while aloft otherwise so it lands, and a fresh bound behind it after `ROAM_GIVE_UP` ticks stuck.

Behind a leader at a Big Boats wheel, `integration/BigBoatsShips` reads her blocks (her reach from the helm, for the gap, and her commonest planks and wool) and the ride becomes `Theme.SLOOP`: an invisible armadillo at the top of the water, carrying a Pandorical structure built by `Sloop`. Big Boats is compiled against when `../big-boats` is beside this repo and built; every one of its types is named behind `isModLoaded`, with a `LinkageError` caught and warned once.

`mixin/PlayerMixin` keeps sneaking from dismounting; `mixin/PickupMixin` keeps items, arrows, tridents and experience orbs from being picked up by a rider; Fabric's `ALLOW_DAMAGE` keeps rider and mount unhurt; mounts carry the `follow-me.ride` entity tag so any left behind by a crash are discarded when their chunk loads.

Every mount's `SCALE` is its theme's, capped so it is no more than `MOUNT_WIDTH` by `MOUNT_HEIGHT` (read off the mob before scaling, so a baby's own size counts).

Riding as (`Theme.AS_*`, chosen with `/follow as`, kept as a `follow-me.as.<name>` tag on the player) overrides the land's theme and swaps at once. The mount wears the rider's name, and `mixin/ServerPlayerMixin` makes `broadcastToPlayer` false for everyone but the rider while they ride as it. Tracking only asks that again when an entity or player changes section, so `Rides.unseen` re-runs the rider's tracker through `mixin/ChunkMapAccess` and `mixin/TrackedEntityAccess` the moment it changes.

A rider's attack click runs Pandorical's `/point` as them: `AttackBlockCallback` and `AttackEntityCallback` for a click on something in reach, and `mixin/PunchMixin` on `handlePunch`, the packet a client sends for a click at nothing.
