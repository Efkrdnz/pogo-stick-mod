# Goofy Pogo

A Minecraft mod that straps a cursed spring to your feet. Pick up the **Pogo Stick** and you are on it.
You don't walk any more. You lean, you boing, you wall-jump up chimneys. Then you do it again.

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
| **W A S D** | Bend forward, left, back, right (relative to where you look). The stick is an inverted pendulum: it keeps tipping the way it leans, so you have to catch it. Leaning also steers you a little in mid-air. |
| **Space** (hold) | Squash the spring. You stay planted while it charges. **Release** to launch, or keep holding and it lets go by itself after **3 seconds** at full power. The longer the charge, the bigger the jump. |
| **Space** (land holding it, release instantly) | **PERFECT!** You keep your landing energy and get x1.3 on top. |
| **Ctrl** (sprint key) | Careful "slow jump": small hops for precise footing, and most of your momentum is absorbed. |
| Right click | Honk the horn (the ball squeaks). Nearby mobs jump in fright. |
| Left click | Show or hide the lean bubble and combo. With a pogo in hand, left click never mines or attacks. |

Every bounce throws you along the stick's axis, so your lean *is* your launch direction. You keep most of
your horizontal momentum through each bounce, and a high fall springs you back up high (82% restitution).
While you're charging, the stick still wobbles, so keep it balanced.

### The goofy parts

- **No falling over.** Lean as far as you like: the stick stops at about 57° and you just launch that way.
- **Camera tilt.** In first person the view rolls with the stick, so you *feel* yourself tipping over.
- **Wall jumps.** Hitting a wall does nothing by itself. Bend *away* from it as you hit it (or just after) and the
  stick's foot kicks off the wall: you fly up and away. Swing your lean the other way before the next wall and you
  can zigzag up between two walls.
- **Stomping.** Land on a mob or player and they get launched into the sky with a squeak and a "wheee".
  You bounce off them.
- **Surfaces.** Slime blocks give extra boing. Beds give a lot (MOM SAID NO JUMPING ON THE BED). Honey is sticky.
- **Combo counter** with rainbow text, peak height, and shouty popups (`SKILL ISSUE`, `GOOMBA'D`, `TO THE MOON`…).
- **Synthesized cartoon sounds:** boings, a clown horn honk, bonk + birdies, slide whistle, rubber squeak.
- No fall damage while you are on the pogo. The spring takes it.
- **A real 3D pogo stick** (handlebar with red grips, clown horn, yellow spring, foot pegs) that you ride:
  both hands on the handlebar, feet on the pegs, the stick's rubber foot on the ground. Charging squashes you down
  onto it. In first person you see the handlebar and horn in front of you.

### HUD

- **Pogo bar** in place of the experience bar while you ride: it fills pink as you charge and flashes when full.
  Between charges it shows, dimmer, how hard your last bounce was. The pink number above it is your peak height.
  Your experience bar comes back when you put the pogo away.
- **Lean bubble** (right of the hotbar). The dot is the top of your stick. It goes green, yellow, then flashing red
  as you lean closer to the limit. Left click toggles it (and the combo); the choice is saved in the config.
- **Combo** above the bubble.

### Sticks and recipe

Like tools, the stick comes in four materials. Better material, bigger jumps. Gold jumps like iron but its
spring charges much faster, the way gold tools mine faster. The tooltip shows each stick's numbers.

| Stick | Jump power | Full charge |
|-------|-----------:|------------:|
| Copper | 80% | 3.0 s |
| Iron | 100% | 3.0 s |
| Golden | 100% | 1.7 s |
| Diamond | 130% | 2.4 s |
| **Bouncy Ball** | 135%, and keeps more of each landing | 3.0 s, but a full charge adds only a third as much |

Jump power scales the normal bounce, the charged jump and wall jumps.

The **Bouncy Ball** is the odd one out: a big glossy red ball you straddle and hug, leaning over it with your
arms around it and your legs wrapped round its sides. It bounces higher than any stick and loses less height per bounce, but charging barely
helps, so it's for bouncing around, not for big charged jumps. Right click squeaks instead of honking.
The ball is drawn in code as a smooth shaded sphere (`client/BallMesh` plus each version's `BallLayer`), not as a
blocky item model; in the inventory it's a round sprite.
The ball is red until you dye it: put it in a crafting grid with any dyes, like leather armour. The
sphere you ride and the inventory icon both take the colour.
Craft the ball with a **glow ink sac** to make it glow: the sphere is drawn at full brightness, so it stands out in the
dark, and the icon gets the enchantment shimmer. Craft a glowing ball with **paper** to turn the glow off again. Both
keep the ball's dye and name. Rename the ball **jeb_** in an anvil and it cycles through the rainbow.

```
M M M      M = the material (copper ingot, iron ingot, gold ingot or diamond)
T S T      T = string, S = slime ball
  M
```

```
  L        L = leather, B = slime block   (the bouncy ball)
L B L
  L
```

The iron stick keeps the original `goofypogo:pogo_stick` id, so sticks in existing worlds become iron ones.
The others are `copper_pogo_stick`, `golden_pogo_stick`, `diamond_pogo_stick` and `bouncy_ball`. Tier numbers live in
`PogoTier.java`; `tools/gen_model.py` and `tools/gen_recipes.py` generate the models, textures and recipes.

## Config

`config/goofypogo.json` is created on first launch. Every number in the physics is in there: bounce
power, restitution, lean speed, topple, max tilt, wall jump power, camera tilt, stomp launch and more.
Turn `cameraTilt` off if you get seasick. Delete the file to restore the defaults.

## Building

Requires JDK 21.

```bash
./gradlew build                    # every target
./gradlew build -Ptargets=1.21.1-fabric,1.20.1-forge   # just some
./gradlew collectJars              # build every target and copy the jars into build/dist
```

Jars land in `targets/<version>-<loader>/build/libs/`, named `goofypogo<mc version><loader>.jar`
(F = Fabric, Fg = Forge, NF = NeoForge), e.g. `goofypogo1.21.1F.jar`.

### Running a dev client

```bash
./gradlew :1.21.1-fabric:runClient -Ptargets=1.21.1-fabric
```

That starts as an offline `Player###`. Add `-Pdevauth` to log in as your own Minecraft account, with your name and
skin, using [DevAuth](https://github.com/DJtheRedstoner/DevAuth):

```bash
./gradlew :1.21.1-fabric:runClient -Ptargets=1.21.1-fabric -Pdevauth
```

The first time, the log prints `OAuth URL, open this in a browser` with a link: open it, sign in with Microsoft,
and the game carries on. The login is saved in DevAuth's config folder (on Linux,
`~/.config/devauth/`), so later launches skip it. `-Pdevauth=<name>` keeps a second account under another name. DevAuth is only
added to dev runs, never to the built jars.

### Project layout

All targets compile from the same source tree. Each target picks the folders it needs:

```
src/shared/           game logic, mixins, assets (every target)
src/mc/<version>/     the few things that differ per Minecraft version (Compat, item, HUD hook,
                      player-model mixin, recipes, goofypogo.version.mixins.json)
src/loader/<loader>/  entrypoints and mod metadata per loader
targets/<mc>-<loader>/gradle.properties   versions + which src folders to use
tools/                scripts that synthesize the sounds, draw the textures and build the 3D stick model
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
stick in your hand and presses keys on a script: idle bounces, a lean in each direction (checked against the view), a short charge, a full 3-second
auto-release, a quick-release PERFECT, Ctrl hops, a pig stomp, a left click (toggles the overlay, breaks nothing), a long lean to the limit, a bump into a wall (no jump without bending) and a zigzag wall-jump climb up a 3-wide chimney, a charge with the golden stick (full in 1.7 s), diamond bounces, and bouncy-ball bounces and a charge. Every tick goes to
`targets/<target>/run/pogotest.csv` and screenshots go to `run/screenshots`. The harness in `src/devtest/<version>`
is only compiled with `-Pdevtest` and is never in a release jar.

```bash
tools/posetest.sh 1.21.1-fabric
```

A shorter run that freezes the rider and screenshots the pose from the front, back and side, in first person and
in the inventory, once on the stick and once on the ball. Use it after changing the model in `tools/gen_model.py` (run `python3 tools/gen_model.py`) or the
arm pose in `PogoClient.poseRider`. The held-item transform in the model is solved against `armPitch`, so change
them together.
