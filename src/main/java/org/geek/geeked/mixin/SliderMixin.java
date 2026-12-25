package org.geek.geeked.mixin;

import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import org.geek.geeked.client.GeekedGfx;
import org.geek.geeked.client.gui.LiquidGlass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin({SliderWidget.class})
public abstract class SliderMixin extends ClickableWidget {
   @Shadow
   protected double value;
   @Unique
   private double geeked$shown = -1.0;
   @Unique
   private float geeked$hover;
   @Unique
   private long geeked$last;

   private SliderMixin(int x, int y, int w, int h, Text message) {
      super(x, y, w, h, message);
   }

   @Inject(
      method = {"renderWidget"},
      at = {@At("HEAD")},
      cancellable = true
   )
   private void geeked$render(DrawContext context, int mx, int my, float delta, CallbackInfo ci) {
      long now = System.nanoTime();
      float dt = Math.min(0.1F, (float)(now - this.geeked$last) / 1.0E9F);
      this.geeked$last = now;
      if (this.geeked$shown < 0.0) {
         this.geeked$shown = this.value;
      }

      this.geeked$shown = this.geeked$shown + (this.value - this.geeked$shown) * (1.0 - Math.exp(-18.0F * dt));
      this.geeked$hover = this.geeked$hover + ((this.isSelected() ? 1 : 0) - this.geeked$hover) * (1.0F - (float)Math.exp(-12.0F * dt));
      float x = this.getX();
      float y = this.getY();
      float w = this.getWidth();
      float h = this.getHeight();
      float knob = x + h / 2.0F + (float)this.geeked$shown * (w - h);
      LiquidGlass.panel(context,x,y,w,h,h*.5f,-870638558);
      if(org.geek.geeked.client.gui.OutlineLook.on())org.geek.geeked.client.gui.OutlineLook.fillBar(context,x,y,knob-x+h/2,h,this.active?1:.4f);
      else if(LiquidGlass.styled())LiquidGlass.bubble(context,x,y,knob-x+h/2,h,org.geek.geeked.client.MenuConfig.accentRgb,this.active?1:.4f,true);
      else GeekedGfx.roundedRect(context, x, y, knob - x + h / 2.0F, h, h / 2.0F, this.active ? -10798168 : -12107688);
      // Darken the thumb as it approaches the label so white letters remain visible.
      float radius = h * 0.36F + 1.5F * this.geeked$hover;
      float halfLabel = MinecraftClient.getInstance().textRenderer.getWidth(this.getMessage()) * 0.5F;
      float clearance = Math.abs(knob - (x + w * 0.5F)) - radius - halfLabel;
      int thumb = GeekedGfx.blend(0xFF332153, 0xFFFFFFFF, (clearance - 2.0F) / 5.0F);
      GeekedGfx.circle(context, knob, y + h / 2.0F, radius, thumb);
      this.drawTextWithMargin(context.getHoverListener(this, DrawContext.HoverType.NONE), this.getMessage(), 2);
      ci.cancel();
   }
}
