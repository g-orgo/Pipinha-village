#version 150

uniform sampler2D Sampler0; // game depth
uniform sampler2D Sampler1; // Distant Horizons depth

uniform mat4 InverseView;
uniform mat4 InverseLodView;
uniform vec3 LodDepthRange; // depth to clip space: scale, offset; then the depth of an empty pixel
uniform float HasLods;
uniform vec3 VoidColor;
uniform float EyeY;
uniform float Top;
uniform float Strength;

in vec2 screen;

out vec4 fragColor;

const float DENSITY = 0.03;    // per block, at the bottom of the layer
const float RAMP = 48.0;       // blocks from the top of the layer to full density
const float HORIZON = 0.12;    // the fog fades in below the horizon, so there is no line where it begins
const float MAX_ALPHA = 0.95;

// Position relative to the camera.
vec3 unproject(mat4 inverseView, float depth) {
    vec4 position = inverseView * vec4(screen, depth, 1.0);
    return position.xyz / position.w;
}

void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    vec3 down = normalize(unproject(InverseView, 1.0));
    if (down.y >= 0.0) {
        discard;
    }

    float depth = texelFetch(Sampler0, pixel, 0).r;
    float lodDepth = texelFetch(Sampler1, pixel, 0).r;
    float y = -1.0e6; // nothing there: the ray goes on into the void
    if (depth < 1.0) {
        y = EyeY + unproject(InverseView, depth * 2.0 - 1.0).y;
    } else if (HasLods > 0.5 && lodDepth != LodDepthRange.z) {
        y = EyeY + unproject(InverseLodView, lodDepth * LodDepthRange.x + LodDepthRange.y).y;
    }

    // Density grows from zero at the top of the layer; this is its sum along the ray. The eyes are always above it.
    float inside = Top - y;
    if (inside <= 0.0) {
        discard;
    }
    float amount = inside < RAMP ? inside * inside / (2.0 * RAMP) : inside - RAMP * 0.5;
    float alpha = 1.0 - exp(-DENSITY * amount / -down.y);
    alpha *= smoothstep(0.0, HORIZON, -down.y) * MAX_ALPHA * Strength;

    // Less than one color step of noise hides the bands of the gradient.
    float noise = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    fragColor = vec4(VoidColor, clamp(alpha + noise / 255.0, 0.0, 1.0));
}
