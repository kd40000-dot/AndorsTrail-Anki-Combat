package com.gpl.rpg.AndorsTrail.controller;

import com.gpl.rpg.AndorsTrail.context.ControllerContext;
import com.gpl.rpg.AndorsTrail.context.WorldContext;
import com.gpl.rpg.AndorsTrail.model.ability.ActorCondition;
import com.gpl.rpg.AndorsTrail.model.ability.ActorConditionEffect;
import com.gpl.rpg.AndorsTrail.model.ability.ActorConditionType;
import com.gpl.rpg.AndorsTrail.model.actor.Monster;
import com.gpl.rpg.AndorsTrail.model.actor.MonsterType;
import com.gpl.rpg.AndorsTrail.model.actor.Player;
import com.gpl.rpg.AndorsTrail.model.item.ItemType;
import com.gpl.rpg.AndorsTrail.model.item.Loot;
import com.gpl.rpg.AndorsTrail.util.ConstRange;
import com.gpl.rpg.AndorsTrail.util.Range;

/**
 * Vampire mechanics deliberately piggyback on existing save-safe systems:
 * permanent/temporary actor conditions plus WorldData timers.
 * No new Player save fields are introduced.
 */
public final class VampirismController {
    public static final String CONDITION_INFECTION = "vampiric_infection";
    public static final String CONDITION_VAMPIRISM = "vampirism";
    public static final String CONDITION_SATED = "vampire_sated";
    public static final String CONDITION_THIRSTY = "vampire_thirsty";
    public static final String CONDITION_STARVING = "vampire_starving";
    public static final String CONDITION_DAYLIGHT = "vampire_daylight";
    public static final String CONDITION_PREDATOR_SENSES = "vampire_predator_senses";
    public static final String CONDITION_CRIMSON_CLAWS = "vampire_crimson_claws";
    public static final String ITEM_NIGHTBLOOD = "nightblood_vial";
    public static final int MAX_BLOOD_POWER = 100;
    private static final int INITIAL_BLOOD_POWER = 50;
    private static final int BLOOD_POWER_PER_FEED = 25;
    public static final int MANUAL_FEED_BP = 15;
    public static final int RAW_MEAT_BP = 10;
    public static final String RAW_MEAT_ITEM = "meat";
    public static final int RAW_MEAT_COST = 6;
    private static final String COUNTER_BLOOD_POWER = "vampire_blood_power";
    private static final String COUNTER_MASTERY_XP = "vampire_mastery_xp";
    private static final String COUNTER_MASTERY_POINTS = "vampire_mastery_points";
    private static final String COUNTER_UNLOCKED_ABILITIES = "vampire_unlocked_abilities";
    public static final int ABILITY_CRIMSON_CLAWS = 1;
    public static final int ABILITY_PREDATORS_SENSES = 2;
    public static final int ABILITY_MIN_RANK = 2;
    public static final int ABILITY_MASTERY_POINT_COST = 1;
    public static final int CRIMSON_CLAWS_BP_COST = 15;
    public static final int PREDATORS_SENSES_BP_COST = 10;
    public static final int CRIMSON_CLAWS_HIT_COUNT = 3;
    public static final int PREDATORS_SENSES_ROUNDS = 5;
    public static final int CRIMSON_CLAWS_BONUS_DAMAGE = 2;
    private static final String COUNTER_CRIMSON_CLAWS_CHARGES = "vampire_crimson_claws_charges";
    private static final String COUNTER_PREDATORS_SENSES_END = "vampire_predator_senses_end";

    // Cumulative XP thresholds. Progression is separate from normal character levels.
    private static final int[] MASTERY_RANK_THRESHOLDS = { 0, 100, 250, 450, 700 };
    private static final String[] MASTERY_RANK_NAMES = {
            "Fledgling", "Night Stalker", "Blood Adept", "Vampire Lord", "Elder Vampire" };
    public static final int MASTERY_XP_MANUAL_FEED = 5;
    public static final int MASTERY_XP_KILL_FEED = 2;
    public static final int MASTERY_XP_STARVING_VICTORY = 5;

    private static final String TIMER_LAST_FEED = "vampire_last_feed";
    private static final String TIMER_INFECTION = "vampire_infection_start";
    private static final String TIMER_REGEN = "vampire_regeneration_cooldown";
    private static final int INFECTION_ROUNDS = 60;

    // World rounds since the last feeding.
    private static final int THIRSTY_AFTER_ROUNDS = 8;
    private static final int STARVING_AFTER_ROUNDS = 20;
    private static final int REGEN_AFTER_ROUNDS = 4;

    private VampirismController() {}

    public static boolean isVampire(Player player) {
        return hasCondition(player, CONDITION_VAMPIRISM);
    }

    public static boolean isInfected(Player player) {
        return hasCondition(player, CONDITION_INFECTION);
    }

    /** Blood Power is independent from hunger and saved with WorldData counters.
     * Existing vampire saves initialize once at half capacity; non-vampires have 0.
     */
    public static int getBloodPower(WorldContext world) {
        if (world == null || world.model == null || world.model.player == null
                || !isVampire(world.model.player)) return 0;
        int saved = world.model.worldData.getCounter(COUNTER_BLOOD_POWER, -1);
        if (saved < 0) {
            world.model.worldData.setCounter(COUNTER_BLOOD_POWER, INITIAL_BLOOD_POWER);
            return INITIAL_BLOOD_POWER;
        }
        return Math.min(MAX_BLOOD_POWER, saved);
    }

    public static void addBloodPower(WorldContext world, int amount) {
        if (amount <= 0 || world == null || world.model == null || world.model.player == null
                || !isVampire(world.model.player)) return;
        int current = getBloodPower(world);
        world.model.worldData.setCounter(COUNTER_BLOOD_POWER,
                (int) Math.min((long) MAX_BLOOD_POWER, (long) current + amount));
    }

    /** A legacy vampire save starts at Rank 1, with zero XP and zero points. */
    public static int getMasteryXp(WorldContext world) {
        if (world == null || world.model == null || !isVampire(world.model.player)) return 0;
        return Math.max(0, world.model.worldData.getCounter(COUNTER_MASTERY_XP, 0));
    }

    public static int masteryRankForXp(int totalXp) {
        int rank = 1;
        for (int i = 1; i < MASTERY_RANK_THRESHOLDS.length; i++) {
            if (totalXp < MASTERY_RANK_THRESHOLDS[i]) break;
            rank++;
        }
        return rank;
    }

    public static int getMasteryRank(WorldContext world) {
        if (world == null || world.model == null || !isVampire(world.model.player)) return 0;
        return masteryRankForXp(getMasteryXp(world));
    }

    public static String getMasteryRankName(int rank) {
        if (rank < 1 || rank > MASTERY_RANK_NAMES.length) return "Unknown";
        return MASTERY_RANK_NAMES[rank - 1];
    }

    public static int getMasteryPoints(WorldContext world) {
        if (world == null || world.model == null || !isVampire(world.model.player)) return 0;
        // Upgraded saves had no spendable points; no retroactive ranks for non-vampires.
        return Math.max(0, world.model.worldData.getCounter(COUNTER_MASTERY_POINTS, 0));
    }


    /** These are permanent unlock choices, not automatic powers from transformation. */
    public static boolean isKnownVampireAbility(int ability) {
        return ability == ABILITY_CRIMSON_CLAWS || ability == ABILITY_PREDATORS_SENSES;
    }

    public static int getUnlockedAbilityMask(WorldContext world) {
        if (world == null || world.model == null || world.model.player == null
                || !isVampire(world.model.player)) return 0;
        return world.model.worldData.getCounter(COUNTER_UNLOCKED_ABILITIES, 0)
                & (ABILITY_CRIMSON_CLAWS | ABILITY_PREDATORS_SENSES);
    }

    public static boolean hasUnlockedAbility(WorldContext world, int ability) {
        return isKnownVampireAbility(ability)
                && (getUnlockedAbilityMask(world) & ability) != 0;
    }

    /** Pure predicate used by both the UI and purchase transaction. */
    public static boolean mayUnlockAbility(int rank, int points, int mask, int ability) {
        return isKnownVampireAbility(ability)
                && rank >= ABILITY_MIN_RANK
                && points >= ABILITY_MASTERY_POINT_COST
                && (mask & ability) == 0;
    }

    public static boolean canUnlockAbility(WorldContext world, int ability) {
        return world != null && world.model != null && world.model.player != null
                && isVampire(world.model.player)
                && mayUnlockAbility(getMasteryRank(world), getMasteryPoints(world),
                        getUnlockedAbilityMask(world), ability);
    }

    /** Purchase only: combat effects are implemented in a later milestone. */
    public static boolean unlockAbility(WorldContext world, int ability) {
        if (!canUnlockAbility(world, ability)) return false;
        int points = getMasteryPoints(world);
        int mask = getUnlockedAbilityMask(world);
        // Both counters use the existing serialized WorldData map.
        world.model.worldData.setCounter(COUNTER_UNLOCKED_ABILITIES, mask | ability);
        world.model.worldData.setCounter(COUNTER_MASTERY_POINTS,
                points - ABILITY_MASTERY_POINT_COST);
        return true;
    }

    /** Total XP threshold at the start of a particular vampire rank. */
    public static int getXpForMasteryRank(int rank) {
        if (rank < 1) return 0;
        return MASTERY_RANK_THRESHOLDS[Math.min(rank, MASTERY_RANK_THRESHOLDS.length) - 1];
    }

    public static int getXpToNextMasteryRank(WorldContext world) {
        int rank = getMasteryRank(world);
        return rank == 0 || rank >= MASTERY_RANK_THRESHOLDS.length
                ? 0 : MASTERY_RANK_THRESHOLDS[rank];
    }

    /** Rewards only meaningful vampire actions; never produces passive/free mastery XP. */
    public static void awardMasteryXp(WorldContext world, int reward) {
        if (world == null || world.model == null || !isVampire(world.model.player) || reward <= 0) return;
        int previousXp = getMasteryXp(world);
        int nextXp = (int) Math.min(Integer.MAX_VALUE, (long) previousXp + reward);
        if (nextXp == previousXp) return;
        int gainedRanks = masteryRankForXp(nextXp) - masteryRankForXp(previousXp);
        world.model.worldData.setCounter(COUNTER_MASTERY_XP, nextXp);
        if (gainedRanks > 0) {
            world.model.worldData.setCounter(COUNTER_MASTERY_POINTS,
                    getMasteryPoints(world) + gainedRanks);
            world.model.combatLog.append("Vampire Mastery increased to Rank "
                    + masteryRankForXp(nextXp) + " (" + getMasteryRankName(masteryRankForXp(nextXp))
                    + "). Mastery point +" + gainedRanks + ".");
        }
    }

    public static boolean isStarving(Player player) {
        return player != null && hasCondition(player, CONDITION_STARVING);
    }

    /** Reserved for future vampire abilities; never spend on a failed check. */
    public static boolean trySpendBloodPower(WorldContext world, int amount) {
        if (amount < 0 || world == null || world.model == null || world.model.player == null
                || !isVampire(world.model.player)) return false;
        int current = getBloodPower(world);
        if (amount > current) return false;
        world.model.worldData.setCounter(COUNTER_BLOOD_POWER, current - amount);
        return true;
    }

    /** Saved active effect state: at most one Crimson Claws buff and one Senses buff. */
    public static int getCrimsonClawsCharges(WorldContext world) {
        if (!isVampire(world.model.player)) return 0;
        return Math.max(0, Math.min(CRIMSON_CLAWS_HIT_COUNT,
                world.model.worldData.getCounter(COUNTER_CRIMSON_CLAWS_CHARGES, 0)));
    }

    public static int remainingSensesRounds(long expiryWorldRound, long currentWorldRound) {
        return (int) Math.max(0L, Math.min(PREDATORS_SENSES_ROUNDS,
                expiryWorldRound - currentWorldRound));
    }

    public static int getPredatorSensesRoundsRemaining(WorldContext world) {
        if (!isVampire(world.model.player)) return 0;
        int end = world.model.worldData.getCounter(COUNTER_PREDATORS_SENSES_END, 0);
        return remainingSensesRounds(end, world.model.worldData.getWorldTime());
    }

    /**
     * Restore the native countdown when loading saves created with the old
     * permanent Predator's Senses condition. The saved world-time expiry
     * remains authoritative; native condition icons use condition.duration.
     * Called on activity resume, before the combat/world round advances.
     */
    public static void synchronizePredatorSensesDuration(ControllerContext controllers, WorldContext world) {
        if (world == null || world.model == null || world.model.player == null) return;
        ActorCondition effect = findCondition(world.model.player, CONDITION_PREDATOR_SENSES);
        if (effect == null) return;
        int rounds = getPredatorSensesRoundsRemaining(world);
        if (rounds <= 0) {
            removeCondition(controllers, world, world.model.player, CONDITION_PREDATOR_SENSES);
            controllers.actorStatsController.recalculatePlayerStats(world.model.player);
        } else if (effect.duration != rounds) {
            effect.duration = rounds;
            controllers.actorStatsController.actorConditionListeners.onActorConditionDurationChanged(
                    world.model.player, effect);
        }
    }

    /**
     * Crimson Claws charges are saved in WorldData. The no-modifier condition
     * is purely a native status indicator, reconstructed for older save files.
     * Its icon counts successful hits, not world rounds.
     */
    public static void synchronizeCrimsonClawsCondition(ControllerContext controllers, WorldContext world) {
        if (world == null || world.model == null || world.model.player == null) return;
        ActorCondition existing = findCondition(world.model.player, CONDITION_CRIMSON_CLAWS);
        boolean active = getCrimsonClawsCharges(world) > 0;
        if (active && existing == null) {
            applyCondition(controllers, world, world.model.player, CONDITION_CRIMSON_CLAWS,
                    ActorCondition.DURATION_FOREVER);
        } else if (!active && existing != null) {
            removeCondition(controllers, world, world.model.player, CONDITION_CRIMSON_CLAWS);
        }
    }

    /** Spends blood only after the quiz and action AP checks have succeeded. */
    public static boolean activateAbility(ControllerContext controllers, WorldContext world, int ability) {
        if (!isKnownVampireAbility(ability) || !hasUnlockedAbility(world, ability)
                || isStarving(world.model.player)) return false;
        int cost = ability == ABILITY_CRIMSON_CLAWS ? CRIMSON_CLAWS_BP_COST : PREDATORS_SENSES_BP_COST;
        if (!trySpendBloodPower(world, cost)) return false;
        if (ability == ABILITY_CRIMSON_CLAWS) {
            world.model.worldData.setCounter(COUNTER_CRIMSON_CLAWS_CHARGES, CRIMSON_CLAWS_HIT_COUNT);
            ActorCondition claws = findCondition(world.model.player, CONDITION_CRIMSON_CLAWS);
            if (claws == null) {
                applyCondition(controllers, world, world.model.player, CONDITION_CRIMSON_CLAWS,
                        ActorCondition.DURATION_FOREVER);
            } else {
                controllers.actorStatsController.actorConditionListeners.onActorConditionDurationChanged(
                        world.model.player, claws);
            }
            world.model.combatLog.append("Crimson Claws activated: three empowered hits.");
        } else {
            world.model.worldData.setCounter(COUNTER_PREDATORS_SENSES_END,
                    (int) Math.min(Integer.MAX_VALUE, world.model.worldData.getWorldTime() + PREDATORS_SENSES_ROUNDS));
            ActorCondition senses = findCondition(world.model.player, CONDITION_PREDATOR_SENSES);
            if (senses == null) {
                // Native 5-round condition produces 5, 4, 3, 2, 1 rather than ∞.
                applyCondition(controllers, world, world.model.player, CONDITION_PREDATOR_SENSES,
                        PREDATORS_SENSES_ROUNDS);
                controllers.actorStatsController.recalculatePlayerStats(world.model.player);
            } else {
                // Recasting refreshes the same nonstacking condition and its icon.
                senses.duration = PREDATORS_SENSES_ROUNDS;
                controllers.actorStatsController.actorConditionListeners.onActorConditionDurationChanged(
                        world.model.player, senses);
            }
            world.model.combatLog.append("Predator's Senses activated for five rounds.");
        }
        return true;
    }

    /**
     * Crimson Claws is a flat +2 to resolved damage for a successful hit,
     * after armor and critical calculations. It is deliberately not applied
     * as a permanent damagePotential stat modifier: charges last just 3 hits.
     */
    public static int applyCrimsonClawsHitBonus(int resolvedDamage, boolean chargedHit) {
        return resolvedDamage + (chargedHit ? CRIMSON_CLAWS_BONUS_DAMAGE : 0);
    }

    /** Display the same +2 bonus on Overview without mutating combat stats. */
    public static Range getDisplayedCrimsonClawsDamage(Range base, int charges) {
        Range display = new Range(base);
        if (charges > 0) {
            display.current += CRIMSON_CLAWS_BONUS_DAMAGE;
            display.max += CRIMSON_CLAWS_BONUS_DAMAGE;
        }
        return display;
    }

    /** Called after a successful melee hit, never after a miss. */
    public static boolean consumeCrimsonClawsHit(ControllerContext controllers, WorldContext world) {
        int charges = getCrimsonClawsCharges(world);
        if (charges <= 0) return false;
        world.model.worldData.setCounter(COUNTER_CRIMSON_CLAWS_CHARGES, charges - 1);
        ActorCondition claws = findCondition(world.model.player, CONDITION_CRIMSON_CLAWS);
        if (claws != null) {
            if (charges == 1) {
                removeCondition(controllers, world, world.model.player, CONDITION_CRIMSON_CLAWS);
            } else {
                // Refresh the visible charge number without decrementing a round timer.
                controllers.actorStatsController.actorConditionListeners.onActorConditionDurationChanged(
                        world.model.player, claws);
            }
        }
        return true;
    }

    private static void expirePredatorSensesIfNeeded(ControllerContext controllers, WorldContext world) {
        if (getPredatorSensesRoundsRemaining(world) > 0) return;
        if (hasCondition(world.model.player, CONDITION_PREDATOR_SENSES)) {
            removeCondition(controllers, world, world.model.player, CONDITION_PREDATOR_SENSES);
            controllers.actorStatsController.recalculatePlayerStats(world.model.player);
            world.model.combatLog.append("Predator's Senses fades.");
        }
    }

    /**
     * Called once per player world round. Infection and feeding timers are stored
     * in WorldData, so they survive save/load without adding new Player fields.
     */
    public static void onPlayerRound(ControllerContext controllers, WorldContext world) {
        if (world == null || world.model == null || world.model.player == null) return;
        final Player player = world.model.player;

        ActorCondition infection = findCondition(player, CONDITION_INFECTION);
        if (infection != null && !isVampire(player)) {
            if (!world.model.worldData.hasTimerElapsed(TIMER_INFECTION, 0)) {
                world.model.worldData.createTimer(TIMER_INFECTION);
            }
            if (world.model.worldData.hasTimerElapsed(TIMER_INFECTION, INFECTION_ROUNDS)) {
                transform(controllers, world, player);
                return;
            }
        } else {
            world.model.worldData.removeTimer(TIMER_INFECTION);
        }

        if (!isVampire(player)) {
            world.model.worldData.setCounter(COUNTER_BLOOD_POWER, 0);
            world.model.worldData.setCounter(COUNTER_MASTERY_XP, 0);
            world.model.worldData.setCounter(COUNTER_MASTERY_POINTS, 0);
            world.model.worldData.setCounter(COUNTER_UNLOCKED_ABILITIES, 0);
            world.model.worldData.setCounter(COUNTER_CRIMSON_CLAWS_CHARGES, 0);
            world.model.worldData.setCounter(COUNTER_PREDATORS_SENSES_END, 0);
            if (hasCondition(player, CONDITION_PREDATOR_SENSES))
                removeCondition(controllers, world, player, CONDITION_PREDATOR_SENSES);
            if (hasCondition(player, CONDITION_CRIMSON_CLAWS))
                removeCondition(controllers, world, player, CONDITION_CRIMSON_CLAWS);
            clearHungerConditions(controllers, world, player);
            updateDaylightCondition(controllers, world, player);
            world.model.worldData.removeTimer(TIMER_LAST_FEED);
            world.model.worldData.removeTimer(TIMER_REGEN);
            return;
        }

        getBloodPower(world); // Initialize the reserve for upgraded vampire saves.
        expirePredatorSensesIfNeeded(controllers, world);
        synchronizeCrimsonClawsCondition(controllers, world);
        if (!world.model.worldData.hasTimerElapsed(TIMER_LAST_FEED, 0)) {
            world.model.worldData.createTimer(TIMER_LAST_FEED);
        }

        // Temporary daylight rule: all outdoor maps are considered sunlit,
        // all indoor maps are considered dark. No device clock or day cycle.
        // This condition is independent of hunger and recalculated each round.
        updateDaylightCondition(controllers, world, player);

        if (world.model.worldData.hasTimerElapsed(TIMER_LAST_FEED, STARVING_AFTER_ROUNDS)) {
            setHungerCondition(controllers, world, player, CONDITION_STARVING);
            world.model.worldData.removeTimer(TIMER_REGEN);
            // Starving vampires remain weakened by CONDITION_STARVING, but
            // prolonged hunger never inflicts direct HP damage.
        } else if (world.model.worldData.hasTimerElapsed(TIMER_LAST_FEED, THIRSTY_AFTER_ROUNDS)) {
            setHungerCondition(controllers, world, player, CONDITION_THIRSTY);
            world.model.worldData.removeTimer(TIMER_REGEN);
        } else {
            setHungerCondition(controllers, world, player, CONDITION_SATED);
            if (isOutdoorDaylight(world)) {
                // No regeneration in daylight, and outdoor rounds cannot
                // accumulate a charge to heal immediately upon entering.
                world.model.worldData.removeTimer(TIMER_REGEN);
            } else if (!world.model.worldData.hasTimerElapsed(TIMER_REGEN, 0)) {
                world.model.worldData.createTimer(TIMER_REGEN);
            } else if (world.model.worldData.hasTimerElapsed(TIMER_REGEN, REGEN_AFTER_ROUNDS)) {
                controllers.actorStatsController.addActorHealth(player, 1);
                world.model.worldData.createTimer(TIMER_REGEN);
            }
        }
    }

    /**
     * Called before the slain monster is removed. Vampires automatically feed
     * from living prey; non-vampires discover one Nightblood vial from undead
     * remains, giving the player an explicit choice whether to risk infection.
     */
    public static void onPlayerKilledMonster(
            ControllerContext controllers,
            WorldContext world,
            Monster killedMonster,
            Loot loot) {
        if (world == null || world.model == null || killedMonster == null) return;
        final Player player = world.model.player;

        if (isVampire(player)) {
            if (isFeedable(killedMonster)) {
                world.model.worldData.createTimer(TIMER_LAST_FEED);
                world.model.worldData.removeTimer(TIMER_REGEN);
                setHungerCondition(controllers, world, player, CONDITION_SATED);
                updateDaylightCondition(controllers, world, player);
                controllers.actorStatsController.addActorHealth(player, 2);
                addBloodPower(world, BLOOD_POWER_PER_FEED);
                awardMasteryXp(world, MASTERY_XP_KILL_FEED);
                world.model.combatLog.append("You feed on " + killedMonster.monsterType.name + ". The hunger recedes.");
            }
            return;
        }

        if (isInfected(player)) return;
        if (killedMonster.monsterType.monsterClass != MonsterType.MonsterClass.undead) return;
        if (player.inventory.hasItem(ITEM_NIGHTBLOOD)) return;

        ItemType nightblood = world.itemTypes.getItemType(ITEM_NIGHTBLOOD);
        if (nightblood == null) return;

        loot.add(nightblood, 1);
        world.model.combatLog.append("You recover a vial of unnaturally cold blood from the undead remains.");
    }

    public static boolean isFeedable(Monster monster) {
        if (monster.monsterType == null) return false;
        switch (monster.monsterType.monsterClass) {
            case humanoid:
            case animal:
            case giant:
            case reptile:
                return true;
            default:
                return false;
        }
    }

    private static void replenishHunger(ControllerContext controllers, WorldContext world, Player player) {
        world.model.worldData.createTimer(TIMER_LAST_FEED);
        world.model.worldData.removeTimer(TIMER_REGEN);
        setHungerCondition(controllers, world, player, CONDITION_SATED);
        updateDaylightCondition(controllers, world, player);
    }

    /** Feed on an adjacent living foe, after a successful Anki review and AP spend. */
    public static boolean feedOnLivingTarget(ControllerContext controllers, WorldContext world, Monster monster) {
        if (monster == null || !isFeedable(monster) || monster.getCurrentHP() <= 0
                || !isVampire(world.model.player)) return false;
        replenishHunger(controllers, world, world.model.player);
        addBloodPower(world, MANUAL_FEED_BP);
        awardMasteryXp(world, MASTERY_XP_MANUAL_FEED);
        world.model.combatLog.append("You feed on " + monster.monsterType.name
                + " without killing it. Blood Power +" + MANUAL_FEED_BP + ".");
        return true;
    }

    /** Consume six raw meats in one transaction, without applying six item effects. */
    public static boolean feedOnRawMeat(ControllerContext controllers, WorldContext world) {
        Player player = world.model.player;
        if (!isVampire(player) || player.inventory.getItemQuantity(RAW_MEAT_ITEM) < RAW_MEAT_COST
                || !player.inventory.removeItem(RAW_MEAT_ITEM, RAW_MEAT_COST)) return false;
        replenishHunger(controllers, world, player);
        addBloodPower(world, RAW_MEAT_BP);
        world.model.combatLog.append("You feed on six raw meats. Blood Power +"
                + RAW_MEAT_BP + ". The hunger recedes.");
        return true;
    }

    private static void transform(ControllerContext controllers, WorldContext world, Player player) {
        removeCondition(controllers, world, player, CONDITION_INFECTION);
        applyCondition(controllers, world, player, CONDITION_VAMPIRISM, ActorCondition.DURATION_FOREVER);
        world.model.worldData.setCounter(COUNTER_BLOOD_POWER, INITIAL_BLOOD_POWER);
        world.model.worldData.setCounter(COUNTER_MASTERY_XP, 0);
        world.model.worldData.setCounter(COUNTER_MASTERY_POINTS, 0);
        world.model.worldData.setCounter(COUNTER_UNLOCKED_ABILITIES, 0);
        world.model.worldData.setCounter(COUNTER_CRIMSON_CLAWS_CHARGES, 0);
        world.model.worldData.setCounter(COUNTER_PREDATORS_SENSES_END, 0);
        world.model.worldData.createTimer(TIMER_LAST_FEED);
        world.model.worldData.removeTimer(TIMER_REGEN);
        setHungerCondition(controllers, world, player, CONDITION_SATED);
        updateDaylightCondition(controllers, world, player);
        controllers.actorStatsController.addActorHealth(player, 5);
        world.model.combatLog.append("The blood curse takes hold. Your heartbeat slows, and a terrible hunger awakens. You have become a vampire.");
    }

    /**
     * Applies daylight penalties as soon as the current map changes and again
     * on world-round advancement. Hunger remains independent of sunlight.
     * Public for the map-transition callback.
     */
    public static void updateDaylightCondition(ControllerContext controllers, WorldContext world) {
        if (world == null || world.model == null || world.model.player == null) return;
        updateDaylightCondition(controllers, world, world.model.player);
    }

    private static boolean isOutdoorDaylight(WorldContext world) {
        return world.model.currentMaps != null
                && world.model.currentMaps.map != null
                && world.model.currentMaps.map.isOutdoors;
    }

    private static void updateDaylightCondition(
            ControllerContext controllers, WorldContext world, Player player) {
        boolean shouldHave = isVampire(player) && isOutdoorDaylight(world);
        boolean currentlyHas = hasCondition(player, CONDITION_DAYLIGHT);
        if (shouldHave != currentlyHas) {
            if (shouldHave) {
                applyCondition(controllers, world, player, CONDITION_DAYLIGHT,
                        ActorCondition.DURATION_FOREVER);
            } else {
                removeCondition(controllers, world, player, CONDITION_DAYLIGHT);
            }
            controllers.actorStatsController.recalculatePlayerStats(player);
        }
        if (shouldHave) {
            world.model.worldData.removeTimer(TIMER_REGEN);
        }
    }

    private static void setHungerCondition(
            ControllerContext controllers,
            WorldContext world,
            Player player,
            String wanted) {
        boolean changed = false;
        for (String id : new String[] { CONDITION_SATED, CONDITION_THIRSTY, CONDITION_STARVING }) {
            if (!id.equals(wanted) && hasCondition(player, id)) {
                removeCondition(controllers, world, player, id);
                changed = true;
            }
        }
        if (!hasCondition(player, wanted)) {
            applyCondition(controllers, world, player, wanted, ActorCondition.DURATION_FOREVER);
            changed = true;
        }
        if (changed) {
            controllers.actorStatsController.recalculatePlayerStats(player);
        }
    }

    private static void clearHungerConditions(
            ControllerContext controllers,
            WorldContext world,
            Player player) {
        for (String id : new String[] { CONDITION_SATED, CONDITION_THIRSTY, CONDITION_STARVING }) {
            if (hasCondition(player, id)) removeCondition(controllers, world, player, id);
        }
    }

    private static void applyCondition(
            ControllerContext controllers,
            WorldContext world,
            Player player,
            String id,
            int duration) {
        ActorConditionType type = world.actorConditionsTypes.getActorConditionType(id);
        if (type == null) return;
        controllers.actorStatsController.applyActorCondition(
                player,
                new ActorConditionEffect(type, 1, duration, new ConstRange(100, 100)));
    }

    private static void removeCondition(
            ControllerContext controllers,
            WorldContext world,
            Player player,
            String id) {
        ActorConditionType type = world.actorConditionsTypes.getActorConditionType(id);
        if (type == null) return;
        controllers.actorStatsController.applyActorCondition(
                player,
                new ActorConditionEffect(
                        type,
                        ActorCondition.MAGNITUDE_REMOVE_ALL,
                        ActorCondition.DURATION_NONE,
                        new ConstRange(100, 100)));
    }

    private static boolean hasCondition(Player player, String id) {
        return findCondition(player, id) != null;
    }

    private static ActorCondition findCondition(Player player, String id) {
        for (ActorCondition c : player.conditions) {
            if (c.conditionType != null && id.equals(c.conditionType.conditionTypeID)) return c;
        }
        return null;
    }
}
