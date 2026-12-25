package org.geek.geeked.client.inspect;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.TextureFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import com.mojang.logging.LogUtils;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OutputTarget;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderSetup;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.texture.AbstractTexture;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import net.minecraft.util.math.ColorHelper;
import org.geek.geeked.client.StaticMesh;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.lwjgl.system.MemoryUtil;

/**
 * The sculpted blades from art/. Every sword shares the same shapes; each material has its own colour, grain and shine.
 * Local coordinates match BladeModels. The shapes stay on the graphics card: a frame only says where to draw them.
 */
final class SculptedModel {
   static final int KARAMBIT = 0, BLADE = 1, HANDLE = 2, LATCH = 3;
   private static final int WIDTH = 2048, HEIGHT = 896, LEVELS = 6;
   // The normal travels as two shorts in the overlay slot. Bytes would leave visible steps along a polished blade.
   private static final VertexFormat FORMAT = VertexFormat.builder()
      .add("Position", VertexFormatElement.POSITION).add("Color", VertexFormatElement.COLOR)
      .add("UV0", VertexFormatElement.UV0).add("UV1", VertexFormatElement.UV1).add("UV2", VertexFormatElement.UV2).build();
   private static final Identifier SHADER = Identifier.of("geeked", "core/katana");
   private static final RenderPipeline PIPELINE = blade("katana", false), NEAR = blade("katana_near", true);
   private static final RenderPipeline OUTLINE = RenderPipelines.register(
      RenderPipeline.builder(RenderPipelines.RENDERTYPE_OUTLINE_SNIPPET)
         .withLocation(Identifier.of("geeked", "pipeline/katana_outline"))
         .withVertexFormat(FORMAT, VertexFormat.DrawMode.TRIANGLES)
         .withCull(false).build());

   private static RenderPipeline blade(String name, boolean cull) {
      return RenderPipelines.register(RenderPipeline.builder(RenderPipelines.TRANSFORMS_PROJECTION_FOG_SNIPPET, RenderPipelines.GLOBALS_SNIPPET)
         .withLocation(Identifier.of("geeked", "pipeline/" + name))
         .withVertexShader(SHADER).withFragmentShader(SHADER)
         .withSampler("Sampler0").withSampler("Sampler1").withSampler("Sampler2").withSampler("Sampler3")
         .withVertexFormat(FORMAT, VertexFormat.DrawMode.TRIANGLES)
         .withDepthWrite(true).withCull(cull).withoutBlend().build());
   }

   // After the pipelines, which their layers need.
   static final SculptedModel KATANA = new SculptedModel("katana", "katana");
   static final SculptedModel KNIVES = new SculptedModel("knives", "karambit", "butterfly_blade", "butterfly_handle", "butterfly_latch");
   private static final Queue<Runnable> UPLOADS = new ArrayDeque<>();

   private final String folder;
   private final String[] parts;
   private final Map<Metal, Skin> skins = new EnumMap<>(Metal.class);
   private Mesh[] meshes;

   private SculptedModel(String folder, String... parts) {
      this.folder = folder;
      this.parts = parts;
      for (Metal metal : Metal.values()) skins.put(metal, new Skin(metal));
   }

   private enum Metal {
      WOODEN(0xf0dcc0), STONE(0xe2e6ea), COPPER(0xffcdb0), IRON(0xf2f6ff), GOLD(0xffecb0), DIAMOND(0xbdfff4),
      NETHERITE(0xd8c8de);

      private final int shine;

      Metal(int shine) { this.shine = shine; }

      private String file() { return name().toLowerCase(Locale.ROOT); }

      /** The grain follows the material: forged metal, planed wood or knapped stone. */
      private String grain() { return this == WOODEN || this == STONE ? file() : "metal"; }

      static Metal of(ItemStack stack) {
         if (stack.contains(DataComponentTypes.DYED_COLOR)) return IRON;
         if (stack.isOf(Items.WOODEN_SWORD)) return WOODEN;
         if (stack.isOf(Items.STONE_SWORD)) return STONE;
         if (stack.isOf(Items.COPPER_SWORD)) return COPPER;
         if (stack.isOf(Items.GOLDEN_SWORD)) return GOLD;
         if (stack.isOf(Items.DIAMOND_SWORD)) return DIAMOND;
         if (stack.isOf(Items.NETHERITE_SWORD)) return NETHERITE;
         return IRON;
      }
   }

   private final class Skin {
      private final Metal metal;
      private final Identifier colour, surface;
      private final RenderSetup look, silhouette;
      /** Only says when to draw: nothing is ever written to it. */
      private final RenderLayer layer;
      private boolean requested, ready, failed;

      Skin(Metal metal) {
         this.metal = metal;
         String name = folder + "/" + metal.file();
         colour = Identifier.of("geeked", name + "_colour");
         surface = Identifier.of("geeked", name + "_surface");
         look = RenderSetup.builder(PIPELINE)
            .texture("Sampler0", colour).texture("Sampler1", surface).useLightmap()
            .texture("Sampler3", Identifier.ofVanilla("textures/misc/enchanted_glint_item.png")).expectedBufferSize(256).build();
         silhouette = RenderSetup.builder(OUTLINE).texture("Sampler0", colour).build();
         layer = RenderLayer.of("geeked_" + folder + "_" + metal.file(), look);
      }

      // Decoded off the render thread the first time a sword is held, then kept.
      void request() {
         if (requested) return;
         requested = true;
         CompletableFuture.supplyAsync(() -> Maps.read(folder, parts, metal), Util.getMainWorkerExecutor())
            .whenCompleteAsync((maps, error) -> {
               try {
                  if (error != null) throw error;
                  if (meshes == null) meshes = maps.meshes;
                  else for (Mesh spare : maps.meshes) spare.shape.free();
                  UPLOADS.add(() -> upload(colour, maps.colour));
                  UPLOADS.add(() -> {
                     upload(surface, maps.surface);
                     ready = true;
                  });
               } catch (Throwable problem) {
                  failed = true;
                  LogUtils.getLogger().error("Geeked could not load {} for {}", folder, metal.file(), problem);
               }
            }, MinecraftClient.getInstance());
      }
   }

   private static void upload(Identifier id, ByteBuffer levels) {
      MinecraftClient.getInstance().getTextureManager().registerTexture(id, new Layered("Geeked " + id.getPath(), levels));
   }

   /** One texture a tick, so that filling the hotbar never holds up a frame. */
   static void tick() {
      Runnable next = UPLOADS.poll();
      if (next != null) next.run();
   }

   private Skin skin(ItemStack stack) {
      Skin skin = skins.get(stack.isIn(ItemTags.SWORDS) ? Metal.of(stack) : Metal.DIAMOND);
      skin.request();
      return skin;
   }

   void prepare(ItemStack stack) {
      if (stack.isIn(ItemTags.SWORDS)) skin(stack);
   }

   /** True once the files turned out to be unreadable, so that the caller can draw something else. */
   boolean missing(ItemStack stack) {
      return skin(stack).failed;
   }

   /** The colour of light running off a moving blade. */
   static int shine(ItemStack stack) {
      var dyed = stack.get(DataComponentTypes.DYED_COLOR);
      return dyed == null ? Metal.of(stack).shine : ColorHelper.lerp(.5F, 0xffffffff, 0xff000000 | dyed.rgb()) & 0xffffff;
   }

   /** {@code firstPerson} leaves out the faces turned away from the camera, which nothing else could see. */
   void submit(int part, MatrixStack matrices, OrderedRenderCommandQueue queue, ItemStack stack, int light, int outline, boolean firstPerson) {
      Skin skin = skin(stack);
      if (!skin.ready) return;
      int tint = tint(stack);
      queue.submitCustom(matrices, skin.layer, (entry, out) -> {
         Matrix4f place = entry.getPositionMatrix();
         // A mirrored blade is wound the other way round, and would lose its near side instead of its far one.
         boolean near = firstPerson && place.determinant3x3() > 0;
         meshes[part].draw(near ? NEAR : PIPELINE, skin.look, place, tint, light);
         if (outline != 0) meshes[part].silhouette(skin.silhouette, place, outline);
      });
   }

   /** For menus, which draw at once instead of through the queue. */
   void draw(int part, MatrixStack matrices, ItemStack stack) {
      Skin skin = skin(stack);
      if (skin.ready) {
         meshes[part].draw(PIPELINE, skin.look, matrices.peek().getPositionMatrix(), tint(stack), LightmapTextureManager.MAX_LIGHT_COORDINATE);
      }
   }

   // Dye colours the metal. A clear alpha channel asks the shader for the enchantment glint.
   private static int tint(ItemStack stack) {
      var dyed = stack.get(DataComponentTypes.DYED_COLOR);
      return (dyed == null ? 0xffffff : dyed.rgb() & 0xffffff) | (stack.hasGlint() ? 0 : 0xff000000);
   }

   private static InputStream open(String path) throws IOException {
      InputStream in = SculptedModel.class.getResourceAsStream("/assets/geeked/" + path);
      if (in == null) throw new FileNotFoundException(path);
      return new BufferedInputStream(in);
   }

   private static final class Mesh {
      private static final Vector3f ORIGIN = new Vector3f();
      private final StaticMesh shape;

      private Mesh(DataInputStream in) throws IOException {
         int vertices = in.readInt(), count = in.readInt();
         float[] data = new float[vertices * 8];
         ByteBuffer points = MemoryUtil.memAlloc(vertices * FORMAT.getVertexSize());
         ByteBuffer corners = MemoryUtil.memAlloc(count * 2);
         for (int i = 0; i < vertices; i++) {
            int at = i * 8;
            for (int k = 0; k < 8; k++) data[at + k] = in.readFloat();
            points.putFloat(data[at]).putFloat(data[at + 1]).putFloat(data[at + 2]);
            // Dye only takes to the metal.
            points.putInt(in.readByte() != 0 ? -1 : 0xffffff).putFloat(data[at + 6]).putFloat(data[at + 7]);
            normal(points, new Vector3f(data[at + 3], data[at + 4], data[at + 5]));
            points.putInt(0);
         }
         int[] corner = new int[3];
         for (int i = 0; i < count; i += 3) {
            for (int k = 0; k < 3; k++) corner[k] = in.readUnsignedShort();
            // Wind every triangle the way its corners face.
            int a = corner[0] * 8, b = corner[1] * 8, c = corner[2] * 8;
            Vector3f across = point(data, b).sub(point(data, a)).cross(point(data, c).sub(point(data, a)));
            float facing = 0;
            for (int k = 0; k < 3; k++) facing += across.get(k) * (data[a + 3 + k] + data[b + 3 + k] + data[c + 3 + k]);
            corners.putShort((short) corner[0]).putShort((short) corner[facing < 0 ? 2 : 1]).putShort((short) corner[facing < 0 ? 1 : 2]);
         }
         shape = new StaticMesh(points.flip(), corners.flip());
      }

      private static Vector3f point(float[] data, int at) {
         return new Vector3f(data[at], data[at + 1], data[at + 2]);
      }

      // Octahedral packing.
      private static void normal(ByteBuffer points, Vector3f n) {
         n.div(Math.abs(n.x) + Math.abs(n.y) + Math.abs(n.z));
         float x = n.x, y = n.y;
         if (n.z < 0) {
            x = (1 - Math.abs(n.y)) * (n.x < 0 ? -1 : 1);
            y = (1 - Math.abs(n.x)) * (n.y < 0 ? -1 : 1);
         }
         points.putShort((short) Math.round(x * 32767)).putShort((short) Math.round(y * 32767));
      }

      void draw(RenderPipeline pipeline, RenderSetup look, Matrix4f place, int tint, int light) {
         // The shader takes the place, dye and light of the whole piece from here.
         shape.draw(pipeline, look, colour(tint), new Vector3f(light & 0xffff, light >>> 16, 0), place);
      }

      void silhouette(RenderSetup look, Matrix4f place, int colour) {
         shape.draw(OUTLINE, look, OutputTarget.OUTLINE_TARGET.getFramebuffer(), new Matrix4f(RenderSystem.getModelViewMatrix()).mul(place),
            colour(colour), ORIGIN, new Matrix4f());
      }

      private static Vector4f colour(int argb) {
         return new Vector4f((argb >> 16 & 255) / 255F, (argb >> 8 & 255) / 255F, (argb & 255) / 255F, (argb >>> 24) / 255F);
      }
   }

   /** colour: albedo and contact shadow. surface: normal X and Y, roughness, metalness. */
   private record Maps(Mesh[] meshes, ByteBuffer colour, ByteBuffer surface) {
      static Maps read(String folder, String[] parts, Metal metal) {
         try {
            Mesh[] meshes = new Mesh[parts.length];
            for (int i = 0; i < parts.length; i++) {
               try (var in = new DataInputStream(open("models/" + parts[i] + ".mesh"))) {
                  meshes[i] = new Mesh(in);
               }
            }
            String name = "textures/" + folder + "/" + metal.file(), grain = "textures/" + folder + "/" + metal.grain();
            byte[] albedo = pixels(name + ".jpg", 3, WIDTH, HEIGHT);
            byte[] normals = pixels(grain + "_normal.jpg", 1, WIDTH, HEIGHT * 2);
            // Three half-size greyscale sheets, stacked: roughness, metalness and contact shadow.
            byte[] sheets = pixels(name + "_surface.jpg", 1, WIDTH / 2, HEIGHT / 2 * 3);
            byte[] colour = new byte[WIDTH * HEIGHT * 4], surface = new byte[WIDTH * HEIGHT * 4];
            for (int y = 0, i = 0; y < HEIGHT; y++) {
               for (int x = 0; x < WIDTH; x++, i++) {
                  colour[i * 4] = albedo[i * 3 + 2];
                  colour[i * 4 + 1] = albedo[i * 3 + 1];
                  colour[i * 4 + 2] = albedo[i * 3];
                  colour[i * 4 + 3] = (byte) sheet(sheets, 2, x, y);
                  surface[i * 4] = normals[i];
                  surface[i * 4 + 1] = normals[i + WIDTH * HEIGHT];
                  surface[i * 4 + 2] = (byte) sheet(sheets, 0, x, y);
                  surface[i * 4 + 3] = (byte) sheet(sheets, 1, x, y);
               }
            }
            return new Maps(meshes, Layered.levels(colour), Layered.levels(surface));
         } catch (IOException problem) {
            throw new java.io.UncheckedIOException(problem);
         }
      }

      // Bilinear lookup in a half-size sheet.
      private static int sheet(byte[] sheets, int index, int x, int y) {
         int w = WIDTH / 2, h = HEIGHT / 2, base = index * w * h;
         int x0 = Math.max(0, (x - 1) >> 1), y0 = Math.max(0, (y - 1) >> 1);
         int x1 = Math.min(w - 1, x0 + 1), y1 = Math.min(h - 1, y0 + 1);
         int fx = (x & 1) == 1 ? 1 : 3, fy = (y & 1) == 1 ? 1 : 3;
         int top = (sheets[base + y0 * w + x0] & 255) * (4 - fx) + (sheets[base + y0 * w + x1] & 255) * fx;
         int low = (sheets[base + y1 * w + x0] & 255) * (4 - fx) + (sheets[base + y1 * w + x1] & 255) * fx;
         return top * (4 - fy) + low * fy + 8 >> 4;
      }

      private static byte[] pixels(String file, int channels, int width, int height) throws IOException {
         BufferedImage image;
         try (InputStream in = open(file)) {
            image = ImageIO.read(in);
         }
         if (image == null || image.getWidth() != width || image.getHeight() != height) throw new IOException("Unexpected image " + file);
         int type = channels == 1 ? BufferedImage.TYPE_BYTE_GRAY : BufferedImage.TYPE_3BYTE_BGR;
         byte[] all = ((DataBufferByte) image.getRaster().getDataBuffer()).getData();
         if (image.getType() == type) return all;
         if (channels != 1 || image.getType() != BufferedImage.TYPE_3BYTE_BGR) throw new IOException("Unexpected pixels in " + file);
         byte[] grey = new byte[width * height];
         for (int i = 0; i < grey.length; i++) grey[i] = all[i * 3 + 1];
         return grey;
      }
   }

   /** Smaller copies keep the fine braid and grain from shimmering when the blade is far away or edge-on. */
   private static final class Layered extends AbstractTexture {
      /** Every size, one after another, ready to be handed to the graphics card. */
      static ByteBuffer levels(byte[] pixels) {
         int total = 0;
         for (int level = 0; level < LEVELS; level++) total += (WIDTH >> level) * (HEIGHT >> level) * 4;
         ByteBuffer all = MemoryUtil.memAlloc(total);
         for (int level = 0, w = WIDTH, h = HEIGHT; level < LEVELS; level++, w >>= 1, h >>= 1) {
            all.put(pixels, 0, w * h * 4);
            halve(pixels, w, h);
         }
         return all.flip();
      }

      Layered(String name, ByteBuffer levels) {
         try {
            var device = RenderSystem.getDevice();
            glTexture = device.createTexture(name, GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
               TextureFormat.RGBA8, WIDTH, HEIGHT, 1, LEVELS);
            glTextureView = device.createTextureView(glTexture);
            sampler = RenderSystem.getSamplerCache().get(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE,
               FilterMode.LINEAR, FilterMode.LINEAR, true);
            for (int level = 0, at = 0, w = WIDTH, h = HEIGHT; level < LEVELS; level++, w >>= 1, h >>= 1) {
               device.createCommandEncoder().writeToTexture(glTexture, levels.slice(at, w * h * 4), NativeImage.Format.RGBA, level, 0, 0, 0, w, h);
               at += w * h * 4;
            }
         } finally {
            MemoryUtil.memFree(levels);
         }
      }

      // In place: every result lands at or before the pixels it was read from.
      private static void halve(byte[] p, int w, int h) {
         int row = w * 4, to = 0;
         for (int y = 0; y + 1 < h; y += 2) {
            for (int x = 0; x + 1 < w; x += 2) {
               int from = y * row + x * 4;
               for (int c = 0; c < 4; c++, from++) {
                  p[to++] = (byte) ((p[from] & 255) + (p[from + 4] & 255) + (p[from + row] & 255) + (p[from + row + 4] & 255) + 2 >> 2);
               }
            }
         }
      }
   }
}
