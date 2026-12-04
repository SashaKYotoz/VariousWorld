package net.sashakyotoz.variousworld.common;

import com.google.common.base.Predicate;
import com.mojang.datafixers.util.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.FeatureSorter;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.util.Lazy;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.sashakyotoz.variousworld.VariousWorld;
import net.sashakyotoz.variousworld.common.blocks.BlockUtils;
import net.sashakyotoz.variousworld.common.config.ModConfigController;
import net.sashakyotoz.variousworld.common.items.data.CrystalData;
import net.sashakyotoz.variousworld.common.items.data.SupplyCrystalData;
import net.sashakyotoz.variousworld.init.*;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentLinkedQueue;

@EventBusSubscriber
public class OnActionsTrigger {
    private static final String[] GEMSMITHING_APPLYING_CLASSES = {
            "sword",
            "axe",
            "hoe",
            "shovel"
    };

    private static final Collection<AbstractMap.SimpleEntry<Runnable, Integer>> workQueue = new ConcurrentLinkedQueue<>();

    public static void queueServerWork(int tick, Runnable action) {
        workQueue.add(new AbstractMap.SimpleEntry<>(action, tick));
    }

    public static boolean isInstanceOfAny(Item item) {
        for (String s : GEMSMITHING_APPLYING_CLASSES) {
            if (item.getDescriptionId().contains(s))
                return true;
        }
        return false;
    }

    public static void returnDefaultStack(ItemStack stack, LivingEntity entity) {
        ItemStack tmpStack = stack.getItem().getDefaultInstance();
        tmpStack.setCount(stack.getCount());
        tmpStack.setDamageValue(stack.getDamageValue());
        for (EquipmentSlot value : EquipmentSlot.values()) {
            if (entity.getItemBySlot(value).equals(stack))
                entity.setItemSlot(value, tmpStack);
        }
    }

    public static ItemStack returnDefaultStack(ItemStack stack) {
        ItemStack tmpStack = stack.getItem().getDefaultInstance();
        tmpStack.setCount(Math.max(1, stack.getCount()));
        tmpStack.setDamageValue(stack.getDamageValue());
        return tmpStack;
    }


    public static ItemStack returnStackWithGem(ItemStack stack, ItemStack gem) {
        ItemStack supplyGemStack = VWItems.SUPPLY_CRYSTAL.toStack();
        String toolName = getToolName(stack);
        if (ModConfigController.CRYSTALING_CONFIG_VALUES != null && isInstanceOfAny(stack.getItem()) && stack.has(VWMiscRegistries.CRYSTAL_DATA.get())) {
            for (ModConfigController.GemsmithingSetting setting : ModConfigController.CRYSTALING_CONFIG_VALUES) {
                if (gem.getItem().equals(setting.item().build())) {
                    supplyGemStack.set(VWMiscRegistries.SUPPLY_CRYSTAL_DATA.get(), new SupplyCrystalData(gem, toolName));
                    stack.set(VWMiscRegistries.CRYSTAL_DATA.get(), new CrystalData(supplyGemStack, setting.durability()));
                    break;
                }
            }
        }
        return stack;
    }

    public static String getToolName(ItemStack stack) {
        String toolName;
        switch (stack.getItem().getDescriptionId()) {
            case String s when s.contains("sword") -> toolName = "sword";
            case String s when s.contains("pickaxe") -> toolName = "pickaxe";
            case String s when s.contains("axe") && !s.contains("pick") -> toolName = "axe";
            case String s when s.contains("hoe") -> toolName = "hoe";
            case String s when s.contains("shovel") -> toolName = "shovel";
            default -> toolName = "";
        }
        return toolName;
    }

    public static void spawnParticle(ParticleOptions type, Level level, double x, double y, double z, float modifier) {
        for (int i = 0; i < 360; i++) {
            if (i % 20 == 0)
                level.addParticle(type, x + 0.5, y, z + 0.5, Math.cos(i) * 0.25d * modifier, 0.2d, Math.sin(i) * 0.25d * modifier);
        }
    }

    public static boolean isMovingOnLand(LivingEntity entity) {
        return entity.onGround() && entity.getDeltaMovement().horizontalDistanceSqr() > 1.0E-6D;
    }

    public static ArrayList<BlockPos> findBlocksInRegion(Level level, BlockPos min, BlockPos max,
                                                         Predicate<BlockState> matcher, int maxResults) {
        ArrayList<BlockPos> found = new ArrayList<>();
        final int minX = Math.min(min.getX(), max.getX());
        final int maxX = Math.max(min.getX(), max.getX());
        final int columnMinY = Math.max(-63, Math.min(min.getY(), max.getY()));
        final int maxY = Math.max(min.getY(), max.getY());
        final int minZ = Math.min(min.getZ(), max.getZ());
        final int maxZ = Math.max(min.getZ(), max.getZ());
        BlockPos.MutableBlockPos mpos = new BlockPos.MutableBlockPos();
        for (int x = minX; x <= maxX; x++) {
            for (int z = minZ; z <= maxZ; z++) {
                int topY = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
                int columnMaxY = Math.min(maxY, topY);
                if (columnMinY > columnMaxY) continue;
                for (int y = columnMaxY; y >= columnMinY; y--) {
                    mpos.set(x, y, z);
                    BlockState state = level.getBlockState(mpos);
                    if (matcher.test(state)) {
                        found.add(mpos.immutable());
                        if (maxResults > 0 && found.size() >= maxResults) return found;
                    }
                }
            }
        }
        return found;
    }

    @SubscribeEvent
    public static void tick(ServerTickEvent.Post event) {
        List<AbstractMap.SimpleEntry<Runnable, Integer>> actions = new ArrayList<>();
        workQueue.forEach(work -> {
            work.setValue(work.getValue() - 1);
            if (work.getValue() == 0)
                actions.add(work);
        });
        actions.forEach(e -> e.getKey().run());
        workQueue.removeAll(actions);
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        BlockState state = event.getLevel().getBlockState(event.getPos());
        BlockPos pos = event.getPos();
        Level level = event.getLevel();
        if (BlockUtils.isReclamited(state) && getToolName(stack).equals("pickaxe")) {
            if (level.isClientSide()) {
                level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, VWBlocks.RECLAIMITE_CRYSTAL.get().defaultBlockState()), pos.getX(), pos.getY(), pos.getZ(), 0.0D, 0.0D, 0.0D);
                level.playLocalSound(pos, SoundEvents.MEDIUM_AMETHYST_BUD_BREAK, SoundSource.BLOCKS, 1, 0.4f, true);
            }
            level.setBlockAndUpdate(pos, state.setValue(BlockUtils.RECLAMITE_SHARDED, false));
            event.getEntity().drop(VWItems.RECLAIMITE_SHARD.toStack(), false);
        }
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        MinecraftServer server = event.getServer();
        Registry<DimensionType> dimensionTypeRegistry = server.registryAccess().lookupOrThrow(Registries.DIMENSION_TYPE);
        Registry<LevelStem> levelStemTypeRegistry = server.registryAccess().lookupOrThrow(Registries.LEVEL_STEM);
        Registry<Biome> biomeRegistry = server.registryAccess().lookupOrThrow(Registries.BIOME);
        for (LevelStem levelStem : levelStemTypeRegistry.stream().toList()) {
            DimensionType dimensionType = levelStem.type().value();
            if (dimensionType == dimensionTypeRegistry.getOrThrow(BuiltinDimensionTypes.OVERWORLD).value()) {
                ChunkGenerator chunkGenerator = levelStem.generator();
                if (chunkGenerator.getBiomeSource() instanceof MultiNoiseBiomeSource noiseSource) {
                    List<Pair<Climate.ParameterPoint, Holder<Biome>>> parameters = new ArrayList<>(noiseSource.parameters().values());
                    parameters.removeIf(pair -> pair.getSecond().unwrapKey().map(key -> key.identifier().getNamespace().equals(VariousWorld.MOD_ID)).orElse(false));
                    if (ModConfigController.MOD_CONFIG_VALUES != null && ModConfigController.MOD_CONFIG_VALUES.do_crystalline_forest()) {
                        parameters.add(new Pair<>(new Climate.ParameterPoint(Climate.Parameter.span(0.35f, 0.7f), Climate.Parameter.span(-0.25f, 0.35f), Climate.Parameter.span(0.1f, 0.5f), Climate.Parameter.span(-0.125f, 0.35f),
                                Climate.Parameter.point(0f), Climate.Parameter.span(-0.64f, 0.28f), 0), biomeRegistry.getOrThrow(VWBiomes.CRYSTALLINE_FOREST)));
                        parameters.add(new Pair<>(new Climate.ParameterPoint(Climate.Parameter.span(0.35f, 0.7f), Climate.Parameter.span(-0.25f, 0.35f), Climate.Parameter.span(0.1f, 0.5f), Climate.Parameter.span(-0.125f, 0.35f),
                                Climate.Parameter.point(1f), Climate.Parameter.span(-0.64f, 0.28f), 0), biomeRegistry.getOrThrow(VWBiomes.CRYSTALLINE_FOREST)));
                    }
                    if (ModConfigController.MOD_CONFIG_VALUES != null && ModConfigController.MOD_CONFIG_VALUES.do_blue_jacaranda_meadow()) {
                        parameters.add(new Pair<>(new Climate.ParameterPoint(Climate.Parameter.span(0.45f, 0.9f), Climate.Parameter.span(-0.125f, 0.65f), Climate.Parameter.span(0.2f, 0.7f), Climate.Parameter.span(-0.25f, 0.5f),
                                Climate.Parameter.point(0f), Climate.Parameter.span(-0.56f, 0.46f), 0), biomeRegistry.getOrThrow(VWBiomes.BLUE_JACARANDA_MEADOW)));
                        parameters.add(new Pair<>(new Climate.ParameterPoint(Climate.Parameter.span(0.45f, 0.9f), Climate.Parameter.span(-0.125f, 0.65f), Climate.Parameter.span(0.2f, 0.7f), Climate.Parameter.span(-0.25f, 0.5f),
                                Climate.Parameter.point(1f), Climate.Parameter.span(-0.56f, 0.46f), 0), biomeRegistry.getOrThrow(VWBiomes.BLUE_JACARANDA_MEADOW)));
                    }
                    if (ModConfigController.MOD_CONFIG_VALUES != null && ModConfigController.MOD_CONFIG_VALUES.do_reclamite_caves()) {
                        parameters.add(new Pair<>(new Climate.ParameterPoint(Climate.Parameter.span(-1f, 1f), Climate.Parameter.span(0.5f, 1f), Climate.Parameter.span(-0.5f, 0.5f), Climate.Parameter.span(0f, 0.75f),
                                Climate.Parameter.span(0.6f, 1.1f), Climate.Parameter.span(-1f, 1f), 0), biomeRegistry.getOrThrow(VWBiomes.RECLAIMITE_CAVES)));
                    }
                    Optional<Holder<MultiNoiseBiomeSourceParameterList>> preset = noiseSource.parameters.right();
                    if (preset.isPresent()) {
                        preset.get().value().parameters = new Climate.ParameterList<>(parameters);
                        chunkGenerator.biomeSource = MultiNoiseBiomeSource.createFromPreset(preset.get());
                    } else {
                        chunkGenerator.biomeSource = MultiNoiseBiomeSource.createFromList(new Climate.ParameterList<>(parameters));
                    }
                    chunkGenerator.featuresPerStep = Lazy.of(() -> FeatureSorter.buildFeaturesPerStep(List.copyOf(chunkGenerator.biomeSource.possibleBiomes()), biome -> chunkGenerator.generationSettingsGetter.apply(biome).features(), true));
                }
                if (chunkGenerator instanceof NoiseBasedChunkGenerator noiseGenerator) {
                    NoiseGeneratorSettings noiseGeneratorSettings = noiseGenerator.settings.value();
                    SurfaceRules.RuleSource currentRuleSource = noiseGeneratorSettings.surfaceRule();
                    SurfaceRules.RuleSource crystallineRule = VWBiomes.preliminarySurfaceRule(VWBiomes.CRYSTALLINE_FOREST, VWBlocks.CRYSTALIC_GRASS_BLOCK.get().defaultBlockState(),
                            VWBlocks.DIRT_WITH_CRYSTALS.get().defaultBlockState(), VWBlocks.DIRT_WITH_CRYSTALS.get().defaultBlockState());
                    SurfaceRules.RuleSource jacarandaRule = VWBiomes.preliminarySurfaceRule(VWBiomes.BLUE_JACARANDA_MEADOW, Blocks.GRASS_BLOCK.defaultBlockState(),
                            Blocks.COARSE_DIRT.defaultBlockState(), Blocks.CLAY.defaultBlockState());
                    if (currentRuleSource instanceof SurfaceRules.SequenceRuleSource sequenceRuleSource) {
                        List<SurfaceRules.RuleSource> surfaceRules = new ArrayList<>(sequenceRuleSource.sequence());
                        surfaceRules.removeIf(rule -> rule.equals(crystallineRule) || rule.equals(jacarandaRule));
                        surfaceRules.add(0, crystallineRule);
                        surfaceRules.add(1, jacarandaRule);
                        NoiseGeneratorSettings moddedNoiseGeneratorSettings = new NoiseGeneratorSettings(noiseGeneratorSettings.noiseSettings(), noiseGeneratorSettings.defaultBlock(), noiseGeneratorSettings.defaultFluid(),
                                noiseGeneratorSettings.noiseRouter(), SurfaceRules.sequence(surfaceRules.toArray(SurfaceRules.RuleSource[]::new)), noiseGeneratorSettings.spawnTarget(), noiseGeneratorSettings.seaLevel(),
                                noiseGeneratorSettings.disableMobGeneration(), noiseGeneratorSettings.aquifersEnabled(), noiseGeneratorSettings.oreVeinsEnabled(), noiseGeneratorSettings.useLegacyRandomSource());
                        if (noiseGenerator.settings instanceof Holder.Reference<NoiseGeneratorSettings> reference)
                            reference.value = moddedNoiseGeneratorSettings;
                        else
                            noiseGenerator.settings = new Holder.Direct<>(moddedNoiseGeneratorSettings, DataComponentMap.EMPTY);
                    }
                }
            }
        }
    }
}