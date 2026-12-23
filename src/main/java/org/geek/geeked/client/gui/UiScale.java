package org.geek.geeked.client.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.Window;

/** Geeked layouts use one unit per two framebuffer pixels. The game keeps its own projection. */
public final class UiScale {
    public static final int PIXELS = 2;

    private UiScale() {}

    private static Window window() { return MinecraftClient.getInstance().getWindow(); }

    static int units(int pixels) {
        return Math.max(1, Math.ceilDiv(pixels, PIXELS));
    }

    public static int width() { return units(window().getFramebufferWidth()); }
    public static int height() { return units(window().getFramebufferHeight()); }

    static float factor(int gameScale) {
        return (float) PIXELS / Math.max(1, gameScale);
    }

    // Mouse.scaleX/Y use rounded scaled window dimensions. The renderer uses
    // framebuffer / gameScale instead, so invert the two independently.
    static double input(double value, int pixels, int scaledSize) {
        return value * pixels / (Math.max(1, scaledSize) * (double) PIXELS);
    }

    public static double x(double value) {
        Window w = window();
        return input(value, w.getFramebufferWidth(), w.getScaledWidth());
    }

    public static double y(double value) {
        Window w = window();
        return input(value, w.getFramebufferHeight(), w.getScaledHeight());
    }

    static Click click(Click c) {
        return new Click(x(c.x()), y(c.y()), c.buttonInfo());
    }

    public static void push(DrawContext ctx) {
        var matrices = ctx.getMatrices();
        matrices.pushMatrix();
        float s = factor(window().getScaleFactor());
        matrices.scale(s, s);
    }

    // Entity and special GUI renderers bypass DrawContext's 2D transform.
    public static int nativeX(DrawContext ctx, int x) {
        var m = ctx.getMatrices();
        return Math.round(m.m00() * x + m.m20());
    }

    public static int nativeY(DrawContext ctx, int y) {
        var m = ctx.getMatrices();
        return Math.round(m.m11() * y + m.m21());
    }
}

