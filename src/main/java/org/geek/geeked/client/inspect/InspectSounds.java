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
      new InspectSounds.Cue(3.0F, "ring_release", 0.5F, 1.0F),
      new InspectSounds.Cue(7.0F, "spin", 0.64F, 1.0F),
      new InspectSounds.Cue(16.0F, "roll", 0.75F, 1.04F),
      new InspectSounds.Cue(27.0F, "spin", 0.72F, 1.09F),
      new InspectSounds.Cue(35.0F, "flick", 0.41F, 1.06F),
      new InspectSounds.Cue(44.0F, "ring_catch", 0.81F, 1.02F),
      new InspectSounds.Cue(50.0F, "edge_turn", 0.27F, 1.03F),
      new InspectSounds.Cue(115.0F, "grip", 0.38F, 1.0F),
      new InspectSounds.Cue(121.0F, "roll", 0.65F, 0.94F),
      new InspectSounds.Cue(128.0F, "flick", 0.6F, 1.01F),
      new InspectSounds.Cue(138.0F, "ring_catch", 0.72F, 0.9F)
   };
   private static final InspectSounds.Cue[] BUTTERFLY = new InspectSounds.Cue[]{
      new InspectSounds.Cue(5.0F, "latch", 0.68F, 1.0F),
      new InspectSounds.Cue(11.0F, "hinge", 0.49F, 1.03F),
      new InspectSounds.Cue(20.0F, "fold", 0.81F, 1.0F),
      new InspectSounds.Cue(25.0F, "roll", 0.51F, 1.06F),
      new InspectSounds.Cue(31.0F, "hinge", 0.53F, 0.91F),
      new InspectSounds.Cue(40.0F, "open", 0.85F, 1.0F),
      new InspectSounds.Cue(45.0F, "grip", 0.41F, 1.08F),
      new InspectSounds.Cue(71.0F, "edge_turn", 0.36F, 1.05F),
      new InspectSounds.Cue(101.0F, "flick", 0.36F, 0.9F),
      new InspectSounds.Cue(109.0F, "latch", 0.54F, 0.94F),
      new InspectSounds.Cue(113.0F, "hinge", 0.47F, 0.95F),
      new InspectSounds.Cue(121.0F, "fold", 0.79F, 0.96F),
      new InspectSounds.Cue(124.0F, "spin", 0.55F, 1.02F),
      new InspectSounds.Cue(131.0F, "hinge", 0.55F, 1.09F),
      new InspectSounds.Cue(142.0F, "open", 0.87F, 0.94F),
      new InspectSounds.Cue(157.0F, "grip", 0.45F, 0.94F)
   };
   private static final InspectSounds.Cue[] KATANA = new InspectSounds.Cue[]{
      new InspectSounds.Cue(2.0F, "draw", 0.55F, 1.0F),
      new InspectSounds.Cue(19.0F, "slash", 0.82F, 1.0F),
      new InspectSounds.Cue(28.0F, "thrust", 0.75F, 1.04F),
      new InspectSounds.Cue(34.0F, "grip", 0.41F, 0.89F),
      new InspectSounds.Cue(41.0F, "return", 0.51F, 1.04F),
      new InspectSounds.Cue(60.0F, "guard", 0.63F, 1.0F),
      new InspectSounds.Cue(68.0F, "grip", 0.41F, 1.03F),
      new InspectSounds.Cue(82.0F, "guard_stop", 0.72F, 1.05F),
      new InspectSounds.Cue(94.0F, "guard", 0.53F, 1.1F),
      new InspectSounds.Cue(109.0F, "slash", 0.69F, 0.91F),
      new InspectSounds.Cue(122.0F, "draw", 0.43F, 0.94F),
      new InspectSounds.Cue(141.0F, "guard_stop", 0.68F, 0.92F),
      new InspectSounds.Cue(162.0F, "return", 0.61F, 0.96F),
      new InspectSounds.Cue(180.0F, "grip", 0.44F, 0.93F)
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
