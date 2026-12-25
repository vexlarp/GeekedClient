package org.geek.geeked.client.spotify;

import org.geek.geeked.client.GeekedConfig;
import java.util.Locale;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class SpotifyService {
   private static final Logger LOGGER = LoggerFactory.getLogger("Geeked/SpotifyHUD");
   private static final ScheduledExecutorService WORKER = Executors.newSingleThreadScheduledExecutor(r -> {
      Thread thread = new Thread(r, "geeked-spotify");
      thread.setDaemon(true);
      return thread;
   });
   private static final MediaBackend BACKEND = createBackend();
   private static ScheduledFuture<?> polling;
   private static volatile long nextPoll;
   private static int failures;
   private static volatile TrackState state;
   private static volatile String message = "Play a song in Spotify";
   private static String lastError = "";
   private static volatile int volume = -1;
   private static volatile long volumeSetAt;
   private static final AtomicInteger PENDING = new AtomicInteger(-1);

   static int volume() {
      return volume;
   }

   static void setVolume(int percent) {
      int target = Math.max(0, Math.min(100, percent));
      if (target != volume) {
         volume = target;
         volumeSetAt = System.currentTimeMillis();
         if (PENDING.getAndSet(target) < 0) {
            WORKER.schedule(() -> {
               try {
                  BACKEND.setVolume(PENDING.getAndSet(-1));
               } catch (Exception var1x) {
                  LOGGER.warn("Setting volume failed", var1x);
               }
            }, 60L, TimeUnit.MILLISECONDS);
         }
      }
   }

   private SpotifyService() {
   }

   private static MediaBackend createBackend() {
      String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
      if (os.contains("win")) {
         return new WindowsBackend();
      } else {
         return (MediaBackend)(os.contains("mac") ? new AppleScriptBackend() : new MprisBackend());
      }
   }

   public static synchronized void setActive(boolean active) {
      if (active && polling == null) {
         nextPoll = 0;
         polling = WORKER.scheduleWithFixedDelay(SpotifyService::tick, 0L, 32L, TimeUnit.MILLISECONDS);
      } else if (!active && polling != null) {
         polling.cancel(false);
         polling = null;
         state = null;
      }
   }

   private static boolean closeLyrics() {
      return GeekedConfig.spotifyMode == 3 && GeekedConfig.lyrics;
   }

   private static void tick() {
      if (System.nanoTime() >= nextPoll) poll();
   }

   private static void poll() {
      try {
         boolean close = closeLyrics();
         MediaBackend.Poll poll = BACKEND instanceof WindowsBackend windows
                 ? windows.poll(close, close && GeekedConfig.audioSync) : BACKEND.poll();
         state = poll == null ? null : poll.state();
         message = "Play a song in Spotify";
         failures = 0;
         if (System.currentTimeMillis() - volumeSetAt > 1500L) {
            volume = poll == null ? -1 : BACKEND.volume();
         }

         if (poll != null) {
            if (GeekedConfig.lyrics) Lyrics.request(poll.state());
            else Lyrics.clear();
            if (!close) Artwork.update(poll.state().key(), poll.art(), poll.artUrl());
         }
      } catch (Exception var1) {
         state = null;
         failures = Math.min(4, failures + 1);
         message = "Can't reach Spotify (see log)";
         if (!String.valueOf(var1.getMessage()).equals(lastError)) {
            lastError = String.valueOf(var1.getMessage());
            LOGGER.warn("Media controls failed", var1);
         }
      } finally {
         // The fast path reads a cached session meter. Artwork and external processes stay off it.
         boolean fast = closeLyrics() && BACKEND instanceof WindowsBackend && state != null;
         long delay = !fast ? 960 : !state.playing() ? 130 : GeekedConfig.audioSync ? 0 : 55;
         // A helper that keeps failing is tried less and less often, down to every 15 seconds.
         if (failures > 0 && BACKEND instanceof WindowsBackend) delay = 960L << failures;
         nextPoll = System.nanoTime() + delay * 1_000_000L;
      }
   }

   static void send(MediaBackend.Action action) {
      WORKER.execute(() -> {
         try {
            BACKEND.send(action, state);
         } catch (Exception var2) {
            LOGGER.warn("Media command {} failed", action, var2);
         }
      });
      WORKER.schedule(SpotifyService::poll, 250L, TimeUnit.MILLISECONDS);
   }

   static TrackState state() {
      return state;
   }

   public static String lyricStatus() {
      if (!GeekedConfig.spotifyHud) return "Enable Spotify HUD";
      if (!GeekedConfig.lyrics) return "Enable Lyrics";
      TrackState track = state;
      if (track == null) return message;
      if (!track.playing()) return "Spotify paused";
      WordFlow flow = Lyrics.words;
      if (flow.cues.length == 0 || !flow.key.equals(track.key())) return Lyrics.lookupStatus();
      if (flow.hasTimedWords()) return "Word timestamps";
      if (GeekedConfig.audioSync && track.metered()) return "Spotify audio + line timing";
      return "Synced lines";
   }

   static String message() {
      return message;
   }

   public static void shutdown() {
      setActive(false);
      BACKEND.close();
      WORKER.shutdownNow();
   }
}
