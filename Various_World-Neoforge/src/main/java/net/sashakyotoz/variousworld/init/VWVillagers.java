package net.sashakyotoz.variousworld.init;

import com.google.common.collect.ImmutableSet;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.villager.VillagerProfession;
import net.minecraft.world.entity.npc.villager.VillagerType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.sashakyotoz.variousworld.VariousWorld;

public class VWVillagers {
    public static final DeferredRegister<PoiType> POI_TYPES =
            DeferredRegister.create(BuiltInRegistries.POINT_OF_INTEREST_TYPE, VariousWorld.MOD_ID);
    public static final DeferredRegister<VillagerProfession> VILLAGER_PROFESSIONS =
            DeferredRegister.create(BuiltInRegistries.VILLAGER_PROFESSION, VariousWorld.MOD_ID);
    public static final DeferredRegister<VillagerType> VILLAGER_TYPES =
            DeferredRegister.create(BuiltInRegistries.VILLAGER_TYPE, VariousWorld.MOD_ID);

    public static final Holder<PoiType> GEMSMITHER_POI = POI_TYPES.register("gemsmither_poi",
            () -> new PoiType(ImmutableSet.copyOf(VWBlocks.GEMSMITH_TABLE.get().getStateDefinition().getPossibleStates()), 1, 1));
    public static final Holder<PoiType> ARTIFACTOLOGIST_POI = POI_TYPES.register("artifactologist_poi",
            () -> new PoiType(ImmutableSet.copyOf(VWBlocks.ARTIFACT_TABLE.get().getStateDefinition().getPossibleStates()), 1, 1));

    public static final Holder<VillagerProfession> GEMSMITHER = VILLAGER_PROFESSIONS.register("gemsmither",
            () -> new VillagerProfession(Component.literal("gemsmither"), holder -> holder.value() == GEMSMITHER_POI.value(),
                    poiTypeHolder -> poiTypeHolder.value() == GEMSMITHER_POI.value(), ImmutableSet.of(), ImmutableSet.of(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, tradeSets(Registries.TRADE_SET, "gemsmither", 5)));
    public static final Holder<VillagerProfession> ARTIFACTOLOGIST = VILLAGER_PROFESSIONS.register("artifactologist",
            () -> new VillagerProfession(Component.literal("artifactologist"), holder -> holder.value() == ARTIFACTOLOGIST_POI.value(),
                    poiTypeHolder -> poiTypeHolder.value() == ARTIFACTOLOGIST_POI.value(), ImmutableSet.of(), ImmutableSet.of(),
                    SoundEvents.VILLAGER_WORK_CLERIC, tradeSets(Registries.TRADE_SET, "artifactologist", 4)));

    public static final Holder<VillagerType> CRYSTALLINE = VILLAGER_TYPES.register("crystalline", VillagerType::new);

    private static <T> Int2ObjectOpenHashMap<ResourceKey<T>> tradeSets(ResourceKey<? extends Registry<T>> registry, String profession, int maxLevel) {
        Int2ObjectOpenHashMap<ResourceKey<T>> tradeSets = new Int2ObjectOpenHashMap<>();
        for (int level = 1; level <= maxLevel; level++)
            tradeSets.put(level, ResourceKey.create(registry, VariousWorld.createVWLocation(profession + "/level_" + level)));
        return tradeSets;
    }

    public static void register(IEventBus bus) {
        POI_TYPES.register(bus);
        VILLAGER_PROFESSIONS.register(bus);
        VILLAGER_TYPES.register(bus);
    }
}
