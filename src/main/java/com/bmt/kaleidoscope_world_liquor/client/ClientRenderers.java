package com.bmt.kaleidoscope_world_liquor.client;

import com.bmt.kaleidoscope_world_liquor.client.render.block.BarCabinetBlockEntityRender;
import com.bmt.kaleidoscope_world_liquor.client.render.block.BarCellarCabinetBlockEntityRender;
import com.bmt.kaleidoscope_world_liquor.client.render.block.FreezerBlockEntityRender;
import com.bmt.kaleidoscope_world_liquor.event.MusicDiscEvents;
import com.bmt.kaleidoscope_world_liquor.init.ModBlockEntities;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/**
 * 客户端渲染接线：BER 注册、唱片 tooltip、敌对发光 tick。
 * （吧台凳的座位实体由 tavern 注册 SIT 的 NoopRenderer，本模组不再自建实体。）
 */
public final class ClientRenderers {
    private ClientRenderers() {
    }

    private static <T extends BlockEntity, S extends BlockEntityRenderState> void registerRenderer(
            BlockEntityType<T> type, BlockEntityRendererProvider<T, S> provider) {
        Registry.register(BuiltInClientRegistries.BLOCK_ENTITY_RENDERER,
                BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), provider);
    }

    public static void register() {
        // BER
        registerRenderer(ModBlockEntities.FREEZER_BE, FreezerBlockEntityRender::new);
        registerRenderer(ModBlockEntities.BAR_CABINET_BE, BarCabinetBlockEntityRender::new);
        registerRenderer(ModBlockEntities.BAR_CELLAR_CABINET_BE, BarCellarCabinetBlockEntityRender::new);

        // 唱片 tooltip（"可放置"，暗灰斜体）
        ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
            if (MusicDiscEvents.appendPlaceTooltip(stack)) {
                lines.add(Component.translatable("item.kaleidoscope_world_liquor.music_disc.tooltip")
                        .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            }
        });

        // 冥视发光由 HostileDetectionHandler 负责（onInitializeClient 已注册；
        // 此处不再内联一份——重复注册会绕过 IGlowingEntity 的发光分离机制，每 tick 清掉原版发光来源）
    }
}
