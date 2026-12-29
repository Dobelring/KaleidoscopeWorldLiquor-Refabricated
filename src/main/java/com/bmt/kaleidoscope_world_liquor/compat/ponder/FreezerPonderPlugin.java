package com.bmt.kaleidoscope_world_liquor.compat.ponder;

import com.bmt.kaleidoscope_world_liquor.KaleidoscopeWorldLiquor;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.resources.ResourceLocation;

public final class FreezerPonderPlugin implements PonderPlugin {
    private static final ResourceLocation COMPONENT = KaleidoscopeWorldLiquor.id("freezer");

    public static void init() {
        PonderIndex.addPlugin(new FreezerPonderPlugin());
    }

    @Override
    public String getModId() {
        return KaleidoscopeWorldLiquor.MODID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.forComponents(COMPONENT).addStoryBoard("freezer/introduction", FreezerScenes::introduction);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        // Older releases of the base mod have no Ponder categories.
        ResourceLocation tag = ResourceLocation.fromNamespaceAndPath("kaleidoscope_tavern", "brewing");
        if (PonderIndex.streamPlugins().anyMatch(plugin -> tag.getNamespace().equals(plugin.getModId()))) {
            helper.addToTag(tag).add(COMPONENT);
        }
    }
}
