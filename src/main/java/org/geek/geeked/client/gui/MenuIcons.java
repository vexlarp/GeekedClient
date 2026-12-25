package org.geek.geeked.client.gui;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import org.geek.geeked.client.GeekedGfx;

public final class MenuIcons {
   private static final Identifier SHEET = Identifier.of("geeked","textures/gui/menu_icons.png");
   private MenuIcons() {}

   static void draw(DrawContext ctx, String name, int cx, int cy, int size, float opacity) {
      tinted(ctx,name,cx,cy,size,GeekedGfx.withAlpha(-1,opacity));
   }

   public static void tinted(DrawContext ctx, String name, int cx, int cy, int size, int color) {
      int i = switch (name) {
         case "Player" -> 0;
         case "Game" -> 1;
         case "HUDs" -> 2;
         case "Clean","Hit Particles" -> 3;
         case "back" -> 4;
         case "close" -> 5;
         case "left" -> 6;
         case "right" -> 7;
         case "turn" -> 8;
         case "mouse","Mouse Buttons" -> 9;
         case "alternate" -> 10;
         case "theme" -> 11;
         case "Wings" -> 12;
         case "Halo" -> 13;
         case "Jump Circles" -> 14;
         case "Relics" -> 15;
         case "Inspect Animations" -> 16;
         case "Fullbright" -> 17;
         case "Motion Blur","Speed" -> 18;
         case "Atmosphere" -> 19;
         case "Spotify HUD" -> 20;
         case "Pay Pop-ups" -> 22;
         case "Self Outline","Coordinates" -> 23;
         case "Reduce effects" -> 24;
         case "Keystrokes" -> 25;
         case "Stream mode","CPS","Ping","FPS" -> 26;
         case "Armor" -> 28;
         case "Target Bar","Reach" -> 29;
         case "Hit Marker","Combo" -> 30;
         case "Damage Edge" -> 31;
         default -> 27;
      };
      ctx.drawTexture(RenderPipelines.GUI_TEXTURED,SHEET,cx-size/2,cy-size/2,
         (i%8)*64,(i/8)*64,size,size,64,64,512,256,color);
   }
}
