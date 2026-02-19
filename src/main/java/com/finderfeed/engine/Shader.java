package com.finderfeed.engine;

import com.finderfeed.utils.RenderUtils;

public class Shader {

    public Shader(String name){

        String vertexShader = RenderUtils.readFileFromResources("shaders/vertex/" + name + ".vert");
        String fragmentShader = RenderUtils.readFileFromResources("shaders/fragment/" + name + ".frag");

        System.out.println(vertexShader);
        System.out.println(fragmentShader);

    }

}
