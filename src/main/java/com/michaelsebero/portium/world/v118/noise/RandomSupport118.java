package com.michaelsebero.portium.world.v118.noise;

/** 1.18's RandomSupport: seed mixing for Xoroshiro. */
public final class RandomSupport118 {

    public static final long GOLDEN_RATIO_64 = -7046029254386353131L;
    public static final long SILVER_RATIO_64 = 7640891576956012809L;

    public static long mixStafford13(long seed) {
        seed = (seed ^ seed >>> 30) * -4658895280553007687L;
        seed = (seed ^ seed >>> 27) * -7723592293110705685L;
        return seed ^ seed >>> 31;
    }

    /** The low and high halves of a 128-bit seed from a 64-bit one. */
    public static long[] upgradeSeedTo128bit(long seed) {
        long lo = seed ^ SILVER_RATIO_64;
        long hi = lo + GOLDEN_RATIO_64;
        return new long[] {mixStafford13(lo), mixStafford13(hi)};
    }

    private RandomSupport118() {}
}
