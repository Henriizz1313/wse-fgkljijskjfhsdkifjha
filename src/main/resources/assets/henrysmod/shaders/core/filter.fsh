#version 330

// HENRIIZZ Farbfilter: Saettigung, Kontrast, Farbstimmung fuer Schatten und Lichter, Vignette.
uniform sampler2D InSampler;
layout(std140) uniform FilterInfo {
	vec4 Uv;     // Ausschnitt: Skalierung, Verschiebung
	vec4 Base;   // Saettigung, Kontrast, Helligkeit, Staerke
	vec4 Dark;   // Schattenfarbe (0.5 = neutral), Anteil
	vec4 Bright; // Lichterfarbe (0.5 = neutral), Anteil
	vec4 Look;   // Vignette, Ausbleichen, Zweifarbigkeit, Teilung (0..1, links Original)
	vec4 Mul;    // Waerme
};
in vec2 texCoord;
out vec4 fragColor;

void main() {
	vec3 o = texture(InSampler, texCoord * Uv.xy + Uv.zw).rgb;
	vec3 c = o * Mul.rgb * Base.z;
	float l = dot(c, vec3(0.299, 0.587, 0.114));
	c = mix(vec3(l), c, Base.x);
	c = (c - 0.5) * Base.y + 0.5;
	l = clamp(dot(c, vec3(0.299, 0.587, 0.114)), 0.0, 1.0);
	float k = l * l * (3.0 - 2.0 * l);
	c *= mix(vec3(1.0), Dark.rgb * 2.0, Dark.a * (1.0 - k));
	c *= mix(vec3(1.0), Bright.rgb * 2.0, Bright.a * k);
	c = mix(c, mix(Dark.rgb, Bright.rgb, k) * 1.25, Look.z);
	c = mix(c, c * 0.80 + 0.13, Look.y);
	vec2 p = texCoord - 0.5;
	c *= 1.0 - Look.x * smoothstep(0.12, 0.62, dot(p, p) * 1.6);
	c = mix(o, clamp(c, 0.0, 1.0), Base.w);
	if (Look.w > 0.0 && texCoord.x < Look.w) c = o;
	fragColor = vec4(c, 1.0);
}
