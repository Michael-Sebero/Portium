package com.michaelsebero.portium.client.model.anim;

/** 1.19's AnimationChannel: keyframes for one property (position, rotation or scale) of one part. */
public final class AnimationChannel {

    public final Target target;
    public final Keyframe[] keyframes;

    public AnimationChannel(Target target, Keyframe... keyframes) {
        this.target = target;
        this.keyframes = keyframes;
    }

    public interface Interpolation {
        Vec3f apply(Vec3f out, float progress, Keyframe[] keyframes, int from, int to, float scale);
    }

    public static final class Interpolations {

        public static final Interpolation LINEAR = (out, progress, keyframes, from, to, scale) -> {
            Vec3f a = keyframes[from].target;
            Vec3f b = keyframes[to].target;
            return out.set((a.x + (b.x - a.x) * progress) * scale, (a.y + (b.y - a.y) * progress) * scale, (a.z + (b.z - a.z) * progress) * scale);
        };

        public static final Interpolation CATMULLROM = (out, progress, keyframes, from, to, scale) -> {
            Vec3f p0 = keyframes[Math.max(0, from - 1)].target;
            Vec3f p1 = keyframes[from].target;
            Vec3f p2 = keyframes[to].target;
            Vec3f p3 = keyframes[Math.min(keyframes.length - 1, to + 1)].target;
            return out.set(catmullrom(progress, p0.x, p1.x, p2.x, p3.x) * scale, catmullrom(progress, p0.y, p1.y, p2.y, p3.y) * scale,
                    catmullrom(progress, p0.z, p1.z, p2.z, p3.z) * scale);
        };

        /** 1.19's Mth.catmullrom. */
        static float catmullrom(float t, float p0, float p1, float p2, float p3) {
            return 0.5F * (2.0F * p1 + (p2 - p0) * t + (2.0F * p0 - 5.0F * p1 + 4.0F * p2 - p3) * t * t + (3.0F * p1 - p0 - 3.0F * p2 + p3) * t * t * t);
        }

        private Interpolations() {}
    }

    public interface Target {
        void apply(AnimatedPart part, Vec3f value);
    }

    public static final class Targets {

        public static final Target POSITION = AnimatedPart::offsetPos;
        public static final Target ROTATION = AnimatedPart::offsetRotation;
        public static final Target SCALE = AnimatedPart::offsetScale;

        private Targets() {}
    }
}
