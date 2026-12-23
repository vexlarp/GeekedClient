package org.geek.geeked.client.halo;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.geek.geeked.client.GeekedGfx;
import org.geek.geeked.client.GeekedSounds;
import org.geek.geeked.client.cosmetic.Inspector;
import org.geek.geeked.client.gui.GlassScreen;
import org.geek.geeked.client.relic.RelicConfig;

/** Shared style browser for halos, circles and floating relics. */
public abstract class CosmeticScreen extends GlassScreen {
   protected static final int RELICS = 3;
   private final PlayerPreview avatar = new PlayerPreview();
   private final int mode;
   private float yaw = 15, pitch;
   private boolean turning, inspect;

   protected CosmeticScreen(Screen parent, String name, int mode) {
      super(parent,name);
      this.mode = mode;
      this.pitch = mode == RELICS ? .15f : .45f;
   }

   @Override protected boolean preview() { return !(parent instanceof org.geek.geeked.client.gui.GeekedClickGui); }
   @Override protected String note() { return preview() ? "Drag to rotate" : ""; }

   private boolean detail() { return mode != 2 && (inspect || client.player == null); }
   private int top() { return Math.max(10,(uiHeight-390)/2); }
   private int bottom() { return uiHeight-top(); }

   private String style() {
      return switch (mode) {
         case RELICS -> RelicConfig.STYLES[RelicConfig.style];
         case 2 -> HaloConfig.CIRCLE_STYLES[HaloConfig.circleStyle];
         default -> HaloConfig.HALO_STYLES[HaloConfig.haloStyle];
      };
   }

   private void cycle(int step) {
      switch (mode) {
         case RELICS -> RelicConfig.style = Math.floorMod(RelicConfig.style+step,RelicConfig.STYLES.length);
         case 2 -> HaloConfig.circleStyle = Math.floorMod(HaloConfig.circleStyle+step,HaloConfig.CIRCLE_STYLES.length);
         default -> HaloConfig.haloStyle = Math.floorMod(HaloConfig.haloStyle+step,HaloConfig.HALO_STYLES.length);
      }
      GeekedSounds.click();
      save();
   }

   private void label(DrawContext ctx, String value, int cy, int maxWidth, int color) {
      Text t = GeekedGfx.fit(textRenderer,value,true,maxWidth);
      float x = (previewLeft()+previewRight()-GeekedGfx.width(textRenderer,t))*.5f;
      GeekedGfx.drawTextF(ctx,textRenderer,t,x,GeekedGfx.textY(cy,6),color);
   }

   @Override
   protected void renderUi(DrawContext ctx, int mx, int my, float delta) {
      super.renderUi(ctx,mx,my,delta);
      if (!preview()) return;
      int x = previewLeft(), y = top(), w = previewRight()-x, h = bottom()-y;
      if (w < 54 || h < 76) return;
      int choice = mode == RELICS ? RelicConfig.color : mode == 2 ? HaloConfig.circleColor : HaloConfig.haloColor;
      int tint = choice < 0 ? accent() : choice;
      org.geek.geeked.client.gui.LiquidGlass.panel(ctx,x,y,w,h,16,0xe90d0b1c);
      GeekedGfx.glowEllipse(ctx,x+3,y+12,w-6,h-24,tint,.16f);
      GeekedGfx.roundedRing(ctx,x,y,w,h,16,1,0x88000000|tint,0x28ffffff);
      label(ctx,style(),y+19,w-54,-1);
      for (int side=-1; side<=1; side+=2) {
         int cx = side<0 ? x+17 : x+w-17;
         boolean hover = Math.abs(mx-cx)<11 && Math.abs(my-y-19)<11;
         GeekedGfx.circle(ctx,cx,y+19,9,hover ? 0x55ffffff : 0x1fffffff);
         GeekedGfx.triangle(ctx,cx+side*.5f,y+19,4,7,side,0xffeeeafc);
      }
      if (detail()) {
         Inspector.add(ctx,x+3,y+32,w-6,h-64,mode==RELICS,(float)Math.toRadians(yaw),pitch);
      } else if (client.player != null) {
         avatar.render(ctx,x+3,y+32,x+w-3,y+h-32,yaw,mode==0 || mode==1,mode==0 || mode==2,mode==RELICS);
      } else {
         label(ctx,"Join a world",y+h/2,w-12,0xffd5cfe3);
      }
      if (mode != 2 && client.player != null) {
         int bw = Math.min(100,w-12);
         boolean over = Math.abs(mx-x-w/2)<=bw/2 && Math.abs(my-bottom()+18)<=10;
         GeekedGfx.roundedRect(ctx,x+(w-bw)/2,bottom()-28,bw,20,10,over ? 0x50ffffff : 0x21ffffff);
         label(ctx,inspect ? "On player" : "Inspect",bottom()-18,bw-6,-1);
      } else if (mode != 2) {
         label(ctx,"Close-up",bottom()-18,w-12,0xffc2bad4);
      }
   }

   @Override
   protected boolean clickUi(Click click, boolean doubled) {
      if (!preview()) return super.clickUi(click,doubled);
      double x = click.x(), y = click.y();
      if (click.button()!=0 || x<previewLeft() || x>previewRight() || y<top() || y>bottom()) {
         return super.clickUi(click,doubled);
      }
      if (Math.abs(y-top()-19)<=11 && (x<=previewLeft()+28 || x>=previewRight()-28)) {
         cycle(x<=previewLeft()+28 ? -1 : 1);
      } else if (mode!=2 && client.player!=null && Math.abs(y-bottom()+18)<=10 &&
               Math.abs(2*x-previewLeft()-previewRight())<=Math.min(100,previewRight()-previewLeft()-12)) {
         inspect = !inspect;
         GeekedSounds.click();
      } else {
         turning = true;
      }
      return true;
   }

   @Override
   protected boolean dragUi(Click click, double dx, double dy) {
      if (!turning) return super.dragUi(click,dx,dy);
      yaw += (float)dx*(detail() ? 1.15f : -1.5f);
      if (detail()) pitch = Math.clamp(pitch+(float)dy*.012f,-1.45f,1.45f);
      return true;
   }

   @Override
   protected boolean releaseUi(Click click) {
      turning = false;
      return super.releaseUi(click);
   }
}
