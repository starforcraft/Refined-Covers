package com.ultramega.refinedcovers.neoforge.datagen;

import com.ultramega.refinedcovers.neoforge.datagen.model.ModelProviders;
import com.ultramega.refinedcovers.neoforge.datagen.recipe.MainRecipeProvider;
import com.ultramega.refinedcovers.neoforge.datagen.tag.BlockTagsProvider;

import net.minecraft.data.DataGenerator;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.data.event.GatherDataEvent;

import static com.ultramega.refinedcovers.common.RefinedCovers.MOD_ID;

@EventBusSubscriber(modid = MOD_ID)
public final class DataGenerators {
    private DataGenerators() {
    }

    @SubscribeEvent
    public static void onGatherData(final GatherDataEvent.Client e) {
        final DataGenerator generator = e.getGenerator();
        final DataGenerator.PackGenerator pack = generator.getVanillaPack(true);
        pack.addProvider(ModelProviders::new);
        pack.addProvider(output -> new MainRecipeProvider.Runner(output, e.getLookupProvider()));
        pack.addProvider(output -> new BlockTagsProvider(output, e.getLookupProvider()));
    }
}
