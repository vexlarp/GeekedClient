package org.geek.geeked.client.halo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.AbstractClientPlayerEntity;

final class JumpCircles {
   static final List<JumpCircles.Circle> ACTIVE = new ArrayList<>();
   private static final Map<UUID, JumpCircles.State> STATES = new HashMap<>();
   private static Object world;
   private static int generation;

   static void tick(MinecraftClient client) {
      if (client.world != world) {
         world = client.world;
         STATES.clear();
         ACTIVE.clear();
      }

      if (!HaloConfig.circles) {
         if (!ACTIVE.isEmpty() || !STATES.isEmpty()) {
            ACTIVE.clear();
            STATES.clear();
         }

         return;
      }

      if (client.world != null && client.player != null && !client.isPaused()) {
         long now = System.currentTimeMillis();
         for(int i=ACTIVE.size()-1;i>=0;i--)
            if(now-ACTIVE.get(i).born()>HaloConfig.duration*1000)ACTIVE.remove(i);
         generation++;
         var players=client.world.getPlayers();
         boolean others=HaloConfig.others && !org.geek.geeked.client.GeekedConfig.localOnly();
         int count=others?players.size():1;
         for(int i=0;i<count;i++) {
            AbstractClientPlayerEntity player=others?players.get(i):client.player;
            JumpCircles.State s = STATES.get(player.getUuid());
            boolean grounded = player.isOnGround();
            if (s == null) {
               s = new JumpCircles.State();
               s.grounded = grounded;
               s.x = player.getX();
               s.y = s.peak = player.getY();
               s.z = player.getZ();
               STATES.put(player.getUuid(), s);
            } else {
               boolean jumped=s.grounded&&!grounded&&player.getY()-s.y>.1&&player.getY()-s.y<1.5;
               boolean landed=HaloConfig.landing&&!s.grounded&&grounded;
               boolean allowed=(jumped||landed)&&!player.isSpectator()&&!player.isInvisible()
                  && !player.getAbilities().flying&&!player.hasVehicle()&&!player.isTouchingWater()&&!player.isClimbing();
               if (allowed && jumped) {
                  add(new JumpCircles.Circle(s.x, s.y, s.z, now, 1.0F));
               }

               if (allowed && landed) {
                  double fall = s.peak - player.getY();
                  if (fall > 2.0 && fall < 64.0) {
                     add(
                        new JumpCircles.Circle(
                           player.getX(), player.getY(), player.getZ(), now, (float)Math.min(2.2, 1.0 + fall / 10.0)
                        )
                     );
                  }
               }

               s.grounded = grounded;
               s.peak = grounded ? player.getY() : Math.max(s.peak, player.getY());
               s.x = player.getX();
               s.y = player.getY();
               s.z = player.getZ();
            }
            s.seen=generation;
         }
         if(STATES.size()>count)STATES.values().removeIf(s->s.seen!=generation);
      }
   }

   private static void add(JumpCircles.Circle circle) {
      if (ACTIVE.size() >= 64) {
         ACTIVE.remove(0);
      }

      ACTIVE.add(circle);
   }

   record Circle(double x, double y, double z, long born, float strength) {
   }

   private static final class State {
      int seen;
      boolean grounded;
      double x;
      double y;
      double z;
      double peak;
   }
}
