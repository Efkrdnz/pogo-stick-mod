# Goofy Pogo

Adds pogo sticks to Minecraft. Hold one and you're on it: you can't walk anymore, you bounce. You lean to steer,
charge up big jumps, kick off walls and land on mobs to send them flying.

![Bouncing around on the pogo stick](GIF_LINK_POGO)

The movement is inspired by Unnamed Pogo Game. Whichever way you're leaning is the way you launch, you keep your
speed between bounces, and it takes some practice before you stop crashing into things.

## Controls

Hold a pogo stick in either hand and you start bouncing. Every landing bounces you again on its own.

| Key | What it does |
|-----|--------------|
| W A S D | Lean forward, left, back and right. The stick keeps tipping the way it leans, so you have to correct it. |
| Hold Space | Compress the spring. Let go to jump, or it lets go on its own after 3 seconds at full power. |
| Space on landing, released right away | A perfect bounce: you keep your landing speed and get a bit extra. |
| Ctrl | Small, careful hops. |
| Right click | Honk the horn. Mobs nearby jump. |
| Left click | Show or hide the lean indicator. It never breaks blocks while you hold a pogo stick. |

To wall jump, lean away from a wall as you hit it and you'll kick off it, up and away. Switch your lean before
you hit the opposite wall and you can climb a narrow shaft by bouncing back and forth.

## Pogo sticks

There are four, made from copper, iron, gold or diamond. Better materials jump higher. Gold jumps as high as iron
but charges faster, the same way gold tools mine faster.

| Stick | Jump power | Time to full charge |
|-------|-----------:|--------------------:|
| Copper | 80% | 3.0 s |
| Iron | 100% | 3.0 s |
| Golden | 100% | 1.7 s |
| Diamond | 130% | 2.4 s |

![Pogo stick recipe](RECIPE_IMAGE_POGO)

## Bouncy ball

A big rubber ball you sit on and hug. It bounces higher than any of the sticks and loses less height each time,
but charging doesn't add much. Right click squeaks instead of honking.

![Bouncing around on the bouncy ball](GIF_LINK_BALL)

![Bouncy ball recipe](RECIPE_IMAGE_BALL)

It's red to start with, and you can change it:

- Dye it any colour in a crafting grid, the same way as leather armour.
- Craft it with a glow ink sac to make it glow in the dark. Craft it with paper to turn the glow off.
- Rename it `jeb_` in an anvil and it cycles through the rainbow.

## Other stuff

- Land on a mob or player and they get launched into the air.
- Slime blocks bounce you higher, beds bounce you a lot higher, honey slows you down.
- Combo counter and pop-up text when you do something good (or stupid).
- Cartoon sound effects: boings, a clown horn, squeaks, and a creaking spring while you charge.
- In first person the camera tilts with the stick.
- While you're on a pogo stick, the XP bar is replaced by a bar showing your charge and how high you got.
- You take no fall damage while you're on a pogo stick.
- You can't fall over. Lean as far as you want and you'll just launch that way.

## Versions

| Minecraft | Fabric | Forge | NeoForge |
|-----------|:------:|:-----:|:--------:|
| 1.21.11 | Yes | | Yes |
| 1.21.1 | Yes | | Yes |
| 1.20.1 | Yes | Yes | |

The Fabric version needs Fabric API. Install the mod on both the server and the client.

All the physics values (bounce strength, how fast you lean, wall jump strength and so on) can be changed in
`config/goofypogo.json`.
