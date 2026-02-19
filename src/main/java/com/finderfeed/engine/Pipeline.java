package com.finderfeed.engine;

import com.finderfeed.utils.RenderUtils;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.system.NativeResource;
import org.lwjgl.vulkan.*;

import java.util.ArrayList;
import java.util.List;

import static org.lwjgl.vulkan.VK11.*;

public class Pipeline {

    private TheDevice theDevice;

    private Config config;

    private long vertexShaderModule;
    private long fragmentShaderModule;

    private long graphicsPipeline;

    public Pipeline(TheDevice device, String shaderName, Config config){
        this.config = config;
        this.theDevice = device;
        this.init(device, shaderName,config);
    }

    private void init(TheDevice device, String shaderName, Config config){
        byte[] vertexShader = RenderUtils.readFile("shaders/compiled/vertex/" + shaderName + ".spv");
        byte[] fragmentShader = RenderUtils.readFile("shaders/compiled/fragment/" + shaderName + ".spv");
        this.vertexShaderModule = this.createShaderModule(device,"Vertex: " + shaderName, vertexShader);
        this.fragmentShaderModule = this.createShaderModule(device,"Fragment: " + shaderName, fragmentShader);

        //11 25  https://www.youtube.com/watch?v=ecMcXW6MSYU&list=PL8327DO66nu9qYVKLDmdLW_84-yE4auCR&index=6

        try (MemoryStack memoryStack = MemoryStack.stackPush()){

            VkPipelineShaderStageCreateInfo.Buffer shaderStages = VkPipelineShaderStageCreateInfo.calloc(2, memoryStack);

            shaderStages.get(0)
                    .sType(VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO)
                    .stage(VK_SHADER_STAGE_VERTEX_BIT)
                    .module(vertexShaderModule)
                    .pName(memoryStack.UTF8("main"))
                    .flags(0)
                    .pNext(MemoryUtil.NULL);

            shaderStages.get(1)
                    .sType(VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO)
                    .stage(VK_SHADER_STAGE_FRAGMENT_BIT)
                    .module(fragmentShaderModule)
                    .pName(memoryStack.UTF8("main"))
                    .flags(0)
                    .pNext(MemoryUtil.NULL);

            VkPipelineVertexInputStateCreateInfo vertexInputInfo = VkPipelineVertexInputStateCreateInfo.calloc(memoryStack)
                    .sType(VK_STRUCTURE_TYPE_PIPELINE_VERTEX_INPUT_STATE_CREATE_INFO)
                    .pVertexAttributeDescriptions(null)
                    .pVertexBindingDescriptions(null)
                    ;

            VkGraphicsPipelineCreateInfo.Buffer info = VkGraphicsPipelineCreateInfo.calloc(1, memoryStack)
                    .sType(VK_STRUCTURE_TYPE_GRAPHICS_PIPELINE_CREATE_INFO)
                    .stageCount(2)
                    .pStages(shaderStages)
                    .pVertexInputState(vertexInputInfo)
                    .pInputAssemblyState(config.inputAssemblyStateCreateInfo)
                    .pViewportState(config.viewportInfo)
                    .pRasterizationState(config.rasterizationInfo)
                    .pColorBlendState(config.colorBlendInfo)
                    .pDepthStencilState(config.depthStencilInfo)
                    .pMultisampleState(config.multisampleInfo)
                    .pDynamicState(null)
                    .layout(config.pipelineLayout)
                    .renderPass(config.renderPass)
                    .subpass(config.subpass)
                    .basePipelineIndex(-1)
                    .basePipelineHandle(VK_NULL_HANDLE)
                    ;

            long[] pipeline = new long[1];
            if (vkCreateGraphicsPipelines(device.vkDevice, VK_NULL_HANDLE, info, null, pipeline) != VK_SUCCESS){
                throw new RuntimeException("Graphics pipeline failed to create");
            }
            this.graphicsPipeline = pipeline[0];
        }



    }

    private long createShaderModule(TheDevice device, String debugName, byte[] shaderData){
        try (MemoryStack memoryStack = MemoryStack.stackPush()){
            VkShaderModuleCreateInfo info = VkShaderModuleCreateInfo.calloc(memoryStack)
                    .sType(VK_STRUCTURE_TYPE_SHADER_MODULE_CREATE_INFO)
                    .pCode(memoryStack.bytes(shaderData))
                    ;

            long[] shaderModule = new long[1];
            if (vkCreateShaderModule(device.vkDevice, info, null, shaderModule) != VK_SUCCESS){
                throw new RuntimeException("Failed to create shader module: " + debugName);
            }
            return shaderModule[0];
        }
    }

    public static class Config {

        public VkPipelineInputAssemblyStateCreateInfo inputAssemblyStateCreateInfo;
        public VkViewport.Buffer viewport;
        public VkRect2D.Buffer scissor;
        public VkPipelineViewportStateCreateInfo viewportInfo;
        public  VkPipelineRasterizationStateCreateInfo rasterizationInfo;
        public  VkPipelineMultisampleStateCreateInfo multisampleInfo;
        public  VkPipelineColorBlendAttachmentState.Buffer colorBlendAttachment;
        public  VkPipelineColorBlendStateCreateInfo colorBlendInfo;
        public  VkPipelineDepthStencilStateCreateInfo depthStencilInfo;

        public long pipelineLayout = VK_NULL_HANDLE;
        public long renderPass = VK_NULL_HANDLE;
        public int subpass = 0;


        private List<NativeResource> toBeFreed = new ArrayList<>();

        public Config(int width, int height){
            inputAssemblyStateCreateInfo = VkPipelineInputAssemblyStateCreateInfo.calloc();
            inputAssemblyStateCreateInfo.sType(VK_STRUCTURE_TYPE_PIPELINE_INPUT_ASSEMBLY_STATE_CREATE_INFO);
            inputAssemblyStateCreateInfo.topology(VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST);
            inputAssemblyStateCreateInfo.primitiveRestartEnable(false);

            viewport = VkViewport.calloc(1);
            viewport.width(width)
                    .height(height)
                    .minDepth(0)
                    .maxDepth(1)
                    .x(0)
                    .y(0);

            VkOffset2D offset = VkOffset2D.calloc().set(0,0);
            VkExtent2D extent = VkExtent2D.calloc().width(width).height(height);
            scissor = VkRect2D.calloc(1)
                    .offset(offset)
                    .extent(extent);
            toBeFreed.add(offset);
            toBeFreed.add(extent);

            viewportInfo = VkPipelineViewportStateCreateInfo.calloc()
                    .sType(VK_STRUCTURE_TYPE_PIPELINE_VIEWPORT_STATE_CREATE_INFO)
                    .viewportCount(1)
                    .pViewports(viewport)
                    .scissorCount(1)
                    .pScissors(scissor);

            rasterizationInfo = VkPipelineRasterizationStateCreateInfo.calloc()
                    .depthClampEnable(false)
                    .rasterizerDiscardEnable(false)
                    .polygonMode(VK_POLYGON_MODE_FILL)
                    .lineWidth(1)
                    .cullMode(VK_CULL_MODE_NONE)
                    .frontFace(VK_FRONT_FACE_CLOCKWISE)
                    .depthBiasEnable(false)
                    .depthBiasConstantFactor(0)
                    .depthBiasClamp(0)
                    .depthBiasSlopeFactor(0)
            ;

            multisampleInfo = VkPipelineMultisampleStateCreateInfo.calloc()
                    .sType(VK_STRUCTURE_TYPE_PIPELINE_MULTISAMPLE_STATE_CREATE_INFO)
                    .sampleShadingEnable(false)
                    .rasterizationSamples(VK_SAMPLE_COUNT_1_BIT)
                    .minSampleShading(1f)
                    .pSampleMask(null)
                    .alphaToCoverageEnable(false)
                    .alphaToOneEnable(false)
            ;

            colorBlendAttachment = VkPipelineColorBlendAttachmentState.calloc(1)
                    .colorWriteMask(VK_COLOR_COMPONENT_R_BIT |  VK_COLOR_COMPONENT_G_BIT | VK_COLOR_COMPONENT_B_BIT | VK_COLOR_COMPONENT_A_BIT)
                    .blendEnable(false)
                    .srcColorBlendFactor(VK_BLEND_FACTOR_ONE)
                    .dstColorBlendFactor(VK_BLEND_FACTOR_ZERO)
                    .colorBlendOp(VK_BLEND_OP_ADD)
                    .srcAlphaBlendFactor(VK_BLEND_FACTOR_ONE)
                    .dstAlphaBlendFactor(VK_BLEND_FACTOR_ZERO)
                    .alphaBlendOp(VK_BLEND_OP_ADD)
            ;

            colorBlendInfo = VkPipelineColorBlendStateCreateInfo.calloc()
                    .sType(VK_STRUCTURE_TYPE_PIPELINE_COLOR_BLEND_STATE_CREATE_INFO)
                    .logicOpEnable(false)
                    .logicOp(VK_LOGIC_OP_COPY)
                    .attachmentCount(1)
                    .pAttachments(colorBlendAttachment)
                    .blendConstants(0,0)
                    .blendConstants(1,0)
                    .blendConstants(2,0)
                    .blendConstants(3,0)
            ;

            depthStencilInfo = VkPipelineDepthStencilStateCreateInfo.calloc()
                    .sType(VK_STRUCTURE_TYPE_PIPELINE_DEPTH_STENCIL_STATE_CREATE_INFO)
                    .depthTestEnable(true)
                    .depthWriteEnable(true)
                    .depthCompareOp(VK_COMPARE_OP_LESS_OR_EQUAL)
                    .depthBoundsTestEnable(false)
                    .minDepthBounds(0)
                    .maxDepthBounds(1)
                    .stencilTestEnable(false)
            ;

        }


        public void free(){

            inputAssemblyStateCreateInfo.free();
            viewport.free();
            scissor.free();
            viewportInfo.free();
            rasterizationInfo.free();
            multisampleInfo.free();
            colorBlendAttachment.free();
            colorBlendInfo.free();
            depthStencilInfo.free();

            for (var freeable : toBeFreed){
                freeable.free();
            }
        }

    }


}
