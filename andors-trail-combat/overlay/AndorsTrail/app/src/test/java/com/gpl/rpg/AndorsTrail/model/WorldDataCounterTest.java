package com.gpl.rpg.AndorsTrail.model;

import org.junit.Test;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import static org.junit.Assert.assertEquals;

/** Confirms that integer Blood Power counters survive the existing save format. */
public class WorldDataCounterTest {
    @Test
    public void abilityPurchasesRequireRankPointsAndNoDuplicate() {
        assertEquals(false, com.gpl.rpg.AndorsTrail.controller.VampirismController.mayUnlockAbility(1, 1, 0, 1));
        assertEquals(false, com.gpl.rpg.AndorsTrail.controller.VampirismController.mayUnlockAbility(2, 0, 0, 1));
        assertEquals(true, com.gpl.rpg.AndorsTrail.controller.VampirismController.mayUnlockAbility(2, 1, 0, 1));
        assertEquals(false, com.gpl.rpg.AndorsTrail.controller.VampirismController.mayUnlockAbility(2, 1, 1, 1));
        assertEquals(true, com.gpl.rpg.AndorsTrail.controller.VampirismController.mayUnlockAbility(3, 1, 1, 2));
        assertEquals(false, com.gpl.rpg.AndorsTrail.controller.VampirismController.mayUnlockAbility(3, 1, 0, 4));
    }

    @Test
    public void predatorSensesUsesNativeFiniteFiveRoundCountdown() {
        assertEquals(5, com.gpl.rpg.AndorsTrail.controller.VampirismController.remainingSensesRounds(100, 95));
        assertEquals(4, com.gpl.rpg.AndorsTrail.controller.VampirismController.remainingSensesRounds(100, 96));
        assertEquals(1, com.gpl.rpg.AndorsTrail.controller.VampirismController.remainingSensesRounds(100, 99));
        assertEquals(0, com.gpl.rpg.AndorsTrail.controller.VampirismController.remainingSensesRounds(100, 100));
        assertEquals(0, com.gpl.rpg.AndorsTrail.controller.VampirismController.remainingSensesRounds(100, 105));
        assertEquals(true, com.gpl.rpg.AndorsTrail.model.ability.ActorCondition.isTemporaryEffect(
                com.gpl.rpg.AndorsTrail.controller.VampirismController.PREDATORS_SENSES_ROUNDS));
        assertEquals(false, com.gpl.rpg.AndorsTrail.model.ability.ActorCondition.isTemporaryEffect(
                com.gpl.rpg.AndorsTrail.model.ability.ActorCondition.DURATION_FOREVER));
    }

    @Test
    public void crimsonClawsChargesDoNotDecayWithWorldRounds() {
        // Claws are measured in successful hits, not Senses-like world rounds.
        WorldData saved = new WorldData();
        saved.setCounter("vampire_crimson_claws_charges", 3);
        saved.tickWorldTime(5);
        assertEquals(3, saved.getCounter("vampire_crimson_claws_charges", 0));
        saved.setCounter("vampire_crimson_claws_charges", 2);
        saved.tickWorldTime(10);
        assertEquals(2, saved.getCounter("vampire_crimson_claws_charges", 0));
        saved.setCounter("vampire_crimson_claws_charges", 0);
        assertEquals(0, saved.getCounter("vampire_crimson_claws_charges", -1));
    }

    @Test
    public void crimsonClawsBonusIsResolvedOnceAndShownOnOverview() {
        com.gpl.rpg.AndorsTrail.util.Range base = new com.gpl.rpg.AndorsTrail.util.Range(25, 21);
        com.gpl.rpg.AndorsTrail.util.Range boosted =
                com.gpl.rpg.AndorsTrail.controller.VampirismController.getDisplayedCrimsonClawsDamage(base, 3);
        assertEquals(23, boosted.current);
        assertEquals(27, boosted.max);
        // UI must not mutate base damage; the combat resolver adds the actual +2.
        assertEquals(21, base.current);
        assertEquals(25, base.max);
        com.gpl.rpg.AndorsTrail.util.Range expired =
                com.gpl.rpg.AndorsTrail.controller.VampirismController.getDisplayedCrimsonClawsDamage(base, 0);
        assertEquals(21, expired.current);
        assertEquals(25, expired.max);
        assertEquals(19, com.gpl.rpg.AndorsTrail.controller.VampirismController.applyCrimsonClawsHitBonus(17, true));
        assertEquals(17, com.gpl.rpg.AndorsTrail.controller.VampirismController.applyCrimsonClawsHitBonus(17, false));
    }

    @Test
    public void vampirePowerIconsUseSameCrimsonArtworkOnOverview() {
        assertEquals(com.gpl.rpg.AndorsTrail.R.drawable.ui_icon_vampire_claws,
                com.gpl.rpg.AndorsTrail.view.VampireConditionIconHelper.getIconResource(
                        com.gpl.rpg.AndorsTrail.controller.VampirismController.CONDITION_CRIMSON_CLAWS));
        assertEquals(com.gpl.rpg.AndorsTrail.R.drawable.ui_icon_vampire_senses,
                com.gpl.rpg.AndorsTrail.view.VampireConditionIconHelper.getIconResource(
                        com.gpl.rpg.AndorsTrail.controller.VampirismController.CONDITION_PREDATOR_SENSES));
        assertEquals(0, com.gpl.rpg.AndorsTrail.view.VampireConditionIconHelper.getIconResource("vampire_sated"));
    }

    @Test
    public void counterPersistsAcrossSaveLoad() throws Exception {
        WorldData before = new WorldData();
        assertEquals(-1, before.getCounter("vampire_blood_power", -1));
        before.setCounter("vampire_blood_power", 65);
        before.setCounter("vampire_mastery_xp", 275);
        before.setCounter("vampire_mastery_points", 2);
        before.setCounter("vampire_unlocked_abilities", 1);
        before.setCounter("vampire_crimson_claws_charges", 2);
        before.setCounter("vampire_predator_senses_end", 10);
        before.createTimer("vampire_last_feed");
        before.tickWorldTime(7);

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        before.writeToParcel(new DataOutputStream(bytes));
        WorldData after = new WorldData(new DataInputStream(
                new ByteArrayInputStream(bytes.toByteArray())), 0);

        assertEquals(65, after.getCounter("vampire_blood_power", -1));
        assertEquals(275, after.getCounter("vampire_mastery_xp", -1));
        assertEquals(2, after.getCounter("vampire_mastery_points", -1));
        assertEquals(1, after.getCounter("vampire_unlocked_abilities", -1));
        assertEquals(2, after.getCounter("vampire_crimson_claws_charges", -1));
        assertEquals(10, after.getCounter("vampire_predator_senses_end", -1));
        assertEquals(7L, after.getWorldTime());
        assertEquals(true, after.hasTimerElapsed("vampire_last_feed", 7));
        after.setCounter("vampire_blood_power", 0);
        assertEquals(0, after.getCounter("vampire_blood_power", -1));
    }
}
