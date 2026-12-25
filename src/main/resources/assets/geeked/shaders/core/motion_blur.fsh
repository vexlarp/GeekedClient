#version 330
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D InSampler;

out vec4 fragColor;

void main() {
    fragColor = vec4(texelFetch(InSampler, ivec2(gl_FragCoord.xy), 0).rgb, ColorModulator.a);
}
