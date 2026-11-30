package com.avatarbending.primitive.vfx;

/**
 * Where the pure mesh builders in this package write their geometry. Every builder emits QUADS:
 * each group of four consecutive vertices is one quad, wound around its edge. A triangle is a quad
 * whose last two vertices coincide.
 *
 * <p>Positions are in whatever space the caller works in (the client passes camera-relative world
 * coordinates). Colour is straight (not premultiplied) RGBA in 0..1; the renderer decides the
 * blend. No Minecraft type appears here, so every builder is JUnit tested without a game.
 */
@FunctionalInterface
public interface MeshSink {

    void vertex(double x, double y, double z, float u, float v, float r, float g, float b, float a);

    /** A sink that only counts vertices; handy for budgets and tests. */
    final class Counter implements MeshSink {
        private int vertices;

        @Override
        public void vertex(double x, double y, double z, float u, float v, float r, float g, float b, float a) {
            vertices++;
        }

        public int vertices() { return vertices; }

        public int quads() { return vertices / 4; }
    }
}
