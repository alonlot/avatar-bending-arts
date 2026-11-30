#version 150

// One direction of a separable gaussian, 9 texels in 5 bilinear reads (offsets and weights come
// from primitive/vfx/BloomMath.linearTaps).

uniform sampler2D DiffuseSampler;
uniform vec2 Direction;   // one texel along the blur axis
uniform vec3 Offsets;
uniform vec3 Weights;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 c = texture(DiffuseSampler, texCoord).rgb * Weights.x;
    c += texture(DiffuseSampler, texCoord + Direction * Offsets.y).rgb * Weights.y;
    c += texture(DiffuseSampler, texCoord - Direction * Offsets.y).rgb * Weights.y;
    c += texture(DiffuseSampler, texCoord + Direction * Offsets.z).rgb * Weights.z;
    c += texture(DiffuseSampler, texCoord - Direction * Offsets.z).rgb * Weights.z;
    fragColor = vec4(c, 1.0);
}
