package org.geek.geeked.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.render.state.SimpleGuiElementRenderState;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.TextureSetup;
import net.minecraft.util.Identifier;
import org.joml.Matrix3x2f;

/** One batched quad per shape, including gradient outlines. No per-pixel CPU geometry. */
record RoundQuad(Matrix3x2f pose, float x, float y, float endX, float endY, float u, float v,
                 int top, int bottom, ScreenRect scissorArea, ScreenRect bounds) implements SimpleGuiElementRenderState {
   private static final Identifier ID=Identifier.of("geeked","core/rounded");
   private static final RenderPipeline SHAPE=RenderPipelines.register(RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
      .withLocation(Identifier.of("geeked","pipeline/rounded"))
      .withVertexShader(ID).withFragmentShader(ID)
      .withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR,VertexFormat.DrawMode.QUADS).build());

   static void add(DrawContext ctx,float x,float y,float w,float h,float r,float stroke,int top,int bottom) {
      if (!(w>0 && h>0) || ((top|bottom)>>>24)==0) return;
      var pose=ctx.getMatrices();
      int x1=(int)Math.floor(x),y1=(int)Math.floor(y);
      var bounds=new ScreenRect(x1,y1,(int)Math.ceil(x+w)-x1,(int)Math.ceil(y+h)-y1).transformEachVertex(pose);
      var clip=ctx.scissorStack.peekLast();
      if(clip!=null) bounds=bounds.intersection(clip);
      if(bounds==null)return;
      float half=Math.min(w,h)*.5f;
      // The sign selects the corner. Magnitudes encode ratios so HUD scaling stays sharp.
      ctx.state.addSimpleElement(new RoundQuad(new Matrix3x2f(pose),x,y,x+w,y+h,
          1+Math.clamp(r/half,0,1),1+stroke/half,top,bottom,clip,bounds));
   }

   public RenderPipeline pipeline(){return SHAPE;}
   public TextureSetup textureSetup(){return TextureSetup.empty();}
   public void setupVertices(VertexConsumer out) {
      out.vertex(pose,x,y).texture(-u,-v).color(top);
      out.vertex(pose,x,endY).texture(-u,v).color(bottom);
      out.vertex(pose,endX,endY).texture(u,v).color(bottom);
      out.vertex(pose,endX,y).texture(u,-v).color(top);
   }
}
