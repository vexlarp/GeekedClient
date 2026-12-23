package org.geek.geeked.client.spotify;

import java.awt.Font;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/** Pixel lettering extruded along local -Z. Cache only the outer surfaces. */
final class WordMesh {
    private static final String ABC = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
    // Each hex pair encodes one row. Narrow glyphs are trimmed before spacing.
    private static final String[] LETTERS = {
        "0e11111f111111","1e11111e11111e","0f10101010100f","1e11111111111e",
        "1f10101e10101f","1f10101e101010","0f10101311110f","1111111f111111",
        "07020202020207","0701010101110e","11121418141211","1010101010101f",
        "111b1515111111","11191513111111","0e11111111110e","1e11111e101010",
        "0e11111115120d","1e11111e141211","0f10100e01011e","1f040404040404",
        "1111111111110e","11111111110a04","11111115151b11","11110a040a1111",
        "11110a04040404","1f01020408101f",
        "00000e010f110f","10101e1111111e","00000f1010100f","01010f1111110f",
        "00000e111f100f","0608081e080808","00000f11110f011e","10101e11111111",
        "01000101010101","0100010101010106","10101214181412","02020202020201",
        "00001a15151515","00001e11111111","00000e1111110e","00001e11111e1010",
        "00000f11110f0101","00000b0c080808","00000f100e011e","08081e08080806",
        "0000111111110f","00001111110a04","0000111115150a","0000110a040a11",
        "00001111110f011e","00001f0204081f",
        "0e11131519110e","02060202020207","0e11010204081f","1e01010e01011e","02060a121f0202",
        "1f10101e01011e","0e10101e11110e","1f010204080808","0e11110e11110e","0e11110f01010e"
    };
    private static int firstColour=0x70ffff, lastColour=0x3282ff;
    static void setPalette(int start, int end) {
        if (firstColour == start && lastColour == end) return;
        firstColour = start;
        lastColour = end;
        CACHE.clear();
    }
    private static final Map<String,WordMesh> CACHE = new LinkedHashMap<>(64,.75f,true) {
        protected boolean removeEldestEntry(Map.Entry<String,WordMesh> e) {return size()>64;}
    };
    static WordMesh get(String text) {
        return CACHE.computeIfAbsent(text, WordMesh::new);
    }
    private static String pattern(char ch) {
        int i=ABC.indexOf(ch);
        if(i>=0)return LETTERS[i];
        return switch(ch) {
            case '.', '·' -> "00000000000001";
            case ',', ';' -> "0000000000010102";
            case '\'', '’','‘' -> "010102";
            case '"','“','”' -> "0505";
            case '!' -> "01010101010001";
            case '?' -> "0e110102040004";
            case ':' -> "00000100000100";
            case '-', '–','—' -> "0000000f";
            case '(' -> "01020404040201";
            case ')' -> "04020101010204";
            case ' ' -> "00";
            default -> null;
        };
    }

    private float[] xyz=new float[1536];
    private int[] rgba=new int[512];
    int count;
    final float width;
    private static final float DEPTH=2.05f;
    float x(int i){return xyz[3*i];}
    float y(int i){return xyz[3*i+1];}
    float z(int i){return xyz[3*i+2];}
    int color(int i){return rgba[i];}

    private WordMesh(String text) {
        boolean[][] mask=new boolean[20][16*text.length()+4];
        int end=0;
        for(int i=0;i<text.length();i++){
            String rows=pattern(text.charAt(i));
            if(rows==null){mask=null;break;}
            int max=0;
            for(int j=0;j<rows.length();j+=2){
                int bits=Integer.parseInt(rows,j,j+2,16);
                max=Math.max(max,32-Integer.numberOfLeadingZeros(bits));
            }
            if(max==0){ end+=7;continue; }
            for(int j=0;j<rows.length();j+=2){
                int bits=Integer.parseInt(rows,j,j+2,16);
                for(int k=0;k<max;k++)if((bits&(1<<(max-1-k)))!=0){
                    for(int a=0;a<2;a++)Arrays.fill(mask[j+a],end+k*2,end+k*2+3,true);
                }
            }
            end+=max*2+3;
        }
        if(mask==null) {
            // Non-Latin scripts use the runtime's logical font, then the same solid geometry.
            var im=new BufferedImage(24*text.length()+16,24,BufferedImage.TYPE_BYTE_BINARY);
            var g=im.createGraphics();g.setFont(new Font(Font.DIALOG,Font.BOLD,17));
            g.drawString(text,0,16);end=Math.min(im.getWidth(),g.getFontMetrics().stringWidth(text)+2);g.dispose();
            mask=new boolean[im.getHeight()][end];
            for(int y=0;y<mask.length;y++)for(int x=0;x<end;x++)mask[y][x]=(im.getRGB(x,y)&255)>0;
        }
        width=Math.max(1,(end-2)*.5f);
        int height=mask.length;
        // Front/back strips, then only edges adjacent to empty space. No interior cube faces.
        for(int y=0;y<height;y++) {
            for(int x=0;x<end;){
                if(!mask[y][x]){ x++; continue; }
                int left=x;
                while(x<end && mask[y][x])x++;
                quad(left,y,x,y+1,0,1f);
                quad(left,y,x,y+1,-DEPTH,.15f);
            }
            for(int sign:new int[]{-1,1})for(int x=0;x<end;){
                if(!border(mask,x,y,0,sign,end)){ x++;continue; }
                int left=x;
                while(x<end && border(mask,x,y,0,sign,end))x++;
                int ey=sign==1?y+1:y;
                wall(left,ey,x,ey,sign==1?.24f:.67f);
            }
        }
        for(int x=0;x<end;x++)for(int sign:new int[]{-1,1})for(int y=0;y<height;){
            if(!border(mask,x,y,sign,0,end)){y++;continue;}
            int top=y;
            while(y<height && border(mask,x,y,sign,0,end))y++;
            int ex=sign==1?x+1:x;
            wall(ex,top,ex,y,sign==1?.34f:.46f);
        }
        xyz=Arrays.copyOf(xyz,count*3);rgba=Arrays.copyOf(rgba,count);
    }
    private static boolean border(boolean[][] mask,int x,int y,int dx,int dy,int w){
        return mask[y][x] && (x+dx<0||x+dx>=w||y+dy<0||y+dy>=mask.length||!mask[y+dy][x+dx]);
    }
    private void quad(int x,int y,int a,int b,float z,float l){
        v(x,y,z,l);v(x,b,z,l);v(a,b,z,l);v(a,y,z,l);
    }
    private void wall(int x,int y,int a,int b,float l){
        v(x,y,0,l);v(a,b,0,l);v(a,b,-DEPTH,l*.59f);v(x,y,-DEPTH,l*.59f);
    }
    private static int channel(int shift, float u, float light) {
        int a=(firstColour >> shift) & 255, b=(lastColour >> shift) & 255;
        float value=a+(b-a)*u;
        // Very dark swatches get a faint lit edge so their extrusion remains readable.
        return (int)(value*light + (light<.8f ? (1-value/255f)*light*21 : 0));
    }
    private void v(int x,int y,float z,float light){
        if(count==rgba.length){xyz=Arrays.copyOf(xyz,xyz.length*2);rgba=Arrays.copyOf(rgba,rgba.length*2);}
        float u=Math.clamp(x*.5f/width,0,1);
        float k=light*(1.07f-.011f*y);
        int r=channel(16,u,k), g=channel(8,u,k), b=channel(0,u,k);
        rgba[count]=0xff000000|(Math.min(r,255)<<16)|(Math.min(g,255)<<8)|Math.min(255,b);
        xyz[3*count]=(x-width)*.5f;xyz[3*count+1]=3.5f-y*.5f;xyz[3*count+2]=z;
        ++count;
    }
}

