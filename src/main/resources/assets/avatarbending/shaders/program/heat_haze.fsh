#version 150

uniform sampler2D DiffuseSampler;
uniform float HazeStrength;
uniform float GameTime;

in vec2 texCoord;
out vec4 fragColor;

void main() {
    // A cheap scrolling sine-wave refraction: displaces the sample point, so the fire/lightning
    // "shimmer" reads as heat distortion rather than a static bloom.
    vec2 uv = texCoord;
    float wobble = sin((uv.y * 40.0) + GameTime * 3.0) * 0.0025 * HazeStrength;
    uv.x += wobble;

    vec4 base = texture(DiffuseSampler, uv);

    // A mild bloom: brighten pixels that were already bright (fire cores, lightning), so the
    // effect only ever intensifies existing light sources rather than washing out the scene.
    float luma = dot(base.rgb, vec3(0.299, 0.587, 0.114));
    float bloom = smoothstep(0.7, 1.0, luma) * HazeStrength;
    fragColor = vec4(base.rgb + base.rgb * bloom * 0.6, base.a);
}
