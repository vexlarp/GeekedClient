package org.geek.geeked.client;

import net.minecraft.client.gui.DrawContext;

public final class GeekedBackdrop {
   private static final long START = System.nanoTime();

   private GeekedBackdrop() {
   }

   public static void render(DrawContext context, int width, int height, float parallaxX, float parallaxY) {
      float t = GeekedGfx.millisSince(START);
      context.fillGradient(0, 0, width, height, -16448248, -16054761);
      int base = Math.min(width, height);
      int g1x = Math.round(width * 0.5F + (float)Math.sin(t * 3.1E-4) * width * 0.1F - parallaxX * 0.05F);
      int g1y = Math.round(height * 0.3F + (float)Math.cos(t * 4.2E-4) * height * 0.04F - parallaxY * 0.05F);
      GeekedGfx.glow(context, g1x, g1y, Math.round(base * 0.62F), 8141549, 0.34F, 22);
      int g2x = Math.round(width * 0.85F + (float)Math.cos(t * 2.7E-4) * width * 0.06F - parallaxX * 0.09F);
      int g2y = Math.round(height * 0.88F + (float)Math.sin(t * 3.5E-4) * height * 0.04F - parallaxY * 0.09F);
      GeekedGfx.glow(context, g2x, g2y, Math.round(base * 0.55F), 5972406, 0.3F, 20);
      int g3x = Math.round(width * 0.12F + (float)Math.sin(t * 2.3E-4) * width * 0.05F - parallaxX * 0.07F);
      int g3y = Math.round(height * 0.8F + (float)Math.cos(t * 3.0E-4) * height * 0.05F - parallaxY * 0.07F);
      GeekedGfx.glow(context, g3x, g3y, Math.round(base * 0.45F), 11032055, 0.2F, 18);

      for (int i = 0; i < 64; i++) {
         float seed = (i * -1640531535 >>> 8 & 65535) / 65535.0F;
         float x = GeekedGfx.fract(seed * 7.13F) * width + (float)Math.sin(t * 4.0E-4 + i) * 6.0F - parallaxX * 0.02F * (1 + i % 3);
         float speed = 5.0F + GeekedGfx.fract(seed * 3.7F) * 14.0F;
         float travel = (t / 1000.0F * speed + GeekedGfx.fract(seed * 5.9F) * height) % (height + 12.0F);
         int y = Math.round(height + 4 - travel);
         float twinkle = 0.5F + 0.5F * (float)Math.sin(t * 0.0022 + i * 1.3);
         float alpha = (0.18F + 0.5F * GeekedGfx.fract(seed * 11.3F)) * (0.35F + 0.65F * twinkle);
         int size = i % 7 == 0 ? 2 : 1;
         int color = i % 5 == 0 ? -1 : -3885571;
         context.fill(Math.round(x), y, Math.round(x) + size, y + size, GeekedGfx.withAlpha(color, alpha));
      }

      context.fillGradient(0, Math.round(height * 0.7F), width, height, 0, -872415232);
   }
}
