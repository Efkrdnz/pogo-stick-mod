package com.efkrdnz.goofypogo.client;

/**
 * The bouncy ball as a real sphere: a latitude/longitude mesh of quads drawn by each version's BallLayer
 * in the rider's model space (1 unit = 1 block, y points down, -z is the rider's front).
 *
 * <p>The colour carries a glossy highlight; Minecraft adds the usual entity shading from the normals.
 */
public final class BallMesh {
    /** Where the ball sits under the crouched rider, in model space, and its radius. */
    public static final float CX = 0f, CY = 17f / 16f, CZ = -4.5f / 16f, RADIUS = 10f / 16f;
    private static final int RINGS = 18, SEGMENTS = 32;

    // The direction the shine faces (up, front, a bit left; y is down here).
    private static final float HX = 0.35f, HY = -0.8f, HZ = -0.48f;

    /** Receives one vertex: position, ARGB colour, texture uv and normal. Quads come in groups of four. */
    public interface Sink {
        void vertex(float x, float y, float z, int argb, float u, float v, float nx, float ny, float nz);
    }

    private static final float[] VERTS; // x, y, z, nx, ny, nz per vertex, 4 vertices per quad
    private static final float[] GLOW, SPEC;

    static {
        int quads = RINGS * SEGMENTS;
        VERTS = new float[quads * 4 * 6];
        GLOW = new float[quads * 4];
        SPEC = new float[quads * 4];
        float hl = (float) Math.sqrt(HX * HX + HY * HY + HZ * HZ);
        int v = 0;
        for (int r = 0; r < RINGS; r++) {
            for (int s = 0; s < SEGMENTS; s++) {
                // Counter-clockwise seen from outside, so back-face culling keeps the outside.
                int[][] corners = {{r, s}, {r + 1, s}, {r + 1, s + 1}, {r, s + 1}};
                for (int[] c : corners) {
                    double theta = Math.PI * c[0] / RINGS;           // 0 at the top (y = -1), pi at the bottom
                    double phi = 2 * Math.PI * c[1] / SEGMENTS;
                    float nx = (float) (Math.sin(theta) * Math.cos(phi));
                    float ny = (float) -Math.cos(theta);
                    float nz = (float) (Math.sin(theta) * Math.sin(phi));
                    int i = v * 6;
                    VERTS[i] = CX + nx * RADIUS;
                    VERTS[i + 1] = CY + ny * RADIUS;
                    VERTS[i + 2] = CZ + nz * RADIUS;
                    VERTS[i + 3] = nx;
                    VERTS[i + 4] = ny;
                    VERTS[i + 5] = nz;
                    float facing = Math.max(0f, (nx * HX + ny * HY + nz * HZ) / hl);
                    SPEC[v] = (float) Math.pow(facing, 18);
                    GLOW[v] = (float) Math.pow(facing, 3) * 0.18f;
                    v++;
                }
            }
        }
    }

    private BallMesh() {}

    private static int clamp(float f) {
        return Math.max(0, Math.min(255, Math.round(f * 255)));
    }

    /** Sends every quad of the sphere to the sink, in the given RGB colour. */
    public static void emit(int rgb, Sink sink) {
        float r = (rgb >> 16 & 255) / 255f, g = (rgb >> 8 & 255) / 255f, b = (rgb & 255) / 255f;
        for (int v = 0; v < SPEC.length; v++) {
            int i = v * 6;
            float glow = GLOW[v], spec = SPEC[v];
            int argb = 0xFF000000 | clamp(r * (1 + glow) + spec) << 16 | clamp(g * (1 + glow) + spec) << 8 | clamp(b * (1 + glow) + spec);
            sink.vertex(VERTS[i], VERTS[i + 1], VERTS[i + 2], argb, 0.5f, 0.5f, VERTS[i + 3], VERTS[i + 4], VERTS[i + 5]);
        }
    }
}
