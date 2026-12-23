package org.geek.geeked.client.spotify;

final class AppleScriptBackend implements MediaBackend {
   private static final String QUERY = String.join(
      "\n",
      "if application \"Spotify\" is not running then return \"\"",
      "tell application \"Spotify\"",
      "if player state is stopped then return \"\"",
      "set t to current track",
      "return (player state as text) & linefeed & (player position as text) & linefeed & (duration of t as text) & linefeed & (name of t) & linefeed & (artist of t) & linefeed & (album of t) & linefeed & (artwork url of t) & linefeed & (id of t) & linefeed & (sound volume as text)",
      "end tell"
   );
   private int volume = -1;

   @Override
   public int volume() {
      return this.volume;
   }

   @Override
   public void setVolume(int percent) throws Exception {
      MediaBackend.run("osascript", "-e", "tell application \"Spotify\" to set sound volume to " + percent);
   }

   @Override
   public MediaBackend.Poll poll() throws Exception {
      String[] f = MediaBackend.run("osascript", "-e", QUERY).strip().split("\n", -1);
      if (f.length < 8) {
         return null;
      } else {
         this.volume = f.length > 8 ? Integer.parseInt(f[8].strip()) : -1;
         long position = (long)(Double.parseDouble(f[1].replace(',', '.')) * 1000.0);
         long duration = (long)Double.parseDouble(f[2].replace(',', '.'));
         TrackState state = new TrackState(f[3], f[4], f[5], duration, position, f[0].equals("playing"), System.currentTimeMillis(), f[7]);
         return new MediaBackend.Poll(state, null, f[6]);
      }
   }

   @Override
   public void send(MediaBackend.Action action, TrackState current) throws Exception {
      String command = switch (action) {
         case PLAY -> "play";
         case PAUSE -> "pause";
         case STOP -> "pause\nset player position to 0";
         case NEXT -> "next track";
         case PREVIOUS -> "previous track";
      };
      MediaBackend.run("osascript", "-e", "tell application \"Spotify\"\n" + command + "\nend tell");
   }
}
