package net.sashakyotoz.variousworld.common.items.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

import java.util.Optional;

public record SupplyCrystalData(Optional<ItemStackTemplate> crystal, String toolType) {
    public static final Codec<SupplyCrystalData> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    ItemStackTemplate.CODEC.lenientOptionalFieldOf("crystal_stack").forGetter(SupplyCrystalData::crystal),
                    Codec.STRING.fieldOf("tool_type").forGetter(SupplyCrystalData::toolType)
            ).apply(instance, SupplyCrystalData::new)
    );

    public SupplyCrystalData(ItemStack crystalStack, String toolType) {
        this(crystalStack.isEmpty() ? Optional.empty() : Optional.of(ItemStackTemplate.fromNonEmptyStack(crystalStack)), toolType);
    }

    public ItemStack crystalStack() {
        return this.crystal.map(ItemStackTemplate::create).orElse(ItemStack.EMPTY);
    }
}