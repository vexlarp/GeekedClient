package org.geek.geeked.client.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.client.gui.Click;
import net.minecraft.text.Text;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import org.geek.geeked.client.GeekedGfx;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.GeekedTheme;
import org.geek.geeked.client.GeekedLang;
import org.geek.geeked.client.GeekedSettingsButton;
import org.geek.geeked.client.GeekedSounds;
import org.geek.geeked.client.MenuConfig;
import org.geek.geeked.client.clean.CleanHud;
import org.geek.geeked.client.clean.HudEditor;
import org.geek.geeked.client.sky.SkyStyle;

public abstract class GlassScreen extends FixedScreen {
   private static final int ROW = 26;
   private static final int HEAD = 44;
   private static final int FOOT = 32;
   private static final int MAX_ROWS = 4;
   private static final int RAIL = 92;
   private static final int SLIDER = 96;
   private static final int CHOICE = 57;

   private int sliderW() {
      return this.docked ? 64 : (this.preview() ? Math.min(SLIDER,this.panelWidth()-112) : SLIDER);
   }
   private static final float CLOSE_MS = 150.0F;
   protected final Screen parent;
   private final List<GlassScreen.Item> items = new ArrayList<>();
   final List<String> tabs = new ArrayList<>();
   private long openedAt;
   private long closingAt;
   private long lastFrame;
   private float scrollPos;
   private float tabY = -1.0F;
   private float scrollTarget;
   private boolean barDrag;
   GeekedSettingsButton settings;
   ModuleMenu menu;
   private InlineColorPicker picker;
   private float barGrab;
   private GlassScreen.Item dragging;
   private static final Map<String, Integer> LAST_TAB = new HashMap<>();
   private static final Map<String, Integer> LAST_SUB = new HashMap<>();
   final Map<Integer, List<String>> subs = new HashMap<>();
   private final int[] subPick = new int[16];
   private List<GlassScreen.Item> cache;
   private int cacheTab = -1;
   private int cacheSub = -1;
   private int visCache = -1;
   private int visHeight = -1;
   private float subX = -1.0F;
   int tab;
   private boolean restored;
   private boolean docked;
   private int dockX;
   private int dockW;

   protected GlassScreen(Screen parent, String title) {
      super(Text.literal(title));
      this.parent = parent;
   }

   protected void category(String name) {
      this.tabs.add(name);
   }

   protected void sub(String name) {
      this.subs.computeIfAbsent(Math.max(0, this.tabs.size() - 1), k -> new ArrayList<>()).add(name);
   }

   private boolean hasSubs(int t) {
      return this.subs.containsKey(t);
   }

   int currentSub() {
      return this.tab >= 0 && this.tab < this.subPick.length && this.hasSubs(this.tab) ? this.subPick[this.tab] : 0;
   }

   private int listOff() {
      return this.hasSubs(this.tab) ? ROW : 0;
   }

   private GlassScreen.Item add(String name) {
      GlassScreen.Item item = new GlassScreen.Item();
      item.name = name;
      item.group = Math.max(0, this.tabs.size() - 1);
      List<String> own = this.subs.get(item.group);
      item.sub = own == null ? 0 : Math.max(0, own.size() - 1);
      this.items.add(item);
      return item;
   }

   protected void module(String name, BooleanSupplier on, Runnable toggle, Runnable settings) {
      GlassScreen.Item item = this.add(name);
      item.on = on;
      item.press = toggle;
      item.settings = settings;
   }

   protected void option(String name, Supplier<String> value, Runnable press) {
      GlassScreen.Item item = this.add(name);
      item.value = value;
      item.press = press;
   }

   protected void themeChooser() {
      this.add("Style").themes = true;
   }

   protected void layoutChooser() {
      this.add("Layout").layouts = true;
   }

   void selectPage(int page, int sub) {
      this.tab = page;
      if (sub >= 0) this.subPick[page] = sub;
      String key = this.getClass().getName() + ":" + this.title.getString();
      LAST_TAB.put(key, page);
      LAST_SUB.put(key + ":" + page, this.currentSub());
      this.scrollPos = this.scrollTarget = 0;
   }

   protected void choice(String name, Supplier<SkyStyle> sky, BooleanSupplier selected, Runnable press) {
      GlassScreen.Item item = this.add(name);
      item.sky = sky;
      item.selected = selected;
      item.press = press;
   }

   protected void colour(String name, Supplier<Integer> get, Consumer<Integer> set, boolean rainbow) {
      this.option(
         name,
         () -> get.get() < 0 ? "Rainbow" : String.format("#%06X", get.get()),
         () -> {
            this.picker = new InlineColorPicker(this.textRenderer, name, get.get(), set, rainbow);
            this.attachPicker();
         }
      );
      Item item = this.items.getLast();
      item.rgb = get;
      item.change = set;
      item.rainbow = rainbow;
   }

   private void attachPicker() {
      this.picker.layout(this.rowX(),this.top()+HEAD,this.rowW(),this.listH());
      this.addSelectableChild(this.picker.hex);
   }

   protected void slider(String name, float min, float max, Supplier<Float> get, Consumer<Float> set) {
      GlassScreen.Item item = this.add(name);
      item.min = min;
      item.max = max;
      item.get = get;
      item.set = set;
   }

   public static int accent() {
      if (OutlineLook.on()) return OutlineLook.accent() & 0xffffff;
      return MenuConfig.accentRgb == 9133302 ? SkyStyle.BLOSSOM.accent : MenuConfig.accentRgb;
   }

   protected abstract void save();

   protected String note() {
      return "";
   }

   protected boolean preview() {
      return false;
   }

   private int rail() {
      return this.tabs.isEmpty() ? 0 : RAIL;
   }

   public void dock(Screen host, int x, int w) {
      this.docked = true;
      this.dockX = x;
      this.dockW = w;
      if (this.width != host.width || this.height != host.height) {
         this.init(host.width, host.height);
      }
   }

   /** The style row needs room for every choice. */
   protected boolean wide() { return false; }

   private int panelWidth() {
      if (this.docked) {
         return this.dockW;
      }

      return this.preview() ? Math.min(220, this.uiWidth - 124) : Math.min(this.uiWidth - 16, this.rail() > 0 ? 372 : this.wide() ? 304 : 260);
   }

   List<GlassScreen.Item> shown() {
      int sub = this.currentSub();
      if (this.cache == null || this.cacheTab != this.tab || this.cacheSub != sub) {
         this.cacheTab = this.tab;
         this.cacheSub = sub;
         if (this.tabs.isEmpty()) {
            this.cache = this.items;
         } else {
            boolean subbed = this.hasSubs(this.tab);
            List<GlassScreen.Item> out = new ArrayList<>();
            for (GlassScreen.Item i : this.items) {
               if (i.group == this.tab && (!subbed || i.sub == sub)) {
                  out.add(i);
               }
            }
            this.cache = out;
         }
      }
      return this.cache;
   }

   protected int rowLimit() {
      return MAX_ROWS;
   }

   private int visible() {
      if (this.visHeight == this.uiHeight && this.visCache > 0) {
         return this.visCache;
      }
      int most = this.tabs.isEmpty() ? this.items.size() : this.tabs.size();
      for (int t = 0; t < this.tabs.size(); t++) {
         List<String> own = this.subs.get(t);
         int n = own == null ? 0 : own.size();
         int[] counts = new int[Math.max(1, n)];
         for (GlassScreen.Item i : this.items) {
            if (i.group == t) {
               counts[Math.min(i.sub, counts.length - 1)]++;
            }
         }
         int widest = 0;
         for (int c : counts) {
            widest = Math.max(widest, c);
         }
         most = Math.max(most, widest + (n > 0 ? 1 : 0));
      }
      this.visHeight = this.uiHeight;
      this.visCache = Math.max(1, Math.min(Math.min(most, this.preview() ? 12 : this.rowLimit()), (this.uiHeight - HEAD - FOOT - 16) / ROW));
      return this.visCache;
   }

   private int panelHeight() {
      return HEAD + this.visible() * ROW + FOOT;
   }

   private int left() {
      if (this.docked) {
         return this.dockX;
      }

      return this.preview() ? Math.max(10, (this.uiWidth - this.panelWidth() - 318) / 2) : (this.uiWidth - this.panelWidth()) / 2;
   }

   protected final int previewLeft() {
      return this.left() + this.panelWidth() + 8;
   }

   protected final int previewRight() {
      return this.uiWidth - this.left();
   }

   private int top() {
      return (this.uiHeight - this.panelHeight()) / 2;
   }

   private int rowX() {
      return this.left() + this.rail() + 6;
   }

   private int rowW() {
      return this.panelWidth() - this.rail() - 12;
   }

   protected void init() {
      super.init();
      this.openedAt = this.lastFrame = System.nanoTime();
      this.closingAt = 0L;
      this.dragging = null;
      this.barDrag = false;
      this.tabY = this.subX = -1;
      this.visHeight = -1;
      this.cache = null;
      if (!this.restored) {
         this.restored = true;
         String key = this.getClass().getName() + ":" + this.title.getString();
         this.tab = LAST_TAB.getOrDefault(key, 0);
         for (int t = 0; t < this.tabs.size() && t < this.subPick.length; t++) {
            List<String> own = this.subs.get(t);
            if (own != null) {
               this.subPick[t] = Math.max(0, Math.min(own.size() - 1, LAST_SUB.getOrDefault(key + ":" + t, 0)));
            }
         }
      }

      if (this.tab >= this.tabs.size() || this.tab < 0) {
         this.tab = 0;
      }
      this.scrollPos = this.scrollTarget = Math.min(this.scrollTarget, this.maxScroll());
      if (this.picker != null) this.attachPicker();
   }

   protected final void addSettingsButton() {
      this.settings = this.addSelectableChild(new GeekedSettingsButton(this, 1, true));
      this.settings.setPosition(this.left() + this.panelWidth() - 36, this.top() + 10);
   }

   private static float approach(float from, float to, float amount) {
      return Math.abs(to - from) < 0.002F ? to : from + (to - from) * amount;
   }

   public void renderBackground(DrawContext context, int mx, int my, float delta) {
      if (LiquidGlass.styled() && this.client.world != null) {
         context.fillGradient(0,0,this.width,this.height,0x31090420,0x65090420);
         return;
      }
      super.renderBackground(context, mx, my, delta);
      context.fill(0, 0, this.width, this.height, 1073741824 | SkyStyle.BLOSSOM.zenith);
   }

   @Override
   public void removed() {
      LiquidGlass.release();
      super.removed();
   }

   protected void renderUi(DrawContext context, int mx, int my, float delta) {
      long now = System.nanoTime();
      float dt = Math.min(0.1F, (float)(now - this.lastFrame) / 1.0E9F);
      this.lastFrame = now;
      CleanHud.elements(context);
      float ease = 1.0F - (float)Math.exp(-dt * 14.0F);
      float age = GeekedGfx.millisSince(this.openedAt);
      float in = GeekedGfx.easeOut(age / 220.0F);
      float out = this.closingAt == 0L ? 0.0F : GeekedGfx.easeInOut(GeekedGfx.millisSince(this.closingAt) / 150.0F);
      float alpha = in * (1.0F - out);
      if (this.menu != null) {
         this.menu.render(context, mx, my, delta, alpha, dt);
         return;
      }
      SkyStyle sky = SkyStyle.BLOSSOM;
      List<GlassScreen.Item> list = this.shown();
      int rows = this.visible();
      int off = this.listOff();
      int count = rows - off / ROW;
      this.scrollTarget = Math.max(0.0F, Math.min(this.scrollTarget, this.maxScroll()));
      this.scrollPos = approach(this.scrollPos, this.scrollTarget, 1.0F - (float)Math.exp(-dt * 18.0F));
      int x = this.left();
      int y = this.top();
      int w = this.panelWidth();
      int h = this.panelHeight();
      int railTop = y + HEAD;
      int railH = rows * ROW;
      int listTop = railTop + off;
      int listH = count * ROW;
      context.getMatrices().pushMatrix();
      context.getMatrices().translate(0.0F, 10.0F * (1.0F - in) + 10.0F * out);
      GeekedGfx.glowEllipse(context, x - 40, y - 30, w + 80, h + 60, accent(), 0.18F * alpha);
      if (LiquidGlass.styled()) {
         LiquidGlass.window(context, x, y, w, h, accent(), alpha, true);
      } else {
         boolean flat = GeekedConfig.theme==1;
         GeekedGfx.roundedRect(context,x,y,w,h,flat ? 3 : 18,GeekedGfx.withAlpha(flat ? 0xFF17171D : 0xFF191724,alpha));
         if (!flat) GeekedGfx.roundedRing(context,x,y,w,h,18,1,GeekedGfx.withAlpha(0x507E7598,alpha),GeekedGfx.withAlpha(0x305F5871,alpha));
      }
      GeekedGfx.logo(context, x + 14, y + 11, 20, GeekedGfx.withAlpha(-1, alpha));
      String heading = this.picker == null ? this.title.getString() : this.picker.name;
      GeekedUi.text(context, GeekedGfx.fit(this.textRenderer, GeekedLang.t(heading), false, w-90), x + 40, y + 21, GeekedGfx.withAlpha(-1, alpha));
      if (this.settings != null) {
         this.settings.setAlpha(alpha);
         this.settings.render(context, mx, my, delta);
      } else {
         MenuIcons.draw(context,"close", x+w-22, y+21, 12, alpha);
      }
      if (this.rail() > 0) {
         float want = railTop + this.tab * ROW;
         this.tabY = this.tabY < 0.0F ? want : approach(this.tabY, want, ease);
         context.fill(x + RAIL, railTop, x + RAIL + 1, railTop + railH, GeekedGfx.withAlpha(822083583, alpha));
         pill(context, x + 8, this.tabY + 2.0F, RAIL - 16, ROW - 4, 0xE6000000 | accent(), alpha);

         for (int t = 0; t < this.tabs.size(); t++) {
            GeekedUi.text(
               context,
               GeekedGfx.small(GeekedLang.t(this.tabs.get(t))),
               x + 20,
               railTop + t * ROW + ROW / 2,
               GeekedGfx.withAlpha(t == this.tab ? -1 : muted(), alpha)
            );
         }
      }

      int rx = this.rowX();
      int rw = this.rowW();
      if (off > 0) {
         List<String> names = this.subs.get(this.tab);
         int n = names.size();
         float pw = (float)rw / n;
         float wantX = rx + this.subPick[this.tab] * pw;
         this.subX = this.subX < 0.0F ? wantX : approach(this.subX, wantX, ease);
         pill(context, this.subX + 2.0F, railTop + 3.0F, pw - 4.0F, ROW - 6.0F, 0xCC000000 | accent(), alpha);
         for (int i = 0; i < n; i++) {
            this.centred(context, GeekedLang.t(names.get(i)), rx + pw * i + pw / 2.0F, railTop + ROW / 2, GeekedGfx.withAlpha(i == this.subPick[this.tab] ? -1 : muted(), alpha));
         }
      }
      if (this.picker != null) {
         this.picker.render(context,mx,my,delta);
         this.footer(context,x,y,w,h,alpha);
         context.getMatrices().popMatrix();
         return;
      }
      GlassScreen.Item target = this.closingAt == 0L ? this.itemAt(mx, my) : null;
      context.enableScissor(rx, listTop, rx + rw, listTop + listH);

      for (int i = 0; i < list.size(); i++) {
         GlassScreen.Item item = list.get(i);
         float ry = listTop + i * ROW - this.scrollPos;
         if (!(ry > listTop + listH) && !(ry + ROW < listTop)) {
            float enter = GeekedGfx.easeOut((age - i * 25) / 220.0F);
            context.getMatrices().pushMatrix();
            context.getMatrices().translate(8.0F * (1.0F - enter), ry);
            this.row(context, item, rx, rw, item == target, ease, dt, enter * (1.0F - out), sky);
            context.getMatrices().popMatrix();
         }
      }

      context.disableScissor();
      if (this.maxScroll() > 0.0F) {
         float total = list.size() * ROW;
         float bar = Math.max(18.0F, listH * listH / total);
         float travel = listH - bar;
         float frac = this.scrollPos / this.maxScroll();
         boolean overBar = this.barDrag || mx >= x + w - 10 && mx < x + w && my >= listTop && my < listTop + listH;
         GeekedGfx.roundedRect(context, x + w - 6, listTop, 4.0F, listH, 2.0F, GeekedGfx.withAlpha(overBar ? 436207615 : 218103807, alpha));
         GeekedGfx.roundedRect(context, x + w - 6, listTop + travel * Math.max(0.0F, Math.min(1.0F, frac)), 4.0F, bar, 2.0F, GeekedGfx.withAlpha(overBar ? -1 : -2130706433, alpha));
      }

      this.footer(context,x,y,w,h,alpha);
      context.getMatrices().popMatrix();
   }

   private void footer(DrawContext context,int x,int y,int w,int h,float alpha) {
      GeekedUi.text(context, GeekedGfx.small(this.note()), x + 18, y + h - 17, GeekedGfx.withAlpha(muted(), alpha));
      pill(context, x + w - 62, y + h - 26, 50, 18, 0xFF000000 | accent(), alpha);
      this.centred(context, GeekedLang.t("Done"), x + w - 37, y + h - 17, GeekedGfx.withAlpha(-1, alpha));
   }

   private static int muted() {
      return LiquidGlass.styled() ? 0xFFDDD9EF : -6514771;
   }

   private static void pill(DrawContext ctx, float x, float y, float w, float h, int color, float alpha) {
      if (LiquidGlass.styled()) LiquidGlass.bubble(ctx,x,y,w,h,color,alpha,true);
      else GeekedGfx.roundedRect(ctx,x,y,w,h,GeekedConfig.theme==1 ? 3 : h/2,GeekedGfx.withAlpha(GeekedTheme.button(color),alpha));
   }

   private void centred(DrawContext context, String label, float cx, float cy, int color) {
      Text text = GeekedGfx.small(label);
      float width = GeekedGfx.width(MinecraftClient.getInstance().textRenderer, text);
      GeekedUi.text(context, text, cx - width / 2.0F, cy, color);
   }

   private void row(DrawContext context, GlassScreen.Item item, int x, int w, boolean hovered, float ease, float dt, float alpha, SkyStyle sky) {
      item.hover = approach(item.hover, hovered ? 1.0F : 0.0F, ease);
      boolean active = item.on != null && item.on.getAsBoolean() || item.selected != null && item.selected.getAsBoolean();
      item.lit = item.lit < 0.0F ? (active ? 1 : 0) : approach(item.lit, active ? 1.0F : 0.0F, ease);
      int fill = GeekedGfx.blend(285212671, 620756991, item.hover);
      if (item.selected != null) {
         fill = GeekedGfx.blend(fill, 1342177280 | accent(), item.lit);
      }

      if (LiquidGlass.styled()) {
         int wash = GeekedGfx.blend(0xFF8A83BD, 0xFFF9F7FF, item.hover);
         LiquidGlass.bubble(context,x,2,w,ROW-4,item.selected != null && active ? accent() : wash,alpha,item.selected != null && active);
      } else {
         if (GeekedConfig.theme==1 && !hovered) context.fill(x+6,ROW-1,x+w-6,ROW,GeekedGfx.withAlpha(0x26FFFFFF,alpha));
         else GeekedGfx.roundedRect(context, x, 2.0F, w, ROW - 4, GeekedConfig.theme==1 ? 2 : 10, GeekedGfx.withAlpha(fill, alpha));
      }
      int white = GeekedGfx.withAlpha(-724230, alpha);
      int right = x + w - 12;
      int cy = ROW / 2;
      float labelX = x + 14;
      if (item.sky != null) {
         SkyStyle swatch = item.sky.get();
         GeekedGfx.circle(context, x + 24, cy, 6.0F, GeekedGfx.withAlpha(0xFF000000 | swatch.glow, alpha));
         GeekedGfx.circle(context, x + 19, cy, 6.0F, GeekedGfx.withAlpha(0xFF000000 | swatch.accent, alpha));
         GeekedGfx.circle(context, x + 15, cy, 4.0F, GeekedGfx.withAlpha(0xFF000000 | swatch.horizon, alpha));
         labelX = x + 36;
      }

      if (this instanceof GeekedClickGui) {
         MenuIcons.draw(context,item.name,x+13,cy,12,alpha);
         labelX = x+24;
      }
      GeekedUi.text(context, GeekedGfx.small(GeekedLang.t(item.name)), labelX, cy, white);
      if (item.themes || item.layouts) {
         String[] labels = item.themes ? GeekedTheme.THEMES : MenuConfig.LAYOUTS;
         for (int i=0; i<labels.length; i++) {
            int sx = right - (labels.length - i)*CHOICE;
            int id = item.themes ? GeekedTheme.DISPLAY_ORDER[i] : i;
            boolean chosen = (item.themes ? GeekedConfig.theme : MenuConfig.layout) == id;
            if (chosen) pill(context,sx,cy-8,CHOICE,16,0xFF000000 | accent(),alpha);
            this.centred(context, labels[id], sx+CHOICE*.5F, cy, chosen ? white : GeekedGfx.withAlpha(0xFFD8D3E8,alpha));
         }
      } else if (item.selected != null) {
         if (item.lit > 0.02F) {
            GeekedGfx.circle(context, right - 4, cy, 3.0F * item.lit, white);
         }
      } else if (item.on != null) {
         int track = GeekedGfx.blend(-12962224, 0xFF000000 | accent(), item.lit);
         pill(context,right-28,cy-7,28,14,track,alpha);
         GeekedGfx.circle(context, right - 21 + 14.0F * item.lit, cy, 5.5F, white);
         if (item.settings != null) {
            for (int d = 0; d < 3; d++) {
               GeekedGfx.circle(context, right - 48 + d * 4, cy, 1.25F, white);
            }
         }
      } else if (item.set != null) {
         float v = GeekedGfx.clamp((item.get.get() - item.min) / (item.max - item.min));
         item.knob = item.knob < 0.0F ? v : approach(item.knob, v, 1.0F - (float)Math.exp(-dt * 22.0F));
         int sx = right - this.sliderW();
         GeekedGfx.roundedRect(context, sx, cy - 2.5F, this.sliderW(), 5.0F, 2.5F, GeekedGfx.withAlpha(-12962224, alpha));
         GeekedGfx.roundedRect(context, sx, cy - 2.5F, this.sliderW() * item.knob, 5.0F, 2.5F, GeekedGfx.withAlpha(0xFF000000 | accent(), alpha));
         GeekedGfx.circle(context, sx + this.sliderW() * item.knob, cy, item == this.dragging ? 6.5F : 5.0F + item.hover, white);
      } else {
         String value = item.value.get();
         Text text = GeekedGfx.small(value);
         float width = GeekedGfx.width(MinecraftClient.getInstance().textRenderer, text);
         GeekedUi.text(context, text, right - width, cy, GeekedGfx.withAlpha(-3554086, alpha));
         int swatch = hex(value);
         if (swatch >= 0) {
            GeekedGfx.circle(context, right - width - 9.0F, cy, 4.0F, GeekedGfx.withAlpha(0xFF000000 | swatch, alpha));
         }
      }
   }

   private static int hex(String v) {
      if (v.length() != 7 || v.charAt(0) != '#') {
         return -1;
      }
      try {
         return Integer.parseInt(v.substring(1), 16);
      } catch (NumberFormatException e) {
         return -1;
      }
   }

   private int listH() {
      return (this.visible() - this.listOff() / ROW) * ROW;
   }

   private float maxScroll() {
      return Math.max(0.0F, this.shown().size() * ROW - this.listH());
   }

   private void dragBar(double my) {
      float total = this.shown().size() * ROW;
      float listH = this.listH();
      float bar = Math.max(18.0F, listH * listH / total);
      float travel = Math.max(1.0F, listH - bar);
      float top = this.top() + HEAD + this.listOff();
      float frac = ((float)my - this.barGrab - top) / travel;
      this.scrollTarget = Math.max(0.0F, Math.min(1.0F, frac)) * this.maxScroll();
      this.scrollPos = this.scrollTarget;
   }

   private GlassScreen.Item itemAt(double mx, double my) {
      int off = this.listOff();
      int listTop = this.top() + HEAD + off;
      int listH = this.listH();
      if (!(mx < this.rowX()) && !(mx >= this.rowX() + this.rowW()) && !(my < listTop) && !(my >= listTop + listH)) {
         int index = (int)((my - listTop + this.scrollPos) / ROW);
         List<GlassScreen.Item> list = this.shown();
         return index >= 0 && index < list.size() ? list.get(index) : null;
      } else {
         return null;
      }
   }

   private void slide(double mx) {
      GlassScreen.Item item = this.dragging;
      float v = GeekedGfx.clamp((float)(mx - (this.rowX() + this.rowW() - 12 - this.sliderW())) / this.sliderW());
      item.set.accept(item.min + v * (item.max - item.min));
   }

   protected boolean clickUi(Click click, boolean doubled) {
      double mx = click.x();
      double my = click.y();
      int x = this.left();
      int y = this.top();
      int w = this.panelWidth();
      if (click.button() <= 1 && this.closingAt == 0L) {
         if (this.settings != null && super.clickUi(click, doubled)) return true;
         if (this.menu != null) {
            this.setFocused(null);
            return this.menu.click(click);
         }
         if (GeekedUi.inside(mx, my, x + w - 62, y + this.panelHeight() - 26, 50, 18)
               || GeekedUi.inside(mx,my,x+w-34,y+9,24,24)) {
            GeekedSounds.click();
            this.close();
            return true;
         } else if (this.picker != null) {
            if (super.clickUi(click,doubled)) return true;
            this.setFocused(null);
            if (this.picker.click(click)) this.close();
            return true;
         } else {
            for (int t = 0; t < this.tabs.size(); t++) {
               if (GeekedUi.inside(mx, my, x + 8, y + HEAD + t * ROW, RAIL - 16, ROW)) {
                  if (this.tab != t) {
                     this.tab = t;
                     this.subX = -1.0F;
                     LAST_TAB.put(this.getClass().getName() + ":" + this.title.getString(), t);
                     this.scrollTarget = 0.0F;
                     this.scrollPos = 0.0F;
                     this.openedAt = System.nanoTime() - 180000000L;
                     GeekedSounds.click();
                  }

                  return true;
               }
            }

            if (this.listOff() > 0 && GeekedUi.inside(mx, my, this.rowX(), y + HEAD, this.rowW(), ROW)) {
               int n = this.subs.get(this.tab).size();
               int pick = Math.max(0, Math.min(n - 1, (int)((mx - this.rowX()) * n / this.rowW())));
               if (pick != this.subPick[this.tab]) {
                  this.subPick[this.tab] = pick;
                  LAST_SUB.put(this.getClass().getName() + ":" + this.title.getString() + ":" + this.tab, pick);
                  this.scrollTarget = 0.0F;
                  this.scrollPos = 0.0F;
                  this.openedAt = System.nanoTime() - 180000000L;
                  GeekedSounds.click();
               }
               return true;
            }

            if (click.button() == 0 && this.maxScroll() > 0.0F && mx >= x + w - 10 && mx < x + w) {
               int listTop = y + HEAD + this.listOff();
               if (my >= listTop && my < listTop + this.listH()) {
                  float listH = this.listH();
                  float bar = Math.max(18.0F, listH * listH / (this.shown().size() * ROW));
                  float barTop = listTop + (listH - bar) * (this.scrollPos / this.maxScroll());
                  this.barGrab = my >= barTop && my < barTop + bar ? (float)my - barTop : bar / 2.0F;
                  this.barDrag = true;
                  this.dragBar(my);
                  return true;
               }
            }

            GlassScreen.Item item = this.itemAt(mx, my);
            if (item == null) {
               // empty space: grab a HUD under the cursor so it can be dragged
               return click.button() == 0 && HudEditor.press(mx, my);
            } else {
               int right = this.rowX() + this.rowW() - 12;
               if (item.themes || item.layouts) {
                  int count = item.themes ? GeekedTheme.THEMES.length : MenuConfig.LAYOUTS.length;
                  int current = item.themes ? GeekedConfig.theme : MenuConfig.layout;
                  double start = right - count * CHOICE;
                  int target = (current + 1) % count;
                  if (mx >= start && mx < right) {
                     int i = (int)((mx-start)/CHOICE);
                     target = item.themes ? GeekedTheme.DISPLAY_ORDER[i] : i;
                  }
                  if (target != current) {
                     if (item.themes) GeekedConfig.theme = target;
                     else MenuConfig.layout = target;
                     if (!LiquidGlass.enabled()) LiquidGlass.release();
                     GeekedSounds.click();
                     this.save();
                  }
                  return true;
               }
               if (item.settings == null || click.button() != 1 && (!(mx >= right - 54) || !(mx < right - 32))) {
                  if (item.set == null) {
                     item.press.run();
                     GeekedSounds.click();
                     this.save();
                  } else if (mx >= right - this.sliderW() - 4) {
                     this.dragging = item;
                     this.slide(mx);
                  }
               } else {
                  GeekedSounds.click();
                  item.settings.run();
               }

               return true;
            }
         }
      } else {
         return false;
      }
   }

   protected boolean dragUi(Click click, double dx, double dy) {
      if (this.menu != null) return this.menu.drag(click) || super.dragUi(click,dx,dy);
      if (this.picker != null) return this.picker.drag(click) || super.dragUi(click,dx,dy);
      if (this.barDrag) {
         this.dragBar(click.y());
         return true;
      }

      if (this.dragging == null) {
         return false;
      } else {
         this.slide(click.x());
         return true;
      }
   }

   protected boolean releaseUi(Click click) {
      if (this.menu != null) this.menu.release();
      if (this.picker != null) this.picker.release();
      this.barDrag = false;
      if (this.dragging != null) {
         this.dragging = null;
         this.save();
      }

      return super.releaseUi(click);
   }

   protected boolean scrollUi(double mx, double my, double horizontal, double vertical) {
      if (this.menu != null) return this.menu.scroll(mx,my,vertical);
      if (this.picker != null) return true;
      this.scrollTarget = Math.max(0.0F, Math.min(this.maxScroll(), this.scrollTarget - (float)vertical * ROW * 1.5F));
      return true;
   }

   @Override
   public boolean keyPressed(net.minecraft.client.input.KeyInput input) {
      if (this.menu != null && this.menu.key(input.key())) return true;
      if (this.picker != null && (input.key()==257 || input.key()==335 || input.key()==256)) {
         this.close();
         return true;
      }
      return super.keyPressed(input);
   }

   public void close() {
      if (this.picker != null) {
         this.setFocused(null);
         this.remove(this.picker.hex);
         this.picker = null;
         this.save();
         return;
      }
      if (this.closingAt == 0L) {
         this.save();
         this.closingAt = System.nanoTime();
      }
   }

   public void tick() {
      if (this.closingAt != 0L && GeekedGfx.millisSince(this.closingAt) >= 150.0F) {
         this.client.setScreen(this.parent);
      }
   }

   public boolean shouldPause() {
      return false;
   }

   static final class Item {
      boolean themes;
      boolean layouts;
      Supplier<Integer> rgb;
      Consumer<Integer> change;
      boolean rainbow;
      float displayed=Float.NaN;
      String formatted;
      String name;
      Supplier<String> value;
      Runnable press;
      Runnable settings;
      Supplier<Float> get;
      Consumer<Float> set;
      float min;
      float max;
      BooleanSupplier on;
      BooleanSupplier selected;
      Supplier<SkyStyle> sky;
      int group;
      int sub;
      float lit = -1.0F;
      float hover;
      float knob = -1.0F;
   }
}
