package com.bmt.kaleidoscope_world_liquor.compat.rei;

import com.bmt.kaleidoscope_world_liquor.init.ModBlocks;
import com.bmt.kaleidoscope_world_liquor.init.ModRecipes;
import com.bmt.kaleidoscope_world_liquor.compat.FreezerDisplayItems;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ItemLike;

public final class ModREIClientPlugin implements REIClientPlugin {
    private static final CategoryIdentifier<RecipeDisplay> FREEZER =
            CategoryIdentifier.of("kaleidoscope_world_liquor", "freezer");

    @Override
    public void registerCategories(CategoryRegistry registry) {
        registry.add(new Category(FREEZER, ModBlocks.FREEZER,
                Component.translatable("block.kaleidoscope_world_liquor.freezer")));
        registry.addWorkstations(FREEZER, EntryStacks.of(ModBlocks.FREEZER));
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        var recipes = level.recipeAccess().getSynchronizedRecipes();
        for (var holder : recipes.getAllOfType(ModRecipes.FREEZER_RECIPE_TYPE)) {
            var recipe = holder.value();
            var inputs = new ArrayList<EntryIngredient>();
            BuiltInRegistries.FLUID.get(recipe.fluid()).ifPresent(fluid -> {
                var bucket = FreezerDisplayItems.findBucketFor(fluid.value());
                inputs.add(bucket.isEmpty() || recipe.fluidAmount() != 1000 ? EntryIngredients.of(fluid.value(), recipe.transferAmount())
                        : EntryIngredients.of(bucket));
            });
            recipe.ingredients().stream().filter(ingredient -> !ingredient.isEmpty())
                    .map(EntryIngredients::ofIngredient).forEach(inputs::add);
            recipe.extractIngredient().map(EntryIngredients::ofIngredient).ifPresent(inputs::add);
            registry.add(new RecipeDisplay(FREEZER, holder.id().identifier(), inputs,
                    EntryIngredients.of(recipe.result()),
                    Component.translatable("jei.kaleidoscope_world_liquor.freezer.freeze_time", recipe.craftTime() / 20)));
        }
    }

    private static final class RecipeDisplay extends BasicDisplay {
        private final CategoryIdentifier<RecipeDisplay> category;
        private final Component duration;

        RecipeDisplay(CategoryIdentifier<RecipeDisplay> category, Identifier id, List<EntryIngredient> inputs,
                      EntryIngredient output, Component duration) {
            super(inputs, List.of(output), Optional.of(id));
            this.category = category;
            this.duration = duration;
        }

        @Override
        public CategoryIdentifier<?> getCategoryIdentifier() {
            return category;
        }

        // These displays are built locally from recipes already synchronized by Fabric.
        @Override
        public DisplaySerializer<RecipeDisplay> getSerializer() {
            return null;
        }
    }

    private record Category(CategoryIdentifier<RecipeDisplay> category, ItemLike workstation,
                            Component title) implements DisplayCategory<RecipeDisplay> {
        @Override
        public CategoryIdentifier<RecipeDisplay> getCategoryIdentifier() {
            return category;
        }

        @Override
        public Component getTitle() {
            return title;
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(workstation);
        }

        @Override
        public int getDisplayWidth(RecipeDisplay display) {
            return 150;
        }

        @Override
        public int getDisplayHeight() {
            return 70;
        }

        @Override
        public List<Widget> setupDisplay(RecipeDisplay display, Rectangle bounds) {
            var widgets = new ArrayList<Widget>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int x = bounds.getCenterX();
            int y = bounds.getCenterY() - (display.duration == null ? 8 : 15);
            var inputs = display.getInputEntries();
            int columns = Math.max(1, (inputs.size() + 1) / 2);
            for (int i = 0; i < inputs.size(); i++) {
                int left = x - 35 - (columns - 1) * 9 + i % columns * 18;
                int top = y + (inputs.size() == 1 ? 0 : i / columns * 18 - 9);
                widgets.add(Widgets.createSlot(new Point(left, top)).entries(inputs.get(i)).markInput());
            }
            widgets.add(Widgets.createArrow(new Point(x + 5, y)));
            widgets.add(Widgets.createSlot(new Point(x + 42, y))
                    .entries(display.getOutputEntries().get(0)).markOutput());
            if (display.duration != null) {
                widgets.add(Widgets.createLabel(new Point(x, bounds.getMaxY() - 16), display.duration)
                        .color(0xff555555, 0xffaaaaaa).noShadow());
            }
            return widgets;
        }
    }
}
