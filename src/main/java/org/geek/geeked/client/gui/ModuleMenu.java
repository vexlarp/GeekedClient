package org.geek.geeked.client.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Text;
import org.geek.geeked.client.*;
import org.geek.geeked.client.clean.CleanConfig;
import org.geek.geeked.client.clean.HudEditor;
import org.geek.geeked.client.gui.GlassScreen.Item;
import org.lwjgl.glfw.GLFW;

/** The three layouts share the same module definitions and input handling. */
final class ModuleMenu {
   private final GeekedClickGui owner;
   private final int layout;
   private boolean side,compact;
   private final PreviewPane preview=new PreviewPane();
   private int pickerTop,pickerEnd,pickerX,pickerRight;
   private int x, y, w, h, rail, body, bottom, left, right;
   private final TextRenderer font = MinecraftClient.getInstance().textRenderer;
   private final ArrayList<Hit> hits = new ArrayList<>();
   private final float[] tabHover = new float[4];
   private float tabPosition;
   private float moduleOffset, moduleTarget, moduleMax, fieldOffset, fieldTarget, fieldMax;
   private int splitAt, sliderX, sliderWidth;
   private Item selected, slider, colour;
   private InlineColorPicker picker;
   private GlassScreen controls;
   private DrawContext ctx;
   private int mx, my;
   private float fade, follow, reveal=1;
   private boolean fieldActive, colorDirty;
   private float expansion;

   private interface Action { void run(int button); }
   private record Hit(int x, int y, int width, int height, Action action) {}

   ModuleMenu(GeekedClickGui owner, int layout) {
      this.owner=owner;
      this.layout=layout;
      bounds(false);
   }

   private void bounds(boolean config) {
      side=!config&&layout==0;
      compact=!config&&layout==1;
      w=Math.min(owner.uiWidth-16, config?542:compact?418:side?566:500);
      h=Math.min(owner.uiHeight-16, config?358:compact?252:320);
      x=(owner.uiWidth-w)/2;
      y=(owner.uiHeight-h)/2;
      rail=side ? (w<455 ? 40 : 88) : 0;
      body=y+40;
      bottom=y+h-26;
      left=x+rail+10;
      right=x+w-10;
      tabPosition=owner.tab;
      owner.settings.setPosition(x+w-64,y+8);
   }

   void start() {
      release();
      closeColour();
      selected=null;
      controls=null;
      moduleOffset=moduleTarget=fieldOffset=fieldTarget=0;
      bounds(false);
      preview.reset("");
      hits.clear();
   }

   boolean configuring() { return selected!=null; }
   String selection() { return selected==null?"":selected.name; }
   void reopen(String name) {
      if(!name.isEmpty())for(Item row:owner.shown())if(row.name.equals(name)){select(row);break;}
   }

   private void back() {
      float scroll=moduleTarget;
      start();
      moduleOffset=moduleTarget=scroll;
      GeekedSounds.click();
   }

   boolean contains(double mx,double my) {
      return GeekedUi.inside(mx,my,x,y,w,h);
   }

   private void select(Item item) {
      if (item.settings==null) return;
      closeColour();
      release();
      hits.clear();
      selected=item;
      bounds(true);
      preview.reset(item.name);
      fieldOffset=fieldTarget=0;
      reveal=0;
      item.settings.run();
   }

   void configure(GlassScreen screen) {
      controls=screen;
      if (selected!=null && (owner.tab==0||selected.name.equals("Hit Particles")) && h>=280) {
         for (Item row:screen.shown()) if(row.rgb!=null) { openColour(row); break; }
      }
   }

   private void closeColour() {
      if (picker!=null) owner.detach(picker.hex);
      picker=null;
      colour=null;
   }

   private void openColour(Item row) {
      closeColour();
      colour=row;
      expansion=0;
      picker=new InlineColorPicker(font,row.name,row.rgb.get(),value -> {
         row.change.accept(value);
         colorDirty=true;
      },row.rainbow);
      picker.hex.visible=false;
      owner.attach(picker.hex);
   }

   private void switchPage(int tab,int sub) {
      owner.selectPage(tab,sub);
      start();
      GeekedSounds.click();
   }

   private int color(int c) { return GeekedGfx.withAlpha(c,fade); }

   private void icon(String key,int cx,int cy,int size) {
      MenuIcons.draw(ctx,key,cx,cy,size,fade);
   }

   private void label(String value,int x,int cy,int max,int rgb,boolean centered,boolean large) {
      if (max<5) return;
      Text t=GeekedGfx.fit(font,value,!large,max);
      float pos=centered ? x-GeekedGfx.width(font,t)*.5f : x;
      GeekedUi.text(ctx,t,pos,cy,color(rgb));
   }

   private void text(String s,int x,int cy,int max) { label(s,x,cy,max,-1,false,false); }

   private void hit(int x,int y,int w,int h,Action action) {
      if (w>0 && h>0) hits.add(new Hit(x,y,w,h,action));
   }

   private void clippedHit(int x,int y,int w,int h,int top,int end,Action action) {
      int start=Math.max(y,top);
      hit(x,start,w,Math.min(end,y+h)-start,action);
   }

   private boolean over(int x,int y,int w,int h) { return GeekedUi.inside(mx,my,x,y,w,h); }

   private float approach(float a,float b) { return Math.abs(a-b)<.004f ? b : a+(b-a)*follow; }

   private void surface(int x,int y,int w,int h,boolean active,float hover) {
      int accent=GlassScreen.accent();
      if (LiquidGlass.styled()) {
         int tint=active ? accent : GeekedGfx.blend(0xFF9690BE,0xFFFFFFFF,hover);
         LiquidGlass.bubble(ctx,x,y,w,h,tint,fade,active);
      } else {
         int fill=active ? GeekedTheme.button(accent) : GeekedGfx.blend(0xFF2C293B,0xFF454158,hover);
         float radius=GeekedConfig.theme==1 ? 2 : Math.min(10,h/2f);
         GeekedGfx.roundedRect(ctx,x,y,w,h,radius,color(fill));
      }
   }

   private void toggle(Item item,int cx,int cy) {
      boolean on=item.on.getAsBoolean();
      item.lit=item.lit<0 ? (on?1:0) : approach(item.lit,on?1:0);
      int tint=GeekedGfx.blend(0xFF424057,0xFF000000|GlassScreen.accent(),item.lit);
      if (item==selected && !LiquidGlass.styled()) {
         GeekedGfx.roundedRect(ctx,cx-11.75f,cy-6.75f,23.5f,13.5f,6.75f,color(0x88FFFFFF));
         tint=GeekedGfx.blend(tint,0xFF131125,.32f);
      }
      if (LiquidGlass.styled()) LiquidGlass.bubble(ctx,cx-11,cy-6,22,12,tint,fade,true);
      else GeekedGfx.roundedRect(ctx,cx-11,cy-6,22,12,6,color(tint));
      GeekedGfx.circle(ctx,cx-5+10*item.lit,cy,4.35f,color(-1));
   }

   private void press(Item item) {
      if (item.press==null) return;
      if (GeekedConfig.streamMode && item.name.equals("Motion Blur")) {
         if (selected!=item) select(item);
         GeekedSounds.click();
         return;
      }
      if (picker!=null && (item.name.equals("Style") || item.name.equals("Gradient")
              || item.name.equals("3D settings"))) closeColour();
      item.press.run();
      if (item.on!=null) GeekedSounds.toggle(item.on.getAsBoolean());
      else GeekedSounds.click();
      if (item.on!=null) owner.saveModule(item.name);
      else if(controls!=null) controls.save();
      else CleanConfig.save();
      if (item.name.equals("Wing settings")) {
         closeColour();
         for (Item row:controls.shown()) if(row.rgb!=null) {openColour(row);break;}
      }
   }

   void render(DrawContext context,int mouseX,int mouseY,float delta,float alpha,float dt) {
      ctx=context;
      mx=mouseX;
      my=mouseY;
      hits.clear();
      fade=CleanConfig.calm ? 1 : alpha;
      follow=CleanConfig.calm ? 1 : 1-(float)Math.exp(-19*dt);
      reveal=approach(reveal,1);
      expansion=approach(expansion,1);
      moduleOffset=approach(moduleOffset,moduleTarget);
      fieldOffset=approach(fieldOffset,fieldTarget);
      tabPosition=approach(tabPosition,owner.tab);
      if (configuring()) {
         ctx.fill(0,0,owner.uiWidth,owner.uiHeight,color(0x43050111));
         fade*=.65f+.35f*reveal;
      }
      if (LiquidGlass.styled()) {
         GeekedGfx.glowEllipse(ctx,x-36,y-25,w+72,h+50,GlassScreen.accent(),.16f*fade);
         LiquidGlass.window(ctx,x,y,w,h,GlassScreen.accent(),fade,true);
      } else {
         boolean flat=GeekedConfig.theme==1;
         GeekedGfx.roundedRect(ctx,x,y,w,h,flat?4:16,color(flat ? 0xFF17171C : 0xFF171621));
         if (!flat) GeekedGfx.roundedRing(ctx,x,y,w,h,16,1,color(0x50CAC3EF),color(0x233E3851));
      }
      header(delta);
      int top=body+8;
      if (!configuring() && owner.subs.containsKey(owner.tab)) {
         tabs(owner,owner.subs.get(owner.tab),left,top,right-left,owner.currentSub());
         top+=26;
      }
      boolean live=configuring() || owner.tab==0 && !compact;
      int space=right-left;
      int div=live ? left+(configuring()?Math.max(164,Math.round(space*.52f)):Math.round(space*.45f)):right;
      splitAt=div;
      if(configuring()) details(left+2,top,div-left-14,delta);
      else modules(left,top,div-left-(live?8:0));
      if(live){
         ctx.fill(div,body,div+1,bottom,color(0x24FFFFFF));
         preview.draw(ctx,div+1,body,right+9-div,bottom-body,mx,my,fade,follow);
      }
      footer();
      ctx=null;
   }

   private void header(float delta) {
      int cy=y+20;
      GeekedGfx.logo(ctx,x+13,cy-8,16,color(-1));
      boolean brand=side || w>=394;
      if (brand) label("GeekedClient",x+34,cy,81,-1,false,true);
      ctx.fill(x+1,body-1,x+w-1,body,color(0x24FFFFFF));
      if (side) ctx.fill(x+rail,body,x+rail+1,bottom,color(0x24FFFFFF));
      int start=x+(brand?114:34);
      int tw=side ? rail-12 : Math.min(67,(x+w-70-start)/4);
      if (!side) start+=(x+w-70-start-4*tw)/2;
      int activeX=side ? x+6 : Math.round(start+tabPosition*tw);
      int activeY=side ? Math.round(body+12+tabPosition*32) : cy-11;
      surface(activeX,activeY,side?tw:tw-2,22,true,0);
      for (int i=0;i<owner.tabs.size();i++) {
         String name=owner.tabs.get(i);
         int tx=side ? x+6 : start+i*tw, ty=side ? body+12+i*32 : cy-11;
         boolean hot=over(tx,ty,tw,22);
         tabHover[i]=approach(tabHover[i],hot?1:0);
         if (i!=owner.tab && tabHover[i]>.01f) GeekedGfx.roundedRect(ctx,tx,ty,tw-2,22,10,color(GeekedGfx.withAlpha(0x23FFFFFF,tabHover[i])));
         boolean shortTab=tw<44;
         icon(name,tx+(shortTab ? tw/2 : 11),ty+11,shortTab?14:10);
         if (!shortTab) text(name,tx+19,ty+11,tw-20);
         final int index=i;
         hit(tx,ty,tw,22,b->switchPage(index,-1));
      }
      owner.settings.setAlpha(fade);
      owner.settings.render(ctx,mx,my,delta);
      surface(x+w-35,y+9,22,22,false,over(x+w-35,y+9,22,22)?1:0);
      icon("close",x+w-24,cy,11);
      hit(x+w-36,y+8,24,24,b->owner.close());
   }

   private void footer() {
      int cy=bottom+13;
      ctx.fill(x+1,bottom,x+w-1,bottom+1,color(0x24FFFFFF));
      if(configuring()){
         icon("back",x+17,cy,11);text("Esc   Back",x+28,cy,72);
         hit(x+4,bottom,88,25,b->back());
      } else {
         icon("mouse",x+17,cy,10);text("Toggle",x+26,cy,32);
         icon("alternate",x+65,cy,10);text("Configure",x+74,cy,46);
      }
      String key=GeekedClient.menuKey.getBoundKeyLocalizedText().getString();
      label(key+"   Close",x+126,cy,w-212,0xFFE0DBED,false,false);
      icon("theme",x+w-69,cy,10);
      text(GeekedTheme.THEMES[GeekedConfig.theme],x+w-60,cy,55);
      hit(x+w-80,bottom,75,25,b->MinecraftClient.getInstance().setScreen(new GeekedSettingsScreen(owner)));
   }

   private void tabs(GlassScreen target,List<String> names,int x,int top,int width,int active) {
      int n=names.size(), step=width/n;
      for(int i=0;i<n;i++) {
         int tx=x+i*step;
         if(i==active) surface(tx,top,step-3,20,true,0);
         label(GeekedLang.t(names.get(i)),tx+step/2,top+10,step-6,-1,true,false);
         final int index=i;
         hit(tx,top,step,20,b->{
            if (target==owner) switchPage(owner.tab,index);
            else { target.selectPage(index,-1);closeColour();fieldOffset=fieldTarget=0; }
         });
      }
   }
   private void modules(int x,int y,int width) {
      List<Item> list=owner.shown();
      int columns=compact ? (width>=350?3:2) : (width>350?2:1);
      int count=(list.size()+columns-1)/columns;
      int top=y+(h<240 ? 20 : 23);
      int space=bottom-top-(h<240 ? 3 : 6);
      int step=compact ? Math.clamp(space/Math.max(2,count),43,73) : Math.clamp(space/Math.max(5,count),24,42);
      int cell=(width+5)/columns;
      int size=cell-5;
      String title=GeekedLang.t(owner.tabs.get(owner.tab));
      label(title,x+5,y+10,width-52,-1,false,true);
      int total=0;
      for (Item item:list) if(item.on!=null && item.on.getAsBoolean()) total++;
      if(width>108 && !list.isEmpty() && list.getFirst().on!=null)
         label(total+" enabled",x+width-26,y+10,52,0xFFDBD5F9,true,false);
      moduleMax=Math.max(0,count*step-space);
      moduleTarget=Math.min(moduleMax,moduleTarget);
      ctx.enableScissor(x,top,x+width,top+space);
      for (int i=0;i<list.size();i++) {
         Item item=list.get(i);
         int tx=x+i%columns*cell,ty=top+i/columns*step-Math.round(moduleOffset)+2;
         int rowH=step-5,cy=ty+rowH/2;
         if(ty+rowH<=top||ty>=top+space)continue;
         boolean hot=over(tx,ty,size,rowH);
         item.hover=approach(item.hover,hot?1:0);
         if (compact && LiquidGlass.styled()) {
            LiquidGlass.tile(ctx,tx,ty,size,rowH,item.hover,fade);
         } else if (GeekedConfig.theme==1 && selected!=item) {
            ctx.fill(tx,ty,tx+size,ty+rowH,color(GeekedGfx.withAlpha(0x20FFFFFF,item.hover)));
            ctx.fill(tx,ty+rowH,tx+size,ty+rowH+1,color(0x22FFFFFF));
         } else surface(tx,ty,size,rowH,selected==item,item.hover);
         if (OutlineLook.on() && item.on!=null) OutlineLook.lit(ctx,tx,ty,size,rowH,Math.max(0,item.lit)*fade);
         String name=GeekedLang.t(item.name);
         boolean options=item.settings!=null;
         if(compact) {
            icon(item.name,tx+size/2,ty+rowH/2-7,rowH>53 ? 23 : 16);
            label(name,tx+size/2,ty+rowH-10,size-6,-1,true,false);
            if(item.on!=null)toggle(item,tx+16,ty+11);
            if(options)icon("right",tx+size-10,ty+11,11);
         } else {
            boolean narrow=size<138;
            icon(item.name,tx+(narrow?10:14),cy,size<150?13:16);
            int room=size-(options?(narrow?59:76):52);
            int start=tx+(narrow?19:26);
            if (room<68 && name.contains(" ") && GeekedGfx.width(font,GeekedGfx.small(name))>room) {
               int cut=name.lastIndexOf(' ');
               text(name.substring(0,cut),start,cy-5,room);
               text(name.substring(cut+1),start,cy+5,room);
            } else text(name,start,cy,room);
            if (item.on!=null) toggle(item,tx+size-(options?(narrow?26:31):18),cy);
            else label(item.value.get(),tx+size-22,cy,38,0xFFE4DEFF,true,false);
            if(options)icon("right",tx+size-(narrow?7:10),cy,10);
         }
         clippedHit(tx,ty,size,rowH,top,top+space,button->{
            if (options && (button==1 || mx>=tx+size-(size<138 ? 14 : 18))) {
               select(item);
               GeekedSounds.click();
            } else if (button==0) {
               press(item);

            }
         });
      }
      if(owner.tab==1 && !compact && space>step*count+26) {
         text(GeekedConfig.streamMode && GeekedConfig.fpsCeiling()>0 ? "Stream mode limits FPS to "+GeekedConfig.fpsCeiling()+" and pauses blur." : "Stream mode keeps skies, limits effects and pauses blur.",x+5,top+step*count+15,width-10);
      }
      if(owner.tab==3 && !compact && space>step*count+26) {
         text("Reduce effects pauses cosmetics, particles and blur.",x+5,top+step*count+15,width-10);
      }
      ctx.disableScissor();
      indicator(x+width+2,top,space,moduleOffset,moduleMax);
   }

   private void indicator(int x,int y,int height,float offset,float max) {
      if(max<=0) return;
      float size=Math.max(14,height*height/(height+max));
      float pos=Math.clamp(offset/max,0,1)*(height-size);
      GeekedGfx.roundedRect(ctx,x,y+pos,2,size,1,color(0x88FFFFFF));
   }

   private void details(int x,int y,int width,float delta) {
      {
         surface(x,y+1,19,19,false,over(x,y,20,20)?1:0);
         icon("back",x+9,y+10,11);
         hit(x,y,22,22,b->back());
      }
      int ix=x+34;
      icon(selected.name,ix,y+10,15);
      label(GeekedLang.t(selected.name),ix+13,y+10,x+width-ix-43,-1,false,width>200);
      if(selected.on!=null){
         toggle(selected,x+width-13,y+10);
         hit(x+width-30,y,30,22,b->press(selected));
      }
      int top=y+25;
      if(!controls.tabs.isEmpty()){
         tabs(controls,controls.tabs,x,top,width,controls.tab);
         top+=24;
      }
      int end=bottom-7,space=end-top;
      List<Item> list=controls.shown();
      // Some standalone cosmetic screens repeat the enable switch in the list.
      // This panel already places it in the module heading.
      if (!list.isEmpty() && list.getFirst().name.equalsIgnoreCase(selected.name) && selected.on!=null)
         list=list.subList(1,list.size());
      int step=space>=235?25:space>=197?23:21;
      int gradientHeight=Math.max(12,Math.round(expansion*Math.clamp(space-Math.min(7,list.size())*step-25,35,74)));
      int extra=gradientHeight+25;
      fieldMax=Math.max(0,step*list.size()+(picker==null ? 0 : extra)-space);
      fieldTarget=Math.min(fieldMax,fieldTarget);
      int ty=top-Math.round(fieldOffset)+Math.round((1-reveal)*5);
      fieldActive=false;
      pickerTop=pickerEnd=top; pickerX=x;pickerRight=x+width;
      ctx.enableScissor(x-1,top,x+width+1,end);
      float old=fade;
      fade*=.30f+.70f*reveal;
      for (Item item:list) {
         boolean open=picker!=null&&item==colour;
         int row=step+(open?extra:0);
         if(ty+row>top && ty<end) {
            int cy=ty+step/2;
            if(open) {
               pickerTop=Math.max(ty,top);pickerEnd=Math.min(ty+row,end);
               picker.expand(x+4,cy+16,width-8,gradientHeight);
               fieldActive=cy-9>=top&&cy+9<=end;
               picker.hex.visible=fieldActive;
               picker.render(ctx,mx,my,delta);
               text(GeekedLang.t("Colour"),x+2,cy,Math.max(0,width-(item.rainbow?143:82)));
               clippedHit(x,ty,width,step,top,end,b->closeColour());
            } else {
               setting(item,x,ty,width,step,top,end);
            }
            ctx.fill(x,ty+row-1,x+width,ty+row,color(0x20FFFFFF));
         }
         ty+=row;
      }
      if(picker!=null && !fieldActive) {
         picker.hex.visible=false;
         if(owner.getFocused()==picker.hex) owner.setFocused(null);
      }
      if (!controls.note().isEmpty() && ty+18<end)
         label(controls.note(),x+3,ty+13,width-6,0xffd1cbe5,false,false);
      fade=old;
      ctx.disableScissor();
      indicator(x+width+4,top,space,fieldOffset,fieldMax);
   }

   private void setting(Item item,int x,int y,int width,int h,int top,int end) {
      int cy=y+h/2;
      String name=GeekedLang.t(item.name);
      boolean hot=over(x,y,width,h);
      item.hover=approach(item.hover,hot?1:0);
      if(item.set!=null) {
         int tw=Math.clamp(width/3,58,87);
         boolean timing=item.name.equals("Timing");
         int room=timing?49:31;
         int sx=x+tw, sw=width-tw-room;
         float value=item.get.get();
         float q=GeekedGfx.clamp((value-item.min)/(item.max-item.min));
         item.knob=item.knob<0||item==slider?q:approach(item.knob,q);
         text(name,x+2,cy,tw-7);
         GeekedGfx.roundedRect(ctx,sx,cy-1.6f,sw,3.2f,1.6f,color(0x4CFFFFFF));
         GeekedGfx.roundedRect(ctx,sx,cy-1.6f,sw*item.knob,3.2f,1.6f,color(0xFFBEAAFF));
         GeekedGfx.circle(ctx,sx+sw*item.knob,cy,4.1f+.7f*item.hover,color(-1));
         if (Float.compare(value,item.displayed)!=0) {
            item.displayed=value;
            item.formatted=String.format(Locale.ROOT,"%.2f",value).replaceFirst("\\.?0+$","");
         }
         String s=item.formatted;
         if(timing) s=(value>0?"+":"")+Math.round(value)+" ms";
         else if(!item.name.equals("Count")&&!item.name.equals("Strength")) s+=item.name.equals("Duration")?"s":"×";
         label(s,x+width-(timing?22:12),cy,timing?47:25,-1,true,false);
         clippedHit(sx-5,y,sw+10,h,top,end,b->{if(b==0){slider=item;sliderX=sx;sliderWidth=sw;slide(mx);}});
         return;
      }
      if(item.rgb!=null) {
         int value=item.rgb.get();
         text(name,x+2,cy,width-83);
         surface(x+width-76,cy-9,76,18,false,item.hover);
         if(value>=0)ctx.fill(x+width-69,cy-4,x+width-61,cy+4,0xff000000|value);
         text(value<0?"Rainbow":String.format("#%06X",value),x+width-55,cy,48);
         clippedHit(x,y,width,h,top,end,b->{
            openColour(item);
            fieldTarget=Math.max(0,fieldOffset+y-top-h);
            GeekedSounds.click();
         });
         return;
      }
      String value=item.value==null?"":item.value.get();
      boolean flag=value.equals(GeekedLang.t("On")) || value.equals(GeekedLang.t("Off")) || value.equals("On") || value.equals("Off");
      if(flag || item.selected!=null) {
         boolean on=item.selected!=null ? item.selected.getAsBoolean() : value.equals("On")||value.equals(GeekedLang.t("On"));
         item.lit=item.lit<0?(on?1:0):approach(item.lit,on?1:0);
         text(name,x+2,cy,width-31);
         int tint=GeekedGfx.blend(0xFF474359,0xff000000|GlassScreen.accent(),item.lit);
         if(LiquidGlass.styled())LiquidGlass.bubble(ctx,x+width-24,cy-6,22,12,tint,fade,true);
         else GeekedGfx.roundedRect(ctx,x+width-24,cy-6,22,12,6,color(tint));
         GeekedGfx.circle(ctx,x+width-18+10*item.lit,cy,4.4f,color(-1));
      } else {
         int bw=Math.min(width*3/5,Math.max(54,(int)GeekedGfx.width(font,GeekedGfx.small(value))+26));
         text(name,x+2,cy,width-bw-6);
         surface(x+width-bw,cy-8,bw,16,false,item.hover);
         label(value,x+width-bw/2-4,cy,bw-18,-1,true,false);
         icon("right",x+width-8,cy,9);
      }
      clippedHit(x,y,width,h,top,end,b->press(item));
   }

   boolean click(Click click) {
      int button=click.button();
      mx=(int)click.x();
      my=(int)click.y();
      if(picker!=null && mx>=pickerX && mx<pickerRight && my>=pickerTop && my<pickerEnd) {
         if(picker.click(click)) {
            release();closeColour();
            return true;
         }
         if(picker.drag(click)) return true;
      }
      if ((configuring()||owner.tab==0&&!compact) && mx>splitAt && preview.click(mx,my,button))return true;
      for(int i=hits.size()-1;i>=0;i--) {
         Hit hit=hits.get(i);
         if(over(hit.x,hit.y,hit.width,hit.height)) {
            hit.action.run(button);
            return true;
         }
      }
      if (over(x,y,w,h)) return true;
      if(configuring()){back();return true;}
      return button==0 && HudEditor.press(mx,my);
   }

   private void slide(double x) {
      float t=GeekedGfx.clamp((float)(x-sliderX)/sliderWidth);
      slider.set.accept(slider.min+t*(slider.max-slider.min));
   }

   boolean drag(Click click) {
      if(preview.drag(click.x(),click.y()))return true;
      if(slider!=null) {slide(click.x());return true;}
      return picker!=null&&picker.drag(click);
   }

   void release() {
      preview.release();
      if((slider!=null||colorDirty)&&controls!=null) controls.save();
      colorDirty=false;
      slider=null;
      if(picker!=null) picker.release();
   }

   boolean scroll(double x,double y,double amount) {
      if (controls!=null) fieldTarget=(float)Math.clamp(fieldTarget-amount*30,0,fieldMax);
      else moduleTarget=(float)Math.clamp(moduleTarget-amount*36,0,moduleMax);
      return true;
   }

   boolean key(int key) {
      if(picker!=null && owner.getFocused()==picker.hex && (key==GLFW.GLFW_KEY_ESCAPE ||
         key==GLFW.GLFW_KEY_ENTER || key==GLFW.GLFW_KEY_KP_ENTER)) {
         release();
         owner.setFocused(null);
         return true;
      }
      if(key==GLFW.GLFW_KEY_ESCAPE && configuring()) {
         back();
         return true;
      }
      return false;
   }
}

