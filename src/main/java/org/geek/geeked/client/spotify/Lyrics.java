package org.geek.geeked.client.spotify;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpClient.Redirect;
import java.net.http.HttpResponse.BodyHandlers;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;
import java.util.Map.Entry;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class Lyrics {
   private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5L)).followRedirects(Redirect.NORMAL).build();
   private static final Pattern STAMP = Pattern.compile("\\[(\\d{1,8}):([0-5]?\\d(?:\\.\\d{1,9})?)]");
   static volatile WordFlow words = WordFlow.EMPTY;
   private static volatile String key = "";
   private static volatile TreeMap<Long, String> lines = new TreeMap<>();
   private static volatile String status = "";
   private static volatile boolean failed;
   private static volatile Lyrics active;
   private boolean netError;
   private static volatile long failedAt;
   private static final long LEAD_MS = 250L;

   static String lookupStatus() {
      return status.isBlank() ? "Loading lyrics..." : status;
   }

   private Lyrics() {
   }

   /** Lyrics are switched off: drop what is loaded and look nothing up. */
   static synchronized void clear() {
      if (key.isEmpty()) return;
      active = null;
      key = status = "";
      lines = new TreeMap<>();
      words = WordFlow.EMPTY;
      failed = false;
   }

   static synchronized void request(TrackState track) {
      String wanted = track.key();
      boolean retry = wanted.equals(key) && lines.isEmpty() && failed && System.currentTimeMillis() - failedAt > 20000L;
      if (!wanted.equals(key) || retry) {
         words = WordFlow.EMPTY;
         key = wanted;
         lines = new TreeMap<>();
         status = "Loading lyrics...";
         failed = false;
         // Even the same song can have two requests in flight after skipping back.
         Lyrics lookup = new Lyrics();
         active = lookup;
         TreeMap<Long,String> local = LocalLyrics.read(track);
         if (local != null) {
            lookup.complete(local, null);
            return;
         }
         String title = clean(track.title());
         String artist = firstArtist(track.artist());
         long seconds = track.durationMs() / 1000L;
         StringBuilder exact = new StringBuilder("https://lrclib.net/api/get?track_name=" + encode(track.title()) + "&artist_name=" + encode(track.artist()));
         if (track.album() != null && !track.album().isBlank()) {
            exact.append("&album_name=").append(encode(track.album()));
         }

         if (seconds > 0L) {
            exact.append("&duration=").append(seconds);
         }

         lookup.get(exact.toString())
                 .thenApply(body -> body == null ? null : syncedObject(body))
                 .thenCompose(lrc -> lrc != null ? CompletableFuture.completedFuture(lrc) : lookup.search("track_name=" + encode(title) + "&artist_name=" + encode(artist), seconds))
                 .thenCompose(lrc -> lrc != null ? CompletableFuture.completedFuture(lrc) : lookup.search("q=" + encode(title + " " + artist), seconds))
                 .thenApply(lrc -> lrc == null ? null : parse(lrc))
                 .whenComplete(lookup::complete);
      }
   }

   private void complete(TreeMap<Long, String> result, Throwable error) {
      synchronized (Lyrics.class) {
         if (active != this) return;
         if (result == null || result.isEmpty()) {
            failed = error != null || netError;
            failedAt = System.currentTimeMillis();
            status = failed ? "Lyrics unavailable" : "No synced lyrics for this song";
         } else {
            words = new WordFlow(key,result);
            result.replaceAll((time,text) -> WordFlow.strip(text));
            lines = result;
            status = "";
         }
      }
   }

   private CompletableFuture<String> search(String query, long seconds) {
      if (active != this) return CompletableFuture.completedFuture(null);
      return get("https://lrclib.net/api/search?" + query).thenApply(body -> {
         if (body == null) {
            return null;
         }

         try {
            JsonElement root = JsonParser.parseString(body);
            if (!root.isJsonArray()) {
               return null;
            }

            String best = null;
            long bestGap = Long.MAX_VALUE;

            for (JsonElement result : root.getAsJsonArray()) {
               if (!result.isJsonObject()) {
                  continue;
               }

               String lrc = synced(result);
               if (lrc == null) {
                  continue;
               }

               JsonElement length = result.getAsJsonObject().get("duration");
               long gap = seconds > 0L && length != null && !length.isJsonNull() ? Math.abs(Math.round(length.getAsDouble()) - seconds) : 0L;
               if (gap < bestGap) {
                  best = lrc;
                  bestGap = gap;
               }
            }

            return best;
         } catch (RuntimeException e) {
            return null;
         }
      });
   }

   private static String syncedObject(String body) {
      try {
         JsonElement root = JsonParser.parseString(body);
         return root.isJsonObject() ? synced(root) : null;
      } catch (RuntimeException e) {
         return null;
      }
   }

   private static String clean(String title) {
      String out = title.replaceAll("(?i)\\s*[\\(\\[][^)\\]]*(feat|ft\\.|remaster|live|version|mix|edit|deluxe)[^)\\]]*[\\)\\]]", "");
      out = out.replaceAll("(?i)\\s+-\\s+.*(remaster|version|mix|edit|live|deluxe).*$", "");
      return out.isBlank() ? title : out.strip();
   }

   private static String firstArtist(String artist) {
      String out = artist.split("(?i),|&|;| feat\\.?| ft\\.?| x ", 2)[0].strip();
      return out.isEmpty() ? artist : out;
   }

   private static String synced(JsonElement element) {
      JsonObject object = element.getAsJsonObject();
      JsonElement value = object.get("syncedLyrics");
      return value != null && !value.isJsonNull() && !value.getAsString().isBlank() ? value.getAsString() : null;
   }

   private CompletableFuture<String> get(String url) {
      HttpRequest request = HttpRequest.newBuilder(URI.create(url))
              .timeout(Duration.ofSeconds(10L))
              .header("User-Agent", "GeekedClient (Minecraft mod)")
              .build();
      return HTTP.sendAsync(request, BodyHandlers.ofString()).thenApply(response -> {
                 if (response.statusCode() == 429 || response.statusCode() >= 500) netError = true;
                 return response.statusCode() == 200 ? response.body() : null;
              })
              .exceptionally(error -> {
                 netError = true;
                 return null;
              });
   }

   private static String encode(String value) {
      return URLEncoder.encode(value, StandardCharsets.UTF_8);
   }

   static TreeMap<Long, String> parse(String lrc) {
      TreeMap<Long, String> result = new TreeMap<>();

      for (String line : lrc.split("\n")) {
         line = line.replace("\uFEFF", "").stripLeading();
         Matcher m = STAMP.matcher(line);
         int end = 0;

         List<Long> times;
         for (times = new ArrayList<>(); m.find() && m.start() == end; end = m.end()) {
            times.add(Long.parseLong(m.group(1)) * 60000L + Math.round(Double.parseDouble(m.group(2)) * 1000.0));
         }

         String text = line.substring(end).strip();
         times.forEach(time -> result.put(time, text));
      }

      return result;
   }

   static Lyrics.Current current(long raw) {
      long position = raw + LEAD_MS;
      TreeMap<Long, String> map = lines;
      if (map.isEmpty()) {
         return new Lyrics.Current(status, 0.0F, false);
      } else {
         Entry<Long, String> current = map.floorEntry(position);
         if (current != null && !current.getValue().isEmpty()) {
            Entry<Long, String> next = map.higherEntry(position);
            long start = current.getKey();
            long sung = Math.max(1200L, Math.min(6000L, current.getValue().length() * 65L));
            long end = start + sung;
            if (next != null) {
               end = Math.min(end, next.getKey());
            }

            float progress = end <= start ? 1.0F : Math.max(0.0F, Math.min(1.0F, (float)(position - start) / (float)(end - start)));
            return new Lyrics.Current(current.getValue(), progress, true);
         } else {
            return new Lyrics.Current("...", 0.0F, false);
         }
      }
   }

   static String[] around(long raw) {
      TreeMap<Long, String> map = lines;
      if (map.isEmpty()) {
         return new String[]{"", ""};
      }

      long position = raw + LEAD_MS;
      Entry<Long, String> current = map.floorEntry(position);
      Entry<Long, String> previous = current == null ? null : map.lowerEntry(current.getKey());
      Entry<Long, String> next = map.higherEntry(position);
      return new String[]{previous == null ? "" : previous.getValue(), next == null ? "" : next.getValue()};
   }

   record Current(String text, float progress, boolean sweep) {
   }
}
