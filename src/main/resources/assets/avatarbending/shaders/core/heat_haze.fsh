#version 150

// Real heat distortion, only where the mod's fire is: the scene copy is sampled with a rippling
// offset whose strength is the blurred glow around the flames (MaskSampler), so the air shimmers
// around a fireball and nowhere else. Two drifting value-noise layers, rising.

uniform sampler2D SceneSampler;
uniform sampler2D MaskSampler;
uniform float Time;
uniform float Strength;
uniform vec2 Aspect;

in vec2 texCoord;
out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x),
               mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

void main() {
    vec3 m = texture(MaskSampler, texCoord).rgb;
    float mask = clamp(max(m.r, max(m.g, m.b)) * 1.6, 0.0, 1.0);
    vec2 p = texCoord * Aspect * 18.0;
    vec2 offset = vec2(noise(p + vec2(0.0, -Time * 2.2)) - 0.5,
                       noise(p * 1.7 + vec2(4.1, -Time * 3.1)) - 0.5);
    vec2 uv = texCoord + offset * 0.014 * Strength * mask;
    fragColor = vec4(texture(SceneSampler, uv).rgb, 1.0);
}
