package org.geek.geeked.client.gui;

import java.awt.Color;
import java.util.function.Consumer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.geek.geeked.client.GeekedGfx;

/** A colour editor that occupies the existing settings panel and keeps its live preview. */
final class InlineColorPicker {
   final String name;
   final TextFieldWidget hex;
   private final Consumer<Integer> apply;
   private final float[] hsv;
   private final boolean rainbow;
   private int x, y, w, h, rgb, dragging;
   private boolean syncing;
   private boolean expanded;

   InlineColorPicker(TextRenderer font, String name, int current, Consumer<Integer> apply, boolean rainbow) {
      this.name = name;
      this.apply = apply;
      this.rainbow = rainbow;
      rgb = current < 0 ? 0x8B5CF6 : current & 0xFFFFFF;
      hsv = Color.RGBtoHSB(rgb >> 16, rgb >> 8 & 255, rgb & 255, null);
      hex = new TextFieldWidget(font,0,0,64,18,Text.literal("Hex colour"));
      hex.setMaxLength(7);
      hex.setText(String.format("#%06X",rgb));
      hex.setChangedListener(value -> {
         if (syncing) return;
         String digits = value.startsWith("#") ? value.substring(1) : value;
         boolean valid = digits.matches("[0-9A-Fa-f]{6}");
         hex.setEditableColor(valid ? 0xFFF6F4FF : 0xFFFF9FAF);
         if (valid) {
            rgb = Integer.parseInt(digits,16);
            Color.RGBtoHSB(rgb >> 16, rgb >> 8 & 255, rgb & 255, hsv);
            apply.accept(rgb);
         }
      });
   }

   void layout(int left, int top, int width, int height) {
      dragging = 0;
      x = left + 10;
      y = top + 2;
      w = width - 98;
      h = height - 23;
      hex.setPosition(x+w+14,y+26);
   }

   void render(DrawContext ctx,int mx,int my,float delta) {
      LiquidGlass.palette(ctx,x,y,w,h,Color.HSBtoRGB(hsv[0],1,1));
      int px = x+Math.round(hsv[1]*(w-1));
      int py = y+Math.round((1-hsv[2])*(h-1));
      GeekedGfx.circle(ctx,px,py,4.5f,0x99000000);
      GeekedGfx.circle(ctx,px,py,3.8f,-1);
      ctx.fill(px-2,py-2,px+2,py+2,0xff000000|rgb);
      int hue = x+Math.round(hsv[0]*(w-1));
      GeekedGfx.circle(ctx,hue,y+h+11.5f,5.6f,0x80000000);
      GeekedGfx.circle(ctx,hue,y+h+11.5f,4.7f,-1);
      GeekedGfx.circle(ctx,hue,y+h+11.5f,3.4f,Color.HSBtoRGB(hsv[0],1,1));
      if (expanded) {
         if (rainbow) GeekedUi.chip(ctx,Math.max(x,hex.getX()-78),y-23,Math.min(w-76,48),"Rainbow",false);
         int sx = hex.getX()-15;
         ctx.fill(sx,y-21,sx+10,y-11,0xff000000|rgb);
         hex.render(ctx,mx,my,delta);
         return;
      }
      int right = hex.getX();
      ctx.fill(right,y,right+64,y+20,0xff000000|rgb);
      hex.render(ctx,mx,my,delta);
      if (rainbow) GeekedUi.chip(ctx,right,y+52,64,"Rainbow",false);
   }

   void expand(int x,int y,int width,int height) {
      this.x=x;
      this.y=y;
      this.w=width;
      this.h=height;
      this.expanded=true;
      hex.setWidth(56);
      hex.setPosition(x+width-56,y-25);
   }

   boolean click(Click click) {
      dragging = 0;
      if (click.button()!=0) return false;
      double mx = click.x(), my = click.y();
      boolean hitRainbow = expanded ? GeekedUi.inside(mx,my,Math.max(x,hex.getX()-78),y-23,Math.min(w-76,48),14) : GeekedUi.inside(mx,my,hex.getX(),y+52,64,14);
      if (rainbow && hitRainbow) {
         apply.accept(-1);
         return true;
      }
      if (GeekedUi.inside(mx,my,x,y,w,h)) dragging=1;
      else if (GeekedUi.inside(mx,my,x,y+h+5,w,14)) dragging=2;
      drag(click);
      return false;
   }

   boolean drag(Click click) {
      if (dragging==0 || click.button()!=0) return false;
      float f = GeekedGfx.clamp((float)(click.x()-x)/(w-1));
      if (dragging==1) {
         hsv[1]=f;
         hsv[2]=1-GeekedGfx.clamp((float)(click.y()-y)/(h-1));
      } else hsv[0]=f;
      rgb = Color.HSBtoRGB(hsv[0],hsv[1],hsv[2]) & 0xffffff;
      apply.accept(rgb);
      syncing=true;
      hex.setText(String.format("#%06X",rgb));
      hex.setEditableColor(0xFFF6F4FF);
      syncing=false;
      return true;
   }

   void release() { dragging=0; }
}
