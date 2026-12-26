#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;

uniform mat4 ProjMat;
uniform vec2 ScreenSize;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform vec4 Front;
uniform vec4 Behind; // con la camara detras del propio: lo que queda en el centro y en los bordes, y entre que distancias de la mira cambia

in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
    if (Front.z < 0.5 && color.a < 0.1) { // lo que aun no se ha formado no puede tapar lo de detras
        discard;
    }
    if (Front.w > 0.5) { // despues de descartar: asi no se abren huecos
        vec2 fromAim = (gl_FragCoord.xy / ScreenSize * 2.0 - 1.0) / vec2(ProjMat[0][0], ProjMat[1][1]); // en tangente del angulo
        color.a *= mix(Behind.x, Behind.y, smoothstep(Behind.z, Behind.w, length(fromAim)));
    }
    float fragmentDistance = -ProjMat[3].z / ((gl_FragCoord.z) * -2.0 + 1.0 - ProjMat[2].z);
    fragColor = linear_fog(color, fragmentDistance, FogStart, FogEnd, FogColor);
}
