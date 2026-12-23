#version 150

// The open void around the drifting islands: violet and blue clouds, and three layers of square stars.

in vec3 way;

uniform float GameTime;

out vec4 fragColor;

float hash(vec3 v) {
    v = fract(v * vec3(0.1031, 0.1030, 0.0973));
    v += dot(v, v.yxz + 33.33);
    return fract((v.x + v.y) * v.z);
}

float noise(vec3 v) {
    vec3 i = floor(v), f = fract(v);
    f = f * f * (3.0 - 2.0 * f);
    vec2 o = vec2(0.0, 1.0);
    return mix(mix(mix(hash(i), hash(i + o.yxx), f.x), mix(hash(i + o.xyx), hash(i + o.yyx), f.x), f.y),
               mix(mix(hash(i + o.xxy), hash(i + o.yxy), f.x), mix(hash(i + o.xyy), hash(i + o.yyy), f.x), f.y), f.z);
}

float clouds(vec3 v) {
    float sum = 0.0, size = 0.5;
    for (int i = 0; i < 4; i++) {
        sum += size * noise(v);
        v = v * 2.03 + vec3(17.1, 3.7, 9.2);
        size *= 0.5;
    }
    return sum;
}

void main() {
    vec3 d = normalize(way);
    float time = GameTime * 1200.0;
    float violet = smoothstep(0.42, 0.72, clouds(d * 2.6 + vec3(103.0, 101.0, 107.0) + time * 0.002));
    float blue = smoothstep(0.46, 0.74, clouds(d * 3.4 + vec3(59.0, 54.0, 52.0) - time * 0.0015));
    vec3 c = vec3(0.025, 0.012, 0.050) + vec3(0.30, 0.11, 0.48) * violet + vec3(0.05, 0.17, 0.32) * blue + vec3(0.40, 0.16, 0.38) * violet * blue;
    for (int i = 0; i < 3; i++) {
        vec3 p = d * (38.0 + 30.0 * float(i)) + 200.0;
        vec3 cell = floor(p);
        float star = hash(cell + float(i) * 19.0);
        vec3 off = abs(fract(p) - 0.5);
        float size = 0.10 + 0.14 * hash(cell + 5.0);
        if (star > 0.965 && max(off.x, max(off.y, off.z)) < size) {
            float tint = hash(cell + 9.0);
            c += (tint < 0.4 ? vec3(0.80, 0.60, 1.0) : tint < 0.7 ? vec3(0.60, 0.85, 1.0) : vec3(1.0, 0.95, 0.85))
                    * (0.45 + 0.35 * sin(time * 1.5 + star * 900.0) * hash(cell + 3.0) + 0.3 * hash(cell + 7.0));
        }
    }
    fragColor = vec4(c, 1.0);
}
