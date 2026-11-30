#version 150

// Bright pass + 2x downsample of the mod's glow buffer (only emissive VFX are in it, never the
// sky). Four bilinear taps average a 4x4 block; a soft knee keeps faint haze out of the chain.
// Mirrors primitive/vfx/BloomMath.brightPass.

uniform sampler2D DiffuseSampler;
uniform vec2 InTexel;
uniform float Threshold;
uniform float Knee;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec3 c = texture(DiffuseSampler, texCoord + InTexel * vec2(-1.0, -1.0)).rgb
           + texture(DiffuseSampler, texCoord + InTexel * vec2( 1.0, -1.0)).rgb
           + texture(DiffuseSampler, texCoord + InTexel * vec2(-1.0,  1.0)).rgb
           + texture(DiffuseSampler, texCoord + InTexel * vec2( 1.0,  1.0)).rgb;
    c *= 0.25;
    float luma = max(c.r, max(c.g, c.b));
    float soft = clamp(luma - Threshold + Knee, 0.0, 2.0 * Knee);
    soft = soft * soft / (4.0 * Knee + 1e-5);
    float contribution = max(soft, luma - Threshold) / max(luma, 1e-5);
    fragColor = vec4(c * contribution, 1.0);
}
