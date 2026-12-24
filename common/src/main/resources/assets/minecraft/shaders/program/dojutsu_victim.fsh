#version 150

// Lo que ve la victima del Genjutsu, de Beams of Light y de Amenominaka (DJT-394, 396 y 397). Nada se mueve ni parpadea, y
// ningun rojo llega al saturado de la guia de fotosensibilidad (WCAG 2.3.1).

uniform sampler2D DiffuseSampler;
uniform sampler2D EyesSampler;   // a la izquierda el Sharingan de tres tomoe, a la derecha el de la frente
uniform vec2 OutSize;
uniform float Edge;
uniform float Eye;
uniform float Light;
uniform float Travel;

in vec2 texCoord;

out vec4 fragColor;

const vec3 TEAL = vec3(10.0, 62.0, 66.0) / 255.0;
const vec3 GOLD = vec3(255.0, 214.0, 120.0) / 255.0;
const vec3 VOID = vec3(16.0, 8.0, 10.0) / 255.0;
const vec3 WHITE_OF_EYE = vec3(96.0, 40.0, 40.0) / 255.0;

// El ojo "which" en un cuadrado de lado "size" (en alturas de pantalla) centrado; "at" en alturas desde el centro.
vec3 iris(vec2 at, float size, float which) {
    vec2 uv = at / size + 0.5;
    return texture(EyesSampler, vec2((clamp(uv.x, 0.01, 0.99) + which) * 0.5, 1.0 - uv.y)).rgb;
}

void main() {
    vec3 color = texture(DiffuseSampler, texCoord).rgb;
    vec2 screen = texCoord * 2.0 - 1.0;
    vec2 at = screen * 0.5 * vec2(OutSize.x / OutSize.y, 1.0);

    float down = 1.0 - texCoord.y;
    color = mix(color, GOLD, 0.72 * pow(clamp(1.0 - down / 0.85, 0.0, 1.0), 0.8) * Light);

    float border = clamp((max(abs(screen.x), abs(screen.y)) - 0.62) / 0.38, 0.0, 1.0);
    color = mix(color, TEAL, 0.75 * pow(border, 1.2) * Edge);
    if (Eye > 0.0 && length(at) < 0.255) {
        color = mix(color, iris(at, 0.555, 0.0) * 0.8 + 0.08, 0.38 * Eye);
    }

    if (Travel > 0.0) {
        float lids = 0.31 * sqrt(max(0.0, 1.0 - screen.y * screen.y)); // ovalado y vertical
        if (abs(at.x) >= lids) {
            color = mix(color, VOID, 0.93 * Travel);
        } else {
            vec3 eye = length(at) < 0.42 ? iris(at, 1.0, 1.0) * 0.45 + vec3(58.0, 54.0, 52.0) / 255.0 : WHITE_OF_EYE;
            color = mix(color, eye, 0.97 * Travel);
        }
    }
    fragColor = vec4(color, 1.0);
}
