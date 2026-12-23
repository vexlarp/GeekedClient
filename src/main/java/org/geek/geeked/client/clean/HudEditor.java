package org.geek.geeked.client.clean;

import org.geek.geeked.client.gui.UiScale;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ChatScreen;
import org.geek.geeked.client.GeekedGfx;
import org.geek.geeked.client.gui.GlassScreen;
import org.lwjgl.glfw.GLFW;

public final class HudEditor {
   private static final Map<String, float[]> BOXES = new LinkedHashMap<>();
   private static String dragging;
   private static double offX;
   private static double offY;

   private HudEditor() {
   }

   public static boolean editing() {
      var screen = MinecraftClient.getInstance().currentScreen;
      return screen instanceof ChatScreen || screen instanceof GlassScreen;
   }

   public static int x(String id, int fallback, float w, int screenW) {
      return Math.max(0, Math.min(Math.max(0, Math.round(screenW - w)), CleanConfig.posX(id, fallback)));
   }

   public static int y(String id, int fallback, float h, int screenH) {
      return Math.max(0, Math.min(Math.max(0, Math.round(screenH - h)), CleanConfig.posY(id, fallback)));
   }

   public static void box(String id, float x, float y, float w, float h) {
      float[] b = BOXES.computeIfAbsent(id, k -> new float[4]);
      b[0] = x;
      b[1] = y;
      b[2] = w;
      b[3] = h;
   }

   public static float[] rect(String id) {
      return BOXES.get(id);
   }

   public static Map<String, float[]> boxes() {
      return BOXES;
   }

   public static void forget(String id) {
      BOXES.remove(id);
   }

   public static void clearFrame() {
      // Mark the small fixed set in place. A visible widget refreshes its bounds.
      for(float[] box:BOXES.values())box[2]=-1;
   }

   static void finishFrame() {
      BOXES.values().removeIf(b->b[2]<0);
   }

   static void reset() {
      dragging = null;
      BOXES.clear();
   }

   public static boolean press(double mx, double my) {
      MinecraftClient client = MinecraftClient.getInstance();
      long handle = client.getWindow().getHandle();
      boolean ctrl = GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_LEFT_CONTROL) == 1 || GLFW.glfwGetKey(handle, GLFW.GLFW_KEY_RIGHT_CONTROL) == 1;
      if (ctrl) {
         String detached = CleanHud.detach(mx, my);
         if (detached != null) {
            dragging = detached;
            offX = mx - CleanConfig.posX(detached, 0);
            offY = my - CleanConfig.posY(detached, 0);
            return true;
         }
      }
      String hit = null;
      for (Map.Entry<String, float[]> e : BOXES.entrySet()) {
         float[] b = e.getValue();
         if (mx >= b[0] && mx <= b[0] + b[2] && my >= b[1] && my <= b[1] + b[3]) {
            hit = e.getKey();
         }
      }
      if (hit == null) {
         return false;
      }
      dragging = hit;
      float[] b = BOXES.get(hit);
      offX = mx - b[0];
      offY = my - b[1];
      return true;
   }

   public static void update() {
      if (dragging == null) {
         return;
      }
      MinecraftClient client = MinecraftClient.getInstance();
      float[] b = BOXES.get(dragging);
      boolean held = editing() && b != null
         && GLFW.glfwGetMouseButton(client.getWindow().getHandle(), 0) == 1;
      if (!held) {
         String dropped = dragging;
         dragging = null;
         if (b != null) {
            CleanHud.onDrop(dropped);
         }
         CleanConfig.save();
         return;
      }
      double mx = UiScale.x(client.mouse.getScaledX(client.getWindow()));
      double my = UiScale.y(client.mouse.getScaledY(client.getWindow()));
      int maxX = Math.max(0, Math.round(UiScale.width() - b[2]));
      int maxY = Math.max(0, Math.round(UiScale.height() - b[3]));
      CleanConfig.setPos(dragging, Math.max(0, Math.min(maxX, (int)(mx - offX))), Math.max(0, Math.min(maxY, (int)(my - offY))));
   }

   public static void outlines(DrawContext context) {
      if (!editing()) {
         return;
      }
      for (Map.Entry<String, float[]> e : BOXES.entrySet()) {
         float[] b = e.getValue();
         boolean active = e.getKey().equals(dragging);
         GeekedGfx.roundedRing(context, b[0] - 1.0F, b[1] - 1.0F, b[2] + 2.0F, b[3] + 2.0F, 5.0F, 0.75F,
            active ? 0xFFFFFFFF : 0x80FFFFFF, active ? 0xB0FFFFFF : 0x40FFFFFF);
      }
   }
}
