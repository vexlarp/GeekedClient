#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;

uniform sampler2D Sampler2;
out vec4 ink;
out vec2 uv;

void main() {
    gl_Position = ProjMat * (ModelViewMat * vec4(Position, 1.0));
    uv = UV0;
    ink = Color * ColorModulator * texelFetch(Sampler2, UV2 / 16, 0);
}
