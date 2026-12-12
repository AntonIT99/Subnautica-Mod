package com.subnautica.equipment;

import com.mojang.serialization.Codec;
import com.subnautica.registry.ModAttachments;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * What a diver has strapped on that Minecraft has no slot for: the tank, and two chips.
 *
 * <p>
 * Subnautica equips a diver from a screen of its own - a tank, a head, a body, gloves, fins and
 * two chips, none of them competing. Minecraft has four armour slots and two hands. Rather than
 * replace vanilla's slots, this holds only the pieces vanilla cannot: the mask stays on the head,
 * the fins on the feet and the suit on the legs, where vanilla renders them on the player and
 * applies their attributes for free. What was left over was the tank, which was squatting in the
 * chest slot where a chestplate belongs, and chips, which had nowhere at all.
 *
 * <p>
 * An immutable record for the same reason {@link com.subnautica.survival.OxygenState} is one: a
 * data attachment only syncs when it is <em>set</em>, so writing a new value and telling the
 * client about it are the same action, and there is no way to change a diver's gear without the
 * client hearing. The client needs to hear: it draws the tank's charge on the HUD and the compass
 * tape from a chip, neither of which it can ask the server for per frame.
 */
public record DiveGear(List<ItemStack> items)
{
    public static final int TANK = 0;
    public static final int CHIP_ONE = 1;
    public static final int CHIP_TWO = 2;
    public static final int SIZE = 3;

    /** Nothing equipped. The state of a fresh diver, and of one who has just respawned. */
    public static final DiveGear EMPTY = new DiveGear(List.of(ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY));

    public static final Codec<DiveGear> CODEC = ItemStack.OPTIONAL_CODEC.listOf().xmap(DiveGear::of, DiveGear::items);

    public static final StreamCodec<RegistryFriendlyByteBuf, DiveGear> STREAM_CODEC = ItemStack.OPTIONAL_STREAM_CODEC.apply(ByteBufCodecs.list(SIZE)).map(DiveGear::of, DiveGear::items);

    /**
     * Builds a gear set of exactly {@link #SIZE} slots from whatever length it is handed.
     *
     * <p>
     * Tolerating the wrong length is not defensiveness for its own sake: a save written before a
     * slot was added, or by a version that had one more, must load into something rather than
     * throwing a diver's tank away on login. Extra slots are dropped and missing ones come back
     * empty.
     */
    public static DiveGear of(List<ItemStack> stacks)
    {
        List<ItemStack> fitted = new ArrayList<>(SIZE);
        for (int slot = 0; slot < SIZE; slot++)
        {
            fitted.add(slot < stacks.size() ? stacks.get(slot).copy() : ItemStack.EMPTY);
        }
        return new DiveGear(List.copyOf(fitted));
    }

    public ItemStack get(int slot)
    {
        return slot >= 0 && slot < items.size() ? items.get(slot) : ItemStack.EMPTY;
    }

    /** The same gear with one slot replaced. */
    public DiveGear with(int slot, ItemStack stack)
    {
        List<ItemStack> changed = new ArrayList<>(items);
        changed.set(slot, stack.copy());
        return new DiveGear(List.copyOf(changed));
    }

    public boolean isEmpty()
    {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    /**
     * What an entity is wearing, or {@link #EMPTY} for anything that cannot wear gear.
     *
     * <p>
     * Takes a {@link LivingEntity} rather than a player so that the survival loop and its tests
     * can keep asking one question of one kind of thing. Only players carry the attachment, so
     * everything else answers "nothing", which is the truth.
     */
    public static DiveGear of(LivingEntity entity)
    {
        return entity.hasData(ModAttachments.DIVE_GEAR.get()) ? entity.getData(ModAttachments.DIVE_GEAR.get()) : EMPTY;
    }

    public static void set(LivingEntity entity, DiveGear gear)
    {
        entity.setData(ModAttachments.DIVE_GEAR.get(), gear);
    }
}
