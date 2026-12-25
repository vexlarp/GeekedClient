package org.geek.geeked.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;
import org.geek.geeked.client.MenuConfig;
import org.geek.geeked.client.gui.LiquidGlass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replace just the widget backgrounds already themed by Geeked. */
@Mixin(DrawContext.class)
abstract class GlassWidgetMixin {
   @Inject(method="drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIIII)V",
           at=@At("HEAD"),cancellable=true)
   private void geeked$glassWidget(RenderPipeline pipeline, Identifier id,int x,int y,int w,int h,int color,CallbackInfo ci){
      if(!LiquidGlass.styled() || !id.getNamespace().equals("minecraft") || !id.getPath().startsWith("widget/"))return;
      float alpha=(color>>>24)/255f;
      DrawContext ctx=(DrawContext)(Object)this;
      switch(id.getPath()) {
         case "widget/button","widget/tab","widget/text_field","widget/scroller_background" ->
            LiquidGlass.panel(ctx,x,y,w,h,8,color);
         case "widget/button_disabled" -> LiquidGlass.panel(ctx,x,y,w,h,8,0x99000000);
         case "widget/button_highlighted","widget/tab_highlighted","widget/tab_selected","widget/tab_selected_highlighted","widget/scroller" ->
            LiquidGlass.bubble(ctx,x,y,w,h,MenuConfig.accentRgb,alpha,true);
         case "widget/text_field_highlighted" -> {
            LiquidGlass.panel(ctx,x,y,w,h,8,color);
            if(org.geek.geeked.client.gui.OutlineLook.on())org.geek.geeked.client.gui.OutlineLook.focus(ctx,x,y,w,h);
            else org.geek.geeked.client.GeekedGfx.roundedRing(ctx,x,y,w,h,Math.min(15,h*.34f),.7f,0xddffffff,0x779c90ed);
         }
         default -> {return;}
      }
      ci.cancel();
   }
}
