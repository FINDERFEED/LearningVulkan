package com.finderfeed;


import com.finderfeed.engine.Pipeline;
import com.finderfeed.engine.Shader;

import static org.lwjgl.glfw.GLFW.*;

public class Main {

    public static Window window;
    public static Renderer renderer;

    public static void main(String[] args) {

        window = new Window(1920,1080);
        renderer = new Renderer();

        window.initialize();

        Pipeline pipeline = new Pipeline(window.theDevice, "simple_shader", new Pipeline.Config(
                window.width, window.height
        ));

        while (!window.shouldClose()){
            glfwPollEvents();
            renderer.render();
        }

        window.destroy();


    }


}