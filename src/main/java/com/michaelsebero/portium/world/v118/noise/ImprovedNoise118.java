package com.michaelsebero.portium.world.v118.noise;

/** 1.18's ImprovedNoise: one octave of Perlin noise. */
public final class ImprovedNoise118 {

    private static final int[][] GRADIENT = {{1, 1, 0}, {-1, 1, 0}, {1, -1, 0}, {-1, -1, 0}, {1, 0, 1}, {-1, 0, 1}, {1, 0, -1}, {-1, 0, -1},
            {0, 1, 1}, {0, -1, 1}, {0, 1, -1}, {0, -1, -1}, {1, 1, 0}, {0, -1, 1}, {-1, 1, 0}, {0, -1, -1}};

    private final byte[] p = new byte[256];
    public final double xo;
    public final double yo;
    public final double zo;

    public ImprovedNoise118(RandomSource118 random) {
        this.xo = random.nextDouble() * 256.0D;
        this.yo = random.nextDouble() * 256.0D;
        this.zo = random.nextDouble() * 256.0D;
        for (int i = 0; i < 256; ++i) this.p[i] = (byte) i;
        for (int k = 0; k < 256; ++k) {
            int j = random.nextInt(256 - k);
            byte b = this.p[k];
            this.p[k] = this.p[k + j];
            this.p[k + j] = b;
        }
    }

    public double noise(double x, double y, double z) {
        return this.noise(x, y, z, 0.0D, 0.0D);
    }

    public double noise(double x, double y, double z, double yScale, double yMax) {
        double dx = x + this.xo;
        double dy = y + this.yo;
        double dz = z + this.zo;
        int ix = Mth118.floor(dx);
        int iy = Mth118.floor(dy);
        int iz = Mth118.floor(dz);
        double fx = dx - ix;
        double fy = dy - iy;
        double fz = dz - iz;
        double shift;
        if (yScale != 0.0D) {
            double t = yMax >= 0.0D && yMax < fy ? yMax : fy;
            shift = (double) Mth118.floor(t / yScale + (double) 1.0E-7F) * yScale;
        } else {
            shift = 0.0D;
        }
        return this.sampleAndLerp(ix, iy, iz, fx, fy - shift, fz, fy);
    }

    private static double gradDot(int hash, double x, double y, double z) {
        int[] g = GRADIENT[hash & 15];
        return (double) g[0] * x + (double) g[1] * y + (double) g[2] * z;
    }

    private int p(int i) {
        return this.p[i & 255] & 255;
    }

    private double sampleAndLerp(int x, int y, int z, double fx, double fy, double fz, double fyOriginal) {
        int i = this.p(x);
        int j = this.p(x + 1);
        int k = this.p(i + y);
        int l = this.p(i + y + 1);
        int i1 = this.p(j + y);
        int j1 = this.p(j + y + 1);
        double d0 = gradDot(this.p(k + z), fx, fy, fz);
        double d1 = gradDot(this.p(i1 + z), fx - 1.0D, fy, fz);
        double d2 = gradDot(this.p(l + z), fx, fy - 1.0D, fz);
        double d3 = gradDot(this.p(j1 + z), fx - 1.0D, fy - 1.0D, fz);
        double d4 = gradDot(this.p(k + z + 1), fx, fy, fz - 1.0D);
        double d5 = gradDot(this.p(i1 + z + 1), fx - 1.0D, fy, fz - 1.0D);
        double d6 = gradDot(this.p(l + z + 1), fx, fy - 1.0D, fz - 1.0D);
        double d7 = gradDot(this.p(j1 + z + 1), fx - 1.0D, fy - 1.0D, fz - 1.0D);
        return Mth118.lerp3(Mth118.smoothstep(fx), Mth118.smoothstep(fyOriginal), Mth118.smoothstep(fz), d0, d1, d2, d3, d4, d5, d6, d7);
    }
}
