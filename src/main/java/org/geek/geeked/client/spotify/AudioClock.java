package org.geek.geeked.client.spotify;

/** Estimates short attacks in Spotify's own output level. No samples leave this worker. */
final class AudioClock {
    private String song = "";
    private long position, captured, attack = -1;
    private double floor, previous;
    private int frames;
    private boolean running;
    private long audibleAt = -1;

    TrackState update(TrackState state, int level) {
        long now = state.capturedAt();
        long pos = state.positionMs();
        String key = state.key();
        long elapsed = now - captured;
        boolean reset = !song.equals(key) || !running || !state.playing() || elapsed < 0 ||
            elapsed > 450 || Math.abs(pos - position - elapsed) > 160 || level < 0;
        if (reset) {
            attack = audibleAt = -1;
            frames = 0;
            floor = previous = 0;
        }
        song = key;
        position = pos;
        captured = now;
        running = state.playing();
        if (running && level >= 0) {
            double peak = Math.min(1.0, level / 10000.0);
            if (peak > .001) audibleAt = now;
            if (frames == 0) floor = peak;
            // Relative thresholds also work for quieter tracks. Ignore sustained loud notes.
            if (frames >= 3 && peak > floor * 1.16 && peak - previous > Math.max(.005, floor * .17)
                    && (attack < 0 || pos - attack >= 115)) {
                attack = pos;
            }
            previous = peak;
            floor += (peak - floor) * (1 - Math.exp(-Math.max(1, elapsed) / 270.0));
            frames++;
        }
        boolean audible = audibleAt >= 0 && now - audibleAt < 400;
        return new TrackState(state.title(), state.artist(), state.album(), state.durationMs(),
                pos, running, now, state.trackId(), audible, audible ? attack : -1);
    }
}
