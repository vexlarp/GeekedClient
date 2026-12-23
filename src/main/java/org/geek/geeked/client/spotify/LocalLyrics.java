package org.geek.geeked.client.spotify;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.TreeMap;
import net.fabricmc.loader.api.FabricLoader;

/** Optional word-timed LRC supplied by the player. Called once per lookup on the media worker. */
final class LocalLyrics {
    private static final int MAX_BYTES = 512 * 1024;
    private LocalLyrics() {}

    static TreeMap<Long,String> read(TrackState track) {
        return read(FabricLoader.getInstance().getConfigDir().resolve("geeked/lyrics"), track);
    }

    static TreeMap<Long,String> read(Path directory, TrackState track) {
        String name = (track.artist() + " - " + track.title()).replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_");
        if (name.length() > 235) return null;
        Path file = directory.resolve(name + ".lrc");
        try {
            if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.size(file) > MAX_BYTES)
                return null;
            var parsed = Lyrics.parse(Files.readString(file));
            return parsed.values().stream().anyMatch(s -> !s.isBlank()) ? parsed : null;
        } catch (IOException | RuntimeException ignored) {
            // An unreadable override should never prevent the regular synced lyric lookup.
            return null;
        }
    }
}
