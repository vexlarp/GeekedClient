package org.geek.geeked.client.inspect;

import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.sound.SoundInstance;
import net.minecraft.client.sound.SoundManager;
import net.minecraft.client.sound.SoundInstance.AttenuationType;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Identifier;
import org.geek.geeked.client.GeekedConfig;

final class InspectSounds {
   private static final InspectSounds.Cue[] KARAMBIT = new InspectSounds.Cue[]{
      new InspectSounds.Cue(11.0F, "ring_release", 0.5F, 1.0F),
      new InspectSounds.Cue(16.0F, "spin", 0.66F, 1.0F),
      new InspectSounds.Cue(26.0F, "spin", 0.7F, 1.08F),
      new InspectSounds.Cue(35.0F, "ring_catch", 0.78F, 1.02F),
      new InspectSounds.Cue(39.0F, "grip", 0.42F, 1.0F),
      new InspectSounds.Cue(54.0F, "edge_turn", 0.25F, 1.03F),
      new InspectSounds.Cue(84.0F, "edge_turn", 0.32F, 0.96F),
      new InspectSounds.Cue(124.0F, "ring_release", 0.46F, 1.04F),
      new InspectSounds.Cue(131.0F, "spin", 0.68F, 0.96F),
      new InspectSounds.Cue(140.0F, "flick", 0.55F, 1.04F),
      new InspectSounds.Cue(151.0F, "ring_catch", 0.8F, 0.95F),
      new InspectSounds.Cue(165.0F, "grip", 0.5F, 0.94F)
   };
   private static final InspectSounds.Cue[] BUTTERFLY = new InspectSounds.Cue[]{
      new InspectSounds.Cue(7.0F, "latch", 0.66F, 1.0F),
      new InspectSounds.Cue(11.0F, "hinge", 0.5F, 1.03F),
      new InspectSounds.Cue(21.0F, "fold", 0.8F, 1.0F),
      new InspectSounds.Cue(31.0F, "roll", 0.55F, 1.04F),
      new InspectSounds.Cue(41.0F, "hinge", 0.52F, 0.92F),
      new InspectSounds.Cue(48.0F, "open", 0.84F, 1.0F),
      new InspectSounds.Cue(52.0F, "grip", 0.4F, 1.08F),
      new InspectSounds.Cue(76.0F, "edge_turn", 0.26F, 1.05F),
      new InspectSounds.Cue(91.0F, "edge_turn", 0.32F, 0.96F),
      new InspectSounds.Cue(132.0F, "flick", 0.5F, 0.96F),
      new InspectSounds.Cue(135.0F, "spin", 0.5F, 1.02F),
      new InspectSounds.Cue(142.0F, "grip", 0.5F, 1.0F),
      new InspectSounds.Cue(147.0F, "hinge", 0.5F, 1.08F),
      new InspectSounds.Cue(157.0F, "fold", 0.76F, 1.05F),
      new InspectSounds.Cue(161.0F, "hinge", 0.5F, 1.0F),
      new InspectSounds.Cue(167.0F, "open", 0.86F, 0.95F),
      new InspectSounds.Cue(171.0F, "latch", 0.42F, 0.94F),
      new InspectSounds.Cue(180.0F, "grip", 0.34F, 0.94F)
   };
   private static final InspectSounds.Cue[] KATANA = new InspectSounds.Cue[]{
      new InspectSounds.Cue(1.0F, "draw", 0.5F, 1.0F),
      new InspectSounds.Cue(19.0F, "grip", 0.34F, 0.96F),
      new InspectSounds.Cue(30.0F, "edge_turn", 0.3F, 1.0F),
      new InspectSounds.Cue(52.0F, "guard", 0.45F, 1.0F),
      new InspectSounds.Cue(69.0F, "grip", 0.42F, 0.88F),
      new InspectSounds.Cue(74.0F, "draw", 0.3F, 0.8F),
      new InspectSounds.Cue(109.0F, "flick", 0.4F, 1.0F),
      new InspectSounds.Cue(114.0F, "spin", 0.6F, 0.95F),
      new InspectSounds.Cue(121.0F, "spin", 0.66F, 1.08F),
      new InspectSounds.Cue(130.0F, "grip", 0.38F, 1.05F),
      new InspectSounds.Cue(135.0F, "slash", 0.84F, 1.0F),
      new InspectSounds.Cue(141.0F, "guard_stop", 0.5F, 0.95F),
      new InspectSounds.Cue(152.0F, "return", 0.5F, 1.0F),
      new InspectSounds.Cue(170.0F, "grip", 0.4F, 0.93F)
   };
   private final SoundManager manager;
   private final InspectSounds.Cue[] track;
   private final SoundInstance[] voices;
   private int next;
   private int count;

   InspectSounds(SoundManager manager, int weapon) {
      this.manager = manager;

      this.track = switch (weapon) {
         case 1 -> KATANA;
         case 2 -> BUTTERFLY;
         default -> KARAMBIT;
      };
      this.voices = new SoundInstance[this.track.length];
   }

   void advance(float frame) {
      while (this.next < this.track.length && frame + 0.001F >= this.track[this.next].frame) {
         InspectSounds.Cue cue = this.track[this.next++];
         if (GeekedConfig.sounds && !(frame - cue.frame >= 3.0F)) {
            SoundInstance voice = new PositionedSoundInstance(
               cue.id, SoundCategory.PLAYERS, cue.volume, cue.pitch, SoundInstance.createRandom(), false, 0, AttenuationType.NONE, 0.0, 0.0, 0.0, true
            );
            this.voices[this.count++] = voice;
            this.manager.play(voice);
         }
      }
   }

   void silence() {
      while (this.count > 0) {
         this.manager.stop(this.voices[--this.count]);
         this.voices[this.count] = null;
      }
   }

   private record Cue(float frame, Identifier id, float volume, float pitch) {
      Cue(float frame, String name, float volume, float pitch) {
         this(frame, Identifier.of("geeked", "inspect." + name), volume, pitch);
      }
   }
}
