package org.geek.geeked.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.awt.Color;
import java.util.concurrent.ThreadLocalRandom;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.*;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.*;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import static org.geek.geeked.client.GeekedConfig.*;

/** Local visual effect with bounded work even during sustained attacks. */
public final class HitParticles {
   public static final String[] SHAPES={"Sparkle","Heart","Crystal","Ring","Star"};
   private static final Identifier SHEET=Identifier.of("geeked","textures/gui/hit_particles.png");
   private static final class Layer {
      static final RenderLayer PARTICLES=RenderLayer.of("geeked_hits",RenderSetup.builder(
         RenderPipelines.register(RenderPipeline.builder(RenderPipelines.POSITION_TEX_COLOR_SNIPPET)
            .withLocation(Identifier.of("geeked","pipeline/hit_particles"))
            .withCull(false).withDepthWrite(false).withDepthTestFunction(com.mojang.blaze3d.platform.DepthTestFunction.LEQUAL_DEPTH_TEST)
            .build())).texture("Sampler0",SHEET).translucent().build());
   }
   private static final class Spark {
      double x,y,z;
      float dx,dy,dz,size;
      int tick,color,shape;
   }
   private static final Spark[] pool=new Spark[192];
   private static int used,tick,next;
   private static Object world;
   private HitParticles(){}

   public static boolean replaces(ParticleEffect effect) {
      return hitSparks && (effect==ParticleTypes.CRIT || effect==ParticleTypes.ENCHANTED_HIT
         || effect==ParticleTypes.DAMAGE_INDICATOR || effect==ParticleTypes.SWEEP_ATTACK);
   }

   public static void register(){
      ClientTickEvents.END_CLIENT_TICK.register(c->{
         if(c.world!=world||!hitSparks){
            world=c.world;
            used=next=tick=0;
         }else if(!c.isPaused() && used>0){
            tick++;
            for(int i=used-1;i>=0;i--){
               Spark s=pool[i];
               if(tick-s.tick>particleLife*20+1){
                  pool[i]=pool[--used];pool[used]=s;
               }
            }
         }
      });
      AttackEntityCallback.EVENT.register((player,level,hand,target,hit)->{
         if(hitSparks && level.isClient() && player==MinecraftClient.getInstance().player
            && !player.isSpectator() && hand==Hand.MAIN_HAND && target instanceof LivingEntity living
            && living.isAlive() && !living.isInvisibleTo(player)){
            var at=hit==null?new net.minecraft.util.math.Vec3d(target.getX(),target.getBodyY(.56),target.getZ()):hit.getPos();
            spawn(at.x,at.y,at.z);
         }
         return ActionResult.PASS;
      });
      WorldRenderEvents.BEFORE_TRANSLUCENT.register(HitParticles::render);
   }

   private static int tint(int i){
      return particleColor<0?Color.HSBtoRGB((float)i/particleCount,.64f,1):0xff000000|particleColor;
   }

   private static void spawn(double x,double y,double z){
      var random=ThreadLocalRandom.current();
      double offset=random.nextDouble()*Math.PI*2;
      int burst = streamMode ? Math.min(8,particleCount) : particleCount;
      for(int i=0;i<burst;i++){
         int index;
         if(used<pool.length)index=used++;
         else {index=next;next=(next+1)%pool.length;}
         Spark s=pool[index];
         if(s==null)pool[index]=s=new Spark();
         s.x=x;s.y=y;s.z=z;s.tick=tick;
         double angle=offset+Math.PI*2*i/burst;
         float speed=particleSpread*(.9f+random.nextFloat()*1.7f);
         s.dx=(float)Math.cos(angle)*speed;
         s.dy=(random.nextFloat()-.31f)*3.3f*particleSpread;
         s.dz=(float)Math.sin(angle)*speed;
         s.size=particleSize*(.048f+.054f*random.nextFloat());
         s.color=tint(i*particleCount/burst);s.shape=particleShape;
      }
   }

   private static float radius(float t){return 1-(1-t)*(1-t);}
   private static float fall(float age){return particleGravity?2.45f*age*age:0;}
   private static void render(WorldRenderContext ctx){
      if(!hitSparks||used==0||ctx.matrices()==null||ctx.consumers()==null)return;
      var c=MinecraftClient.getInstance();
      if(c.world!=world || c.player==null)return;
      var camera=ctx.worldState().cameraRenderState.pos;
      var m=ctx.matrices().peek().getPositionMatrix();
      var out=ctx.consumers().getBuffer(Layer.PARTICLES);
      float partial=c.getRenderTickCounter().getTickProgress(false);
      for(int i=0;i<used;i++){
         var s=pool[i];
         float age=(tick-s.tick+partial)*.05f,t=age/particleLife;
         if(t>=1)continue;
         float k=radius(t)*Math.min(.62f,particleLife*.73f);
         float a=(float)(s.x-camera.x)+s.dx*k,b=(float)(s.y-camera.y)+s.dy*k-fall(age),d=(float)(s.z-camera.z)+s.dz*k;
         float x=m.m00()*a+m.m10()*b+m.m20()*d+m.m30();
         float y=m.m01()*a+m.m11()*b+m.m21()*d+m.m31();
         float z=m.m02()*a+m.m12()*b+m.m22()*d+m.m32();
         float r=s.size*(1-t*t),u=s.shape*.2f;
         int col=GeekedGfx.withAlpha(s.color,1-t*t);
         out.vertex(x-r,y-r,z).texture(u,1).color(col);
         out.vertex(x+r,y-r,z).texture(u+.2f,1).color(col);
         out.vertex(x+r,y+r,z).texture(u+.2f,0).color(col);
         out.vertex(x-r,y+r,z).texture(u,0).color(col);
      }
   }

   public static void preview(DrawContext ctx,int cx,int cy,int w,int h,float age){
      float t=age/particleLife;
      if(t>=1)return;
      float scale=Math.min(w,h)*.24f;
      float distance=scale*particleSpread*radius(t);
      for(int i=0;i<particleCount;i++){
         double a=i*2.399963;
         float r=(.48f+((i*37)%51)*.01f)*distance;
         int side=Math.max(1,Math.round((12+i%7)*particleSize*(1-t*t)));
         int x=cx+Math.round(r*(float)Math.cos(a));
         int y=cy+Math.round(r*(float)Math.sin(a)-distance*.25f+scale*.25f*fall(age));
         ctx.drawTexture(RenderPipelines.GUI_TEXTURED,SHEET,x-side/2,y-side/2,particleShape*64,0,side,side,
            64,64,320,64,GeekedGfx.withAlpha(tint(i),1-t*t));
      }
   }
}
