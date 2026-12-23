package org.geek.geeked.client.load;

import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.world.LevelLoadingScreen;
import net.minecraft.client.gui.screen.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.MessageScreen;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.gui.screen.ProgressScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.realms.gui.screen.RealmsLongRunningMcoTaskScreen;
import net.minecraft.client.gui.screen.ReconfiguringScreen;
import org.geek.geeked.client.GeekedBackdrop;
import org.geek.geeked.client.GeekedGfx;
import org.geek.geeked.mixin.ConnectScreenAccessor;
import org.geek.geeked.mixin.LevelLoadingScreenAccessor;
import org.geek.geeked.mixin.ProgressScreenAccessor;

public final class GeekedLoading {
   private static final float[][] KEYS = new float[][]{
      {0.0F, 225.0F, 1.0F},
      {0.07F, 345.0F, 0.0F},
      {0.3F, 455.0F, 2.0F},
      {0.39F, 690.0F, 0.0F},
      {0.7F, 815.0F, 1.0F},
      {0.75F, 945.0F, 0.0F},
      {0.76F, 945.0F, 0.0F}
   };

   private GeekedLoading() {
   }

   public static void spinner(DrawContext context, float cx, float cy, float radius, float alpha) {
      double now = System.nanoTime() / 1.0E9;

      for (int i = 0; i < 5; i++) {
         float t = (float)(((now - i * 0.24) % 5.5 + 5.5) % 5.5 / 5.5);
         if (!(t >= 0.76F)) {
            int k = 0;

            while (t >= KEYS[k + 1][0]) {
               k++;
            }

            float f = (t - KEYS[k][0]) / (KEYS[k + 1][0] - KEYS[k][0]);
            if (KEYS[k][2] == 1.0F) {
               f = 1.0F - (1.0F - f) * (1.0F - f);
            } else if (KEYS[k][2] == 2.0F) {
               f = f * f * (3.0F - 2.0F * f);
            }

            double angle = Math.toRadians(KEYS[k][1] + (KEYS[k + 1][1] - KEYS[k][1]) * f);
            // The very first splash is rendered before resource-pack shaders exist.
            int x=Math.round(cx-(float)Math.sin(angle)*radius), y=Math.round(cy+(float)Math.cos(angle)*radius);
            int r=Math.max(2,Math.round(radius*.13f)), col=GeekedGfx.withAlpha(-1,alpha);
            context.fill(x-r,y-r+1,x+r,y+r-1,col);
            context.fill(x-r+1,y-r,x+r-1,y-r+1,col);
            context.fill(x-r+1,y+r-1,x+r-1,y+r,col);
         }
      }
   }

   public static boolean handles(Screen screen) {
      return screen instanceof LevelLoadingScreen
         || screen instanceof ProgressScreen
         || screen instanceof MessageScreen
         || screen instanceof ConnectScreen
         || screen instanceof ReconfiguringScreen
         || screen instanceof RealmsLongRunningMcoTaskScreen;
   }

   public static void render(Screen screen, DrawContext context, int mouseX, int mouseY, float delta) {
      MinecraftClient client = MinecraftClient.getInstance();
      Text label = screen.getTitle();
      String detail = "";
      if (screen instanceof ProgressScreen) {
         ProgressScreenAccessor progress = (ProgressScreenAccessor)screen;
         if (progress.geeked$done() && progress.geeked$closeAfterFinished()) {
            client.setScreen(null);
            return;
         }

         label = (Text)(progress.geeked$title() != null ? progress.geeked$title() : Text.empty());
         if (progress.geeked$task() != null && progress.geeked$progress() != 0) {
            detail = progress.geeked$task().getString() + " " + progress.geeked$progress() + "%";
         }
      } else if (screen instanceof ConnectScreen) {
         label = ((ConnectScreenAccessor)screen).geeked$status();
      } else if (screen instanceof LevelLoadingScreen) {
         label = Text.translatable("multiplayer.downloadingTerrain");
         detail = Math.round(GeekedGfx.clamp(((LevelLoadingScreenAccessor)screen).geeked$loadProgress()) * 100.0F) + "%";
      }

      int width = screen.width;
      int height = screen.height;
      context.createNewRootLayer();
      GeekedBackdrop.render(context, width, height, 0.0F, 0.0F);
      context.createNewRootLayer();
      spinner(context, width / 2.0F, height / 2.0F - 20.0F, 16.0F, 1.0F);
      center(context, client, GeekedGfx.fit(client.textRenderer, label.getString(), false, width - 20), width, height / 2.0F + 14.0F, -1);
      if (!detail.isEmpty()) {
         center(context, client, GeekedGfx.small(detail), width, height / 2.0F + 28.0F, -4607540);
      }

      for (Element child : screen.children()) {
         if (child instanceof PressableWidget button) {
            button.render(context, mouseX, mouseY, delta);
         }
      }

      context.drawDeferredElements();
   }

   private static void center(DrawContext context, MinecraftClient client, Text text, int width, float y, int color) {
      GeekedGfx.drawTextF(context, client.textRenderer, text, (width - GeekedGfx.width(client.textRenderer, text)) / 2.0F, GeekedGfx.textY(y, 6.0F), color);
   }
}
