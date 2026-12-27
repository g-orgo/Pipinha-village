#version 150

#moj_import <pipinha_skybound:void_smoke.glsl>

uniform sampler3D Noise;    // tileable curls, bound by hand: the game only knows 2D textures
uniform sampler2D Islands;  // height of the closest rims and blocks to the shore; two squares, the fine one first
uniform vec4 MapEye;        // eyes in each square, in cells
uniform float EyeY;
uniform float Bottom;       // nothing is marched below this, relative to the eyes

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

const vec2 CELL = vec2(16.0, 64.0); // blocks per cell of each square, the same numbers of IslandMap.java
const float CELLS = 256.0;

const float NEAR = 10.0;       // up to here the air is clear
const float FAR = 72.0;        // from here on the smoke has its full height
const float CLEAR = 14.0;      // the smoke next to the player stays this far below the eyes
const float BELOW_RIM = 2.0;   // the smoke stops this far below the ground of the rim
const float SAG = 20.0;        // the open void is this much lower than the rims
const float OPEN = 220.0;      // blocks from the shore to the open void
const float SWELL = 10.0;      // height of the waves in the open void
const float EDGE = 20.0;       // blocks from clear air to full smoke, in the open void
const float RIM_EDGE = 7.0;    // the same next to the islands
const float DENSITY = 0.10;    // per block, inside the sea
const float MIST = 0.0011;     // per block, the light haze over the rims
const float MIST_HEIGHT = 16.0;
const float SHROUD = 0.060;    // per block, in front of whatever is inside the smoke
const float GLIMPSE = 0.06;    // share of an island that still shows through the smoke, however thick
const float SOFT = 10.0;       // blocks over which the smoke dissolves against what it touches
const float HAZE = 5200.0;     // the sea takes the color of the horizon over this distance
const float HORIZON = 0.012;   // fade of the last line of the sea

float noiseAt(vec3 position, float size, vec3 offset, float footprint) {
    return textureLod(Noise, position / size + offset, log2(max(footprint * TEXELS / size, 1.0))).r;
}

// Height of the closest rims, relative to the eyes, and blocks to the shore, negative over land.
vec2 islandsAt(vec2 place) {
    vec2 fine = MapEye.xy + place / CELL.x;
    vec2 coarse = clamp(MapEye.zw + place / CELL.y, 0.5, CELLS - 0.5);
    vec2 aside = abs(fine - CELLS * 0.5);
    float outside = smoothstep(CELLS * 0.42, CELLS * 0.49, max(aside.x, aside.y));
    vec2 found = vec2(0.0);
    if (outside < 1.0) {
        found += textureLod(Islands, fine / vec2(CELLS, CELLS * 2.0), 0.0).rg * (1.0 - outside);
    }
    if (outside > 0.0) {
        found += textureLod(Islands, (coarse + vec2(0.0, CELLS)) / vec2(CELLS, CELLS * 2.0), 0.0).rg * outside;
    }
    return vec2(found.x - EyeY, found.y);
}

// Height of a point over the local surface of the smoke, without the curls; then the blocks to the shore.
vec2 overSea(vec3 position, float reach, float footprint) {
    vec2 islands = islandsAt(position.xz);
    float open = smoothstep(0.0, OPEN, islands.y);
    float swell = noiseAt(vec3(position.x, 0.0, position.z), BROAD, BroadOffset, footprint) - 0.5;
    float surface = islands.x - BELOW_RIM - SAG * open + swell * 4.0 * SWELL * open;
    float away = smoothstep(NEAR, reach, length(position.xz));
    return vec2(position.y - mix(min(surface, -CLEAR), surface, away), islands.y);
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
    float end = distanceOf(source);
    vec2 inside = crossing(ray, end);
    if (inside.y <= inside.x) {
        return;
    }
    float last = ray.y < -1.0e-5 ? min(inside.y, Bottom / ray.y) : inside.y;

    // Below the rims, inside the smoke, the player needs a wider bubble of clear air.
    float reach = FAR + 3.0 * clamp(islandsAt(vec2(0.0)).x, 0.0, 40.0);
    float jitter = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float traveled = inside.x;
    float through = 1.0;
    vec3 color = vec3(0.0);
    float met = 0.0; // mean distance of the smoke seen
    int steps = int(Steps);
    float finest = 130.0 / Steps;
    for (int i = 0; i < steps && traveled < last && through > 0.015; i++) {
        float footprint = traveled * Footprint;
        float height = overSea(ray * traveled, reach, footprint).x;
        // Clear air is crossed faster the higher the ray is, whatever its slope: the next island may be taller.
        float stride = max(finest + traveled * 0.9 / Steps, (height - EDGE) * 1.1);
        // Just over the smoke, long steps too, or the ray never gets to the islands far away.
        stride = max(stride, traveled * 5.2 / Steps * smoothstep(-2.0, 14.0, height));
        // Shorter steps next to what the smoke touches, where it changes the most.
        stride = min(stride, max(2.0, (end - traveled) * 0.4));
        stride = min(stride, last - traveled);
        float at = traveled + stride * jitter;
        traveled += stride;
        vec3 position = ray * at;
        vec2 sea = overSea(position, reach, footprint);
        height = sea.x;

        // Next to an island the smoke is flat and ends at once, so it never climbs over the ground.
        float open = smoothstep(0.0, OPEN, sea.y);
        float curl = curls(position, footprint);
        float body = clamp(0.5 - height / mix(RIM_EDGE, EDGE, open) + curl * mix(0.45, 1.0, open), 0.0, 1.0);
        float touch = smoothstep(0.0, SOFT + at * 0.01, end - at);
        float density = DENSITY * body * body * touch;
        if (end < NOTHING) {
            density += SHROUD * mix(0.4, 1.0, smoothstep(-0.6, 0.8, curl)) * smoothstep(2.0, -6.0, height)
                    * smoothstep(NEAR, reach, at);
        }
        density += MIST * exp(-max(height, 0.0) / MIST_HEIGHT) * smoothstep(-160.0, 0.0, sea.y)
                * smoothstep(NEAR, reach * 2.0, at);
        if (density < 1.0e-5) {
            continue;
        }
        // Two points towards the light: the near one draws the curls, the far one the shadow between the clouds.
        float relief = curl - curls(position + LightDirection * 11.0, footprint);
        float bulk = curl - curls(position + LightDirection * 38.0, footprint);
        float lit = 0.58 + 0.45 * relief + 0.22 * bulk + 0.012 * min(height, 8.0);
        lit *= mix(1.0, 0.55, smoothstep(0.0, -72.0, height));
        float kept = exp(-density * stride);
        color += through * (1.0 - kept) * mix(ShadeColor, LightColor, clamp(lit, 0.0, 1.0));
        met += through * (1.0 - kept) * at;
        through *= kept;
    }

    // Whatever is below its rim is covered here too: seen from the height of the rims, the ray skims the smoke and may
    // step over it.
    if (end < NOTHING && through > GLIMPSE) {
        vec3 position = ray * end;
        float footprint = end * Footprint;
        vec2 sea = overSea(position, reach, footprint);
        // Inland the ground itself may be a little lower than the smoke: a valley, not the side of the island.
        float height = sea.x + clamp(-sea.y * 0.25 - 4.0, 0.0, 14.0);
        float curl = curls(position, footprint);
        float cover = smoothstep(0.0, -10.0, height + 4.0 * curl) * smoothstep(NEAR * 2.0, reach * 1.5, end);
        float lit = 0.55 + 0.4 * (curl - curls(position + LightDirection * 24.0, footprint));
        float hidden = max(through * cover - GLIMPSE, 0.0);
        color += hidden * mix(ShadeColor, LightColor, clamp(lit, 0.0, 1.0));
        met += hidden * end;
        through -= hidden;
    }

    float alpha = 1.0 - through;
    met = alpha > 1.0e-3 ? met / alpha : inside.x;
    if (end < NOTHING && alpha > 1.0 - GLIMPSE) {
        float glimpse = GLIMPSE * (1.0 - smoothstep(400.0, 1200.0, end));
        color *= min(1.0, (1.0 - glimpse) / alpha);
        alpha = min(alpha, 1.0 - glimpse);
    }
    // Whatever the march did not reach is the bottom of the sea.
    if (end >= NOTHING) {
        float rest = through * smoothstep(0.0, HORIZON, -ray.y);
        // Out of steps far away it is the mean of the clouds there, and straight down the dark under them.
        float far = smoothstep(150.0, 900.0, traveled);
        color += rest * mix(ShadeColor * 0.8, mix(ShadeColor, LightColor, 0.6), far);
        alpha += rest;
    }
    fragColor = vec4(mix(HazeColor * alpha, color, exp(-met / HAZE)), alpha);
}
