package org.geek.geeked.client.spotify;

public record TrackState(String title, String artist, String album, long durationMs,
                         long positionMs, boolean playing, long capturedAt, String trackId,
                         boolean metered, long attackMs) {
    public TrackState(String title, String artist, String album, long durationMs,
                      long positionMs, boolean playing, long capturedAt, String trackId) {
        this(title, artist, album, durationMs, positionMs, playing, capturedAt, trackId, false, -1);
    }

    public long position() {
        return positionAt(System.currentTimeMillis());
    }

    long positionAt(long now) {
        long p = Math.max(0, positionMs + (playing ? Math.max(0, now - capturedAt) : 0));
        return durationMs > 0 ? Math.min(p, durationMs) : p;
    }

    public String key() {
        return title + "\n" + artist + "\n" + album;
    }
}
