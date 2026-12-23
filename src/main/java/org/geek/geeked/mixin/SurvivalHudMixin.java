package org.geek.geeked.mixin;

import org.geek.geeked.client.gui.UiScale;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.gui.hud.bar.Bar;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.geek.geeked.client.clean.SurvivalHud;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InGameHud.class)
public abstract class SurvivalHudMixin {
   @Shadow private PlayerEntity getCameraPlayer(){throw new AssertionError();}
   @Shadow private LivingEntity getRiddenEntity(){throw new AssertionError();}
   @Shadow private void renderAirBubbles(DrawContext ctx,PlayerEntity player,int hearts,int top,int right){throw new AssertionError();}
   @Shadow private void renderHotbarItem(DrawContext ctx,int x,int y,RenderTickCounter tick,PlayerEntity p,ItemStack stack,int seed){throw new AssertionError();}

   @Inject(method="renderHotbar",at=@At("HEAD"),cancellable=true)
   private void geeked$hotbar(DrawContext ctx,RenderTickCounter tick,CallbackInfo ci){
      PlayerEntity p=getCameraPlayer();
      if(p==null)return;
      ci.cancel();
      UiScale.push(ctx);
      try {
         int cx=UiScale.width()/2, y=UiScale.height()-25;
         SurvivalHud.hotbar(ctx,p,cx,y);
         // Preserve game and mod item renderers, cooldowns, stack counts and pickup animations.
         for(int i=0;i<9;i++){
            var item=p.getInventory().getStack(i);
            if(!item.isEmpty())renderHotbarItem(ctx,cx+(i-4)*21-8,y,tick,p,item,i+1);
         }
         if(!p.getOffHandStack().isEmpty())
            renderHotbarItem(ctx,cx+SurvivalHud.offhand(p)*115-8,y,tick,p,p.getOffHandStack(),10);
      } finally { ctx.getMatrices().popMatrix(); }
   }

   @Inject(method="renderStatusBars",at=@At("HEAD"),cancellable=true)
   private void geeked$status(DrawContext ctx,CallbackInfo ci){
      var p=getCameraPlayer();
      if(p==null)return;
      ci.cancel();
      UiScale.push(ctx);
      try { SurvivalHud.vitals(ctx,p); }
      finally { ctx.getMatrices().popMatrix(); }
      // Keep the original breath warning sound and timing.
      renderAirBubbles(ctx,p,0,ctx.getScaledWindowHeight()-60,ctx.getScaledWindowWidth()/2+90);
   }

   @WrapWithCondition(method="renderAirBubbles",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/DrawContext;drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIII)V"))
   private boolean geeked$air(DrawContext ctx,RenderPipeline pipeline,Identifier sprite,int x,int y,int w,int h){
      return false;
   }

   @Inject(method="renderMountHealth",at=@At("HEAD"),cancellable=true)
   private void geeked$mount(DrawContext ctx,CallbackInfo ci){
      var mount=getRiddenEntity();
      if(mount==null)return;
      ci.cancel();
      UiScale.push(ctx);
      try { SurvivalHud.mount(ctx,mount); }
      finally { ctx.getMatrices().popMatrix(); }
   }

   @WrapOperation(method="renderMainHud",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/hud/bar/Bar;renderBar(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V"))
   private void geeked$bar(Bar bar,DrawContext ctx,RenderTickCounter tick,Operation<Void> original){
      boolean rendered;
      UiScale.push(ctx);
      try { rendered=SurvivalHud.bar(ctx,bar); }
      finally { ctx.getMatrices().popMatrix(); }
      if(!rendered)original.call(bar,ctx,tick);
   }

   @WrapOperation(method="renderMainHud",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/hud/bar/Bar;renderAddons(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/render/RenderTickCounter;)V"))
   private void geeked$markers(Bar bar,DrawContext ctx,RenderTickCounter tick,Operation<Void> original) {
      if(!(bar instanceof net.minecraft.client.gui.hud.bar.LocatorBar)){original.call(bar,ctx,tick);return;}
      var m=ctx.getMatrices();
      UiScale.push(ctx);
      m.translate(UiScale.width()/2 - ctx.getScaledWindowWidth()/2, UiScale.height() - ctx.getScaledWindowHeight() - 8);
      try{original.call(bar,ctx,tick);}finally{m.popMatrix();}
   }

   @WrapOperation(method="renderMainHud",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/hud/bar/Bar;drawExperienceLevel(Lnet/minecraft/client/gui/DrawContext;Lnet/minecraft/client/font/TextRenderer;I)V"))
   private void geeked$level(DrawContext ctx,TextRenderer font,int level,Operation<Void> original){
      if(MinecraftClient.getInstance().player.isSpectator())original.call(ctx,font,level);
      else {
         UiScale.push(ctx);
         try { SurvivalHud.level(ctx,level); }
         finally { ctx.getMatrices().popMatrix(); }
      }
   }

   @WrapOperation(method="renderMainHud",at=@At(value="INVOKE",target="Lnet/minecraft/client/gui/hud/InGameHud;renderHeldItemTooltip(Lnet/minecraft/client/gui/DrawContext;)V"))
   private void geeked$itemName(InGameHud self,DrawContext ctx,Operation<Void> original){
      var m=ctx.getMatrices();
      UiScale.push(ctx);
      m.translate(UiScale.width()/2 - ctx.getScaledWindowWidth()/2, UiScale.height() - ctx.getScaledWindowHeight() - 22);
      try{original.call(self,ctx);}finally{m.popMatrix();}
   }
}
