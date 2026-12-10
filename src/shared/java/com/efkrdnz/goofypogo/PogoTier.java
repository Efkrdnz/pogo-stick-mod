package com.efkrdnz.goofypogo;

/**
 * Everything you can ride. The pogo sticks work like tools: better material, bigger jumps; gold jumps
 * like iron but its spring charges much faster, the way gold tools mine faster. The bouncy ball is the
 * odd one out: you stand on it, it bounces higher and keeps more of each landing, but holding Space
 * barely charges it.
 *
 * <p>{@code power} scales the base bounce, the charged bounce and wall jumps. {@code bounciness} scales
 * how much of a landing's speed comes back (capped below 1, so nothing bounces higher forever).
 * {@code chargeSpeed} divides the time a full charge takes (3 s for iron). {@code chargeBoost} scales
 * how much a full charge adds on top of the base bounce.
 */
public enum PogoTier {
    COPPER("copper_pogo_stick", 0.8, 1.0, 1.0, 1.0, false),
    IRON("pogo_stick", 1.0, 1.0, 1.0, 1.0, false),
    GOLD("golden_pogo_stick", 1.0, 1.0, 1.75, 1.0, false),
    DIAMOND("diamond_pogo_stick", 1.3, 1.0, 1.25, 1.0, false),
    BOUNCY_BALL("bouncy_ball", 1.35, 1.17, 1.0, 0.35, true);

    /** Registry name. Iron keeps the original "pogo_stick" so sticks in existing worlds stay iron. */
    public final String itemName;
    public final double power;
    public final double bounciness;
    public final double chargeSpeed;
    public final double chargeBoost;
    /** Ridden standing on top (the ball) instead of held like a stick. */
    public final boolean ball;

    PogoTier(String itemName, double power, double bounciness, double chargeSpeed, double chargeBoost, boolean ball) {
        this.itemName = itemName;
        this.power = power;
        this.bounciness = bounciness;
        this.chargeSpeed = chargeSpeed;
        this.chargeBoost = chargeBoost;
        this.ball = ball;
    }

    /** Ticks for a full charge with this ride. */
    public int chargeTicks(int baseTicks) {
        return Math.max(1, (int) Math.round(baseTicks / chargeSpeed));
    }

    /** Share of a landing's speed that comes back, for a config restitution. Never 1 or more. */
    public double restitution(double base) {
        return Math.min(0.97, base * bounciness);
    }
}
