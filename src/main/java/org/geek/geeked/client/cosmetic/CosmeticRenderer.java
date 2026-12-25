package org.geek.geeked.client.cosmetic;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.platform.DestFactor;
import net.minecraft.client.render.VertexFormats;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.geek.geeked.client.halo.HaloConfig;
import org.geek.geeked.client.relic.RelicConfig;

/** The world and the wardrobe use the same poses, meshes, lighting and animation clock. */
public final class CosmeticRenderer {
   private static final RenderLayer SOLID = layer(false);
   private static final RenderLayer LIGHT = layer(true);
   private static final Mesh WORLD = new Mesh();
   private static Mesh availablePreview;
   private static long last = System.nanoTime();
   private static double time, turn, orbit;

   private CosmeticRenderer() {}

   private static RenderLayer layer(boolean glow) {
      String name = glow ? "cosmetic_glow" : "cosmetic_solid";
      var builder = RenderPipeline.builder(RenderPipelines.POSITION_COLOR_SNIPPET)
         .withLocation(Identifier.of("geeked","pipeline/" + name))
         .withDepthWrite(!glow).withCull(false);
      if (glow) {
         builder.withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color")
            .withVertexFormat(VertexFormats.POSITION_TEXTURE_COLOR, VertexFormat.DrawMode.QUADS)
            .withSampler("Sampler0")
            // Accumulate alpha separately so soft edges survive the GUI's transparent framebuffer.
            .withBlend(new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE,
               SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA));
      } else {
         builder.withoutBlend();
      }
      var setup = RenderSetup.builder(RenderPipelines.register(builder.build()));
      if (glow) setup.texture("Sampler0",Identifier.of("geeked","textures/gui/glow.png")).translucent();
      return RenderLayer.of("geeked_" + name,setup.build());
   }

   // Integrate speed rather than multiplying it by an absolute timestamp. Scrubbing
   // either speed slider never teleports the model to a different angle.
   private static void advance() {
      long now = System.nanoTime();
      double dt = Math.clamp((now-last)*1e-9,0,.2);
      last = now;
      time += dt;
      turn += dt*HaloConfig.spin;
      orbit += dt*.72*RelicConfig.speed;
   }

   public static void render(WorldRenderContext context) {
      MinecraftClient client = MinecraftClient.getInstance();
      if ((!HaloConfig.halo && !RelicConfig.relics) || client.world == null || client.player == null
            || context.consumers() == null || context.matrices() == null) return;

      boolean stream = org.geek.geeked.client.GeekedConfig.streamMode;
      boolean other=!org.geek.geeked.client.GeekedConfig.localOnly() && ((HaloConfig.halo&&HaloConfig.others)||(RelicConfig.relics&&RelicConfig.others));
      boolean hideSelf=client.currentScreen instanceof org.geek.geeked.client.gui.GeekedClickGui;
      boolean first=client.options.getPerspective().isFirstPerson();
      if(!other && (hideSelf || first && client.getCameraEntity()==client.player &&
            !(HaloConfig.halo&&HaloConfig.firstPerson || RelicConfig.relics&&RelicConfig.firstPerson)))return;
      advance();
      WORLD.clear();
      Vec3d camera = context.worldState().cameraRenderState.pos;
      float delta = client.getRenderTickCounter().getTickProgress(false);
      var players=client.world.getPlayers();
      int count=other?players.size():1;
      for(int i=0;i<count;i++){
         AbstractClientPlayerEntity player=other?players.get(i):client.player;
         if(hideSelf && player==client.player)continue;
         boolean self = player == client.player;
         boolean cameraPlayer = first && client.getCameraEntity() == player;
         boolean halo = HaloConfig.halo && (self || HaloConfig.others) && (!cameraPlayer || HaloConfig.firstPerson)
            && !player.isGliding() && !player.isSwimming();
         boolean relics = RelicConfig.relics && (self || RelicConfig.others) && (!cameraPlayer || RelicConfig.firstPerson);
         if ((!halo && !relics) || player.isInvisible() || player.isSpectator() || !player.isAlive() || player.isSleeping()) continue;
         double d2 = player.squaredDistanceTo(camera);
         if (d2 > 4096) continue;
         Vec3d pos = player.getLerpedPos(delta).subtract(camera);
         WORLD.detail = !stream && d2 < 100 ? 2 : d2 < 576 ? 1 : 0;
         WORLD.push().move(pos.x,pos.y,pos.z);
         if (halo) HaloModel.build(WORLD,player.getEyeHeight(player.getPose()),player.getId(),time,turn);
         if (relics) RelicModel.build(WORLD,player.getId(),time,orbit);
         WORLD.pop();
      }
      var entry = context.matrices().peek();
      if (WORLD.solid.count > 0) emit(WORLD.solid,entry,context.consumers().getBuffer(SOLID));
      if (lit(WORLD)) lights(WORLD,entry,context.consumers().getBuffer(LIGHT));
   }

   public static void preview(MatrixStack matrices, OrderedRenderCommandQueue queue, double eye, int id,
                              boolean halo, boolean relics) {
      if (!halo && !relics) return;
      advance();
      // Only recycle an avatar buffer once the last queued draw has consumed it.
      Mesh preview = availablePreview == null ? new Mesh() : availablePreview;
      availablePreview = null;
      preview.clear();
      preview.detail = 2;
      if (halo) HaloModel.build(preview,eye,id,time,turn);
      if (relics) RelicModel.build(preview,id,time,orbit);
      boolean hasLights = lit(preview);
      queue.submitCustom(matrices,SOLID,(entry,out) -> {
         emit(preview.solid,entry,out);
         if (!hasLights) availablePreview = preview;
      });
      if (hasLights) {
         queue.getBatchingQueue(1).submitCustom(matrices,LIGHT,(entry,out) -> {
            lights(preview,entry,out);
            availablePreview = preview;
         });
      }
   }

   static void inspect(Mesh mesh, MatrixStack.Entry entry, VertexConsumerProvider consumers,
                       boolean relic, float yaw, float pitch) {
      advance();
      mesh.clear();
      mesh.detail = 2;
      mesh.flipped = true;
      mesh.glow = relic ? RelicConfig.glow : HaloConfig.glow;
      mesh.push().scale(1,-1,-1).pitch(pitch).yaw(yaw);
      if (!relic) {
         HaloModel.shape(mesh,time,turn,Math.sin(time*1.35));
      } else if (RelicConfig.mixed()) {
         mesh.scale(1.32/(RelicConfig.radius+.26*RelicConfig.size)).move(0,-.99*RelicConfig.height,0);
         RelicModel.build(mesh,0,time,orbit);
      } else {
         int c = Mesh.tint(RelicConfig.color,time*.105);
         RelicModel.model(mesh,RelicConfig.style,c,time*1.72);
      }
      mesh.pop();
      emit(mesh.solid,entry,consumers.getBuffer(SOLID));
      if (lit(mesh)) lights(mesh,entry,consumers.getBuffer(LIGHT));
   }

   private static boolean lit(Mesh mesh) {
      return mesh.flares.count != 0 || mesh.light.count != 0;
   }

   private static void lights(Mesh mesh, MatrixStack.Entry entry, VertexConsumer out) {
      // Ribbons sample the opaque centre of the same texture.
      var ribbon = mesh.light;
      for (int i=0, j=0; i<ribbon.count; i++,j+=3) {
         out.vertex(entry,ribbon.xyz[j],ribbon.xyz[j+1],ribbon.xyz[j+2]).texture(.5f,.5f).color(ribbon.colors[i]);
      }
      var view = entry.getPositionMatrix();
      float scale = (float)Math.sqrt(view.m00()*view.m00()+view.m01()*view.m01()+view.m02()*view.m02());
      var flares = mesh.flares;
      for (int i=0, j=0; i<flares.count; i++,j+=3) {
         float a = flares.xyz[j], b = flares.xyz[j+1], d = flares.xyz[j+2];
         float x = view.m00()*a + view.m10()*b + view.m20()*d + view.m30();
         float y = view.m01()*a + view.m11()*b + view.m21()*d + view.m31();
         float z = view.m02()*a + view.m12()*b + view.m22()*d + view.m32();
         float r = mesh.radii[i]*scale;
         int c = flares.colors[i];
         out.vertex(x-r,y-r,z).texture(0,0).color(c);
         out.vertex(x+r,y-r,z).texture(1,0).color(c);
         out.vertex(x+r,y+r,z).texture(1,1).color(c);
         out.vertex(x-r,y+r,z).texture(0,1).color(c);
      }
   }

   private static void emit(Mesh.Part part, MatrixStack.Entry entry, VertexConsumer out) {
      float[] p = part.xyz;
      for (int i=0, j=0; i<part.count; i++,j+=3) {
         out.vertex(entry,p[j],p[j+1],p[j+2]).color(part.colors[i]);
      }
   }
}

