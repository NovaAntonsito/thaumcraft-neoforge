#version 150

// What shows through a tear. The opening works as a window: the picture lies on planes behind it that always face
// the camera, so it has depth from any side and the eye always looks at whoever is looking.
// Look = blocks per unit of the picture, how open the eye is, the flash of the salis mundus, 1 for the labyrinth.

in vec3 place;

uniform vec3 Centre;
uniform vec4 Look;
uniform float Seconds;

out vec4 fragColor;

float hash(vec2 v) {
    return fract(sin(dot(v, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 v) {
    vec2 i = floor(v), f = fract(v);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), f.x), mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), f.x), f.y);
}

float clouds(vec2 v) {
    return noise(v) * 0.5 + noise(v * 2.1 + 3.0) * 0.3 + noise(v * 4.3 + 7.0) * 0.2;
}

// Grey arms turning into the middle, drawn in big pixels.
vec3 swirl(vec2 q, float time) {
    vec2 g = (floor(q * 14.0) + 0.5) / 14.0;
    vec2 e = g * vec2(1.0, 0.62);
    float r = length(e), a = atan(e.y, e.x) + 2.4 * log(r + 0.15) - time * 0.7;
    float arm = pow(0.5 + 0.5 * cos(a * 3.0), 2.0) * 0.7 + clouds(vec2(cos(a), sin(a)) * 2.4 + r * 2.0) * 0.55;
    vec3 c = vec3(0.40, 0.35, 0.52) * smoothstep(0.45, 1.15, arm) * (1.0 - smoothstep(0.3, 2.6, r));
    return c + vec3(0.10, 0.10, 0.17) * smoothstep(0.5, 0.9, clouds(g * 1.1 + 5.0));
}

// A corridor of ancient stone with light at its end.
vec3 labyrinth(vec2 b, vec2 d, float time) {
    const vec2 WALLS = vec2(1.05, 1.75);
    const float END = 14.0;
    b = clamp(b, -WALLS * 0.98, WALLS * 0.98);
    vec2 to = (WALLS - sign(d) * b) / (abs(d) + 1.0e-4);
    float z = min(to.x, to.y);
    vec2 hit = b + d * z;
    if (z >= END) {
        vec2 g = (floor((b + d * END) * 7.0) + 0.5) / 7.0;
        return vec3(0.56, 0.51, 0.68) + 0.2 * noise(g * 3.0 + time);
    }
    vec2 uv = to.x < to.y ? vec2(z, hit.y) : vec2(hit.x, z);
    vec2 k = uv * 3.2;
    k.x += 0.5 * mod(floor(k.y), 2.0);
    vec2 f = fract(k);
    float shade = (0.62 + 0.38 * hash(floor(k * 8.0))) * (0.75 + 0.35 * hash(floor(k)));
    if (f.x < 0.08 || f.y < 0.10) shade *= 0.35;
    vec3 stone = vec3(0.40, 0.35, 0.30) * shade;
    stone += vec3(0.55, 0.50, 0.68) * step(0.80, noise(uv * 5.0) * 0.6 + noise(uv * 11.0) * 0.45);
    stone *= 1.0 + 0.5 * (1.0 - smoothstep(0.20, 0.30, abs(mod(z, 2.2) - 1.1)));
    return mix(stone * (0.55 + 0.5 * exp(-z * 0.5)), vec3(0.48, 0.44, 0.60), 1.0 - exp(-z * 0.16));
}

vec3 eyeOver(vec3 c, vec2 q, float open, float time) {
    vec2 e = (floor(q * 30.0) + 0.5) / 30.0;
    float lid = 0.52 * open * sqrt(max(0.0, 1.0 - e.x * e.x / 1.1));
    vec2 iris = e - vec2(0.05 * sin(Seconds * 1.3), 0.03 * sin(Seconds * 0.9));
    float r = length(iris);
    float fibre = 0.55 + 0.45 * noise(vec2(atan(iris.y, iris.x) * 7.0, r * 6.0 - time * 0.5));
    vec3 ball = mix(vec3(0.30, 0.27, 0.36), vec3(0.13, 0.11, 0.17), smoothstep(0.4, 1.0, length(e)));
    ball = mix(ball, vec3(0.86, 0.80, 0.97) * fibre, 1.0 - smoothstep(0.36, 0.40, r));
    ball = mix(ball, vec3(1.0), (1.0 - smoothstep(0.0, 0.10, abs(r - 0.38))) * 0.35);
    ball = mix(vec3(0.01), ball, smoothstep(0.9, 1.05, abs(iris.x) / 0.085 + pow(abs(iris.y) / 0.33, 2.0)));
    if (abs(e.y) < lid) c = ball;
    if (abs(e.x) < 1.02) c += vec3(0.75, 0.68, 0.88) * (1.0 - smoothstep(0.0, 0.07, abs(abs(e.y) - lid))) * open * 0.8;
    return c;
}

void main() {
    float time = floor(Seconds * 10.0) / 10.0;
    float far = max(length(Centre.xz), 0.05);
    vec2 ahead = Centre.xz / far;
    vec3 ray = vec3(-ahead.y * place.x + ahead.x * place.z, place.y, dot(place.xz, ahead));
    // d is how far the line of sight moves sideways for each unit it goes in; b is where it crosses the opening.
    vec2 d = ray.xy / max(ray.z, 0.05);
    vec2 b = (d * far - vec2(0.0, Centre.y)) / Look.x;

    vec3 c = vec3(0.012, 0.010, 0.022);
    if (Look.w > 0.5) {
        c = labyrinth(b, d, time);
        c += vec3(0.9, 0.87, 1.0) * step(0.990, hash(floor((b + d * 0.6) * 22.0) + floor(Seconds * 0.6))) * 0.6;
    } else {
        c += swirl(b + d * 2.6, time);
        for (int i = 0; i < 3; i++) {
            float depth = 0.5 + float(i) * 1.1;
            vec2 cell = floor((b + d * depth + vec2(float(i) * 3.7, time * 0.02 * float(3 - i))) * (26.0 - float(i) * 5.0));
            float star = hash(cell + float(i) * 19.0);
            c += vec3(0.90, 0.87, 1.0) * step(0.982, star) * (0.45 + 0.55 * sin(Seconds * 2.5 + star * 900.0)) * (1.0 - 0.22 * float(i));
        }
        if (Look.y > 0.01) c = eyeOver(c, b + d * 1.5, Look.y, time);
    }
    fragColor = vec4(c + vec3(0.85, 0.80, 0.95) * Look.z, 1.0);
}
