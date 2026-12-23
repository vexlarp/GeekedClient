#version 330
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:globals.glsl>
in vec3 ray;
in vec3 mist;
flat in vec4 flower;
out vec4 fragColor;
const float TAU=6.28318530718;
const vec3 HORIZON=vec3(57,26,60)/255.;
float sq(float x){return x*x;}
float falloff(float x){return 1./(1.+x*x);}
float hash(vec2 p) {
    vec3 a=fract(p.xyx*vec3(.1031,.1030,.0973));
    a+=dot(a,a.yzx+33.33);
    return fract((a.x+a.y)*a.z);
}
float noise(vec2 p){
    vec2 i=floor(p),u=fract(p);
    u=u*u*(3.-2.*u);
    return mix(mix(hash(i),hash(i+vec2(1,0)),u.x),mix(hash(i+vec2(0,1)),hash(i+1.),u.x),u.y);
}
vec3 skyStars(vec3 d,float a, float belt){
    vec3 v=abs(d);
    vec2 uv=v.y>max(v.x,v.z)?d.xz/v.y:(v.x>v.z?d.yz/v.x:d.xy/v.z);
    vec2 p=uv*116.;
    float k=hash(floor(p));
    vec3 col=vec3(0);
    if(k>.91-.27*belt){
        float b=fract(k*431.);
        vec2 q=fract(p)-.5;
        float core=1.-smoothstep(.0,.009+.04*b,dot(q,q));
        col=mix(vec3(.4,.62,1.),vec3(1.,.55,.79),fract(k*172.))*core*(.41+.30*sin(a*4.+k*407.));
    }
    p=uv*19.;
    k=hash(floor(p));
    if(k>.954){
        vec2 q=abs(fract(p)-.5);
        float b=.7+.3*sin(a*3.+k*182.);
        float r=length(q);
        float flare=max(0.,1.-r*3.7);
        float light=falloff(r*23.)+sq(flare)*falloff(min(q.x,q.y)*90.)*2.;
        col+=mix(vec3(.71,.81,1.),vec3(1.,.58,.78),fract(k*421.))*b*light;
    }
    return col;
}
vec4 petal(){
    vec2 p=ray.xy;
    float alpha=flower.y*(.47+.53*ColorModulator.a);
    float r=length(p);
    float angle=atan(p.y,p.x+.00001);
    float edge, vein;
    if(flower.x>1.5){
        float phase=angle*5.;
        float cleft=pow(max(0.,cos(phase)),12.);
        edge=r-(.42+.59*sqrt(max(0.,.5+.5*cos(phase)))-.145*cleft);
        vein=.5+.5*cos(phase);
    }else{
        p.y+=.16*(p.x*p.x-.35);
        p.y*=1.68-.45*p.x;
        edge=length(p)-.9+.20*max(0.,1.-abs(p.y)*3.25)*smoothstep(.38,.72,p.x);
        vein=falloff(5.*p.y);
    }
    float aa=max(fwidth(edge)*.67,.008);
    float mask=1.-smoothstep(-aa,aa,edge);
    float t=flower.x>1.5?r:.52+.48*p.x;
    vec3 color=mix(vec3(.95,.11,.44),vec3(1.,.85,.89),smoothstep(.0,.94,t));
    color+=vec3(.085,.12,.08)*vein;
    color=mix(color,vec3(1.,.5,.72),flower.z*.28)*(.80+.23*flower.w);
    if(flower.x>1.5) color=mix(color,vec3(1.,.78,.41),1.-smoothstep(.08,.22,r));
    return vec4(color,alpha*mask);
}
vec3 lunar(vec3 col,vec3 d,float a){
    const vec3 axis=normalize(vec3(.015,.55,-1.));
    if(dot(d,axis)<.68)return col;
    const vec3 right=normalize(cross(axis,vec3(0,1,0)));
    vec2 p=vec2(dot(d,right),dot(d,cross(right,axis)));
    float r=length(p);
    float R=.147*ColorModulator.r;
    float e=r-R;
    float edgeFade=1.-smoothstep(.54,.72,r);
    vec3 glow=vec3(.42,.12,.19)*falloff(e*6.4)+vec3(.68,.28,.26)*falloff(e*22.)
             +vec3(.94,.56,.45)*falloff(e*112.);
    col+=glow*edgeFade;
    if(e<.003){
        vec2 uv=p/R;
        vec2 q=uv*(1.+dot(uv,uv)*.24);
        float n=noise(q*3.2+5.9)*.42+noise(q*6.7+.6)*.28+noise(q*16.8+3.)*.17+noise(q*34.8)*.13;
        float craters=smoothstep(.43,.58,n)*.65+smoothstep(.55,.65,n)*.35;
        float grain=noise(q*68.+1.9)-.5;
        vec3 face=mix(vec3(1.09,.97,.86),vec3(.96,.57,.67),craters*.74);
        face+=vec3(.08,.105,.08)*(grain*.65+uv.y);
        face+=vec3(.15,.16,.09)*smoothstep(.81,1.,r/R);
        col=mix(face,col,smoothstep(-.0014,.0014,e));
    }
    return col;
}
void main() {
    if(flower.x>.5){fragColor=petal();return;}
    vec3 d=normalize(ray);
    if(d.y<-.01){fragColor=vec4(HORIZON,1);return;}
    float a=GameTime*TAU*20.;
    float h=d.y;
    float dusk=1.-smoothstep(.03,.61,h);
    vec3 col=mix(vec3(.014,.019,.082),vec3(.15,.040,.18),dusk);
    col+=vec3(.058,.034,.105)*mist.z;
    // A long diagonal river of starlight with a wind-swept edge.
    float u=2.86*d.x+1.33*d.z;
    float offset=.09*sin(2.4*u+.38*sin(a))+.028*sin(6.6*u+.8*cos(a));
    float lane=h-.35-.48*d.x-.20*d.z-offset;
    float f=mist.x*.44+mist.y*.38+mist.z*.18;
    float belt=falloff((lane+.15*(f-.5))*6.4);
    float thin=falloff((lane+.22*(mist.y-.5))*16.);
    col+=vec3(.28,.11,.36)*belt*(.2+f);
    col+=vec3(.47,.13,.22)*thin*smoothstep(.28,.8,mist.x);
    col+=vec3(.12,.20,.53)*falloff((lane-.15)*8.)*(1.-mist.x);
    col+=skyStars(d,a,belt);
    if(ColorModulator.g<.5 && belt>.06){
        vec3 q=floor(d*465.);
        float dust=hash(q.xy+q.z*17.);
        col+=vec3(.50,.37,.45)*smoothstep(.966,1.,dust)*belt*mist.y;
    }
    col*=vec3(.67,.69,.79); col=lunar(col,d,a);
    // Wisps cross the moon at a different speed to the upper stars.
    float wind=d.x*4.+d.z*1.8;
    float low=h+.032*sin(wind*1.8+.65*cos(a))-.12+.08*(mist.x-.5);
    float cirrus=falloff(low*27.)+.58*falloff((low-.095+.03*mist.y)*53.);
    col+=vec3(.31,.10,.14)*cirrus*mist.y;
    col+=vec3(.23,.07,.092)*falloff((h-.085)*11.);
    col=mix(HORIZON,col,smoothstep(-.01,.135,h)*(.40+.60*ColorModulator.a));
    fragColor=vec4(col,1.);
}

