package org.geek.geeked.client.clean;

import org.geek.geeked.client.gui.UiScale;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import org.geek.geeked.client.GeekedGfx;
import org.geek.geeked.client.gui.GlassScreen;
import org.geek.geeked.client.gui.MenuIcons;
import org.geek.geeked.client.gui.OutlineLook;

public final class CleanHud {
   private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
   private static final int[] lastDamage = {-1, -1, -1, -1};
   private static final long[] pulseAt = new long[4];
   private static final long HIT_MS = 190L;
   private static final long EDGE_MS = 300L;
   private static final long TARGET_MS = 2600L;
   private static final long COMBO_NS = 3000000000L;
   private static final int TEXT = 0xFFE8E4F0;
   private static final int PANEL = 0xB80D0A13;
   private static final String[] KEY_NAMES = {"W", "A", "S", "D", "LMB", "RMB"};
   private static final Label[] KEY_LABELS = new Label[KEY_NAMES.length];
   private static final Label FPS = new Label();
   private static final Label PING = new Label();
   private static final Label COORDS = new Label();
   private static final Label SPEED = new Label();
   private static final Label CPS = new Label();
   private static final Label COMBO = new Label();
   private static final Label REACH = new Label();
   private static KeyBinding[] keys;
   private static int lastLeft=-1,lastRight=-1,lastCombo=-1;
   private static String cpsText="",comboText="";
   private static final float[] keyGlow = new float[7];
   private static final Clicks LEFT = new Clicks();
   private static final Clicks RIGHT = new Clicks();
   private static final Spring TARGET_HP = new Spring(1.0F, 170.0F, 20.0F);
   private static final Spring TARGET_SHOW = new Spring(0.0F, 220.0F, 22.0F);
   private static long hitAt;
   private static long edgeAt;
   private static float edgeStrength;
   private static float lastHp = -1.0F;
   private static float lastHearts;
   private static LivingEntity target;
   private static long targetAt;
   private static long comboAt;
   private static int combo;
   private static String reach = "- blocks";
   private static int frames;
   private static long fpsMark = System.nanoTime();
   private static int fps = -1;
   private static String fpsText = "";
   private static int ping = -1;
   private static String pingText = "";
   private static String coordsText = "";
   private static int lastBx = Integer.MIN_VALUE;
   private static int lastBy;
   private static int lastBz;
   private static String speedText = "0.0 b/s";
   private static final Set<String> CHIPS = Set.of("fps", "ping", "coords", "speed", "cps", "combo", "reach");
   private static final Map<String, String> ICONS = Map.of("fps", "FPS", "ping", "Ping", "coords", "Coordinates",
      "speed", "Speed", "cps", "CPS", "combo", "Combo", "reach", "Reach");
   private static final String[] IDS = new String[8];
   private static final Label[] LBL = new Label[8];
   private static final String[] VAL = new String[8];
   private static final boolean[] USED = new boolean[8];
   private static final int[] PICK = new int[8];
   private static final Map<String, float[]> SEGS = new LinkedHashMap<>();
   private static int count;
   private static long keysMark = System.nanoTime();
   private static boolean wasLeft;
   private static boolean wasRight;

   static {
      for (int i = 0; i < KEY_LABELS.length; i++) {
         KEY_LABELS[i] = new Label();
      }
   }

   private CleanHud() {
   }

   private static final class Label {
      private final float[] bounds=new float[4];
      private String value = "";
      private int scale = -1;
      private Text text;
      private float width;

      Text of(TextRenderer tr, String v) {
         int s = (int)MinecraftClient.getInstance().getWindow().getScaleFactor();
         if (this.text == null || s != this.scale || !v.equals(this.value)) {
            this.value = v;
            this.scale = s;
            this.text = GeekedGfx.small(v);
            this.width = GeekedGfx.width(tr, this.text);
         }
         return this.text;
      }
   }

   private static final class Clicks {
      private final long[] t = new long[64];
      private int head;
      private int size;

      void add(long now) {
         if (this.size == 64) {
            this.head = this.head + 1 & 63;
            this.size--;
         }
         this.t[this.head + this.size & 63] = now;
         this.size++;
      }

      int count(long now) {
         while (this.size > 0 && now - this.t[this.head] > 1000000000L) {
            this.head = this.head + 1 & 63;
            this.size--;
         }
         return this.size;
      }
   }

   public static void onAttack(Entity entity) {
      if (CleanConfig.hudCount == 0) {
         return;
      }
      long now = System.nanoTime();
      hitAt = now;
      if (now - comboAt > COMBO_NS) {
         combo = 0;
      }
      combo++;
      comboAt = now;
      MinecraftClient client = MinecraftClient.getInstance();
      PlayerEntity p = client.player;
      if (p != null && CleanConfig.on("reach")) {
         Vec3d eye = p.getEyePos();
         Vec3d end = eye.add(p.getRotationVec(1.0F).multiply(6.0));
         Optional<Vec3d> hit = entity.getBoundingBox().raycast(eye, end);
         double d = hit.isPresent() ? eye.distanceTo(hit.get()) : eye.distanceTo(entity.getBoundingBox().getCenter());
         reach = (Math.round(d * 100.0) / 100.0) + " blocks";
      }
      if (CleanConfig.on("target") && entity instanceof LivingEntity living) {
         if (target != living) {
            TARGET_HP.snap(hpRatio(living));
         }
         target = living;
         targetAt = now;
      }
   }

   private static float hpRatio(LivingEntity e) {
      return GeekedGfx.clamp(e.getHealth() / Math.max(1.0F, e.getMaxHealth()));
   }

   public static void tick(MinecraftClient client) {
      PlayerEntity p = client.player;
      // Do not keep a LivingEntity (and its world) alive after combat or logout.
      if (target != null && (p == null || target.getEntityWorld() != client.world || !CleanConfig.on("target")
         || System.nanoTime() - targetAt > (TARGET_MS + 700) * 1_000_000L)) {
         target = null;
         TARGET_SHOW.snap(0);
      }
      if (p == null || CleanConfig.hudCount == 0) {
         if (lastHp >= 0.0F || !HudEditor.boxes().isEmpty()) {
            combo = 0;
            hitAt = edgeAt = 0;
            reach = "- blocks";
            ping = -1;
            pingText = "";
            Arrays.fill(lastDamage, -1);
            SEGS.clear();
            HudEditor.reset();
         }
         lastHp = -1.0F;
         return;
      }
      float hp = p.getHealth() + p.getAbsorptionAmount();
      // Golden hearts that simply run out are not a hit.
      boolean hurt = p.getHealth() < lastHearts - 0.01F || p.hurtTime > 0;
      if (lastHp >= 0.0F && hp < lastHp - 0.01F && hurt) {
         edgeAt = System.nanoTime();
         edgeStrength = Math.min(1.0F, 0.35F + (lastHp - hp) / 10.0F);
         combo = 0;
      }
      lastHp = hp;
      lastHearts = p.getHealth();
      if (combo > 0 && System.nanoTime() - comboAt > COMBO_NS) {
         combo = 0;
      }
      if (CleanConfig.on("armor")) {
         for (int i = 0; i < 4; i++) {
            ItemStack s = p.getEquippedStack(ARMOR[i]);
            int d = s.isEmpty() || !s.isDamageable() ? -1 : s.getDamage();
            if (lastDamage[i] >= 0 && d > lastDamage[i]) {
               pulseAt[i] = System.nanoTime();
            }
            lastDamage[i] = d;
         }
      }
      if (CleanConfig.on("ping") && client.getNetworkHandler() != null) {
         PlayerListEntry entry = client.getNetworkHandler().getPlayerListEntry(p.getUuid());
         if (entry != null && entry.getLatency() != ping) {
            ping = entry.getLatency();
            pingText = ping + " ms";
         }
      }
      if (CleanConfig.on("coords")) {
         int bx = p.getBlockX();
         int by = p.getBlockY();
         int bz = p.getBlockZ();
         if (bx != lastBx || by != lastBy || bz != lastBz) {
            lastBx = bx;
            lastBy = by;
            lastBz = bz;
            coordsText = bx + "  " + by + "  " + bz;
         }
      }
      if (CleanConfig.on("speed")) {
         // How far the player really moved. The stored velocity already has friction taken off.
         double bps = Math.hypot(p.getX() - p.lastX, p.getZ() - p.lastZ) * 20.0;
         speedText = (Math.round(bps * 10.0) / 10.0) + " b/s";
      }
      if (target != null && (target.isRemoved() || !target.isAlive())) {
         TARGET_HP.to(0.0F);
      }
   }

   public static void render(DrawContext context) {
      UiScale.push(context);
      try { renderFixed(context); }
      finally { context.getMatrices().popMatrix(); }
   }

   private static void renderFixed(DrawContext context) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.player == null || client.options.hudHidden) {
         return;
      }
      int sw = UiScale.width();
      int sh = UiScale.height();
      if (CleanConfig.hudCount > 0) {
         if (!(client.currentScreen instanceof GlassScreen)) {
            elements(context);
         }
         if (CleanConfig.on("edge")) {
            edge(context, sw, sh);
         }
         if (CleanConfig.on("marker")) {
            marker(context, sw, sh);
         }
         if (CleanConfig.on("target")) {
            targetBar(context, sw, sh);
         }
      }
      Payments.render(context, sw, toastTop(sw));
   }

   /** Pay pop-ups start below any HUD already sitting in the top right corner. */
   private static int toastTop(int sw) {
      float top = 26;
      if (CleanConfig.hudCount > 0) {
         for (float[] b : HudEditor.boxes().values()) {
            if (b[0] + b[2] > sw - 130 && b[1] < top + 17 && b[1] + b[3] > top) top = b[1] + b[3] + 4;
         }
      }
      return Math.round(top);
   }

   /** Called for every frame the game really draws. Twice a second the count becomes the number on screen. */
   public static void countFrame() {
      frames++;
      long now = System.nanoTime();
      if (now - fpsMark < 500000000L) return;
      int value = Math.round(frames * 1.0E9F / (now - fpsMark));
      frames = 0;
      fpsMark = now;
      if (value != fps) {
         fps = value;
         fpsText = value + " fps";
      }
   }

   public static void elements(DrawContext context) {
      MinecraftClient client = MinecraftClient.getInstance();
      if (client.player == null) {
         return;
      }
      HudEditor.update();
      HudEditor.clearFrame();
      if (CleanConfig.hudCount == 0) {
         HudEditor.reset();
         SEGS.clear();
         return;
      }
      TextRenderer tr = client.textRenderer;
      int sw = UiScale.width();
      int sh = UiScale.height();
      count = 0;
      if (CleanConfig.on("fps")) {
         add("fps", FPS, fpsText);
      }
      if (CleanConfig.on("ping")) {
         add("ping", PING, pingText.isEmpty() ? "- ms" : pingText);
      }
      if (CleanConfig.on("coords")) {
         add("coords", COORDS, coordsText.isEmpty() ? "-" : coordsText);
      }
      if (CleanConfig.on("speed")) {
         add("speed", SPEED, speedText);
      }
      if (CleanConfig.on("cps")) {
         long now = System.nanoTime();
         boolean left = client.options.attackKey.isPressed();
         boolean right = client.options.useKey.isPressed();
         if (left && !wasLeft) {
            LEFT.add(now);
         }
         if (right && !wasRight) {
            RIGHT.add(now);
         }
         wasLeft = left;
         wasRight = right;
         int l=LEFT.count(now),r=RIGHT.count(now);
         if(l!=lastLeft||r!=lastRight){
            lastLeft=l;lastRight=r;
            cpsText=l+" | "+r+" CPS";
         }
         add("cps", CPS, cpsText);
      }
      if (CleanConfig.on("combo")) {
         if(combo!=lastCombo){lastCombo=combo;comboText=combo+" combo";}
         add("combo", COMBO, comboText);
      }
      if (CleanConfig.on("reach")) {
         add("reach", REACH, reach);
      }
      drawChips(context, tr, sw, sh);
      if (CleanConfig.on("armor")) {
         armor(context, client, sw, sh);
      }
      if (CleanConfig.on("keys") || CleanConfig.on("mouse")) {
         keystrokes(context, client, tr, sw, sh);
      }
      HudEditor.finishFrame();
      HudEditor.outlines(context);
   }

   private static void add(String id, Label label, String value) {
      if (count < IDS.length) {
         IDS[count] = id;
         LBL[count] = label;
         VAL[count] = value;
         count++;
      }
   }

   private static int indexOf(String id) {
      for (int i = 0; i < count; i++) {
         if (IDS[i].equals(id)) {
            return i;
         }
      }
      return -1;
   }

   private static void drawChips(DrawContext context, TextRenderer tr, int sw, int sh) {
      SEGS.clear();
      Arrays.fill(USED, false);
      int slot = 0;
      for (int i = 0; i < count; i++) {
         if (USED[i]) {
            continue;
         }
         List<String> group = CleanConfig.groupContaining(IDS[i]);
         int n = 0;
         String key = IDS[i];
         if (group == null) {
            PICK[n++] = i;
            USED[i] = true;
         } else {
            key = group.get(0);
            for (String member : group) {
               int j = indexOf(member);
               if (j >= 0 && !USED[j]) {
                  PICK[n++] = j;
                  USED[j] = true;
               }
            }
         }
         bar(context, tr, key, n, slot++, sw, sh);
      }
   }

   private static void bar(DrawContext context, TextRenderer tr, String key, int n, int slot, int sw, int sh) {
      float minW = n > 1 ? 40.0F : 54.0F;
      boolean outline = OutlineLook.on();
      float h = outline ? 17.0F : 15.0F, pad = outline ? 25.0F : 12.0F;
      float total = 0.0F;
      for (int k = 0; k < n; k++) {
         int i = PICK[k];
         LBL[i].of(tr, VAL[i]);
         total += Math.max(minW, LBL[i].width + pad);
      }
      int x = HudEditor.x(key, Math.round(sw - total - 6.0F), total, sw);
      int y = HudEditor.y(key, 6 + slot * (outline ? 20 : 17), h, sh);
      org.geek.geeked.client.gui.LiquidGlass.panel(context, x, y, total, h, outline ? 6.0F : 4.0F, outline ? -1 : PANEL);
      float offset = 0.0F;
      for (int k = 0; k < n; k++) {
         int i = PICK[k];
         Label label = LBL[i];
         float segW = Math.max(minW, label.width + pad);
         float sx = x + offset;
         float shift = outline ? 6.0F : 0.0F;
         if (outline) {
            MenuIcons.tinted(context, ICONS.getOrDefault(IDS[i], ""), Math.round(sx + (segW - label.width) / 2.0F - 3.0F), Math.round(y + h / 2.0F), 9, OutlineLook.accent());
         }
         GeekedGfx.drawTextF(context, tr, label.of(tr, VAL[i]), sx + (segW - label.width) / 2.0F + shift, GeekedGfx.textY(y + h / 2.0F, 6.0F), TEXT);
         if (k < n - 1) {
            GeekedGfx.roundedRect(context, sx + segW - 0.5F, y + 3.0F, 1.0F, h - 6.0F, 0.0F, 0x30FFFFFF);
         }
         float[] r=LBL[i].bounds;
         if(HudEditor.editing())SEGS.put(IDS[i],r);
         r[0] = sx;
         r[1] = y;
         r[2] = segW;
         r[3] = h;
         offset += segW;
      }
      HudEditor.box(key, x, y, total, h);
   }

   public static String detach(double mx, double my) {
      for (Map.Entry<String, float[]> e : SEGS.entrySet()) {
         float[] r = e.getValue();
         if (mx < r[0] || mx > r[0] + r[2] || my < r[1] || my > r[1] + r[3]) {
            continue;
         }
         String id = e.getKey();
         List<String> group = CleanConfig.groupContaining(id);
         if (group == null) {
            return null;
         }
         float[] box = HudEditor.rect(group.get(0));
         int gx = box == null ? CleanConfig.posX(group.get(0), 0) : Math.round(box[0]);
         int gy = box == null ? CleanConfig.posY(group.get(0), 0) : Math.round(box[1]);
         group.remove(id);
         if (!group.isEmpty()) {
            CleanConfig.setPos(group.get(0), gx, gy);
         }
         if (group.size() < 2) {
            CleanConfig.groups.remove(group);
         }
         CleanConfig.setPos(id, Math.round(r[0]), Math.round(r[1]));
         HudEditor.box(id, r[0], r[1], r[2], r[3]);
         return id;
      }
      return null;
   }

   public static void onDrop(String id) {
      float[] r = HudEditor.rect(id);
      if (r == null || !CHIPS.contains(id)) {
         return;
      }
      float cx = r[0] + r[2] / 2.0F;
      float cy = r[1] + r[3] / 2.0F;
      for (Map.Entry<String, float[]> e : HudEditor.boxes().entrySet()) {
         String other = e.getKey();
         float[] b = e.getValue();
         if (other.equals(id) || !CHIPS.contains(other)) {
            continue;
         }
         if (cx < b[0] - 4.0F || cx > b[0] + b[2] + 4.0F || cy < b[1] - 4.0F || cy > b[1] + b[3] + 4.0F) {
            continue;
         }
         List<String> mine = CleanConfig.groupStarting(id);
         List<String> theirs = CleanConfig.groupStarting(other);
         List<String> dragged = mine != null ? new ArrayList<>(mine) : new ArrayList<>(List.of(id));
         List<String> target = theirs != null ? new ArrayList<>(theirs) : new ArrayList<>(List.of(other));
         if (mine != null) {
            CleanConfig.groups.remove(mine);
         }
         if (theirs != null) {
            CleanConfig.groups.remove(theirs);
         }
         List<String> merged = new ArrayList<>();
         if (cx < b[0] + b[2] / 2.0F) {
            merged.addAll(dragged);
            merged.addAll(target);
         } else {
            merged.addAll(target);
            merged.addAll(dragged);
         }
         CleanConfig.groups.add(merged);
         CleanConfig.setPos(merged.get(0), Math.round(b[0]), Math.round(b[1]));
         return;
      }
   }

   private static void keystrokes(DrawContext context, MinecraftClient client, TextRenderer tr, int sw, int sh) {
      long now = System.nanoTime();
      float dt = Math.min(0.1F, (now - keysMark) / 1.0E9F);
      keysMark = now;
      float follow = 1.0F - (float)Math.exp(-dt * 22.0F);
      if(keys==null||keys[0]!=client.options.forwardKey)keys=new KeyBinding[]{
         client.options.forwardKey, client.options.leftKey, client.options.backKey, client.options.rightKey,
         client.options.jumpKey, client.options.attackKey, client.options.useKey
      };
      for (int i = 0; i < keys.length; i++) {
         keyGlow[i] += ((keys[i].isPressed() ? 1.0F : 0.0F) - keyGlow[i]) * follow;
      }
      boolean mouse = CleanConfig.on("mouse");
      boolean keyboard = CleanConfig.on("keys");
      float u = 20.0F;
      float gap = 2.0F;
      float boxH = keyboard ? (mouse ? 78.0F : 56.0F) : u;
      int x = HudEditor.x("keys", 6, 66.0F, sw);
      int y = HudEditor.y("keys", Math.round(Math.max(66.0F, sh / 2.0F - 34.0F)), boxH, sh);
      HudEditor.box("keys", x, y, 66.0F, boxH);
      float row = y + 2.0F * (u + gap);
      float full = 3.0F * u + 2.0F * gap;
      if (keyboard) {
         key(context, tr, 0, x + u + gap, y, u, u, keyGlow[0]);
         key(context, tr, 1, x, y + u + gap, u, u, keyGlow[1]);
         key(context, tr, 2, x + u + gap, y + u + gap, u, u, keyGlow[2]);
         key(context, tr, 3, x + 2.0F * (u + gap), y + u + gap, u, u, keyGlow[3]);
         key(context, tr, -1, x, row, full, 12.0F, keyGlow[4]);
         GeekedGfx.roundedRect(context, x + full / 2.0F - 7.0F, row + 5.0F, 14.0F, 1.5F, 0.5F, GeekedGfx.blend(TEXT, 0xFF0D0A13, keyGlow[4]));
      }
      if (mouse) {
         float half = (full - gap) / 2.0F;
         float my = keyboard ? row + 12.0F + gap : y;
         key(context, tr, 4, x, my, half, u, keyGlow[5]);
         key(context, tr, 5, x + half + gap, my, half, u, keyGlow[6]);
      }
   }

   private static void key(DrawContext context, TextRenderer tr, int index, float x, float y, float w, float h, float glow) {
      if(org.geek.geeked.client.gui.LiquidGlass.styled()) {
         org.geek.geeked.client.gui.LiquidGlass.panel(context,x,y,w,h,5,0xf00d0a13);
         if(glow>.01f)org.geek.geeked.client.gui.LiquidGlass.bubble(context,x,y,w,h,org.geek.geeked.client.MenuConfig.accentRgb,glow,true);
      }else GeekedGfx.roundedRect(context, x, y, w, h, 4.0F, GeekedGfx.blend(PANEL, 0xE6F2EEFA, glow));
      if (index >= 0) {
         Label label = KEY_LABELS[index];
         Text text = label.of(tr, KEY_NAMES[index]);
         GeekedGfx.drawTextF(context, tr, text, x + (w - label.width) / 2.0F, GeekedGfx.textY(y + h / 2.0F, 6.0F), (org.geek.geeked.client.gui.LiquidGlass.styled()?-1:GeekedGfx.blend(TEXT, 0xFF0D0A13, glow)));
      }
   }

   private static void armor(DrawContext context, MinecraftClient client, int sw, int sh) {
      boolean outline = OutlineLook.on();
      float w = outline ? 79.0F : 76.0F, h = outline ? 22.0F : 18.0F;
      int x = HudEditor.x("armor", 6, w, sw);
      int y = HudEditor.y("armor", 6, h, sh);
      HudEditor.box("armor", x, y, w, h);
      long now = System.nanoTime();
      if (outline) {
         int worn = 0;
         for (EquipmentSlot slot : ARMOR) if (!client.player.getEquippedStack(slot).isEmpty()) worn++;
         if (worn > 0) org.geek.geeked.client.gui.LiquidGlass.panel(context, x, y, worn * 19 + 3, 22, 6, -1);
         x += 3;
         y += 2;
      }
      for (int i = 0; i < 4; i++) {
         ItemStack stack = client.player.getEquippedStack(ARMOR[i]);
         if (stack.isEmpty()) {
            continue;
         }
         context.drawItem(stack, x, y);
         if (stack.isDamageable()) {
            float ratio = GeekedGfx.clamp(1.0F - (float)stack.getDamage() / Math.max(1, stack.getMaxDamage()));
            int base = ratio < 0.2F ? 0xFFE5534B : GeekedGfx.blend(0xFFE5534B, 0xFFB9A7FF, GeekedGfx.clamp((ratio - 0.2F) / 0.8F));
            float pulse = 1.0F - GeekedGfx.clamp((now - pulseAt[i]) / 380000000.0F);
            int col = GeekedGfx.blend(base, 0xFFFFFFFF, pulse * 0.85F);
            int barY = y + 16;
            int thick = 1 + (pulse > 0.05F ? 1 : 0);
            context.fill(x + 1, barY, x + 15, barY + thick, 0x99000000);
            context.fill(x + 1, barY, x + 1 + Math.round(14.0F * ratio), barY + thick, col);
         }
         x += 19;
      }
   }

   private static void edge(DrawContext context, int sw, int sh) {
      float t = (System.nanoTime() - edgeAt) / 1.0E6F / EDGE_MS;
      if (t >= 1.0F || edgeAt == 0L) {
         return;
      }
      float a = edgeStrength * (1.0F - t) * (1.0F - t) * 0.55F;
      for (int i = 0; i < 5; i++) {
         int c = GeekedGfx.withAlpha(0xFFD93A3A, a * (1.0F - i / 5.0F));
         context.fill(0, i, sw, i + 1, c);
         context.fill(0, sh - 1 - i, sw, sh - i, c);
         context.fill(i, i + 1, i + 1, sh - i - 1, c);
         context.fill(sw - 1 - i, i + 1, sw - i, sh - i - 1, c);
      }
   }

   private static void marker(DrawContext context, int sw, int sh) {
      float t = (System.nanoTime() - hitAt) / 1.0E6F / HIT_MS;
      if (t >= 1.0F || hitAt == 0L) {
         return;
      }
      float cx = sw / 2.0F;
      float cy = sh / 2.0F;
      float dist = 3.5F + 3.0F * GeekedGfx.easeOut(t);
      int color = GeekedGfx.withAlpha(0xFFFFFFFF, 1.0F - t * t);
      for (int k = 0; k < 4; k++) {
         float ang = (float)(Math.PI / 4.0 + k * Math.PI / 2.0);
         GeekedGfx.line(context, cx + (float)Math.cos(ang) * dist, cy + (float)Math.sin(ang) * dist, 3.2F, 0.9F, ang, color);
      }
   }

   private static void targetBar(DrawContext context, int sw, int sh) {
      boolean live = target != null && (System.nanoTime() - targetAt) / 1.0E6F < TARGET_MS;
      TARGET_SHOW.to(live ? 1.0F : 0.0F);
      float show = TARGET_SHOW.get();
      if (target == null || show < 0.02F) {
         return;
      }
      if (target.isAlive()) {
         TARGET_HP.to(hpRatio(target));
      }
      float hp = GeekedGfx.clamp(TARGET_HP.get());
      float alpha = GeekedGfx.clamp(show);
      float w = 54.0F;
      float x = sw / 2.0F - w / 2.0F;
      float y = sh / 2.0F + 18.0F + (1.0F - show) * 3.0F;
      GeekedGfx.roundedRect(context, x - 1.0F, y - 1.0F, w + 2.0F, 4.0F, 2.0F, GeekedGfx.withAlpha(0xFF0D0A13, 0.7F * alpha));
      int fill = hp < 0.3F ? 0xFFE5534B : TEXT;
      GeekedGfx.roundedRect(context, x, y, Math.max(1.0F, w * hp), 2.0F, 1.0F, GeekedGfx.withAlpha(fill, alpha));
   }
}
