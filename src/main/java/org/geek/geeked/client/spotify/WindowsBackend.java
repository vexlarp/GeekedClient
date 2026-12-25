package org.geek.geeked.client.spotify;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.lang.ProcessBuilder.Redirect;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Base64;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

final class WindowsBackend implements MediaBackend {
   private final AudioClock clock = new AudioClock();
   private Path script;
   private Process process;
   private BufferedReader in;
   private BufferedWriter out;
   private int volume = -1;

   private void ensureStarted() throws Exception {
      if (this.process == null || !this.process.isAlive()) {
         if (script == null) {
            script = Files.createTempFile("geeked-smtc", ".ps1");
            script.toFile().deleteOnExit();
         }

         try (InputStream source = WindowsBackend.class.getResourceAsStream("/assets/geeked/spotify/smtc.ps1")) {
            Files.copy(source, script, StandardCopyOption.REPLACE_EXISTING);
         }

         this.process = new ProcessBuilder(
               "powershell.exe", "-NoLogo", "-NoProfile", "-NonInteractive", "-ExecutionPolicy", "Bypass", "-File", script.toString()
            )
            .redirectError(Redirect.DISCARD)
            .start();
         this.in = new BufferedReader(new InputStreamReader(this.process.getInputStream(), StandardCharsets.UTF_8));
         this.out = new BufferedWriter(new OutputStreamWriter(this.process.getOutputStream(), StandardCharsets.UTF_8));
      }
   }

   private void write(String line) throws Exception {
      this.ensureStarted();
      this.out.write(line);
      this.out.write(10);
      this.out.flush();
   }

   @Override
   public MediaBackend.Poll poll() throws Exception {
      return poll(false, false);
   }

   MediaBackend.Poll poll(boolean close, boolean listen) throws Exception {
      this.write(close ? (listen ? "listen" : "clock") : "poll");
      BufferedReader reader = this.in;

      String line;
      try {
         line = CompletableFuture.<String>supplyAsync(() -> {
            try {
               return reader.readLine();
            } catch (Exception var2x) {
               return null;
            }
         }).get(10L, TimeUnit.SECONDS);
      } catch (Exception var5) {
         this.close();
         throw var5;
      }

      if (line == null) {
         throw new IllegalStateException("PowerShell media helper stopped");
      } else {
         String[] f = line.split("\t", -1);
         this.volume = f.length > 8 ? Integer.parseInt(f[8]) : -1;
         if (f.length < 8) {
            return null;
         } else {
            TrackState state = new TrackState(
               text(f[4]), text(f[5]), text(f[6]), Long.parseLong(f[3]), Long.parseLong(f[2]), f[1].equals("1"),
               f.length > 9 ? Long.parseLong(f[9]) : System.currentTimeMillis(), ""
            );
            int peak = listen && f.length > 10 ? Integer.parseInt(f[10]) : -1;
            state = this.clock.update(state, peak);
            return new MediaBackend.Poll(state, f[7].isEmpty() ? null : Base64.getDecoder().decode(f[7]), null);
         }
      }
   }

   private static String text(String base64) {
      return new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
   }

   @Override
   public void send(MediaBackend.Action action, TrackState current) throws Exception {
      this.write(action.name());
   }

   @Override
   public int volume() {
      return this.volume;
   }

   @Override
   public void setVolume(int percent) throws Exception {
      this.write("VOLUME " + percent);
   }

   @Override
   public void close() {
      if (this.process != null) {
         this.process.destroyForcibly();
         this.process = null;
      }
   }
}
