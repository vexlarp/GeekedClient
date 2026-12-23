package org.geek.geeked.client.gui;

import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import org.geek.geeked.client.GeekedGfx;

final class GeekedUi {
   private GeekedUi() {
   }

   static void text(DrawContext context, Text text, float x, float centerY, int color) {
      GeekedGfx.drawTextF(context, MinecraftClient.getInstance().textRenderer, text, x, GeekedGfx.textY(centerY, 6.0F), color);
   }

   static void chip(DrawContext context, int x, int y, int w, String label, boolean selected) {
      if(LiquidGlass.enabled())LiquidGlass.bubble(context,x,y,w,14,GlassScreen.accent(),1,selected);
      else GeekedGfx.roundedRect(context, x, y, w, 14.0F, 7.0F, selected ? -10798168 : -14015432);
      Text text = GeekedGfx.small(label);
      float width = GeekedGfx.width(MinecraftClient.getInstance().textRenderer, text);
      text(context, text, x + (w - width) / 2.0F, y + 7, -1);
   }

   static void chip(DrawContext context, int x, int y, int w, String label, float lit, float flip, float alpha) {
      if(LiquidGlass.enabled())LiquidGlass.bubble(context,x,y,w,14,GlassScreen.accent(),alpha,lit>.5f);
      else GeekedGfx.roundedRect(context, x, y, w, 14.0F, 7.0F, GeekedGfx.withAlpha(GeekedGfx.blend(-14015432, -10798168, lit), alpha));
      Text text = GeekedGfx.small(label);
      float width = GeekedGfx.width(MinecraftClient.getInstance().textRenderer, text);
      text(context, text, x + (w - width) / 2.0F, y + 7 + 5.0F * (1.0F - flip), GeekedGfx.withAlpha(-1, alpha * flip));
   }

   static boolean inside(double mx, double my, int x, int y, int w, int h) {
      return mx >= x && mx < x + w && my >= y && my < y + h;
   }
}
