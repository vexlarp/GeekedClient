package org.geek.geeked.client.spotify;

import java.nio.file.Files;
import java.nio.file.Path;

public final class LyricChecks {
    private static void check(boolean ok,String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static TrackState sample(String title, long stamp, long pos, boolean playing) {
        return new TrackState(title, "Studio", "", 180000, pos, playing, stamp, "");
    }

    public static void main(String[] args) throws Exception {
        var clock = new AudioClock();
        for (int i=0; i<5; i++) clock.update(sample("Test", i*40, 1200+i*40, true), 900);
        var hit = clock.update(sample("Test", 200, 1400, true), 6200);
        check(hit.metered() && hit.attackMs()==1400, "rise");
        check(hit.positionAt(240)==1440, "elapsed time");
        var steady = clock.update(sample("Test", 240, 1440, true), 6200);
        check(steady.attackMs()==1400, "sustained level");
        var flow = new WordFlow("t",Lyrics.parse("[00:01.00]one two\n[00:02.00]three"));
        check(flow.latest(1499)==0 && flow.latest(1500)==1, "estimated time");
        flow.sync(1430,hit,true,0);
        check(flow.latest(1399)==0 && flow.latest(1400)==1, "early attack");
        check(flow.latest(1999)==1 && flow.latest(2000)==2, "line anchor");
        flow.sync(1450,hit,false,0);
        check(flow.latest(1499)==0, "meter disabled");
        var paused = clock.update(sample("Test",290,1490,false),6500);
        check(paused.positionAt(9490)==1490 && paused.attackMs()<0, "pause");
        var seek = clock.update(sample("Test",330,10000,true),6000);
        check(seek.attackMs()<0, "skip forward");
        flow.sync(10000,seek,true,0);
        flow.sync(1100,clock.update(sample("Test",370,1100,true),6000),true,0);
        check(flow.latest(1100)==0 && flow.latest(1499)==0,"rewind resets live times");
        check(clock.update(sample("New",410,1140,true),9800).attackMs()<0,"track switch");
        check(!clock.update(sample("New",450,1180,true),-1).metered(),"no meter");
        Path dir=Files.createTempDirectory("geeked-lyrics");
        Path file=dir.resolve("Studio - Test.lrc");
        try {
            Files.writeString(file,"[00:01.00]<00:01.030>hello <00:01.500>sky<00:02.00>\n[00:02.50]");
            var enhanced=new WordFlow("t",LocalLyrics.read(dir,hit));
            enhanced.sync(1430,hit,true,0);
            check(enhanced.hasTimedWords() && enhanced.latest(1029)==-1 && enhanced.latest(1030)==0
                && enhanced.latest(1499)==0 && enhanced.latest(1500)==1,"exact cues win");
            check(LocalLyrics.read(dir,sample("Other",100,1100,true))==null,"local miss");
        } finally {
            Files.deleteIfExists(file);
            Files.deleteIfExists(dir);
        }
        WordMesh.setPalette(0xff0000,0xff0000);
        var red = WordMesh.get("Moon");
        check(WordMesh.get("Moon")==red,"mesh reuse");
        WordMesh.setPalette(0x00ff00,0x4050ff);
        var green = WordMesh.get("Moon");
        check(green!=red && red.color(0)!=green.color(0) && red.count==green.count,"palette refresh");
        System.out.println("Lyric checks passed. Clock, meter, cues, transport, LRC and colours verified.");
    }
}
