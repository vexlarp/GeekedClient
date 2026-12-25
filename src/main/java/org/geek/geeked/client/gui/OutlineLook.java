package org.geek.geeked.client.gui;

import net.minecraft.client.gui.DrawContext;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.GeekedGfx;
import org.geek.geeked.client.MenuConfig;

/** The Outline style: dark see-through panels with a thin line in the player's own colour. */
public final class OutlineLook {
   static final int ID = 3;

   private OutlineLook() {}

   public static boolean on() { return GeekedConfig.theme == ID; }

   /** The picked colour, lifted just enough to show up when it is close to black. */
   public static int accent() {
      int rgb = 0xff000000 | MenuConfig.accentRgb;
      float light = (.2126f * (rgb >> 16 & 255) + .7152f * (rgb >> 8 & 255) + .0722f * (rgb & 255)) / 255;
      return light < .14f ? GeekedGfx.blend(rgb, -1, (.14f - light) * 2) : rgb;
   }

   private static int fill(int tint, float amount, float alpha) {
      return GeekedGfx.withAlpha(GeekedGfx.blend(0xff0c0b11, 0xff000000 | tint, amount), alpha);
   }

   /** HUD panels. */
   public static void panel(DrawContext ctx, float x, float y, float w, float h, float radius, int tint, float alpha) {
      radius = Math.min(radius, h / 2);
      GeekedGfx.plainRect(ctx, x, y, w, h, radius, 0, fill(tint, .07f, .72f * alpha));
      GeekedGfx.plainRect(ctx, x, y, w, h, radius, .75f, GeekedGfx.withAlpha(0xff000000 | tint, .85f * alpha));
   }

   static void window(DrawContext ctx, float x, float y, float w, float h, float alpha) {
      GeekedGfx.plainRect(ctx, x, y, w, h, 12, 0, fill(accent(), .05f, .93f * alpha));
      GeekedGfx.plainRect(ctx, x, y, w, h, 12, 1, GeekedGfx.withAlpha(accent(), .9f * alpha));
   }

   /** Buttons, tabs, rows and switches. */
   static void control(DrawContext ctx, float x, float y, float w, float h, int tint, float alpha, boolean active) {
      if ((tint & 0xffffff) == MenuConfig.accentRgb) tint = accent();
      float radius = corner(h);
      GeekedGfx.plainRect(ctx, x, y, w, h, radius, 0, active ? fill(tint, .34f, .95f * alpha) : GeekedGfx.withAlpha(0xffffffff, .035f * alpha));
      GeekedGfx.plainRect(ctx, x, y, w, h, radius, .75f, GeekedGfx.withAlpha(0xff000000 | tint, (active ? .95f : .22f) * alpha));
   }

   private static float corner(float h) { return Math.min(8, h / 2); }

   /** The filled part of a slider, which keeps the round ends of its track. */
   public static void fillBar(DrawContext ctx, float x, float y, float w, float h, float alpha) {
      GeekedGfx.plainRect(ctx, x, y, w, h, h / 2, 0, fill(accent(), .34f, .95f * alpha));
      GeekedGfx.plainRect(ctx, x, y, w, h, h / 2, .75f, GeekedGfx.withAlpha(accent(), .95f * alpha));
   }

   /** A text field that is being typed in. */
   public static void focus(DrawContext ctx, float x, float y, float w, float h) {
      GeekedGfx.plainRect(ctx, x, y, w, h, corner(h), 1, 0xe6ffffff);
   }

   /** Marks a menu row whose feature is turned on. */
   static void lit(DrawContext ctx, float x, float y, float w, float h, float amount) {
      if (amount <= .01f) return;
      GeekedGfx.plainRect(ctx, x, y, w, h, corner(h), 0, GeekedGfx.withAlpha(accent(), .09f * amount));
      GeekedGfx.plainRect(ctx, x, y, w, h, corner(h), .75f, GeekedGfx.withAlpha(accent(), .6f * amount));
   }
}
