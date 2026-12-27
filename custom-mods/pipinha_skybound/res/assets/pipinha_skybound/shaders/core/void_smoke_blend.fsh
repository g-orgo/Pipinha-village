#version 150

#moj_import <pipinha_skybound:void_smoke.glsl>

uniform sampler2D Sampler2; // smoke, color already multiplied by the alpha

uniform float Strength;

out vec4 fragColor;

// Brings the smoke to the full size of the screen. Only smoke pixels at a similar distance count, so the outline of
// the islands stays sharp, and the 5x5 average hides the grain of the march.
void main() {
    ivec2 pixel = ivec2(gl_FragCoord.xy);
    vec3 ray = rayOf(pixel);
    float end = distanceOf(pixel);
    vec2 inside = crossing(ray, end);
    if (inside.y <= inside.x) {
        discard;
    }
    vec2 place = (vec2(pixel) + 0.5) / Scale - 0.5;
    ivec2 center = ivec2(floor(place + 0.5));
    ivec2 limit = textureSize(Sampler2, 0) - 1;
    vec4 sum = vec4(0.0);
    float total = 0.0;
    for (int y = -2; y <= 2; y++) {
        for (int x = -2; x <= 2; x++) {
            ivec2 smokePixel = clamp(center + ivec2(x, y), ivec2(0), limit);
            vec2 apart = vec2(smokePixel) - place;
            float difference = abs(distanceOf(sourceOf(smokePixel)) - end) / end;
            float weight = exp(-0.45 * dot(apart, apart)) * (1.0e-5 + exp(-24.0 * difference));
            sum += texelFetch(Sampler2, smokePixel, 0) * weight;
            total += weight;
        }
    }
    vec4 smoke = sum / total * Strength;
    // Less than one color step of noise hides the bands of the gradient.
    float noise = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    fragColor = vec4(smoke.rgb + noise / 255.0 * smoke.a, smoke.a);
}
