package org.geek.geeked.client.spotify;

import java.lang.ProcessBuilder.Redirect;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

interface MediaBackend {
   MediaBackend.Poll poll() throws Exception;

   void send(MediaBackend.Action var1, TrackState var2) throws Exception;

   default int volume() {
      return -1;
   }

   default void setVolume(int percent) throws Exception {
   }

   default void close() {
   }

   static String run(String... command) throws Exception {
      Process process = new ProcessBuilder(command).redirectError(Redirect.DISCARD).start();
      if (!process.waitFor(5L, TimeUnit.SECONDS)) {
         process.destroyForcibly();
         throw new IllegalStateException("Media command timed out");
      } else {
         return new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
      }
   }

   public static enum Action {
      PLAY,
      PAUSE,
      STOP,
      NEXT,
      PREVIOUS;
   }

   public record Poll(TrackState state, byte[] art, String artUrl) {
   }
}
