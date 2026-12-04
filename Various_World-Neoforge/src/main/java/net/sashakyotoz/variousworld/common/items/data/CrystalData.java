package net.sashakyotoz.variousworld.common.items.data;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;

import java.util.Optional;

public record CrystalData(Optional<ItemStackTemplate> crystal, int crystalDurability) {
    public static final Codec<CrystalData> CODEC = RecordCodecBuilder.create(
            instance -> instance.group(
                    ItemStackTemplate.CODEC.lenientOptionalFieldOf("crystal_stack").forGetter(CrystalData::crystal),
                    Codec.INT.fieldOf("crystal_durability").forGetter(CrystalData::crystalDurability)
            ).apply(instance, CrystalData::new)
    );

    public CrystalData(ItemStack crystalStack, int crystalDurability) {
        this(crystalStack.isEmpty() ? Optional.empty() : Optional.of(ItemStackTemplate.fromNonEmptyStack(crystalStack)), crystalDurability);
    }

    public ItemStack crystalStack() {
        return this.crystal.map(ItemStackTemplate::create).orElse(ItemStack.EMPTY);
    }
}