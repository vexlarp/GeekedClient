package org.geek.geeked.client.halo;

import org.geek.geeked.client.gui.UiScale;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.cosmetic.CosmeticRenderer;
import org.geek.geeked.client.relic.RelicConfig;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.entity.EntityPose;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import org.joml.Quaternionf;
import org.joml.Vector3f;

public final class PlayerPreview {
   private static final float TILT=.19f;
   private final long start=System.nanoTime();
   private long previous=start;
   private final Avatar avatar=new Avatar();
   private java.util.function.Supplier<net.minecraft.entity.player.SkinTextures> skin;

   /** Owned by the GUI. Never change the render state of the player in the world. */
   public static final class Avatar extends PlayerEntityRenderState {
      public boolean wings;
      public double flap;
      boolean halo, relics;
      float ringAge;
      double jump;

      private Avatar(){
         entityType=net.minecraft.entity.EntityType.PLAYER;
         id=Integer.MIN_VALUE+1;
         width=.6f; height=1.8f; standingEyeHeight=1.62f;
         baseScale=ageScale=limbAmplitudeInverse=1;
         pose=EntityPose.STANDING;
         hatVisible=jacketVisible=leftPantsLegVisible=rightPantsLegVisible=leftSleeveVisible=rightSleeveVisible=true;
         light=15728880;
         shadowRadius=-1;
         mainArm=preferredArm=net.minecraft.util.Arm.RIGHT;
         activeHand=net.minecraft.util.Hand.MAIN_HAND;
      }
   }

   void render(DrawContext ctx,int x,int y,int right,int bottom,float yaw,boolean halo,boolean circles,boolean relics) {
      draw(ctx,x,y,right,bottom,yaw,GeekedConfig.wings,
            halo&&HaloConfig.halo,circles&&HaloConfig.circles,relics&&RelicConfig.relics);
   }

   public void draw(DrawContext ctx,int x,int y,int right,int bottom,float yaw,boolean wings,boolean halo,boolean circles,boolean relics) {
      if(right-x<12 || bottom-y<12)return;
      var client=MinecraftClient.getInstance();
      if(client.player!=null) avatar.skinTextures=client.player.getSkin();
      else {
         if(skin==null)skin=client.getSkinProvider().supplySkinTextures(client.getGameProfile(),false);
         avatar.skinTextures=skin.get();
      }
      long now=System.nanoTime();
      double time=(now-start)*1e-9;
      avatar.flap+=Math.min(.1,(now-previous)*1e-9)*20*Math.PI/13*GeekedConfig.wingSpeed;
      previous=now;
      avatar.age=(float)(time*20);
      avatar.bodyYaw=180+yaw;
      avatar.wings=wings;
      avatar.halo=halo;
      avatar.relics=relics;
      double reach=halo?Math.max(.69,HaloConfig.size*.64):.69;
      if(circles) reach=Math.max(reach,HaloConfig.radius+.18);
      if(relics) reach=Math.max(reach,RelicConfig.radius+.28*RelicConfig.size);
      double top=halo?1.84+.42*HaloConfig.height+.37*HaloConfig.size:1.97;
      if(relics) top=Math.max(top,RelicConfig.height+.32+.26*RelicConfig.size);
      if(wings){
         double span=GeekedConfig.wingSize;
         reach=Math.max(reach,.16+1.6*span);
         top=Math.max(top,1.35+1.13*span+(GeekedConfig.wingHeight-1)*.5);
      }
      double below=(circles||relics?reach:.43)*Math.sin(TILT)+.06;
      double above=top+(circles?1.25:0)+(relics?reach:.52)*Math.sin(TILT);
      float ppb=(float)Math.min((right-x-6)/(reach*2),(bottom-y-6)/(below+above));
      double since=time%Math.max(1.4,HaloConfig.duration+.5);
      double air=circles&&since<.6?since/.6:0;
      avatar.jump=5*air*(1-air);
      avatar.ringAge=circles?(float)(since/HaloConfig.duration):-1;
      Quaternionf camera=new Quaternionf().rotateX(-TILT);
      Quaternionf rotation=new Quaternionf().rotateZ((float)Math.PI).mul(camera);
      Vector3f offset=new Vector3f(0,(float)((above-below)*.5-avatar.jump),0);
      ctx.enableScissor(x,y,right,bottom);
      ctx.addEntity(avatar,ppb * ctx.getMatrices().m00(),offset,rotation,camera,
         UiScale.nativeX(ctx,x), UiScale.nativeY(ctx,y), UiScale.nativeX(ctx,right), UiScale.nativeY(ctx,bottom));
      ctx.disableScissor();
   }

   static final class Layer extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
      Layer(PlayerEntityRenderer<?> renderer) {
         super(renderer);
      }

      public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, PlayerEntityRenderState state, float limbAngle, float limbDistance) {
         if (state instanceof Avatar model) {
            matrices.push();
            matrices.translate(0.0F, 1.501F, 0.0F);
            float undo = 1.0F / (0.9375F * state.baseScale);
            matrices.scale(-undo, -undo, undo);
            CosmeticRenderer.preview(matrices,queue,model.standingEyeHeight,0,model.halo,model.relics);
            if(model.ringAge>=0 && model.ringAge<1) JumpCircleRenderer.preview(matrices,queue,-model.jump,model.ringAge);
            matrices.pop();
         }
      }
   }
}
