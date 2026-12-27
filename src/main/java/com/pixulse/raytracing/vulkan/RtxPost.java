// SPDX-License-Identifier: GPL-3.0-only
package com.pixulse.raytracing.vulkan;

import org.lwjglx.vulkan.PostPass;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.*;

import java.nio.ByteBuffer;

import static org.lwjgl.vulkan.VK14.*;
import static org.lwjglx.vulkan.PostPass.Context.check;

/** Linear-light bloom and display rendering. All levels are ordered on the graphics queue. */
public final class RtxPost implements PostPass {
    private static final int SIZE = 17;
    private Context context;
    private final long[] levels = new long[4];
    private final boolean bloom = !"false".equalsIgnoreCase(System.getProperty("fish.rtx.bloom"));
    private final boolean grade = !"false".equalsIgnoreCase(System.getProperty("fish.rtx.grade"));
    private final float ev = stops(System.getProperty("fish.rtx.ev","0"));
    private static final int LUT_BYTES = SIZE*SIZE*SIZE*16;
    private long descriptors, pool, set, layout, pipeline;


    public static float stops(String value) {
        try {
            float f = Float.parseFloat(value);
            if (Float.isFinite(f)) return Math.clamp(f,-5,5);
        } catch (NumberFormatException ignored) {}
        return 0;
    }

    // Display-linear Rec.709. Keep neutral midtones, tint the toe and shoulder independently.
    public static void bake(ByteBuffer data) {
        for (int b=0;b<SIZE;b++) for (int g=0;g<SIZE;g++) for (int r=0;r<SIZE;r++) {
            float red = r/16f, green = g/16f, blue = b/16f;
            float y = .2126f*red + .7152f*green + .0722f*blue;
            float split = y*(1-y)*(2*y-1);
            data.putFloat(Math.clamp(y + (red-y)*1.04f + .085f*split,0,1))
                    .putFloat(Math.clamp(y + (green-y)*1.04f,0,1))
                    .putFloat(Math.clamp(y + (blue-y)*1.04f - .11f*split,0,1)).putFloat(1);
        }
        data.flip();
    }

    @Override public void create(Context t) {
        context = t;
        long lut = t.storageBuffer(LUT_BYTES, RtxPost::bake);
        int w = t.width(), h = t.height();
        for (int i = 0; i < levels.length; i++)
            levels[i] = t.storageImage(w=(w+1)/2, h=(h+1)/2);
        try (var stack = MemoryStack.stackPush()) {
            var out = stack.mallocLong(1);
            var bindings = VkDescriptorSetLayoutBinding.calloc(7, stack);
            for (int i=0;i<7;i++) bindings.get(i).binding(i).descriptorCount(1)
                    .descriptorType(i==6 ? VK_DESCRIPTOR_TYPE_STORAGE_BUFFER : VK_DESCRIPTOR_TYPE_STORAGE_IMAGE)
                    .stageFlags(VK_SHADER_STAGE_COMPUTE_BIT);
            check(vkCreateDescriptorSetLayout(context.device(),VkDescriptorSetLayoutCreateInfo.calloc(stack).sType$Default()
                    .pBindings(bindings),null,out),"Create post descriptors");
            descriptors = out.get(0);
            var sizes = VkDescriptorPoolSize.calloc(2,stack);
            sizes.get(0).type(VK_DESCRIPTOR_TYPE_STORAGE_IMAGE).descriptorCount(6);
            sizes.get(1).type(VK_DESCRIPTOR_TYPE_STORAGE_BUFFER).descriptorCount(1);
            check(vkCreateDescriptorPool(context.device(),VkDescriptorPoolCreateInfo.calloc(stack).sType$Default()
                    .maxSets(1).pPoolSizes(sizes),null,out),"Create post pool");
            pool = out.get(0);
            check(vkAllocateDescriptorSets(context.device(),VkDescriptorSetAllocateInfo.calloc(stack).sType$Default()
                    .descriptorPool(pool).pSetLayouts(stack.longs(descriptors)),out),"Allocate post descriptors");
            set = out.get(0);
            var writes = VkWriteDescriptorSet.calloc(7,stack);
            for (int i=0;i<7;i++) {
                var write = writes.get(i).sType$Default().dstSet(set).dstBinding(i).descriptorCount(1)
                        .descriptorType(bindings.get(i).descriptorType());
                if (i==6) {
                    var buffer = VkDescriptorBufferInfo.calloc(1,stack);
                    buffer.get(0).buffer(lut).range(LUT_BYTES);
                    write.pBufferInfo(buffer);
                } else {
                    var image = VkDescriptorImageInfo.calloc(1,stack);
                    image.get(0).imageView(i==0 ? t.hdrView() : i==5 ? t.exposureView() : levels[i-1])
                            .imageLayout(VK_IMAGE_LAYOUT_GENERAL);
                    write.pImageInfo(image);
                }
            }
            vkUpdateDescriptorSets(context.device(),writes,null);
            var push = VkPushConstantRange.calloc(1,stack);
            push.get(0).stageFlags(VK_SHADER_STAGE_COMPUTE_BIT).size(16);
            check(vkCreatePipelineLayout(context.device(),VkPipelineLayoutCreateInfo.calloc(stack).sType$Default()
                    .pSetLayouts(stack.longs(descriptors)).pPushConstantRanges(push),null,out),"Create post layout");
            layout = out.get(0);
            pipeline = context.compile(layout,"rtx_post.comp.spv");
            System.out.println("FishLoader RTX histogram bloom=" + bloom + " grade=" + grade + " EV=" + ev + " HDR10=" + context.hdr10());
        }
    }

    @Override public void apply(VkCommandBuffer cmd, boolean srgb) {
        try (var stack = MemoryStack.stackPush()) {
            context.begin(cmd);
            vkCmdBindPipeline(cmd,VK_PIPELINE_BIND_POINT_COMPUTE,pipeline);
            vkCmdBindDescriptorSets(cmd,VK_PIPELINE_BIND_POINT_COMPUTE,layout,0,stack.longs(set),null);
            var params = stack.ints(0,(grade?1:0)|(bloom?2:0)|(srgb?4:0)|(context.hdr10()?8:0),Float.floatToIntBits(ev),0);
            for (int level=bloom ? 1 : 5;level<=5;level++) {
                context.barrier(cmd);
                int scale = level==5 ? 1 : 1<<level;
                params.put(0,level);
                vkCmdPushConstants(cmd,layout,VK_SHADER_STAGE_COMPUTE_BIT,0,params);
                vkCmdDispatch(cmd,(context.width()+8*scale-1)/(8*scale),(context.height()+8*scale-1)/(8*scale),1);
            }
            context.end(cmd);
        }
    }

    @Override public void close() {
        if (pipeline!=0) vkDestroyPipeline(context.device(),pipeline,null);
        if (layout!=0) vkDestroyPipelineLayout(context.device(),layout,null);
        if (pool!=0) vkDestroyDescriptorPool(context.device(),pool,null);
        if (descriptors!=0) vkDestroyDescriptorSetLayout(context.device(),descriptors,null);
    }
}
