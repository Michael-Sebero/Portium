package com.michaelsebero.portium.client.model.anim;

import java.util.List;
import java.util.Map;

/** 1.19's KeyframeAnimations: poses a model's parts by a definition at a time (milliseconds). */
public final class KeyframeAnimations {

    public static void animate(KeyframeModel model, AnimationDefinition definition, long millis, float scale, Vec3f cache) {
        float seconds = elapsedSeconds(definition, millis);
        for (Map.Entry<String, List<AnimationChannel>> entry : definition.boneAnimations.entrySet()) {
            AnimatedPart part = model.part(entry.getKey());
            if (part == null) continue;
            for (AnimationChannel channel : entry.getValue()) {
                Keyframe[] keyframes = channel.keyframes;
                int from = Math.max(0, binarySearch(0, keyframes.length, keyframes, seconds) - 1);
                int to = Math.min(keyframes.length - 1, from + 1);
                Keyframe start = keyframes[from];
                Keyframe end = keyframes[to];
                float since = seconds - start.timestamp;
                float progress = to != from ? Math.max(0.0F, Math.min(1.0F, since / (end.timestamp - start.timestamp))) : 0.0F;
                end.interpolation.apply(cache, progress, keyframes, from, to, scale);
                channel.target.apply(part, cache);
            }
        }
    }

    /** The first keyframe at or after the time (1.19's Mth.binarySearch over {@code seconds <= timestamp}). */
    private static int binarySearch(int from, int to, Keyframe[] keyframes, float seconds) {
        int span = to - from;
        while (span > 0) {
            int half = span / 2;
            int middle = from + half;
            if (seconds <= keyframes[middle].timestamp) {
                span = half;
            } else {
                from = middle + 1;
                span -= half + 1;
            }
        }
        return from;
    }

    private static float elapsedSeconds(AnimationDefinition definition, long millis) {
        float seconds = (float) millis / 1000.0F;
        return definition.looping ? seconds % definition.lengthInSeconds : seconds;
    }

    public static Vec3f posVec(float x, float y, float z) {
        return new Vec3f(x, -y, z);
    }

    public static Vec3f degreeVec(float x, float y, float z) {
        return new Vec3f(x * ((float) Math.PI / 180.0F), y * ((float) Math.PI / 180.0F), z * ((float) Math.PI / 180.0F));
    }

    public static Vec3f scaleVec(double x, double y, double z) {
        return new Vec3f((float) (x - 1.0D), (float) (y - 1.0D), (float) (z - 1.0D));
    }

    private KeyframeAnimations() {}
}
