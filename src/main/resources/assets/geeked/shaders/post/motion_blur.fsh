#version 330

uniform sampler2D InSampler;
uniform sampler2D PrevSampler;

layout(std140) uniform BlurConfig {
    float Amount;
};

in vec2 texCoord;
out vec4 fragColor;

void main() {
    fragColor = vec4(mix(texture(InSampler, texCoord).rgb, texture(PrevSampler, texCoord).rgb, Amount), 1.0);
}
