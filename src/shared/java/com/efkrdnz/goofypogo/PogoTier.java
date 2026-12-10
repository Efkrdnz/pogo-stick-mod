package com.efkrdnz.goofypogo;

/**
 * Pogo stick materials. Like tools: better material, bigger jumps; gold jumps like iron but its spring
 * charges much faster, the way gold tools mine faster.
 *
 * <p>{@code power} scales the base bounce, the full-charge bounce and wall jumps. Bounces that come from
 * landing hard are not scaled, so no stick can feed on its own bounces forever.
 * {@code chargeSpeed} divides the time a full charge takes (3 s for iron).
 */
public enum PogoTier {
    COPPER("copper_pogo_stick", "minecraft:copper_ingot", 0.8, 1.0),
    IRON("pogo_stick", "minecraft:iron_ingot", 1.0, 1.0),
    GOLD("golden_pogo_stick", "minecraft:gold_ingot", 1.0, 1.75),
    DIAMOND("diamond_pogo_stick", "minecraft:diamond", 1.3, 1.25);

    /** Registry name. Iron keeps the original "pogo_stick" so sticks in existing worlds stay iron. */
    public final String itemName;
    public final String material;
    public final double power;
    public final double chargeSpeed;

    PogoTier(String itemName, String material, double power, double chargeSpeed) {
        this.itemName = itemName;
        this.material = material;
        this.power = power;
        this.chargeSpeed = chargeSpeed;
    }

    /** Ticks for a full charge with this stick. */
    public int chargeTicks(int baseTicks) {
        return Math.max(1, (int) Math.round(baseTicks / chargeSpeed));
    }
}
