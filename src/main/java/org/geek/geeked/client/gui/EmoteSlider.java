package org.geek.geeked.client.gui;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.util.Window;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.gui.Click;
import net.minecraft.text.Text;
import net.minecraft.text.Style;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.StyleSpriteSource.Font;
import org.geek.geeked.client.Emotes;
import org.geek.geeked.client.GeekedClient;
import org.geek.geeked.client.GeekedGfx;
import org.geek.geeked.client.GeekedSounds;

public final class EmoteSlider extends Screen {
   private static final int N = Emotes.NAMES.length;
   private static final float INNER = 0.58F;
   private final Screen parent;
   private final long opened = System.nanoTime();
   private final float[] grow = new float[N];
   private int hovered = -1;
   private long last = System.nanoTime();
   private static final float RADIUS = 100.0F;

   public EmoteSlider(Screen parent) {
      super(Text.literal("Emotes"));
      this.parent = parent;
   }

   private float unit() {
      Window window = this.client.getWindow();
      return Math.min(3.0F, Math.min(window.getFramebufferHeight() / 256.0F, window.getFramebufferWidth() * 0.4F / 100.0F));
   }

   private float zoom() {
      return this.unit() / Math.max(1, this.client.getWindow().getScaleFactor());
   }

   private int pick(double mx, double my) {
      double dx = (mx - this.width / 2.0) / this.zoom();
      double dy = (my - this.height / 2.0) / this.zoom();
      if (Math.hypot(dx, dy) < 58.0) {
         return -1;
      } else {
         double turn = (Math.atan2(dy, dx) + (Math.PI / 2)) / (Math.PI * 2);
         return Math.floorMod((int)Math.round(turn * N), N);
      }
   }

   private void commit() {
      if (this.hovered >= 0 && Emotes.play(this.client, false)) {
         GeekedSounds.click();
         this.client.setScreen(null);
      } else {
         this.close();
      }
   }

   public void tick() {
      if (this.client.player == null) {
         this.client.setScreen(null);
      } else {
         int code = KeyBindingHelper.getBoundKeyOf(Emotes.key).getCode();
         if (this.parent == null && code > 31 && !InputUtil.isKeyPressed(this.client.getWindow(), code)) {
            this.commit();
         } else if (this.hovered >= 0 && !Emotes.active()) {
            Emotes.play(this.client, true);
         }
      }
   }

   public boolean keyReleased(KeyInput input) {
      if (this.parent == null && Emotes.key.matchesKey(input)) {
         this.commit();
         return true;
      } else {
         return super.keyReleased(input);
      }
   }

   public boolean keyPressed(KeyInput input) {
      if (Emotes.key.matchesKey(input)) {
         return true;
      } else if (GeekedClient.menuKey.matchesKey(input)) {
         this.close();
         return true;
      } else {
         return super.keyPressed(input);
      }
   }

   public boolean mouseClicked(Click click, boolean doubled) {
      if (click.button() != 0) {
         return false;
      } else {
         this.hover(click.x(), click.y());
         this.commit();
         return true;
      }
   }

   private void hover(double mx, double my) {
      int next = this.pick(mx, my);
      if (next != this.hovered) {
         this.hovered = next;
         if (next >= 0) {
            Emotes.selected = next;
            GeekedSounds.click();
            Emotes.play(this.client, true);
         } else {
            Emotes.stop(this.client);
         }
      }
   }

   public void close() {
      Emotes.stop(this.client);
      this.client.setScreen(this.parent);
   }

   public boolean shouldPause() {
      return false;
   }

   public void renderBackground(DrawContext context, int mx, int my, float delta) {
   }

   public void render(DrawContext context, int mx, int my, float delta) {
      this.hover(mx, my);
      long now = System.nanoTime();
      float dt = (float)(now - this.last) / 1.0E9F;
      this.last = now;
      float open = GeekedGfx.easeOutBack(Math.min(1.0F, (float)(now - this.opened) / 2.2E8F));
      float time = (float)(now - this.opened) / 1.0E9F;
      float cx = this.width / 2.0F;
      float cy = this.height / 2.0F;
      float outer = 100.0F * open;
      float inner = outer * 0.58F;
      float zoom = this.zoom();
      context.getMatrices().pushMatrix();
      context.getMatrices().translate(cx, cy);
      context.getMatrices().scale(zoom, zoom);
      context.getMatrices().translate(-cx, -cy);
      LiquidGlass.wheel(context,cx,cy,outer,-1,LiquidGlass.enabled()?.78f:.96f);

      for (int i = 0; i < N; i++) {
         this.grow[i] = this.grow[i] + ((i == this.hovered ? 1 : 0) - this.grow[i]) * (1.0F - (float)Math.exp(-14.0F * dt));
         int alpha = (int)(230.0F * this.grow[i]);
         if (alpha > 4) {
            LiquidGlass.wheel(context,cx,cy,outer,i,alpha/255f);
         }
      }

      for (int ix = 0; ix < N; ix++) {
         double a = (Math.PI * 2) * ix / N - (Math.PI / 2);
         double edge = a + Math.PI / N;
         float mid = (outer + inner) / 2.0F;
         float half = (outer - inner) / 2.0F;
         GeekedGfx.line(context, cx + (float)Math.cos(edge) * mid, cy + (float)Math.sin(edge) * mid, half * 2.0F, 1.0F, (float)edge, -12107688);
         figure(context, ix, cx + (float)Math.cos(a) * mid, cy + (float)Math.sin(a) * mid, time);
      }

      String name = this.hovered < 0 ? "Release to cancel" : (Emotes.active() ? Emotes.NAMES[this.hovered] : "Stand still");
      if(LiquidGlass.enabled())LiquidGlass.panel(context,cx-47,cy+105,94,18,9,0xee131329);
      this.label(context, name, cx, cy + 100.0F + 14.0F);
      context.getMatrices().popMatrix();
   }

   private void label(DrawContext context, String value, float x, float y) {
      int sharp = Math.max(1, Math.min(6, Math.round(this.unit())));
      Text text = Text.literal(value)
         .setStyle(Style.EMPTY.withFont(new Font(Identifier.of("geeked", "ui_" + sharp))));
      GeekedUi.text(context, text, x - GeekedGfx.width(this.textRenderer, text) / 2.0F, y, -1);
   }

   private static void limb(DrawContext context, float x, float y, float length, double angle) {
      GeekedGfx.line(context, x + (float)Math.cos(angle) * length / 2.0F, y + (float)Math.sin(angle) * length / 2.0F, length, 2.0F, (float)angle, -1);
   }

   private static void figure(DrawContext context, int emote, float x, float y, float time) {
      float s = (float)Math.sin(time * 6.0F);
      double left = 2.0;
      double right = 1.14;
      double legLeft = 1.9;
      double legRight = 1.24;
      float squash = 1.0F;
      switch (emote) {
         case 0:
            right = -0.9 + 0.45 * s;
            break;
         case 1:
            left = -2.3 + s;
            right = -0.8 + s;
            legLeft = 2.2 + s;
            legRight = 0.9 + s;
            break;
         case 2:
            left = -1.9;
            right = 1.0 + 0.3 * s;
            legLeft = 1.9 + 0.7 * Math.max(0.0F, s);
            legRight = 1.24 - 0.7 * Math.max(0.0F, -s);
            break;
         case 3:
            double step = time * Math.PI * 2.0 / 0.7625;
            double swing = Math.cos(step);
            double lift = Math.sin(step);
            double spread = 0.65 - 0.53 * swing;
            double goggles = Math.pow(Math.max(0.0, Math.cos(step * 0.5 - 1.65)), 3.0);
            left = Math.PI / 2 + spread + 1.55 * goggles;
            right = Math.PI - left;
            y -= 1.7F * (float)(lift * lift);
            x += 1.4F * (float)lift;
            legLeft = 1.76 + 0.86 * Math.max(0, -lift);
            legRight = 1.38 - 0.86 * Math.max(0, lift);
            break;
         case 4:
            left = Math.PI;
            right = 0.0;
            squash = (float)Math.abs(Math.cos(time * 4.0F));
            break;
         case 5:
            y -= Math.abs(s) * 4.0F;
            left = Math.PI + 1.0 * Math.abs(s);
            right = -1.0 * Math.abs(s);
            break;
         case 6:
         default:
            y += Math.abs(s) * 2.0F;
            left = 0.6;
            right = -0.5 + 0.3 * s;
            break;
         case 7:
            left = 2.5 + 0.45 * s;
            right = 0.64 + 0.45 * s;
      }

      GeekedGfx.circle(context, x, y - 9.0F, 3.5F, -1);
      limb(context, x, y - 6.0F, 10.0F, Math.PI / 2);
      limb(context, x, y - 4.0F, 9.0F * Math.max(0.3F, squash), left);
      limb(context, x, y - 4.0F, 9.0F * Math.max(0.3F, squash), right);
      limb(context, x, y + 4.0F, 9.0F, legLeft);
      limb(context, x, y + 4.0F, 9.0F, legRight);
   }
}
