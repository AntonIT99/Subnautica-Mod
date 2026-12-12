package com.subnautica.gametest;

import com.subnautica.Subnautica;
import com.subnautica.equipment.DiveGear;
import com.subnautica.equipment.DiveGearContainer;
import com.subnautica.equipment.SwimCharge;
import com.subnautica.item.ChipItem;
import com.subnautica.item.DivingGear;
import com.subnautica.item.FlashlightItem;
import com.subnautica.item.OxygenTankItem;
import com.subnautica.item.PoweredItem;
import com.subnautica.registry.ModItems;
import com.subnautica.survival.AirSource;
import com.subnautica.survival.AirSources;
import com.subnautica.survival.TankHandoff;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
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

    /** A tank with a charge on it, since every test here needs two or three of them. */
    private static ItemStack tank(int charge)
    {
        ItemStack stack = ModItems.OXYGEN_TANK.toStack();
        OxygenTankItem.setCharge(stack, charge);
        return stack;
    }

    @GameTest(template = "empty")
    public static void aSpentTankHandsOffToTheFullestSpare(GameTestHelper helper)
    {
        LivingEntity diver = wearer(helper);
        ItemStack spent = tank(0);
        diver.setItemSlot(EquipmentSlot.CHEST, spent);
        SimpleContainer carried = new SimpleContainer(tank(100), tank(300));

        helper.assertTrue(TankHandoff.handOff(diver, carried), "no spare was taken");

        ItemStack worn = diver.getItemBySlot(EquipmentSlot.CHEST);
        helper.assertValueEqual(OxygenTankItem.charge(worn), 300, "the charge of the tank now worn");
        // The spent tank goes where the spare came from, and the tank left behind is untouched:
        // nothing is merged, nothing is topped up, nothing disappears.
        helper.assertTrue(carried.getItem(1) == spent, "the spent tank did not take the spare's place");
        helper.assertValueEqual(OxygenTankItem.charge(carried.getItem(0)), 100, "the other spare's charge");

        diver.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aMarkedSpareWinsOverAFullerOne(GameTestHelper helper)
    {
        LivingEntity diver = wearer(helper);
        diver.setItemSlot(EquipmentSlot.CHEST, tank(0));
        ItemStack marked = tank(100);
        TankHandoff.toggleMark(marked);
        SimpleContainer carried = new SimpleContainer(tank(300), marked);

        helper.assertTrue(TankHandoff.handOff(diver, carried), "no spare was taken");

        // The mark is an instruction, not a hint: guessing better than the player is not the
        // rule's job, even when the other tank holds three times as much.
        helper.assertValueEqual(OxygenTankItem.charge(diver.getItemBySlot(EquipmentSlot.CHEST)), 100, "the charge of the tank now worn");

        diver.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void nothingChargedMeansNoSwap(GameTestHelper helper)
    {
        LivingEntity diver = wearer(helper);
        ItemStack spent = tank(0);
        diver.setItemSlot(EquipmentSlot.CHEST, spent);
        SimpleContainer carried = new SimpleContainer(tank(0), ItemStack.EMPTY, ModItems.TITANIUM.toStack());

        helper.assertFalse(TankHandoff.handOff(diver, carried), "an empty tank was offered as a spare");
        helper.assertTrue(diver.getItemBySlot(EquipmentSlot.CHEST) == spent, "the worn tank was swapped for nothing");

        diver.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theAutomaticSwapWaitsForTheDimensionToOptIn(GameTestHelper helper)
    {
        // The test world is an ordinary dimension, and nothing is opted in there by default, so
        // this is the switch answering for real rather than a mocked one.
        helper.assertFalse(TankHandoff.shouldHandOff(tank(0), helper.getLevel()), "a dimension that never opted in swapped tanks anyway");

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

    /**
     * Ticks for a wearer to notice what it is wearing. Equipment attribute modifiers are applied
     * when {@code LivingEntity} detects the change on its own tick, not when the slot is written,
     * so a test that reads the attribute in the same tick reads the value from before the gear
     * went on - and passes or fails for the wrong reason.
     */
    private static final int EQUIP_TICKS = 3;

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void finsAreAnAttributeRatherThanCodeOfOurs(GameTestHelper helper)
    {
        LivingEntity diver = wearer(helper);
        double bare = diver.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY);

        diver.setItemSlot(EquipmentSlot.FEET, ModItems.ULTRA_GLIDE_FINS.toStack());

        helper.startSequence().thenExecuteAfter(EQUIP_TICKS, () ->
        {
            // The value vanilla's own travel code reads. Going through the attribute is what makes
            // the fins work with sprint-swimming, currents and Dolphin's Grace without this mod
            // writing a line about any of them.
            helper.assertTrue(diver.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY) > bare + 0.4, "ultra glide fins did not move the water movement attribute");

            diver.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);
        }).thenExecuteAfter(EQUIP_TICKS, () ->
        {
            helper.assertTrue(diver.getAttributeValue(Attributes.WATER_MOVEMENT_EFFICIENCY) == bare, "taking the fins off left their speed behind");
            diver.discard();
        }).thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void capacityIsPaidForInSpeed(GameTestHelper helper)
    {
        LivingEntity diver = wearer(helper);
        double bare = diver.getAttributeValue(Attributes.MOVEMENT_SPEED);

        diver.setItemSlot(EquipmentSlot.CHEST, ModItems.ULTRA_HIGH_CAPACITY_O2_TANK.toStack());

        helper.startSequence().thenExecuteAfter(EQUIP_TICKS, () ->
        {
            helper.assertTrue(diver.getAttributeValue(Attributes.MOVEMENT_SPEED) < bare, "the heaviest tank cost nothing to wear");

            // The point of the Lightweight tier: the same ninety seconds as the high capacity
            // tank, bought with materials instead of with speed.
            diver.setItemSlot(EquipmentSlot.CHEST, ModItems.LIGHTWEIGHT_HIGH_CAPACITY_O2_TANK.toStack());
        }).thenExecuteAfter(EQUIP_TICKS, () ->
        {
            helper.assertTrue(diver.getAttributeValue(Attributes.MOVEMENT_SPEED) == bare, "the lightweight tank slowed the diver down");
            helper.assertValueEqual(AirSources.active(diver).map(AirSource::capacity).orElse(0), 1800, "the lightweight tank's capacity");
            diver.discard();
        }).thenSucceed();
    }

    @GameTest(template = "empty")
    public static void theSuitIsDivingGearAsWellAsArmour(GameTestHelper helper)
    {
        LivingEntity diver = wearer(helper);

        diver.setItemSlot(EquipmentSlot.LEGS, ModItems.REINFORCED_DIVE_SUIT.toStack());
        helper.assertValueEqual(DivingGear.bonusFor(diver), 10, "safe depth bonus from the suit");

        // Gear adds up across slots, which is the whole reason the survival loop asks an interface
        // instead of looking at one slot.
        diver.setItemSlot(EquipmentSlot.HEAD, ModItems.REBREATHER.toStack());
        helper.assertValueEqual(DivingGear.bonusFor(diver), 50, "safe depth bonus from suit and rebreather together");

        diver.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void swimChargeFillsAToolAndStopsWhenItIsFull(GameTestHelper helper)
    {
        ItemStack seaglide = ModItems.SEAGLIDE.toStack();
        PoweredItem.setCharge(seaglide, 10);

        helper.assertValueEqual(SwimCharge.charge(seaglide), SwimCharge.UNITS_PER_TICK, "charge added to a part-used seaglide");
        helper.assertValueEqual(PoweredItem.charge(seaglide), 10 + SwimCharge.UNITS_PER_TICK, "the seaglide's charge after a tick of swimming");

        // A full tool and an empty hand are equally silent, which is what the ticker reads to
        // decide whether to try the other hand.
        PoweredItem.setCharge(seaglide, ((PoweredItem) seaglide.getItem()).capacity());
        helper.assertValueEqual(SwimCharge.charge(seaglide), 0, "charge forced into a full seaglide");
        helper.assertValueEqual(SwimCharge.charge(ItemStack.EMPTY), 0, "charge put into an empty hand");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aFlashlightGoesOutWhenItRunsDry(GameTestHelper helper)
    {
        ItemStack torch = ModItems.FLASHLIGHT.toStack();
        FlashlightItem.setLit(torch, true);
        PoweredItem.setCharge(torch, 1);

        helper.assertTrue(FlashlightItem.isShining(torch), "a lit flashlight with charge was not shining");

        // One tick of burning is all it has left. The next one takes it below the drain, and the
        // lamp switches itself off rather than sitting lit and useless.
        torch.getItem().inventoryTick(torch, helper.getLevel(), wearer(helper), 0, false);
        helper.assertFalse(FlashlightItem.isShining(torch), "a flat flashlight was still shining");

        helper.succeed();
    }

    /** A diver with something in a gear slot, since every gear test starts that way. */
    private static LivingEntity wearerWith(GameTestHelper helper, int slot, ItemStack stack)
    {
        LivingEntity diver = wearer(helper);
        DiveGear.set(diver, DiveGear.of(diver).with(slot, stack));
        return diver;
    }

    @GameTest(template = "empty")
    public static void theGearTankIsBreathedFromBeforeAChestOne(GameTestHelper helper)
    {
        LivingEntity diver = wearer(helper);

        // A world from before the gear screen has its tanks in chest slots, and they keep working.
        diver.setItemSlot(EquipmentSlot.CHEST, ModItems.OXYGEN_TANK.toStack());
        helper.assertValueEqual(AirSources.active(diver).map(AirSource::capacity).orElse(0), 600, "the capacity of a tank worn the old way");

        // With both, the gear slot is the one the loop drains, which has to be the one the HUD
        // draws too - they ask this same method, which is why there is only one of it.
        DiveGear.set(diver, DiveGear.of(diver).with(DiveGear.TANK, ModItems.HIGH_CAPACITY_O2_TANK.toStack()));
        helper.assertValueEqual(AirSources.active(diver).map(AirSource::capacity).orElse(0), 1800, "the capacity of the tank in the gear slot");

        diver.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gearSlotsTakeOnlyWhatBelongsInThem(GameTestHelper helper)
    {
        helper.assertTrue(DiveGearContainer.fits(DiveGear.TANK, ModItems.OXYGEN_TANK.toStack()), "the tank slot refused a tank");
        helper.assertFalse(DiveGearContainer.fits(DiveGear.TANK, ModItems.COMPASS.toStack()), "the tank slot took a chip");
        helper.assertTrue(DiveGearContainer.fits(DiveGear.CHIP_ONE, ModItems.COMPASS.toStack()), "a chip slot refused a chip");
        helper.assertFalse(DiveGearContainer.fits(DiveGear.CHIP_TWO, ModItems.SEAGLIDE.toStack()), "a chip slot took a seaglide");
        // Empty always fits, because taking an item out is putting nothing in.
        helper.assertTrue(DiveGearContainer.fits(DiveGear.TANK, ItemStack.EMPTY), "a slot refused to be emptied");

        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aChipWorksInItsSlotAndNowhereElse(GameTestHelper helper)
    {
        LivingEntity diver = wearer(helper);

        helper.assertFalse(ChipItem.installed(diver, ChipItem::showsHeading), "a bare diver had a compass");

        // In a hand it is a trinket. That is the whole reason chips waited for a slot.
        diver.setItemSlot(EquipmentSlot.MAINHAND, ModItems.COMPASS.toStack());
        helper.assertFalse(ChipItem.installed(diver, ChipItem::showsHeading), "a held compass counted as installed");

        // Either slot: which one the player chose is their business.
        DiveGear.set(diver, DiveGear.of(diver).with(DiveGear.CHIP_TWO, ModItems.COMPASS.toStack()));
        helper.assertTrue(ChipItem.installed(diver, ChipItem::showsHeading), "an installed compass did nothing");

        diver.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void aSpentGearTankHandsOffWithoutOpeningTheScreen(GameTestHelper helper)
    {
        LivingEntity diver = wearerWith(helper, DiveGear.TANK, tank(0));
        SimpleContainer carried = new SimpleContainer(tank(250));

        helper.assertTrue(TankHandoff.handOff(TankHandoff.wornSlot(diver), carried), "no spare was taken for a gear tank");
        helper.assertValueEqual(OxygenTankItem.charge(DiveGear.of(diver).get(DiveGear.TANK)), 250, "the charge of the tank now in the gear slot");
        helper.assertValueEqual(OxygenTankItem.charge(carried.getItem(0)), 0, "the spent tank was not put back where the spare came from");

        diver.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void theWornSlotIsWhicheverOneHoldsTheTank(GameTestHelper helper)
    {
        LivingEntity bare = wearer(helper);
        helper.assertTrue(TankHandoff.wornSlot(bare).get().isEmpty(), "a diver with no tank was found wearing one");

        // Falls back to the armour slot, which is what keeps an old world's tanks swapping.
        bare.setItemSlot(EquipmentSlot.CHEST, tank(0));
        helper.assertTrue(TankHandoff.wornSlot(bare).get().getItem() instanceof OxygenTankItem, "the chest tank was not found");

        LivingEntity equipped = wearerWith(helper, DiveGear.TANK, tank(40));
        helper.assertValueEqual(OxygenTankItem.charge(TankHandoff.wornSlot(equipped).get()), 40, "the charge of the tank the handoff would replace");

        bare.discard();
        equipped.discard();
        helper.succeed();
    }
}
