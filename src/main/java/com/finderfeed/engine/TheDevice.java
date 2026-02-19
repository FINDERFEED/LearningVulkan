package com.finderfeed.engine;

import com.finderfeed.Window;
import com.finderfeed.vulkan_stuff.QueueFamilyIndices;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.*;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.vulkan.KHRSwapchain.*;
import static org.lwjgl.vulkan.VK10.*;
import static org.lwjgl.glfw.GLFWVulkan.*;

public class TheDevice {

    public static final List<String> DEVICE_EXTENSIONS = List.of(
            VK_KHR_SWAPCHAIN_EXTENSION_NAME
    );

    private static final boolean enableValidationLayers = true;

    private long debugMessenger;
    private VkDebugUtilsMessengerCallbackEXT debugCallback;

    public VkInstance vkInstance;
    public QueueFamilyIndices indices;
    public VkPhysicalDevice physicalDevice;
    public VkDevice vkDevice;
    public VkQueue graphicsQueue;

    public long windowSurface;

    public void initVulkan(Window window){
        this.createInstance();
        this.setupDebugMessenger();
        this.createSurface(window);
        this.pickPhysicalDevice();
        this.createLogicalDevice();
        this.getGraphicsQueue();
    }

    private void populateDebugMessengerCreateInfo(VkDebugUtilsMessengerCreateInfoEXT createInfo){
        createInfo
                .sType(EXTDebugUtils.VK_STRUCTURE_TYPE_DEBUG_UTILS_MESSENGER_CREATE_INFO_EXT)
                .messageSeverity(
                        EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_SEVERITY_VERBOSE_BIT_EXT |
                                EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_SEVERITY_INFO_BIT_EXT |
                                EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_SEVERITY_WARNING_BIT_EXT |
                                EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_SEVERITY_ERROR_BIT_EXT
                )
                .messageType(
                        EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_TYPE_GENERAL_BIT_EXT |
                                EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_TYPE_VALIDATION_BIT_EXT |
                                EXTDebugUtils.VK_DEBUG_UTILS_MESSAGE_TYPE_PERFORMANCE_BIT_EXT
                )
                .pfnUserCallback(debugCallback)
                .pUserData(0);
    }

    private void setupDebugMessenger(){
        if (!enableValidationLayers) return;

        try (MemoryStack stack = MemoryStack.stackPush()) {

            debugCallback = VkDebugUtilsMessengerCallbackEXT.create(
                    (messageSeverity, messageTypes, pCallbackData, pUserData) -> {

                        VkDebugUtilsMessengerCallbackDataEXT data =
                                VkDebugUtilsMessengerCallbackDataEXT.create(pCallbackData);

                        System.err.println("validation layer: " + data.pMessageString());
                        return VK_FALSE;
                    }
            );

            VkDebugUtilsMessengerCreateInfoEXT createInfo =
                    VkDebugUtilsMessengerCreateInfoEXT.calloc(stack);

            populateDebugMessengerCreateInfo(createInfo);

            createInfo.pfnUserCallback(debugCallback);

            LongBuffer pMessenger = stack.mallocLong(1);

            int err = EXTDebugUtils.vkCreateDebugUtilsMessengerEXT(
                    vkInstance,
                    createInfo,
                    null,
                    pMessenger
            );

            if (err != VK_SUCCESS)
                throw new RuntimeException("Failed to set up debug messenger");

            debugMessenger = pMessenger.get(0);
        }
    }

    private void createSurface(Window window){
        long windowSurface = window.initWindowSurface(vkInstance);
        this.windowSurface = windowSurface;
    }

    private void getGraphicsQueue() {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            PointerBuffer pointerBuffer = memoryStack.mallocPointer(1);
            vkGetDeviceQueue(vkDevice, indices.graphicsFamily, 0, pointerBuffer);
            graphicsQueue = new VkQueue(pointerBuffer.get(0), vkDevice);
        }
    }

    private void createLogicalDevice() {
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            indices = this.findQueueFamilies(physicalDevice);


            VkDeviceQueueCreateInfo.Buffer info = VkDeviceQueueCreateInfo.calloc(1, memoryStack)
                    .sType(VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO)
                    .queueFamilyIndex(indices.graphicsFamily)
                    .pQueuePriorities(memoryStack.floats(new float[]{1f}))
                    ;

            VkPhysicalDeviceFeatures features = VkPhysicalDeviceFeatures.calloc(memoryStack);


            PointerBuffer deviceExtensionsAddition = memoryStack.mallocPointer(DEVICE_EXTENSIONS.size());

            for (int i = 0; i < DEVICE_EXTENSIONS.size(); i++){
                var utf = memoryStack.UTF8(DEVICE_EXTENSIONS.get(i));
                deviceExtensionsAddition.put(i, utf);
            }

            VkDeviceCreateInfo createInfo = VkDeviceCreateInfo.calloc(memoryStack)
                    .sType(VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO)
                    .pEnabledFeatures(features)
                    .pQueueCreateInfos(info)
                    .ppEnabledExtensionNames(deviceExtensionsAddition)
                    ;

            if (enableValidationLayers){
                PointerBuffer pointerBuffer = memoryStack.mallocPointer(VALIDATION_LAYERS.size());
                for (var layer : VALIDATION_LAYERS){
                    pointerBuffer.put(memoryStack.UTF8(layer));
                }
                createInfo.ppEnabledLayerNames(pointerBuffer);
            }

            PointerBuffer pointerBuffer = memoryStack.mallocPointer(1);
            int creation = vkCreateDevice(physicalDevice, createInfo, null, pointerBuffer);
            if (creation != VK_SUCCESS){
                throw new RuntimeException("Failed to create logical device");
            }

            vkDevice = new VkDevice(pointerBuffer.get(0), physicalDevice, createInfo);

        }
    }

    private QueueFamilyIndices findQueueFamilies(VkPhysicalDevice device){
        try (MemoryStack stack = MemoryStack.stackPush()) {

            QueueFamilyIndices indices = new QueueFamilyIndices();

            IntBuffer queueFamilyCount = stack.mallocInt(1);
            vkGetPhysicalDeviceQueueFamilyProperties(device, queueFamilyCount, null);

            int count = queueFamilyCount.get(0);
            if (count == 0) {
                throw new RuntimeException("No queue families found.");
            }

            VkQueueFamilyProperties.Buffer queueFamilies = VkQueueFamilyProperties.malloc(count, stack);
            vkGetPhysicalDeviceQueueFamilyProperties(device, queueFamilyCount, queueFamilies);

            int i = 0;
            for (var queueFamily : queueFamilies) {
                if ((queueFamily.queueFlags() & VK_QUEUE_GRAPHICS_BIT) != 0) {
                    indices.graphicsFamily = i;
                }
                i++;
            }

            return indices;
        }
    }

    private QueueFamilyIndices findQueueFamilies(long device){
        VkPhysicalDevice physicalDevice = new VkPhysicalDevice(device, vkInstance);
        QueueFamilyIndices queueFamilyIndices = this.findQueueFamilies(physicalDevice);
        return queueFamilyIndices;
    }



    private void pickPhysicalDevice(){
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {

            IntBuffer deviceCount = memoryStack.mallocInt(1);
            vkEnumeratePhysicalDevices(vkInstance, deviceCount, null);

            int devicesAmount = deviceCount.get(0);
            if (devicesAmount == 0){
                throw new RuntimeException("Nothing can render anything lol");
            }

            PointerBuffer devices = memoryStack.callocPointer(devicesAmount);
            vkEnumeratePhysicalDevices(vkInstance, deviceCount, devices);

            for (int i = 0; i < devicesAmount; i++){
                long dev = devices.get(i);
                if (this.isDeviceSuitable(dev)){
                    this.physicalDevice = new VkPhysicalDevice(dev, vkInstance);
                    break;
                }
            }

            if (physicalDevice == null){
                throw new RuntimeException("Couldn't find a device");
            }

        }
    }

    private boolean isDeviceSuitable(long device){
        QueueFamilyIndices indices = this.findQueueFamilies(device);

        return indices.isComplete() && this.checkDeviceExtensionSupport(device);
    }

    private boolean checkDeviceExtensionSupport(long device){
        try (MemoryStack memoryStack = MemoryStack.stackPush()) {
            VkPhysicalDevice physicalDevice = new VkPhysicalDevice(device, vkInstance);

            int[] propertyCount = new int[1];
            vkEnumerateDeviceExtensionProperties(physicalDevice, (ByteBuffer) null, propertyCount, null);

            VkExtensionProperties.Buffer buffer = VkExtensionProperties.malloc(propertyCount[0], memoryStack);
            vkEnumerateDeviceExtensionProperties(physicalDevice, (ByteBuffer) null, propertyCount, buffer);

            List<String> extensions = new ArrayList<>(DEVICE_EXTENSIONS);

            for (int i = 0; i < propertyCount[0]; i++){
                VkExtensionProperties properties = buffer.get(i);
                String extensionName = properties.extensionNameString();
                extensions.remove(extensionName);
            }

            return extensions.isEmpty();
        }
    }

    private void createInstance(){

        if (enableValidationLayers && !this.checkValidationLayerSupport()){
            throw new RuntimeException("Validation layers are not available.");
        }


        try(MemoryStack memoryStack = MemoryStack.stackPush()) {

            VkApplicationInfo vkApplicationInfo = VkApplicationInfo.calloc(memoryStack)
                    .sType(VK_STRUCTURE_TYPE_APPLICATION_INFO)
                    .pApplicationName(memoryStack.ASCII("The Application"))
                    .applicationVersion(VK_MAKE_VERSION(1, 0, 0))
                    .pEngineName(memoryStack.ASCII("The Engine"))
                    .engineVersion(VK_MAKE_VERSION(1, 0, 0))
                    .apiVersion(VK_API_VERSION_1_0);


            PointerBuffer extensions = glfwGetRequiredInstanceExtensions();
            if (enableValidationLayers){
                PointerBuffer extended = memoryStack.mallocPointer(
                        extensions.remaining() + 1
                );
                extended.put(extensions);
                extended.put(memoryStack.UTF8(EXTDebugUtils.VK_EXT_DEBUG_UTILS_EXTENSION_NAME));
                extended.flip();
                extensions = extended;
            }

            VkInstanceCreateInfo vkInstanceCreateInfo = VkInstanceCreateInfo.calloc(memoryStack)
                    .sType(VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO)
                    .pApplicationInfo(vkApplicationInfo)
                    .ppEnabledExtensionNames(extensions);

            if (enableValidationLayers){
                PointerBuffer pointerBuffer = memoryStack.mallocPointer(VALIDATION_LAYERS.size());
                for (var layer : VALIDATION_LAYERS){
                    pointerBuffer.put(memoryStack.UTF8(layer));
                }
                vkInstanceCreateInfo.ppEnabledLayerNames(pointerBuffer);
            }

            PointerBuffer pointerBuffer = memoryStack.mallocPointer(1);

            int result = vkCreateInstance(vkInstanceCreateInfo, null, pointerBuffer);

            if (result != VK_SUCCESS) {
                throw new RuntimeException("Failed to create vulkan instance");
            }

            this.vkInstance = new VkInstance(pointerBuffer.get(0), vkInstanceCreateInfo);

        }

    }

    public void destroy(){
        if (enableValidationLayers){
            EXTDebugUtils.vkDestroyDebugUtilsMessengerEXT(
                    vkInstance,
                    debugMessenger,
                    null
            );
        }
        if (debugCallback != null){
            debugCallback.free();
        }
        vkDestroyDevice(vkDevice, null);
        vkDestroyInstance(this.vkInstance, null);
    }

    private static final List<String> VALIDATION_LAYERS = List.of(
            "VK_LAYER_KHRONOS_validation"
    );

    private boolean checkValidationLayerSupport(){
        try (MemoryStack memoryStack = MemoryStack.stackPush()){
            IntBuffer intBuffer = memoryStack.callocInt(1);
            vkEnumerateInstanceLayerProperties(intBuffer, null);

            VkLayerProperties.Buffer availableLayers = VkLayerProperties.calloc(intBuffer.get(0), memoryStack);
            vkEnumerateInstanceLayerProperties(intBuffer, availableLayers);

            for (String requestedLayer : VALIDATION_LAYERS) {

                boolean found = false;

                for (VkLayerProperties layer : availableLayers) {
                    if (requestedLayer.equals(layer.layerNameString())) {
                        found = true;
                        break;
                    }
                }

                if (!found) {
                    return false;
                }
            }

            return true;
        }
    }

}
