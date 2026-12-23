#version 330
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
in vec3 Position;
in vec4 Color;
in vec2 UV0;
out vec2 local;
flat out vec2 shape;
out vec4 tint;
void main(){
    gl_Position=ProjMat*(ModelViewMat*vec4(Position,1.0));
    local=sign(UV0);
    shape=abs(UV0)-1.0;
    tint=Color*ColorModulator;
}
