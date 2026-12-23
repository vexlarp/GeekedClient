package org.geek.geeked.client.spotify;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.TreeMap;
import java.util.regex.Pattern;
import org.joml.Matrix4f;

/** Sorted music-time events. Seeking and pausing never depend on a render-frame counter. */
final class WordFlow {
    private static final Pattern MARK=Pattern.compile("<(\\d{1,5}):([0-5]?\\d(?:\\.\\d{1,6})?)>");
    private static final Pattern TOKEN=Pattern.compile("<\\d{1,5}:[0-5]?\\d(?:\\.\\d{1,6})?>|[^\\s<]+");
    record Cue(long start, String word, boolean timed) {}
    private final long[] starts;
    private long lastTime = Long.MIN_VALUE;
    private long lastAttack = -1;
    private boolean adjusting, timedWords;
    static final WordFlow EMPTY=new WordFlow("",new TreeMap<>());
    final String key;
    final Cue[] cues;
    // Spread simultaneous words over separate sight lines, including across the loop boundary.
    // Each entry contains horizontal and vertical offsets, depth, then yaw and roll.
    private static final float[][] ANCHORS = {
        {-.325f,  .108f, 2.52f,  .240f,  .105f},
        { .260f, -.133f, 1.94f, -.290f,  .080f},
        { .195f,  .205f, 3.10f, -.220f, -.090f},
        {-.205f, -.205f, 2.08f,  .280f, -.077f},
        { .355f,  .025f, 2.57f, -.270f,  .096f},
        {-.175f,  .242f, 3.20f,  .220f, -.093f},
        {-.350f, -.055f, 2.35f,  .215f,  .065f},
        { .100f, -.291f, 2.14f, -.240f,  .074f}
    };
    interface Draw {void append(WordMesh mesh, Matrix4f pose, int alpha);}
    private final Matrix4f pose=new Matrix4f();

    WordFlow(String song,TreeMap<Long,String> lines){
        key=song;
        var list=new ArrayList<Cue>();
        for(var e:lines.entrySet()){
            String line=e.getValue();
            if(line.isBlank())continue;
            long base=e.getKey();
            Long until=lines.higherKey(base);
            var words=new ArrayList<String>();
            var stamps=new ArrayList<Long>();
            var m=TOKEN.matcher(line);
            long marked=-1;
            while(m.find() && words.size()<100) {
                String token=m.group();
                var mark=MARK.matcher(token);
                if(mark.matches()){
                    marked=Long.parseLong(mark.group(1))*60000+Math.round(Double.parseDouble(mark.group(2))*1000);continue;
                }
                int len=token.codePointCount(0,token.length());
                for(int off=0;off<len && words.size()<100;off+=16){
                    String part=token.substring(token.offsetByCodePoints(0,off),token.offsetByCodePoints(0,Math.min(off+16,len)));
                    words.add(part);stamps.add(marked);marked=-1;
                }
            }
            int size=words.size();
            if(size==0)continue;
            long end=base+Math.max(1450,Math.min(10000,size*610L));
            if(until!=null)end=Math.min(end,until);
            // An enhanced LRC line can end with an explicit end marker and no word.
            if (marked > base && (until == null || marked <= until)) end = marked;
            // Interpolate only inside runs without precise enhanced-LRC timestamps.
            int first=0;
            while(first<size){
                int last=first+1;
                while(last<size && stamps.get(last)<0)last++;
                long start=stamps.get(first)>=0?stamps.get(first):base;
                long stop=last<size?stamps.get(last):Math.max(start+1,end);
                double total=0,elapsed=0;
                for(int j=first;j<last;j++)total+=weight(words.get(j));
                for(int j=first;j<last;j++){
                    if (stamps.get(j) >= 0) timedWords = true;
                    long at = start + Math.round((stop-start)*elapsed/total);
                    list.add(new Cue(at, words.get(j), j == 0 || stamps.get(j) >= 0));
                    elapsed+=weight(words.get(j));
                }
                first=last;
            }
        }
        list.sort(Comparator.comparingLong(Cue::start));
        cues=list.toArray(Cue[]::new);
        starts = new long[cues.length];
        resetTimes();
    }

    private void resetTimes() {
        for (int i=0; i<cues.length; i++) starts[i]=cues[i].start;
        lastAttack = -1;
    }

    // Only the render thread touches starts. Never move a line boundary or an explicit word cue.
    // An attack may bring an upcoming estimated word forward by at most 120 ms.
    void sync(long time, TrackState state, boolean enabled, int offset) {
        if (lastTime == Long.MIN_VALUE || time < lastTime - 100 || time > lastTime + 450 ||
                adjusting != enabled) resetTimes();
        adjusting = enabled;
        lastTime = time;
        if (!enabled || !state.playing() || !state.metered() || state.attackMs() < 0 ||
                state.attackMs() == lastAttack) return;
        lastAttack = state.attackMs();
        long hit = lastAttack + offset;
        if (time - hit > 155 || time < hit) return;
        int next = latest(hit) + 1;
        if (next >= cues.length || next == 0 || cues[next].timed) return;
        long ahead = cues[next].start - hit;
        long gap = cues[next].start - cues[next-1].start;
        if (ahead > 0 && ahead <= Math.min(120, gap / 3) && starts[next] == cues[next].start
                && time <= starts[next] + 30) {
            starts[next] = hit;
        }
    }

    boolean hasTimedWords() {
        return timedWords;
    }
    private static double weight(String s){return .67+.14*Math.min(8,s.length());}
    static String strip(String s){return s.indexOf('<')<0?s:MARK.matcher(s).replaceAll("");}
    private static float smooth(float v){v=Math.clamp(v,0,1);return v*v*(3-2*v);}
    int latest(long ms){
        int lo=0,hi=cues.length;
        while(lo<hi){int mid=(lo+hi)>>>1;if(starts[mid]<=ms)lo=mid+1;else hi=mid;}
        return lo-1;
    }
    void render(long ms,Matrix4f basis,float tanFov,float aspect,float scale,boolean stream,
                float lagX,float lagY,float lagZ,Draw draw){
        int last=latest(ms);
        if(last<0)return;
        int budget=stream?4:5;
        for(int i=Math.max(0,last-budget+1);i<=last;i++){
            Cue cue=cues[i];
            long age=ms-starts[i];
            long end=starts[i]+1910;
            if(i+1<cues.length)end=Math.min(end,Math.max(starts[i]+1130,starts[i+1]+1290));
            if(i+budget<cues.length)end=Math.min(end,starts[i+budget]);
            if(ms>=end)continue;
            float enter=smooth((age+34)/112f),leave=smooth((end-ms)/320f);
            float a=enter*leave;
            if(a<.018f) continue;
            float[] slot=ANCHORS[i%ANCHORS.length];
            WordMesh mesh=WordMesh.get(cue.word);
            float dep=slot[2]+.32f*(1-enter)+.22f*(1-leave);
            float span=2*tanFov*dep;
            float vx=slot[0]*Math.min(1,aspect*.87f);
            float vy=slot[1]+.014f*(age*.001f)+.011f*(float)Math.sin(age*.0025+i*4.5);
            // Screen-space bounds are used only for sizing. All surfaces are emitted in 3D.
            float safe=Math.min(.31f,Math.max(.09f,aspect-2*Math.abs(vx)-.07f));
            if(Math.abs(vy)<.092f)safe=Math.min(safe,Math.max(.09f,2*Math.abs(vx)-.19f));
            float size=span*Math.min(.00715f*scale*(2.45f/dep),safe/mesh.width)*(.82f+.18f*enter)*(.9f+.1f*leave);
            float inertia=(.35f+.65f*smooth(age/330f))*(2.5f/dep);
            pose.set(basis).translate(vx*span+lagX*inertia,vy*span+lagY*inertia,-dep+lagZ*inertia)
                .rotateZ(slot[4]+.08f*(1-enter))
                .rotateY(-.26f*slot[3]-Math.copySign(.35f*(1-enter),slot[3]))
                .rotateX(-.075f-Math.copySign(.14f,-vy)+.048f*(float)Math.cos(age*.003+i))
                .scale(size);
            draw.append(mesh,pose,Math.round(a*255));
        }
    }
}

