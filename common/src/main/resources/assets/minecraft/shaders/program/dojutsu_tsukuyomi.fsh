#version 150

// El mundo de Tsukuyomi (DJT-390): todo sin color, y donde no hay nada dibujado, cielo rojo con una luna roja.
// Rojos apagados a proposito: nunca llegan al rojo saturado de la guia de fotosensibilidad (WCAG 2.3.1).

uniform sampler2D DiffuseSampler;
uniform sampler2D DepthSampler;
uniform vec2 OutSize;
uniform float Strength;
uniform float Hand;
uniform float Yaw;
uniform float Pitch;
uniform float TanFov;

in vec2 texCoord;

out vec4 fragColor;

const vec3 SKY_TOP = vec3(100.0, 42.0, 42.0) / 255.0;
const vec3 SKY_LOW = vec3(142.0, 64.0, 64.0) / 255.0;
const vec3 MOON = vec3(200.0, 106.0, 90.0) / 255.0;
const vec3 MOON_DARK = vec3(176.0, 90.0, 78.0) / 255.0;
const float MOON_HEIGHT = 0.36;  // radianes sobre el horizonte
const float MOON_SIZE = 0.13;
const float MOON_CELLS = 9.0;    // pixeles de radio, para que parezca de Minecraft

vec3 sky() {
    vec2 screen = (texCoord * 2.0 - 1.0) * vec2(OutSize.x / OutSize.y, 1.0) * TanFov;
    vec3 ahead = vec3(-sin(Yaw) * cos(Pitch), -sin(Pitch), cos(Yaw) * cos(Pitch));
    vec3 right = vec3(-cos(Yaw), 0.0, -sin(Yaw));
    vec3 dir = normalize(ahead + right * screen.x + cross(right, ahead) * screen.y);

    vec3 color = mix(SKY_LOW, SKY_TOP, smoothstep(0.0, 0.7, dir.y));
    vec3 moon = vec3(0.0, sin(MOON_HEIGHT), cos(MOON_HEIGHT));
    float facing = dot(dir, moon);
    if (facing > 0.5) {
        vec3 moonUp = vec3(0.0, cos(MOON_HEIGHT), -sin(MOON_HEIGHT));
        vec2 at = vec2(-dir.x, dot(dir, moonUp)) / facing / MOON_SIZE;
        at = (floor(at * MOON_CELLS) + 0.5) / MOON_CELLS;
        if (length(at) < 1.0) {
            bool crater = length(at - vec2(-0.35, 0.3)) < 0.27 || length(at - vec2(0.35, -0.1)) < 0.2
                    || length(at - vec2(-0.15, -0.5)) < 0.18;
            color = crater ? MOON_DARK : MOON;
        }
    }
    return color;
}

void main() {
    vec3 color = texture(DiffuseSampler, texCoord).rgb;
    bool empty = texture(DepthSampler, texCoord).r >= 1.0;
    // Mitad brillo, mitad canal mas fuerte: solo con el brillo, el Nether (rojo oscuro) se quedaria casi negro.
    float light = mix(dot(color, vec3(0.3, 0.59, 0.11)), max(color.r, max(color.g, color.b)), 0.5);
    vec3 changed = vec3(light * 0.8);
    if (empty) {
        changed = Hand > 0.5 ? color : sky();
    }
    fragColor = vec4(mix(color, changed, Strength), 1.0);
}
