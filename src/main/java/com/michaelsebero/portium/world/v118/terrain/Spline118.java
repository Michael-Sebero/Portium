package com.michaelsebero.portium.world.v118.terrain;

import com.michaelsebero.portium.world.v118.noise.Mth118;

import java.util.ArrayList;
import java.util.List;

/**
 * 1.18's CubicSpline over a terrain point: {@code float[] {continents, erosion, ridges (peaks and valleys), weirdness}}.
 * A spline is a constant or a set of points along one coordinate, each with a nested spline and a derivative.
 */
public abstract class Spline118 {

    public static final int CONTINENTS = 0;
    public static final int EROSION = 1;
    public static final int RIDGES = 2;
    public static final int WEIRDNESS = 3;

    public abstract float apply(float[] point);

    public abstract float min();

    public abstract float max();

    public static Spline118 constant(float value) {
        return new Constant(value);
    }

    public static Builder builder(int coordinate) {
        return new Builder(coordinate);
    }

    static final class Constant extends Spline118 {
        private final float value;

        Constant(float value) {
            this.value = value;
        }

        @Override
        public float apply(float[] point) {
            return this.value;
        }

        @Override
        public float min() {
            return this.value;
        }

        @Override
        public float max() {
            return this.value;
        }
    }

    static final class Multipoint extends Spline118 {
        private final int coordinate;
        private final float[] locations;
        private final Spline118[] values;
        private final float[] derivatives;

        Multipoint(int coordinate, float[] locations, Spline118[] values, float[] derivatives) {
            this.coordinate = coordinate;
            this.locations = locations;
            this.values = values;
            this.derivatives = derivatives;
        }

        @Override
        public float apply(float[] point) {
            float f = point[this.coordinate];
            // Mth.binarySearch: the first location above f, less one.
            int from = 0;
            int span = this.locations.length;
            while (span > 0) {
                int half = span / 2;
                int mid = from + half;
                if (f < this.locations[mid]) {
                    span = half;
                } else {
                    from = mid + 1;
                    span -= half + 1;
                }
            }
            int i = from - 1;
            int last = this.locations.length - 1;
            if (i < 0) return this.values[0].apply(point) + this.derivatives[0] * (f - this.locations[0]);
            if (i == last) return this.values[last].apply(point) + this.derivatives[last] * (f - this.locations[last]);
            float x0 = this.locations[i];
            float x1 = this.locations[i + 1];
            float t = (f - x0) / (x1 - x0);
            float d0 = this.derivatives[i];
            float d1 = this.derivatives[i + 1];
            float y0 = this.values[i].apply(point);
            float y1 = this.values[i + 1].apply(point);
            float a = d0 * (x1 - x0) - (y1 - y0);
            float b = -d1 * (x1 - x0) + (y1 - y0);
            return Mth118.lerp(t, y0, y1) + t * (1.0F - t) * Mth118.lerp(t, a, b);
        }

        @Override
        public float min() {
            float min = Float.POSITIVE_INFINITY;
            for (Spline118 value : this.values) min = Math.min(min, value.min());
            return min;
        }

        @Override
        public float max() {
            float max = Float.NEGATIVE_INFINITY;
            for (Spline118 value : this.values) max = Math.max(max, value.max());
            return max;
        }
    }

    public static final class Builder {
        private final int coordinate;
        private final List<Float> locations = new ArrayList<>();
        private final List<Spline118> values = new ArrayList<>();
        private final List<Float> derivatives = new ArrayList<>();

        Builder(int coordinate) {
            this.coordinate = coordinate;
        }

        public Builder addPoint(float location, float value, float derivative) {
            return this.addPoint(location, new Constant(value), derivative);
        }

        public Builder addPoint(float location, Spline118 value, float derivative) {
            if (!this.locations.isEmpty() && location <= this.locations.get(this.locations.size() - 1)) {
                throw new IllegalArgumentException("Please register points in ascending order");
            }
            this.locations.add(location);
            this.values.add(value);
            this.derivatives.add(derivative);
            return this;
        }

        public Spline118 build() {
            if (this.locations.isEmpty()) throw new IllegalStateException("No elements added");
            float[] l = new float[this.locations.size()];
            float[] d = new float[l.length];
            for (int i = 0; i < l.length; i++) {
                l[i] = this.locations.get(i);
                d[i] = this.derivatives.get(i);
            }
            return new Multipoint(this.coordinate, l, this.values.toArray(new Spline118[0]), d);
        }
    }
}
