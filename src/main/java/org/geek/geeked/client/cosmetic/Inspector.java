package org.geek.geeked.client.cosmetic;

import org.geek.geeked.client.gui.UiScale;
import net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.SpecialGuiElementRenderer;
import net.minecraft.client.gui.render.state.special.SpecialGuiElementRenderState;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.geek.geeked.client.halo.HaloConfig;
import org.geek.geeked.client.relic.RelicConfig;

/** A native GUI render target with its own depth buffer, also available at the title screen. */
public final class Inspector extends SpecialGuiElementRenderer<Inspector.State> {
   record State(int x1, int y1, int x2, int y2, float scale, boolean relic, boolean blade,
                float yaw, float pitch, ScreenRect bounds) implements SpecialGuiElementRenderState {
      public ScreenRect scissorArea() { return bounds; }
   }

   private final Mesh mesh = new Mesh();

   private Inspector(VertexConsumerProvider.Immediate consumers) {
      super(consumers);
   }

   public static void register() {
      SpecialGuiElementRegistry.register(ctx -> new Inspector(ctx.vertexConsumers()));
   }

   public static void add(DrawContext ctx, int x, int y, int w, int h, boolean relic, float yaw, float pitch) {
      double extent = relic ? (RelicConfig.style == 0 ? 1.65 : 1.46) :
            (HaloConfig.haloStyle == 4 ? 1.97 : HaloConfig.haloStyle == 3 ? 1.64 : 1.45);
      float scale = (float)(Math.min(w,h) / (extent*2));
      submit(ctx,x,y,w,h,scale,relic,false,yaw,pitch);
   }

   public static void blade(DrawContext ctx,int x,int y,int w,int h,float tilt,float yaw) {
      submit(ctx,x,y,w,h,Math.min(w,h)/238f,false,true,tilt,yaw);
   }

   private static void submit(DrawContext ctx,int x,int y,int w,int h,float scale,boolean relic,boolean blade,float yaw,float pitch) {
      int l=UiScale.nativeX(ctx,x), t=UiScale.nativeY(ctx,y);
      int r=UiScale.nativeX(ctx,x+w), b=UiScale.nativeY(ctx,y+h);
      if(r<=l || b<=t)return;
      ctx.state.addSpecialElement(new State(l,t,r,b,scale*ctx.getMatrices().m00(),relic,blade,yaw,pitch,new ScreenRect(l,t,r-l,b-t)));
   }

   @Override public Class<State> getElementClass() { return State.class; }
   @Override protected String getName() { return "Geeked cosmetic"; }
   @Override protected float getYOffset(int height, int scale) { return height*.5f; }

   @Override
   protected void render(State state, MatrixStack matrices) {
      if(state.blade) {
         org.geek.geeked.client.inspect.BladeModels.preview(matrices,vertexConsumers,state.yaw,state.pitch);
         return;
      }
      CosmeticRenderer.inspect(mesh,matrices.peek(),vertexConsumers,state.relic,state.yaw,state.pitch);
   }
}
