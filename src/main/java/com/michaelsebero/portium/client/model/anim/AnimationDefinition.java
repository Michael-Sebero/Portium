package com.michaelsebero.portium.client.model.anim;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 1.19's AnimationDefinition: a length, whether it loops, and the channels of each named part. */
public final class AnimationDefinition {

    public final float lengthInSeconds;
    public final boolean looping;
    public final Map<String, List<AnimationChannel>> boneAnimations;

    public AnimationDefinition(float lengthInSeconds, boolean looping, Map<String, List<AnimationChannel>> boneAnimations) {
        this.lengthInSeconds = lengthInSeconds;
        this.looping = looping;
        this.boneAnimations = boneAnimations;
    }

    public static final class Builder {

        private final float length;
        private final Map<String, List<AnimationChannel>> animationByBone = new HashMap<>();
        private boolean looping;

        public static Builder withLength(float length) {
            return new Builder(length);
        }

        private Builder(float length) {
            this.length = length;
        }

        public Builder looping() {
            this.looping = true;
            return this;
        }

        public Builder addAnimation(String bone, AnimationChannel channel) {
            this.animationByBone.computeIfAbsent(bone, name -> new ArrayList<>()).add(channel);
            return this;
        }

        public AnimationDefinition build() {
            return new AnimationDefinition(this.length, this.looping, this.animationByBone);
        }
    }
}
