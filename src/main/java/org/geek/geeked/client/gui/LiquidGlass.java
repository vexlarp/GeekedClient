package org.geek.geeked.client.gui;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.util.Identifier;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.GeekedGfx;

/** Backdrop refraction and glossy controls. Text is submitted separately after the lens. */
public final class LiquidGlass {
   private static final Identifier SHADER = Identifier.of("geeked", "core/liquid_glass");
   private static final Identifier SCENE = Identifier.of("geeked", "glass_scene");
   private static final Identifier GLOW = Identifier.of("geeked", "textures/gui/glow.png");
   private static final RenderPipeline WINDOW = pipeline("window", 0);
   private static final RenderPipeline WORLD = pipeline("world", 1);
   private static final RenderPipeline ROW = pipeline("row", 2);
   private static final RenderPipeline BUTTON = pipeline("button", 3);
   private static final RenderPipeline TILE = pipeline("tile", 4);
   private static final RenderPipeline FIELD = pipeline("field", 5);
   private static final RenderPipeline HUE = pipeline("hue", 6);
   private static final RenderPipeline HUD = pipeline("hud",7);
   private static final RenderPipeline WHEEL=pipeline("wheel",8);
   private static final RenderPipeline GLASS_WHEEL=pipeline("glass_wheel",9);
   private static final RenderPipeline ARC=pipeline("arc",10);
   private static final RenderPipeline MUSIC=pipeline("music",11);
   private static Backdrop backdrop;
   private static long nextSample;

   private LiquidGlass() {}

   public static boolean enabled() { return GeekedConfig.theme == 2; }
   /** Styles that draw their own windows and controls here: Liquid Glass and Outline. */
   public static boolean styled() { return enabled() || OutlineLook.on(); }

   private static RenderPipeline pipeline(String name, int style) {
      return RenderPipelines.register(RenderPipeline.builder(RenderPipelines.POSITION_TEX_COLOR_SNIPPET)
         .withLocation(Identifier.of("geeked", "pipeline/glass_" + name))
         .withShaderDefine("GLASS_STYLE", style)
         .withShaderDefine("WHEEL_COUNT",org.geek.geeked.client.Emotes.NAMES.length)
         .withVertexShader(SHADER).withFragmentShader(SHADER).build());
   }

   private static final class Backdrop extends AbstractTexture {
      Backdrop(GpuTexture source) {
         var device = RenderSystem.getDevice();
         this.glTexture = device.createTexture("Geeked glass backdrop",
            GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
            source.getFormat(), source.getWidth(0), source.getHeight(0), 1, 1);
         this.glTextureView = device.createTextureView(glTexture);
         this.sampler = RenderSystem.getSamplerCache().get(FilterMode.LINEAR);
      }

      boolean matches(GpuTexture source) {
         return glTexture != null && !glTexture.isClosed() && glTexture.getFormat() == source.getFormat()
            && glTexture.getWidth(0) == source.getWidth(0) && glTexture.getHeight(0) == source.getHeight(0);
      }
   }

   private static boolean capture() {
      var client = MinecraftClient.getInstance();
      if (client.world == null) return false;
      GpuTexture source = client.getFramebuffer().getColorAttachment();
      if (source == null || source.isClosed() || (source.usage() & GpuTexture.USAGE_COPY_SRC) == 0) return false;
      if (backdrop == null || !backdrop.matches(source)) {
         backdrop = new Backdrop(source);
         client.getTextureManager().registerTexture(SCENE, backdrop);
         nextSample=0;
      }
      // Only the defocused world updates at 30Hz. The glass, content and input run at full speed.
      long now=System.nanoTime();
      if(now<nextSample)return true;
      nextSample=now+33_333_333L;
      RenderSystem.getDevice().createCommandEncoder().copyTextureToTexture(source, backdrop.getGlTexture(),
         0, 0, 0, 0, 0, source.getWidth(0), source.getHeight(0));
      return true;
   }

   public static void release() {
      if (backdrop != null) {
         MinecraftClient.getInstance().getTextureManager().destroyTexture(SCENE);
         backdrop = null;
      }
   }

   public static void window(DrawContext ctx, int x, int y, int w, int h, int accent, float alpha, boolean captureScene) {
      if (OutlineLook.on()) {
         OutlineLook.window(ctx,x,y,w,h,alpha);
         return;
      }
      boolean world = captureScene && !GeekedConfig.streamMode && capture();
      draw(ctx, world ? WORLD : WINDOW, world ? SCENE : GLOW, x,y,w,h,accent,alpha);
   }

   public static void bubble(DrawContext ctx, float x, float y, float w, float h, int tint, float alpha, boolean active) {
      if (OutlineLook.on()) {
         OutlineLook.control(ctx,x,y,w,h,tint,alpha,active);
         return;
      }
      draw(ctx, active ? BUTTON : ROW, GLOW, x,y,w,h,tint,alpha);
   }

   /** HUD glass has its own highlights, with no scene copy or full-screen post effect. */
   public static void panel(DrawContext ctx,float x,float y,float w,float h,float radius,int color) {
      if(OutlineLook.on()) {
         OutlineLook.panel(ctx,x,y,w,h,radius,OutlineLook.accent(),(color>>>24)/255f);
      }else if(enabled()) {
         draw(ctx,HUD,GLOW,x,y,w,h,org.geek.geeked.client.MenuConfig.accentRgb,(color>>>24)/255f);
      }else GeekedGfx.roundedRect(ctx,x,y,w,h,GeekedConfig.theme==1?2:radius,color);
   }

   /** The music card has a fixed design width. The shader scales the radius along with the content. */
   public static void music(DrawContext ctx,int w,int h,int accent,float opacity) {
      draw(ctx,MUSIC,GLOW,0,0,w,h,accent,opacity);
   }

   static void wheel(DrawContext ctx,float cx,float cy,float radius,int slot,float opacity) {
      if(radius<1)return;
      var m=ctx.getMatrices();
      m.pushMatrix();
      m.translate(cx,cy);
      m.scale(radius/100f,radius/100f);
      if(slot>=0)m.rotate((float)(slot*Math.PI*2/org.geek.geeked.client.Emotes.NAMES.length));
      var pipeline=slot>=0?ARC:enabled()?GLASS_WHEEL:WHEEL;
      int tint=slot>=0?org.geek.geeked.client.GeekedTheme.button(org.geek.geeked.client.MenuConfig.accentRgb):
         enabled()?org.geek.geeked.client.MenuConfig.accentRgb:GeekedConfig.theme==1?0x0b0b0e:0x211d30;
      draw(ctx,pipeline,GLOW,-100,-100,200,200,tint,opacity);
      m.popMatrix();
   }

   static void tile(DrawContext ctx, int x,int y,int w,int h,float hover,float alpha) {
      if (OutlineLook.on()) {
         OutlineLook.control(ctx,x,y,w,h,GeekedGfx.blend(0xff918cc8,-1,hover),alpha,false);
         return;
      }
      draw(ctx,TILE,GLOW,x,y,w,h,GeekedGfx.blend(0xff918cc8,-1,hover),alpha);
   }

   static void palette(DrawContext ctx,int x,int y,int w,int h,int hue) {
      draw(ctx,FIELD,GLOW,x,y,w,h,hue,1);
      draw(ctx,HUE,GLOW,x,y+h+7,w,9,-1,1);
   }

   private static void draw(DrawContext ctx, RenderPipeline pipeline, Identifier texture,
                            float x,float y,float w,float h,int tint,float alpha) {
      if (alpha <= 0 || w < 1 || h < 1) return;
      var matrices = ctx.getMatrices();
      matrices.pushMatrix();
      matrices.translate(x, y);
      ctx.drawTexture(pipeline, texture, 0, 0, 0, 0, Math.round(w), Math.round(h), 1, 1, 1, 1,
         GeekedGfx.withAlpha(0xff000000 | tint, alpha));
      matrices.popMatrix();
   }
}
