package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.entity.Boneshark;
import com.subnautica.entity.Crabsquid;
import com.subnautica.entity.Fauna;
import com.subnautica.item.FlashlightItem;
import com.subnautica.item.PoweredItem;
import com.subnautica.registry.ModEntities;
import com.subnautica.registry.ModItems;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.animal.Cod;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Supplier;

/**
 * The grand reef's two large hunters: the boneshark, which charges, and the crabsquid, whose pulse
 * empties every battery near it when a light is shone at it.
 *
 * <p>
 * Both are far longer than the arena is wide, so each here is shrunk to a quarter, as
 * {@code docs/porting-creatures.md} says to; neither the charge nor the pulse depends on size.
 * Armour stands stand in for divers: the pulse is written against anything that carries items, so
 * it needs no player, and a stand holds a flashlight and faces where it is turned.
 */
@GameTestHolder(Subnautica.MOD_ID)
@PrefixGameTestTemplate(false)
public final class GrandReefHunterTests
{
    private GrandReefHunterTests()
    {}

    private static void flood(GameTestHelper helper)
    {
        for (int x = 1; x <= 7; x++)
        {
            for (int z = 1; z <= 7; z++)
            {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                for (int y = 2; y <= 8; y++)
                {
                    helper.setBlock(new BlockPos(x, y, z), Blocks.WATER);
                }
            }
        }
    }

    private static <T extends Fauna> T still(GameTestHelper helper, EntityType<T> kind, BlockPos at)
    {
        T creature = helper.spawn(kind, at);
        creature.setSize(0.25F);
        creature.setNoAi(true);
        return creature;
    }

    /** With a target eight blocks off and in sight, it throws itself at it. */
    @GameTest(template = "basin", timeoutTicks = 200)
    public static void aBonesharkChargesFromRange(GameTestHelper helper)
    {
        flood(helper);
        Boneshark shark = still(helper, ModEntities.BONESHARK.get(), new BlockPos(1, 3, 1));
        Cod prey = helper.spawn(EntityType.COD, new BlockPos(7, 3, 7));
        prey.setNoAi(true);
        shark.setTarget(prey);
        helper.succeedWhen(() -> helper.assertTrue(shark.isCharging(), "the boneshark never charged a target eight blocks off"));
    }

    /** One of its own it only butts: a bite, and it lets go. */
    @GameTest(template = "basin")
    public static void aBonesharkLetsGoOfItsOwnKindAfterABite(GameTestHelper helper)
    {
        flood(helper);
        Boneshark biter = still(helper, ModEntities.BONESHARK.get(), new BlockPos(3, 3, 3));
        Boneshark bitten = still(helper, ModEntities.BONESHARK.get(), new BlockPos(4, 3, 3));
        biter.setTarget(bitten);
        helper.assertTrue(biter.doHurtTarget(bitten), "the bite did not land");
        helper.assertTrue(biter.getTarget() == null, "the boneshark kept after one of its own after biting it");
        helper.succeed();
    }

    /** A stand at {@code at} holding {@code held}, turned to look at {@code point}. */
    private static ArmorStand holding(GameTestHelper helper, BlockPos at, ItemStack held, Vec3 point)
    {
        ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, at);
        stand.setNoGravity(true);
        stand.setItemSlot(EquipmentSlot.MAINHAND, held);
        Vec3 towards = point.subtract(stand.getEyePosition());
        float yaw = (float) (Mth.atan2(-towards.x, towards.z) * Mth.RAD_TO_DEG);
        float pitch = (float) (-Mth.atan2(towards.y, towards.horizontalDistance()) * Mth.RAD_TO_DEG);
        stand.setYRot(yaw);
        stand.setYHeadRot(yaw);
        stand.setYBodyRot(yaw);
        stand.setXRot(pitch);
        return stand;
    }

    private static ItemStack litFlashlight()
    {
        ItemStack light = ModItems.FLASHLIGHT.toStack();
        FlashlightItem.setLit(light, true);
        return light;
    }

    /**
     * A lit flashlight held on it sets off the pulse, and the pulse empties not only that light but a
     * battery held by someone else nearby; and each is owed its charge back.
     */
    @GameTest(template = "basin", timeoutTicks = 200)
    public static void aLightShoneAtACrabsquidEmptiesEveryBatteryNear(GameTestHelper helper)
    {
        flood(helper);
        Crabsquid squid = still(helper, ModEntities.CRABSQUID.get(), new BlockPos(5, 2, 5));
        Vec3 middle = squid.getBoundingBox().getCenter();
        ArmorStand diver = holding(helper, new BlockPos(1, 2, 1), litFlashlight(), middle);
        ItemStack battery = ModItems.BATTERY.toStack();
        PoweredItem.setCharge(battery, 80);
        ArmorStand bystander = helper.spawn(EntityType.ARMOR_STAND, new BlockPos(7, 2, 2));
        bystander.setNoGravity(true);
        bystander.setItemSlot(EquipmentSlot.OFFHAND, battery);
        helper.assertTrue(Crabsquid.shinesAt(diver, middle), "a stand turned to face the crabsquid with a lit flashlight does not count as shining at it");
        helper.succeedWhen(() ->
        {
            ItemStack light = diver.getMainHandItem();
            ItemStack held = bystander.getOffhandItem();
            helper.assertTrue(PoweredItem.charge(light) == 0 && PoweredItem.isDisrupted(light), "the flashlight shone at it was not emptied: " + PoweredItem.charge(light));
            helper.assertTrue(PoweredItem.charge(held) == 0 && PoweredItem.isDisrupted(held), "the battery nearby was not emptied: " + PoweredItem.charge(held));
        });
    }

    /** No light, or a light pointed elsewhere, is not a light shone at it. */
    @GameTest(template = "basin")
    public static void onlyALightPointedAtItCounts(GameTestHelper helper)
    {
        flood(helper);
        Crabsquid squid = still(helper, ModEntities.CRABSQUID.get(), new BlockPos(5, 2, 5));
        Vec3 middle = squid.getBoundingBox().getCenter();
        ArmorStand dark = holding(helper, new BlockPos(1, 2, 1), ModItems.FLASHLIGHT.toStack(), middle);
        ArmorStand away = holding(helper, new BlockPos(1, 2, 3), litFlashlight(), middle.add(-20.0D, 0.0D, -20.0D));
        helper.assertFalse(Crabsquid.shinesAt(dark, middle), "a flashlight that is off counted as shining");
        helper.assertFalse(Crabsquid.shinesAt(away, middle), "a flashlight pointed away counted as shining at it");
        helper.succeed();
    }

    /**
     * What a pulse takes comes back when its time comes and not before, on top of what was put in
     * meanwhile and no further than full; and a second pulse loses nothing.
     */
    @GameTest(template = "empty")
    public static void aPulsesChargeComesBackOnTime(GameTestHelper helper)
    {
        ItemStack battery = ModItems.BATTERY.toStack();
        PoweredItem.setCharge(battery, 60);
        PoweredItem.disrupt(battery, 100L);
        helper.assertValueEqual(PoweredItem.charge(battery), 0, "charge straight after a pulse");
        ModItems.BATTERY.get().recharge(battery, 30);
        PoweredItem.disrupt(battery, 150L);
        helper.assertFalse(PoweredItem.restore(battery, 149L), "the charge came back before its time");
        helper.assertTrue(PoweredItem.restore(battery, 150L), "the charge did not come back on time");
        helper.assertValueEqual(PoweredItem.charge(battery), 90, "charge given back after two pulses");
        helper.assertFalse(PoweredItem.isDisrupted(battery), "the pulse was still held after it was given back");

        PoweredItem.disrupt(battery, 10L);
        ModItems.BATTERY.get().recharge(battery, 50);
        PoweredItem.restore(battery, 10L);
        helper.assertValueEqual(PoweredItem.charge(battery), 100, "a battery topped up while it was out came back over full");
        helper.succeed();
    }

    /** Both spawn with a variant and a box their length could fill, at any natural size. */
    @GameTest(template = "empty")
    public static void everyGrandReefHunterGetsASaneBox(GameTestHelper helper)
    {
        helper.setBlock(new BlockPos(1, 1, 1), Blocks.WATER);
        ServerLevel level = helper.getLevel();
        record Expected(Supplier<? extends EntityType<? extends Fauna>> kind, float width, float minHeight, float maxHeight)
        {}
        List<Expected> kinds = List.of(new Expected(ModEntities.BONESHARK, 4.0F, 2.0F, 4.7F), new Expected(ModEntities.CRABSQUID, 4.0F, 3.0F, 4.7F));
        for (Expected expected : kinds)
        {
            Fauna creature = helper.spawn(expected.kind().get(), new BlockPos(1, 1, 1));
            creature.finalizeSpawn(level, level.getCurrentDifficultyAt(creature.blockPosition()), MobSpawnType.NATURAL, null);
            String name = expected.kind().get().toShortString();
            float size = creature.size();
            helper.assertTrue(creature.variant() != null, name + " spawned without a variant");
            helper.assertTrue(Math.abs(creature.getBbWidth() - expected.width() * size) < 0.01F, name + " has a box " + creature.getBbWidth() + " wide at size " + size);
            helper.assertTrue(creature.getBbHeight() >= expected.minHeight() && creature.getBbHeight() <= expected.maxHeight(), name + " has a box " + creature.getBbHeight() + " tall");
        }
        helper.succeed();
    }
}
