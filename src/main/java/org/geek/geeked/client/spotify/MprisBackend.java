package org.geek.geeked.client.spotify;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class MprisBackend implements MediaBackend {
   private static final Pattern VALUE = Pattern.compile("^\\s*(?:variant\\s+)?(?:string \"(.*)\"|object path \"(.*)\"|u?int(?:32|64) (-?\\d+))\\s*$");
   private String lastKey = "";
   private long startedAt;
   private long pausedAt;

   @Override
   public MediaBackend.Poll poll() throws Exception {
      String out = MediaBackend.run(
         "dbus-send",
         "--session",
         "--print-reply",
         "--reply-timeout=2000",
         "--dest=org.mpris.MediaPlayer2.spotify",
         "/org/mpris/MediaPlayer2",
         "org.freedesktop.DBus.Properties.GetAll",
         "string:org.mpris.MediaPlayer2.Player"
      );
      Map<String, String> map = parse(out);
      String title = map.getOrDefault("xesam:title", "");
      if (title.isEmpty()) {
         return null;
      } else {
         boolean playing = "Playing".equals(map.get("PlaybackStatus"));
         String artist = map.getOrDefault("xesam:artist", "");
         String album = map.getOrDefault("xesam:album", "");
         long duration = number(map.get("mpris:length")) / 1000L;
         long position = number(map.get("Position")) / 1000L;
         long now = System.currentTimeMillis();
         String key = title + artist;
         if (!key.equals(this.lastKey)) {
            this.lastKey = key;
            this.startedAt = now;
            this.pausedAt = playing ? 0L : now;
         }

         if (!playing && this.pausedAt == 0L) {
            this.pausedAt = now;
         } else if (playing && this.pausedAt != 0L) {
            this.startedAt = this.startedAt + (now - this.pausedAt);
            this.pausedAt = 0L;
         }

         if (position == 0L) {
            position = (this.pausedAt != 0L ? this.pausedAt : now) - this.startedAt;
         }

         String art = map.getOrDefault("mpris:artUrl", "").replace("open.spotify.com/image/", "i.scdn.co/image/");
         TrackState state = new TrackState(title, artist, album, duration, position, playing, now, map.getOrDefault("mpris:trackid", ""));
         return new MediaBackend.Poll(state, null, art);
      }
   }

   static Map<String, String> parse(String output) {
      Map<String, String> map = new HashMap<>();
      String key = null;
      boolean expectKey = false;

      for (String line : output.split("\n")) {
         if (line.trim().startsWith("dict entry(")) {
            expectKey = true;
         } else {
            Matcher m = VALUE.matcher(line);
            if (m.matches()) {
               String value = m.group(1) != null ? m.group(1) : (m.group(2) != null ? m.group(2) : m.group(3));
               if (expectKey) {
                  key = value;
                  expectKey = false;
               } else if (key != null) {
                  map.merge(key, value, (a, b) -> a + ", " + b);
               }
            }
         }
      }

      return map;
   }

   private static long number(String value) {
      return value == null ? 0L : Long.parseLong(value);
   }

   @Override
   public void send(MediaBackend.Action action, TrackState current) throws Exception {
      String method = switch (action) {
         case PLAY -> "Play";
         case PAUSE -> "Pause";
         case STOP -> "Pause";
         case NEXT -> "Next";
         case PREVIOUS -> "Previous";
      };
      call("org.mpris.MediaPlayer2.Player." + method);
      if (action == MediaBackend.Action.STOP && current != null && current.trackId().startsWith("/")) {
         call("org.mpris.MediaPlayer2.Player.SetPosition", "objpath:" + current.trackId(), "int64:0");
         this.lastKey = "";
      }
   }

   private static void call(String method, String... args) throws Exception {
      String[] base = new String[]{
         "dbus-send", "--session", "--print-reply", "--reply-timeout=2000", "--dest=org.mpris.MediaPlayer2.spotify", "/org/mpris/MediaPlayer2", method
      };
      String[] all = Arrays.copyOf(base, base.length + args.length);
      System.arraycopy(args, 0, all, base.length, args.length);
      MediaBackend.run(all);
   }
}
