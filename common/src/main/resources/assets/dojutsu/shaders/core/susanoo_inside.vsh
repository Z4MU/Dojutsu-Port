#version 150

// El Susanoo propio visto desde dentro (DJT-527): la misma cuenta que SusanooReveal.own, que es quien da los numeros.

in vec3 Position;
in vec4 Color;
in vec2 UV0;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec4 Clear;
uniform vec2 Strength;

out vec4 vertexColor;
out vec2 texCoord0;

void main() {
    vec4 seen = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * seen;

    float ahead = -seen.z;
    float away = max(0.001, length(seen.xyz));
    float angle = degrees(acos(clamp(ahead / away, -1.0, 1.0)));
    float below = degrees(atan(-seen.y, max(0.001, ahead)));
    float side = smoothstep(Clear.x, Clear.y, angle);
    float low = clamp((below - Clear.z) / (Clear.w - Clear.z), 0.0, 1.0);

    vertexColor = vec4(Color.rgb, Color.a * Strength.x * side * (1.0 - (1.0 - Strength.y) * low));
    texCoord0 = UV0;
}
