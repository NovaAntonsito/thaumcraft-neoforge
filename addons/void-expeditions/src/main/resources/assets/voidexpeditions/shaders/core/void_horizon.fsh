#version 150

// The void horizon of a formed gate: a black hole with three slow arms and stars, in grey with a touch of violet,
// drawn in pixels a sixteenth of a block wide. pos is the place on the disc in blocks from its middle;
// state.r is how far the horizon has opened (0 to 1) and state.g the flash of its opening.

in vec2 pos;
in vec4 state;

uniform float GameTime;

out vec4 fragColor;

const float RADIUS = 2.6;

float hash(vec2 v) {
    return fract(sin(dot(v, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 v) {
    vec2 i = floor(v), f = fract(v);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

float clouds(vec2 v) {
    return noise(v) * 0.5 + noise(v * 2.1) * 0.3 + noise(v * 4.3) * 0.2;
}

void main() {
    float time = floor(GameTime * 12000.0) / 10.0;
    vec2 q = (floor(pos * 16.0) + 0.5) / 16.0;
    float r = length(q) / RADIUS;
    float open = state.r;
    if (r > open * 1.02) discard;

    float swirl = atan(q.y, q.x) + 3.64 * log(r + 0.12) + time * 0.9;
    float cloud = clouds(vec2(cos(swirl), sin(swirl)) * 2.6 + r * 3.0);
    float arms = pow(0.5 + 0.5 * cos(swirl * 3.0), 2.0) * 0.7 + cloud * 0.6;
    vec3 c = mix(vec3(0.012, 0.008, 0.04), vec3(0.45, 0.10, 0.85), smoothstep(0.45, 1.1, arms) * (1.0 - smoothstep(0.25, 1.1, r)));
    c += vec3(0.08, 0.22, 0.6) * smoothstep(0.45, 0.8, clouds(q * 1.3 + 7.0)) * smoothstep(0.3, 0.8, r);
    c += vec3(1.0, 0.72, 1.0) * exp(-pow((r - 0.27) * 13.0, 2.0)) * (0.8 + 0.5 * cloud);
    c *= smoothstep(0.17, 0.24, r);
    vec2 cell = floor(pos * 16.0);
    float star = step(0.985, hash(cell + 3.0)) * (0.5 + 0.5 * sin(time * 3.0 + hash(cell) * 40.0));
    c += vec3(0.9, 0.9, 1.0) * star * step(0.3, r);
    c += vec3(0.6, 0.2, 1.0) * smoothstep(0.88, 1.02, r) * 0.6;

    float grey = dot(c, vec3(0.3, 0.59, 0.11));
    c = mix(vec3(grey) * vec3(1.10, 1.04, 1.22), c, 0.24);
    c += vec3(0.86, 0.80, 0.95) * state.g * (1.1 - r);
    c += vec3(0.95, 0.90, 1.0) * smoothstep(open - 0.12, open, r) * (1.0 - smoothstep(0.9, 1.0, open)) * 1.5;
    fragColor = vec4(c, 1.0);
}
