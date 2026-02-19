package com.finderfeed.vulkan_stuff;

public class QueueFamilyIndices {

    public int graphicsFamily = -1;

    public boolean isComplete(){
        return graphicsFamily != -1;
    }

}
