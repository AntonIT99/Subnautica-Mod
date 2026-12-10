package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.item.DivingGear;
import com.subnautica.registry.ModItems;
import com.subnautica.survival.AirSource;
import com.subnautica.survival.AirSources;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * What a diver is wearing, and what the survival loop makes of it.
 *
 * <p>
 * Both tests here exist to catch the same kind of regression: a loop that starts recognising
 * equipment by name. P1 built the air supply around an interface and P5 adds the second tier, so
 * the question worth asking is whether a new item works without the loop having been told about it.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class EquipmentTests
{
    private EquipmentTests()
    {}

    /**
     * Something that can wear equipment, which is all these tests need.
     *
     * <p>
     * Deliberately not {@code makeMockServerPlayerInLevel}. That helper joins a player over a
     * fake connection, and joining runs the initial attachment sync — which refuses to send our
     * oxygen attachment down a channel no client is on, and fails the test for a reason that has
     * nothing to do with equipment. Both things this file checks are written against
     * {@code LivingEntity} precisely so they do not need a player, and testing them with one would
     * hide that.
     */
    private static LivingEntity wearer(GameTestHelper helper)
    {
        return helper.spawn(EntityType.ARMOR_STAND, new BlockPos(1, 1, 1));
    }

    @GameTest(template = "empty")
    public static void anyTankWorksWithoutTheLoopKnowingIt(GameTestHelper helper)
    {
        LivingEntity diver = wearer(helper);

        diver.setItemSlot(EquipmentSlot.CHEST, ModItems.OXYGEN_TANK.toStack());
        helper.assertValueEqual(AirSources.active(diver).map(AirSource::capacity).orElse(0), 600, "the standard tank's capacity");

        // A different item, registered with a different number and nothing else: if the loop had
        // learned the first tank's id, this is where it would come apart.
        diver.setItemSlot(EquipmentSlot.CHEST, ModItems.HIGH_CAPACITY_O2_TANK.toStack());
        helper.assertValueEqual(AirSources.active(diver).map(AirSource::capacity).orElse(0), 1800, "the high capacity tank's capacity");

        diver.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
        helper.assertTrue(AirSources.active(diver).isEmpty(), "a bare chest still supplied air");

        diver.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void wornGearMovesTheSafeDepth(GameTestHelper helper)
    {
        LivingEntity diver = wearer(helper);

        helper.assertValueEqual(DivingGear.bonusFor(diver), 0, "safe depth bonus with nothing worn");

        diver.setItemSlot(EquipmentSlot.HEAD, ModItems.DIVING_MASK.toStack());
        helper.assertValueEqual(DivingGear.bonusFor(diver), 20, "safe depth bonus from the mask");

        diver.setItemSlot(EquipmentSlot.HEAD, ModItems.REBREATHER.toStack());
        helper.assertValueEqual(DivingGear.bonusFor(diver), 40, "safe depth bonus from the rebreather");

        // A tank grants no depth, and must not be mistaken for gear that does.
        diver.setItemSlot(EquipmentSlot.CHEST, ModItems.HIGH_CAPACITY_O2_TANK.toStack());
        helper.assertValueEqual(DivingGear.bonusFor(diver), 40, "a tank changed the safe depth");

        diver.discard();
        helper.succeed();
    }
}
