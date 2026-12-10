# Goofy Pogo

A Minecraft mod that straps a cursed spring to your feet. Pick up the **Pogo Stick** and you are on it.
You don't walk any more. You lean, you boing, you bail. Then you do it again.

The movement is *inspired by* the Steam game **Unnamed Pogo Game**, a physics rage game where angle,
momentum and timing decide where you go, and where Ctrl is the famous "slow jump". No assets, names or levels
are copied. Only the idea that a pogo stick should be hard to control and very funny to fall off.

## Versions

| Minecraft | Fabric | Forge | NeoForge |
|-----------|:------:|:-----:|:--------:|
| 1.21.11   |   ✅   |       |    ✅    |
| 1.21.1    |   ✅   |       |    ✅    |
| 1.20.1    |   ✅   |  ✅   |          |

Every one of these is built and then played by an automated playtest in a real game client (see below).

The Fabric builds need Fabric API. The mod has to be installed on both the server and the client,
because the item must exist on both sides.

## How to pogo

| Input | What it does |
|-------|--------------|
| Hold the Pogo Stick (either hand) | You are now on the pogo. Landing bounces you automatically. |
| **W / S** | Tip the stick forward / back. It behaves like an inverted pendulum and keeps tipping the way it leans, so you have to catch it. |
| **A / D** | Turn left / right. The stick turns with you, and turning in mid-air bends your flight path. |
| **Space** (hold) | Squash the spring. You stay planted while it charges. **Release** to launch, or keep holding and it lets go by itself after **3 seconds** at full power. The longer the charge, the bigger the jump. |
| **Space** (land holding it, release instantly) | **PERFECT!** You keep your landing energy and get x1.3 on top. |
| **Ctrl** (sprint key) | Careful "slow jump": small hops for precise footing, and most of your momentum is absorbed. |
| Right click | Honk the horn. Nearby mobs jump in fright. |

Every bounce throws you along the stick's axis, so your lean *is* your launch direction. You keep most of
your horizontal momentum through each bounce, and a high fall springs you back up high (82% restitution).
While you're charging, the stick still wobbles: keep it balanced, or you'll tip over before you even jump.

### The goofy parts

- **Bailing.** Land tilted past ~57° and you faceplant. You get yeeted, the camera does a full barrel roll,
  cartoon birdies tweet, and your controls are **mirrored for 2.5 seconds** while you are dizzy (`@_@`).
- **Camera tilt.** In first person the view rolls with the stick, so you *feel* yourself tipping over.
- **Wall ricochet.** Hit a wall in mid-air and you bounce off it like a pinball, with a *pyoww*.
- **Stomping.** Land on a mob or player and they get launched into the sky with a squeak and a "wheee".
  You bounce off them.
- **Surfaces.** Slime blocks give extra boing. Beds give a lot (MOM SAID NO JUMPING ON THE BED). Honey is sticky.
- **Combo counter** with rainbow text, peak height, and shouty popups (`SKILL ISSUE`, `GOOMBA'D`, `TO THE MOON`…).
- **Synthesized cartoon sounds:** boings, a clown horn honk, bonk + birdies, slide whistle, rubber squeak.
- No fall damage while you are on the pogo. The spring takes it.

### HUD

- **Lean bubble** (right of the hotbar). The dot is the top of your stick. Green is fine, yellow is risky,
  and a flashing red dot means you're about to eat dirt.
- **Charge bar** (left of the hotbar) flashes when it is full.
- **Combo** and **peak height** for the current hop.

### Recipe

```
I I I      I = iron ingot
  S        S = slime ball
  I
```

## Config

`config/goofypogo.json` is created on first launch. Every number in the physics is in there: bounce
power, restitution, lean speed, topple, crash angle, dizziness, camera tilt, stomp launch and more.
Turn `cameraTilt` off if you get seasick. Delete the file to restore the defaults.

## Building

Requires JDK 21.

```bash
./gradlew build                    # every target
./gradlew build -Ptargets=1.21.1-fabric,1.20.1-forge   # just some
./gradlew collectJars              # copy all jars into build/dist
```

Jars land in `targets/<version>-<loader>/build/libs/`.

### Project layout

All targets compile from the same source tree. Each target picks the folders it needs:

```
src/shared/           game logic, mixins, assets (every target)
src/mc/<version>/     the few things that differ per Minecraft version (Compat, item, HUD hook,
                      player-model mixin, recipes, goofypogo.version.mixins.json)
src/loader/<loader>/  entrypoints and mod metadata per loader
targets/<mc>-<loader>/gradle.properties   versions + which src folders to use
tools/                scripts that synthesize the sounds and draw the textures
```

To add a version, create `src/mc/<version>/` with a `Compat` class, then add a `targets/<version>-<loader>/` folder.

Physics run on the client for the local player only, because Minecraft lets the client own its player's movement.
The server just watches positions: it plays boings for other players, launches stomped mobs and cancels fall
damage. So there is no custom networking, which keeps the mod easy to port.

### Automated playtest

```bash
tools/playtest.sh 1.21.1-neoforge
```

This launches the real game client in a virtual display (needs `xvfb-run`). It creates a flat world, puts the
stick in your hand and presses keys on a script: idle bounces, a lean, a turn, a short charge, a full 3-second
auto-release, a quick-release PERFECT, Ctrl hops, a pig stomp, an over-lean bail and wall ricochets in a stone pen. Every tick goes to
`targets/<target>/run/pogotest.csv` and screenshots go to `run/screenshots`. The harness in `src/devtest/<version>`
is only compiled with `-Pdevtest` and is never in a release jar.
