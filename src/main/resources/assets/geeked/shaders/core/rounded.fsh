#version 330
in vec2 local;
flat in vec2 shape;
in vec4 tint;
out vec4 fragColor;
void main(){
    vec2 halfSize=1.0/max(fwidth(local),vec2(.00001));
    vec2 params=shape*min(halfSize.x,halfSize.y);
    vec2 q=(abs(local)-1.0)*halfSize+params.x;
    float inside=params.x-length(max(q,0.0))-min(max(q.x,q.y),0.0);
    if(shape.y>0.0) inside=min(inside,max(1.0,params.y)-inside);
    if(inside<=-.5) discard;
    fragColor=vec4(tint.rgb,tint.a*clamp(inside+.5,0.0,1.0));
}
