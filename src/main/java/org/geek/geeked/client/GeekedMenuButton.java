package org.geek.geeked.client;

import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.input.AbstractInput;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.PressableWidget;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;

public class GeekedMenuButton extends PressableWidget {
   private final Runnable action;
   private final boolean primary;
   private final long startNanos;
   private final float delayMillis;
   private final Text plain;
   private float hover;
   private boolean wasHovered;
   private float visualOffset;
   private long lastNanos = System.nanoTime();

   public GeekedMenuButton(int x, int y, int width, int height, Text label, boolean primary, long startNanos, long delayMillis, Runnable action) {
      super(x, y, width, height, label);
      this.plain = label;
      this.action = action;
      this.primary = primary;
      this.startNanos = startNanos;
      this.delayMillis = (float)delayMillis;
   }

   public void setVisualOffset(float offset) {
      this.visualOffset = offset;
   }

   public void playDownSound(SoundManager soundManager) {
      GeekedSounds.click();
   }

   public void onPress(AbstractInput input) {
      this.action.run();
   }

   protected void drawIcon(DrawContext context, int mouseX, int mouseY, float delta) {
      long now = System.nanoTime();
      float dt = Math.min(0.1F, (float)(now - this.lastNanos) / 1.0E9F);
      this.lastNanos = now;
      float target = !this.isHovered() && !this.isFocused() ? 0.0F : 1.0F;
      if (this.isHovered() && !this.wasHovered && this.active) {
         GeekedSounds.hover();
      }

      this.wasHovered = this.isHovered();
      this.hover = this.hover + (target - this.hover) * (1.0F - (float)Math.exp(-dt * 14.0F));
      float e = GeekedGfx.clamp((GeekedGfx.millisSince(this.startNanos) - this.delayMillis) / 700.0F);
      this.active = e >= 0.9F;
      if (!(e <= 0.004F)) {
         float alpha = GeekedGfx.easeOut(e / 0.5F);
         float scale = 0.8F + 0.2F * GeekedGfx.easeOutBack(e);
         float grow = this.hover * 2.5F;
         float w = this.getWidth() + grow * 2.0F;
         float h = this.getHeight() + grow * 0.6F;
         float x = this.getX() + this.visualOffset - grow;
         float y = this.getY() + (1.0F - GeekedGfx.easeOut(e)) * 12.0F - grow * 0.3F;
         float cx = x + w / 2.0F;
         float cy = y + h / 2.0F;
         float radius = h / 2.0F;
         Text label = GeekedGfx.ui(this.plain);
         TextRenderer renderer = MinecraftClient.getInstance().textRenderer;
         context.getMatrices().pushMatrix();
         context.getMatrices().translate(cx, cy);
         context.getMatrices().scale(scale, scale);
         context.getMatrices().translate(-cx, -cy);
         float glowStrength = (this.primary ? 0.38F : 0.0F) + this.hover * (this.primary ? 0.62F : 0.9F);
         GeekedGfx.glowEllipse(context, x - 26.0F, y - 20.0F, w + 52.0F, h + 40.0F, 9133302, alpha * glowStrength * 0.5F);
         if (org.geek.geeked.client.gui.LiquidGlass.enabled()) {
            int tint=this.primary?MenuConfig.accentRgb:GeekedGfx.blend(0xff656086,0xffeeeaff,hover);
            org.geek.geeked.client.gui.LiquidGlass.bubble(context,x,y,w,h,tint,alpha,this.primary);
         } else if (this.primary) {
            int fill = GeekedGfx.blend(-8635667, -6196481, this.hover);
            GeekedGfx.roundedRect(context, x, y, w, h, radius, GeekedGfx.withAlpha(fill, alpha));
         } else {
            int border = GeekedGfx.blend(-13753275, -6128385, this.hover);
            int fill = GeekedGfx.blend(-15856874, -14740936, this.hover);
            GeekedGfx.roundedRect(context, x, y, w, h, radius, GeekedGfx.withAlpha(border, alpha));
            GeekedGfx.roundedRect(context, x + 1.0F, y + 1.0F, w - 2.0F, h - 2.0F, radius - 1.0F, GeekedGfx.withAlpha(fill, alpha));
         }

         int textColor = this.primary ? -1 : GeekedGfx.blend(-4607540, -1, this.hover);
         float textWidth = GeekedGfx.width(renderer, label);
         float textX = cx - textWidth / 2.0F - this.hover * 3.0F;
         float textY = GeekedGfx.textY(cy, 7.0F);
         GeekedGfx.drawTextF(context, renderer, label, textX, textY, GeekedGfx.withAlpha(textColor, alpha));
         if (this.hover > 0.05F) {
            float chevronX = textX + textWidth + 8.0F + this.hover * 2.0F;
            int chevron = GeekedGfx.withAlpha(textColor, alpha * this.hover);
            GeekedGfx.line(context, chevronX, cy - 1.5F, 4.4F, 1.1F, (float) (Math.PI / 4), chevron);
            GeekedGfx.line(context, chevronX, cy + 1.5F, 4.4F, 1.1F, (float) (-Math.PI / 4), chevron);
         }

         context.getMatrices().popMatrix();
      }
   }

   protected void appendClickableNarrations(NarrationMessageBuilder builder) {
      this.appendDefaultNarrations(builder);
   }
}
