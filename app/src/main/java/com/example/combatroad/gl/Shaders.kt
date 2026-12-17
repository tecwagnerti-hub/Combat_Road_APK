package com.example.combatroad.gl

object Shaders {

    const val LIT_VERTEX = """#version 300 es
precision highp float;

layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aTexCoord;
layout(location = 3) in vec4 aColor;

uniform mat4 uMvpMatrix;
uniform mat4 uModelMatrix;
uniform mat3 uNormalMatrix;
uniform vec2 uUvScale;

out vec3 vWorldPos;
out vec3 vWorldNormal;
out vec2 vTexCoord;
out vec4 vVertexColor;

void main() {
    vec4 worldPos = uModelMatrix * vec4(aPosition, 1.0);
    vWorldPos = worldPos.xyz;
    vWorldNormal = normalize(uNormalMatrix * aNormal);
    vTexCoord = aTexCoord * uUvScale;
    vVertexColor = aColor;
    gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
}
"""

    const val LIT_FRAGMENT = """#version 300 es
precision mediump float;

in vec3 vWorldPos;
in vec3 vWorldNormal;
in vec2 vTexCoord;
in vec4 vVertexColor;

uniform sampler2D uTexture;
uniform int uUseTexture;
uniform int uUseVertexColor;

uniform vec4 uBaseColor;
uniform vec3 uEmissiveColor;
uniform float uRoughness;
uniform float uMetalness;
uniform float uHitFlash;
uniform float uOpacity;

uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform vec3 uHemiSkyColor;
uniform vec3 uHemiGroundColor;
uniform float uAmbientIntensity;

uniform vec3 uCameraPos;
uniform vec3 uFogColor;
uniform float uFogNear;
uniform float uFogFar;
uniform float uFogExpDensity;

uniform vec3 uHeadlightPos;
uniform vec3 uHeadlightDir;
uniform float uHeadlightStrength;

out vec4 fragColor;

void main() {
    vec4 tex = (uUseTexture == 1) ? texture(uTexture, vTexCoord) : vec4(1.0);
    vec4 base = uBaseColor * tex;
    if (uUseVertexColor == 1) {
        base *= vVertexColor;
    }
    float alpha = base.a * uOpacity;
    if (alpha < 0.02) discard;

    vec3 N = normalize(vWorldNormal);
    vec3 V = normalize(uCameraPos - vWorldPos);
    vec3 L = normalize(uSunDir);

    // Horizon Chase Hemisphere Ambient (clean, balanced contrast)
    float hemi = smoothstep(-0.35, 0.85, N.y);
    vec3 ambient = mix(uHemiGroundColor, uHemiSkyColor, hemi) * (uAmbientIntensity * 1.02);

    // Stylized Arcade Wrapped + Stepped-Smooth Diffuse (Horizon Chase clarity)
    float rawNdl = dot(N, L);
    float wrapNdl = max((rawNdl + 0.25) / 1.25, 0.0);
    float stepped = mix(wrapNdl, smoothstep(0.08, 0.28, wrapNdl) * 0.42 + smoothstep(0.45, 0.72, wrapNdl) * 0.58, 0.30);
    vec3 diffuse = uSunColor * stepped * (1.0 - 0.32 * uMetalness);

    // Subtle Automotive Specular Highlight (soft clearcoat without plastic glare)
    vec3 H = normalize(L + V);
    float shininess = mix(96.0, 12.0, clamp(uRoughness, 0.04, 1.0));
    float specRaw = pow(max(dot(N, H), 0.0), shininess);
    float glossyBand = smoothstep(0.48, 0.82, specRaw) * (1.0 - smoothstep(0.24, 0.52, uRoughness)) * 0.09;
    float specIntensity = mix(0.05, 0.42, 1.0 - uRoughness) * mix(0.45, 0.96, uMetalness);
    vec3 specTint = mix(vec3(1.0), base.rgb * 0.75 + vec3(0.25), uMetalness * 0.65);
    vec3 specular = uSunColor * specTint * (specRaw * specIntensity + glossyBand);

    // Subtle Horizon Rim Catchlight on bodywork edges
    float ndv = max(dot(N, V), 0.0);
    float fresnel = pow(1.0 - ndv, 4.2) * (1.0 - uRoughness * 0.85) * mix(0.06, 0.18, uMetalness);
    vec3 rimColor = mix(uHemiSkyColor, uSunColor, 0.35);
    vec3 rim = rimColor * fresnel;

    // Player Forward Headlight Cone Illumination
    vec3 headlightContrib = vec3(0.0);
    if (uHeadlightStrength > 0.01) {
        vec3 toFrag = vWorldPos - uHeadlightPos;
        float dist = length(toFrag);
        if (dist < 115.0 && dist > 0.5) {
            vec3 dirToFrag = toFrag / dist;
            float coneDot = dot(dirToFrag, normalize(uHeadlightDir));
            float cone = smoothstep(0.74, 0.95, coneDot);
            float atten = 1.0 / (1.0 + 0.011 * dist + 0.0005 * dist * dist);
            float ndlHead = max(dot(N, -dirToFrag), 0.18);
            headlightContrib = vec3(1.0, 0.96, 0.86) * (cone * atten * ndlHead * uHeadlightStrength * 2.5);
        }
    }

    vec3 litRgb = base.rgb * (ambient + diffuse + headlightContrib) + specular + rim + uEmissiveColor;

    // Gentle arcade vibrancy preserving clean light-paint detail
    float luma = dot(litRgb, vec3(0.299, 0.587, 0.114));
    litRgb = mix(vec3(luma), litRgb, 1.04);

    if (uHitFlash > 0.01) {
        litRgb = mix(litRgb, vec3(1.0, 0.42, 0.28), clamp(uHitFlash, 0.0, 1.0));
    }

    // Smooth Horizon Distance Fog so culled far scenery dissolves seamlessly
    float distCam = length(uCameraPos - vWorldPos);
    float linFog = smoothstep(uFogNear, max(uFogNear + 12.0, uFogFar), distCam);
    float expFog = (uFogExpDensity > 0.0001) ? (1.0 - exp(-uFogExpDensity * distCam)) : 0.0;
    float fogFactor = clamp(max(linFog, expFog * 0.82), 0.0, 0.98);

    vec3 finalRgb = mix(litRgb, uFogColor, fogFactor);
    fragColor = vec4(finalRgb, alpha);
}
"""

    const val UNLIT_VERTEX = """#version 300 es
precision highp float;

layout(location = 0) in vec3 aPosition;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aTexCoord;
layout(location = 3) in vec4 aColor;

uniform mat4 uMvpMatrix;
uniform vec2 uUvScale;

out vec2 vTexCoord;
out vec4 vVertexColor;

void main() {
    vTexCoord = aTexCoord * uUvScale;
    vVertexColor = aColor;
    gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
}
"""

    const val UNLIT_FRAGMENT = """#version 300 es
precision mediump float;

in vec2 vTexCoord;
in vec4 vVertexColor;

uniform sampler2D uTexture;
uniform int uUseTexture;
uniform int uUseVertexColor;
uniform vec4 uColor;

out vec4 fragColor;

void main() {
    vec4 tex = (uUseTexture == 1) ? texture(uTexture, vTexCoord) : vec4(1.0);
    vec4 c = uColor * tex;
    if (uUseVertexColor == 1) c *= vVertexColor;
    if (c.a < 0.01) discard;
    fragColor = c;
}
"""

    const val SKY_VERTEX = """#version 300 es
precision highp float;

layout(location = 0) in vec3 aPosition;

uniform mat4 uMvpMatrix;

out vec3 vLocalDir;

void main() {
    vLocalDir = normalize(aPosition);
    gl_Position = uMvpMatrix * vec4(aPosition, 1.0);
}
"""

    const val SKY_FRAGMENT = """#version 300 es
precision mediump float;

in vec3 vLocalDir;

uniform vec3 uSkyTopColor;
uniform vec3 uSkyHorizonColor;
uniform vec3 uSunDir;
uniform vec3 uSunColor;
uniform float uSunIntensity;
uniform float uNightFactor;

out vec4 fragColor;

float hash21(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
}

float valueNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash21(i);
    float b = hash21(i + vec2(1.0, 0.0));
    float c = hash21(i + vec2(0.0, 1.0));
    float d = hash21(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

void main() {
    vec3 d = normalize(vLocalDir);
    float h = clamp(d.y * 1.18, 0.0, 1.0);

    // Horizon Chase multi-stop retro sky gradient
    vec3 midColor = mix(uSkyHorizonColor, uSkyTopColor, 0.42) * vec3(1.05, 0.96, 1.04);
    vec3 col = mix(uSkyHorizonColor, midColor, smoothstep(0.0, 0.28, h));
    col = mix(col, uSkyTopColor, smoothstep(0.22, 0.88, h));

    // Warm horizon glow band
    float horizonGlow = exp(-abs(d.y) * 9.5) * 0.32;
    col += mix(uSkyHorizonColor, uSunColor, 0.45) * horizonGlow;

    // Stylized Sun / Moon Disc + Retro Corona Rings
    vec3 s = normalize(uSunDir);
    float sunDot = max(dot(d, s), 0.0);
    float sunHalo = pow(sunDot, 16.0) * 0.48 * uSunIntensity;
    float sunInnerHalo = pow(sunDot, 110.0) * 0.55 * uSunIntensity;
    float sunDisc = smoothstep(0.9945, 0.9968, sunDot) * uSunIntensity;

    // Subtle Horizon Chase scanlines across sunset sun disc when near horizon
    if (s.y < 0.45 && uNightFactor < 0.35 && sunDisc > 0.05) {
        float stripe = smoothstep(-0.2, 0.35, sin(d.y * 260.0));
        float cutMask = mix(1.0, stripe, smoothstep(0.9968, 0.9945, sunDot) * 0.38);
        sunDisc *= cutMask;
    }
    col += uSunColor * (sunHalo + sunInnerHalo + sunDisc * 1.35);

    // Stylized Horizon Chase Distant Mountain Ridge Silhouette near y=0..0.06
    float az = atan(d.x, d.z);
    float mtn1 = 0.022 + 0.030 * abs(sin(az * 3.0 + 0.7)) + 0.014 * sin(az * 7.0 - 1.2);
    float mtn2 = 0.014 + 0.022 * abs(cos(az * 4.0 - 0.5)) + 0.008 * cos(az * 11.0);
    if (d.y > -0.02 && d.y < mtn1) {
        vec3 ridgeFar = mix(uSkyHorizonColor * 0.65, uSkyTopColor * 0.45, 0.35);
        col = mix(col, ridgeFar, 0.72);
    }
    if (d.y > -0.03 && d.y < mtn2) {
        vec3 ridgeNear = mix(uSkyHorizonColor * 0.48, vec3(0.08, 0.09, 0.16), 0.45);
        col = mix(col, ridgeNear, 0.85);
    }

    // Stylized Clouds in mid-upper sky
    if (d.y > 0.07) {
        vec2 cUv = d.xz / (d.y + 0.18) * 1.8;
        float n = valueNoise(cUv) * 0.65 + valueNoise(cUv * 2.3 + vec2(4.2, 1.9)) * 0.35;
        float cloud = smoothstep(0.56, 0.76, n) * smoothstep(0.07, 0.24, d.y) * (1.0 - smoothstep(0.58, 0.92, d.y));
        vec3 cloudCol = mix(uSkyHorizonColor * 1.15 + uSunColor * 0.22, uSkyTopColor * 0.95, 0.25);
        col = mix(col, cloudCol, cloud * (0.48 - 0.28 * uNightFactor));
    }

    // Twinkling Night Stars
    if (uNightFactor > 0.15 && d.y > 0.06) {
        vec2 grid = floor(d.xz / max(0.14, d.y + 0.32) * 105.0);
        float rnd = hash21(grid);
        if (rnd > 0.985) {
            float starBright = (rnd - 0.985) * 66.0 * uNightFactor * smoothstep(0.06, 0.32, d.y);
            col += vec3(0.86, 0.93, 1.0) * min(1.0, starBright);
        }
    }

    fragColor = vec4(col, 1.0);
}
"""

    const val QUAD_VERTEX = """#version 300 es
precision highp float;

layout(location = 0) in vec2 aPos;
layout(location = 1) in vec2 aUv;

uniform int uMirrorX;

out vec2 vUv;
out vec2 vRawUv;

void main() {
    vRawUv = aUv;
    vUv = (uMirrorX == 1) ? vec2(1.0 - aUv.x, aUv.y) : aUv;
    gl_Position = vec4(aPos, 0.0, 1.0);
}
"""

    const val QUAD_FRAGMENT = """#version 300 es
precision mediump float;

in vec2 vUv;
in vec2 vRawUv;

uniform sampler2D uTexture;

out vec4 fragColor;

float sdRoundedBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + vec2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

void main() {
    // Aspect-compensated rounded rearview mirror glass mask
    vec2 p = (vRawUv - vec2(0.5)) * vec2(3.2, 1.0);
    float dist = sdRoundedBox(p, vec2(1.56, 0.47), 0.14);
    float mask = 1.0 - smoothstep(-0.015, 0.015, dist);
    if (mask < 0.01) discard;

    vec4 tex = texture(uTexture, vUv);
    // Subtle automotive blue-chrome mirror tint, edge vignette & top glass sheen
    vec2 centered = vUv - vec2(0.5);
    float vig = 1.0 - dot(centered, centered) * 0.34;
    float sheen = smoothstep(0.68, 0.98, vRawUv.y) * 0.08;
    vec3 tinted = tex.rgb * vec3(0.94, 0.98, 1.04) * vig + vec3(sheen);

    // Subtle inner chrome border rim
    float innerRim = smoothstep(-0.045, -0.008, dist) * (1.0 - smoothstep(-0.008, 0.012, dist));
    tinted = mix(tinted, vec3(0.65, 0.85, 0.98), innerRim * 0.38);

    fragColor = vec4(tinted, mask);
}
"""
}
