#version 330
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:globals.glsl>
in vec3 Position;
out vec3 ray;
out vec3 mist;
flat out vec4 flower;

const float TAU=6.28318530718;
float rnd(float v) {
    vec3 a=fract(vec3(v)*vec3(.1031,.11369,.13787));
    a+=dot(a,a.yzx+19.19);
    return fract((a.x+a.y)*a.z);
}
float noise(vec3 p) {
    vec3 q=floor(p),u=fract(p);
    u=u*u*(3.-2.*u);
    float v=dot(q,vec3(1,37,113));
    return mix(mix(mix(rnd(v),rnd(v+1.),u.x),mix(rnd(v+37.),rnd(v+38.),u.x),u.y),
               mix(mix(rnd(v+113.),rnd(v+114.),u.x),mix(rnd(v+150.),rnd(v+151.),u.x),u.y),u.z);
}
void main() {
    float a=GameTime*TAU*20.;
    mist=vec3(0);
    flower=vec4(0);
    ray=Position;
    vec3 pos=Position;
    if(Position.x>90.) {
        float i=Position.x-100.;
        float total=ColorModulator.g>.5?140.:240.;
        if(i>=floor(ColorModulator.b*total)) {gl_Position=vec4(2.,2.,2.,1.);return;}
        float k=rnd(i+5.23);
        float speed=1.+floor(3.*rnd(i+23.7));
        float phase=fract(rnd(i+7.13)+GameTime*20.*speed);
        float level=1.-phase;
        float angle=i*2.39996323+a*.5+.42+.083*sin(a*5.+i)+.041*sin(a*10.+k*TAU);
        float elevation=level*1.52-.04+.028*cos(a*7.+i*5.7);
        vec3 dir=vec3(sin(angle)*cos(elevation),sin(elevation),-cos(angle)*cos(elevation));
        vec3 right=vec3(cos(angle),0,sin(angle)),up=cross(right,dir);
        float tilt=i*3.1+a*(2.+speed)+sin(9.*a+i)*1.3;
        float ca=cos(tilt),sa=sin(tilt);
        vec3 along=ca*right+sa*up;
        vec3 across=-sa*right+ca*up;
        float fold=.98*sin(i*7.+a*(6.+speed));
        across=across*cos(fold)+dir*sin(fold);
        float size=.0045+.023*k*k;
        bool whole=rnd(i+11.82)>.875;
        if(whole)size*=1.24;
        pos=31.*(dir+size*(Position.y*along+Position.z*across));
        ray=vec3(Position.yz,0.);
        float alpha=smoothstep(.02,.19,elevation)*(1.-smoothstep(1.23,1.48,elevation));
        flower=vec4(whole?2.:1.,(.5+.5*k)*alpha,rnd(i+5.4),cos(fold));
    } else {
        vec3 d=normalize(Position);
        if(d.y>-.16) {
            vec3 p=d*vec3(4.,8.,4.)+vec3(.38*sin(a),.24*cos(a),0);
            float n=noise(p);
            mist=vec3(n,.6*noise(p*2.2+5.)+.4*noise(p*4.9+11.),noise(p*.6-4.));
        }
    }
    gl_Position=ProjMat*ModelViewMat*vec4(pos,1.);
}

