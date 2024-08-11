package com.michaelsebero.portium.world.v118.biome;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/** 1.18.2's Climate: quantized climate parameters, parameter points and the R-tree that finds a point's biome. */
public final class Climate118 {

    public static long quantizeCoord(float value) {
        return (long) (value * 10000.0F);
    }

    /** Receives the parameter list's entries. */
    public interface Sink {
        void accept(ParameterPoint point, String biome);
    }

    public static ParameterPoint parameters(Parameter temperature, Parameter humidity, Parameter continentalness, Parameter erosion, Parameter depth,
            Parameter weirdness, float offset) {
        return new ParameterPoint(new Parameter[] {temperature, humidity, continentalness, erosion, depth, weirdness}, quantizeCoord(offset));
    }

    public static final class Parameter {
        final long min;
        final long max;

        Parameter(long min, long max) {
            this.min = min;
            this.max = max;
        }

        public static Parameter point(float value) {
            return span(value, value);
        }

        public static Parameter span(float min, float max) {
            if (min > max) throw new IllegalArgumentException("min > max: " + min + " " + max);
            return new Parameter(quantizeCoord(min), quantizeCoord(max));
        }

        public static Parameter span(Parameter min, Parameter max) {
            if (min.min > max.max) throw new IllegalArgumentException("min > max: " + min + " " + max);
            return new Parameter(min.min, max.max);
        }

        public long min() {
            return this.min;
        }

        public long max() {
            return this.max;
        }

        long distance(long value) {
            long above = value - this.max;
            long below = this.min - value;
            return above > 0L ? above : Math.max(below, 0L);
        }

        Parameter span(Parameter other) {
            return other == null ? this : new Parameter(Math.min(this.min, other.min), Math.max(this.max, other.max));
        }
    }

    public static final class ParameterPoint {
        final Parameter[] space;

        ParameterPoint(Parameter[] parameters, long offset) {
            this.space = Arrays.copyOf(parameters, 7);
            this.space[6] = new Parameter(offset, offset);
        }
    }

    /** A biome list searchable by climate (1.18's ParameterList with its RTree). */
    public static final class ParameterList<T> {
        private final Node<T> root;
        private final ThreadLocal<Leaf<T>> lastResult = new ThreadLocal<>();

        public ParameterList(List<ParameterPoint> points, List<T> values) {
            List<Node<T>> leaves = new ArrayList<>();
            for (int i = 0; i < points.size(); i++) leaves.add(new Leaf<>(points.get(i).space, values.get(i)));
            this.root = build(7, leaves);
        }

        /** The value for a target: temperature, humidity, continentalness, erosion, depth, weirdness, quantized. */
        public T findValue(long[] target) {
            Leaf<T> leaf = this.root.search(target, this.lastResult.get());
            this.lastResult.set(leaf);
            return leaf.value;
        }
    }

    /** 1.18's TargetPoint as its parameter array, from the six climate values. */
    public static long[] target(double temperature, double humidity, double continentalness, double erosion, double depth, double weirdness) {
        return new long[] {quantizeCoord((float) temperature), quantizeCoord((float) humidity), quantizeCoord((float) continentalness),
                quantizeCoord((float) erosion), quantizeCoord((float) depth), quantizeCoord((float) weirdness), 0L};
    }

    abstract static class Node<T> {
        final Parameter[] space;

        Node(Parameter[] space) {
            this.space = space;
        }

        abstract Leaf<T> search(long[] target, Leaf<T> candidate);

        long distance(long[] target) {
            long d = 0L;
            for (int i = 0; i < 7; ++i) {
                long p = this.space[i].distance(target[i]);
                d += p * p;
            }
            return d;
        }
    }

    static final class Leaf<T> extends Node<T> {
        final T value;

        Leaf(Parameter[] space, T value) {
            super(space);
            this.value = value;
        }

        @Override
        Leaf<T> search(long[] target, Leaf<T> candidate) {
            return this;
        }
    }

    static final class SubTree<T> extends Node<T> {
        final Node<T>[] children;

        @SuppressWarnings("unchecked")
        SubTree(List<? extends Node<T>> children) {
            super(buildSpace(children));
            this.children = children.toArray(new Node[0]);
        }

        @Override
        Leaf<T> search(long[] target, Leaf<T> candidate) {
            long best = candidate == null ? Long.MAX_VALUE : candidate.distance(target);
            Leaf<T> leaf = candidate;
            for (Node<T> node : this.children) {
                long d = node.distance(target);
                if (best > d) {
                    Leaf<T> found = node.search(target, leaf);
                    long fd = node == found ? d : found.distance(target);
                    if (best > fd) {
                        best = fd;
                        leaf = found;
                    }
                }
            }
            return leaf;
        }
    }

    private static <T> Parameter[] buildSpace(List<? extends Node<T>> children) {
        if (children.isEmpty()) throw new IllegalArgumentException("SubTree needs at least one child");
        Parameter[] space = new Parameter[7];
        for (Node<T> node : children) {
            for (int k = 0; k < 7; ++k) space[k] = node.space[k].span(space[k]);
        }
        return space;
    }

    private static <T> Node<T> build(int dimensions, List<? extends Node<T>> nodes) {
        if (nodes.isEmpty()) throw new IllegalStateException("Need at least one child to build a node");
        if (nodes.size() == 1) return nodes.get(0);
        if (nodes.size() <= 10) {
            List<Node<T>> sorted = new ArrayList<>(nodes);
            sorted.sort(Comparator.comparingLong(node -> {
                long sum = 0L;
                for (int i = 0; i < dimensions; ++i) {
                    Parameter p = node.space[i];
                    sum += Math.abs((p.min + p.max) / 2L);
                }
                return sum;
            }));
            return new SubTree<>(sorted);
        }
        long bestCost = Long.MAX_VALUE;
        int bestDimension = -1;
        List<SubTree<T>> best = null;
        List<Node<T>> work = new ArrayList<>(nodes);
        for (int k = 0; k < dimensions; ++k) {
            sort(work, dimensions, k, false);
            List<SubTree<T>> buckets = bucketize(work);
            long cost = 0L;
            for (SubTree<T> subtree : buckets) cost += cost(subtree.space);
            if (bestCost > cost) {
                bestCost = cost;
                bestDimension = k;
                best = buckets;
            }
        }
        sort(best, dimensions, bestDimension, true);
        List<Node<T>> children = new ArrayList<>();
        for (SubTree<T> subtree : best) children.add(build(dimensions, Arrays.asList(subtree.children)));
        return new SubTree<>(children);
    }

    private static <T> void sort(List<? extends Node<T>> nodes, int dimensions, int first, boolean abs) {
        Comparator<Node<T>> comparator = comparator(first, abs);
        for (int i = 1; i < dimensions; ++i) comparator = comparator.thenComparing(comparator((first + i) % dimensions, abs));
        nodes.sort(comparator);
    }

    private static <T> Comparator<Node<T>> comparator(int dimension, boolean abs) {
        return Comparator.comparingLong(node -> {
            Parameter p = node.space[dimension];
            long mid = (p.min + p.max) / 2L;
            return abs ? Math.abs(mid) : mid;
        });
    }

    private static <T> List<SubTree<T>> bucketize(List<? extends Node<T>> nodes) {
        List<SubTree<T>> buckets = new ArrayList<>();
        List<Node<T>> bucket = new ArrayList<>();
        int size = (int) Math.pow(10.0D, Math.floor(Math.log((double) nodes.size() - 0.01D) / Math.log(10.0D)));
        for (Node<T> node : nodes) {
            bucket.add(node);
            if (bucket.size() >= size) {
                buckets.add(new SubTree<>(bucket));
                bucket = new ArrayList<>();
            }
        }
        if (!bucket.isEmpty()) buckets.add(new SubTree<>(bucket));
        return buckets;
    }

    private static long cost(Parameter[] space) {
        long cost = 0L;
        for (Parameter p : space) cost += Math.abs(p.max - p.min);
        return cost;
    }

    private Climate118() {}
}
