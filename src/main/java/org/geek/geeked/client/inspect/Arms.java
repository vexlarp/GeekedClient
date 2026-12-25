package org.geek.geeked.client.inspect;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPart.Cuboid;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.player.PlayerModelPart;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.util.math.Direction;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** The player's arms, worked out from where a hand has to be. */
final class Arms {
   static final Vector3f SHOULDER = new Vector3f(470, 430, 40);
   private static final ModelPart[] LIMBS = new ModelPart[8];

   private Arms() {
   }

   /** Which way the arm runs back from a hand closed around a handle: towards the shoulder, but across the handle. */
   static Vector3f back(Vector3f hand, Vector3f handle, float loose) {
      Vector3f arm = new Vector3f(SHOULDER).sub(hand).normalize();
      // Bend the wrist rather than let the handle run down the arm.
      float along = arm.dot(handle), bent = .5F * (float) Math.tanh(along * 2);
      Vector3f across = new Vector3f(handle).mul(-along).add(arm).normalize((float) Math.sqrt(1 - bent * bent)).add(new Vector3f(handle).mul(bent));
      return arm.lerp(across, 1 - loose).normalize();
   }

   /**
    * Draws an arm whose fist is centred on a point, reaching back along {@code back}, with its front facing {@code front}.
    * {@code reach} is how far the fist's centre is from the end of the hand.
    */
   static void draw(ClientPlayerEntity player, MatrixStack matrices, OrderedRenderCommandQueue queue, int light, int side, int mirror,
                    Vector3f centre, Vector3f back, Vector3f front, float size, float reach) {
      matrices.push();
      // Poses are written for the right hand; mirror them for the left.
      Vector3f b = new Vector3f(back.x * mirror, back.y, back.z);
      Vector3f f = new Vector3f(front.x * mirror, front.y, front.z);
      matrices.translate(centre.x * mirror - b.x * reach, centre.y - b.y * reach, centre.z - b.z * reach);
      Vector3f down = new Vector3f(b).negate();
      f.sub(new Vector3f(b).mul(f.dot(b))).normalize();
      Vector3f rear = new Vector3f(f).negate();
      Vector3f right = new Vector3f(down).cross(rear);
      matrices.multiply(new Quaternionf().setFromNormalized(new Matrix3f(right, down, rear)));
      matrices.scale(size, size, size);
      limb(player, matrices, queue, light, side);
      matrices.pop();
   }

   /** The player's own arm, with the end of the hand at the origin and the shoulder towards -Y. */
   private static void limb(ClientPlayerEntity player, MatrixStack matrices, OrderedRenderCommandQueue queue, int light, int side) {
      SkinTextures skin = player.getSkin();
      boolean slim = skin.model() == PlayerSkinType.SLIM;
      boolean right = side > 0;
      boolean sleeve = player.isModelPartVisible(right ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE);
      int index = (right ? 4 : 0) | (slim ? 2 : 0) | (sleeve ? 1 : 0);
      if (LIMBS[index] == null) {
         int w = slim ? 3 : 4;
         Cuboid bare = part(right ? 40 : 32, right ? 16 : 48, w, 0.0F);
         Cuboid cloth = part(right ? 40 : 48, right ? 32 : 48, w, 0.25F);
         Cuboid upper = extension(right ? 40 : 32, right ? 16 : 48, w, 0.0F);
         Cuboid upperCloth = extension(right ? 40 : 48, right ? 32 : 48, w, 0.25F);
         LIMBS[index] = new ModelPart(sleeve ? List.of(bare, upper, cloth, upperCloth) : List.of(bare, upper), Map.of());
      }

      matrices.scale(290.0F, 330.0F, 290.0F);
      queue.submitModelPart(LIMBS[index], matrices, RenderLayers.entityCutout(skin.body().texturePath()), light, OverlayTexture.DEFAULT_UV, null);
   }

   private static Cuboid extension(int u, int v, int width, float dilation) {
      return new Cuboid(
         u,
         v,
         -0.5F * width,
         -17.5F,
         -2.0F,
         width,
         1.0F,
         4.0F,
         dilation,
         4.5F - dilation,
         dilation,
         false,
         64.0F,
         64.0F,
         EnumSet.of(Direction.NORTH, Direction.SOUTH, Direction.EAST, Direction.WEST)
      );
   }

   private static Cuboid part(int u, int v, int width, float dilation) {
      return new Cuboid(
         u, v, -0.5F * width, -12.0F, -2.0F, width, 12.0F, 4.0F, dilation, dilation, dilation, false, 64.0F, 64.0F, EnumSet.allOf(Direction.class)
      );
   }
}
