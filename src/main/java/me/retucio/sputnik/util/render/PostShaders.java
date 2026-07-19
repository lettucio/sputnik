package me.retucio.sputnik.util.render;

import java.util.ArrayList;
import java.util.List;


public class PostShaders {

    private static final List<PostShader> SHADERS = new ArrayList<>();

    static PostShader register(PostShader shader) {
        SHADERS.add(shader);
        return shader;
    }

    public static void reload() {
        for (PostShader shader : SHADERS) {
            shader.markDirty();
        }
    }
}
