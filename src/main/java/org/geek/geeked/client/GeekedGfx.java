package org.geek.geeked.client;

import org.geek.geeked.client.gui.UiScale;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.text.Text;
import net.minecraft.text.Style;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.MutableText;
import net.minecraft.text.StyleSpriteSource.Font;

public final class GeekedGfx {
   public static final int PURPLE = -7643914;
   public static final int PURPLE_LIGHT = -3885571;
   private static final Style[] UI = styles("ui");
   private static final Style[] SMALL = styles("small");
   private static final Style[] TITLE = styles("title");
   private static final Identifier GLOW = Identifier.of("geeked", "textures/gui/glow.png");
   private static final Map<String, Text> FITTED = new LinkedHashMap<String, Text>(64, 0.75F, true) {
      @Override
      protected boolean removeEldestEntry(Entry<String, Text> eldest) {
         return this.size() > 64;
      }
   };

   private GeekedGfx() {
   }

   private static Style[] styles(String name) {
      Style[] styles = new Style[6];

      for (int i = 0; i < 6; i++) {
         styles[i] = Style.EMPTY.withFont(new Font(Identifier.of("geeked", name + "_" + (i + 1))));
      }

      return styles;
   }

   private static Style pick(Style[] styles) {
      // Small interface text needs enough source detail for fractional
      // letter positioning. Keep the much larger title atlases at native size.
      int minScale = styles == TITLE ? 1 : 4;
      return styles[Math.max(minScale, Math.min(6, Math.round(guiScale()))) - 1];
   }

   public static float width(TextRenderer renderer, Text text) {
      return renderer.getTextHandler().getWidth(text);
   }

   public static Text fit(TextRenderer renderer, String value, boolean small, float max) {
      String cacheKey = (small ? "s" : "u") + Math.round(guiScale()) + "|" + max + "|" + value;
      Text cached = FITTED.get(cacheKey);
      if (cached != null) {
         return cached;
      } else {
         Text text = small ? small(value) : ui(Text.literal(value));
         int end = value.length();

         while (width(renderer, text) > max && end > 0) {
            end = value.offsetByCodePoints(end, -1);
            String cut = value.substring(0, end).stripTrailing() + "...";
            text = small ? small(cut) : ui(Text.literal(cut));
         }

         if (width(renderer, text) > max) text = Text.empty();
         FITTED.put(cacheKey, text);
         return text;
      }
   }

   public static void circle(DrawContext context, float cx, float cy, float radius, int color) {
      roundedRect(context, cx - radius, cy - radius, radius * 2.0F, radius * 2.0F, radius, color);
   }

   public static void triangle(DrawContext context, float cx, float cy, float w, float h, int dir, int color) {
      color = GeekedTheme.tint(color);
      float s = guiScale();
      int pw = Math.max(2, Math.round(w * s));
      int half = Math.max(1, Math.round(h * s / 2.0F));
      int left = Math.round(cx * s - pw / 2.0F);
      int mid = Math.round(cy * s);
      context.getMatrices().pushMatrix();
      context.getMatrices().scale(1.0F / s, 1.0F / s);

      for (int row = -half; row < half; row++) {
         int length = Math.round(pw * (1.0F - Math.abs(row + 0.5F) / half));
         int from = dir > 0 ? left : left + pw - length;
         context.fill(from, mid + row, from + length, mid + row + 1, color);
      }

      context.getMatrices().popMatrix();
   }

   public static MutableText ui(Text text) {
      return text.copy().setStyle(pick(UI));
   }

   public static MutableText small(String text) {
      return Text.literal(text).setStyle(pick(SMALL));
   }

   public static MutableText title(String text) {
      return Text.literal(text).setStyle(pick(TITLE));
   }

   public static float textY(float centerY, float capHeight) {
      return centerY + capHeight / 2.0F - 7.0F;
   }

   public static float clamp(float value) {
      return Math.max(0.0F, Math.min(1.0F, value));
   }

   public static float easeOut(float t) {
      float inv = 1.0F - clamp(t);
      return 1.0F - inv * inv * inv;
   }

   public static float easeInOut(float t) {
      float c = clamp(t);
      return c * c * (3.0F - 2.0F * c);
   }

   public static float easeOutBack(float t) {
      float c = clamp(t) - 1.0F;
      float c1 = 1.35F;
      return 1.0F + (c1 + 1.0F) * c * c * c + c1 * c * c;
   }

   public static float millisSince(long startNanos) {
      return (float)(System.nanoTime() - startNanos) / 1000000.0F;
   }

   public static float fract(float value) {
      return value - (float)Math.floor(value);
   }

   public static int withAlpha(int color, float alpha) {
      int a = Math.max(0, Math.min(255, Math.round((color >>> 24) * alpha)));
      return color & 16777215 | a << 24;
   }

   public static int blend(int first, int second, float amount) {
      float t = clamp(amount);
      int a = Math.round((first >>> 24 & 0xFF) * (1.0F - t) + (second >>> 24 & 0xFF) * t);
      int r = Math.round((first >> 16 & 0xFF) * (1.0F - t) + (second >> 16 & 0xFF) * t);
      int g = Math.round((first >> 8 & 0xFF) * (1.0F - t) + (second >> 8 & 0xFF) * t);
      int b = Math.round((first & 0xFF) * (1.0F - t) + (second & 0xFF) * t);
      return a << 24 | r << 16 | g << 8 | b;
   }

   private static float guiScale() {
      return UiScale.PIXELS;
   }

   public static void roundedRect(DrawContext context, float x, float y, float w, float h, float radius, int color) {
      color=GeekedTheme.surface(color);
      RoundQuad.add(context,x,y,w,h,radius,0,color,color);
   }

   /** Exact colours, without the hue shift older purple artwork gets. A stroke of 0 fills the shape. */
   public static void plainRect(DrawContext context, float x, float y, float w, float h, float radius, float stroke, int color) {
      RoundQuad.add(context,x,y,w,h,radius,stroke,color,color);
   }

   public static void icon(DrawContext context, Identifier texture, float cx, float cy, float size, int color) {
      float s = guiScale();
      int px = Math.max(1, Math.round(size * s));
      context.getMatrices().pushMatrix();
      context.getMatrices().scale(1.0F / s, 1.0F / s);
      context.drawTexture(
         RenderPipelines.GUI_TEXTURED,
         texture,
         Math.round(cx * s - px / 2.0F),
         Math.round(cy * s - px / 2.0F),
         0.0F,
         0.0F,
         px,
         px,
         64,
         64,
         64,
         64,
         GeekedTheme.tint(color)
      );
      context.getMatrices().popMatrix();
   }

   public static void roundedRing(DrawContext context,float x,float y,float w,float h,float radius,float thickness,int top,int bottom) {
      RoundQuad.add(context,x,y,w,h,radius,thickness,GeekedTheme.tint(top),GeekedTheme.tint(bottom));
   }

   private static final Identifier LOGO = Identifier.of("geeked", "textures/gui/logo.png");

   private static final int LOGO_W = 123;
   private static final int LOGO_H = 128;

   // draws the logo at its true aspect ratio (never stretched); height is the drawn height in px, returns drawn width
   public static int logo(DrawContext context, int x, int y, int height, int color) {
      int width = Math.max(1, Math.round(height * (float)LOGO_W / LOGO_H));
      context.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO, x, y, 0.0F, 0.0F, width, height, LOGO_W, LOGO_H, LOGO_W, LOGO_H, color);
      return width;
   }

   public static void glow(DrawContext context, int cx, int cy, int radius, int rgb, float peak, int layers) {
      glowEllipse(context, cx - radius, cy - radius, radius * 2, radius * 2, rgb, peak);
   }

   public static void glowEllipse(DrawContext context, float x, float y, float w, float h, int rgb, float peak) {
      int color = GeekedTheme.tint(withAlpha(0xFF000000 | rgb & 16777215, peak));
      if (color >>> 24 != 0 && !(w < 1.0F) && !(h < 1.0F)) {
         context.drawTexture(RenderPipelines.GUI_TEXTURED, GLOW, Math.round(x), Math.round(y), 0.0F, 0.0F, Math.round(w), Math.round(h), 256, 256, 256, 256, color);
      }
   }

   public static void line(DrawContext context, float cx, float cy, float length, float thickness, float angle, int color) {
      color = GeekedTheme.tint(color);
      float s = guiScale();
      context.getMatrices().pushMatrix();
      context.getMatrices().translate(cx, cy);
      context.getMatrices().rotate(angle);
      context.getMatrices().scale(1.0F / s, 1.0F / s);
      int halfLength = Math.max(1, Math.round(length * s / 2.0F));
      int halfThickness = Math.max(1, Math.round(thickness * s / 2.0F));
      context.fill(-halfLength, -halfThickness, halfLength, halfThickness, color);
      context.getMatrices().popMatrix();
   }

   public static void drawTextF(DrawContext context, TextRenderer renderer, Text text, float x, float y, int color) {
      color = GeekedTheme.tint(color);
      if (color >>> 24 >= 8) {
         float s = guiScale();
         float sx = Math.round(x * s) / s;
         float sy = Math.round(y * s) / s;
         context.getMatrices().pushMatrix();
         context.getMatrices().translate(sx, sy);
         context.drawText(renderer, text, 0, 0, color, false);
         context.getMatrices().popMatrix();
      }
   }
}
