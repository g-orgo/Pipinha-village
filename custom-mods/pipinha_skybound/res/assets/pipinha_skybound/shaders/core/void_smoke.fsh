#version 150

#moj_import <pipinha_skybound:void_smoke.glsl>

uniform sampler3D Noise;    // tileable curls, bound by hand: the game only knows 2D textures

uniform vec3 BroadOffset;   // camera position plus wind, in tiles of each layer
uniform vec3 CurlOffset;
uniform vec3 WispOffset;
uniform vec3 LightDirection;
uniform vec3 LightColor;
uniform vec3 ShadeColor;
uniform vec3 HazeColor;
uniform float Steps;
uniform float Footprint;    // width of a smoke pixel one block away

out vec4 fragColor;

// Blocks per tile of the noise. The same numbers are in VoidSmoke.java.
const float BROAD = 1450.0;
const float CURL = 330.0;
const float WISP = 97.0;
const float TEXELS = 128.0;

const float NEAR = 36.0;       // up to here the smoke is only a veil
const float FAR = 210.0;       // from here on it is the sea
const float SEA = 24.0;        // mean surface of the sea below Top
const float FLOOR = 76.0;      // the same right under the player, below the islands
const float SWELL = 12.0;      // height of the waves
const float EDGE = 20.0;       // blocks from clear air to full smoke
const float BOTTOM = 190.0;    // nothing is marched below this
const float DENSITY = 0.10;    // per block, inside the sea
const float VEIL = 0.0030;     // per block, around the near islands
const float SOFT = 14.0;       // blocks over which the smoke dissolves against what it touches
const float HAZE = 5200.0;     // the sea takes the color of the horizon over this distance
const float HORIZON = 0.012;   // fade of the last line of the sea

float noiseAt(vec3 position, float size, vec3 offset, float footprint) {
    return textureLod(Noise, position / size + offset, log2(max(footprint * TEXELS / size, 1.0))).r;
}

// Height of a point over the local surface of the sea, without the curls.
float overSea(vec3 position, float footprint) {
    float away = smoothstep(NEAR, FAR, length(position.xz));
    float swell = noiseAt(vec3(position.x, 0.0, position.z), BROAD, BroadOffset, footprint) - 0.5;
    return position.y - (Top - mix(FLOOR, SEA, away) + swell * 4.0 * SWELL);
}

float curls(vec3 position, float footprint) {
    float large = noiseAt(position, CURL, CurlOffset, footprint);
    // The large curls push the small ones, so they roll instead of sliding.
    float small = noiseAt(position.zxy + (large - 0.5) * 34.0, WISP, WispOffset, footprint);
    return (large - 0.5) * 4.4 + (small - 0.5) * 1.5;
}

void main() {
    ivec2 source = sourceOf(ivec2(gl_FragCoord.xy));
    vec3 ray = rayOf(source);
    fragColor = vec4(0.0);
    if (ray.y >= -1.0e-4) {
        return;
    }
    float end = distanceOf(source);
    float start = Top / ray.y;
    if (end <= start) {
        return;
    }
    float last = min(end, (Top - BOTTOM) / ray.y);

    float jitter = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float traveled = start;
    float through = 1.0;
    vec3 color = vec3(0.0);
    int steps = int(Steps);
    float finest = 170.0 / Steps;
    for (int i = 0; i < steps && traveled < last && through > 0.015; i++) {
        float footprint = traveled * Footprint;
        float height = overSea(ray * traveled, footprint);
        // Clear air above the waves is crossed in one go, the rest in steps that grow with the distance.
        float jump = (height - 1.6 * EDGE) / -ray.y * 0.8;
        float stride = max(finest + traveled * 0.45 / Steps, jump);
        // Shorter steps next to what the smoke touches, where it changes the most.
        stride = min(stride, max(2.0, (end - traveled) * 0.4));
        stride = min(stride, last - traveled);
        float at = traveled + stride * jitter;
        traveled += stride;
        vec3 position = ray * at;
        height = overSea(position, footprint);

        float curl = curls(position, footprint);
        float body = clamp(0.5 - height / EDGE + curl, 0.0, 1.0);
        float veil = VEIL * smoothstep(-0.2, 1.1, curl) * smoothstep(0.0, -25.0, position.y - Top);
        float density = (DENSITY * body * body + veil) * smoothstep(0.0, SOFT + at * 0.01, end - at);
        density *= smoothstep(0.0, -6.0, position.y - Top);
        if (density < 1.0e-5) {
            continue;
        }
        // Two points towards the light: the near one draws the curls, the far one the shadow between the clouds.
        float relief = curl - curls(position + LightDirection * 11.0, footprint);
        float bulk = curl - curls(position + LightDirection * 38.0, footprint);
        float lit = 0.58 + 0.45 * relief + 0.22 * bulk + 0.012 * height;
        lit *= mix(1.0, 0.55, smoothstep(-SEA, -FLOOR - 20.0, position.y - Top));
        float kept = exp(-density * stride);
        color += through * (1.0 - kept) * mix(ShadeColor, LightColor, clamp(lit, 0.0, 1.0));
        through *= kept;
    }

    // Whatever the march did not reach is the bottom of the sea.
    float alpha = 1.0 - through;
    if (end >= NOTHING) {
        color += through * ShadeColor * 0.8;
        alpha = 1.0;
    }
    color = mix(HazeColor * alpha, color, exp(-start / HAZE));
    float fade = smoothstep(0.0, HORIZON, -ray.y);
    fragColor = vec4(color, alpha) * fade;
}
