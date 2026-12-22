#version 330

// HENRIIZZ: animierte Hintergruende. Jede Szene wird live berechnet, SCENE kommt als Define aus der Pipeline.
layout(std140) uniform BgInfo { vec4 Info; };
out vec4 fragColor;

const float PI = 3.14159265;
const float TAU = 6.2831853;

float ss(float a, float b, float x) { float k = clamp((x - a) / (a == b ? 1e-6 : b - a), 0.0, 1.0); return k * k * (3.0 - 2.0 * k); }
#define smoothstep ss
float h1(float n) { return fract(sin(n * 12.9898 + 4.1414) * 43758.5453); }
float h2(vec2 p) { vec3 q = fract(vec3(p.xyx) * 0.1031); q += dot(q, q.yzx + 33.33); return fract((q.x + q.y) * q.z); }
vec2 h22(vec2 p) { vec3 q = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973)); q += dot(q, q.yzx + 33.33); return fract((q.xx + q.yz) * q.zy); }
float h3(vec3 p) { p = fract(p * 0.1031); p += dot(p, p.zyx + 31.32); return fract((p.x + p.y) * p.z); }
mat2 rot(float a) { float c = cos(a), s = sin(a); return mat2(c, -s, s, c); }
float n2(vec2 p) {
	vec2 i = floor(p), f = fract(p);
	f = f * f * f * (f * (f * 6.0 - 15.0) + 10.0);
	return mix(mix(h2(i), h2(i + vec2(1.0, 0.0)), f.x), mix(h2(i + vec2(0.0, 1.0)), h2(i + vec2(1.0, 1.0)), f.x), f.y);
}
float n3(vec3 p) {
	vec3 i = floor(p), f = fract(p);
	f = f * f * (3.0 - 2.0 * f);
	return mix(mix(mix(h3(i), h3(i + vec3(1.0, 0.0, 0.0)), f.x), mix(h3(i + vec3(0.0, 1.0, 0.0)), h3(i + vec3(1.0, 1.0, 0.0)), f.x), f.y),
		mix(mix(h3(i + vec3(0.0, 0.0, 1.0)), h3(i + vec3(1.0, 0.0, 1.0)), f.x), mix(h3(i + vec3(0.0, 1.0, 1.0)), h3(i + vec3(1.0, 1.0, 1.0)), f.x), f.y), f.z);
}
const mat2 FM = mat2(1.6, 1.2, -1.2, 1.6);
float fbm(vec2 p) { float s = 0.0, a = 0.5; for (int i = 0; i < 6; i++) { s += a * n2(p); p = FM * p + 3.7; a *= 0.5; } return s; }
float fbm4(vec2 p) { float s = 0.0, a = 0.5; for (int i = 0; i < 4; i++) { s += a * n2(p); p = FM * p + 3.7; a *= 0.5; } return s; }
float f3(vec3 p) { float s = 0.0, a = 0.5; for (int i = 0; i < 4; i++) { s += a * n3(p); p = p.yzx * 2.03 + 1.7; a *= 0.5; } return s; }
/** Funkelnde Sterne. */
float stars(vec2 p, float t) {
	float s = 0.0;
	for (int l = 0; l < 3; l++) {
		vec2 q = p * (22.0 + float(l) * 19.0) + float(l) * 17.3, i = floor(q), r = h22(i + float(l) * 31.0);
		float m = pow(h2(i + 7.0 + float(l)), 9.0);
		float d = length(fract(q) - 0.2 - 0.6 * r);
		s += (0.35 + 3.5 * m) * step(0.62, h2(i + 57.0 + float(l) * 3.0)) * exp(-d * d * (260.0 - 190.0 * m)) * (0.75 + 0.25 * sin(t * (1.0 + 3.0 * r.y) + r.x * 40.0));
	}
	return s;
}
vec3 aces(vec3 x) { return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0); }
float glow(float d, float r) { return r * r / (d * d + r * r); }
/** Voronoi: x = Abstand zur Mitte, y = Abstand zur Kante, z = Zufallszahl der Zelle. */
vec3 vor(vec2 p) {
	vec2 i = floor(p), f = fract(p); float a = 9.0, b = 9.0, id = 0.0;
	for (int y = -1; y <= 1; y++) for (int x = -1; x <= 1; x++) {
		vec2 g = vec2(float(x), float(y)), r = h22(i + g); float d = length(g + 0.1 + 0.8 * r - f);
		if (d < a) { b = a; a = d; id = h2(i + g + 5.3); } else if (d < b) b = d;
	}
	return vec3(a, b - a, id);
}
/** Mond mit Kratern und Schein. */
vec3 moon(vec2 p, float r, vec3 c) {
	float d = length(p) / r; vec3 col = c * 0.30 * exp(-max(0.0, d - 1.0) * 1.1);
	if (d < 1.0) { float n = fbm(p / r * 2.6 + 4.0), k = fbm(p / r * 7.0 + 9.0); float e = smoothstep(1.0, 0.94, d); col = mix(col, c * (0.62 + 0.55 * smoothstep(0.35, 0.62, n) * (0.75 + 0.5 * k)) * (1.0 - 0.25 * d * d), e); }
	return col;
}
float ridge(float x, float s) { float v = 0.0, a = 0.5, f = 1.0; for (int i = 0; i < 6; i++) { v += a * (1.0 - abs(2.0 * n2(vec2(x * f + s, s + float(i))) - 1.0)); f *= 2.1; a *= 0.48; } return v; }
/** Tannen-Reihe: 1 = im Baum. */
float pines(vec2 p, float n, float s) {
	float a = 0.0;
	for (int k = 0; k < 2; k++) {
		float x = p.x * n + float(k) * 0.5, i = floor(x), f = fract(x) - 0.5, h = (0.55 + 0.6 * h1(i + s + float(k) * 71.0)) / n * 2.6;
		f += (h1(i + s + 3.0) - 0.5) * 0.3;
		float y = p.y / h; if (y > 1.0) continue;
		float w = (1.0 - y) * 0.42, z = fract(y * 7.0); w *= 0.62 + 0.55 * (1.0 - z);
		w += 0.05 * (n2(vec2(f * 60.0 + i * 9.0, y * 70.0)) - 0.5);
		a = max(a, smoothstep(0.03, -0.01, abs(f) - w) * step(0.0, 1.0 - y));
	}
	return max(a, step(p.y, 0.0));
}

// ---------------------------------------------------------------- 0 Sonnenuntergang am Meer, 1 Mondnacht am Meer
#if SCENE == 0 || SCENE == 1
float wav(vec2 x, float t, int it) {
	float a = 0.0, f = 1.0, m = 2.0, w = 1.0, s = 0.0, v = 0.0;
	for (int i = 0; i < it; i++) { vec2 d = vec2(sin(a), cos(a)); float q = dot(d, x) * f + t * m, e = exp(sin(q) - 1.0); x -= d * e * cos(q) * w * 0.38; v += e * w; s += w; w *= 0.8; f *= 1.18; m *= 1.07; a += 1232.399; }
	return v / s;
}
const vec3 SUN = normalize(vec3(0.0, SCENE == 0 ? 0.085 : 0.30, 1.0));
vec3 sky(vec3 d, float t) {
	float y = max(0.0, d.y), s = max(0.0, dot(d, SUN));
#if SCENE == 0
	vec3 c = mix(vec3(1.0, 0.48, 0.16), vec3(0.42, 0.20, 0.38), smoothstep(0.0, 0.22, y)); c = mix(c, vec3(0.08, 0.10, 0.28), smoothstep(0.12, 0.6, y));
	float n = fbm(vec2(d.x / (y + 0.16) * 1.2 + t * 0.012, 1.0 / (y + 0.16) * 0.9)); float k = smoothstep(0.42, 0.72, n) * smoothstep(0.0, 0.12, y);
	c = mix(c, mix(vec3(0.30, 0.13, 0.24), vec3(1.6, 0.62, 0.26), pow(s, 6.0) * 0.8 + 0.15), k * 0.8);
	return c + vec3(1.4, 0.62, 0.22) * pow(s, 40.0) * 0.6 + vec3(9.0, 5.5, 2.6) * smoothstep(0.99935, 0.9996, s);
#else
	vec3 c = mix(vec3(0.05, 0.09, 0.17), vec3(0.008, 0.015, 0.045), smoothstep(0.0, 0.5, y));
	float n = fbm(vec2(d.x / (y + 0.18) * 1.1 + t * 0.015, 1.0 / (y + 0.18))); float k = smoothstep(0.45, 0.75, n);
	c += stars(d.xy * 1.5, t) * (1.0 - k) * smoothstep(0.02, 0.2, y) * 0.9; c = mix(c, vec3(0.06, 0.08, 0.13) + vec3(0.5, 0.58, 0.72) * pow(s, 14.0) * 0.6, k * 0.75);
	return c + moon(d.xy - SUN.xy, 0.055, vec3(1.0, 0.97, 0.88)) * (1.0 - 0.55 * k) + vec3(0.25, 0.32, 0.45) * pow(s, 24.0) * 0.5;
#endif
}
vec3 scene(vec2 p, float t) {
	vec3 d = normalize(vec3(p.x, p.y + 0.02 + 0.006 * sin(t * 0.5), 1.25)); if (d.y > 0.0) return aces(sky(d, t));
	vec3 o = vec3(0.0, 1.9, t * 0.35); float a = 1.1 / -d.y; float b = 1.9 / -d.y, z = a;
	for (int i = 0; i < 26; i++) { vec3 q = o + d * z; float g = q.y - wav(q.xz * 0.55, t, 9) * 0.8; if (g < 0.004 * z) break; z += g * 0.9; if (z > b) { z = b; break; } }
	vec3 q = o + d * z; float e = 0.004 * z + 0.004; vec2 x = q.xz * 0.55; float w = wav(x, t, 26);
	vec3 n = normalize(vec3(w - wav(x + vec2(e, 0.0), t, 26), e / 1.45, w - wav(x + vec2(0.0, e), t, 26))); n = normalize(mix(n, vec3(0.0, 1.0, 0.0), 0.86 * min(1.0, sqrt(z * 0.006))));
	vec3 r = reflect(d, n); r.y = abs(r.y); float f = 0.03 + 0.97 * pow(1.0 - max(0.0, dot(n, -d)), 5.0);
	vec3 deep = SCENE == 0 ? vec3(0.035, 0.050, 0.095) : vec3(0.006, 0.018, 0.038), sc = SCENE == 0 ? vec3(0.55, 0.20, 0.13) : vec3(0.05, 0.12, 0.16);
	vec3 c = deep + sc * w * w * 0.35 * (0.3 + pow(max(0.0, dot(d, SUN)), 4.0)); c = mix(c, min(sky(r, t), vec3(3.0)), f);
	c += (SCENE == 0 ? vec3(4.0, 2.0, 0.8) : vec3(1.3, 1.4, 1.5)) * pow(max(0.0, dot(r, SUN)), 420.0);
	return aces(mix(c, sky(normalize(vec3(d.x, 0.004, d.z)), t), smoothstep(40.0, 260.0, z) * 0.8));
}
#endif

// ---------------------------------------------------------------- 2 Nordlicht ueber dem Bergsee
#if SCENE == 2
vec3 sky(vec2 p, float t) {
	vec3 c = mix(vec3(0.02, 0.06, 0.12), vec3(0.004, 0.010, 0.035), smoothstep(0.0, 0.5, p.y)); c += stars(p, t) * 0.55;
	vec3 d = normalize(vec3(p.x, p.y + 0.10, 1.0)), a = vec3(0.0); float al = 0.0;
	for (int i = 0; i < 34; i++) {
		float h = 0.9 + (float(i) + h2(gl_FragCoord.xy)) * 0.045, k = h / (d.y + 0.02); vec2 q = d.xz * k * 0.55 + vec2(t * 0.02, 0.0);
		float w = n2(q * 0.7 + t * 0.03) * 2.6 + n2(q * 1.9 - t * 0.05) * 0.8; float b = pow(1.0 - abs(fract(q.y * 0.55 + w) * 2.0 - 1.0), 9.0) * (0.35 + 1.1 * n2(vec2(q.x * 9.0 + w * 6.0, t * 0.5)));
		float f = float(i) / 34.0; vec3 e = mix(vec3(0.10, 1.0, 0.45), mix(vec3(0.10, 0.65, 0.9), vec3(0.65, 0.15, 0.9), smoothstep(0.35, 1.0, f)), smoothstep(0.05, 0.6, f));
		a += e * b * exp(-f * 2.3) * smoothstep(0.0, 0.05, f + 0.02);
	}
	return c + a * 0.105 * smoothstep(0.0, 0.10, p.y);
}
vec3 view(vec2 p, float t) {
	vec3 c = sky(p, t);
	float m = ridge(p.x * 0.9 + 3.0, 2.0) * 0.42 - 0.14; float k = smoothstep(0.003, -0.003, p.y - m); float sl = ridge((p.x + 0.02) * 0.9 + 3.0, 2.0) - ridge((p.x - 0.02) * 0.9 + 3.0, 2.0);
	vec3 r = mix(vec3(0.020, 0.040, 0.070), vec3(0.16, 0.30, 0.34), smoothstep(0.04, 0.18, p.y + 0.10 * (fbm(p * 14.0) - 0.5)) * (0.65 - 2.2 * sl)) * (0.7 + 0.6 * fbm(p * 26.0)); c = mix(c, r, k);
	return mix(c, vec3(0.004, 0.012, 0.018), pines(vec2(p.x, p.y + 0.004), 30.0, 4.0));
}
vec3 scene(vec2 p, float t) {
	p.y += 0.14; if (p.y > 0.0) return aces(view(p, t) * 1.2);
	float z = 0.05 / (-p.y + 0.02); vec2 w = vec2(p.x * z * 8.0, z * 26.0 + t * 0.35); float rp = (fbm4(w) - 0.5) * 0.05 * smoothstep(0.0, 0.25, -p.y) + (n2(w * 4.0) - 0.5) * 0.006;
	return aces(view(vec2(p.x + rp * 0.5, max(0.0005, -p.y + rp)), t) * vec3(0.60, 0.70, 0.76) + vec3(0.002, 0.010, 0.016));
}
#endif

// ---------------------------------------------------------------- 3 Ueber den Wolken
#if SCENE == 3
float den(vec3 p, float t) { vec3 q = p * 0.85; float s = 0.0, a = 0.5; for (int i = 0; i < 5; i++) { s += a * n3(q); q = q * 2.07 + vec3(0.0, t * 0.05, 1.3); a *= 0.5; } float b = n2(p.xz * 0.16 + 3.0) * 1.5 - 0.55; return clamp(s * 3.0 - 1.22 + b * 0.55 - p.y * 0.80, 0.0, 1.0); }
vec3 scene(vec2 p, float t) {
	vec3 o = vec3(0.6 * sin(t * 0.05), 1.75, t * 0.45), d = normalize(vec3(p.x, p.y - 0.10, 1.1)), L = normalize(vec3(0.35, 0.16, 1.0)); float s = max(0.0, dot(d, L));
	vec3 c = mix(vec3(1.0, 0.56, 0.32), vec3(0.13, 0.27, 0.62), smoothstep(-0.05, 0.36, d.y)); c += vec3(1.0, 0.55, 0.25) * pow(s, 8.0) * 0.6 + vec3(6.0, 4.0, 2.2) * smoothstep(0.9990, 0.9997, s);
	c = mix(c, vec3(1.0, 0.86, 0.76), smoothstep(0.5, 0.75, fbm(vec2(d.x / (d.y + 0.25) + t * 0.01, 2.0 / (d.y + 0.25)))) * 0.35 * smoothstep(0.05, 0.25, d.y)); vec3 bg = c;
	if (d.y < 0.06) {
		float z = max(0.0, (1.15 - o.y) / min(-0.02, d.y)) + 0.10 * h2(gl_FragCoord.xy); vec4 a = vec4(0.0);
		for (int i = 0; i < 52; i++) {
			vec3 q = o + d * z; if (q.y < -1.3 || a.a > 0.98 || z > 34.0) break; float e = den(q, t);
			if (e > 0.01) { float l = clamp((e - den(q + L * 0.45, t)) / 0.45, 0.0, 1.0); vec3 k = mix(vec3(0.20, 0.22, 0.40), vec3(0.80, 0.70, 0.74), clamp(0.55 - e * 0.55 + q.y * 0.55, 0.0, 1.0)) + vec3(1.9, 0.85, 0.40) * l * (0.8 + 1.5 * pow(s, 3.0)); k = mix(k, bg, 1.0 - exp(-z * z * 0.0011)); float f = min(1.0, e * 0.85); a += vec4(k * f, f) * (1.0 - a.a); }
			z += max(0.07, 0.030 * z) * (e > 0.01 ? 1.0 : 1.6);
		}
		c = mix(c, bg, 0.0) * (1.0 - a.a) + a.rgb;
	}
	return aces(c * 0.82);
}
#endif

// ---------------------------------------------------------------- 4 Spiralgalaxie
#if SCENE == 4
vec3 scene(vec2 p, float t) {
	vec3 c = vec3(0.004, 0.006, 0.016) + stars(p, t) * vec3(0.9, 0.95, 1.1); float nb = fbm(p * 2.0 + 5.0); c += vec3(0.05, 0.02, 0.09) * smoothstep(0.4, 0.8, nb);
	vec2 q = rot(0.45) * p; q.y *= 2.3; float r = length(q), a = atan(q.y, q.x);
	for (int l = 0; l < 6; l++) {
		vec2 u = rot(0.45) * p; u.y = u.y * 2.3 + (float(l) - 2.5) * 0.010; float rr = length(u), an = atan(u.y, u.x) - t * 0.05; float s = an * 2.0 + log(rr + 0.02) * 5.4; vec2 w = rot(-t * 0.05 + log(rr + 0.05) * 1.6) * u;
		float du = fbm4(w * 7.0 + float(l) * 0.7), k = pow(0.5 + 0.5 * cos(s + (du - 0.5) * 2.6), 2.2) * exp(-rr * 3.3) * smoothstep(0.02, 0.22, rr); float dk = smoothstep(0.35, 0.65, fbm4(w * 12.0 + 9.0 + float(l)));
		vec3 e = mix(vec3(1.0, 0.72, 0.52), vec3(0.42, 0.56, 1.0), smoothstep(0.05, 0.45, rr)); e = mix(e, vec3(1.0, 0.28, 0.55), smoothstep(0.62, 0.80, du) * 0.8); c += e * k * (0.35 + 0.9 * dk) * 0.95;
	}
	vec2 w = rot(-t * 0.05) * q; float st = stars(w * 2.2, t) * exp(-r * 3.0); c += st * vec3(0.8, 0.9, 1.2) * 1.4;
	c += vec3(1.0, 0.80, 0.55) * (exp(-r * r * 120.0) * 2.2 + exp(-r * 13.0) * 1.3); return aces(c * 1.25);
}
#endif

// ---------------------------------------------------------------- 5 Schwarzes Loch
#if SCENE == 5
vec3 scene(vec2 p, float t) {
	float ca = 0.12 * sin(t * 0.06) + 0.15; vec3 o = vec3(0.0, 0.0, -15.0), d = normalize(vec3(p, 1.05)); o.yz = rot(-ca) * o.yz; d.yz = rot(-ca) * d.yz; float ro = 0.28; d.xy = rot(ro) * d.xy; o.xy = rot(ro) * o.xy;
	vec3 c = vec3(0.0), v = d; float al = 1.0; vec3 hh = cross(o, v); float h = dot(hh, hh); bool in0 = false;
	for (int i = 0; i < 130; i++) {
		float r = length(o); if (r < 1.0) { in0 = true; break; } if (r > 20.0 && dot(o, v) > 0.0) break;
		float st = clamp(r * 0.10, 0.045, 1.0); vec3 q = o; v += -1.5 * h * o / pow(r, 5.0) * st; o += v * st;
		if (q.y * o.y < 0.0) { vec3 k = mix(q, o, q.y / (q.y - o.y)); float R = length(k.xz); if (R > 2.5 && R < 9.5) {
			float a = atan(k.z, k.x) + t * 2.4 / pow(R, 1.1); float n = fbm4(vec2(R * 3.2, a * 3.0 + 40.0)) * 0.6 + 0.7 * n2(vec2(R * 11.0, a * 1.5)); float f = smoothstep(2.5, 3.1, R) * smoothstep(9.5, 5.0, R) * (0.25 + 1.3 * n * n);
			float dop = 1.0 + 0.62 * dot(normalize(vec3(-k.z, 0.0, k.x)), normalize(v)) * -1.0; vec3 e = mix(vec3(1.0, 0.86, 0.66), vec3(1.0, 0.36, 0.08), smoothstep(2.6, 7.5, R)); c += al * e * f * 2.3 * dop * dop * dop / (0.35 + R * 0.16); al *= 1.0 - 0.75 * clamp(f, 0.0, 1.0); } }
	}
	if (!in0) { vec3 n = normalize(v); vec2 u = vec2(atan(n.x, n.z), asin(clamp(n.y, -1.0, 1.0))); c += al * (stars(u * 0.9 + 3.0, t) * vec3(0.9, 0.95, 1.1) + vec3(0.05, 0.03, 0.09) * smoothstep(0.45, 0.8, fbm(u * 3.0)) + vec3(0.02, 0.05, 0.09) * smoothstep(0.5, 0.8, fbm(u * 2.0 + 7.0))); }
	return aces(c * 1.1);
}
#endif

// ---------------------------------------------------------------- 6 Erde aus dem All
#if SCENE == 6
vec3 scene(vec2 p, float t) {
	vec3 c = stars(p + 3.0, t) * vec3(0.8); c += vec3(0.02, 0.02, 0.05) * fbm(p * 3.0);
	vec3 o = vec3(0.0, 0.0, -2.55), d = normalize(vec3(p + vec2(0.12, 0.30), 1.25)), L = normalize(vec3(0.75, 0.52, -0.42)); float b = dot(o, d), q = b * b - dot(o, o) + 1.0, md = sqrt(max(0.0, dot(o, o) - b * b));
	float sl = dot(normalize(o + d * -b), L);
	if (q < 0.0) return aces(c + vec3(0.25, 0.55, 1.4) * exp(-(md - 1.0) * 22.0) * smoothstep(-0.35, 0.6, sl) * 1.1 + vec3(2.2, 1.7, 1.1) * exp(-(md - 1.0) * 60.0) * pow(max(0.0, sl), 10.0));
	vec3 n = o + d * (-b - sqrt(q)), w = n; w.xz = rot(t * 0.025) * w.xz; w.xy = rot(0.35) * w.xy;
	float e = f3(w * 1.9 + 2.0) * 0.72 + 0.28 * f3(w * 9.0); float land = smoothstep(0.505, 0.525, e), dl = max(0.0, dot(n, L)), day = smoothstep(-0.10, 0.22, dot(n, L)); float ab = abs(w.y);
	vec3 g = mix(vec3(0.05, 0.16, 0.05), vec3(0.42, 0.33, 0.18), smoothstep(0.45, 0.62, f3(w * 4.0 + 8.0) + 0.12 - 0.5 * abs(ab - 0.32))); g = mix(g, vec3(0.9), smoothstep(0.78, 0.88, ab + 0.12 * f3(w * 6.0)) + smoothstep(0.62, 0.72, e) * 0.6);
	vec3 s = mix(vec3(0.012, 0.055, 0.16), vec3(0.03, 0.20, 0.30), smoothstep(0.46, 0.51, e)); vec3 k = mix(s, g, land) * (0.05 + 1.35 * dl); float sp = pow(max(0.0, dot(reflect(d, n), L)), 40.0); k += vec3(1.0, 0.85, 0.65) * sp * (1.0 - land) * 0.7;
	vec3 cw = w; cw.xz = rot(t * 0.012) * cw.xz; cw += 0.16 * vec3(f3(cw * 3.0 + t * 0.01), f3(cw * 3.0 + 5.0), 0.0); float cl = smoothstep(0.47, 0.68, f3(cw * vec3(3.0, 5.0, 3.0))); k = mix(k, vec3(1.0) * (0.03 + 1.15 * dl), cl * 0.88);
	float ci = pow(n3(w * 38.0), 5.0) * smoothstep(0.42, 0.65, f3(w * 6.0 + 3.0)); k += vec3(1.0, 0.62, 0.25) * ci * land * (1.0 - day) * (1.0 - cl * 0.8) * 6.0;
	float fr = pow(1.0 - max(0.0, dot(n, -d)), 3.2); k += vec3(0.22, 0.50, 1.25) * fr * (0.05 + day) * 1.15 + vec3(1.0, 0.35, 0.10) * exp(-pow(dot(n, L) * 9.0, 2.0)) * 0.10; return aces(k);
}
#endif

// ---------------------------------------------------------------- 7 Ringplanet mit Asteroiden
#if SCENE == 7
vec3 scene(vec2 p, float t) {
	vec3 c = vec3(0.006, 0.006, 0.018) + stars(p, t); float nb = fbm(p * 1.6 + 2.0); c += vec3(0.10, 0.03, 0.16) * smoothstep(0.42, 0.85, nb) + vec3(0.02, 0.07, 0.13) * smoothstep(0.5, 0.9, fbm(p * 2.0 + 9.0));
	vec3 o = vec3(0.35 * sin(t * 0.03), 0.95, -5.2), L = normalize(vec3(-0.8, 0.45, -0.55)); vec3 f = normalize(vec3(-0.35, 0.0, 0.0) - o), r = normalize(cross(vec3(0.15, 1.0, 0.0), f)), u = cross(f, r); vec3 d = normalize(f * 1.55 + r * p.x + u * p.y);
	float b = dot(o, d), q = b * b - dot(o, o) + 1.0, tz = q > 0.0 ? -b - sqrt(q) : 1e5, tr = -o.y / d.y;
	if (tz < 1e4) { vec3 n = o + d * tz; float y = n.y, a = atan(n.z, n.x) + t * 0.05; float w = fbm4(vec2(a * 3.0, y * 9.0 + 0.5 * n2(vec2(a * 6.0, y * 14.0)))); float ba = 0.5 + 0.5 * sin(y * 26.0 + w * 3.0 + 1.6 * sin(y * 7.0)); vec3 k = mix(vec3(0.62, 0.36, 0.22), vec3(1.0, 0.82, 0.58), ba); k = mix(k, vec3(0.78, 0.30, 0.18), exp(-pow(length(vec2(sin((a + 0.8) * 0.5) * 2.0, (y + 0.28) * 2.6)) * 5.5, 2.0))); float l = max(0.0, dot(n, L)); vec3 sh = n + L * (-n.y / L.y); float R = length(sh.xz); if (-n.y / L.y > 0.0 && R > 1.35 && R < 2.45) l *= 0.38 + 0.5 * n2(vec2(R * 30.0, 1.0)); k *= 0.015 + 1.25 * l; k += vec3(1.0, 0.6, 0.35) * pow(1.0 + dot(n, d), 3.0) * l * 0.6; c = k; }
	if (tr > 0.0 && tr < tz) { vec3 n = o + d * tr; float R = length(n.xz); if (R > 1.35 && R < 2.45) { float g = 0.35 + 0.65 * n2(vec2(R * 42.0, 3.0)); g *= 0.55 + 0.6 * n2(vec2(R * 13.0, 7.0)); g *= 1.0 - 0.92 * exp(-pow((R - 2.02) * 28.0, 2.0)); g *= smoothstep(1.35, 1.45, R) * smoothstep(2.45, 2.38, R); float gr = n2(vec2(atan(n.z, n.x) * 160.0 + t * 1.4 * (3.0 - R), R * 90.0)); vec3 sb = n + L * -dot(n, L); float sh = dot(n, L) < 0.0 && length(sb) < 1.0 ? 0.05 : 1.0; c = mix(c, mix(vec3(0.85, 0.70, 0.52), vec3(0.62, 0.58, 0.60), n2(vec2(R * 9.0, 1.0))) * sh * (0.75 + 0.6 * gr), clamp(g, 0.0, 0.94)); } }
	for (int i = 0; i < 22; i++) { float fi = float(i), z = 0.4 + 2.2 * h1(fi), s = 0.016 / z * (0.5 + h1(fi + 5.0)); vec2 e = vec2(fract(h1(fi + 9.0) + t * 0.010 / z) * 2.8 - 1.4, -0.34 + 0.22 * h1(fi + 3.0) + 0.06 * sin(t * 0.1 + fi)); vec2 v = rot(t * (h1(fi) - 0.5) + fi) * (p - e); float dd = length(v * vec2(1.0, 1.4)) + s * 0.55 * (n2(v / s * 1.6 + fi * 7.0) - 0.5); float k = smoothstep(s, s * 0.86, dd); vec2 ln = rot(-(t * (h1(fi) - 0.5) + fi)) * v / s; c = mix(c, vec3(0.52, 0.44, 0.40) * (0.10 + 0.9 * clamp(0.5 - 0.65 * ln.x + 0.5 * ln.y, 0.0, 1.0)) * (0.55 + 0.8 * fbm4(v / s * 3.0 + fi)), k); }
	return aces(c * 1.2);
}
#endif

// ---------------------------------------------------------------- 8 Die Sonne
#if SCENE == 8
vec3 scene(vec2 p, float t) {
	p -= vec2(0.0, -0.05); float r = length(p), R = 0.34, a = atan(p.y, p.x); vec3 c = stars(p + 1.0, t) * vec3(0.5) * smoothstep(0.3, 0.9, r);
	float co = f3(vec3(cos(a) * 2.2, sin(a) * 2.2, r * 3.0 - t * 0.35)), c2 = f3(vec3(cos(a) * 7.0, sin(a) * 7.0, r * 5.0 - t * 0.7)); float e = max(0.0, r - R); c += vec3(1.0, 0.34, 0.06) * exp(-e * 7.0) * (0.35 + 1.5 * co * co * (0.6 + c2)) + vec3(1.0, 0.75, 0.35) * exp(-e * 32.0) * 0.9;
	for (int i = 0; i < 4; i++) { float fi = float(i), aa = fi * 1.7 + 0.4, li = fract(t * 0.05 + h1(fi)), hh = 0.05 + 0.13 * sin(li * PI); vec2 q = rot(-aa) * p - vec2(R, 0.0); q.x /= max(0.02, hh); q.y /= 0.09; float d = abs(length(q) - 1.0 + 0.25 * (n2(q * 4.0 + t) - 0.5)); if (q.x > -0.15) c += vec3(1.5, 0.40, 0.08) * exp(-d * 9.0) * sin(li * PI) * 1.3; }
	if (r < R) { float z = sqrt(R * R - r * r) / R; vec3 n = vec3(p / R, z); n.xz = rot(t * 0.04) * n.xz; vec3 q = n * 4.0; q += 0.7 * vec3(f3(q + t * 0.10), f3(q + 5.0 - t * 0.08), f3(q + 9.0)); float g = f3(q * 2.2 + t * 0.12), f = f3(q * 6.0 - t * 0.2); float k = g * 0.65 + f * 0.42; vec3 s = mix(vec3(0.75, 0.10, 0.01), vec3(1.6, 0.52, 0.06), smoothstep(0.32, 0.55, k)); s = mix(s, vec3(2.6, 1.8, 0.8), smoothstep(0.54, 0.72, k)); s *= 1.0 - 0.75 * smoothstep(0.62, 0.70, f3(n * 2.6 + 3.0)); s += vec3(1.7, 0.6, 0.12) * pow(1.0 - z, 2.0); c = mix(c, s, smoothstep(R, R - 0.004, r)); }
	return aces(c * 0.95);
}
#endif

// ---------------------------------------------------------------- 9 Hyperraum
#if SCENE == 9
vec3 scene(vec2 p, float t) {
	p += 0.05 * vec2(sin(t * 0.4), cos(t * 0.31)); float r = length(p), a = atan(p.y, p.x); vec3 c = vec3(0.0);
	float tu = f3(vec3(cos(a) * 1.6, sin(a) * 1.6, 0.22 / (r + 0.05) + t * 0.9)); c += mix(vec3(0.02, 0.10, 0.45), vec3(0.35, 0.10, 0.65), 0.5 + 0.5 * sin(a * 2.0 + t * 0.3)) * smoothstep(0.35, 0.8, tu) * smoothstep(0.0, 0.5, r) * 1.6;
	for (int l = 0; l < 5; l++) { float fl = float(l), n = 46.0 + fl * 34.0, k = floor((a + PI) / TAU * n), f = fract((a + PI) / TAU * n) - 0.5; float s = h1(k + fl * 91.0), sp = 0.35 + 0.8 * h1(k * 1.7 + fl); float z = fract(s * 9.0 - t * sp); float rr = 0.035 / (z + 0.02), ln = 0.10 + rr * 0.7; float w = f * r * TAU / n; float d = smoothstep(rr, rr + ln * 0.75, r) * smoothstep(rr + ln, rr + ln * 0.8, r); c += mix(vec3(0.55, 0.75, 1.3), vec3(1.1, 0.85, 1.3), h1(k + 3.0)) * d * exp(-w * w * 1.6e5 / (1.0 + r * 9.0)) * step(0.45, s) * (0.5 + 1.8 * (1.0 - z)); }
	c += vec3(0.65, 0.85, 1.3) * (glow(r, 0.035) * 1.6 + exp(-r * 7.0) * 0.35); return aces(c * 1.2);
}
#endif

// ---------------------------------------------------------------- 10 Synthwave
#if SCENE == 10
vec3 scene(vec2 p, float t) {
	float hz = -0.06; vec3 c;
	if (p.y > hz) {
		float y = p.y - hz; c = mix(vec3(0.95, 0.22, 0.55), vec3(0.10, 0.02, 0.24), smoothstep(0.0, 0.42, y)); c = mix(c, vec3(0.02, 0.01, 0.08), smoothstep(0.3, 0.6, y)); c += stars(p, t) * smoothstep(0.12, 0.4, y);
		vec2 s = p - vec2(0.0, 0.13); float d = length(s), k = smoothstep(0.202, 0.199, d); float b = fract((s.y - t * 0.012) * 26.0), w = clamp(0.55 - (s.y + 0.02) * 4.5, 0.0, 0.75); if (s.y < 0.07) k *= smoothstep(w - 0.04, w + 0.04, b); c = mix(c, mix(vec3(1.0, 0.16, 0.55), vec3(1.0, 0.86, 0.25), smoothstep(-0.16, 0.18, s.y)) * 1.15, k); c += vec3(1.0, 0.25, 0.5) * exp(-max(0.0, d - 0.2) * 8.0) * 0.35 * (1.0 - k);
		float x = abs(p.x), m = max(0.0, x - 0.24) * 0.85, f = 0.0; float xx = x * 7.0, i = floor(xx); f = mix(h1(i + sign(p.x) * 9.0), h1(i + 1.0 + sign(p.x) * 9.0), fract(xx)) * m * 0.65 + m * 0.10; float e = f - y;
		if (e > 0.0) { c = vec3(0.05, 0.01, 0.14); float g = min(abs(fract(xx) - 0.5) * -1.0 + 0.5, 1.0); float l1 = smoothstep(0.03, 0.0, g), l2 = smoothstep(0.05, 0.0, abs(fract(y * 26.0 / (0.4 + f * 5.0)) - 0.5) * -1.0 + 0.5), l3 = smoothstep(0.004, 0.0, e); c += vec3(0.25, 0.75, 1.0) * (l1 * 0.6 + l2 * 0.5 + l3 * 1.4); }
	} else {
		float y = hz - p.y, z = 0.10 / y; vec2 g = vec2(p.x * z * 6.0, z * 5.0 + t * 1.1); vec2 w = fwidth(g), l = abs(fract(g - 0.5) - 0.5); float a = max(smoothstep(w.x * 1.5 + 0.018, 0.0, l.x), smoothstep(w.y * 1.5 + 0.018, 0.0, l.y)); float gl = exp(-l.x * 9.0) + exp(-l.y * 9.0);
		c = vec3(0.035, 0.005, 0.10) + vec3(1.0, 0.20, 0.85) * (a * 1.0 + gl * 0.16) * smoothstep(0.0, 0.09, y) + vec3(1.0, 0.25, 0.6) * exp(-y * 18.0) * 0.7; c += vec3(1.0, 0.45, 0.4) * exp(-p.x * p.x * 22.0) * exp(-y * 4.0) * 0.28 * (0.6 + 0.4 * sin(y * 160.0 - t * 5.0));
	}
	return aces(c * 0.95);
}
#endif

// ---------------------------------------------------------------- 11 Flug durch die Neonstadt
#if SCENE == 11
float hg(vec2 c) { if (abs(c.x) < 0.6 || mod(c.y, 6.0) < 0.5) return 0.0; float h = h2(c); return 0.7 + 5.2 * h * h; }
vec3 scene(vec2 p, float t) {
	vec3 o = vec3(0.5 + 0.12 * sin(t * 0.25), 1.55 + 0.25 * sin(t * 0.17), t * 0.85), d = normalize(vec3(p.x + 0.05 * sin(t * 0.2), p.y + 0.02, 0.95)); vec3 fog = mix(vec3(0.42, 0.10, 0.42), vec3(0.03, 0.05, 0.16), smoothstep(-0.05, 0.4, d.y)), c = fog + stars(p, t) * smoothstep(0.1, 0.4, d.y) * 0.4;
	vec2 i = floor(o.xz), s = sign(d.xz), dl = abs(1.0 / d.xz), sd = (s * (i - o.xz) + s * 0.5 + 0.5) * dl; float z = 0.0; bool hit = false; vec3 n = vec3(0.0); float tz = 0.0;
	for (int k = 0; k < 46; k++) { float h = hg(i), ne = min(sd.x, sd.y); if (h > 0.0) { if (o.y + d.y * z < h) { hit = true; tz = z; break; } float tp = (h - o.y) / d.y; if (tp > z && tp < ne) { hit = true; tz = tp; n = vec3(0.0, 1.0, 0.0); break; } } else if (d.y < 0.0) { float tp = -o.y / d.y; if (tp > z && tp < ne) { hit = true; tz = tp; n = vec3(0.0, 2.0, 0.0); break; } }
		if (sd.x < sd.y) { z = sd.x; sd.x += dl.x; i.x += s.x; n = vec3(-s.x, 0.0, 0.0); } else { z = sd.y; sd.y += dl.y; i.y += s.y; n = vec3(0.0, 0.0, -s.y); } }
	if (hit) {
		vec3 q = o + d * tz; float r = h2(i + 3.3); vec3 e = r < 0.33 ? vec3(0.15, 0.85, 1.0) : r < 0.66 ? vec3(1.0, 0.22, 0.75) : vec3(1.0, 0.62, 0.20); vec3 k = vec3(0.018, 0.022, 0.045);
		if (n.y > 1.5) { vec2 g = fract(q.xz); float w = 0.5 + 0.5 * fbm4(q.xz * 7.0); k = vec3(0.02, 0.025, 0.05) + mix(vec3(0.7, 0.12, 0.5), vec3(0.1, 0.45, 0.6), fbm4(q.xz * 0.6)) * 0.45 * w; bool st = abs(i.x) < 0.6; float ax = st ? g.x : g.y, al = st ? q.z : q.x; k += vec3(1.0, 0.85, 0.6) * smoothstep(0.018, 0.004, abs(ax - 0.5)) * step(0.5, fract(al * 3.0)) * 0.7; for (int l = 0; l < 2; l++) { float sg = l == 0 ? 1.0 : -1.0, u = al * 1.0 - sg * t * 2.2, id = floor(u), f = fract(u); float ca = step(0.45, h1(id + float(l) * 50.0)); vec2 v = vec2((ax - 0.5 - sg * 0.2) * 1.0, (f - 0.5)); k += (l == 0 ? vec3(1.0, 0.10, 0.08) : vec3(1.0, 0.95, 0.8)) * ca * exp(-dot(v * vec2(26.0, 9.0), v * vec2(26.0, 9.0))) * 4.0; } }
		else if (n.y > 0.5) { vec2 g = abs(fract(q.xz) - 0.5); k += e * smoothstep(0.455, 0.49, max(g.x, g.y)) * 1.8; }
		else { float u = n.x != 0.0 ? q.z : q.x; vec2 w = vec2(fract(u) * 9.0, q.y * 9.0), wi = floor(w), wf = fract(w); float on = step(0.52, h2(wi + i * 17.0)) * step(0.12, wf.x) * step(wf.x, 0.82) * step(0.2, wf.y) * step(wf.y, 0.78); float fl = h2(wi * 1.3 + i * 7.0); vec3 wc = mix(vec3(1.0, 0.72, 0.38), mix(vec3(0.4, 0.75, 1.0), e, 0.5), step(0.55, fl)); k += wc * on * (0.25 + 0.95 * fl) * (0.85 + 0.15 * sin(t * 2.0 + fl * 60.0)); float eg = abs(fract(u) - 0.5); k += e * (smoothstep(0.478, 0.495, eg) * 1.5 + smoothstep(0.42, 0.5, eg) * 0.12); float H = hg(i); k += e * smoothstep(0.05, 0.0, abs(q.y - H + 0.03)) * 2.0; if (r > 0.55 && q.y > H * 0.35 && q.y < H * 0.35 + 0.55 && eg < 0.36) { float sc = 0.5 + 0.5 * sin(q.y * 34.0 - t * 4.0 + fbm4(vec2(u * 9.0, q.y * 7.0 + t)) * 9.0); k = mix(k, mix(e, vec3(1.0, 0.95, 1.0), sc * sc) * (0.6 + 0.9 * sc), 0.92); } k += e * exp(-q.y * 2.2) * 0.10; }
		c = mix(k, fog, 1.0 - exp(-tz * tz * 0.0042));
	}
	return aces(c * 1.25);
}
#endif

// ---------------------------------------------------------------- 12 Regen am Fenster
#if SCENE == 12
vec3 city(vec2 p, float t) {
	vec3 c = mix(vec3(0.015, 0.02, 0.05), vec3(0.07, 0.05, 0.10), smoothstep(0.5, -0.4, p.y));
	for (int i = 0; i < 46; i++) { float f = float(i), k = h1(f + 2.0); vec2 q = vec2(h1(f) * 2.2 - 1.1, h1(f + 40.0) * 0.72 - 0.5 + 0.25 * h1(f + 7.0)); if (i < 12) { q.y = -0.30 - 0.12 * k; q.x = fract(h1(f) + t * (i < 6 ? 0.018 : -0.022) * (0.6 + k)) * 2.6 - 1.3; } float r = 0.035 + 0.055 * h1(f + 11.0), d = length(p - q); vec3 e = k < 0.3 ? vec3(1.0, 0.62, 0.22) : k < 0.5 ? vec3(1.0, 0.18, 0.12) : k < 0.7 ? vec3(0.25, 0.62, 1.0) : k < 0.85 ? vec3(1.0, 0.86, 0.6) : vec3(0.85, 0.25, 1.0); c += e * smoothstep(r, r * 0.90, d) * (0.16 + 0.16 * smoothstep(0.7 * r, r, d)) * (0.8 + 0.2 * sin(t * h1(f + 3.0) * 2.0 + f)); }
	return c;
}
vec3 drops(vec2 p, float t) {
	vec2 o = vec2(0.0); float a = 0.0;
	for (int l = 0; l < 2; l++) { float s = l == 0 ? 7.0 : 11.0; vec2 g = p * vec2(s, s * 0.32), i = floor(g); g.y += t * (0.10 + 0.05 * float(l)) + h1(i.x + float(l) * 9.0) * 7.0; i = floor(g); vec2 f = fract(g) - 0.5; float r = h2(i + float(l) * 31.0); if (r < 0.35) continue; float x = (r - 0.5) * 0.55 + 0.10 * sin(g.y * 9.0 + r * 30.0); float tm = fract(t * 0.12 * (0.6 + r) + r * 5.0); float y = 0.42 - 0.84 * smoothstep(0.0, 0.85, tm) - 0.0; vec2 q = (f - vec2(x, y)) * vec2(1.0, 3.1); float R = 0.085 + 0.05 * r, d = length(q * vec2(1.0, q.y > 0.0 ? 0.72 : 1.0)); float k = smoothstep(R, R * 0.8, d); o += q / R * k; a = max(a, k); float tr = smoothstep(0.045, 0.015, abs(f.x - x)) * step(y, f.y) * smoothstep(0.5, 0.0, f.y - y); vec2 tq = vec2(f.x - x, (fract(g.y * 9.0) - 0.5) * 0.09); float tk = smoothstep(0.032, 0.018, length(tq)) * step(y + 0.05, f.y) * step(f.y, 0.45); o += tq / 0.03 * tk; a = max(a, max(tk, tr * 0.35)); }
	for (int l = 0; l < 2; l++) { float s = l == 0 ? 26.0 : 48.0; vec2 g = p * s, i = floor(g), r = h22(i + float(l) * 77.0); vec2 q = fract(g) - 0.3 - 0.4 * r; float life = fract(t * 0.05 + r.x * 9.0), R = (0.10 + 0.16 * r.y) * smoothstep(0.0, 0.1, life) * smoothstep(1.0, 0.8, life) * step(0.4, h2(i + 3.0)) + 1e-4; float k = smoothstep(R, R * 0.75, length(q)); o += q / max(R, 0.01) * k; a = max(a, k); }
	return vec3(o, a);
}
vec3 scene(vec2 p, float t) {
	vec3 d = drops(p, t); vec3 c = city(p, t) * 0.92 + 0.012; if (d.z > 0.01) { vec3 e = city(-(p * 0.3 + d.xy * 0.42) + vec2(0.0, -0.05), t) * 1.5 + 0.02; float r = length(d.xy); e *= 1.0 - 0.55 * smoothstep(0.55, 1.0, r); e += vec3(0.8, 0.9, 1.0) * smoothstep(0.35, 0.0, length(d.xy - vec2(-0.35, 0.45))) * 0.45; c = mix(c, e, d.z); }
	return aces(c * 1.8);
}
#endif

// ---------------------------------------------------------------- 13 Verschneiter Wald
#if SCENE == 13
vec4 fir(vec2 p, float n, float s, vec3 dk, vec3 sn) {
	vec4 o = vec4(0.0);
	for (int k = 0; k < 2; k++) {
		float x = p.x * n + float(k) * 0.5, i = floor(x), f = fract(x) - 0.5, r = h1(i + s + float(k) * 71.0), h = (0.7 + 0.6 * r) / n * 2.5; f += (h1(i + s + 3.0) - 0.5) * 0.35; float y = p.y / h; if (y > 1.02 || y < -0.02) continue;
		float g = 8.0 + floor(r * 4.0), y2 = y + abs(f) * 0.16 + 0.014 * sin(f * 70.0 + r * 9.0), z = fract(y2 * g); float w = (1.02 - y) * 0.36 * (0.52 + 0.62 * (1.0 - z)) + 0.012 * (n2(vec2(f * 50.0, y * 90.0) + i) - 0.5);
		float a = smoothstep(0.012, -0.012, abs(f) - w); a = max(a, step(abs(f), 0.022) * step(y, 0.12)); vec3 c = mix(dk, sn, smoothstep(0.80, 0.30, z + 0.55 * (fbm4(vec2(f * 26.0, y * 60.0) + i) - 0.5)) * 0.85) * (0.80 - 0.55 * f / max(w, 0.02) * 0.5); c *= 0.55 + 0.45 * smoothstep(1.0, 0.7, z); o = mix(o, vec4(c, 1.0), a);
	}
	return o;
}
vec3 scene(vec2 p, float t) {
	vec3 c = mix(vec3(0.46, 0.56, 0.74), vec3(0.05, 0.09, 0.23), smoothstep(-0.2, 0.5, p.y)); c += stars(p, t) * smoothstep(0.1, 0.4, p.y) * 0.5; c += moon(p - vec2(0.42, 0.30), 0.055, vec3(1.0, 0.97, 0.90));
	for (int l = 0; l < 5; l++) { float f = float(l); vec2 q = p + vec2(t * 0.003 * (f * f + 1.0) + f * 3.1, 0.10 + f * 0.075); q.y -= 0.05 * n2(vec2(q.x * 1.6, f * 5.0)) + 0.012 * n2(vec2(q.x * 7.0, f)); float e = f / 4.0; vec4 k = fir(q + vec2(0.0, 0.012), 9.0 - f * 1.5, f * 13.0, mix(vec3(0.34, 0.44, 0.60), vec3(0.020, 0.050, 0.095), sqrt(e)), mix(vec3(0.62, 0.72, 0.90), vec3(0.50, 0.64, 0.92), e)); if (l == 4) k.a *= smoothstep(0.32, 0.55, abs(p.x)); c = mix(c, k.rgb, k.a); vec3 sn = mix(vec3(0.60, 0.70, 0.90), vec3(0.40, 0.54, 0.82), e) * (0.72 + 0.40 * fbm(q * vec2(3.0, 10.0) + f)) + 0.35 * step(0.985, h2(floor(q * 260.0))) * vec3(0.6, 0.7, 1.0); c = mix(c, sn, smoothstep(0.002, -0.002, q.y)); if (l < 4) c = mix(c, vec3(0.48, 0.58, 0.78), exp(-abs(q.y - 0.02) * 15.0) * 0.32 * (0.6 + 0.7 * fbm4(q * vec2(3.0, 6.0) + vec2(t * 0.05, 0.0)))); }
	for (int l = 0; l < 6; l++) { float f = float(l), s = 26.0 - f * 4.0; vec2 q = p * s + vec2(t * (0.5 + 0.2 * f) + sin(t * 0.4 + f) * 0.6, t * (1.5 + 0.35 * f)), i = floor(q), r = h22(i + f * 19.0); float R = 0.05 + 0.10 * r.x, d = length(fract(q) - 0.25 - 0.5 * r + 0.08 * vec2(sin(t * 2.0 + r.x * 20.0), 0.0)); c += vec3(0.9, 0.95, 1.0) * smoothstep(R, R * 0.2, d) * step(0.6, h2(i + 5.0)) * 0.65; }
	return aces(c * 0.95);
}
#endif

// ---------------------------------------------------------------- 14 Duenen im Abendlicht
#if SCENE == 14
float dn(vec2 p) { p.x += 0.9 * sin(p.y * 0.35) + 0.5 * n2(p * 0.4); float a = p.x * 0.55 + p.y * 0.16, f = fract(a), i = floor(a); float h = f < 0.72 ? f / 0.72 : (1.0 - f) / 0.28; h = h * h * (3.0 - 2.0 * h); return h * (0.55 + 0.7 * n2(vec2(i * 3.0, p.y * 0.35))) + 0.5 * n2(p * 0.22); }
float dnf(vec2 p, float t) { float r = sin(p.x * 46.0 + p.y * 8.0 + 5.0 * n2(p * 3.0)); return dn(p) + 0.0035 * r; }
vec3 scene(vec2 p, float t) {
	vec3 o = vec3(t * 0.05, 2.15, t * 0.13), d = normalize(vec3(p.x, p.y - 0.06, 1.35)), L = normalize(vec3(-0.75, 0.24, 0.62)); float s = max(0.0, dot(d, L)); vec3 sk = mix(vec3(1.0, 0.60, 0.34), vec3(0.22, 0.32, 0.60), smoothstep(-0.02, 0.36, d.y)); sk += vec3(1.0, 0.5, 0.2) * pow(s, 5.0) * 0.5; sk = mix(sk, vec3(1.0, 0.72, 0.55), 0.5 * smoothstep(0.5, 0.8, fbm(vec2(d.x * 1.5 / (d.y + 0.2) + t * 0.01, 1.4 / (d.y + 0.2)))) * smoothstep(0.03, 0.2, d.y));
	float z = 0.3; bool hit = false; for (int i = 0; i < 80; i++) { vec3 q = o + d * z; float g = q.y - dn(q.xz); if (g < 0.002 * z) { hit = true; break; } z += g * 0.55; if (z > 42.0) break; }
	vec3 c = sk; if (hit) { vec2 q = (o + d * z).xz; float e = 0.004 + 0.002 * z; vec3 n = normalize(vec3(dnf(q, t) - dnf(q + vec2(e, 0.0), t), e, dnf(q, t) - dnf(q + vec2(0.0, e), t))); float l = max(0.0, dot(n, L)), sh = 1.0; vec3 w = vec3(q.x, dn(q), q.y); for (int i = 1; i < 14; i++) { vec3 u = w + L * float(i) * 0.16; sh = min(sh, 0.5 + 5.0 * (u.y - dn(u.xz)) / float(i)); } sh = smoothstep(0.0, 1.0, sh); vec3 k = vec3(0.90, 0.50, 0.25) * (l * sh * 2.1 * vec3(1.0, 0.82, 0.62) + vec3(0.13, 0.14, 0.26)); k *= 0.92 + 0.16 * h2(floor(q * 260.0)); float cr = fbm4(vec2(q.x * 2.0 - t * 1.6, q.y * 5.0)); k += vec3(1.0, 0.70, 0.45) * smoothstep(0.52, 0.8, cr) * 0.22 * sh; c = mix(k, sk * 0.95, 1.0 - exp(-z * z * 0.0022)); }
	c = mix(c, vec3(1.0, 0.72, 0.48), smoothstep(0.5, 0.9, fbm(vec2(p.x * 3.0 - t * 0.35, p.y * 10.0))) * 0.20 * smoothstep(0.15, -0.3, p.y)); return aces(c * 0.92);
}
#endif

// ---------------------------------------------------------------- 15 Bergsee am Morgen, 16 Gruenes Tal
#if SCENE == 15 || SCENE == 16
float ter(vec2 p, int oc) { float a = 0.0, b = 1.0; vec2 q = p * 0.18, dd = vec2(0.0); for (int i = 0; i < oc; i++) { float n = n2(q), e = 0.03; vec2 g = vec2(n2(q + vec2(e, 0.0)) - n, n2(q + vec2(0.0, e)) - n) / e; dd += g; a += b * n / (1.0 + dot(dd, dd) * 0.35); b *= 0.5; q = mat2(1.6, -1.2, 1.2, 1.6) * q; }
#if SCENE == 15
	float m = smoothstep(1.6, 9.0, length(vec2(p.x, (p.y - 4.0) * 0.42))); return mix(-0.35, a * 4.6 - 1.1, m);
#else
	return a * 2.6 - 1.5 + smoothstep(1.0, 9.0, abs(p.x)) * 1.7;
#endif
}
const vec3 L = normalize(vec3(0.62, SCENE == 15 ? 0.26 : 0.62, 0.55));
vec3 sky(vec3 d, float t) { float s = max(0.0, dot(d, L)), y = max(0.0, d.y);
#if SCENE == 15
	vec3 c = mix(vec3(1.0, 0.68, 0.46), vec3(0.28, 0.42, 0.72), smoothstep(0.0, 0.32, y)); c += vec3(1.0, 0.45, 0.18) * pow(s, 6.0) * 0.6;
#else
	vec3 c = mix(vec3(0.72, 0.85, 0.98), vec3(0.14, 0.36, 0.78), smoothstep(0.0, 0.5, y)); c += vec3(0.6, 0.5, 0.3) * pow(s, 20.0) * 0.4;
#endif
	vec2 q = d.xz / (y + 0.14); float n = fbm(q * 0.9 + vec2(t * 0.02, 0.0)), k = smoothstep(0.46, 0.72, n); return mix(c, mix(SCENE == 15 ? vec3(0.62, 0.46, 0.55) : vec3(0.78, 0.82, 0.90), vec3(1.05, SCENE == 15 ? 0.82 : 1.02, SCENE == 15 ? 0.70 : 1.0), clamp((n - fbm4(q * 0.9 + vec2(t * 0.02, 0.0) + L.xz * 0.2)) * 4.0 + 0.6, 0.0, 1.0)), k * 0.85 * smoothstep(0.01, 0.12, y)); }
vec3 land(vec3 o, vec3 d, float t, int st, float mx, out float z) {
	z = 0.4 + 0.3 * h2(gl_FragCoord.xy); bool hit = false; float pz = z; for (int i = 0; i < st; i++) { vec3 q = o + d * z; float g = q.y - ter(q.xz, 4); if (g < 0.0015 * z) { hit = true; break; } pz = z; z += max(0.012 * z, g * 0.42); if (z > mx || q.y > 5.5) break; } if (!hit) { z = 1e4; return sky(d, t); }
	vec2 q = (o + d * z).xz; float h = ter(q, 9), e = 0.006 + 0.0016 * z; vec3 n = normalize(vec3(h - ter(q + vec2(e, 0.0), 9), e, h - ter(q + vec2(0.0, e), 9))); float l = max(0.0, dot(n, L)), sh = 1.0; for (int i = 1; i < 12; i++) { float s = float(i) * 0.24; sh = min(sh, 0.4 + 3.0 * (h + L.y * s - ter(q + L.xz * s, 4)) / s); } sh = clamp(sh, 0.0, 1.0); float r = fbm4(q * 5.0), sl = n.y;
#if SCENE == 15
	vec3 k = mix(vec3(0.20, 0.17, 0.17), vec3(0.34, 0.29, 0.27), r); k = mix(k, vec3(0.05, 0.10, 0.05) * (0.6 + r), smoothstep(0.52, 0.72, sl) * smoothstep(1.0, 0.45, h + r * 0.4)); k = mix(k, vec3(0.92, 0.95, 1.0), smoothstep(0.85, 1.25, h + r * 0.5) * smoothstep(0.40, 0.62, sl)); vec3 sc = vec3(1.0, 0.66, 0.42) * 2.6;
#else
	vec3 k = mix(vec3(0.34, 0.30, 0.25), vec3(0.45, 0.41, 0.35), r); vec3 gr = mix(vec3(0.09, 0.24, 0.035), vec3(0.32, 0.42, 0.07), n2(q * 1.3) * 0.6 + 0.4 * n2(q * 40.0)); k = mix(k, gr, smoothstep(0.55, 0.74, sl)); float tr = smoothstep(0.52, 0.60, n2(q * 0.9 + 4.0)) * smoothstep(0.32, 0.12, vor(q * 7.0).x) * smoothstep(0.6, 0.8, sl); k = mix(k, vec3(0.03, 0.10, 0.025), tr); k = mix(k, vec3(0.95), smoothstep(2.9, 3.3, h + r * 0.4) * smoothstep(0.45, 0.65, sl)); vec3 fl = h2(floor(q * 110.0)) > 0.95 ? vec3(1.0, 0.85, 0.2) : k; k = mix(k, fl, smoothstep(0.7, 0.85, sl) * (1.0 - tr) * smoothstep(6.0, 1.5, z)); float cs = smoothstep(0.42, 0.62, fbm4(q * 0.22 + vec2(t * 0.03, 0.0))); sh *= 1.0 - 0.65 * cs; vec3 sc = vec3(1.0, 0.93, 0.80) * 2.3;
#endif
	k *= l * sh * sc + (0.32 + 0.3 * n.y) * (SCENE == 15 ? vec3(0.34, 0.42, 0.66) : vec3(0.42, 0.56, 0.80)); return mix(k, sky(normalize(vec3(d.x, 0.03, d.z)), t), 1.0 - exp(-pow(z * (SCENE == 15 ? 0.050 : 0.040), 1.6)));
}
vec3 scene(vec2 p, float t) {
	float z; vec3 d = normalize(vec3(p.x, p.y - (SCENE == 15 ? -0.03 : 0.08), 1.25));
#if SCENE == 15
	vec3 o = vec3(0.7 * sin(t * 0.05), 0.34, 0.6 * sin(t * 0.031)); vec3 c = land(o, d, t, 80, 30.0, z); float w = -o.y / d.y; if (d.y < 0.0 && w < z) { vec3 q = o + d * w; float f = 1.0 / (1.0 + w * 0.35); vec2 g = q.xz * 5.0; vec3 n = normalize(vec3((n2(g + vec2(t * 0.6, 0.0)) - 0.5) * 0.07 * f + (n2(g * 3.0 - t) - 0.5) * 0.03 * f, 1.0, (n2(g.yx + vec2(0.0, t * 0.5)) - 0.5) * 0.10 * f)); vec3 r = reflect(d, n); r.y = abs(r.y); float zz; vec3 e = land(q, r, t, 34, 22.0, zz); float fr = 0.12 + 0.88 * pow(1.0 - max(0.0, dot(n, -d)), 3.0); c = mix(vec3(0.02, 0.07, 0.09), e, fr) + vec3(2.0, 1.2, 0.6) * pow(max(0.0, dot(r, L)), 260.0); c = mix(c, vec3(1.0, 0.80, 0.68), smoothstep(0.40, 0.85, fbm4(vec2(q.x * 0.35 + t * 0.03, q.z * 0.6))) * 0.30 * smoothstep(3.0, 12.0, w)); }
#else
	vec3 o = vec3(0.6 * sin(t * 0.05), 0.0, t * 0.28); float g = 0.0; for (int i = 0; i < 3; i++) g = max(g, ter(o.xz + vec2(0.0, float(i) * 0.7), 3)); o.y = 1.05 + 0.55 * ter(vec2(o.x, o.z + 1.0) * 1.0, 2); o.y = max(o.y, g + 0.45); vec3 c = land(o, d, t, 76, 30.0, z);
#endif
	return aces(c * 1.02);
}
#endif

// ---------------------------------------------------------------- 17 Quallen in der Tiefe
#if SCENE == 17
vec3 jelly(vec2 p, float t, vec3 a, vec3 b) {
	float pu = sin(t * 1.7), w = 1.0 + 0.10 * pu; vec2 q = p / vec2(w, 1.0 - 0.07 * pu); vec3 c = vec3(0.0); float r = length(q * vec2(1.0, 1.15)); float an = atan(q.x, q.y + 0.35); float ed = -0.12 + 0.045 * cos(an * 26.0);
	if (q.y > ed - 0.05) { float k = smoothstep(1.0, 0.97, r) * smoothstep(ed - 0.02, ed + 0.02, q.y); float rim = smoothstep(0.55, 1.0, r), ri = pow(0.5 + 0.5 * cos(an * 26.0), 6.0); c += k * (a * (0.16 + 0.85 * rim * rim) + mix(a, vec3(1.0), 0.5) * ri * 0.25 * smoothstep(0.2, 0.9, r) + b * exp(-dot(q - vec2(0.0, 0.25), q - vec2(0.0, 0.25)) * 9.0) * 0.9 + vec3(1.0) * exp(-pow((r - 0.93) * 24.0, 2.0)) * 0.45); }
	for (int i = 0; i < 9; i++) { float f = (float(i) - 4.0) / 4.0, y = -(p.y + 0.08); if (y < 0.0) break; float L = 2.9 - 1.0 * abs(f) + 0.4 * h1(float(i)); float x = f * 0.72 * w * (1.0 - 0.10 * y) + (0.05 + 0.07 * y) * sin(y * 3.2 - t * 2.0 + float(i) * 1.3) * (0.6 + y * 0.4); float fd = smoothstep(L, 0.2, y); float th = i > 2 && i < 6 ? 0.085 + 0.04 * sin(y * 15.0 - t * 2.0 + float(i)) : 0.013; c += mix(a, b, y / L) * fd * (smoothstep(th, 0.0, abs(p.x - x)) * (i > 2 && i < 6 ? 0.38 : 0.9)); }
	return c + a * 0.10 * exp(-dot(p, p) * 0.55);
}
vec3 scene(vec2 p, float t) {
	vec3 c = mix(vec3(0.002, 0.012, 0.045), vec3(0.01, 0.13, 0.24), smoothstep(-0.5, 0.6, p.y)); float a = atan(p.x + 0.2, 1.1 - p.y); c += vec3(0.10, 0.45, 0.60) * pow(n2(vec2(a * 13.0, t * 0.15)) * n2(vec2(a * 27.0 + 5.0, t * 0.2)), 1.6) * smoothstep(-0.4, 0.7, p.y) * 1.1;
	for (int i = 0; i < 9; i++) { float f = float(i), s = 0.045 + 0.105 * pow(h1(f + 4.0), 2.0) + (i == 8 ? 0.07 : 0.0); float y = fract(h1(f + 1.0) + t * 0.007 * (0.6 + s * 8.0)) * 2.2 - 0.75; vec2 q = vec2(h1(f + 8.0) * 1.9 - 0.95 + 0.05 * sin(t * 0.3 + f), y); vec3 e = i % 3 == 0 ? vec3(0.95, 0.35, 0.80) : i % 3 == 1 ? vec3(0.30, 0.75, 1.0) : vec3(0.60, 0.42, 1.0); vec2 v = rot(0.22 * sin(t * 0.23 + f * 2.0)) * (p - q) / s; if (dot(v, v) < 18.0) c += jelly(v, t + f * 1.7, e, e.zxy) * smoothstep(0.02, 0.10, s) * smoothstep(4.2, 3.0, length(v)); }
	for (int l = 0; l < 3; l++) { vec2 q = p * (9.0 + 6.0 * float(l)) + vec2(sin(t * 0.2 + float(l)), -t * 0.13), i = floor(q), r = h22(i + float(l) * 9.0); c += vec3(0.5, 0.9, 1.0) * exp(-pow(length(fract(q) - 0.2 - 0.6 * r) * 17.0, 2.0)) * 0.30 * (0.5 + 0.5 * sin(t + r.x * 30.0)); } return aces(c * 1.35);
}
#endif

// ---------------------------------------------------------------- 18 Koi-Teich
#if SCENE == 18
vec4 fish(vec2 p, float t, float id) {
	float s = sin(t * 3.0 - p.x * 2.6) * 0.10 * smoothstep(0.5, -1.4, p.x); p.y += s; float x = p.x, w = 0.27 * sqrt(max(0.0, 1.0 - pow(abs((x - 0.12) / 0.92), 2.2))) * (0.75 + 0.25 * smoothstep(-0.9, 0.3, x)); float d = abs(p.y) - w; float b = smoothstep(0.012, -0.012, d) * step(-0.8, x) * step(x, 1.03);
	float tl = smoothstep(-0.68, -0.85, x) * smoothstep(-1.55, -1.40, x + 0.35 * (0.33 - abs(p.y)) * 2.0 - 0.0) * smoothstep(0.02, -0.02, abs(p.y) - (0.05 + 0.44 * (-0.72 - x))); vec2 f = vec2(x - 0.32, abs(p.y) - 0.22); f = rot(0.75) * f; float fi = smoothstep(0.03, 0.0, length(f * vec2(1.0, 2.3) - vec2(-0.17, 0.0)) - 0.24) * (1.0 - b);
	vec3 A = id < 0.33 ? vec3(1.0, 0.95, 0.90) : id < 0.66 ? vec3(1.0, 0.52, 0.10) : vec3(0.95, 0.93, 0.90), B = id < 0.33 ? vec3(0.95, 0.18, 0.05) : id < 0.66 ? vec3(1.0, 0.92, 0.75) : vec3(0.06, 0.06, 0.09); float pt = smoothstep(0.50, 0.54, n2(vec2(x * 3.2, p.y * 3.0) + id * 57.0)); vec3 c = mix(A, B, pt); vec2 sc = vec2(x * 15.0, p.y * 19.0 + 0.5 * floor(mod(x * 15.0, 2.0))); c *= 0.90 + 0.14 * smoothstep(0.2, 0.5, length(fract(sc) - 0.5)); c *= 0.55 + 0.55 * sqrt(max(0.0, 1.0 - pow(p.y / max(w, 0.01), 2.0))); c += vec3(0.35) * exp(-pow((p.y + 0.05) * 14.0, 2.0)) * b; c = mix(c, vec3(0.02), smoothstep(0.035, 0.02, length(vec2(x - 0.82, abs(p.y) - 0.13))));
	float rayl = 0.75 + 0.25 * sin(atan(p.y, x + 0.4) * 60.0); vec3 fc = mix(A, vec3(1.0), 0.3) * rayl; float al = max(b, max(tl, fi) * 0.68); return vec4(mix(fc, c, b), al);
}
vec3 scene(vec2 p, float t) {
	vec2 rp = vec2(0.0); float rg = 0.0; for (int i = 0; i < 6; i++) { float f = float(i), T = t * 0.25 + f / 6.0, k = floor(T), a = fract(T); vec2 q = (h22(vec2(k, f * 7.0)) - 0.5) * vec2(1.9, 1.0), v = p - q; float d = length(v), w = sin((d - a * 0.42) * 110.0) * exp(-pow((d - a * 0.42) * 15.0, 2.0)) * (1.0 - a); rp += v / (d + 1e-3) * w * 0.010; rg += w; }
	vec2 u = p + rp + 0.004 * vec2(sin(p.y * 22.0 + t), cos(p.x * 19.0 - t)); vec3 v = vor(u * 7.5 + 3.0); vec3 c = mix(vec3(0.05, 0.10, 0.10), vec3(0.22, 0.25, 0.22), v.z) * smoothstep(0.02, 0.22, v.y) * (0.75 + 0.5 * fbm4(u * 24.0)) * (1.0 - 0.4 * v.x); c = mix(c, vec3(0.015, 0.16, 0.15), 0.58);
	float ca = 0.0; for (int i = 0; i < 2; i++) { vec2 q = u * (6.0 + 3.0 * float(i)) + vec2(t * 0.16, -t * 0.11) * (float(i) * 2.0 - 1.0); q += 0.5 * vec2(sin(q.y * 1.3 + t * 0.7), cos(q.x * 1.4 - t * 0.6)); ca += pow(1.0 - clamp(vor(q).y * 1.7, 0.0, 1.0), 6.0); } c += vec3(0.35, 0.75, 0.65) * ca * 0.22;
	for (int k = 0; k < 2; k++) for (int i = 0; i < 7; i++) { float f = float(i), s = 0.105 + 0.045 * h1(f + 3.0), sp = 0.10 + 0.05 * h1(f), R = 0.24 + 0.24 * h1(f + 9.0), a = (t * sp / R * 0.6 + f * 2.4) * (i % 2 == 0 ? 1.0 : -1.0); vec2 q0 = (vec2(h1(f + 20.0), h1(f + 30.0)) - 0.5) * vec2(1.25, 0.5), ps = q0 + R * vec2(cos(a) * 1.25, sin(a) * 0.62), tg = normalize(vec2(-sin(a) * 1.25, cos(a) * 0.62)) * (i % 2 == 0 ? 1.0 : -1.0); vec2 w = u - ps - (k == 0 ? vec2(0.028, -0.045) : vec2(0.0)); w = vec2(dot(w, tg), dot(w, vec2(-tg.y, tg.x))) / s; if (dot(w, w) < 4.0) { vec4 e = fish(w, t * 1.2 + f * 2.0, h1(f + 50.0)); if (k == 0) c *= 1.0 - 0.45 * e.a; else c = mix(c, e.rgb * vec3(0.86, 0.96, 0.92) * (0.85 + 0.35 * ca), e.a * 0.96); } }
	for (int k = 0; k < 2; k++) for (int i = 0; i < 9; i++) { float f = float(i), r = 0.075 + 0.075 * h1(f + 2.0); vec2 q = vec2((h1(f + 5.0) - 0.5) * 1.9, (h1(f + 6.0) - 0.5) * 1.05); q += (normalize(q + 0.001) * 0.18) * smoothstep(0.45, 0.1, length(q)) + 0.006 * vec2(sin(t * 0.5 + f), cos(t * 0.4 + f)); vec2 w = p - q - (k == 0 ? vec2(0.02, -0.03) : vec2(0.0)); w = rot(f * 1.3) * w; float d = length(w), an = atan(w.y, w.x), cu = smoothstep(0.02, 0.06, abs(an) - 0.16 * (1.0 - d / r)); float e = smoothstep(r, r - 0.004, d + 0.003 * sin(an * 9.0)) * cu; if (k == 0) { c *= 1.0 - 0.5 * e; continue; } vec3 g = mix(vec3(0.10, 0.32, 0.10), vec3(0.32, 0.56, 0.16), smoothstep(0.0, r, d) * 0.6 + 0.4 * fbm4(w * 40.0)); g += vec3(0.16, 0.20, 0.08) * smoothstep(0.10, 0.0, abs(fract(an * 11.0 / TAU + 0.5) - 0.5) * d / r * 2.2); g *= 0.75 + 0.5 * smoothstep(-r, r, w.x + w.y); c = mix(c, g, e); if (i % 3 == 0) for (int m = 0; m < 3; m++) { float M = float(m), fr = r * (0.72 - 0.19 * M); float pa = an * 9.0 / TAU + M * 0.5, pf = abs(fract(pa) - 0.5) * 2.0; float pd = d / fr; float pe = smoothstep(0.04, -0.04, pd - (1.0 - 0.75 * pow(pf, 2.4))); vec3 pc = mix(vec3(0.96, 0.32, 0.60), vec3(1.0, 0.90, 0.95), smoothstep(0.1, 1.0, pd)) * (0.82 + 0.22 * (1.0 - pf)); c = mix(c, pc, pe); if (m == 2) c = mix(c, vec3(1.0, 0.82, 0.22), smoothstep(fr * 0.42, fr * 0.34, d)); } }
	c += vec3(0.6, 0.8, 0.85) * max(0.0, rg) * 0.13 + vec3(0.35, 0.5, 0.55) * smoothstep(0.58, 0.85, fbm4(p * vec2(3.0, 5.0) + t * 0.06)) * 0.22; return aces(c * 1.75);
}
#endif

// ---------------------------------------------------------------- 19 Gluehwuermchen-Wiese
#if SCENE == 19
vec3 scene(vec2 p, float t) {
	vec3 c = mix(vec3(0.05, 0.13, 0.17), vec3(0.008, 0.018, 0.06), smoothstep(-0.15, 0.45, p.y)); c += stars(p, t) * smoothstep(-0.05, 0.25, p.y) * 0.8; c += moon(p - vec2(-0.48, 0.27), 0.05, vec3(1.0, 0.96, 0.85)); c = mix(c, vec3(0.012, 0.035, 0.045), pines(p + vec2(0.0, 0.10), 9.0, 2.0)); c = mix(c, vec3(0.006, 0.02, 0.026), pines(p + vec2(0.3, 0.16), 6.0, 8.0)); c += vec3(0.05, 0.12, 0.13) * exp(-pow((p.y + 0.15) * 9.0, 2.0)) * (0.5 + fbm4(vec2(p.x * 3.0 + t * 0.04, p.y * 8.0)));
	for (int l = 0; l < 7; l++) {
		float f = float(l), y0 = -0.13 - 0.055 * f, n = 95.0 - f * 11.0, H = 0.085 + 0.030 * f; vec3 e = mix(vec3(0.05, 0.13, 0.10), vec3(0.010, 0.030, 0.018), f / 6.0); if (p.y < y0) c = mix(c, e * 0.6, 1.0);
		for (int m = 0; m < 4; m++) { float x = p.x * n + float(m) * 0.25 + f * 9.7, y = (p.y - y0 + 0.02) / H; float bi = floor(x); for (int o = -1; o <= 1; o++) { float i = bi + float(o), r = h1(i + f * 131.0 + float(m) * 57.0), hh = 0.5 + 0.6 * r; if (y > hh || y < -0.5) continue; float be = (r - 0.5) * 2.4 + 0.7 * sin(t * 0.9 + i * 0.05 + p.x * 3.0) + 0.3 * sin(t * 2.3 + i); float yy = max(0.0, y / hh), bx = i + 0.5 + be * yy * yy; float w = 0.30 * (1.0 - yy); c = mix(c, e * (0.55 + 1.6 * yy * (0.5 + r)), smoothstep(w, w * 0.4, abs(x - bx))); } }
		for (int i = 0; i < 7; i++) { float k = float(i) + f * 9.0; vec2 q = vec2(h1(k) * 2.0 - 1.0 + 0.10 * sin(t * 0.31 + k) + 0.05 * sin(t * 0.83 + k * 2.0), y0 + 0.02 + 0.22 * h1(k + 3.0) + 0.05 * sin(t * 0.47 + k * 1.7)); float d = length(p - q), on = pow(0.5 + 0.5 * sin(t * (0.7 + h1(k + 8.0)) + k * 3.0), 2.0), s = 0.0022 + 0.0006 * f; c += vec3(0.85, 1.0, 0.30) * on * (glow(d, s) * 1.5 + 0.16 * exp(-d * (46.0 - 3.0 * f))); }
	}
	return aces(c * 1.35);
}
#endif

// ---------------------------------------------------------------- 20 Lavalampe, 21 Fluessiges Chrom
#if SCENE == 20 || SCENE == 21
float map(vec3 p, float t) {
	float d = 1e3;
	for (int i = 0; i < 9; i++) {
		float f = float(i), r = 0.26 + 0.26 * h1(f + 3.0);
#if SCENE == 20
		vec3 c = vec3(1.9 * sin(f * 2.4 + 0.13 * t), 1.75 * sin(t * (0.10 + 0.09 * h1(f)) + f * 1.9), 0.5 * cos(f * 3.1 + t * 0.12)); float e = length((p - c) * vec3(1.0, 0.86, 1.0)) - r;
#else
		vec3 c = vec3(1.5 * sin(t * (0.20 + 0.12 * h1(f)) + f * 2.4), 0.85 * cos(t * (0.17 + 0.10 * h1(f + 5.0)) + f * 1.7), 0.8 * sin(t * 0.21 + f * 3.0)); float e = length(p - c) - r;
#endif
		float k = 0.55, h = max(k - abs(d - e), 0.0) / k; d = min(d, e) - h * h * k * 0.25;
	}
#if SCENE == 20
	float a = p.y + 1.75 - 0.10 * sin(p.x * 2.0 + t * 0.4), h = max(0.8 - abs(d - a), 0.0) / 0.8; d = min(d, a) - h * h * 0.2;
#endif
	return d;
}
vec3 env(vec3 d, float t) {
#if SCENE == 20
	return mix(vec3(0.20, 0.02, 0.10), vec3(1.0, 0.45, 0.12), smoothstep(0.7, -0.8, d.y));
#else
	float y = d.y, x = atan(d.x, d.z); vec3 c = mix(vec3(0.03, 0.03, 0.06), vec3(0.42, 0.55, 0.85), smoothstep(-0.2, 1.0, y)); c += vec3(1.6, 1.5, 1.5) * smoothstep(0.62, 0.70, sin(x * 2.0 + 0.6)) * smoothstep(0.05, 0.2, y) * smoothstep(0.75, 0.5, y); c += vec3(1.3, 0.35, 0.75) * smoothstep(0.35, 0.0, abs(y + 0.25)) * (0.5 + 0.5 * sin(x + t * 0.2)); c += vec3(0.1, 0.75, 1.1) * smoothstep(0.30, 0.0, abs(y - 0.05)) * (0.5 - 0.5 * sin(x + t * 0.2)); return c + vec3(2.5) * smoothstep(0.93, 0.97, y);
#endif
}
vec3 scene(vec2 p, float t) {
	vec3 o = vec3(0.0, 0.0, -4.2), d = normalize(vec3(p, 1.25)); float z = 2.2, g = 9.0; bool h = false; for (int i = 0; i < 56; i++) { float e = map(o + d * z, t); g = min(g, e); if (e < 0.003) { h = true; break; } z += e * 0.9; if (z > 7.0) break; }
#if SCENE == 20
	vec3 c = mix(vec3(0.10, 0.015, 0.14), vec3(0.62, 0.10, 0.10), smoothstep(0.55, -0.6, p.y)); c += vec3(1.0, 0.35, 0.08) * exp(-(p.y + 0.5) * 3.2) * 0.8 + vec3(0.9, 0.18, 0.12) * exp(-max(0.0, g) * 5.0) * 0.35;
#else
	vec3 c = mix(vec3(0.015, 0.018, 0.035), vec3(0.08, 0.09, 0.16), smoothstep(0.9, 0.0, length(p))) + vec3(0.10, 0.03, 0.09) * fbm4(p * 2.0 + t * 0.03);
#endif
	if (h) { vec3 q = o + d * z; vec2 e = vec2(0.003, -0.003); vec3 n = normalize(e.xyy * map(q + e.xyy, t) + e.yyx * map(q + e.yyx, t) + e.yxy * map(q + e.yxy, t) + e.xxx * map(q + e.xxx, t)); vec3 r = reflect(d, n); float f = pow(1.0 + dot(n, d), 4.0);
#if SCENE == 20
		float u = smoothstep(1.4, -1.6, q.y); c = mix(vec3(0.95, 0.10, 0.22), vec3(1.7, 0.72, 0.10), u) * (0.50 + 0.65 * (0.5 - 0.5 * n.y)) + vec3(0.9, 0.35, 0.1) * f * 0.8 + vec3(1.0, 0.85, 0.8) * pow(max(0.0, dot(r, normalize(vec3(-0.4, 0.8, -0.6)))), 38.0) * 0.8; c *= 0.75 + 0.25 * smoothstep(0.0, 0.5, map(q + n * 0.5, t));
#else
		c = env(r, t) * mix(vec3(0.82, 0.85, 0.92), vec3(1.0), f) * (0.45 + 0.55 * smoothstep(0.0, 0.45, map(q + r * 0.45, t)));
#endif
	}
	return aces(c);
}
#endif

// ---------------------------------------------------------------- 22 Marmor-Tinte
#if SCENE == 22
vec3 scene(vec2 p, float t) {
	p *= 1.7; t *= 0.07; vec2 q = vec2(fbm(p + t), fbm(p + vec2(5.2, 1.3) - t * 0.8)), r = vec2(fbm(p + 3.2 * q + vec2(1.7, 9.2) + t * 0.9), fbm(p + 3.2 * q + vec2(8.3, 2.8) - t * 0.7)); float f = fbm(p + 3.4 * r), e = 0.01; vec2 g = vec2(fbm(p + vec2(e, 0.0) + 3.4 * r) - f, fbm(p + vec2(0.0, e) + 3.4 * r) - f) / e;
	vec3 c = mix(vec3(0.02, 0.10, 0.22), vec3(0.05, 0.55, 0.62), smoothstep(0.25, 0.65, f)); c = mix(c, vec3(0.62, 0.10, 0.45), smoothstep(0.42, 0.72, r.x)); c = mix(c, vec3(0.97, 0.93, 0.90), smoothstep(0.50, 0.74, q.y + 0.25 * (f - 0.5))); float v = abs(fract(f * 7.0 + r.y * 3.0) - 0.5); float go = smoothstep(0.055, 0.015, v) * smoothstep(0.42, 0.58, r.y); vec3 n = normalize(vec3(-g * 0.35, 1.0)); float s = pow(max(0.0, dot(n, normalize(vec3(-0.45, 0.55, 0.8)))), 26.0); c *= 0.75 + 0.45 * n.x + 0.25 * n.y; c = mix(c, vec3(1.0, 0.72, 0.28) * (0.55 + 1.1 * s + 0.4 * h2(floor(p * 260.0))), go); return aces((c + s * 0.35) * 0.85);
}
#endif

// ---------------------------------------------------------------- 23 Feuerwerk ueber der Stadt
#if SCENE == 23
vec3 fw(vec2 p, float t) {
	vec3 c = vec3(0.0);
	for (int i = 0; i < 8; i++) {
		float f = float(i), T = t * 0.30 + f * 0.377, k = floor(T), a = fract(T) * 3.3; vec2 r = h22(vec2(k * 3.1 + f * 7.0, f)); vec2 o = vec2((r.x - 0.5) * 1.5, 0.10 + 0.26 * r.y); float u = h1(k + f * 13.0); vec3 e = 0.55 + 0.45 * cos(TAU * (u + vec3(0.0, 0.33, 0.67)));
		if (a < 0.7) { float y = mix(-0.35, o.y, 1.0 - pow(1.0 - a / 0.7, 2.0)); vec2 q = p - vec2(o.x + 0.006 * sin(a * 30.0), y); c += vec3(1.0, 0.75, 0.4) * (glow(length(q), 0.003) + 0.6 * exp(-abs(q.x) * 700.0) * step(q.y, 0.0) * exp(q.y * 22.0)); continue; }
		a -= 0.7; vec2 q = p - o; float R = 0.30 * (1.0 - exp(-a * 2.3)), fd = exp(-a * 1.25) * smoothstep(2.6, 1.6, a); if (length(q) > 0.55) continue; c += e * 0.30 * exp(-dot(q, q) * 14.0) * fd; if (a < 0.12) c += vec3(1.0, 0.95, 0.85) * glow(length(q), 0.03);
		for (int j = 0; j < 58; j++) { float g = float(j), z = 1.0 - 2.0 * (g + 0.5) / 58.0, h = g * 2.39996 + u * 9.0, w = sqrt(1.0 - z * z); vec2 v = vec2(cos(h) * w, sin(h) * w) * (0.88 + 0.12 * h1(g)); vec2 A = v * R - vec2(0.0, 0.05 * a * a), B = v * R * 0.80 - vec2(0.0, 0.05 * a * a * 0.7), ab = A - B; float m = clamp(dot(q - B, ab) / max(1e-6, dot(ab, ab)), 0.0, 1.0), d = length(q - B - ab * m); float tw = a > 1.0 ? 0.5 + 0.5 * sin(t * 26.0 + g * 5.0) : 1.0; c += mix(e, vec3(1.0, 0.95, 0.8), 0.25 + 0.4 * m * exp(-a * 3.0)) * glow(d, 0.0013) * m * fd * tw * 1.7; }
	}
	return c;
}
vec3 scene(vec2 p, float t) {
	float w = -0.26; vec2 q = p; bool re = p.y < w; if (re) { float z = w - p.y; q.y = w + z * 0.95; q.x += (fbm4(vec2(p.x * 6.0, z * 60.0 - t * 1.2)) - 0.5) * 0.10 * (0.3 + z * 3.0); q.y += (n2(vec2(p.x * 9.0, z * 90.0 - t * 2.0)) - 0.5) * 0.03; }
	vec3 f = fw(q, t); vec3 c = mix(vec3(0.05, 0.045, 0.11), vec3(0.006, 0.008, 0.028), smoothstep(-0.25, 0.4, q.y)) + stars(q, t) * 0.4 * smoothstep(-0.05, 0.3, q.y) + vec3(0.42, 0.20, 0.30) * exp(-(q.y - w) * 6.5); c += f * 1.6; float sm = fbm(q * 3.0 + vec2(t * 0.02, 0.0)); c += vec3(0.10, 0.09, 0.13) * smoothstep(0.45, 0.8, sm) * smoothstep(-0.3, 0.1, q.y) * 0.6;
	for (int l = 0; l < 3; l++) { float n = 9.0 + float(l) * 5.0, x = q.x * n + float(l) * 7.7, i = floor(x), r = h1(i + float(l) * 41.0), H = (0.05 + 0.15 * r * r) * (1.25 - 0.32 * float(l)); vec2 g = vec2(fract(x), (q.y - w) / H); float tw = step(0.12 * r, g.x) * step(g.x, 1.0 - 0.10 * r); float b = tw * step(g.y, 1.0 - 0.12 * step(g.x, 0.3)); if (r > 0.8) b = max(b, step(abs(g.x - 0.5), 0.015) * step(g.y, 1.35)); vec3 k = vec3(0.020, 0.022, 0.045) * (1.0 + 0.9 * (2.0 - float(l))) ; vec2 v = vec2(g.x * floor(5.0 + 4.0 * r), (q.y - w) * 95.0), vi = floor(v), vf = fract(v); float on = step(0.60, h2(vi + i * 9.0 + float(l))) * step(0.2, vf.x) * step(vf.x, 0.75) * step(0.25, vf.y) * step(vf.y, 0.75); k += mix(vec3(1.0, 0.72, 0.38), vec3(0.6, 0.8, 1.0), step(0.8, h2(vi + 3.0))) * on * 0.65; c = mix(c, k, b * step(0.0, q.y - w)); }
	if (re) c = c * vec3(0.55, 0.62, 0.72) + vec3(0.004, 0.008, 0.018); return aces(c * 1.35);
}
#endif

// ---------------------------------------------------------------- 24 Digitaler Regen
#if SCENE == 24
float gly(vec2 f, float s) { f = f * vec2(5.0, 7.0); vec2 i = floor(f); if (i.x < 0.5 || i.y < 0.5 || i.x > 4.5 || i.y > 6.5) return 0.0; float m = step(0.5, h2(vec2(min(i.x, 2.0 + step(0.5, h1(s + 2.0)) * i.x), i.y) + floor(s) * 7.3)); vec2 g = fract(f) - 0.5; return m * smoothstep(0.62, 0.40, max(abs(g.x), abs(g.y))); }
vec3 scene(vec2 p, float t) {
	vec3 c = vec3(0.0, 0.012, 0.006) + vec3(0.0, 0.05, 0.025) * exp(-dot(p, p) * 3.0);
	for (int l = 0; l < 4; l++) { float f = float(l), n = 84.0 - f * 15.0; vec2 q = p * vec2(n, n * 0.68) + f * 31.7; float ci = floor(q.x), sp = (4.0 + 7.0 * h1(ci + f * 9.0)) * (0.7 + 0.25 * f), L = 14.0 + 16.0 * h1(ci + 4.0), P = L + 26.0; q.y += 0.0; float ri = floor(q.y), hd = -t * sp + h1(ci * 1.7 + f) * 90.0; float d = mod(ri - hd, P); float tr = d < L ? pow(1.0 - d / L, 1.6) : 0.0; float s = h2(vec2(ci, ri)) * 90.0 + floor(t * (1.0 + 6.0 * step(0.86, h2(vec2(ci, ri + 9.0)))) + h2(vec2(ri, ci)) * 5.0) * step(0.6, h2(vec2(ci + 3.0, ri))) * 13.0; float g = gly(fract(q), s); float hh = step(d, 1.0); float dep = 0.16 + 0.28 * f; vec2 fc = fract(q) - 0.5; c += (mix(vec3(0.05, 0.95, 0.35), vec3(0.75, 1.0, 0.85), hh) * g * (tr + hh * 0.7) + vec3(0.02, 0.45, 0.17) * exp(-dot(fc, fc) * 5.0) * (tr * 0.18 + hh * 0.7)) * dep; }
	return aces(c * 1.35);
}
#endif

// ---------------------------------------------------------------- 25 Kristallhoehle
#if SCENE == 25
vec4 cr(vec2 p, float a, float L, float w, float s, float t, vec3 e) {
	p = rot(a) * p; float y = p.y / L; float k = w * (y > 0.76 ? (1.0 - y) / 0.24 : 0.82 + 0.18 * y / 0.76); if (y < 0.0 || y > 1.0) return vec4(0.0); float x = p.x / max(k, 1e-4); float al = smoothstep(1.0, 0.96, abs(x)); float f = x < -0.35 ? 0.30 : x < 0.40 ? 0.78 : 0.48; if (y > 0.76) f = x < -0.1 ? 0.62 : 1.05; float ed = max(smoothstep(0.05, 0.0, abs(x + 0.35)), smoothstep(0.05, 0.0, abs(x - 0.40))) * step(y, 0.76) + smoothstep(0.012, 0.0, abs(y - 0.76)) + smoothstep(0.90, 0.98, abs(x)) * 0.7; float in1 = fbm4(vec2(x * 1.6 + s, y * 5.0 + s * 3.0)); vec3 c = e * (f * (0.30 + 0.75 * in1) + 0.55 * exp(-y * 2.2) * (0.75 + 0.25 * sin(t * 0.8 + s * 5.0))) + mix(e, vec3(1.0), 0.6) * ed * 0.55; c += vec3(1.0) * pow(max(0.0, sin(y * 3.0 + x * 0.8 - t * 0.5 + s * 9.0)), 40.0) * 0.45; return vec4(c, al * 0.94);
}
vec3 scene(vec2 p, float t) {
	p.x += 0.02 * sin(t * 0.13); float r = length(p * vec2(0.75, 1.15)); vec3 c = mix(vec3(0.16, 0.30, 0.55), vec3(0.02, 0.02, 0.07), smoothstep(0.0, 0.75, r)); c += vec3(0.10, 0.25, 0.42) * fbm4(p * 3.0 + vec2(t * 0.03, 0.0)) * exp(-r * 3.0) * 1.8;
	for (int l = 0; l < 5; l++) { float f = float(l), R = 0.27 + 0.105 * f; vec2 u = p * vec2(0.62, 1.0) * (1.0 + 0.012 * sin(t * 0.2 + f)); float a = atan(u.y, u.x), n = R + 0.10 * (fbm(vec2(cos(a), sin(a)) * 1.9 + f * 7.0) - 0.5) + 0.05 * (fbm4(vec2(cos(a), sin(a)) * 8.0 + f * 5.0) - 0.5), d = length(u); float k = smoothstep(n - 0.003, n + 0.003, d); vec3 wal = mix(vec3(0.10, 0.13, 0.26), vec3(0.016, 0.014, 0.035), f / 4.0) * (0.45 + 1.1 * fbm(p * 11.0 + f * 3.0)) + vec3(0.10, 0.22, 0.42) * exp(-(d - n) * 26.0) * (1.0 - f * 0.16); c = mix(c, wal, k);
		for (int i = 0; i < 9; i++) { float g = float(i) + f * 11.0, b = (h1(g) + float(i)) / 9.0 * TAU, nn = R + 0.04; vec2 o = vec2(cos(b) / 0.62, sin(b)) * nn; float s = 0.045 + 0.020 * f; float h = h1(g + 60.0); vec3 e = h < 0.4 ? vec3(0.30, 0.65, 1.0) : h < 0.75 ? vec3(0.62, 0.32, 1.0) : vec3(0.20, 0.95, 0.85); vec2 q = p - o; if (length(q) > s * 5.0) continue; c += e * exp(-length(q) / s * 1.4) * 0.16; vec2 dr = normalize(-o); float an = atan(dr.x, dr.y); for (int j = 0; j < 3; j++) { float J = float(j), aa = an + (J - 1.0) * 0.42 + 0.35 * (h1(g + J * 7.0) - 0.5); vec4 k2 = cr(q - vec2(0.3 * s * (J - 1.0), 0.0) + dr * s * 0.4, aa, s * (2.0 + 1.8 * h1(g + J * 3.0) - 0.6 * abs(J - 1.0)), s * 0.34, h1(g + J), t, e); c = mix(c, k2.rgb * (0.55 + 0.17 * f), k2.a); } } }
	for (int i = 0; i < 40; i++) { float f = float(i); vec2 q = vec2(h1(f) * 1.8 - 0.9 + 0.04 * sin(t * 0.3 + f), fract(h1(f + 9.0) + t * 0.012 * (0.5 + h1(f + 2.0))) - 0.5); c += vec3(0.55, 0.85, 1.0) * glow(length(p - q), 0.0016) * (0.5 + 0.5 * sin(t * 1.3 + f * 4.0)) * 0.9; } return aces(c * 1.25);
}
#endif

// ---------------------------------------------------------------- 26 Vulkanausbruch
#if SCENE == 26
vec3 scene(vec2 p, float t) {
	vec3 c = mix(vec3(0.22, 0.07, 0.06), vec3(0.018, 0.016, 0.035), smoothstep(-0.25, 0.42, p.y)) + stars(p, t) * 0.35 * smoothstep(0.0, 0.4, p.y); vec2 v = vec2(0.05, 0.10); vec2 q = p - v; float li = pow(max(0.0, sin(t * 0.9) * sin(t * 2.3 + 1.0) * sin(t * 5.1)), 6.0) * 3.0;
	if (q.y > -0.05) { float w = 0.045 + 0.42 * pow(max(0.0, q.y), 0.75); vec2 s = vec2(q.x - 0.18 * q.y * q.y, q.y); vec2 u = vec2(s.x / w * 1.4, s.y * 6.0 / (0.5 + q.y) - t * 0.35); vec2 k = vec2(fbm4(u + t * 0.05), fbm4(u + 4.0)); float n = fbm(u * 1.4 + k * 1.6); float de = smoothstep(1.15, 0.35, abs(s.x) / w + (0.5 - n) * 1.5) * smoothstep(-0.04, 0.02, q.y); float sh = clamp(0.5 + (n - fbm4(u * 1.4 + k * 1.6 + vec2(-0.25, 0.3))) * 3.2, 0.0, 1.0); vec3 a = mix(vec3(0.035, 0.028, 0.035), vec3(0.24, 0.17, 0.17), sh) + vec3(1.5, 0.40, 0.08) * exp(-q.y * 7.5) * (0.35 + n) + vec3(0.7, 0.6, 1.0) * li * exp(-dot(q - vec2(0.08, 0.26), q - vec2(0.08, 0.26)) * 26.0) * n; c = mix(c, a, de);
		if (li > 0.15) { float x = q.x - 0.05 - 0.10 * (fbm(vec2(q.y * 9.0, floor(t * 3.0))) - 0.5) * 2.0; c += vec3(0.75, 0.75, 1.0) * li * glow(x, 0.0018) * smoothstep(0.05, 0.10, q.y) * smoothstep(0.40, 0.30, q.y); } }
	for (int i = 0; i < 70; i++) { float f = float(i), T = t * (0.30 + 0.16 * h1(f)) + h1(f + 5.0) * 9.0, k = floor(T), a = fract(T) * 2.0; vec2 r = h22(vec2(f, k)); float an = (r.x - 0.5) * 1.1; vec2 ve = vec2(sin(an), cos(an)) * (0.32 + 0.38 * r.y); vec2 A = v + ve * a - vec2(0.0, 0.30 * a * a), B = v + ve * (a - 0.045) - vec2(0.0, 0.30 * (a - 0.045) * (a - 0.045)); vec2 ab = A - B; float d = length(p - B - ab * clamp(dot(p - B, ab) / dot(ab, ab), 0.0, 1.0)); c += mix(vec3(1.0, 0.72, 0.30), vec3(1.0, 0.18, 0.03), a * 0.6) * glow(d, 0.0019) * smoothstep(2.0, 1.2, a) * 1.6; }
	float pu = 0.75 + 0.25 * n2(vec2(t * 3.0, 1.0)); c += vec3(1.5, 0.50, 0.12) * (exp(-length(q * vec2(1.6, 0.75) - vec2(0.0, 0.03)) * 13.0) * 1.7 + exp(-length(q) * 3.6) * 0.30) * pu;
	float x = abs(q.x + 0.012 * (fbm4(vec2(p.y * 14.0, 1.0)) - 0.5)); float H = 0.105 - max(0.0, x - 0.055) * 0.92 + max(0.0, x - 0.055) * x * 0.42 + 0.035 * (fbm(vec2(p.x * 9.0, 3.0)) - 0.5) - 0.012 * smoothstep(0.05, 0.0, x); float e = H - p.y;
	if (e > 0.0) { float ro = fbm(vec2(p.x * 7.0 + e * sign(q.x) * 4.0, p.y * 9.0)); float sl = fbm4(vec2(p.x * 26.0, p.y * 8.0)); vec3 k = vec3(0.050, 0.036, 0.042) * (0.35 + 1.5 * ro * sl * 2.0) + vec3(0.55, 0.14, 0.04) * exp(-e * 13.0) * 0.5 * pu; float cx = q.x + 0.055 * sin(p.y * 9.0) + 0.05 * (fbm4(vec2(p.y * 7.0, 2.0)) - 0.5); for (int i = 0; i < 4; i++) { float f = float(i), sl2 = (f - 1.5) * 0.38 * (1.0 + 0.6 * h1(f)); float xx = cx - sl2 * e - 0.05 * (fbm4(vec2(e * 8.0, f * 9.0)) - 0.5) * smoothstep(0.0, 0.1, e); float w = (0.0055 + 0.016 * e) * (1.0 - 0.45 * smoothstep(0.1, 0.55, e)); float a = smoothstep(w, w * 0.25, abs(xx)); float fl = fbm4(vec2(xx * 60.0, e * 16.0 - t * 0.9 + f)); k = mix(k, mix(vec3(0.85, 0.12, 0.02), vec3(2.2, 1.1, 0.30), smoothstep(0.35, 0.68, fl)), a); k += vec3(1.0, 0.24, 0.04) * exp(-abs(xx) * 34.0) * 0.22; } c = k; }
	float g = -0.30 + 0.05 * fbm(vec2(p.x * 3.0, 7.0)) + 0.012 * fbm4(vec2(p.x * 30.0, 1.0)); c = mix(c, vec3(0.012, 0.009, 0.013), smoothstep(0.003, -0.003, p.y - g)); c = mix(c, vec3(0.008, 0.006, 0.010), pines(vec2(p.x, p.y - g + 0.16 * smoothstep(0.62, 0.15, abs(p.x))), 15.0, 5.0)); return aces(c * 1.15);
}
#endif

// ---------------------------------------------------------------- 27 Herbstwald, 28 Kirschblueten bei Nacht mit Laternen
#if SCENE == 27
vec3 scene(vec2 p, float t) {
	vec3 c = mix(vec3(1.0, 0.72, 0.36), vec3(0.52, 0.30, 0.16), smoothstep(-0.15, 0.6, length(p - vec2(0.08, 0.10)))); c += vec3(1.0, 0.75, 0.35) * exp(-length(p - vec2(0.08, 0.10)) * 4.5) * 0.9;
	float hz = -0.17;
	for (int l = 0; l < 5; l++) {
		float f = float(l), e = f / 4.0, n = 11.0 - f * 1.9; vec2 q = vec2(p.x + 0.02 * sin(t * 0.07) * (f + 1.0) + f * 5.3, p.y); vec3 bk = mix(vec3(0.62, 0.36, 0.18), vec3(0.055, 0.030, 0.022), pow(e, 0.7));
		float cn = fbm(q * (4.5 - 0.35 * f) + f * 9.0 + 0.012 * vec2(sin(t * 0.8 + p.y * 9.0), 0.0)), lf = 1.15 - 1.35 * fbm4(q * (70.0 - 10.0 * f) + 0.25 * sin(t * 1.3 + q.yx * 20.0)); float top = smoothstep(-0.10 + 0.045 * f, 0.22 + 0.03 * f, p.y + 0.16 * (cn - 0.5) + 0.10 * abs(p.x) * (1.0 + f * 0.5)); float a = smoothstep(0.50, 0.62, top * 0.75 + cn * 0.55 - lf * 0.32);
		for (int o = 0; o < 2; o++) { float x = q.x * n * 0.5 + float(o) * 0.5, i = floor(x), r = h1(i + f * 31.0 + float(o) * 77.0); float w = (0.030 + 0.035 * r) * (1.0 + 1.6 * smoothstep(hz + 0.08, hz - 0.08 - 0.05 * f, p.y)); float fx = fract(x) - 0.3 - 0.4 * r + 0.05 * sin(p.y * 5.0 + r * 9.0) ; float k = smoothstep(w, w * 0.86, abs(fx)) * step(hz - 0.03 - 0.06 * f, p.y) * step(0.25, r); vec3 tr = bk * (0.55 + 0.9 * fbm4(vec2(fx * 40.0 / n * 3.0 + i, p.y * 10.0))) * (0.75 + 0.7 * smoothstep(w, -w, fx * sign(p.x - 0.08))); c = mix(c, tr, k); }
		float hu = n2(q * 2.3 + f * 3.0) * 0.7 + 0.3 * n2(q * (50.0 - 7.0 * f)); vec3 lc = mix(vec3(0.85, 0.20, 0.04), vec3(1.0, 0.68, 0.10), hu) * mix(1.05, 0.62, e) * (0.65 + 0.7 * (1.0 - lf)); lc = mix(lc, vec3(1.0, 0.72, 0.38), 0.55 * (1.0 - e)); c = mix(c, lc, a * 0.96);
		float g = hz - 0.03 - 0.065 * f + 0.022 * n2(vec2(q.x * 3.0, f)); if (p.y < g) { vec2 lp = vec2(q.x * (50.0 - 7.0 * f), (p.y - g) * (150.0 - 20.0 * f)); float v1 = fbm4(lp), v2 = n2(lp * 0.8 + 9.0); vec3 gr = mix(vec3(0.55, 0.13, 0.03), vec3(1.0, 0.60, 0.13), smoothstep(0.25, 0.75, v2)) * (0.20 + 1.25 * v1) * mix(0.95, 0.50, e); gr += vec3(0.9, 0.5, 0.2) * exp(-abs(p.x - 0.08) * 3.5) * 0.25; c = gr; }
		if (l < 4) c = mix(c, vec3(1.0, 0.70, 0.36), 0.16 * (1.0 - e));
	}
	vec2 s = p - vec2(0.08, 0.55); float an = atan(s.x, -s.y); c += vec3(1.0, 0.70, 0.32) * pow(n2(vec2(an * 12.0, t * 0.10)) * n2(vec2(an * 25.0 + 3.0, t * 0.13)), 1.3) * 0.75 * smoothstep(1.2, 0.2, length(s));
	for (int i = 0; i < 34; i++) { float f = float(i), z = 0.4 + 1.2 * h1(f + 7.0), T = t * 0.055 * z + h1(f); vec2 q = vec2(fract(h1(f * 1.7) + 0.02 * t * z) * 2.2 - 1.1 + 0.06 * sin(t * 0.9 + f * 3.0), 0.62 - 1.24 * fract(T)); vec2 u = rot(t * (0.6 + h1(f)) * (f < 17.0 ? 1.0 : -1.0) + f) * (p - q) / (0.013 * z); u.y /= 0.25 + 0.75 * abs(cos(t * 1.4 + f * 2.0)); float r = length(u), a = atan(u.y, u.x), R = 0.62 + 0.30 * abs(cos(a * 2.5)) - 0.12 * abs(cos(a * 7.5)); if (r < 1.4) { vec3 k = mix(vec3(0.85, 0.16, 0.03), vec3(1.0, 0.72, 0.12), h1(f + 3.0)) * (0.75 + 0.35 * u.x) - 0.12 * smoothstep(0.08, 0.0, abs(u.y)); c = mix(c, k, smoothstep(R, R - 0.12, r)); } }
	return aces(c * 0.92);
}
#endif

// ---------------------------------------------------------------- 28 Himmelslaternen ueber dem See
#if SCENE == 28
vec4 lan(vec2 p, float s, float t, float id) { p = rot(0.10 * sin(t * 0.5 + id)) * p / s; float y = p.y, w = 0.50 + 0.17 * smoothstep(-0.75, 0.5, y); w *= y > 0.45 ? sqrt(max(0.0, 1.0 - pow((y - 0.45) / 0.36, 2.0))) : 1.0; float a = smoothstep(0.03, -0.03, abs(p.x) - w) * step(-0.75, y) * step(y, 0.81); float x = p.x / max(w, 0.01); vec3 c = mix(vec3(1.0, 0.33, 0.06), vec3(1.0, 0.80, 0.36), exp(-pow(length(p - vec2(0.0, -0.55)) * 1.15, 2.0)) * 1.3); c *= (0.72 + 0.28 * sqrt(max(0.0, 1.0 - x * x))) * (0.93 + 0.07 * sin(t * 7.0 + id * 9.0)); c *= 1.0 - 0.22 * smoothstep(0.05, 0.0, abs(abs(x) - 0.52)); c = mix(c, vec3(0.35, 0.10, 0.03), smoothstep(-0.68, -0.72, y)); return vec4(c * 1.25, a); }
vec3 view(vec2 p, float t) {
	vec3 c = mix(vec3(0.20, 0.11, 0.22), vec3(0.015, 0.018, 0.065), smoothstep(-0.1, 0.45, p.y)) + stars(p, t) * 0.55 * smoothstep(0.0, 0.3, p.y); float m = ridge(p.x * 0.7 + 5.0, 6.0) * 0.27 - 0.17; c = mix(c, vec3(0.045, 0.035, 0.085) + vec3(0.10, 0.05, 0.07) * exp(-(m - p.y) * 30.0), smoothstep(0.002, -0.002, p.y - m)); m = ridge(p.x * 1.1 + 9.0, 3.0) * 0.17 - 0.115; c = mix(c, vec3(0.018, 0.015, 0.042), smoothstep(0.002, -0.002, p.y - m));
	for (int i = 0; i < 46; i++) { float f = float(i), z = pow(f / 46.0, 2.0), s = 0.007 + 0.060 * z, sp = 0.006 + 0.020 * z; float y = fract(h1(f + 2.0) + t * sp) * (0.80 + 0.35 * z) - 0.08 * (1.0 - z) - 0.10 * z; vec2 q = p - vec2(fract(h1(f * 1.3) + t * 0.0025) * 2.1 - 1.05 + 0.02 * sin(t * 0.2 + f), y); float d = length(q); c += vec3(1.0, 0.45, 0.13) * exp(-d / s * 0.85) * 0.34 * smoothstep(0.0, 0.05, y + 0.02); if (d < s * 1.3) { vec4 k = lan(q, s, t, h1(f)); c = mix(c, k.rgb, k.a * smoothstep(-0.01, 0.03, y)); } }
	return c;
}
vec3 scene(vec2 p, float t) {
	p.y += 0.22; if (p.y > 0.0) return aces(view(p, t) * 1.15); float z = -p.y; float r = (fbm4(vec2(p.x * 0.6 / (z + 0.05), 1.6 / (z + 0.04) + t * 0.4)) - 0.5) * 0.07 * smoothstep(0.0, 0.2, z) + (n2(vec2(p.x * 40.0 , 6.0 / (z + 0.03) + t)) - 0.5) * 0.012; return aces(view(vec2(p.x + r, z * 1.25 + r * 0.6 + 0.001), t) * vec3(0.62, 0.60, 0.70) + vec3(0.003, 0.004, 0.012));
}
#endif

// ---------------------------------------------------------------- 29 Wasserfall
#if SCENE == 29
vec3 scene(vec2 p, float t) {
	float cx = 0.10 * sin(p.y * 2.0) * 0.3, W = 0.17 + 0.03 * n2(vec2(p.y * 6.0, 2.0)) + 0.05 * smoothstep(0.3, -0.3, p.y); float x = p.x - cx, po = -0.27; vec3 c;
	float ro = fbm(p * vec2(5.0, 7.0)), r2 = fbm(p * vec2(17.0, 9.0) + ro * 2.0); vec3 v = vor(p * vec2(6.0, 9.0) + ro); c = vec3(0.115, 0.115, 0.110) * (0.35 + 1.4 * r2) * (0.55 + 0.55 * smoothstep(0.0, 0.14, v.y)) * (0.65 + 0.6 * v.z); float ms = smoothstep(0.48, 0.66, fbm(p * 6.0 + 7.0) + 0.10 * smoothstep(0.5, 0.2, abs(x))); c = mix(c, mix(vec3(0.03, 0.10, 0.02), vec3(0.20, 0.36, 0.06), fbm4(p * 42.0)), ms * 0.9); c *= 0.65 + 0.55 * smoothstep(-0.3, 0.5, p.y);
	float sk = 0.40 + 0.05 * (fbm(vec2(p.x * 5.0, 1.0)) - 0.5) + 0.12 * smoothstep(0.1, 0.5, abs(x)); vec3 sky = mix(vec3(0.95, 0.97, 0.85), vec3(0.45, 0.70, 0.85), smoothstep(0.36, 0.5, p.y)); c = mix(c, sky, smoothstep(-0.003, 0.003, p.y - sk) * smoothstep(0.24, 0.20, abs(x)));
	float fl = 0.0; vec2 q = vec2(x * 26.0, p.y * 1.5 + t * 0.85); fl = fbm(q + 0.6 * n2(q * 0.4)); float f2 = fbm(vec2(x * 60.0, p.y * 3.2 + t * 1.55)), f3a = fbm4(vec2(x * 9.0, p.y * 5.0 + t * 0.6)); float ed = smoothstep(W, W - 0.045, abs(x) + 0.05 * (fbm4(vec2(x * 8.0, p.y * 3.5 + t * 0.5)) - 0.5)); float dn = ed * smoothstep(0.24, 0.52, fl * 0.55 + f2 * 0.5 + f3a * 0.18) * smoothstep(sk, sk - 0.015, p.y); vec3 wa = mix(vec3(0.36, 0.52, 0.60), vec3(1.0, 1.02, 1.03), smoothstep(0.35, 0.72, fl * 0.5 + f2 * 0.6)); c = mix(c, wa, dn * 0.95);
	if (p.y < po + 0.02) { float z = po + 0.02 - p.y; vec2 u = vec2(p.x / (0.35 + z * 2.0), 0.35 / (z + 0.07)); float n = fbm(u * vec2(9.0, 5.0) + vec2(0.0, t * 0.55)), n1 = fbm4(u * vec2(20.0, 9.0) + vec2(t * 0.2, t * 0.9)); vec3 w = mix(vec3(0.015, 0.10, 0.10), vec3(0.10, 0.38, 0.36), n) + vec3(0.55, 0.75, 0.72) * smoothstep(0.55, 0.8, n1) * 0.5 + vec3(0.8, 0.95, 0.95) * smoothstep(0.62, 0.42, abs(u.x) * 1.1) * smoothstep(0.42, 0.62, n1) * smoothstep(0.22, 0.0, z); c = mix(c, w, smoothstep(0.0, 0.015, z)); for (int i = 0; i < 9; i++) { float f = float(i); vec2 o = vec2((h1(f) - 0.5) * 1.9, po - 0.04 - 0.17 * h1(f + 5.0)); o.x += sign(o.x) * 0.16; float R = 0.045 + 0.055 * h1(f + 2.0); vec2 g = (p - o) / R; g.y *= 1.55; float d = length(g) + 0.35 * (fbm4(g * 1.5 + f * 5.0) - 0.5); float k = smoothstep(1.0, 0.95, d); vec3 st = mix(vec3(0.05, 0.055, 0.055), vec3(0.30, 0.32, 0.30), clamp(0.45 + 0.5 * g.y, 0.0, 1.0)) * (0.6 + 0.8 * fbm4(g * 5.0 + f)); st = mix(st, vec3(0.12, 0.25, 0.04), smoothstep(0.2, 0.8, g.y + fbm4(g * 4.0) - 0.4)); c = mix(c, st, k); } }
	float mi = fbm(vec2(p.x * 4.0 - t * 0.05, p.y * 5.0 - t * 0.25)); c = mix(c, vec3(0.86, 0.94, 0.95), clamp(exp(-pow((p.y - po - 0.02) * 7.5, 2.0)) * exp(-x * x * 9.0) * (0.35 + 1.1 * mi), 0.0, 0.92)); float an = atan(p.x - 0.35, 0.75 - p.y); c += vec3(1.0, 0.95, 0.65) * pow(n2(vec2(an * 13.0, t * 0.08)) * n2(vec2(an * 23.0 + 4.0, t * 0.1)), 1.4) * 0.55 * smoothstep(-0.5, 0.5, p.y);
	for (int s = 0; s < 2; s++) { float sg = s == 0 ? -1.0 : 1.0; for (int i = 0; i < 9; i++) { float f = float(i) + float(s) * 20.0; float a = -0.5 + 2.2 * h1(f), L = 0.24 + 0.16 * h1(f + 3.0); vec2 o = vec2(sg * (0.93 + 0.05 * h1(f + 5.0)), -0.55 + 1.0 * h1(f + 8.0)); a += 0.05 * sin(t * 0.8 + f); vec2 g = p - o; g.x *= -sg; g = rot(-a + 0.6) * g; g.y += g.x * g.x * 1.5; float u = g.x / L; if (u < 0.0 || u > 1.0) continue; float w = 0.055 * (1.0 - u) * smoothstep(0.0, 0.15, u) + 0.004; float lf = abs(fract(g.x * 70.0 + abs(g.y) * 25.0) - 0.5) * 2.0; float k = smoothstep(w, w * 0.9, abs(g.y)) * smoothstep(0.10, 0.35, lf + 0.4 * smoothstep(0.006, 0.0, abs(g.y))); c = mix(c, mix(vec3(0.010, 0.040, 0.012), vec3(0.06, 0.17, 0.03), h1(f + 4.0) * (1.0 - u)), k); } }
	return aces(c * 1.15);
}
#endif

// ---------------------------------------------------------------- 30 Heissluftballons
#if SCENE == 30
vec4 bal(vec2 p, float s, float id, float t) {
	p /= s; float y = p.y; vec4 o = vec4(0.0); float w = y > 0.0 ? sqrt(max(0.0, 1.0 - y * y)) : mix(1.0, 0.16, pow(clamp(-y / 1.25, 0.0, 1.0), 1.5)); if (y > -1.25 && y < 1.0) { float x = p.x / max(w, 0.01), a = smoothstep(1.0, 0.985, abs(x)); if (a > 0.0) { float th = asin(clamp(x, -1.0, 1.0)) + t * 0.04 + id * 3.0; float g = fract(th * 12.0 / PI * 0.5), k = floor(th * 12.0 / PI * 0.5); float u = h1(id * 9.0); vec3 A = 0.55 + 0.45 * cos(TAU * (u + vec3(0.0, 0.33, 0.67))), B = u < 0.5 ? vec3(1.0, 0.92, 0.75) : vec3(1.0, 0.75, 0.15); vec3 c = mix(A, B, mod(k, 2.0)); if (id > 0.5) c = mix(c, mod(floor(y * 5.0 + g), 2.0) < 0.5 ? A : B * 0.95, 0.85); c = mix(c, A * 0.45, smoothstep(0.03, 0.0, abs(y + 0.42)) + smoothstep(0.03, 0.0, abs(y - 0.55))); c *= 0.82 + 0.18 * sin(g * PI); float l = clamp(0.62 - 0.55 * x + 0.22 * y, 0.0, 1.0); c *= 0.25 + 1.05 * l; c += vec3(1.0, 0.6, 0.3) * 0.22 * pow(max(0.0, -x), 3.0); o = vec4(c, a); } }
	vec2 b = p - vec2(0.0, -1.72); if (abs(b.x) < 0.17 && abs(b.y) < 0.13) o = vec4(vec3(0.42, 0.24, 0.11) * (0.7 + 0.3 * sin(b.x * 90.0) * sin(b.y * 90.0)) * (0.9 - 1.6 * b.x), 1.0); if (y < -1.2 && y > -1.6 && abs(abs(p.x) - mix(0.15, 0.17, (-y - 1.2) * 2.5)) < 0.008) o = vec4(0.15, 0.10, 0.08, 1.0); float fl = pow(max(0.0, sin(t * 0.7 + id * 20.0)), 8.0); o.rgb += vec3(1.0, 0.55, 0.15) * fl * exp(-length((p - vec2(0.0, -1.32)) * vec2(3.5, 2.0)) * 3.0) * 1.5; o.a = max(o.a, fl * exp(-length((p - vec2(0.0, -1.36)) * vec2(9.0, 4.0)) * 2.0)); return o;
}
vec3 scene(vec2 p, float t) {
	vec2 L = vec2(-0.58, 0.02); float s = length(p - L); vec3 c = mix(vec3(1.0, 0.63, 0.38), vec3(0.30, 0.46, 0.78), smoothstep(-0.15, 0.5, p.y)); c += vec3(1.0, 0.55, 0.22) * exp(-s * 2.6) * 0.65 + vec3(3.0, 2.2, 1.3) * smoothstep(0.047, 0.042, s); float n = fbm(vec2(p.x * 2.2 + t * 0.008, p.y * 7.0)); c = mix(c, vec3(1.0, 0.78, 0.66), smoothstep(0.48, 0.75, n) * 0.55 * smoothstep(-0.05, 0.15, p.y));
	for (int l = 0; l < 5; l++) { float f = float(l), e = f / 4.0; if (l > 0) for (int i = 0; i < 4; i++) { float k = float(i) + f * 7.0, sz = (0.014 + 0.019 * f) * (0.8 + 0.5 * h1(k)); vec2 q = vec2(fract(h1(k + 3.0) + t * 0.0014 * (f + 1.0)) * 2.3 - 1.15, -0.02 + 0.10 * (f - 1.0) * h1(k + 9.0) + 0.15 * h1(k + 5.0) + 0.012 * sin(t * 0.25 + k * 2.0)); if (l == 4) { if (i > 1) continue; q = vec2(i == 0 ? 0.42 : -0.24, (i == 0 ? 0.16 : 0.02) + 0.014 * sin(t * 0.22 + k)) + vec2(0.03 * sin(t * 0.05 + k), 0.0); sz = i == 0 ? 0.135 : 0.075; } vec2 g = p - q; if (length(g) < sz * 2.2) { vec4 b = bal(g, sz, h1(k + 1.0), t); b.rgb = mix(b.rgb, vec3(1.0, 0.72, 0.55), 0.50 * (1.0 - e)); c = mix(c, b.rgb, b.a); } }
		if (l == 4) break; float g = -0.13 - 0.095 * f + 0.17 * (ridge(p.x * (0.8 + 0.25 * f) + f * 4.0 + 1.0, f + 2.0) - 0.62) + 0.010 * fbm4(vec2(p.x * 24.0, f)); if (l > 1) for (int i = 0; i < 9; i++) { float k = float(i) + f * 13.0, x = h1(k) * 2.2 - 1.1, w = 0.016 + 0.016 * h1(k + 1.0), h = (0.06 + 0.075 * h1(k + 2.0)) * (0.6 + 0.2 * f); float d = abs(p.x - x) / w; g = max(g, -0.17 - 0.095 * f + h * (1.0 - smoothstep(0.25, 1.6, d)) + 0.01); } float dp = g - p.y; if (dp > 0.0) { vec3 k = mix(vec3(0.78, 0.50, 0.44), vec3(0.40, 0.19, 0.12), e * 1.25) * (0.60 + 0.75 * fbm(vec2(p.x * 8.0, p.y * 30.0) + f * 3.0)); k += vec3(1.0, 0.50, 0.24) * exp(-dp * 34.0) * 0.18 * smoothstep(1.0, -0.8, p.x); k = mix(k, vec3(1.0, 0.72, 0.58), smoothstep(-0.10 - 0.095 * f, -0.25 - 0.095 * f, p.y) * (0.75 - 0.35 * e)); c = k; } }
	return aces(c * 0.95);
}
#endif

// ---------------------------------------------------------------- 31 Farbiger Weltraumnebel
#if SCENE == 31
vec3 scene(vec2 p, float t) {
	vec3 d = normalize(vec3(p, 1.1)); d.xz = rot(0.10 * sin(t * 0.04)) * d.xz; vec3 o = vec3(t * 0.035, 0.4, t * 0.02); vec4 a = vec4(0.0); float z = 0.4 + 0.12 * h2(gl_FragCoord.xy);
	for (int i = 0; i < 24; i++) { vec3 q = o + d * z; float n = f3(q * 1.1 + 0.9 * f3(q * 0.7 + 4.0)), m = 1.0 - abs(2.0 * f3(q * 1.9 + 7.0) - 1.0); float e = clamp((n - 0.50) * 3.6, 0.0, 1.0); if (e > 0.01) { vec3 c = mix(vec3(0.95, 0.22, 0.42), vec3(0.12, 0.50, 0.95), smoothstep(0.35, 0.65, f3(q * 0.55 + 11.0))); c = mix(c, vec3(1.0, 0.72, 0.42), smoothstep(0.75, 0.98, m) * 0.85); c *= 0.35 + 1.6 * m * m * (1.1 - e); float f = e * 0.16; a += vec4(c * f * 1.25, f) * (1.0 - a.a); } z += 0.16; }
	vec3 c = vec3(0.004, 0.005, 0.014) + stars(p + t * 0.001, t) * (1.0 - 0.7 * a.a); vec3 g = a.rgb; g = max(vec3(0.0), mix(vec3(dot(g, vec3(0.3, 0.6, 0.1))), g, 1.75)); g *= g * 1.7; c = c * (1.0 - a.a) + g; for (int i = 0; i < 7; i++) { float f = float(i); vec2 q = p - vec2(h1(f) * 1.7 - 0.85, h1(f + 9.0) - 0.5); float l = length(q); c += mix(vec3(0.7, 0.85, 1.2), vec3(1.2, 0.85, 0.7), h1(f + 3.0)) * (glow(l, 0.0028) + (exp(-abs(q.x) * 900.0) * exp(-abs(q.y) * 45.0) + exp(-abs(q.y) * 900.0) * exp(-abs(q.x) * 45.0)) * 0.8) * (0.8 + 0.2 * sin(t * 1.5 + f * 3.0)); } return aces(c * 1.5);
}
#endif

// ---------------------------------------------------------------- 32 Neon-Tunnel
#if SCENE == 32
vec3 scene(vec2 p, float t) {
	p += 0.10 * vec2(sin(t * 0.5), cos(t * 0.37)); p = rot(0.25 * sin(t * 0.15)) * p; float s = 6.0, a = atan(p.y, p.x); vec3 c = vec3(0.0); float sg = TAU / s, b = mod(a + sg * 0.5, sg) - sg * 0.5, r = length(p) * cos(b), z = 0.30 / max(r, 0.004), v = z * 1.4 + t * 1.6; float u = tan(b) * 1.7; float id = floor((a + sg * 0.5) / sg), k = floor(v), f = fract(v), fg = exp(-z * 0.13);
	vec3 A = 0.5 + 0.5 * cos(TAU * (vec3(0.0, 0.35, 0.65) + 0.055 * k + 0.02 * t)); c += vec3(0.020, 0.022, 0.045) * (0.6 + 0.6 * n2(vec2(u * 9.0, v * 3.0))); float ri = abs(f - 0.5); c += A * (glow(ri * 1.0, 0.030) * 1.5 + exp(-ri * 7.0) * 0.32); float ed = abs(abs(u) - 0.98); c += vec3(0.15, 0.55, 1.0) * (glow(ed, 0.018) * 0.9 + exp(-ed * 10.0) * 0.14);
	vec2 g = abs(fract(vec2(u * 2.5, v * 4.0)) - 0.5); c += A * smoothstep(0.44, 0.49, max(g.x, g.y)) * 0.14; float pn = step(0.62, h2(vec2(k, id))) * step(abs(u), 0.62) * step(ri, 0.40) * step(0.12, ri); c += A.zxy * pn * (0.5 + 0.5 * sin(v * 50.0 + t * 7.0)) * 0.55; float da = fract(v * 0.23 - t * 1.1 + h1(id) * 3.0); c += vec3(1.0, 0.85, 0.7) * exp(-pow((abs(u) - 0.35) * 34.0, 2.0)) * smoothstep(0.90, 1.0, da) * 1.6;
	c = mix(vec3(0.75, 0.55, 1.2) * 0.75, c, fg) + vec3(0.7, 0.55, 1.1) * exp(-r * 13.0) * 0.8; return aces(c * 1.2);
}
#endif

// ---------------------------------------------------------------- 33 Seifenblasen im Park
#if SCENE == 33
vec3 bgr(vec2 p, float t) { vec3 c = mix(vec3(0.16, 0.36, 0.12), vec3(0.62, 0.80, 0.90), smoothstep(-0.25, 0.42, p.y + 0.16 * (n2(p * 3.0) - 0.5))); c = mix(c, vec3(0.46, 0.66, 0.20), smoothstep(-0.12, -0.42, p.y)); for (int i = 0; i < 26; i++) { float f = float(i); vec2 q = vec2(h1(f) * 2.0 - 1.0 + 0.01 * sin(t * 0.3 + f), h1(f + 5.0) * 0.75 - 0.25); float r = 0.05 + 0.07 * h1(f + 2.0), d = length(p - q); c += mix(vec3(0.9, 1.0, 0.5), vec3(1.0, 0.95, 0.8), h1(f + 7.0)) * smoothstep(r, r * 0.86, d) * (0.10 + 0.07 * smoothstep(r * 0.6, r, d)); } return c + vec3(1.0, 0.9, 0.6) * exp(-length(p - vec2(-0.6, 0.45)) * 2.6) * 0.6; }
vec3 scene(vec2 p, float t) {
	vec3 c = bgr(p, t);
	for (int i = 0; i < 24; i++) { float f = float(i), z = f / 24.0, r = (0.020 + 0.105 * z * z) * (0.7 + 0.6 * h1(f + 4.0)); vec2 q = vec2(fract(h1(f * 1.9) + t * 0.006 * (0.5 + z)) * 2.3 - 1.15 + 0.03 * sin(t * 0.5 + f * 2.0), fract(h1(f + 8.0) + t * 0.017 * (0.5 + z)) * 1.5 - 0.75); vec2 g = p - q; float an = atan(g.y, g.x); r *= 1.0 + 0.018 * sin(an * 2.0 + t * 2.2 + f) + 0.010 * sin(an * 3.0 - t * 2.9); float d = length(g) / r; if (d > 1.02) continue; float nz = sqrt(max(0.0, 1.0 - d * d)), fr = pow(1.0 - nz, 1.8); vec2 n = g / r; float th = 1.5 + 1.8 * fbm4(n * 1.6 + vec2(t * 0.12, f)) + 0.8 * n.y + 1.3 * fr; vec3 ir = 0.5 + 0.5 * cos(TAU * (th + vec3(0.0, 0.33, 0.67))); float e = smoothstep(1.0, 0.985, d); vec3 k = c * (1.0 - 0.18 * fr) + ir * (0.05 + 0.60 * fr); k += bgr(vec2(n.x, n.y) * -0.8, t) * fr * 0.38; vec2 h = n - vec2(-0.46, 0.50); h = rot(-0.75) * h; k += vec3(1.0) * smoothstep(0.24, 0.05, length(h * vec2(1.0, 2.4))) * 0.85 + vec3(0.9, 0.95, 1.0) * smoothstep(0.13, 0.0, length((rot(-0.75) * (n - vec2(0.48, -0.55))) * vec2(1.0, 2.6))) * 0.45; k += vec3(0.9, 0.95, 1.0) * smoothstep(0.045, 0.0, abs(d - 0.965)) * 0.28; c = mix(c, k, e); }
	return aces(c * 0.95);
}
#endif

// ---------------------------------------------------------------- 34 Goldene Lichter
#if SCENE == 34
vec3 scene(vec2 p, float t) {
	vec3 c = mix(vec3(0.11, 0.045, 0.015), vec3(0.015, 0.008, 0.012), smoothstep(0.0, 0.9, length(p - vec2(0.1, -0.1)))); for (int l = 0; l < 2; l++) { float f = float(l); float y = p.y + 0.06 + 0.10 * f - 0.13 * sin(p.x * 2.2 + t * 0.20 + f * 1.4) - 0.06 * sin(p.x * 4.7 - t * 0.27 + f); float w = 0.10 + 0.06 * sin(p.x * 1.7 + t * 0.15 + f); float s = y / w; if (abs(s) < 3.0) { float fo = 0.5 + 0.5 * sin(s * 3.2 + p.x * 3.0 + fbm4(vec2(p.x * 2.0 + t * 0.05, s)) * 5.0); c += vec3(1.0, 0.52, 0.15) * exp(-s * s) * (0.07 + 0.50 * pow(fo, 5.0)); vec2 g = vec2(p.x + t * 0.012, y) * 150.0, i = floor(g); float q = h2(i + f * 9.0); c += vec3(1.0, 0.78, 0.40) * step(0.86, q) * exp(-s * s * 1.3) * smoothstep(0.42, 0.08, length(fract(g) - 0.5)) * pow(0.5 + 0.5 * sin(t * (1.0 + 4.0 * q) + q * 900.0), 4.0) * 2.3; } }
	for (int i = 0; i < 44; i++) { float f = float(i), z = h1(f + 3.0), r = 0.006 + 0.075 * z * z; vec2 q = vec2(fract(h1(f) + t * 0.004 * (0.4 + z)) * 2.3 - 1.15, fract(h1(f + 6.0) + t * 0.008 * (0.4 + z)) * 1.4 - 0.7); q += 0.02 * vec2(sin(t * 0.4 + f), cos(t * 0.3 + f * 2.0)); float d = length(p - q); float a = (0.5 + 0.5 * sin(t * (0.4 + h1(f + 8.0)) + f * 5.0)); vec3 e = mix(vec3(1.0, 0.45, 0.12), vec3(1.0, 0.82, 0.45), h1(f + 2.0)); c += e * a * smoothstep(r, r * 0.88, d) * (0.10 + 0.14 * smoothstep(r * 0.55, r * 0.97, d)) * (1.0 + 0.020 / r) * 0.75; } return aces(c * 1.35);
}
#endif

// ---------------------------------------------------------------- 35 Plasmakugel
#if SCENE == 35
vec3 scene(vec2 p, float t) {
	p.y -= 0.03; float R = 0.37, r = length(p); vec3 c = mix(vec3(0.045, 0.020, 0.085), vec3(0.006, 0.005, 0.015), smoothstep(0.2, 0.95, r)) + vec3(0.20, 0.06, 0.32) * exp(-max(0.0, r - R) * 7.0) * 0.45; if (p.y < -0.39) { float z = -0.39 - p.y; c = vec3(0.020, 0.012, 0.030) * (0.5 + fbm4(vec2(p.x * 4.0 / (0.3 + z), 6.0 / (z + 0.2)))) + vec3(0.42, 0.12, 0.62) * exp(-pow(p.x / (0.30 + z), 2.0)) * exp(-z * 9.0) * 0.55; }
	if (r < R) { c = vec3(0.030, 0.008, 0.055) + vec3(0.30, 0.07, 0.45) * exp(-r * 6.0) * 0.8 + vec3(0.20, 0.10, 0.40) * pow(r / R, 7.0) * 0.55; for (int i = 0; i < 11; i++) { float f = float(i), a = f * TAU / 11.0 + 0.9 * sin(t * 0.21 + f * 2.0) + 0.4 * sin(t * 0.53 + f * 5.0), L = R * (0.72 + 0.27 * h1(f + 1.0)); vec2 q = rot(a) * p; if (q.x < 0.0 || q.x > L) continue; float x = q.x / L, j = (fbm4(vec2(q.x * 9.0 - t * 1.1, f * 9.0 + t * 0.5)) - 0.5) * 0.20 * x + (n2(vec2(q.x * 46.0 - t * 5.0, f * 5.0 + t * 1.3)) - 0.5) * 0.022 * x; float d = abs(q.y - j), w = 0.0019 + 0.0010 * (1.0 - x); float fl = 0.65 + 0.35 * n2(vec2(t * 9.0, f)); c += (mix(vec3(0.95, 0.70, 1.1), vec3(1.1, 0.45, 0.75), x) * glow(d, w) + vec3(0.55, 0.14, 0.95) * exp(-d * 48.0) * 0.38) * fl * smoothstep(0.0, 0.08, x) * (1.0 - 0.35 * x); vec2 e = p - rot(-a) * vec2(L, j); if (L > R * 0.93) c += vec3(1.0, 0.45, 0.75) * exp(-length(e) * 30.0) * 0.8 * fl; } float k = smoothstep(0.057, 0.052, r); vec2 n = p / 0.055; c = mix(c, vec3(0.75, 0.55, 0.95) * (0.40 + 0.75 * max(0.0, dot(vec3(n, sqrt(max(0.0, 1.0 - dot(n, n)))), vec3(-0.4, 0.6, 0.7)))) + 0.15, k); c += vec3(0.95, 0.55, 1.1) * exp(-abs(r - 0.055) * 40.0) * 0.4;
		vec2 h = rot(-0.7) * (p - vec2(-0.20, 0.215)); c += vec3(0.9, 0.9, 1.0) * smoothstep(0.075, 0.01, length(h * vec2(1.0, 2.6))) * 0.30; }
	c += vec3(0.6, 0.45, 0.9) * exp(-abs(r - R) * 300.0) * 0.55; float b = abs(p.x) - (0.13 + 0.09 * smoothstep(-0.34, -0.45, p.y)); if (p.y < -0.335 && p.y > -0.45 && b < 0.0 && r > R - 0.012) { float x = p.x / 0.2; c = vec3(0.045, 0.040, 0.055) * (0.6 + 1.6 * exp(-pow((x + 0.45) * 5.0, 2.0))) + vec3(0.35, 0.10, 0.5) * exp((p.y + 0.335) * -0.0 - abs(p.y + 0.335) * 60.0) * 0.8; } return aces(c * 1.4);
}
#endif

// ---------------------------------------------------------------- 36 Leuchtturm im Sturm
#if SCENE == 36
vec3 scene(vec2 p, float t) {
	vec2 L = vec2(0.36, 0.225); float th = t * 0.55, bl = pow(max(0.0, sin(t * 0.37 + 2.0 * sin(t * 0.11))), 60.0) * (0.6 + 0.4 * sin(t * 40.0)); float n = fbm(p * vec2(2.0, 3.6) + vec2(-t * 0.05, 0.0) + 0.7 * fbm4(p * 2.5 - t * 0.03)); vec3 c = mix(vec3(0.030, 0.045, 0.075), vec3(0.16, 0.20, 0.27), smoothstep(0.3, 0.75, n)) * (0.75 + 0.8 * smoothstep(0.4, -0.2, p.y)) + vec3(0.45, 0.50, 0.65) * bl * smoothstep(0.3, 0.7, n);
	vec2 q = p - L; for (int i = 0; i < 2; i++) { float a = th + float(i) * PI, cx = cos(a), sz = sin(a); vec2 dr = vec2(sign(cx), 0.02); float x = q.x * dr.x; if (x > 0.0) { float w = 0.010 + x * mix(0.35, 0.10, abs(cx)); float len = 0.25 + 1.5 * abs(cx); c += vec3(1.0, 0.88, 0.60) * exp(-pow((q.y - 0.02 * x) / w, 2.0)) * exp(-x / len * 1.6) * (0.55 + 0.7 * fbm4(p * 5.0 + t * 0.12)) * 0.75 * smoothstep(0.02, 0.5, abs(cx)); } c += vec3(1.0, 0.90, 0.65) * pow(max(0.0, -sz), 26.0) * exp(-length(q) * 4.2) * 1.5; } c += vec3(1.0, 0.85, 0.5) * exp(-length(q) * 22.0) * 0.8;
	float base = -0.12; float y = (p.y - base) / 0.32, w = mix(0.052, 0.033, clamp(y, 0.0, 1.0)); float x = (p.x - L.x) / w; if (y > 0.0 && y < 1.0 && abs(x) < 1.0) { vec3 k = mod(floor(y * 5.0), 2.0) < 0.5 ? vec3(0.62, 0.62, 0.62) : vec3(0.55, 0.06, 0.05); k *= 0.12 + 0.55 * sqrt(1.0 - x * x) * (0.7 - 0.5 * x) + bl; if (abs(x) < 0.16 && abs(fract(y * 2.5) - 0.5) < 0.10) k = vec3(1.0, 0.72, 0.30); c = k; } vec2 g = p - vec2(L.x, base + 0.32); if (abs(g.x) < 0.045 && abs(g.y) < 0.006) c = vec3(0.03); if (abs(g.x) < 0.024 && g.y > 0.0 && g.y < 0.052) { c = vec3(1.0, 0.86, 0.52) * (0.55 + 0.9 * pow(abs(sin(th)), 4.0)); if (abs(fract(g.x * 80.0) - 0.5) > 0.42) c *= 0.2; } if (g.y > 0.05 && g.y < 0.082 && abs(g.x) < 0.030 * (0.082 - g.y) / 0.032) c = vec3(0.10, 0.02, 0.02);
	float rk = -0.12 + 0.03 * fbm(vec2(p.x * 9.0, 4.0)) - 0.9 * pow(max(0.0, abs(p.x - 0.42) - 0.12), 1.35) - 0.02; if (p.y < rk) { float d = rk - p.y; float r = fbm(p * vec2(13.0, 17.0)), v = vor(p * 13.0 + r).y; c = vec3(0.060, 0.065, 0.075) * (0.35 + 1.5 * r) * (0.5 + smoothstep(0.0, 0.2, v)) + vec3(0.12, 0.13, 0.15) * exp(-d * 60.0) + bl * 0.10; }
	for (int l = 0; l < 6; l++) { float f = float(l), H = 0.018 + 0.010 * f, fr = 9.0 - f * 1.2, ph = p.x * fr + f * 9.0 - t * (0.55 + 0.10 * f); float cr = n2(vec2(ph * 0.6, t * 0.16 + f)) * 1.1 + 0.6 * pow(1.0 - abs(sin(ph * 0.8 + 1.2 * n2(vec2(ph * 0.5, f)))), 1.6); float s = -0.235 - 0.045 * f + H * cr * 1.7 + 0.004 * n2(vec2(ph * 7.0, t)); float d = s - p.y; if (d > 0.0) { float sl = fbm4(vec2(ph * 2.4, d * 26.0 - t * 0.3)); vec3 k = mix(vec3(0.020, 0.045, 0.060), vec3(0.10, 0.18, 0.21), exp(-d * 22.0) * 0.8 + 0.3 * sl); k += vec3(0.62, 0.70, 0.74) * smoothstep(0.50, 0.78, sl + 0.30 * exp(-d * 70.0) * cr) * (0.35 + 0.1 * f); k += vec3(0.8, 0.65, 0.4) * 0.12 * exp(-d * 45.0) * pow(max(0.0, -sin(th)), 6.0) + bl * 0.10; c = k; } if (l == 2) { float sp = pow(max(0.0, sin(t * 0.9 + 0.8 * sin(t * 0.37))), 3.0); vec2 u = (p - vec2(0.24, -0.27)) / vec2(0.16, 0.05 + 0.20 * sp); float e = smoothstep(1.0, 0.1, length(u) + 0.9 * (fbm(p * 21.0 + vec2(0.0, -t * 0.7)) - 0.4)); c = mix(c, vec3(0.72, 0.79, 0.83), e * sp * 0.9); } }
	for (int l = 0; l < 3; l++) { float f = float(l); vec2 u = rot(-0.22) * p * vec2(48.0 - 12.0 * f, 3.6 - 0.7 * f) + vec2(f * 7.0, t * (6.5 + f)); vec2 i = floor(u); float r = h2(i + f * 13.0); vec2 v = fract(u) - vec2(0.5, 0.5); c += vec3(0.55, 0.62, 0.72) * step(0.72, r) * smoothstep(0.10, 0.0, abs(v.x + (r - 0.86) * 2.0)) * smoothstep(0.5, 0.1, abs(v.y)) * 0.16; } return aces(c * 1.6);
}
#endif

// ---------------------------------------------------------------- 37 DNA
#if SCENE == 37
vec3 scene(vec2 p, float t) {
	vec3 c = mix(vec3(0.020, 0.075, 0.135), vec3(0.003, 0.008, 0.024), smoothstep(0.0, 0.95, length(p - vec2(0.15, 0.1)))); c += vec3(0.05, 0.12, 0.2) * fbm4(p * 2.0 + t * 0.03) * 0.4;
	for (int i = 0; i < 28; i++) { float f = float(i), r = 0.006 + 0.034 * pow(h1(f), 2.0); vec2 q = vec2(fract(h1(f + 1.0) + t * 0.004) * 2.2 - 1.1, fract(h1(f + 2.0) + t * 0.006 * (0.4 + h1(f))) * 1.3 - 0.65); c += vec3(0.2, 0.6, 0.95) * smoothstep(r, r * 0.4, length(p - q)) * 0.13; }
	for (int s = 0; s < 3; s++) {
		float S = float(s), sc = s == 0 ? 0.42 : s == 1 ? 0.62 : 1.35; vec2 q = rot(s == 0 ? 0.9 : s == 1 ? -0.55 : 0.42) * (p - (s == 0 ? vec2(-0.62, 0.12) : s == 1 ? vec2(0.62, -0.05) : vec2(0.0))) / sc; float bl = s == 2 ? 0.0 : 0.02, A = 0.135, k = 12.0, om = t * 0.65 + S * 2.0; vec3 o = vec3(0.0); float al = 0.0;
		float st = 0.050, bi = floor(q.y / st);
		for (int pass = 0; pass < 2; pass++) {
			for (int j = -2; j <= 2; j++) { float y = (bi + float(j) + 0.5) * st, a = y * k + om; float x1 = A * sin(a), z1 = cos(a); float near = pass == 0 ? -1.0 : 1.0; float u = q.x / (x1 == 0.0 ? 1e-4 : x1); if (abs(u) < 1.0) { float z = z1 * u; if (z * near > 0.0) { float d = abs(q.y - y), w = 0.0085; float e = smoothstep(w + bl, w - 0.002 - bl, d); vec3 b = h1(bi + float(j)) < 0.5 ? (u > 0.0 ? vec3(1.0, 0.42, 0.22) : vec3(1.0, 0.82, 0.25)) : (u > 0.0 ? vec3(0.30, 0.95, 0.55) : vec3(0.75, 0.35, 1.0)); b *= (0.45 + 0.55 * sqrt(max(0.0, 1.0 - d * d / w / w))) * (0.60 + 0.40 * z) * smoothstep(0.0, 0.05, abs(u)); o = mix(o, b, e); al = max(al, e); } } }
			for (int h = 0; h < 2; h++) for (int j = -3; j <= 3; j++) { float sp = 0.0145, y = (floor(q.y / sp) + float(j) + 0.5) * sp, a = y * k + om + float(h) * PI; float z = cos(a); if ((pass == 0 && z > 0.0) || (pass == 1 && z <= 0.0)) continue; vec2 g = q - vec2(A * sin(a), y); float R = 0.0235 * (1.0 + 0.16 * z), d = length(g) / R; float e = smoothstep(1.0 + bl * 20.0, 0.96 - bl * 20.0, d); if (e > 0.0) { vec3 n = vec3(g / R, sqrt(max(0.0, 1.0 - d * d))); vec3 b = h == 0 ? vec3(0.10, 0.60, 1.0) : vec3(0.95, 0.22, 0.55); b = b * (0.22 + 0.80 * max(0.0, dot(n, vec3(-0.45, 0.55, 0.70)))) + vec3(0.9) * pow(max(0.0, dot(n, normalize(vec3(-0.45, 0.55, 1.4)))), 40.0) * 0.6 + b * pow(1.0 - n.z, 2.0) * 0.5; b *= 0.62 + 0.38 * z; o = mix(o, b, e); al = max(al, e); } }
		}
		float m = s == 2 ? 1.0 : 0.42; c += vec3(0.08, 0.30, 0.55) * exp(-abs(q.x) * 8.0) * 0.20 * m; c = mix(c, mix(vec3(0.02, 0.07, 0.13), o, m), al);
	}
	return aces(c * 1.3);
}
#endif

// ---------------------------------------------------------------- 38 Sechseck-Wellen
#if SCENE == 38
vec4 hx(vec2 p) { vec2 r = vec2(1.0, 1.7320508), h = r * 0.5; vec2 a = mod(p, r) - h, b = mod(p - h, r) - h; vec2 g = dot(a, a) < dot(b, b) ? a : b; return vec4(g, p - g); }
float hh(vec2 c, float t) { return 0.42 * sin(length(c) * 0.75 - t * 1.1) + 0.42 * sin(c.x * 0.42 + t * 0.6) * cos(c.y * 0.37 - t * 0.5) + 0.35 * n2(c * 1.7); }
float hd(vec2 p) { p = abs(p); return max(p.x, dot(p, vec2(0.5, 0.8660254))); }
vec3 scene(vec2 p, float t) {
	vec3 o = vec3(t * 0.25, 5.2, -5.0), d = normalize(vec3(p.x, p.y - 0.78, 1.25)); float z = (0.95 - o.y) / d.y; vec3 c = vec3(0.01, 0.012, 0.03); bool hit = false; vec3 q = o; vec4 h = vec4(0.0); float H = 0.0; if (d.y > -0.02) return c;
	for (int i = 0; i < 74; i++) { q = o + d * z; h = hx(q.xz); H = hh(h.zw, t); float dy = q.y - H, dx = 0.5 - hd(h.xy); if (dy < 0.0 && dx > 0.022) { hit = true; break; } float e = dx > 0.022 ? max(0.006, dy * 0.55) : 0.014; z += min(e, 0.10) + 0.001 * z; if (q.y < -2.0 || z > 24.0) break; }
	vec3 A = 0.5 + 0.5 * cos(TAU * (0.55 + 0.045 * h.z + 0.03 * h.w + t * 0.02 + vec3(0.0, 0.15, 0.35))); if (hit) { float b = 0.5 - hd(h.xy), dy = H - q.y; bool top = dy < 0.05 * 1.6 && b > 0.030; vec3 n = top ? vec3(0.0, 1.0, 0.0) : normalize(vec3(h.x, 0.0, h.y)); if (top && b < 0.075) n = normalize(vec3(h.x, 0.30, h.y)); vec3 L = normalize(vec3(-0.5, 0.75, -0.35)), r = reflect(d, n); float l = max(0.0, dot(n, L)); c = vec3(0.045, 0.050, 0.085) * (0.35 + 1.5 * l) + vec3(0.55, 0.65, 0.95) * pow(max(0.0, dot(r, L)), 22.0) * 0.55; c += mix(vec3(0.03, 0.06, 0.12), A * 0.25, 0.5) * pow(1.0 + dot(n, d), 2.0); if (!top) c *= exp(-dy * 1.4); float pu = pow(0.5 + 0.5 * sin(length(h.zw) * 0.75 - t * 1.1 + 0.6), 7.0); if (top) c += A * smoothstep(0.075, 0.045, b) * (0.35 + 1.5 * pu) + A * pu * 0.18; c += A * (top ? 0.0 : 1.0) * exp(-dy * 5.0) * (0.10 + 0.5 * pu); } else c = A * 0.5; c = mix(c, vec3(0.02, 0.025, 0.07), 1.0 - exp(-z * z * 0.0040)); return aces(c * 1.6);
}
#endif

// ---------------------------------------------------------------- 39 Goldenes Uhrwerk
#if SCENE == 39
vec2 gear(vec2 p, float R, float n, float a) { p = rot(a) * p; float r = length(p), th = atan(p.y, p.x), s = cos(th * n); float o = R + 0.026 * smoothstep(-0.35, 0.35, s) - 0.013; float d = r - o; float sp = floor(clamp(R * 26.0, 4.0, 7.0)); float w = abs(mod(th + PI / sp, TAU / sp) - PI / sp) * r; float ho = max(max(R * 0.32 - r, r - R * 0.80), R * 0.085 - w); return vec2(max(d, -ho), r); }
vec3 met(vec2 p, vec2 q, float R, float n, float a, vec3 k, vec3 bg, float t) {
	vec2 u = p - q; if (length(u) > R + 0.09) return bg; float sh = gear(u - vec2(0.013, -0.018), R, n, a).x; bg *= 0.42 + 0.58 * smoothstep(-0.004, 0.026, sh); vec2 g = gear(u, R, n, a); float e = 0.0018, dx = gear(u + vec2(e, 0.0), R, n, a).x - g.x, dy = gear(u + vec2(0.0, e), R, n, a).x - g.x; float be = smoothstep(-0.0095, -0.001, g.x); vec3 nn = normalize(vec3(vec2(dx, dy) / e * be * 1.3, 1.0)); float an = atan(u.y, u.x), br = 0.5 + 0.5 * n2(vec2(g.y * 420.0, 1.0)); float ani = pow(abs(cos(an - 0.9 + 0.15 * sin(t * 0.3))), 7.0) + 0.6 * pow(abs(cos(an + 0.7)), 16.0); vec3 L = normalize(vec3(-0.5, 0.65, 0.65)); float l = max(0.0, dot(nn, L)); vec3 c = k * (0.16 + 0.62 * l * l + 0.42 * ani * (0.7 + 0.5 * br)) * (0.86 + 0.14 * br); c += vec3(1.0, 0.92, 0.75) * pow(l, 26.0) * be * 0.95; float ri = abs(g.y - R * 0.88); c *= 1.0 - 0.35 * smoothstep(0.0025, 0.0, ri); float hb = R * 0.15; if (g.y < hb) { float f = g.y / hb; vec3 m = normalize(vec3(u / hb, 1.1 - f * 0.6)); c = mix(vec3(0.85, 0.08, 0.20), k, step(0.52, f)) * (0.25 + 0.95 * max(0.0, dot(m, L))) + vec3(1.0) * pow(max(0.0, dot(m, L)), 34.0) * 0.8; } return mix(bg, c, smoothstep(0.0012, -0.0012, g.x));
}
vec3 scene(vec2 p, float t) {
	vec3 c = vec3(0.090, 0.062, 0.038) * (0.6 + 0.7 * n2(vec2(p.x * 3.0 + p.y * 260.0, p.y * 4.0))) * (0.8 + 0.5 * fbm4(p * 3.0)); vec2 g = fract(p * 9.0) - 0.5; c *= 0.75 + 0.35 * smoothstep(0.30, 0.52, length(g)); vec3 G = vec3(1.0, 0.70, 0.28), S = vec3(0.72, 0.76, 0.84), K = vec3(0.92, 0.48, 0.28); float w = t * 0.30;
	c = met(p, vec2(-0.72, 0.30), 0.27, 40.0, w * 0.5, K * 0.6, c, t); c = met(p, vec2(0.68, -0.28), 0.33, 48.0, -w * 0.42, S * 0.6, c, t); c = met(p, vec2(0.18, 0.44), 0.24, 36.0, w * 0.6, G * 0.6, c, t); c = met(p, vec2(-0.30, -0.42), 0.26, 38.0, -w * 0.55, S * 0.55, c, t);
	c = met(p, vec2(-0.16, 0.02), 0.26, 40.0, w, G, c, t); c = met(p, vec2(0.235, 0.045), 0.13, 20.0, -w * 2.0 + 0.05, S, c, t); c = met(p, vec2(0.485, 0.205), 0.17, 26.0, w * 1.538 + 0.1, K, c, t); c = met(p, vec2(-0.505, -0.155), 0.115, 18.0, -w * 2.222 + 0.1, K, c, t); c = met(p, vec2(-0.74, -0.27), 0.150, 23.0, w * 1.739, S, c, t); c = met(p, vec2(0.385, -0.235), 0.185, 28.0, w * 1.43 + 0.05, G, c, t); c = met(p, vec2(0.80, 0.30), 0.17, 26.0, -w * 1.538, G, c, t); c = met(p, vec2(-0.42, 0.36), 0.165, 25.0, -w * 1.6, S, c, t);
	c *= 0.85 + 0.35 * exp(-length(p - vec2(-0.3, 0.3)) * 1.3); return aces(c * 1.25);
}
#endif

// ---------------------------------------------------------------- 40 Tropenstrand
#if SCENE == 40
vec3 palm(vec3 c, vec2 p, vec2 b, vec2 h, float s, float t, float sd, float sg) {
	float y = (p.y - b.y) / (h.y - b.y); if (y > 0.0 && y < 1.0) { float x = mix(b.x, h.x, y * y * 0.55 + 0.45 * y) + 0.004 * sin(t * 0.6 + sd) * y, w = mix(0.017, 0.009, y) * s; float u = (p.x - x) / w; if (abs(u) < 1.0) c = mix(vec3(0.42, 0.30, 0.19), vec3(0.62, 0.50, 0.35), 0.5 - 0.5 * u * sg) * (0.70 + 0.3 * sin(y * 150.0 + u * u * 1.5)) * (1.0 - 0.45 * abs(u)); }
	vec2 q = p - h; for (int i = 0; i < 13; i++) { float f = float(i), a = -0.45 + f / 12.0 * 4.05 + 0.18 * (h1(f + sd) - 0.5) + 0.045 * sin(t * 1.0 + f * 1.3 + sd), L = s * (0.24 + 0.05 * h1(f + sd + 4.0)); vec2 d = vec2(cos(a), sin(a)); float x = dot(q, d); vec2 n = vec2(-d.y, d.x); float dr = 0.95 / s; vec2 g = q; g.y += dr * dot(q, q) * 1.15; x = dot(g, d); float yy = dot(g, n), u = x / L; if (u < 0.0 || u > 1.0) continue; float w = L * 0.17 * sin(PI * pow(u, 0.62)) + 0.002; if (abs(yy) > w) continue; float lf = abs(fract((x - abs(yy) * 0.75) * 85.0 / s) - 0.5) * 2.0; float k = smoothstep(0.92, 0.70, lf * (0.35 + 0.75 * abs(yy) / w)); vec3 e = mix(vec3(0.05, 0.20, 0.03), vec3(0.32, 0.52, 0.08), 0.25 + 0.75 * h1(f + sd + 9.0)) * (0.65 + 0.55 * lf) * (yy * d.x > 0.0 ? 1.15 : 0.75); e = mix(e, vec3(0.60, 0.68, 0.25), smoothstep(0.0025, 0.0, abs(yy))); c = mix(c, e, k); } for (int i = 0; i < 3; i++) { vec2 g = (q - s * vec2(float(i) * 0.020 - 0.02, -0.018 - 0.006 * float(i % 2))) / (0.015 * s); float r = length(g); if (r < 1.0) c = vec3(0.30, 0.18, 0.09) * (0.55 + 0.6 * (0.5 - 0.4 * g.x + 0.4 * g.y)); } return c;
}
vec3 scene(vec2 p, float t) {
	float hz = 0.06; vec3 c = mix(vec3(0.66, 0.86, 0.96), vec3(0.10, 0.40, 0.82), smoothstep(hz, 0.5, p.y)); float n = fbm(vec2(p.x * 2.4 + t * 0.010, (p.y - hz) * 7.0)); float n2_ = fbm(vec2(p.x * 2.4 + t * 0.010 - 0.06, (p.y - hz) * 7.0 + 0.25)); c = mix(c, vec3(1.0) * (0.86 + 1.1 * (n - n2_)), smoothstep(0.50, 0.70, n) * 0.9 * smoothstep(hz, hz + 0.08, p.y)); c += vec3(1.0, 0.9, 0.6) * exp(-length(p - vec2(-0.55, 0.42)) * 4.0) * 0.45; float is = hz + 0.045 * smoothstep(0.34, 0.05, abs(p.x - 0.30)) * (0.6 + 0.7 * fbm4(vec2(p.x * 15.0, 2.0))); if (p.y < is) c = mix(vec3(0.10, 0.28, 0.14), vec3(0.42, 0.62, 0.62), 0.45) * (0.7 + 0.6 * fbm4(p * 60.0));
	if (p.y < hz) { float z = 0.16 / (hz - p.y + 0.004); vec2 w = vec2(p.x * z, z); float sh = -0.17 - 0.06 * p.x + 0.022 * sin(p.x * 3.4 + t * 0.25) + 0.024 * sin(t * 0.55) + 0.010 * fbm4(vec2(p.x * 7.0, t * 0.12)); float dp = clamp((p.y - sh) / (hz - sh), 0.0, 1.0); float ca = pow(1.0 - clamp(vor(w * vec2(5.0, 4.0) + 0.35 * vec2(sin(t * 0.7 + w.y * 3.0), cos(t * 0.6 + w.x * 3.0))).y * 1.8, 0.0, 1.0), 5.0); vec3 s = mix(vec3(0.62, 0.95, 0.86), vec3(0.05, 0.62, 0.68), smoothstep(0.0, 0.42, dp)); s = mix(s, vec3(0.02, 0.26, 0.52), smoothstep(0.38, 0.92, dp)); s += vec3(0.75, 0.95, 0.85) * ca * 0.36 * smoothstep(0.85, 0.05, dp); float wv = fbm4(w * vec2(3.0, 7.0) + vec2(0.0, t * 0.35)); s += (wv - 0.45) * 0.35 * mix(0.5, 1.0, dp); s += vec3(1.0) * step(0.80, n2(w * vec2(16.0, 34.0) + t * 1.4)) * 0.30 * smoothstep(0.25, 0.8, dp); for (int i = 0; i < 2; i++) { float a = fract(t * 0.055 + float(i) * 0.5), pos = 0.34 * (1.0 - a); float d = (dp - pos) + 0.05 * (fbm4(vec2(p.x * 9.0, float(i) + t * 0.10)) - 0.5); float fo = smoothstep(0.05, 0.0, abs(d - 0.0)) * smoothstep(0.35, 0.65, fbm4(vec2(p.x * 32.0, dp * 60.0 - t))) ; s = mix(s, vec3(1.0), fo * smoothstep(0.0, 0.25, a) * 0.85); }
		vec2 u = vec2(p.x * z, z) * 9.0; vec3 sa = vec3(0.96, 0.84, 0.62) * (0.80 + 0.22 * fbm(u) + 0.10 * h2(floor(gl_FragCoord.xy * 0.7))); sa *= 0.92 + 0.16 * smoothstep(0.35, 0.65, n2(u * vec2(0.8, 2.2))); float wet = smoothstep(-0.075, 0.0, p.y - sh); sa = mix(sa, sa * vec3(0.66, 0.62, 0.58) + vec3(0.05, 0.10, 0.12), wet); vec2 sd = p - vec2(-0.30, -0.385); float sha = smoothstep(0.35, 0.65, fbm4(vec2(sd.x * 9.0 + 0.15 * sin(t), sd.y * 22.0))) * exp(-dot(sd * vec2(2.6, 9.0), sd * vec2(2.6, 9.0))); sa *= 1.0 - 0.5 * sha; float fe = p.y - sh + 0.007 * (fbm4(vec2(p.x * 26.0, t * 0.3)) - 0.5); vec3 k = mix(sa, s, smoothstep(-0.002, 0.012, fe)); k = mix(k, vec3(1.0), smoothstep(0.014, 0.002, abs(fe - 0.004)) * 0.92); if (p.y < is || p.y < hz - 0.004) c = k; }
	c = palm(c, p, vec2(-0.74, -0.46), vec2(-0.50, 0.24), 1.35, t, 1.0, 1.0); c = palm(c, p, vec2(-0.84, -0.40), vec2(-0.80, 0.10), 1.05, t, 7.0, 1.0); return aces(c * 0.93);
}
#endif

// ---------------------------------------------------------------- 41 Nachtfahrt
#if SCENE == 41
vec3 scene(vec2 p, float t) {
	p.x += 0.01 * sin(t * 0.4); float hz = 0.035, bend = 0.22 * sin(t * 0.09); vec3 c = mix(vec3(0.14, 0.09, 0.20), vec3(0.010, 0.014, 0.045), smoothstep(0.0, 0.42, p.y - hz)) + stars(p + vec2(t * 0.002, 0.0), t) * 0.5 * smoothstep(0.06, 0.35, p.y); float sk = hz + 0.02 + 0.075 * pow(h1(floor(p.x * 34.0 + bend * 9.0)), 2.0) * exp(-p.x * p.x * 2.0); if (p.y < sk && p.y > hz - 0.01) { vec2 g = vec2(p.x * 240.0, p.y * 200.0); c = vec3(0.020, 0.020, 0.045) + vec3(1.0, 0.75, 0.45) * step(0.68, h2(floor(g))) * step(0.3, fract(g.x)) * step(0.4, fract(g.y)) * 0.55; } c += vec3(0.9, 0.42, 0.25) * exp(-abs(p.y - hz) * 16.0) * 0.16;
	if (p.y < hz) { float y = hz - p.y, z = 0.16 / y; float cx = bend * 0.030 * z * z * 0.12; float x = p.x * z / 0.16 * 0.16 - cx; float v = z * 1.0 + t * 3.4; float X = x / 0.85; vec3 ro = vec3(0.030, 0.031, 0.038) * (0.7 + 0.6 * n2(vec2(x * 60.0, v * 26.0)) * exp(-z * 0.3)); if (abs(X) < 1.0) { float w = 0.013 + 0.002 * z; float ln = smoothstep(w, w * 0.6, abs(abs(X) - 0.94)) + smoothstep(w, w * 0.6, abs(X)) * 1.0 + smoothstep(w * 0.8, w * 0.4, abs(abs(X) - 0.47)) * step(0.5, fract(v * 0.55)); ro += vec3(0.75, 0.74, 0.68) * ln * (0.25 + 0.75 * exp(-z * 0.35)); ro += vec3(1.0, 0.92, 0.75) * exp(-pow((X - 0.47) * 3.0, 2.0)) * exp(-z * 0.65) * 0.16; } else { ro = vec3(0.012, 0.018, 0.016) * (0.5 + n2(vec2(x * 9.0, v * 6.0))); float rl = abs(abs(X) - 1.10); } for (int i = 0; i < 2; i++) { float s = float(i) * 2.0 - 1.0; float k = fract((v) / 3.2) - 0.5; ro += vec3(1.0, 0.62, 0.25) * exp(-pow((X - s * 0.9) * 1.5, 2.0)) * exp(-k * k * 16.0) * 0.24 * exp(-z * 0.10); } c = ro; }
	for (int i = 14; i >= 0; i--) { float d = (float(i) + 1.0 - fract(t * 3.4 / 3.2)) * 3.2; if (d < 0.35) continue; float s = 0.16 / d; float cx = bend * 0.030 * d * 0.12 * 0.16 * d / d; float y0 = hz - s; for (int k = 0; k < 2; k++) { float sg = float(k) * 2.0 - 1.0; vec2 b = vec2((sg * 1.12 * 0.85 * 1.0) / d * 1.0 + bend * 0.0036 * d, y0); float H = 0.98 / d; vec2 q = p - b; float w = max(0.0010, 0.011 / d); if (q.y > 0.0 && q.y < H && abs(q.x) < w) c = vec3(0.05, 0.05, 0.06) * exp(-d * 0.03) + 0.02; vec2 a = q - vec2(0.0, H); float ar = 0.34 / d; if (abs(a.y - 0.04 / d * smoothstep(0.0, ar, -a.x * sg)) < w * 0.7 && a.x * sg < 0.0 && a.x * sg > -ar) c = vec3(0.06); vec2 l = q - vec2(-sg * ar, H + 0.02 / d); c += vec3(1.0, 0.66, 0.28) * (glow(length(l * vec2(0.55, 1.0)), 0.020 / d + 0.0008) * 1.3 + exp(-length(l) * d * 2.6) * 0.30) * exp(-d * 0.02); } }
	for (int i = 0; i < 12; i++) { float f = float(i); bool on = i < 6; float P = 34.0, d = on ? P - mod(t * (6.4 + 1.2 * h1(f)) + f * P / 6.0, P) : 2.4 + 2.3 * (f - 6.0) + 1.0 * sin(t * (0.10 + 0.08 * h1(f)) + f * 2.0); if (d < 0.9) continue; float la = on ? (h1(f + 3.0) < 0.5 ? -0.70 : -0.235) : (h1(f + 3.0) < 0.5 ? 0.70 : 0.235); vec2 b = vec2(la * 0.85 / d * 1.0 + bend * 0.0036 * d, hz - 0.16 / d); float cw = 0.105 / d, ch = 0.115 / d; vec2 q = p - b; float body = step(abs(q.x), cw * (q.y > ch * 0.55 ? 0.78 : 1.0)) * step(0.012 / d, q.y) * step(q.y, ch); if (body > 0.5) { c = vec3(0.022, 0.022, 0.030) + vec3(0.10, 0.07, 0.05) * smoothstep(ch * 0.9, ch, q.y); if (q.y > ch * 0.58 && q.y < ch * 0.92 && abs(q.x) < cw * 0.66) c = vec3(0.045, 0.05, 0.075); } for (int k = 0; k < 2; k++) { vec2 l = q - vec2((float(k) * 2.0 - 1.0) * cw * 0.78, ch * 0.42); float r = length(l * vec2(on ? 1.0 : 0.6, 1.0)); vec3 e = on ? vec3(1.0, 0.95, 0.85) : vec3(1.0, 0.07, 0.04); c += e * (glow(r, (on ? 0.017 : 0.012) / d + 0.0007) * 1.5 + exp(-r * d * (on ? 6.0 : 11.0)) * (on ? 0.45 : 0.30)); vec2 m = p - vec2(b.x + (float(k) * 2.0 - 1.0) * cw * 0.78, b.y); if (m.y < 0.0) c += e * exp(-abs(m.x) * d * 16.0) * exp(m.y * d * 4.0) * 0.22; } }
	return aces(c * 1.5);
}
#endif

// ---------------------------------------------------------------- 42 Riesenrad am Abend
#if SCENE == 42
vec3 view(vec2 p, float t) {
	vec3 c = mix(vec3(0.95, 0.42, 0.32), vec3(0.22, 0.12, 0.36), smoothstep(-0.25, 0.22, p.y)); c = mix(c, vec3(0.035, 0.035, 0.13), smoothstep(0.10, 0.6, p.y)); c = mix(c, vec3(0.95, 0.45, 0.42), smoothstep(0.48, 0.72, fbm(vec2(p.x * 1.8 + t * 0.01, p.y * 6.0))) * 0.42 * smoothstep(0.4, 0.0, p.y)); c += stars(p, t) * smoothstep(0.15, 0.45, p.y) * 0.8;
	vec2 C = vec2(0.10, 0.10), q = p - C; float R = 0.31, r = length(q), a = atan(q.y, q.x), w = t * 0.10, N = 18.0; float ln = 0.0; vec3 D = vec3(0.045, 0.035, 0.075); for (int i = 0; i < 2; i++) { float s = float(i) * 2.0 - 1.0; vec2 f = vec2(s * 0.17, -0.40), d = normalize(f); float m = clamp(dot(q, d), 0.0, 0.43); ln = max(ln, smoothstep(0.0062, 0.0045, length(q - d * m))); } ln = max(ln, smoothstep(0.0030, 0.0018, abs(r - R))); ln = max(ln, smoothstep(0.0026, 0.0015, abs(r - R * 0.88))); float sa = TAU / N, b = mod(a - w + sa * 0.5, sa) - sa * 0.5; if (r < R) { ln = max(ln, smoothstep(0.0018, 0.0010, abs(sin(b)) * r)); float zb = mod(a - w, sa) / sa; float zz = abs(zb - 0.5) * 2.0; if (r > R * 0.88) ln = max(ln, smoothstep(0.0022, 0.0012, abs(r - mix(R * 0.88, R, zz)) * 0.8)); } c = mix(c, D, ln);
	float k = floor((a - w + sa * 0.5) / sa); float ch = 0.5 + 0.5 * sin(r * 46.0 - t * 4.2); vec3 e = 0.55 + 0.45 * cos(TAU * (r * 1.7 - t * 0.07 + vec3(0.0, 0.33, 0.67))); if (r < R) { float bd = length(vec2(sin(b) * r, (fract(r * 44.0) - 0.5) / 44.0)); c += e * (glow(bd, 0.0020) * 1.3 + exp(-bd * 160.0) * 0.4) * (0.25 + 0.95 * ch); } float n2a = TAU / 108.0, b2 = mod(a - w, n2a) - n2a * 0.5; float bd = length(vec2(b2 * R, r - R)); vec3 e2 = 0.55 + 0.45 * cos(TAU * (floor((a - w) / n2a) / 18.0 + t * 0.35 + vec3(0.0, 0.33, 0.67))); c += e2 * (glow(bd, 0.0022) * 1.6 + exp(-bd * 120.0) * 0.35); c += vec3(1.0, 0.55, 0.65) * exp(-abs(r - R) * 24.0) * 0.12 + vec3(1.0, 0.75, 0.6) * (glow(r, 0.012) + 0.25 * exp(-r * 16.0));
	for (int i = 0; i < 18; i++) { float f = float(i), g = w + f * sa; vec2 o = C + R * vec2(cos(g), sin(g)), u = p - o; float sw = 0.12 * sin(t * 0.9 + f); u = rot(sw) * u; if (abs(u.x) > 0.03 || u.y > 0.01 || u.y < -0.06) continue; if (abs(u.x) < 0.001) c = D; vec2 v = u - vec2(0.0, -0.032); float bx = max(abs(v.x) - 0.019, abs(v.y) - 0.017); vec3 col = 0.5 + 0.45 * cos(TAU * (f / 6.0 + vec3(0.0, 0.33, 0.67))); if (bx < 0.0) { c = col * (0.55 - 9.0 * v.x) * 0.8; if (v.y > -0.004 && v.y < 0.012 && abs(v.x) < 0.0155) c = vec3(1.0, 0.82, 0.48) * (1.0 - 0.3 * step(abs(v.x), 0.001)); } if (v.y > 0.016 && v.y < 0.024 && abs(v.x) < 0.021 * (0.026 - v.y) / 0.009) c = col * 0.5; }
	for (int i = 0; i < 13; i++) { float f = float(i), x = -0.98 + f * 0.165 + 0.03 * h1(f), ww = 0.050 + 0.018 * h1(f + 2.0), h = 0.050 + 0.02 * h1(f + 5.0), g = -0.305; vec2 u = p - vec2(x, g); vec3 e3 = 0.55 + 0.45 * cos(TAU * (h1(f + 8.0) + vec3(0.0, 0.33, 0.67))); if (abs(u.x) < ww && u.y > -0.02 && u.y < h) { float s = step(0.5, fract(u.x * 60.0)); c = u.y > h * 0.55 ? mix(e3, vec3(1.0, 0.95, 0.9), s) * 0.62 : vec3(1.0, 0.72, 0.36) * (0.40 + 0.5 * n2(u * 90.0 + f)) ; } float tp = h + 0.035 * (1.0 - abs(u.x) / ww / 1.08); if (abs(u.x) < ww * 1.08 && u.y >= h && u.y < tp) c = mix(e3, vec3(1.0, 0.95, 0.9), step(0.5, fract(u.x / (0.30 + 8.0 * (tp - u.y)) * 22.0))) * 0.72; } float sg = abs(fract(p.x * 4.0) - 0.5), yy = -0.185 - 0.05 * (0.25 - sg * sg) * 2.0; vec2 lb = vec2((fract(p.x * 36.0) - 0.5) / 36.0, p.y - yy); c += (0.6 + 0.4 * cos(TAU * (floor(p.x * 36.0) / 5.0 + vec3(0.0, 0.33, 0.67)))) * (glow(length(lb), 0.0022) * 1.4 + 0.25 * exp(-length(lb) * 100.0)); return c;
}
vec3 scene(vec2 p, float t) { p.y += 0.02; float w = -0.325; if (p.y > w) return aces(view(p, t) * 1.1); float z = w - p.y; float r = (fbm4(vec2(p.x * 8.0, z * 80.0 - t * 1.0)) - 0.5) * (0.02 + 0.35 * z); return aces(view(vec2(p.x + r, w + z * 1.9 + abs(r) * 0.6), t) * vec3(0.55, 0.50, 0.62) + vec3(0.01, 0.01, 0.03)); }
#endif

// ---------------------------------------------------------------- 43 Milchstrasse ueber den Felsen
#if SCENE == 43
vec3 scene(vec2 p, float t) {
	vec2 q = rot(0.95 + t * 0.0015) * (p - vec2(0.12, 0.05)); float n = fbm(q * vec2(3.0, 5.0)), m = fbm(q * vec2(6.0, 11.0) + 4.0); float b = exp(-pow((q.y + 0.10 * (n - 0.5)) / 0.17, 2.0)), co = exp(-pow(q.y / 0.075, 2.0)) * smoothstep(0.75, -0.35, q.x); vec3 c = mix(vec3(0.022, 0.050, 0.085), vec3(0.006, 0.010, 0.032), smoothstep(-0.2, 0.45, p.y)); c += mix(vec3(0.20, 0.22, 0.42), vec3(0.62, 0.42, 0.34), co) * b * (0.18 + 1.2 * n * n) + vec3(1.0, 0.75, 0.52) * co * m * 0.65; float du = smoothstep(0.42, 0.66, fbm(q * vec2(4.0, 9.0) + 9.0 + 0.6 * m)) * exp(-pow((q.y - 0.012) / 0.075, 2.0)); c *= 1.0 - 0.82 * du; c += vec3(0.65, 0.12, 0.28) * smoothstep(0.66, 0.80, fbm(q * 7.0 + 21.0)) * b * 0.5; c += stars(p, t) * 0.75 + stars(p * 2.1 + 5.0, t) * b * 1.0 * (1.0 - du * 0.6) + b * step(0.955, h2(floor(p * 520.0))) * 0.28 * (1.0 - du);
	for (int i = 0; i < 2; i++) { float T = t * 0.13 + float(i) * 0.47, k = floor(T), a = fract(T); vec2 s = vec2(h1(k + float(i) * 9.0) * 1.6 - 0.8, 0.22 + 0.25 * h1(k + 5.0)), d = normalize(vec2(h1(k + 2.0) - 0.5, -0.32)); float u = a * 9.0; if (u < 1.0) { vec2 e = p - s - d * u * 0.42; float x = -dot(e, d), y = abs(dot(e, vec2(-d.y, d.x))); if (x > 0.0 && x < 0.17) c += vec3(0.85, 0.95, 1.0) * exp(-y * 900.0) * (1.0 - x / 0.17) * sin(u * PI) * 1.6; } } c += vec3(0.85, 0.36, 0.14) * exp(-max(0.0, p.y + 0.24) * 9.0) * 0.20;
	float x = abs(p.x + 0.34) ; float h = -0.24 + 0.022 * fbm(vec2(p.x * 7.0, 2.0)); float R = fbm(vec2(p.y * 17.0, p.x * 2.0)); float k = max(smoothstep(0.003, -0.003, p.y - h), smoothstep(0.003, -0.003, max(abs(p.x - 0.46 + 0.02 * (R - 0.5)) - 0.105 - 0.05 * smoothstep(0.05, -0.24, p.y) - 0.012 * floor(R * 5.0), p.y - 0.10 - 0.02 * floor(3.0 * n2(vec2(p.x * 19.0, 1.0)))))); vec2 ar = (p - vec2(-0.36, -0.24)) / vec2(0.30, 0.27); float ro = length(ar) + 0.10 * (fbm(p * 8.0) - 0.5), ri = length((p - vec2(-0.35, -0.26)) / vec2(0.205, 0.20)) + 0.10 * (fbm(p * 9.0 + 3.0) - 0.5); float ac = smoothstep(1.01, 0.99, ro) * smoothstep(0.985, 1.005, ri); k = max(k, ac); float st = fbm(vec2(p.x * 3.0, p.y * 42.0)), rg = fbm(p * 15.0); vec3 ec = vec3(0.085, 0.046, 0.034) * (0.30 + 1.2 * st * (0.5 + rg)); ec += vec3(1.0, 0.42, 0.14) * exp(-length((p - vec2(-0.35, -0.27)) * vec2(1.0, 1.0)) * 6.0) * (0.25 + rg * st * 2.2) * (0.80 + 0.12 * sin(t * 5.0) * sin(t * 3.1)); c = mix(c, ec, k); vec2 f = p - vec2(-0.35, -0.275); float fl = n2(vec2(f.x * 90.0, f.y * 60.0 - t * 5.0)); float fi = smoothstep(1.0, 0.2, length(f / vec2(0.013, 0.030) + vec2(0.0, -0.3)) + 0.7 * (fl - 0.5)); c += mix(vec3(1.0, 0.28, 0.05), vec3(1.0, 0.85, 0.40), fi) * fi * 1.6 + vec3(1.0, 0.4, 0.12) * exp(-length(f) * 22.0) * 0.5; for (int i = 0; i < 2; i++) { vec2 g = p - vec2(-0.405 + 0.115 * float(i), -0.268); float bd = min(length(g / vec2(0.009, 0.014)) - 1.0, length((g - vec2(0.0, 0.020)) / 0.0068) - 1.0); c = mix(c, vec3(0.018, 0.010, 0.010), smoothstep(0.12, 0.0, bd)); }
	return aces(c * 1.45);
}
#endif

// ---------------------------------------------------------------- 44 Weizenfeld mit Windraedern
#if SCENE == 44
vec3 scene(vec2 p, float t) {
	vec2 L = vec2(0.44, 0.10); float s = length(p - L); vec3 c = mix(vec3(1.0, 0.70, 0.40), vec3(0.26, 0.42, 0.72), smoothstep(-0.05, 0.5, p.y)); c += vec3(1.0, 0.55, 0.2) * exp(-s * 3.0) * 0.6 + vec3(4.0, 2.8, 1.5) * smoothstep(0.040, 0.036, s); vec2 u = vec2(p.x * 1.8 + t * 0.012, p.y * 5.0); float n = fbm(u), m = fbm(u + vec2(0.10, -0.12)); c = mix(c, mix(vec3(0.60, 0.42, 0.48), vec3(1.15, 0.80, 0.58), clamp(0.5 + (n - m) * 5.0, 0.0, 1.0)), smoothstep(0.45, 0.66, n) * 0.85 * smoothstep(-0.02, 0.12, p.y)); float hl = -0.035 + 0.05 * (ridge(p.x * 0.6 + 2.0, 4.0) - 0.6); if (p.y < hl) c = mix(vec3(0.52, 0.42, 0.40), vec3(0.95, 0.65, 0.42), 0.35) * (0.8 + 0.3 * fbm4(p * 24.0));
	for (int i = 0; i < 6; i++) { float f = float(i), z = i < 4 ? 0.30 + 0.12 * f : (i == 4 ? 1.0 : 1.45), x = i == 0 ? 0.66 : i == 1 ? 0.24 : i == 2 ? -0.10 : i == 3 ? 0.82 : i == 4 ? -0.30 : -0.66; vec2 b = vec2(x, -0.08 - 0.05 * z), h = b + vec2(0.0, 0.265 * z); vec2 q = p - h; vec3 k = mix(vec3(0.95, 0.70, 0.52), vec3(0.93, 0.90, 0.90), clamp(z * 0.75, 0.0, 1.0)); float w = mix(0.0036, 0.0068, clamp(-q.y / (0.265 * z), 0.0, 1.0)) * z; if (q.y < 0.0 && p.y > b.y && abs(q.x) < w) c = k * (0.68 + 0.32 * q.x / w); float a = t * (0.75 - 0.10 * z) + f * 1.3; for (int j = 0; j < 3; j++) { vec2 d = rot(a + float(j) * TAU / 3.0) * q; float y = d.y / (0.175 * z); if (y > 0.0 && y < 1.0) { float bw = 0.0085 * z * (y < 0.18 ? 0.45 + y * 3.0 : 1.0 - 0.80 * (y - 0.18) / 0.82); float e = smoothstep(bw, bw * 0.75, abs(d.x + bw * 0.4)); c = mix(c, k * (0.80 + 0.28 * step(d.x, -bw * 0.4)), e); } } if (length(q) < 0.0072 * z) c = k * 0.9; }
	for (int l = 0; l < 9; l++) { float f = float(l), y0 = -0.075 - 0.043 * f - 0.003 * f * f, N = 150.0 - f * 14.0, H = 0.030 + 0.016 * f; float wn = sin(p.x * 3.0 - t * 1.3 + f * 0.5) + 0.6 * sin(p.x * 7.0 - t * 1.9 + f); vec3 gd = mix(vec3(1.0, 0.66, 0.26), vec3(0.56, 0.31, 0.085), f / 8.0); if (p.y < y0) c = gd * (0.42 + 0.35 * n2(vec2(p.x * N, p.y * 30.0))); for (int k = 0; k < 3; k++) { float X = p.x * N + float(k) * 0.33 + f * 7.3, bi = floor(X); for (int o = -1; o <= 1; o++) { float i = bi + float(o), r = h1(i + f * 57.0 + float(k) * 19.0), hh = H * (0.75 + 0.45 * r), y = (p.y - y0 + H * 0.15) / hh; if (y < 0.0 || y > 1.0) continue; float be = (0.35 * wn + (r - 0.5) * 0.8 + 0.5) * y * y; float x = X - i - 0.5 - be; float ea = smoothstep(0.55, 0.62, y) * smoothstep(1.0, 0.93, y); float w = 0.075 + ea * (0.20 + 0.07 * sin(y * 75.0)); float e = smoothstep(w, w * 0.65, abs(x)); vec3 co = gd * (0.55 + 0.75 * y + 0.30 * wn * 0.25) * (0.75 + 0.5 * r) * (1.0 - 0.35 * x / max(w, 0.05)); co += vec3(1.0, 0.7, 0.3) * ea * 0.22 * exp(-abs(p.x - L.x) * 2.0); c = mix(c, co, e); } } } return aces(c * 0.98);
}
#endif

// ---------------------------------------------------------------- 45 Blockwelt am Tag, 46 Blockwelt bei Nacht
#if SCENE == 45 || SCENE == 46
#define NIGHT (SCENE == 46)
float hgt(vec2 c) { float h = fbm4(c * 0.045 + 3.0) * 17.0 + 5.0 * n2(c * 0.022 + 9.0) - 9.0; return floor(max(h * (0.45 + 0.55 * smoothstep(4.0, 40.0, c.y)), -1.0)); }
/** Baum in jeder zweiten 7x7-Zelle: xz = Stamm, y = Boden, w = Stammhoehe (0 = kein Baum). */
vec4 tree(vec2 c) { vec2 g = floor(c / 7.0), r = h22(g + 3.0); vec2 b = g * 7.0 + 2.0 + floor(r * 3.0); float h = hgt(b); return vec4(b.x, h, b.y, h2(g + 9.0) < 0.38 && h > 0.0 && b.y > 13.0 ? 4.0 + floor(r.x * 2.0) : 0.0); }
/** Hoehe und Baum nur neu rechnen, wenn sich Spalte oder Zelle aendern - spart fast alles. b = Baum der Zelle.
	0 Luft, 1 Gras, 2 Sand, 3 Stamm, 4 Laub, 5 Wasser, 6 Lampe */
int blk(vec3 c, float h, vec4 b) {
	if (c.y <= h) return h <= 0.0 ? 2 : 1; if (c.y <= -0.5) return 5; if (b.w < 1.0) return 0;
	vec3 q = c - b.xyz; if (q.x == 0.0 && q.z == 0.0 && q.y <= b.w) return 3; float y = q.y - b.w; vec2 a = abs(q.xz);
	if (y >= -1.0 && y <= 0.0 && max(a.x, a.y) <= 2.0 && a.x + a.y < 4.0) return 4; if (y >= 1.0 && y <= 2.0 && max(a.x, a.y) <= 1.0 && (y < 2.0 || a.x + a.y < 2.0)) return 4;
	return NIGHT && q.y == 1.0 && q.x == 1.0 && q.z == -1.0 ? 6 : 0;
}
int blk(vec3 c) { return blk(c, hgt(c.xz), tree(c.xz)); }
vec3 sky(vec3 d, float t) {
	vec3 S = normalize(vec3(-0.45, 0.21, 1.0)); vec3 u = normalize(cross(vec3(0.0, 1.0, 0.0), S)), v = cross(S, u); vec2 m = vec2(dot(d, u), dot(d, v)); float q = max(abs(m.x), abs(m.y));
	vec3 c = NIGHT ? mix(vec3(0.05, 0.08, 0.17), vec3(0.010, 0.014, 0.045), smoothstep(0.0, 0.5, d.y)) : mix(vec3(0.70, 0.84, 1.0), vec3(0.30, 0.52, 0.96), smoothstep(-0.05, 0.5, d.y));
	if (NIGHT) { vec2 s = d.xy / d.z * 90.0; if (h2(floor(s)) > 0.988) c += (0.4 + 0.6 * h2(floor(s) + 4.0)) * (0.7 + 0.3 * sin(t * 2.0 + h2(floor(s)) * 900.0)); }
	c += (NIGHT ? vec3(0.20, 0.26, 0.40) : vec3(1.0, 0.85, 0.5)) * exp(-q * 9.0) * 0.45; if (q < 0.085) { vec2 g = floor((m + 0.085) / 0.17 * 8.0); c = NIGHT ? vec3(0.92, 0.94, 1.0) * (0.82 + 0.18 * step(0.35, h2(g + 2.0))) : vec3(1.0, 0.97, 0.72); }
	if (d.y > 0.02) { float z = 26.0 / d.y; vec2 x = floor((d.xz * z + vec2(t * 1.6, 0.0)) / 9.0); float k = step(0.60, n2(x * 0.32) * 0.75 + 0.25 * h2(x)) * exp(-z * 0.0035); c = mix(c, NIGHT ? vec3(0.13, 0.16, 0.25) : vec3(1.0), k * 0.80); }
	return c;
}
vec3 scene(vec2 p, float t) {
	float X = t * 1.1; vec3 o = vec3(X + 0.5, 13.6 + 0.4 * sin(t * 0.13), 0.0), d = normalize(vec3(p.x, p.y - 0.20, 0.95)); d.xz = rot(0.18 * sin(t * 0.05)) * d.xz; vec3 L = normalize(vec3(-0.42, 0.62, 0.35)); if (!NIGHT) L = normalize(vec3(-0.5, 0.8, -0.35));
	vec3 c = floor(o), s = sign(d), iv = 1.0 / max(abs(d), vec3(1e-5)), sd = (s * (c - o) + s * 0.5 + 0.5) * iv, n = vec3(0.0); float z = 0.0; int id = 0; vec3 wc = vec3(0.0); float wz = -1.0, H = 0.0; vec4 T = vec4(0.0); vec2 lc = vec2(1e6), lg = vec2(1e6);
	for (int i = 0; i < 110; i++) {
		if (c.y > 21.0 && d.y > 0.0) break; vec3 m = step(sd.xyz, sd.yzx) * step(sd.xyz, sd.zxy); z = dot(m, sd); sd += m * iv; c += m * s; n = -m * s; if (z > 84.0) break; if (c.y > 15.0) continue;
		if (c.xz != lc) { lc = c.xz; H = hgt(lc); vec2 g = floor(lc / 7.0); if (g != lg) { lg = g; T = tree(lc); } } id = blk(c, H, T); if (id == 5 && wz < 0.0) wz = z; if (id != 0 && id != 5) break; id = 0;
	}
	vec3 bg = sky(d, t), col = bg; float amb = NIGHT ? 0.20 : 0.62;
	if (id != 0) {
		vec3 q = o + d * z, f = q - c; vec2 uv = abs(n.x) > 0.5 ? f.zy : abs(n.y) > 0.5 ? f.xz : f.xy; vec2 px = floor(fract(uv) * 16.0) + 0.5; float r = h2(px + c.xz * 17.0 + c.y * 5.0), r2 = h2(floor(px / 2.0) + c.zx * 13.0);
		vec3 k; if (id == 1) { float g = 13.0 - floor(3.0 * h2(vec2(px.x, c.x + c.z * 3.0))); bool top = n.y > 0.5; k = top || (px.y > g && blk(c + vec3(0.0, 1.0, 0.0)) == 0) ? mix(vec3(0.30, 0.50, 0.17), vec3(0.44, 0.66, 0.26), r) : mix(vec3(0.36, 0.25, 0.17), vec3(0.56, 0.41, 0.29), r * 0.6 + r2 * 0.4); if (!top && c.y < hgt(c.xz) - 2.0) k = mix(vec3(0.42), vec3(0.58), r2); }
		else if (id == 2) k = mix(vec3(0.82, 0.76, 0.56), vec3(0.93, 0.88, 0.69), r); else if (id == 3) k = mix(vec3(0.28, 0.20, 0.11), vec3(0.46, 0.35, 0.20), h2(vec2(px.x, floor(px.y / 5.0) + c.y))); else if (id == 6) k = vec3(1.0, 0.75, 0.35) * (0.8 + 0.5 * r2); else k = mix(vec3(0.13, 0.29, 0.08), vec3(0.32, 0.54, 0.18), r * r2 * 1.6 + 0.1 * r);
		float dif = max(0.0, dot(n, L)), sh = 1.0; vec3 a = c + n; if (dif > 0.0 && z < 60.0) for (int i = 0; i < 5; i++) { a += L * 1.25; int e = blk(floor(a + 0.5)); if (e != 0 && e != 5) { sh = 0.0; break; } }
		float face = n.y > 0.5 ? 1.0 : abs(n.x) > 0.5 ? 0.72 : 0.84; vec3 l = (NIGHT ? vec3(0.55, 0.68, 1.0) : vec3(1.0)) * (amb * face + (NIGHT ? 0.22 : 0.52) * dif * sh);
		if (NIGHT) { vec4 b = tree(c.xz); if (b.w > 0.5 && blk(b.xyz + vec3(1.0, 1.0, -1.0)) == 6) { float g = length(q - (b.xyz + vec3(1.5, 1.5, -0.5))); l += vec3(1.7, 0.85, 0.30) * exp(-g * 0.62); } } if (id == 6) l = vec3(1.7); col = k * l; col = mix(col, NIGHT ? vec3(0.06, 0.09, 0.18) : vec3(0.72, 0.85, 1.0), 1.0 - exp(-z * z * 0.00034));
	}
	if (wz > 0.0) { vec3 w = o + d * wz; vec2 g = floor(w.xz * 8.0) / 8.0; float r = n2(g * 1.6 + t * 0.6) * 0.6 + 0.4 * n2(g * 4.0 - t * 0.5); vec3 wa = (NIGHT ? vec3(0.04, 0.09, 0.24) : vec3(0.16, 0.38, 0.86)) * (0.75 + 0.5 * r); vec3 rf = sky(vec3(d.x, abs(d.y) + 0.03 * r, d.z), t); wa = mix(wa, rf, 0.25 + 0.35 * pow(1.0 - abs(d.y), 4.0)); col = mix(col, wa, 0.80); col = mix(col, bg, 1.0 - exp(-wz * wz * 0.00034)); }
	if (NIGHT) for (int i = 0; i < 16; i++) { float f = float(i); vec2 g = vec2(h1(f) * 2.0 - 1.0 + 0.10 * sin(t * 0.4 + f), -0.34 + 0.34 * h1(f + 7.0) + 0.03 * sin(t * 0.7 + f * 2.0)); vec2 e = abs(floor((p - g) * 260.0)); col += vec3(0.85, 1.0, 0.35) * (step(max(e.x, e.y), 1.0) + 0.15 * exp(-length(p - g) * 60.0)) * pow(0.5 + 0.5 * sin(t * 1.3 + f * 4.0), 2.0); }
	return NIGHT ? pow(col, vec3(0.86)) * 1.12 : col;
}
#endif

// ---------------------------------------------------------------- 47 Kometenregen
#if SCENE == 47
vec3 scene(vec2 p, float t) {
	vec3 c = mix(vec3(0.16, 0.10, 0.34), vec3(0.010, 0.014, 0.060), smoothstep(-0.25, 0.45, p.y)); float n = fbm(p * 2.2 + 3.0), m = fbm(p * 4.0 - 7.0); c += vec3(0.30, 0.10, 0.42) * smoothstep(0.45, 0.8, n) * 0.55 + vec3(0.05, 0.26, 0.42) * smoothstep(0.48, 0.8, m) * 0.5; c += stars(p, t) * 0.8;
	vec2 dir = normalize(vec2(-0.86, -0.42)), nr = vec2(-dir.y, dir.x);
	for (int i = 0; i < 9; i++) { float f = float(i), big = i < 2 ? 1.0 : 0.30 + 0.35 * h1(f), T = t * (0.045 + 0.10 * h1(f + 2.0) * step(1.5, f)) + h1(f + 5.0), k = floor(T), a = fract(T); vec2 s = vec2(1.15 + 0.5 * h1(k + f * 7.0), 0.62 * h1(k * 3.0 + f) + 0.05) , q = p - s - dir * a * 2.9; float x = -dot(q, dir), y = abs(dot(q, nr)), w = big * (0.004 + 0.045 * max(0.0, x)); vec3 e = mix(vec3(0.45, 0.80, 1.0), vec3(1.0, 0.72, 0.42), step(0.55, h1(f + 11.0))); if (x > 0.0) { float st = 0.65 + 0.7 * n2(vec2(dot(q, nr) * 130.0 / big, x * 5.0 - t * 1.5)); c += e * exp(-y * y / (w * w)) * exp(-x * 3.2 / big) * 0.85 * big * st; c += vec3(1.0) * exp(-y * 260.0 / big) * exp(-x * 11.0 / big) * 0.7; } float r = length(q); c += e * glow(r, 0.011 * big) * 0.9 + vec3(1.0) * exp(-r * 170.0 / big) * 1.4; }
	float h1a = -0.22 + 0.16 * (ridge(p.x * 0.9 + 5.0, 3.0) - 0.62), h2a = -0.33 + 0.12 * (ridge(p.x * 1.3 + 1.0, 8.0) - 0.62); vec3 gl0 = vec3(0.30, 0.22, 0.50); if (p.y < h1a) c = mix(vec3(0.050, 0.040, 0.130), vec3(0.13, 0.10, 0.27), smoothstep(h1a - 0.18, h1a, p.y) * (0.6 + 0.6 * fbm(p * 14.0))); c = mix(c, vec3(0.16, 0.13, 0.32), 0.45 * exp(-abs(p.y - h2a - 0.02) * 22.0)); if (p.y < h2a) c = vec3(0.022, 0.018, 0.065); c = mix(c, vec3(0.010, 0.010, 0.034), pines(p + vec2(0.0, 0.40), 17.0, 3.0)); return aces(c * 1.4);
}
#endif

// ---------------------------------------------------------------- 48 Mond mit aufgehender Erde
#if SCENE == 48
float cr(vec2 x, int N) { float h = 0.0, a = 0.55, f = 0.35; for (int i = 0; i < N; i++) { vec2 g = x * f + float(i) * 7.3, c = floor(g); for (int k = 0; k < 9; k++) { vec2 o = vec2(float(k % 3), float(k / 3)) - 1.0, r = h22(c + o); float R = 0.16 + 0.26 * r.x, d = length(o + 0.2 + 0.6 * r.yx - fract(g)) / R; if (h2(c + o + 3.0) > 0.45) h += a * (d < 1.0 ? (d * d - 0.85) * 0.5 : 0.075 * exp(-(d - 1.0) * 5.0)); } a *= 0.42; f *= 2.3; } return h * 0.5 + 0.22 * n2(x * 0.5) + (N > 2 ? 0.025 * fbm4(x * 5.0) : 0.012); }
vec3 scene(vec2 p, float t) {
	vec3 c = vec3(stars(p, t)) * 0.9; vec2 E = vec2(0.24, 0.155 + 0.012 * sin(t * 0.05)), q = (p - E) / 0.185; float r = length(q); c += vec3(0.12, 0.34, 0.85) * exp(-max(0.0, r - 1.0) * 7.0) * 0.55 * smoothstep(-1.2, 0.9, q.y + q.x * 0.3 + 0.4);
	if (r < 1.0) { vec3 n = vec3(q, sqrt(1.0 - r * r)); vec3 m = n; m.xz = rot(t * 0.02 + 1.0) * m.xz; m.xy = rot(0.35) * m.xy; float la = f3(m * 2.1 + 4.0) + 0.35 * f3(m * 6.0), cl0 = f3(m * vec3(3.0, 5.0, 3.0) + vec3(t * 0.01, 9.0, 0.0)) + 0.35 * f3(m * 11.0); vec3 k = mix(vec3(0.015, 0.09, 0.30), vec3(0.03, 0.22, 0.46), la); k = mix(k, mix(vec3(0.10, 0.27, 0.08), vec3(0.46, 0.36, 0.20), smoothstep(0.75, 0.95, la)), smoothstep(0.70, 0.74, la)); k = mix(k, vec3(0.95), smoothstep(0.80, 0.95, abs(m.y) + 0.10 * la)); k = mix(k, vec3(1.0), smoothstep(0.68, 0.95, cl0) * 0.9); float l = smoothstep(-0.15, 0.55, dot(n, normalize(vec3(0.35, 0.75, 0.45)))); k = k * (0.012 + 1.35 * l) + vec3(0.25, 0.55, 1.0) * pow(1.0 - n.z, 3.0) * l * 0.9; c = mix(c, k, smoothstep(1.0, 0.985, r)); }
	vec3 o = vec3(t * 0.10, 1.55, 0.0), d = vec3(p.x, p.y, 1.15); float hz = -0.050 - 0.085 * p.x * p.x + 0.045 * (ridge(p.x * 0.8 + t * 0.002, 5.0) - 0.62) + 0.004 * fbm(p.xx * 20.0 + t * 0.03); d.y = p.y - hz; float far = exp(-max(0.0, -d.y) * 26.0); d.y -= 0.035; d = normalize(d); if (p.y < hz) { float z = (o.y - 0.42) / -d.y; bool hit = false; for (int i = 0; i < 16; i++) { vec3 s = o + d * z; float g = s.y - cr(s.xz, 2); if (g < 0.002 * z) { hit = true; break; } z += g * (0.6 + 0.9 * min(1.0, z * 0.05)); if (z > 90.0) break; } if (z < 90.0) hit = true;
		if (hit) { vec3 s = o + d * z; float e = 0.006 + 0.0022 * z, h = cr(s.xz, 4); vec3 n = normalize(vec3(h - cr(s.xz + vec2(e, 0.0), 4), e, h - cr(s.xz + vec2(0.0, e), 4))), L = normalize(vec3(0.85, 0.34, 0.25)); float l = max(0.0, dot(n, L)); vec3 k = vec3(0.50, 0.49, 0.47) * (0.75 + 0.5 * fbm4(s.xz * 3.0)); c = k * (l * 1.35 + 0.012) + k * vec3(0.05, 0.10, 0.20) * max(0.0, dot(n, normalize(vec3(0.2, 0.3, 1.0)))); c = mix(c, vec3(0.30, 0.295, 0.28) * (0.55 + 0.9 * fbm(vec2(p.x * 26.0 + t * 0.06, d.y * 90.0))), far * 0.75); } }
	return aces(c * 1.25);
}
#endif

// ---------------------------------------------------------------- 49 Bambuswald
#if SCENE == 49
vec3 scene(vec2 p, float t) {
	vec2 S = vec2(0.10, 0.20); vec3 c = mix(vec3(0.80, 0.98, 0.62), vec3(0.36, 0.72, 0.40), smoothstep(0.0, 0.75, length(p - S))); c += vec3(0.9, 0.9, 0.5) * exp(-length(p - S) * 4.0) * 0.5;
	for (int l = 0; l < 6; l++) {
		float f = float(l), z = f / 5.0, N = mix(13.0, 3.1, z), bw = mix(0.15, 0.13, z); vec3 fo = mix(vec3(0.62, 0.86, 0.52), vec3(0.030, 0.105, 0.045), pow(z, 0.8)); float sw = 0.010 * (0.3 + z) * sin(t * 0.6 + f * 1.3) * (p.y + 0.5); float X = (p.x + sw + 0.03 * sin(t * 0.05) * z) * N + f * 3.7, i = floor(X); vec2 r = h22(vec2(i, f)); float x = fract(X) - 0.5 - (r.x - 0.5) * 0.55 - (r.y - 0.5) * 0.14 * p.y; float w = bw * (0.75 + 0.5 * r.y);
		if (h2(vec2(i, f + 9.0)) > 0.12 && abs(x) < w) { float u = x / w, y = p.y * mix(8.0, 3.2, z) + r.x * 5.0, k = fract(y), nd = smoothstep(0.035, 0.0, min(k, 1.0 - k)); vec3 b = mix(vec3(0.22, 0.50, 0.14), vec3(0.62, 0.80, 0.26), clamp(0.55 - u * 0.75 + 0.18 * n2(vec2(u * 4.0, y * 2.0)), 0.0, 1.0)); b *= 1.0 - 0.55 * u * u; b = mix(b, vec3(0.80, 0.86, 0.60), nd * 0.55); b *= 1.0 - 0.35 * smoothstep(0.10, 0.03, k) * (1.0 - nd); c = mix(c, mix(b, fo, 0.62 * (1.0 - z) + 0.10 + 0.32 * smoothstep(0.6, 1.0, z)), smoothstep(1.0, 0.92, abs(u))); }
		for (int j = 0; j < 7; j++) { float g = float(j); vec2 q = p - vec2((floor((p.x + sw) * N * 0.5) + 0.5) / N * 2.0, 0.0); float id = floor((p.x + sw) * N * 0.5) + f * 31.0 + g * 7.0; vec2 a = vec2(fract((p.x + sw) * N * 0.5) - 0.5, p.y * N * 0.5) - vec2((h1(id) - 0.5) * 0.5, (h1(id + 3.0) * 1.1 - 0.40) * N * 0.5); float an = -0.4 - 0.9 * h1(id + 5.0) + (h1(id + 6.0) < 0.5 ? 0.0 : -1.3) + 0.12 * sin(t * 1.1 + id); a = rot(an) * a; float L = 0.42, u = a.x / L + 0.5; if (u > 0.0 && u < 1.0) { float h = 0.050 * sin(PI * pow(u, 0.7)); float e = smoothstep(h, h * 0.75, abs(a.y)); vec3 le = mix(vec3(0.24, 0.58, 0.14), vec3(0.66, 0.88, 0.28), h1(id + 8.0)) * (a.y > 0.0 ? 1.08 : 0.85); c = mix(c, mix(le, fo, 0.60 * (1.0 - z) + 0.45 * smoothstep(0.7, 1.0, z)), e); } }
		if (l < 5) c = mix(c, vec3(0.88, 1.0, 0.72), 0.10);
	}
	vec2 v = p - vec2(0.24, 0.62); float a = atan(v.x, -v.y), ry = smoothstep(0.42, 0.85, n2(vec2(a * 9.0 + t * 0.03, 1.0)) * 0.7 + 0.3 * n2(vec2(a * 23.0 - t * 0.05, 4.0))); c += vec3(0.95, 1.0, 0.60) * ry * exp(-length(v) * 1.5) * 0.55; for (int i = 0; i < 10; i++) { float f = float(i), T = t * (0.05 + 0.03 * h1(f)) + h1(f + 3.0); vec2 q = p - vec2(h1(f + floor(T)) * 1.9 - 0.95 + 0.06 * sin(T * 21.0 + f), 0.6 - fract(T) * 1.2); q = rot(T * 13.0 + f) * q; float e = length(q / vec2(0.016, 0.0036 + 0.003 * abs(sin(T * 17.0)))); c = mix(c, vec3(0.70, 0.86, 0.28), smoothstep(1.1, 0.8, e)); }
	return clamp(c * 0.95, 0.0, 1.0);
}
#endif

// ---------------------------------------------------------------- 50 Feuerwand
#if SCENE == 50
vec3 scene(vec2 p, float t) {
	float y = p.y + 0.5; vec2 q = vec2(p.x * 2.4, y * 1.25 - t * 0.62); float w1 = fbm(q + vec2(0.0, -t * 0.2)), w2 = fbm(q * 1.6 + vec2(w1 * 1.3, -t * 0.45)); float n = fbm(vec2(q.x * 1.3 + w2 * 0.9, q.y * 1.5 + w1 * 0.8)); float h = n * 1.55 - y * 1.02 + 0.10 + 0.14 * sin(p.x * 3.0 + t * 0.3) * n2(vec2(p.x * 3.0, t * 0.5)); float a = clamp(h * 1.55, 0.0, 1.3);
	vec3 c = vec3(0.030, 0.008, 0.012); c = mix(c, vec3(0.42, 0.03, 0.01), smoothstep(0.05, 0.35, a)); c = mix(c, vec3(1.0, 0.27, 0.02), smoothstep(0.26, 0.60, a)); c = mix(c, vec3(1.0, 0.66, 0.12), smoothstep(0.52, 0.86, a)); c = mix(c, vec3(1.0, 0.95, 0.66), smoothstep(0.82, 1.22, a)); c += vec3(0.55, 0.13, 0.02) * exp(-y * 2.2) * 0.35;
	for (int i = 0; i < 46; i++) { float f = float(i), T = t * (0.13 + 0.17 * h1(f)) + h1(f + 4.0), k = fract(T), x = (h1(f + floor(T) * 3.0) * 2.0 - 1.0) + 0.10 * sin(k * 7.0 + f) * k; vec2 e = p - vec2(x, k * 1.15 - 0.55); float r = 0.0011 + 0.0022 * h1(f + 8.0); c += vec3(1.0, 0.50, 0.12) * (glow(length(e * vec2(1.0, 0.7)), r) * 1.5) * (1.0 - k) * (0.6 + 0.4 * sin(t * 9.0 + f * 5.0)); } return c;
}
#endif

// ---------------------------------------------------------------- 51 Kaleidoskop
#if SCENE == 51
vec3 scene(vec2 p, float t) {
	float r = length(p), a = atan(p.y, p.x) + t * 0.03, N = 12.0, s = TAU / N; a = abs(mod(a, s) - s * 0.5); vec2 q = r * vec2(cos(a), sin(a)); vec3 c = vec3(0.0); vec2 z = q * 2.6 + vec2(0.30 * sin(t * 0.11), 0.22 * cos(t * 0.14)); float k = 1.0;
	for (int i = 0; i < 5; i++) { float f = float(i); z = abs(z) - vec2(0.52 + 0.10 * sin(t * 0.13 + f), 0.30 + 0.08 * cos(t * 0.17)); z = rot(0.62 + 0.10 * sin(t * 0.07 + f)) * z; z *= 1.32; k *= 1.32; float d = abs(min(abs(z.x), abs(z.y))) / k, e = abs(length(z) - 0.42) / k; vec3 h = 0.52 + 0.48 * cos(TAU * (f * 0.13 + r * 0.55 - t * 0.035 + vec3(0.0, 0.33, 0.67))); c += h * (0.0042 / (d + 0.0032) + 0.0050 / (e + 0.0040)) * 0.34; c += h * smoothstep(0.30, 0.0, length(z) - 0.10) * 0.13; }
	c *= 0.75 + 0.35 * sin(r * 14.0 - t * 0.8); c += vec3(1.0, 0.85, 0.7) * exp(-r * 13.0) * 0.8; c = mix(vec3(0.030, 0.012, 0.070), c, 0.94); return aces(c * 0.92);
}
#endif

// ---------------------------------------------------------------- 52 Regen auf dem Teich
#if SCENE == 52
vec2 rip(vec2 x, float t) { vec2 g = vec2(0.0); for (int l = 0; l < 3; l++) { float sc = 1.1 + 0.75 * float(l); vec2 u = x * sc + float(l) * 13.7, c = floor(u); for (int j = -1; j <= 1; j++) for (int i = -1; i <= 1; i++) { vec2 o = c + vec2(float(i), float(j)); float T = t * 0.42 + h2(o + 3.0 + float(l)), k = floor(T), a = T - k; vec2 q = u - o - 0.15 - 0.7 * h22(o + k * 7.0); float d = length(q), R = a * 1.35, w = d - R; g += q / max(d, 0.02) * sin(w * 42.0) * exp(-w * w * 120.0) * (1.0 - a) * (1.0 - a) * smoothstep(0.0, 0.05, a); } } return g; }
vec3 scene(vec2 p, float t) {
	float z = 1.0 / (0.92 - p.y * 0.85); vec2 x = vec2(p.x * z * 3.2, (z - 1.0) * 7.0 + t * 0.03); vec2 g = rip(x, t) * 0.55 / z + 0.05 * (vec2(n2(x * 2.0 + t * 0.4), n2(x * 2.0 - t * 0.35 + 7.0)) - 0.5); vec2 r = vec2(p.x + g.x * 0.42, p.y * 0.8 + 0.12 + g.y * 0.55); vec3 c = mix(vec3(0.035, 0.12, 0.15), vec3(0.30, 0.52, 0.56), smoothstep(-0.45, 0.65, r.y)); float br = fbm(r * vec2(3.0, 2.2) + 5.0); c = mix(c, vec3(0.030, 0.085, 0.070), smoothstep(0.47, 0.63, br) * 0.85); vec2 M = r - vec2(-0.32, 0.30); c += vec3(1.0, 0.88, 0.62) * (exp(-dot(M, M) * 26.0) * 0.75 + exp(-dot(M, M) * 4.0) * 0.22); c += vec3(0.75, 0.95, 1.0) * pow(max(0.0, g.y * 2.4 + 0.02), 1.3) * 0.75;
	for (int i = 0; i < 9; i++) { float f = float(i); vec2 o = vec2(f == 0.0 ? -1.15 : f == 1.0 ? 1.35 : f == 2.0 ? 0.15 : (h1(f) - 0.5) * 6.4, f < 3.0 ? 0.15 + f * 0.75 : 0.2 + h1(f + 3.0) * 5.5) , q = x - o - g * 0.3 - 0.03 * sin(t * 0.3 + f); q.y *= 1.0; float R = 0.44 + 0.24 * h1(f + 5.0), a = atan(q.y, q.x) + f * 2.0, d = length(q) / R; float cut = smoothstep(0.16, 0.10, abs(mod(a, TAU) - PI) * d); float e = smoothstep(1.0, 0.965, d + 0.012 * sin(a * 13.0)) * (1.0 - cut); vec2 sh = q - vec2(-0.05, -0.09); c *= 1.0 - 0.45 * smoothstep(1.12, 0.85, length(sh) / R) * (1.0 - e); if (e > 0.0) { vec3 k = mix(vec3(0.10, 0.30, 0.11), vec3(0.32, 0.56, 0.20), 0.35 + 0.65 * n2(vec2(a * 3.0, d * 3.0))) * (0.75 + 0.35 * d); k += vec3(0.20, 0.26, 0.10) * smoothstep(0.10, 0.0, abs(fract(a * 9.0 / TAU * 2.0) - 0.5) * d) * 0.5; k = mix(k, vec3(0.42, 0.22, 0.18), smoothstep(0.90, 1.0, d) * 0.5); vec2 dr = fract(q * 7.0 + f) - 0.5; k += vec3(0.55, 0.65, 0.6) * smoothstep(0.13, 0.05, length(dr - 0.2 * (h22(floor(q * 7.0 + f)) - 0.5))) * step(0.72, h2(floor(q * 7.0 + f) + 5.0)); c = mix(c, k, e); }
		if (i == 0 || i == 1 || i == 4 || i == 6) { vec2 fl = x - o - vec2(0.10, 0.20); fl.y *= 1.15; float fd = length(fl), fa = atan(fl.y, fl.x); for (int l = 0; l < 3; l++) { float L = float(l), w = (0.36 - 0.095 * L), pe = abs(cos(fa * 4.0 + L * 0.8)), b = w * (0.50 + 0.50 * pow(pe, 0.7)); float m = smoothstep(b, b * 0.93, fd); vec3 k = mix(vec3(0.94, 0.36, 0.62), vec3(1.0, 0.88, 0.95), clamp(fd / w * 0.55 + 0.2 * L + 0.15 * pe, 0.0, 1.0)); k *= 0.72 + 0.28 * smoothstep(0.0, 0.7, pe); c = mix(c, k, m); } c = mix(c, vec3(1.0, 0.80, 0.25) * (0.8 + 0.4 * h2(floor(fl * 90.0))), smoothstep(0.070, 0.055, fd)); } }
	vec2 u = vec2(p.x * 46.0 + p.y * 3.0, p.y * 2.2 + t * 3.8); float ra = step(0.955, h2(vec2(floor(u.x), floor(u.y + 9.0 * h1(floor(u.x)))))) * smoothstep(0.42, 0.0, abs(fract(u.x) - 0.5)) * smoothstep(0.0, 0.5, fract(u.y + 9.0 * h1(floor(u.x)))); c += vec3(0.6, 0.75, 0.8) * ra * 0.16; return aces(c * 1.25);
}
#endif

// ---------------------------------------------------------------- 53 Sternspuren ueber der Kapelle
#if SCENE == 53
vec3 scene(vec2 p, float t) {
	vec2 P = vec2(0.12, 0.10), q = p - P; float r = length(q), a = atan(q.y, q.x); vec3 c = mix(vec3(0.10, 0.20, 0.36), vec3(0.012, 0.030, 0.095), smoothstep(-0.30, 0.45, p.y)); c += vec3(0.75, 0.36, 0.14) * exp(-max(0.0, p.y + 0.30) * 8.0) * 0.30;
	for (int l = 0; l < 2; l++) { float R = r * (150.0 + 90.0 * float(l)), i = floor(R); for (int k = 0; k < 2; k++) { float id = i * 2.0 + float(k) + float(l) * 991.0, h = h1(id), le = 0.35 + 1.1 * h1(id + 3.0), an = mod(a - t * 0.035 - h * TAU, TAU); float on = step(0.42, h1(id + 7.0)) * step(an, le) * (0.25 + 0.75 * an / le); float br = pow(h1(id + 9.0), 3.0) * 1.5 + 0.16; vec3 e = mix(vec3(0.62, 0.78, 1.0), vec3(1.0, 0.80, 0.55), h1(id + 11.0)); c += e * on * br * smoothstep(0.5, 0.08, abs(fract(R) - 0.5)) * smoothstep(-0.32, 0.0, p.y); } } c += vec3(0.8, 0.9, 1.0) * exp(-r * 200.0);
	float h = -0.27 + 0.05 * sin(p.x * 2.3 + 0.6) + 0.012 * fbm(p.xx * 9.0); float m = -0.20 + 0.15 * (ridge(p.x * 0.8 + 2.0, 6.0) - 0.62); if (p.y < m) c = mix(vec3(0.035, 0.060, 0.115), vec3(0.070, 0.10, 0.17), fbm(p * 11.0)); if (p.y < h) c = vec3(0.012, 0.020, 0.026) + vec3(0.020, 0.030, 0.022) * n2(vec2(p.x * 180.0, p.y * 60.0)) * smoothstep(h - 0.10, h, p.y);
	c = mix(c, vec3(0.008, 0.014, 0.024), pines(vec2(p.x - 0.10, p.y - h + 0.02 + 0.16 * smoothstep(0.50, 0.26, p.x)), 13.0, 5.0)); c = mix(c, vec3(0.008, 0.014, 0.024), pines(vec2(p.x, p.y - h + 0.02 + 0.16 * smoothstep(-0.70, -0.46, p.x)), 15.0, 2.0));
	vec2 b = p - vec2(-0.20, -0.262); vec3 W = vec3(0.13, 0.12, 0.13) + vec3(0.02, 0.015, 0.0) * step(0.5, fract(b.y * 60.0)); float roof = 0.088 - abs(b.x - 0.035) * 0.95; if (b.x > -0.055 && b.x < 0.125 && b.y > -0.03 && b.y < 0.055) c = W * 0.9; if (b.y > 0.050 && b.y < roof + 0.045 && abs(b.x - 0.035) < 0.105) c = vec3(0.055, 0.050, 0.075); if (abs(b.x + 0.062) < 0.027 && b.y > -0.03 && b.y < 0.135) c = W * 1.15; if (b.y >= 0.135 && b.y < 0.215 && abs(b.x + 0.062) < 0.033 * (0.215 - b.y) / 0.08) c = vec3(0.055, 0.050, 0.075); vec2 x = b - vec2(-0.062, 0.228); if ((abs(x.x) < 0.0014 && abs(x.y) < 0.016) || (abs(x.y - 0.004) < 0.0014 && abs(x.x) < 0.008)) c = vec3(0.10);
	for (int i = 0; i < 4; i++) { float f = float(i); vec2 w = b - (i < 3 ? vec2(-0.005 + f * 0.042, 0.018) : vec2(-0.062, 0.092)); w.y -= 0.0; float d = max(abs(w.x) - 0.0085, abs(w.y) - 0.013); d = w.y > 0.013 ? length(w - vec2(0.0, 0.013)) - 0.0085 : d; if (d < 0.0) c = vec3(1.0, 0.72, 0.32) * (1.25 - 0.4 * step(abs(w.x), 0.0012)); c += vec3(1.0, 0.55, 0.20) * exp(-max(0.0, d) * 42.0) * 0.17; } return aces(c * 1.55);
}
#endif

// ---------------------------------------------------------------- 54 Fliegende Drachen aus Papier ueber Huegeln (Scherenschnitt)
#if SCENE == 54
vec3 scene(vec2 p, float t) {
	vec3 c = mix(vec3(1.0, 0.80, 0.62), vec3(0.98, 0.52, 0.50), smoothstep(-0.1, 0.5, p.y)); vec2 S = p - vec2(0.18, 0.13); for (int i = 3; i >= 0; i--) { float R = 0.13 + 0.075 * float(i), d = length(S) - R; c *= 1.0 - 0.10 * exp(-max(0.0, length(S + vec2(0.0, 0.010)) - R) * 60.0) * step(0.0, d); c = mix(c, mix(vec3(1.0, 0.95, 0.78), vec3(1.0, 0.70, 0.52), float(i) / 3.4), smoothstep(0.0015, -0.0015, d)); }
	for (int l = 0; l < 7; l++) { float f = float(l), z = f / 6.0, x = p.x * (0.8 + 0.25 * f) + t * (0.004 + 0.007 * f) + f * 5.3; float h = l < 4 ? 0.10 - 0.085 * f + 0.20 * (ridge(x * 0.55, f + 2.0) - 0.62) : 0.02 - 0.085 * f + 0.045 * sin(x * 2.1) + 0.025 * sin(x * 4.7 + 1.0); vec3 k = l < 4 ? mix(vec3(0.96, 0.55, 0.52), vec3(0.48, 0.24, 0.46), z * 1.6) : mix(vec3(0.34, 0.18, 0.42), vec3(0.09, 0.07, 0.22), (z - 0.55) * 2.4); float tr = l > 4 ? pines(vec2(x * 0.42, p.y - h + 0.01), 9.0 + 2.0 * float(6 - l), f) : 0.0; float s2 = l > 4 ? pines(vec2(x * 0.42, p.y - h - 0.004), 9.0 + 2.0 * float(6 - l), f) : 0.0; float m = max(tr, smoothstep(0.0012, -0.0012, p.y - h)); c *= 1.0 - 0.32 * exp(-max(0.0, p.y - h) * 38.0) * (1.0 - m); c *= 1.0 - 0.22 * s2 * (1.0 - m); k *= 0.93 + 0.12 * n2(p * 260.0) + 0.10 * smoothstep(h - 0.02, h, p.y); c = mix(c, k, m);
		if (l == 1 || l == 3) for (int j = 0; j < 3; j++) { float g = float(j) + f * 3.0, X = mod(h1(g) * 2.6 + t * (0.010 + 0.004 * f), 2.6) - 1.3; vec2 q = p - vec2(X, 0.20 + 0.17 * h1(g + 4.0)); float sc = 0.7 + 0.5 * h1(g + 6.0); q /= sc; float d = min(min(length(q) - 0.036, length(q - vec2(0.043, -0.008)) - 0.026), length(q + vec2(0.045, 0.008)) - 0.026); d = max(min(d, max(abs(q.x) - 0.068, abs(q.y + 0.022) - 0.012)), -q.y - 0.034); vec2 qs = q + vec2(0.0, 0.009); float ds = max(min(min(length(qs) - 0.036, length(qs - vec2(0.043, -0.008)) - 0.026), length(qs + vec2(0.045, 0.008)) - 0.026), -qs.y - 0.034); c *= 1.0 - 0.18 * smoothstep(0.012, -0.004, ds); c = mix(c, vec3(1.0, 0.95, 0.92) * (0.96 + 0.05 * n2(p * 260.0)), smoothstep(0.0015, -0.0015, d)); } }
	for (int i = 0; i < 5; i++) { float f = float(i), X = mod(t * 0.030 + f * 0.13, 2.4) - 1.2; vec2 q = p - vec2(X - 0.05 * abs(f - 2.0), 0.24 + 0.035 * (f - 2.0) * (mod(f, 2.0) * 2.0 - 1.0) + 0.008 * sin(t + f)); float w = 0.30 + 0.30 * sin(t * 3.0 + f), ax = abs(q.x); float y = ax * w - ax * ax * 9.0; float e = smoothstep(0.0040, 0.0025, abs(q.y - y) + ax * 0.06) * step(ax, 0.045); c = mix(c, vec3(0.30, 0.12, 0.28), e); } return c;
}
#endif

// ---------------------------------------------------------------- 55 Leuchtpilz-Wald
#if SCENE == 55
vec3 scene(vec2 p, float t) {
	vec3 c = mix(vec3(0.05, 0.16, 0.24), vec3(0.012, 0.025, 0.075), smoothstep(-0.3, 0.5, p.y)); c += vec3(0.10, 0.32, 0.40) * exp(-length((p - vec2(0.05, -0.02)) * vec2(0.9, 1.6)) * 3.0) * 0.9; float n = fbm(p * 2.5 + vec2(t * 0.02, 0.0)); c += vec3(0.05, 0.14, 0.20) * n;
	for (int l = 0; l < 4; l++) { float f = float(l), N = 7.0 - 1.4 * f, X = p.x * N + f * 4.4 + 0.05 * sin(t * 0.05), i = floor(X); vec2 r = h22(vec2(i, f + 2.0)); float x = fract(X) - 0.5 - (r.x - 0.5) * 0.5 + 0.10 * (n2(vec2(p.y * 3.0 + i, f)) - 0.5), w = 0.10 + 0.09 * r.y + 0.12 * smoothstep(-0.12, -0.42, p.y); vec3 k = mix(vec3(0.055, 0.14, 0.20), vec3(0.008, 0.016, 0.035), (f + 0.4) / 3.4); float e = smoothstep(w, w * 0.94, abs(x)); k *= 0.7 + 0.6 * fbm4(vec2(x * 16.0, p.y * 5.0 + i)); k += vec3(0.05, 0.22, 0.28) * smoothstep(w * 0.55, w, abs(x)) * (1.0 - f * 0.22); c = mix(c, k, e); c = mix(c, vec3(0.06, 0.18, 0.24), 0.16 * (1.0 - f * 0.2) * smoothstep(0.2, -0.4, p.y)); }
	float g = -0.30 + 0.035 * sin(p.x * 3.1 + 1.0) + 0.02 * n2(p.xx * 9.0); if (p.y < g) c = mix(vec3(0.020, 0.070, 0.065), vec3(0.006, 0.016, 0.022), smoothstep(g, g - 0.20, p.y)) * (0.6 + 0.8 * fbm(p * 26.0));
	for (int i = 0; i < 15; i++) { float f = float(i), z = f / 14.0; vec2 b = vec2(i == 14 ? -0.42 : i == 13 ? 0.52 : i == 12 ? -0.70 : mod(f * 0.377, 1.7) - 0.85, -0.27 - 0.15 * z - 0.01 * h1(f)); float s = (0.05 + 0.05 * h1(f + 2.0)) * (0.6 + 1.0 * z) * (i > 11 ? 1.9 : 1.0), H = s * (1.5 + 0.9 * h1(f + 4.0)); vec3 e = i % 4 == 0 ? vec3(0.70, 0.30, 1.0) : i % 4 == 1 ? vec3(0.15, 0.85, 1.0) : i % 4 == 2 ? vec3(0.25, 1.0, 0.62) : vec3(1.0, 0.42, 0.75); float pu = 0.80 + 0.20 * sin(t * 1.1 + f * 1.9); vec2 q = p - b; q.x -= 0.10 * s * sin(t * 0.5 + f) * clamp(q.y / H, 0.0, 1.3) + 0.12 * s * sin(q.y / H * 3.0 + f); vec2 k = q - vec2(0.0, H); c += e * exp(-length(k / vec2(1.3, 1.0)) / s * 1.5) * 0.30 * pu; c += e * exp(-length(q * vec2(0.6, 2.6)) / s * 2.0) * 0.22 * pu;
		float sw = s * (0.13 + 0.07 * smoothstep(H * 0.5, 0.0, q.y)); if (q.y > 0.0 && q.y < H + 0.1 * s && abs(q.x) < sw) c = mix(vec3(0.30, 0.42, 0.46), vec3(0.85, 0.95, 0.95), 0.5 - 0.45 * q.x / sw) * (0.20 + 0.75 * smoothstep(0.0, H, q.y)) * mix(vec3(1.0), e, 0.45); float cy = k.y / (s * 0.78), cx = k.x / s, dome = cx * cx + cy * cy; float un = -0.20 * (1.0 - cx * cx); if (abs(cx) < 1.0 && cy > un && cy < 0.10 && dome < 1.02) c = e * (0.55 + 0.5 * step(0.5, fract(cx * 9.0 / (1.2 - 0.6 * abs(cx))))) * pu * 0.95; if (cy > 0.10 * (1.0 - cx * cx) * 0.0 + 0.02 && dome < 1.0) { vec3 co = e * (0.30 + 0.55 * cy + 0.30 * (1.0 - dome)) * pu + vec3(0.9) * pow(max(0.0, 1.0 - length(vec2(cx + 0.35, cy - 0.60)) * 2.2), 2.0) * 0.6; for (int j = 0; j < 5; j++) { float jf = float(j); vec2 sp = vec2(-0.66 + jf * 0.33, 0.34 + 0.38 * h1(f * 3.0 + jf)); co += (vec3(0.8) + e * 0.4) * smoothstep(0.13, 0.08, length((vec2(cx, cy) - sp) * vec2(1.0, 1.25))) * 0.65; } c = co; } }
	for (int i = 0; i < 40; i++) { float f = float(i), T = t * (0.02 + 0.03 * h1(f)) + h1(f + 5.0); vec2 q = p - vec2((h1(f + 1.0) * 2.0 - 1.0) + 0.06 * sin(T * 19.0 + f), fract(T) * 1.1 - 0.5); c += mix(vec3(0.3, 1.0, 0.9), vec3(0.8, 0.6, 1.0), h1(f + 9.0)) * glow(length(q), 0.0011 + 0.0016 * h1(f + 7.0)) * sin(fract(T) * PI) * (0.6 + 0.4 * sin(t * 2.0 + f * 3.0)); } return aces(c * 1.35);
}
#endif

// ---------------------------------------------------------------- 56 Regenbogen nach dem Regen
#if SCENE == 56
vec3 scene(vec2 p, float t) {
	vec3 c = mix(vec3(0.74, 0.86, 0.94), vec3(0.22, 0.44, 0.76), smoothstep(-0.12, 0.5, p.y)); vec2 u = vec2(p.x * 1.5 + t * 0.012, p.y * 3.4 + 0.4); float n = fbm(u), m = fbm(u + vec2(-0.12, 0.16)), cv = smoothstep(0.40, 0.66, n + 0.18 * smoothstep(0.1, 0.5, p.x + 0.2)); vec3 cl0 = mix(vec3(0.42, 0.48, 0.58), vec3(1.05, 1.02, 0.98), clamp(0.55 + (n - m) * 4.2, 0.0, 1.0)); c = mix(c, cl0, cv * 0.92 * smoothstep(-0.10, 0.10, p.y)); vec2 q = p - vec2(0.12, -0.52); float r = length(q); for (int i = 0; i < 2; i++) { float b = i == 0 ? (r - 0.700) / 0.075 : (0.90 - r) / 0.085; if (b > -0.4 && b < 1.4) { vec3 k = clamp(1.55 - abs(vec3(b) - vec3(0.98, 0.52, 0.10)) * vec3(3.0, 3.4, 3.4), 0.0, 1.0); c += k * smoothstep(-0.25, 0.15, b) * smoothstep(1.3, 0.9, b) * (i == 0 ? 0.42 : 0.12) * smoothstep(-0.14, 0.05, p.y); } } c += vec3(0.10) * smoothstep(0.71, 0.55, r) * smoothstep(-0.1, 0.1, p.y);
	for (int l = 0; l < 6; l++) { float f = float(l), x = p.x * (1.0 + 0.25 * f) + f * 3.1, h = -0.045 - 0.062 * f + (0.055 - 0.004 * f) * sin(x * (1.7 + 0.2 * f)) + 0.018 * sin(x * 4.3 + f); if (p.y > h + 0.10) continue; float z = f / 5.0; vec2 g = vec2(x * 6.0, (p.y - h) * 30.0); vec3 k = mix(vec3(0.44, 0.63, 0.56), vec3(0.24, 0.52, 0.12), z); float lt = 0.70 + 0.42 * smoothstep(-0.6, 0.6, cos(x * (1.7 + 0.2 * f)) + 0.4 * (fbm4(vec2(x * 2.0 + t * 0.05, f)) - 0.5)); k *= lt * (0.86 + 0.28 * n2(g * vec2(6.0, 2.0) * (1.0 + z))); k = mix(k, vec3(0.93, 0.80, 0.26), smoothstep(0.55, 0.68, n2(vec2(x * 2.2, (p.y - h) * 9.0) + f * 9.0)) * 0.55 * step(1.5, f) * step(f, 3.5)); if (p.y < h) c = k; float T = pines(vec2(x * 0.5, p.y - h + 0.006 + 0.13 * smoothstep(0.66, 0.46, n2(vec2(x * 1.9, f * 7.0)))), 26.0 - 2.5 * f, f + 4.0); if (l < 5) c = mix(c, mix(vec3(0.24, 0.42, 0.38), vec3(0.070, 0.20, 0.080), z * 1.2) * (0.8 + 0.4 * n2(p * 220.0)), T);
		if (l == 3) { for (int j = 0; j < 9; j++) { float a = float(j), X = -0.62 + 0.028 * a + 0.05 * h1(a) + 0.35 * step(4.5, a), xh = X * 1.75 + 9.3, y = -0.045 - 0.186 + 0.043 * sin(xh * 2.3) + 0.018 * sin(xh * 4.3 + 3.0); vec2 s = p - vec2(X, y - 0.006 - 0.028 * h1(a + 3.0)); float d = length(s / vec2(0.0105, 0.0070)); c = mix(c, vec3(0.98, 0.97, 0.93) * (0.78 + 0.25 * smoothstep(-0.006, 0.006, s.y)), smoothstep(1.05, 0.85, d)); vec2 hd = s - vec2(0.0105, 0.0010); c = mix(c, vec3(0.13, 0.11, 0.11), smoothstep(1.1, 0.8, length(hd / vec2(0.0042, 0.0038)))); if (abs(abs(s.x) - 0.005) < 0.0010 && s.y < -0.005 && s.y > -0.0125) c = vec3(0.13, 0.11, 0.11); } } }
	if (p.y < -0.30) for (int i = 0; i < 60; i++) { float f = float(i); vec2 b = vec2(h1(f) * 2.0 - 1.0, -0.50 + 0.17 * h1(f + 3.0)); float s = 0.010 + 0.012 * (1.0 - (b.y + 0.5) / 0.17), sw = 0.004 * sin(t * 1.2 + f + b.x * 4.0); vec2 q2 = p - b - vec2(sw, 0.0); if (abs(q2.x + sw * 0.5) < 0.0011 && q2.y < 0.0 && q2.y > -0.07) c = vec3(0.13, 0.34, 0.08); float an = atan(q2.y, q2.x), d = length(q2 * vec2(1.0, 1.25)) / s; vec3 k = i % 3 == 0 ? vec3(1.0, 0.98, 0.95) : i % 3 == 1 ? vec3(0.96, 0.32, 0.34) : vec3(0.72, 0.52, 0.96); if (d < 0.62 + 0.38 * abs(cos(an * 3.0 + f))) c = k * (0.75 + 0.25 * d); if (d < 0.27) c = vec3(1.0, 0.80, 0.20); }
	return clamp(c, 0.0, 1.0);
}
#endif

/** Info = Zeit in Sekunden, Breite, Hoehe. Zeile 0 ist oben. */
void main() {
	vec2 u = gl_FragCoord.xy / Info.yz, q = u - 0.5;
	vec3 c = scene(vec2(q.x * Info.y / Info.z, -q.y), Info.x);
	c *= 1.0 - 0.55 * dot(q, q);
	c += (h2(gl_FragCoord.xy + fract(Info.x) * 91.7) - 0.5) / 200.0;
	fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
