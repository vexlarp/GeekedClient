package org.geek.geeked.client.gui;

import net.minecraft.client.gui.screen.Screen;
import org.geek.geeked.client.GeekedConfig;
import org.geek.geeked.client.HitParticles;
import static org.geek.geeked.client.GeekedConfig.*;

final class ParticleScreen extends GlassScreen {
   ParticleScreen(Screen parent) {
      super(parent,"Hit Particles");
      option("Shape",()->HitParticles.SHAPES[particleShape],()->particleShape=(particleShape+1)%HitParticles.SHAPES.length);
      colour("Colour",()->particleColor,v->particleColor=v,true);
      slider("Count",1,48,()->(float)particleCount,v->particleCount=Math.round(v));
      slider("Size",.35f,2.5f,()->particleSize,v->particleSize=v);
      slider("Spread",.25f,2,()->particleSpread,v->particleSpread=v);
      slider("Duration",.2f,1.8f,()->particleLife,v->particleLife=v);
      option("Gravity",()->particleGravity?"On":"Off",()->particleGravity=!particleGravity);
   }

   @Override protected void save(){GeekedConfig.save();}
}
