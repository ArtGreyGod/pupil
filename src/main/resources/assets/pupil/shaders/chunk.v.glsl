#version 410 core
in vec4 a_Pos; // The position of the vertex in its chunk section, and the index of the section in its region
in vec4 a_Color; // The color of the vertex
in vec2 a_TexCoord; // The block texture coordinate of the vertex
in vec2 a_LightCoord; // The light map texture coordinate of the vertex

out vec4 v_Color;
out vec2 v_TexCoord;
out vec2 v_LightCoord;

#ifdef USE_FOG
out float v_FragDistance;
#endif

uniform mat4 u_ModelViewProjectionMatrix;
uniform vec3 u_ModelScale;
uniform vec2 u_TextureScale;

// Where the region starts, relative to the camera
uniform vec3 u_RegionOffset;

// SYNC: RenderRegion.getSectionIndex
vec3 getSectionOffset(int index) {
    return vec3(index & 7, index >> 6, index >> 3 & 7) * 16.0;
}

void main() {
    // Translates the vertex position around the position of the camera
    // This can be used to calculate the distance of the vertex from the camera without needing to
    // transform it into model-view space with a matrix, which is much slower.
    vec3 pos = (a_Pos.xyz * u_ModelScale) + getSectionOffset(int(a_Pos.w)) + u_RegionOffset;

#ifdef USE_FOG
    v_FragDistance = length(pos);
#endif

    // Transform the vertex position into model-view-projection space
    gl_Position = u_ModelViewProjectionMatrix * vec4(pos, 1.0);

    // Pass the color and texture coordinates to the fragment shader
    v_Color = a_Color;
    v_TexCoord = a_TexCoord * u_TextureScale;
    v_LightCoord = a_LightCoord;
}

