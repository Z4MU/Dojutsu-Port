#version 150

// El Susanoo mientras se forma o se consume (DJT-528), y el propio visto desde dentro (DJT-527). Los numeros los da SusanooReveal.

in vec3 Position;
in vec4 Color;
in vec2 UV0;
// No hay luces. La x dice si es del brazo izquierdo, 1, del derecho, -1, o de ninguno; si hay cuatro, los de abajo son 0.5 y -0.5. La z, si es de la llamarada de los pies, -1,
// de una capa de llamas, (capa + 1) / 8, o de ninguna.
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec4 Clear;
uniform vec2 Strength;
uniform vec2 Edge;   // lo que ocupa el borde por donde va apareciendo, y lo que alcanza su brillo
uniform vec3 Lit;    // el color de ese brillo
uniform vec4 Shoulders; // la y, z de los hombros de arriba y la de los de abajo; al girar hacia delante la x no cambia
uniform vec4 Arms;   // lo que se balancean el izquierdo y el derecho, y los mismos de abajo, en radianes
uniform vec3 Flames; // ancho y alto de las llamas, y lo que crece cada capa
uniform vec3 Flare;  // ancho y alto de la llamarada, y cuanto se nota
uniform vec4 Upward; // con el, la altura de cada punto desde los pies
uniform vec4 Front;  // hasta donde se ha formado, hasta donde se ha consumido, 1 si se mira desde dentro, y 1 si se aclara al propio con la camara detras

out vec4 vertexColor;
out vec2 texCoord0;

float unit(float value) {
    return clamp(value, 0.0, 1.0);
}

float fromInside(vec3 seen) {
    float ahead = -seen.z;
    float away = max(0.001, length(seen));
    float angle = degrees(acos(clamp(ahead / away, -1.0, 1.0)));
    float below = degrees(atan(-seen.y, max(0.001, ahead)));
    float low = unit((below - Clear.z) / (Clear.w - Clear.z));
    return Strength.x * smoothstep(Clear.x, Clear.y, angle) * (1.0 - (1.0 - Strength.y) * low);
}

vec3 grow(vec3 point) {
    if (Normal.z < -0.5) {
        return point * Flare.xyx;
    }
    float layer = round(Normal.z * 8.0) - 1.0;
    return layer < 0.0 ? point : point * (Flames.xyx + layer * Flames.z);
}

vec3 swing(vec3 point) {
    if (abs(Normal.x) < 0.25) {
        return point;
    }
    bool low = abs(Normal.x) < 0.75;
    vec2 pair = low ? Arms.zw : Arms.xy;
    float angle = Normal.x > 0.0 ? pair.x : pair.y;
    vec2 shoulder = low ? Shoulders.zw : Shoulders.xy;
    vec2 from = point.yz - shoulder;
    return vec3(point.x, shoulder + vec2(from.x * cos(angle) - from.y * sin(angle), from.x * sin(angle) + from.y * cos(angle)));
}

void main() {
    vec4 seen = ModelViewMat * vec4(swing(grow(Position)), 1.0);
    gl_Position = ProjMat * seen;

    float height = dot(Upward.xyz, seen.xyz) + Upward.w;
    float shown = unit((Front.x - height) / Edge.x) * unit((height - Front.y) / Edge.x + 1.0);
    float glow = max(unit(1.0 - abs(Front.x - Edge.x - height) / Edge.y), unit(1.0 - abs(Front.y - height) / Edge.y));
    float own = Front.z > 0.5 ? fromInside(seen.xyz) : 1.0;

    if (Normal.z < -0.5) { // sale entera a la vez
        shown = Flare.z;
        glow = 0.0;
    }
    vertexColor = vec4(mix(Color.rgb, Lit, glow), min(1.0, Color.a * shown * own));
    texCoord0 = UV0;
}
