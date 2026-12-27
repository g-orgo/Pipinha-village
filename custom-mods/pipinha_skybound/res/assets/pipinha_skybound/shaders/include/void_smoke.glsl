uniform sampler2D Sampler0; // game depth
uniform sampler2D Sampler1; // Distant Horizons depth

uniform mat4 InverseView;
uniform mat4 InverseLodView;
uniform vec3 LodDepthRange; // depth to clip space: scale, offset; then the depth of an empty pixel
uniform float HasLods;
uniform float Top;          // highest point of the smoke anywhere, relative to the eyes
uniform float Scale;        // screen pixels per smoke pixel, on each axis

const float NOTHING = 1.0e5; // distance of a pixel with only sky or void

// Position relative to the camera.
vec3 unproject(mat4 inverseView, vec2 screen, float depth) {
    vec4 position = inverseView * vec4(screen, depth, 1.0);
    return position.xyz / position.w;
}

vec3 rayOf(ivec2 pixel) {
    vec2 screen = (vec2(pixel) + 0.5) / vec2(textureSize(Sampler0, 0)) * 2.0 - 1.0;
    return normalize(unproject(InverseView, screen, 1.0));
}

// Distance to what the screen pixel shows.
float distanceOf(ivec2 pixel) {
    ivec2 size = textureSize(Sampler0, 0);
    vec2 screen = (vec2(pixel) + 0.5) / vec2(size) * 2.0 - 1.0;
    float depth = texelFetch(Sampler0, pixel, 0).r;
    if (depth < 1.0) {
        return length(unproject(InverseView, screen, depth * 2.0 - 1.0));
    }
    if (HasLods > 0.5) {
        depth = texelFetch(Sampler1, pixel, 0).r;
        if (depth != LodDepthRange.z) {
            return length(unproject(InverseLodView, screen, depth * LodDepthRange.x + LodDepthRange.y));
        }
    }
    return NOTHING;
}

// Screen pixel a smoke pixel stands for. Alternating the corner keeps thin things in at least some of them.
ivec2 sourceOf(ivec2 smokePixel) {
    int scale = int(Scale);
    int corner = ((smokePixel.x + smokePixel.y) & 1) * (scale - 1);
    return min(smokePixel * scale + corner, textureSize(Sampler0, 0) - 1);
}

// Distances where the ray enters and leaves the height of the smoke. Nothing to draw when the second is not larger.
vec2 crossing(vec3 ray, float end) {
    if (Top < 0.0) {
        return ray.y < -1.0e-5 ? vec2(Top / ray.y, end) : vec2(1.0, 0.0);
    }
    return vec2(0.0, ray.y > 1.0e-5 ? min(end, Top / ray.y) : end);
}
