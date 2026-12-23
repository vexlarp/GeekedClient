package org.geek.geeked.client.spotify;

import org.geek.geeked.client.gui.UiScale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.GeekedGfx;
import org.geek.geeked.client.GeekedSounds;
import org.lwjgl.glfw.GLFW;

public final class SpotifyHud {
   public static final int WIDTH = SpotifyCard.WIDTH;
   private static final SpotifyCard CARD = new SpotifyCard();
   private static int accent = 0x8b5cf6;
   private static long lastFrame = System.nanoTime();
   private static boolean dragging;
   private static double dragX;
   private static double dragY;
   private static boolean volumeDrag;

   private static boolean skyMode() {
      return GeekedConfig.spotifyMode >= 2;
   }

   private static boolean onVolume(double x, double y) {
      return !skyMode() && SpotifyCard.onVolume(x,y,SpotifyService.volume());
   }

   private static void volumeFrom(double localX) {
      SpotifyService.setVolume(SpotifyCard.volumeAt(localX));
   }

   private static void updateVolumeDrag() {
      if (volumeDrag) {
         MinecraftClient client = MinecraftClient.getInstance();
         if (!skyMode() && SpotifyService.volume()>=0 && client.currentScreen != null && GLFW.glfwGetMouseButton(client.getWindow().getHandle(), 0) == 1) {
            volumeFrom(localX(UiScale.x(client.mouse.getScaledX(client.getWindow()))));
         } else {
            volumeDrag = false;
         }
      }
   }

   private SpotifyHud() {
   }

   // Keep the default footprint around 300 x 161 physical pixels on a full-size display.
   // Drawing, hit testing and drag bounds must use the same conversion to GUI coordinates.
   private static float scale() {
      var window = MinecraftClient.getInstance().getWindow();
      float fit = Math.min(window.getFramebufferWidth()/1000f, window.getFramebufferHeight()/640f);
      return Math.clamp(fit, .8f, 1.2f) * GeekedConfig.hudScale / UiScale.PIXELS;
   }

   public static int width() {
      return skyMode() ? 0 : Math.round(WIDTH * scale());
   }

   public static int height() {
      return skyMode() ? 0 : Math.round(SpotifyCard.height() * scale());
   }

   public static boolean chatClick(double mouseX, double mouseY) {
      if (!contains(mouseX, mouseY)) {
         return false;
      } else {
         if (!click(mouseX, mouseY)) {
            dragging = true;
            dragX = mouseX - x();
            dragY = mouseY - y();
         }

         return true;
      }
   }

   public static boolean chatScroll(double mouseX, double mouseY, double amount) {
      if (contains(mouseX, mouseY) && amount != 0.0) {
         if (onVolume(localX(mouseX), localY(mouseY))) {
            SpotifyService.setVolume(SpotifyService.volume() + (amount > 0.0 ? 5 : -5));
            return true;
         } else {
            int steps = Math.round(GeekedConfig.hudScale * 20.0F) + (amount > 0.0 ? 1 : -1);
            GeekedConfig.hudScale = Math.clamp(steps, 12, 32) / 20.0F;
            GeekedConfig.save();
            return true;
         }
      } else {
         return false;
      }
   }

   private static void updateDrag() {
      if (dragging) {
         MinecraftClient client = MinecraftClient.getInstance();
         boolean held = GLFW.glfwGetMouseButton(client.getWindow().getHandle(), 0) == 1;
         if (held && client.currentScreen instanceof ChatScreen) {
            int maxX = Math.max(0, UiScale.width() - width());
            int maxY = Math.max(0, UiScale.height() - height());
            GeekedConfig.hudX = Math.max(0, Math.min(maxX, (int)(UiScale.x(client.mouse.getScaledX(client.getWindow())) - dragX)));
            GeekedConfig.hudY = Math.max(0, Math.min(maxY, (int)(UiScale.y(client.mouse.getScaledY(client.getWindow())) - dragY)));
         } else {
            dragging = false;
            GeekedConfig.save();
         }
      }
   }

   private static double localX(double mouseX) {
      return (mouseX - x()) / scale();
   }

   private static double localY(double mouseY) {
      return (mouseY - y()) / scale();
   }

   public static int x() {
      int max = Math.max(0, UiScale.width() - width());
      return Math.max(0, Math.min(GeekedConfig.hudX, max));
   }

   public static int y() {
      int max = Math.max(0, UiScale.height() - height());
      return Math.max(0, Math.min(GeekedConfig.hudY, max));
   }

   public static boolean contains(double mouseX,double mouseY) {
      int x = x(), y = y();
      return mouseX>=x && mouseX<x+width() && mouseY>=y && mouseY<y+height();
   }

   public static boolean click(double mouseX,double mouseY) {
      if (!contains(mouseX,mouseY)) return false;
      double x = localX(mouseX), y = localY(mouseY);
      if (onVolume(x,y)) {
         volumeDrag = true;
         volumeFrom(x);
         return true;
      }
      int i = SpotifyCard.buttonAt(x,y,SpotifyService.volume());
      if (i<0) return false;
      TrackState track = SpotifyService.state();
      MediaBackend.Action action = switch (i) {
         case 0 -> MediaBackend.Action.PREVIOUS;
         case 2 -> MediaBackend.Action.NEXT;
         default -> track!=null && track.playing() ? MediaBackend.Action.PAUSE : MediaBackend.Action.PLAY;
      };
      GeekedSounds.click();
      CARD.press(i);
      SpotifyService.send(action);
      return true;
   }

   public static void preview(DrawContext ctx,int cx,int cy,int w,int h) {
      float scale=Math.min(1,Math.min((float)w/WIDTH,(float)h/SpotifyCard.height()));
      long now=System.nanoTime();
      var matrix=ctx.getMatrices();
      matrix.pushMatrix();
      matrix.translate(cx-WIDTH*scale/2,cy-SpotifyCard.height()*scale/2);
      matrix.scale(scale,scale);
      CARD.draw(ctx,SpotifyService.state(),now,Math.clamp((now-lastFrame)*1e-9f,0,.1f),accent,SpotifyService.volume(),-1,-1,false);
      matrix.popMatrix();
      lastFrame=now;
   }

   public static void render(DrawContext context,int mouseX,int mouseY) {
      // Both lyric modes draw directly in the world. Never draw a second copy over the world or menus.
      if (skyMode()) {
         dragging = volumeDrag = false;
         return;
      }
      MinecraftClient client = MinecraftClient.getInstance();
      TrackState track = SpotifyService.state();
      long now = System.nanoTime();
      float dt = Math.clamp((now-lastFrame)*1e-9f,0,.1f);
      lastFrame = now;
      int target = track!=null && Artwork.ready() ? Artwork.accent() : 0x9860ed;
      accent = GeekedGfx.blend(0xff000000|accent,0xff000000|target,1-(float)Math.exp(-dt*6)) & 0xffffff;
      updateDrag();
      updateVolumeDrag();
      if (client.currentScreen instanceof ChatScreen) {
         mouseX = (int)UiScale.x(client.mouse.getScaledX(client.getWindow()));
         mouseY = (int)UiScale.y(client.mouse.getScaledY(client.getWindow()));
      }
      var matrices = context.getMatrices();
      matrices.pushMatrix();
      matrices.translate(x(),y());
      float zoom = scale();
      matrices.scale(zoom,zoom);
      CARD.draw(context,track,now,dt,accent,SpotifyService.volume(),localX(mouseX),localY(mouseY),volumeDrag);
      matrices.popMatrix();
   }

}
