package com.finderfeed;

import com.finderfeed.engine.TheDevice;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VK11;
import org.lwjgl.vulkan.VkInstance;
import org.lwjgl.vulkan.VkPhysicalDevice;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;

import static org.lwjgl.glfw.GLFW.*;
import static org.lwjgl.glfw.GLFWVulkan.*;

public class Window {

    private boolean initialized = false;
    public int extensionsCount;
    public long id;

    public TheDevice theDevice;

    public int width;
    public int height;

    public Window(int width, int height){
        theDevice = new TheDevice();
        this.width = width;
        this.height = height;
    }

    public void initialize(){
        if (initialized) return;

        glfwInit();
        glfwWindowHint(GLFW_CLIENT_API, GLFW_NO_API);
        glfwWindowHint(GLFW_RESIZABLE, GLFW_FALSE);

        this.initExtensionsCount();


        this.id = glfwCreateWindow(width, height, "Window", MemoryUtil.NULL, MemoryUtil.NULL);

        theDevice.initVulkan(this);


    }

    public long initWindowSurface(VkInstance vkInstance){
        long[] l = new long[1];
        if (glfwCreateWindowSurface(vkInstance, id, null, l) == VK11.VK_SUCCESS){
            return l[0];
        }
        throw new RuntimeException("Failed to create window surface");
    }

    private void initExtensionsCount(){
        IntBuffer intBuffer = MemoryUtil.memAllocInt(1);
        VK11.vkEnumerateInstanceExtensionProperties((ByteBuffer) null, intBuffer, null);
        this.extensionsCount = intBuffer.get();
        MemoryUtil.memFree(intBuffer);
    }

    public void destroy(){
        theDevice.destroy();
        glfwDestroyWindow(id);
        glfwTerminate();
    }


    public boolean shouldClose() {
        return glfwWindowShouldClose(id);
    }
}
