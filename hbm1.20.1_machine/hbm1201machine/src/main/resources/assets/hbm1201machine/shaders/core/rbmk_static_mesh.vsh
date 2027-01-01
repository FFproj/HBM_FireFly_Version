#version 150

#moj_import <light.glsl>
#moj_import <fog.glsl>

// RBMK static mesh: vanilla rendertype_entity_cutout.vsh with the per-vertex colour, light and
// overlay replaced by uniforms, and the model-space pose applied in the shader. The fragment
// stage stays vanilla (rendertype_entity_cutout), so cutout, blending, fog and the lightmap are
// exactly what the immediate PanelObj path produces.

in vec3 Position;
in vec2 UV0;
in vec3 Normal;

uniform sampler2D Sampler1;
uniform sampler2D Sampler2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform mat3 IViewRotMat;
uniform int FogShape;

uniform vec3 Light0_Direction;
uniform vec3 Light1_Direction;

uniform mat4 MeshPose;
uniform mat3 MeshNormal;
uniform vec4 MeshColor;
uniform ivec2 MeshLight;
uniform ivec2 MeshOverlay;

out float vertexDistance;
out vec4 vertexColor;
out vec4 lightMapColor;
out vec4 overlayColor;
out vec2 texCoord0;
out vec4 normal;

void main() {
    vec3 position = (MeshPose * vec4(Position, 1.0)).xyz;

    // BufferVertexConsumer#normalIntValue: clamp to [-1, 1], scale by 127, truncate toward zero;
    // the GL_BYTE attribute reaches the shader as byte / 127. Reproduced here so a pose-scaled
    // normal quantises the same way the CPU path does.
    vec3 n = MeshNormal * Normal;
    n = trunc(clamp(n, -1.0, 1.0) * 127.0) / 127.0;

    gl_Position = ProjMat * ModelViewMat * vec4(position, 1.0);

    vertexDistance = fog_distance(ModelViewMat, IViewRotMat * position, FogShape);
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, n, MeshColor);
    lightMapColor = texelFetch(Sampler2, MeshLight / 16, 0);
    overlayColor = texelFetch(Sampler1, MeshOverlay, 0);
    texCoord0 = UV0;
    normal = ProjMat * ModelViewMat * vec4(n, 0.0);
}
