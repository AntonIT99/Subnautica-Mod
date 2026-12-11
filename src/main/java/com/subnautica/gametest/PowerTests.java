package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.item.PoweredItem;
import com.subnautica.item.SeaglideItem;
import com.subnautica.registry.ModItems;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Charge: that it survives being put away, and that spending it moves someone.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PowerTests
{
    private PowerTests()
    {}

    @GameTest(template = "empty")
    public static void chargeSurvivesBeingPutAway(GameTestHelper helper)
    {
        ItemStack battery = ModItems.BATTERY.toStack();
        // A battery nobody has used yet is a full battery, so a crafted one is worth having.
        helper.assertValueEqual(PoweredItem.charge(battery), 100, "the charge of an unused battery");

        PoweredItem.setCharge(battery, 64);

        // What a chest does to an item, and what a world save does: write it out and read it back.
        Tag written = battery.save(helper.getLevel().registryAccess());
        ItemStack restored = ItemStack.parse(helper.getLevel().registryAccess(), written).orElseThrow();

        helper.assertValueEqual(PoweredItem.charge(restored), 64, "charge after a save and load");

        // Two batteries are two charges, not one shared number.
        ItemStack other = ModItems.BATTERY.toStack();
        PoweredItem.setCharge(other, 12);
        helper.assertValueEqual(PoweredItem.charge(battery), 64, "the first battery's charge");
        helper.assertValueEqual(PoweredItem.charge(other), 12, "the second battery's charge");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theGlideSpendsChargeToMoveSomeone(GameTestHelper helper)
    {
        LivingEntity diver = helper.spawn(EntityType.ARMOR_STAND, new BlockPos(1, 1, 1));
        ItemStack glide = ModItems.SEAGLIDE.toStack();
        SeaglideItem item = (SeaglideItem) glide.getItem();
        PoweredItem.setCharge(glide, 2);
        diver.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);

        helper.assertTrue(item.propel(diver, glide), "the glide refused to run on a full charge");
        helper.assertValueEqual(PoweredItem.charge(glide), 1, "charge after one tick of thrust");
        helper.assertTrue(diver.getDeltaMovement().length() > 0.0, "thrust moved nobody");

        // The last unit, then nothing: an empty glide must not keep pushing for free.
        helper.assertTrue(item.propel(diver, glide), "the glide refused its last unit");
        helper.assertValueEqual(PoweredItem.charge(glide), 0, "charge once spent");
        helper.assertFalse(item.propel(diver, glide), "an empty glide still pushed");

        diver.discard();
        helper.succeed();
    }
}
