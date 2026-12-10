"""Writes the crafting recipe of every pogo stick tier for each Minecraft version, and the 1.21.11 item
definitions. Tiers must match PogoTier.java.

    python3 tools/gen_recipes.py

Recipe (M = material):   M M M     handlebar
                         T S T     string and a slime ball spring
                           M       foot
"""
import json
import os

SRC = os.path.join(os.path.dirname(__file__), "..", "src")
TIERS = {
    "copper_pogo_stick": "minecraft:copper_ingot",
    "pogo_stick": "minecraft:iron_ingot",
    "golden_pogo_stick": "minecraft:gold_ingot",
    "diamond_pogo_stick": "minecraft:diamond",
}
PATTERN = ["MMM", "TST", " M "]


def write(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w") as f:
        json.dump(data, f, indent=2)
        f.write("\n")


def main():
    for item, material in TIERS.items():
        base = {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": PATTERN}
        old_keys = {"M": {"item": material}, "T": {"item": "minecraft:string"}, "S": {"item": "minecraft:slime_ball"}}
        write(os.path.join(SRC, "mc/1.20.1/resources/data/goofypogo/recipes", item + ".json"),
              {**base, "key": old_keys, "result": {"item": "goofypogo:" + item}})
        write(os.path.join(SRC, "mc/1.21.x/resources/data/goofypogo/recipe", item + ".json"),
              {**base, "key": old_keys, "result": {"id": "goofypogo:" + item, "count": 1}})
        write(os.path.join(SRC, "mc/1.21.11/resources/data/goofypogo/recipe", item + ".json"),
              {**base, "key": {"M": material, "T": "minecraft:string", "S": "minecraft:slime_ball"},
               "result": {"id": "goofypogo:" + item, "count": 1}})
        write(os.path.join(SRC, "mc/1.21.11/resources/assets/goofypogo/items", item + ".json"),
              {"model": {"type": "minecraft:model", "model": "goofypogo:item/" + item}})
    # Bouncy ball + glow ink sac makes it glow; + paper undoes it (a custom recipe that keeps dye and name).
    glow = {"type": "goofypogo:ball_glow", "category": "misc"}
    write(os.path.join(SRC, "mc/1.20.1/resources/data/goofypogo/recipes/ball_glow.json"), glow)
    write(os.path.join(SRC, "mc/1.21.x/resources/data/goofypogo/recipe/ball_glow.json"), glow)
    write(os.path.join(SRC, "mc/1.21.11/resources/data/goofypogo/recipe/ball_glow.json"), glow)

    # The bouncy ball: a slime block wrapped in leather.
    pattern = [" L ", "LBL", " L "]
    old_keys = {"L": {"item": "minecraft:leather"}, "B": {"item": "minecraft:slime_block"}}
    base = {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": pattern}
    write(os.path.join(SRC, "mc/1.20.1/resources/data/goofypogo/recipes/bouncy_ball.json"),
          {**base, "key": old_keys, "result": {"item": "goofypogo:bouncy_ball"}})
    write(os.path.join(SRC, "mc/1.21.x/resources/data/goofypogo/recipe/bouncy_ball.json"),
          {**base, "key": old_keys, "result": {"id": "goofypogo:bouncy_ball", "count": 1}})
    write(os.path.join(SRC, "mc/1.21.11/resources/data/goofypogo/recipe/bouncy_ball.json"),
          {**base, "key": {"L": "minecraft:leather", "B": "minecraft:slime_block"},
           "result": {"id": "goofypogo:bouncy_ball", "count": 1}})
    write(os.path.join(SRC, "mc/1.21.11/resources/assets/goofypogo/items/bouncy_ball.json"),
          {"model": {"type": "minecraft:model", "model": "goofypogo:item/bouncy_ball"}})
    print("wrote recipes for", len(TIERS), "sticks and the bouncy ball")


if __name__ == "__main__":
    main()
