package com.gpl.rpg.AndorsTrail.controller;

import java.util.ArrayList;
import java.util.HashSet;

import com.gpl.rpg.AndorsTrail.util.Format;
import android.os.Handler;
import android.os.Message;

import com.gpl.rpg.AndorsTrail.AndorsTrailPreferences;
import com.gpl.rpg.AndorsTrail.R;
import com.gpl.rpg.AndorsTrail.anki.AnkiCombatReviewClient;
import com.gpl.rpg.AndorsTrail.context.ControllerContext;
import com.gpl.rpg.AndorsTrail.context.WorldContext;
import com.gpl.rpg.AndorsTrail.controller.VisualEffectController.VisualEffectCompletedCallback;
import com.gpl.rpg.AndorsTrail.controller.listeners.CombatActionListeners;
import com.gpl.rpg.AndorsTrail.controller.listeners.CombatSelectionListeners;
import com.gpl.rpg.AndorsTrail.controller.listeners.CombatTurnListeners;
import com.gpl.rpg.AndorsTrail.model.ability.SkillCollection;
import com.gpl.rpg.AndorsTrail.model.actor.Actor;
import com.gpl.rpg.AndorsTrail.model.actor.Monster;
import com.gpl.rpg.AndorsTrail.model.actor.MonsterType;
import com.gpl.rpg.AndorsTrail.model.actor.Player;
import com.gpl.rpg.AndorsTrail.model.item.ItemContainer;
import com.gpl.rpg.AndorsTrail.model.item.ItemTraits_OnHitReceived;
import com.gpl.rpg.AndorsTrail.model.item.ItemTraits_OnUse;
import com.gpl.rpg.AndorsTrail.model.item.Loot;
import com.gpl.rpg.AndorsTrail.model.map.MonsterSpawnArea;
import com.gpl.rpg.AndorsTrail.resource.VisualEffectCollection;
import com.gpl.rpg.AndorsTrail.util.Coord;

import static java.lang.Math.max;

public final class CombatController implements VisualEffectCompletedCallback {
	private final ControllerContext controllers;
	private final WorldContext world;
	public final CombatSelectionListeners combatSelectionListeners = new CombatSelectionListeners();
	public final CombatActionListeners combatActionListeners = new CombatActionListeners();
	public final CombatTurnListeners combatTurnListeners = new CombatTurnListeners();

	private Monster currentActiveMonster = null;
	private final ArrayList<Loot> killedMonsterBags = new ArrayList<Loot>();
	private int totalExpThisFight = 0;

	// While the Anki combat question is unresolved, block normal player combat actions.
	private boolean ankiQuizGateActive = false;
	private Monster pendingManualFeedTarget = null;
	private int pendingVampireAbility = 0;
	private final HashSet<Monster> manuallyFedTargets = new HashSet<>();
	// Flee mode temporarily bypasses Anki while the player chooses an escape route.
	// The attempt itself follows the base game's AP cost, roll and turn rules.
	private boolean fleeingWithoutAnki = false;
	public boolean isFleeingWithoutAnki() { return fleeingWithoutAnki; }

	/** Each victim can be actively fed upon once per encounter, at melee range. */
	public boolean canManuallyFeed(Monster target) {
		return world.model.uiSelections.isInCombat && world.model.uiSelections.isPlayersCombatTurn
				&& !fleeingWithoutAnki && pendingManualFeedTarget == null
				&& pendingVampireAbility == 0
				&& (ankiCombatSession.phase == AnkiCombatSession.Phase.IDLE
					|| ankiCombatSession.phase == AnkiCombatSession.Phase.LOADING
					|| ankiCombatSession.phase == AnkiCombatSession.Phase.QUESTION)
				&& VampirismController.isVampire(world.model.player)
				&& target != null && VampirismController.isFeedable(target) && target.getCurrentHP() > 0
				&& !manuallyFedTargets.contains(target)
				&& world.model.player.position.isAdjacentTo(target.position)
				&& world.model.player.hasAPs(world.model.player.getAttackCost());
	}

	public boolean prepareManualFeed(Monster target) {
		if (!canManuallyFeed(target) || target != world.model.uiSelections.selectedMonster) return false;
		autoAttackHandler.removeCallbacks(autoAttackStep);
		pendingManualFeedTarget = target;
		return true;
	}

	public boolean isManualFeedPending() { return pendingManualFeedTarget != null; }

	public boolean canActivateVampireAbility(int ability) {
		return world.model.uiSelections.isInCombat
				&& world.model.uiSelections.isPlayersCombatTurn && !fleeingWithoutAnki
				&& (ankiCombatSession.phase == AnkiCombatSession.Phase.IDLE
					|| ankiCombatSession.phase == AnkiCombatSession.Phase.LOADING
					|| ankiCombatSession.phase == AnkiCombatSession.Phase.QUESTION)
				&& pendingManualFeedTarget == null && pendingVampireAbility == 0
				&& VampirismController.hasUnlockedAbility(world, ability)
				&& !VampirismController.isStarving(world.model.player)
				&& VampirismController.getBloodPower(world) >= (ability == VampirismController.ABILITY_CRIMSON_CLAWS
					? VampirismController.CRIMSON_CLAWS_BP_COST : VampirismController.PREDATORS_SENSES_BP_COST)
				&& world.model.player.hasAPs(world.model.player.getAttackCost());
	}

	public boolean prepareVampireAbility(int ability) {
		if (!canActivateVampireAbility(ability)) return false;
		autoAttackHandler.removeCallbacks(autoAttackStep);
		pendingVampireAbility = ability;
		return true;
	}

	public boolean isVampireAbilityPending() { return pendingVampireAbility != 0; }
	public int getPendingVampireAbility() { return pendingVampireAbility; }

	public void executeAnkiQuizVampireAbility() {
		int ability = pendingVampireAbility;
		pendingVampireAbility = 0;
		ankiQuizGateActive = false;
		if (!world.model.uiSelections.isInCombat || !world.model.uiSelections.isPlayersCombatTurn
				|| !VampirismController.hasUnlockedAbility(world, ability)
				|| VampirismController.isStarving(world.model.player)) return;
		int cost = ability == VampirismController.ABILITY_CRIMSON_CLAWS
				? VampirismController.CRIMSON_CLAWS_BP_COST : VampirismController.PREDATORS_SENSES_BP_COST;
		if (VampirismController.getBloodPower(world) < cost) return;
		if (!useAPs(world.model.player.getAttackCost())) return;
		if (VampirismController.activateAbility(controllers, world, ability)) {
			if (ankiAuthorizedMode == 0) ankiAuthorizedMode = -1;
			playerActionCompleted();
			if (world.model.uiSelections.isInCombat && world.model.uiSelections.isPlayersCombatTurn) {
				continueMomentumOrRequestCard();
				if (!ankiMomentumNeedsCard()) scheduleAutoAttack();
			}
		}
	}

	public void cancelPendingManualFeed() { pendingManualFeedTarget = null; }

	/** Resolved only after a successful review (or explicit no-due-cards fallback). */
	public void executeAnkiQuizFeed() {
		Monster target = pendingManualFeedTarget;
		pendingManualFeedTarget = null;
		pendingVampireAbility = 0;
		ankiQuizGateActive = false;
		if (!world.model.uiSelections.isInCombat || !world.model.uiSelections.isPlayersCombatTurn
				|| target == null || target != world.model.uiSelections.selectedMonster
				|| manuallyFedTargets.contains(target) || target.getCurrentHP() <= 0
				|| !VampirismController.isFeedable(target)
				|| !VampirismController.isVampire(world.model.player)
				|| !world.model.player.position.isAdjacentTo(target.position)) return;
		if (!useAPs(world.model.player.getAttackCost())) return;
		if (VampirismController.feedOnLivingTarget(controllers, world, target)) {
			manuallyFedTargets.add(target);
			// Stage 1 review authorizes one action; feeding must consume it.
			if (ankiAuthorizedMode == 0) ankiAuthorizedMode = -1;
			playerActionCompleted();
			if (world.model.uiSelections.isInCombat && world.model.uiSelections.isPlayersCombatTurn) {
				continueMomentumOrRequestCard();
				// Feeding is a completed combat action, just like an attack. At
				// Momentum 2/3 the surviving review authorization must resume
				// Auto ON instead of leaving the player to tap Attack manually.
				// scheduleAutoAttack/runAutoAttackStep enforce the health threshold,
				// target binding, remaining AP, and unanswered-card safety gates.
				if (!ankiMomentumNeedsCard()) scheduleAutoAttack();
			}
		}
	}

	// A correct quiz answer gives exactly one attack, then hands the turn to the monsters.
	private boolean quizAttackEndsTurn = false;
	// Momentum stages: 0=card/action, 1=card/turn, 2=card/enemy.
	// The authorization mode is captured BEFORE advancement, so earning Stage 2
	// on a Stage 1 review still yields exactly one attack for that review.
	private int ankiMomentumStage = 0;
	private int ankiMomentumCorrectStreak = 0;
	private int ankiAuthorizedMode = -1;
	private Monster ankiAuthorizedEnemy = null;
	// Opt-in auto attack is a normal combat action, never an Anki bypass.
	private boolean autoAttackEnabled = false;
	private final Handler autoAttackHandler = new Handler();
	private final Runnable autoAttackStep = this::runAutoAttackStep;

	public boolean isAutoAttackEnabled() { return autoAttackEnabled; }
	public void setAutoAttackEnabled(boolean enabled) {
		autoAttackEnabled = enabled;
		android.preference.PreferenceManager.getDefaultSharedPreferences(controllers.getContext())
				.edit().putBoolean("anki_auto_attack_enabled", enabled).apply();
		autoAttackHandler.removeCallbacks(autoAttackStep);
		if (enabled) scheduleAutoAttack();
	}
	private void scheduleAutoAttack() {
		if (!autoAttackEnabled) return;
		autoAttackHandler.removeCallbacks(autoAttackStep);
		autoAttackHandler.postDelayed(autoAttackStep, 160);
	}
	private void runAutoAttackStep() {
		// Auto-attack is player intent, not a substitute for Anki authorization.
		if (!autoAttackEnabled || !world.model.uiSelections.isInCombat
				|| fleeingWithoutAnki || !world.model.uiSelections.isPlayersCombatTurn) return;
		// Visual effects are transient. Retry rather than silently losing the
		// one-shot callback that drives the whole attack chain.
		if (controllers.effectController.isRunningVisualEffect()) {
			scheduleAutoAttack();
			return;
		}
		// Pause on any unanswered card, including a card currently loading.
		if (ankiQuizGateActive || ankiCombatSession.phase != AnkiCombatSession.Phase.IDLE
				|| !hasAnkiMomentumAttack() || ankiAuthorizedMode < 1) return;
		if (!isAutoAttackHealthSafe()) return;
		// An authorized turn may contain fewer remaining AP than an attack costs.
		// End the turn as the player would manually so monsters can act and a
		// fresh Anki card can appear on the next player turn.
		if (!world.model.player.hasAPs(world.model.player.getAttackCost())) {
			endPlayerTurn();
			return;
		}
		// Stage 3 authorization belongs only to the reviewed enemy; a new
		// target is never attacked until its own review is completed.
		if (world.model.uiSelections.selectedMonster == null) return;
		executePlayerAttack();
	}
	private boolean isAutoAttackHealthSafe() {
		int percent = 30;
		try {
			percent = Integer.parseInt(android.preference.PreferenceManager
					.getDefaultSharedPreferences(controllers.getContext())
					.getString("anki_momentum_pause_hp", "30"));
		} catch (Exception ignored) {}
		return percent <= 0 || world.model.player.getMaxHP() <= 0
				|| (long) world.model.player.getCurrentHP() * 100L
					> (long) world.model.player.getMaxHP() * percent;
	}


	public int getAnkiMomentumStage() { return ankiMomentumStage; }
	public int getAnkiMomentumCorrectStreak() { return ankiMomentumCorrectStreak; }
	public int getAnkiAuthorizationMode() { return ankiAuthorizedMode; }

	public boolean hasAnkiMomentumAttack() {
		if (!world.model.uiSelections.isInCombat || !world.model.uiSelections.isPlayersCombatTurn) return false;
		if (ankiCombatSession.bypassForCurrentTurn) return true; // Anki unavailable: normal combat.
		if (ankiAuthorizedMode == 0 || ankiAuthorizedMode == 1) return true;
		return ankiAuthorizedMode == 2
				&& world.model.uiSelections.selectedMonster != null
				&& world.model.uiSelections.selectedMonster == ankiAuthorizedEnemy;
	}

	/** Record a completed Anki review. Good/Easy unlocks the current stage's
	 * action, and every successful review increases Momentum by one. */
	public void resetAnkiMomentumForAgain() {
		ankiMomentumStage = 0;
		ankiMomentumCorrectStreak = 0;
		ankiAuthorizedMode = -1;
		ankiAuthorizedEnemy = null;
	}
	public void recordAnkiMomentumResult(boolean goodOrEasy) {
		if (!goodOrEasy) return;
		ankiAuthorizedMode = ankiMomentumStage;
		ankiAuthorizedEnemy = world.model.uiSelections.selectedMonster;
		if (ankiAuthorizedEnemy == null) {
			Monster firstTarget = getAdjacentAggressiveMonster();
			if (firstTarget != null) {
				setCombatSelection(firstTarget);
				ankiAuthorizedEnemy = firstTarget;
			}
		}
		if (ankiMomentumStage < 2 && ++ankiMomentumCorrectStreak >= 3) {
			ankiMomentumStage++;
			ankiMomentumCorrectStreak = 0;
		}
	}

	public boolean ankiMomentumNeedsCard() { return !hasAnkiMomentumAttack(); }
	private void resetAnkiMomentum() {
		// Earned progress is retained across fights, but permission isn't.
		ankiAuthorizedMode = -1;
		ankiAuthorizedEnemy = null;
	}


	/**
	 * Retained Anki-combat state. CombatController belongs to the application ControllerContext,
	 * so this survives Activity/View recreation such as screen rotation.
	 */
	public static final class AnkiCombatSession {
		public enum Phase {
			IDLE,
			LOADING,
			QUESTION,
			ANSWER,
			SUBMITTING
		}

		public Phase phase = Phase.IDLE;
		public AnkiCombatReviewClient.ReviewCard card = null;
		public AnkiCombatReviewClient.ReviewCard retryCard = null;
		public boolean retryActive = false;
		public boolean typedCorrect = false;
		public boolean neutralFirstExposure = false;
		public String typedText = "";
		public String errorMessage = "";
		public long operationId = 0L;
		public long phaseStartedAt = 0L;
		public int pendingTappedEase = 0;
		public int pendingEffectiveEase = 0;
		public boolean pendingShouldAttack = false;
		public boolean bypassForCurrentTurn = false;

		public void setPhase(Phase newPhase) {
			phase = newPhase;
			phaseStartedAt = System.currentTimeMillis();
		}

		public void resetAttempt() {
			typedCorrect = false;
			neutralFirstExposure = false;
			typedText = "";
			errorMessage = "";
			pendingTappedEase = 0;
			pendingEffectiveEase = 0;
			pendingShouldAttack = false;
		}

		public void resetAll() {
			operationId++;
			phase = Phase.IDLE;
			card = null;
			retryCard = null;
			retryActive = false;
			bypassForCurrentTurn = false;
			resetAttempt();
			phaseStartedAt = System.currentTimeMillis();
		}
	}

	private final AnkiCombatSession ankiCombatSession = new AnkiCombatSession();

	// Mirrors AnkiDroid's previous-answer indicator. Keep this outside resetAll()
	// so the last actually recorded review survives turn changes and combat UI recreation.
	private int lastAnkiRecordedEase = 0;

	public int getLastAnkiRecordedEase() {
		return lastAnkiRecordedEase;
	}

	public void setLastAnkiRecordedEase(int ease) {
		if (ease >= 1 && ease <= 4) {
			lastAnkiRecordedEase = ease;
		}
	}

	public CombatController(ControllerContext controllers, WorldContext world) {
		this.controllers = controllers;
		this.world = world;
		// Explicit player preference: survives combat, escape, and app restarts.
		this.autoAttackEnabled = android.preference.PreferenceManager
				.getDefaultSharedPreferences(controllers.getContext())
				.getBoolean("anki_auto_attack_enabled", false);
	}

	public static enum BeginTurnAs {
		player, monsters, continueLastTurn
	}

	/**
	 * Restores combat turn handling when the main activity becomes visible
	 * again while combat is still active.
	 */
	public void resumeCombatIfNeeded() {
		if (!world.model.uiSelections.isMainActivityVisible) return;
		if (!world.model.uiSelections.isInCombat) return;
		setCombatSelection(world.model.uiSelections.selectedMonster, world.model.uiSelections.selectedPosition);
		enterCombat(BeginTurnAs.continueLastTurn);
	}

	public void enterCombat(BeginTurnAs whoseTurn) {
		final boolean wasAlreadyInCombat = world.model.uiSelections.isInCombat;
		world.model.uiSelections.isInCombat = true;
		resetCombatState();

		if (whoseTurn != BeginTurnAs.continueLastTurn) {
			if (!wasAlreadyInCombat) manuallyFedTargets.clear();
			pendingManualFeedTarget = null;
			pendingVampireAbility = 0;
			// Monster re-engagement during an escape must not cancel flee intent.
			if (!wasAlreadyInCombat) fleeingWithoutAnki = false;
			resetAnkiMomentum();
			ankiQuizGateActive = false;
			ankiCombatSession.resetAll();
		} else if (ankiCombatSession.phase != AnkiCombatSession.Phase.IDLE
				&& world.model.uiSelections.isPlayersCombatTurn) {
			// Re-arm the gate after Activity recreation if an unresolved quiz still exists.
			ankiQuizGateActive = true;
		}

		combatTurnListeners.onCombatStarted();
		if (whoseTurn == BeginTurnAs.player) newPlayerTurn(true);
		else if (whoseTurn == BeginTurnAs.monsters) beginMonsterTurn(true);
		else continueTurn();
	}
	public void exitCombat(boolean pickupLootBags) {
		exitCombat(pickupLootBags, false);
	}
 	public void exitCombat(boolean pickupLootBags, boolean canceledCombat) {
		// A real victory against at least one enemy while still starving earns
		// mastery once per encounter. Escapes and canceled combat grant none.
		if (pickupLootBags && !canceledCombat && totalExpThisFight > 0
				&& !world.model.player.isDead()
				&& VampirismController.isStarving(world.model.player)) {
			VampirismController.awardMasteryXp(world, VampirismController.MASTERY_XP_STARVING_VICTORY);
		}
		// Stop queued attacks for this encounter, not the saved toggle.
		autoAttackHandler.removeCallbacks(autoAttackStep);
		fleeingWithoutAnki = false;
		ankiQuizGateActive = false;
		pendingManualFeedTarget = null;
		pendingVampireAbility = 0;
		manuallyFedTargets.clear();
		quizAttackEndsTurn = false;
		resetAnkiMomentum();
		ankiCombatSession.resetAll();
		setCombatSelection(null, null);
		world.model.uiSelections.isInCombat = false;
		if (pickupLootBags) {
			recordLootInCombatLog();
		}
		combatTurnListeners.onCombatEnded();
		controllers.actorStatsController.setActorMaxAP(world.model.player);
		world.model.uiSelections.selectedPosition = null;
		world.model.uiSelections.selectedMonster = null;
		if (world.model.player.isDead() || canceledCombat) {
			controllers.gameRoundController.resetRoundTimers();
		} else {
			endOfCombatRound();
		}
		if (pickupLootBags && totalExpThisFight > 0) {
			controllers.itemController.lootMonsterBags(killedMonsterBags, totalExpThisFight);
		}
		controllers.gameRoundController.onCombatStateChanged();
		resetCombatState();
	}

	private void recordLootInCombatLog() {
		Loot combinedLoot = Loot.combine(killedMonsterBags);
		if (combinedLoot.gold > 0) {
			world.model.combatLog.append(controllers.getResources().getString(R.string.dialog_loot_foundgold, combinedLoot.gold));
		}
		int itemCount = combinedLoot.items.countItems();
		if (itemCount > 0) {
			StringBuilder itemMessage = new StringBuilder();
			if (itemCount == 1) {
				itemMessage.append(controllers.getResources().getString(R.string.combat_log_item_single));
			} else {
				itemMessage.append(controllers.getResources().getString(R.string.combat_log_item_plural, itemCount));
			}

			// This is clunky and does not support i18n well.  Should use CLDR ListFormatter when we have a minimum API level of 24, but for now this will do.
			boolean firstItem = true;
			for (ItemContainer.ItemEntry entry : combinedLoot.items.items) {
				if (!firstItem) {
					itemMessage.append(controllers.getResources().getString(R.string.combat_log_item_list_separator));
				}
				itemMessage.append(controllers.getResources().getString(R.string.combat_log_item_name_qty, entry.itemType.getName(world.model.player), entry.quantity));
				firstItem = false;
			}
			world.model.combatLog.append(itemMessage.toString());
		}
	}

	private void resetCombatState() {
		killedMonsterBags.clear();
		totalExpThisFight = 0;
		currentActiveMonster = null;
	}

	public void setCombatSelection(Monster selectedMonster) {
		Coord p = selectedMonster.rectPosition.findPositionAdjacentTo(world.model.player.position);
		setCombatSelection(selectedMonster, p);
	}
	public void setCombatSelection(Monster selectedMonster, Coord selectedPosition) {
		if (selectedMonster != null) {
			if (!selectedMonster.isAgressive(world.model.player)) return;
		}
		Coord previousSelection = world.model.uiSelections.selectedPosition;
		if (previousSelection != null) {
			world.model.uiSelections.selectedPosition = null;
			if (selectedPosition == null || !selectedPosition.equals(previousSelection)) {
			} else {
				previousSelection = null;
			}
		}
		world.model.uiSelections.selectedMonster = selectedMonster;
		if (selectedPosition != null) {
			world.model.uiSelections.selectedPosition = new Coord(selectedPosition);
			world.model.uiSelections.isInCombat = true;
		} else {
			world.model.uiSelections.selectedPosition = null;
		}

		if (selectedMonster != null) combatSelectionListeners.onMonsterSelected(selectedMonster, selectedPosition, previousSelection);
		else if (selectedPosition != null) combatSelectionListeners.onMovementDestinationSelected(selectedPosition, previousSelection);
		else if (previousSelection != null) combatSelectionListeners.onCombatSelectionCleared(previousSelection);
		// A selected, already-authorized enemy should start attacking even if
		// the toggle was enabled before that enemy was selected.
		if (selectedMonster != null && autoAttackEnabled) scheduleAutoAttack();
	}

	public void setCombatSelection(Coord p) {
		Monster m = world.model.currentMaps.map.getMonsterAt(p);
		if (m != null) {
			setCombatSelection(m, p);
		} else if (world.model.currentMaps.tileMap.isWalkable(p)) {
			setCombatSelection(null, p);
		}
	}

	private boolean useAPs(int cost) {
		if (controllers.actorStatsController.useAPs(world.model.player, cost)) {
			return true;
		} else {
			combatActionListeners.onPlayerDoesNotHaveEnoughAP();
			return false;
		}
	}

	public boolean canExitCombat() { return getAdjacentAggressiveMonster() == null; }
	private Monster getAdjacentAggressiveMonster() {
		return MovementController.getAdjacentAggressiveMonster(world.model.currentMaps.map, world.model.player);
	}

	public void executeMoveAttack(int dx, int dy) {
		if (!world.model.uiSelections.isPlayersCombatTurn) return;
		// Fleeing has priority over quiz gating and target selection.
		if (fleeingWithoutAnki) {
			if (world.model.uiSelections.selectedPosition != null
					&& world.model.uiSelections.selectedMonster == null) {
				executeCombatMove(world.model.uiSelections.selectedPosition);
			} else if (dx != 0 || dy != 0) {
				executeFlee(dx, dy);
			}
			return;
		}
		if (ankiQuizGateActive) return;

		if (world.model.uiSelections.selectedMonster != null) {
			executePlayerAttack();
		} else if (world.model.uiSelections.selectedPosition != null) {
			executeCombatMove(world.model.uiSelections.selectedPosition);
		} else if (controllers.effectController.isRunningVisualEffect()) {
			return;
		} else if (canExitCombat()) {
			exitCombat(true);
		} else if (dx != 0 || dy != 0) {
			executeFlee(dx, dy);
		} else {
			Monster m = getAdjacentAggressiveMonster();
			if (m == null) return;
			setCombatSelection(m);
            // Selecting an adjacent enemy is not an attack. The next tap
            // requests an Anki card, avoiding an unreviewed free hit.
		}
	}

	private void executeFlee(int dx, int dy) {
		// avoid monster fields when fleeing
		if (!controllers.movementController.findWalkablePosition(dx, dy, AndorsTrailPreferences.MOVEMENTAGGRESSIVENESS_DEFENSIVE)) return;
		Monster m = world.model.currentMaps.map.getMonsterAt(world.model.player.nextPosition);
		if (m != null) return;
		executeCombatMove(world.model.player.nextPosition);
	}

	private AttackResult lastAttackResult;

	public AnkiCombatSession getAnkiCombatSession() {
		return ankiCombatSession;
	}

	public boolean isAnkiQuizGateActive() {
		return ankiQuizGateActive;
	}

	public void setAnkiQuizGateActive(boolean active) {
		this.ankiQuizGateActive = active;
	}

	/**
	 * Emergency self-heal used by the UI watchdog. It never submits an Anki review.
	 */
	public void resetAnkiQuizAndUnlockCombat() {
		ankiCombatSession.resetAll();
		ankiQuizGateActive = false;
		quizAttackEndsTurn = false;
	}

	public void skipAnkiQuizTurn() {
		pendingManualFeedTarget = null;
		pendingVampireAbility = 0;
		if (!world.model.uiSelections.isPlayersCombatTurn) return;
		ankiQuizGateActive = false;
        if (!useAPs(world.model.player.getAttackCost())) {
            endPlayerTurn();
        } else {
            playerActionCompleted();
            if (world.model.uiSelections.isInCombat && world.model.uiSelections.isPlayersCombatTurn
                    && world.model.player.hasAPs(world.model.player.getAttackCost())) {
                continueMomentumOrRequestCard();
            }
        }
	}

	public void executeAnkiQuizAttack() {
		if (!world.model.uiSelections.isInCombat || !world.model.uiSelections.isPlayersCombatTurn) return;
		ankiQuizGateActive = false;

		if (controllers.effectController.isRunningVisualEffect()) {
			// A stray animation should not turn a correct answer into a soft-lock.
			new Handler().postDelayed(this::executeAnkiQuizAttack, 100);
			return;
		}

		if (!world.model.player.hasAPs(world.model.player.getAttackCost())) {
			// If another action consumed AP unexpectedly, resolve the turn instead of leaving
			// the player with a cleared quiz and an unusable attack.
			endPlayerTurn();
			return;
		}

		if (world.model.uiSelections.selectedMonster == null) {
			Monster target = getAdjacentAggressiveMonster();
			if (target == null) {
				if (canExitCombat()) exitCombat(true);
				else endPlayerTurn();
				return;
			}
			setCombatSelection(target);
		}

		if (ankiAuthorizedMode == 0) {
			quizAttackEndsTurn = true;
			executePlayerAttack();
		} else {
			// Stage 2/3 unlocks normal combat; auto attack is optional.
			quizAttackEndsTurn = false;
			scheduleAutoAttack();
		}

	}

	private void executePlayerAttack() {
		if (!hasAnkiMomentumAttack() && !ankiCombatSession.bypassForCurrentTurn) return;
		if (controllers.effectController.isRunningVisualEffect()) {
			quizAttackEndsTurn = false;
			return;
		}
		if (!useAPs(world.model.player.getAttackCost())) {
			quizAttackEndsTurn = false;
			return;
		}
		if (ankiAuthorizedMode == 0) ankiAuthorizedMode = -1;
		final Monster target = world.model.uiSelections.selectedMonster;
		final Coord attackPosition = world.model.uiSelections.selectedPosition;

		final AttackResult attack = playerAttacks(target);
		this.lastAttackResult = attack;

		if (attack.isHit) {
			combatActionListeners.onPlayerAttackSuccess(target, attack);

			if (attack.targetDied) {
				playerKilledMonster(target);
			}

			controllers.skillController.applySkillEffectsFromPlayerAttack(attack, target);
			startAttackEffect(attack, attackPosition, this, CALLBACK_PLAYERATTACK);
		} else {
			combatActionListeners.onPlayerAttackMissed(target, attack);
			controllers.skillController.applySkillEffectsFromPlayerAttack(attack, target);
			startMissedEffect(attack, attackPosition, this, CALLBACK_PLAYERATTACK);
		}
		
	}

    // Only Stage 1 auto-opens another review, after the attack animation.
    // Stages 2/3 use normal player controls until their authorization expires.
    private void continueMomentumOrRequestCard() {
        if (!world.model.uiSelections.isInCombat
                || !world.model.uiSelections.isPlayersCombatTurn
                || !world.model.player.hasAPs(world.model.player.getAttackCost())
                || canExitCombat()) return;
        if (ankiMomentumNeedsCard()) combatTurnListeners.onNewPlayerTurn();
    }

	private void playerAttackCompleted() {
		if (world.model.uiSelections.selectedMonster == null) {
			selectNextAggressiveMonster();
		}

		if (quizAttackEndsTurn) {
			quizAttackEndsTurn = false;
			if (!world.model.uiSelections.isInCombat) return;
			if (canExitCombat()) {
                exitCombat(true);
            } else {
                playerActionCompleted();
                if (world.model.uiSelections.isInCombat
                        && world.model.uiSelections.isPlayersCombatTurn
                        && world.model.player.hasAPs(world.model.player.getAttackCost())) {
                    continueMomentumOrRequestCard();
                }
            }
            return;
        }

        playerActionCompleted();
        if (world.model.uiSelections.isInCombat && world.model.uiSelections.isPlayersCombatTurn) {
            continueMomentumOrRequestCard();
            if (!ankiMomentumNeedsCard()) scheduleAutoAttack();
        }
	}

	public void playerKilledMonster(Monster killedMonster) {
		final Player player = world.model.player;

		Loot loot = world.model.currentMaps.map.getBagOrCreateAt(killedMonster.position);
		killedMonster.createLoot(loot, player);
		VampirismController.onPlayerKilledMonster(controllers, world, killedMonster, loot);

		controllers.monsterSpawnController.remove(world.model.currentMaps.map, killedMonster);
		controllers.effectController.addSplatter(world.model.currentMaps.map, killedMonster);

		controllers.actorStatsController.addActorAP(player, player.getSkillLevel(SkillCollection.SkillID.cleave) * SkillCollection.PER_SKILLPOINT_INCREASE_CLEAVE_AP);
		controllers.actorStatsController.addActorHealth(player, player.getSkillLevel(SkillCollection.SkillID.eater) * SkillCollection.PER_SKILLPOINT_INCREASE_EATER_HEALTH);

		world.model.statistics.addMonsterKill(killedMonster.monsterType);
		controllers.actorStatsController.addExperience(loot.exp);
		world.model.combatLog.append(controllers.getResources().getString(R.string.dialog_monsterloot_gainedexp, loot.exp));

		totalExpThisFight += loot.exp;
		loot.exp = 0;
		controllers.actorStatsController.applyKillEffectsToPlayer(player);
		controllers.actorStatsController.applyOnDeathEffectsToPlayer(player, killedMonster);

		if (!loot.hasItemsOrGold()) {
			world.model.currentMaps.map.removeGroundLoot(loot);
		} else if (world.model.uiSelections.isInCombat) {
			if(!killedMonsterBags.contains(loot))
				killedMonsterBags.add(loot);
		}

		combatActionListeners.onPlayerKilledMonster(killedMonster);

		if (world.model.uiSelections.selectedMonster == killedMonster) {
			selectNextAggressiveMonster();
		}
	}

	private boolean selectNextAggressiveMonster() {
		Monster nextMonster = getAdjacentAggressiveMonster();
		if (nextMonster == null) {
			setCombatSelection(null, null);
			return false;
		}
		setCombatSelection(nextMonster);
		return true;
	}

	public boolean playerHasApLeft() {
		final Player player = world.model.player;
		if (player.hasAPs(player.getUseItemCost())) return true;
		if (player.hasAPs(player.getAttackCost())) return true;
		if (player.hasAPs(player.getMoveCost())) return true;
		return false;
	}
	private void playerActionCompleted() {
		if (!world.model.uiSelections.isInCombat) return;
		if (canExitCombat()) {
			exitCombat(true);
			return;
		}
		if (!playerHasApLeft()) endPlayerTurn();
	}
	private void continueTurn() {
		if (world.model.uiSelections.isPlayersCombatTurn) return;
		if (playerHasApLeft()) {
			world.model.uiSelections.isPlayersCombatTurn = true;
			return;
		}
		handleNextMonsterAction();
	}

	private void executeCombatMove(final Coord dest) {
		if (world.model.uiSelections.selectedMonster != null) return;
		if (dest == null) return;
		// Escaping bypasses Anki, NOT the base game's movement AP cost.
		if (!useAPs(world.model.player.getMoveCost())) return;

		int fleeChanceBias = world.model.player.getSkillLevel(SkillCollection.SkillID.evasion) * SkillCollection.PER_SKILLPOINT_INCREASE_EVASION_FLEE_CHANCE_PERCENTAGE;
		if (Constants.roll100(Constants.FLEE_FAIL_CHANCE_PERCENT - fleeChanceBias)) {
			// startFlee() clears the combat target so directional input can pick an
			// escape route. Restore an adjacent aggressor immediately when the flee
			// roll fails, before the monster turn starts, so the monster/status bar
			// remains visible when the next Anki question appears.
			selectNextAggressiveMonster();
			fleeingFailed();
			return;
		}

		world.model.player.nextPosition.set(dest);
		controllers.movementController.moveToNextIfPossible();
		// If this move does not escape combat, keep fleeing available next turn.
		// exitCombat() is responsible for clearing the flee intent.
		playerActionCompleted();
	}

	private void fleeingFailed() {
		// A failed escape ends the player turn as in the base game, but trying
		// another escape on the next turn must not require an Anki review.
		combatActionListeners.onPlayerFailedFleeing();
		endPlayerTurn();
	}

	private final Handler monsterTurnHandler = new Handler() {
		@Override
		public void handleMessage(Message msg) {
			removeMessages(0);
			CombatController.this.handleNextMonsterAction();
		}
	};
	private void waitForNextMonsterAction() {
		if (controllers.preferences.attackspeed_milliseconds <= 0) {
			handleNextMonsterAction();
		} else {
			monsterTurnHandler.sendEmptyMessageDelayed(0, controllers.preferences.attackspeed_milliseconds);
		}
	}

	public void endPlayerTurn() {
		if (ankiQuizGateActive) return;
		beginMonsterTurn(false);
	}
	private void beginMonsterTurn(boolean isFirstRound) {
		ankiQuizGateActive = false;
		pendingManualFeedTarget = null;
		pendingVampireAbility = 0;
		controllers.actorStatsController.setActorMinAP(world.model.player);
		world.model.uiSelections.isPlayersCombatTurn = false;
		for (MonsterSpawnArea a : world.model.currentMaps.map.spawnAreas) {
			for (Monster m : a.monsters) {
				controllers.actorStatsController.setActorMaxAP(m);
			}
		}
		currentActiveMonster = null;
		if (!isFirstRound) controllers.gameRoundController.onNewMonsterRound();
		handleNextMonsterAction();
	}

	private static enum MonsterAction {
		none, attack, move
	}
	private MonsterAction determineNextMonsterAction(Coord playerPosition) {
		if (currentActiveMonster != null) {
			if (shouldAttackWithMonsterInCombat(currentActiveMonster, playerPosition)) return MonsterAction.attack;
		}

		for (MonsterSpawnArea a : world.model.currentMaps.map.spawnAreas) {
			for (Monster m : a.monsters) {
				if (!m.isAgressive(world.model.player)) continue;

				if (shouldAttackWithMonsterInCombat(m, playerPosition)) {
					currentActiveMonster = m;
					return MonsterAction.attack;
				} else if (shouldMoveMonsterInCombat(m, a, world.model.player, playerPosition)) {
					currentActiveMonster = m;
					return MonsterAction.move;
				}
			}
		}
		return MonsterAction.none;
	}

	private static boolean shouldAttackWithMonsterInCombat(Monster m, Coord playerPosition) {
		if (!m.hasAPs(m.getAttackCost())) return false;
		if (!m.rectPosition.isAdjacentTo(playerPosition)) return false;
		return true;
	}
	private static boolean shouldMoveMonsterInCombat(Monster m, MonsterSpawnArea a, Player p, Coord playerPosition) {
		final MonsterType.AggressionType movementAggressionType = m.getMovementAggressionType();
		if (movementAggressionType == MonsterType.AggressionType.none) return false;

		if (!m.hasAPs(m.getMoveCost())) return false;
		if (m.position.isAdjacentTo(playerPosition)) return false;
		if (!m.isAgressive(p)) return false;

		if (movementAggressionType == MonsterType.AggressionType.protectSpawn) {
			if (a.area.contains(playerPosition)) return true;
		} else if (movementAggressionType == MonsterType.AggressionType.helpOthers) {
			for (Monster o : a.monsters) {
				if (o == m) continue;
				if (o.rectPosition.isAdjacentTo(playerPosition)) return true;
			}
		} else if (movementAggressionType == MonsterType.AggressionType.wholeMap) {
			return true;
		}
		return false;
	}

	private void handleNextMonsterAction() {
		if (!world.model.uiSelections.isMainActivityVisible) return;

		MonsterAction nextMonsterAction = determineNextMonsterAction(world.model.player.position);
		if (nextMonsterAction == MonsterAction.none) {
			endMonsterTurn();
		} else if (nextMonsterAction == MonsterAction.attack) {
			attackWithCurrentMonster();
		} else if (nextMonsterAction == MonsterAction.move) {
			moveCurrentMonster();
		}
	}

	private void moveCurrentMonster() {
		controllers.actorStatsController.useAPs(currentActiveMonster, currentActiveMonster.getMoveCost());
		if (!controllers.monsterMovementController.findPathFor(currentActiveMonster, world.model.player.position)) {
			// Couldn't find a path to move on.
			handleNextMonsterAction();
			return;
		}
		
		final Monster movingMonster = currentActiveMonster;
		controllers.monsterMovementController.moveMonsterToNextPositionDuringCombat(currentActiveMonster, world.model.currentMaps.map, new VisualEffectController.VisualEffectCompletedCallback(){
			@Override
			public void onVisualEffectCompleted(int callbackValue) {
				combatActionListeners.onMonsterMovedDuringCombat(movingMonster);
				handleNextMonsterAction();
			}
		});
		
	}

	private void attackWithCurrentMonster() {
		controllers.actorStatsController.useAPs(currentActiveMonster, currentActiveMonster.getAttackCost());

		combatTurnListeners.onMonsterIsAttacking(currentActiveMonster);
		AttackResult attack = monsterAttacks(currentActiveMonster);
		this.lastAttackResult = attack;

		if (attack.isHit) {
			combatActionListeners.onMonsterAttackSuccess(currentActiveMonster, attack);
			controllers.skillController.applySkillEffectsFromMonsterAttack(attack, currentActiveMonster);
			startAttackEffect(attack, world.model.player.position, this, CALLBACK_MONSTERATTACK);
		} else {
			combatActionListeners.onMonsterAttackMissed(currentActiveMonster, attack);
			controllers.skillController.applySkillEffectsFromMonsterAttack(attack, currentActiveMonster);
			startMissedEffect(attack, world.model.player.position, this, CALLBACK_MONSTERATTACK);
		}
	}

	private static final int CALLBACK_MONSTERATTACK = 0;
	private static final int CALLBACK_PLAYERATTACK = 1;

	@Override
	public void onVisualEffectCompleted(int callbackValue) {
		if (!world.model.uiSelections.isInCombat) return;
		if (callbackValue == CALLBACK_MONSTERATTACK) {
			monsterAttackCompleted();
		} else if (callbackValue == CALLBACK_PLAYERATTACK) {
			playerAttackCompleted();
		}
	}

	private void monsterAttackCompleted() {
		if (lastAttackResult.targetDied) {
			controllers.mapController.handlePlayerDeath();
			return;
		}
		handleNextMonsterAction();
	}

	private void startAttackEffect(AttackResult attack, final Coord position, VisualEffectCompletedCallback callback, int callbackValue) {
		if (controllers.preferences.attackspeed_milliseconds <= 0) {
			callback.onVisualEffectCompleted(callbackValue);
			return;
		}

		String displayValue = attack.damage == 0 ? null : Format.localizeInt(attack.damage);

		controllers.effectController.startEffect(
				position
				, VisualEffectCollection.VisualEffectID.redSplash
				, displayValue
				, callback
				, callbackValue);
	}
	
	private void startMissedEffect(AttackResult attack, final Coord position, VisualEffectCompletedCallback callback, int callbackValue) {
		if (controllers.preferences.attackspeed_milliseconds <= 0) {
			callback.onVisualEffectCompleted(callbackValue);
			return;
		}
		controllers.effectController.startEffect(
				position
				, VisualEffectCollection.VisualEffectID.miss
				, controllers.getResources().getString(R.string.combat_miss_animation_message)
				, callback
				, callbackValue);
	}
	
	
	private void endMonsterTurn() {
		currentActiveMonster = null;
		newPlayerTurn(false);
	}

	private void newPlayerTurn(boolean isFirstRound) {
		if (canExitCombat()) {
			exitCombat(true);
			return;
		}
		controllers.actorStatsController.setActorMaxAP(world.model.player);
		if (!isFirstRound) controllers.gameRoundController.onNewPlayerRound();
		world.model.uiSelections.isPlayersCombatTurn = true;
		if (ankiAuthorizedMode == 1 || ankiAuthorizedMode == 0) ankiAuthorizedMode = -1;
		combatTurnListeners.onNewPlayerTurn();
		if (!ankiMomentumNeedsCard()) scheduleAutoAttack();
	}

	private static boolean hasCriticalAttack(Actor attacker, Actor target) {
		if (!attacker.hasCriticalAttacks()) return false;
		if (target.isImmuneToCriticalHits()) return false;
		return true;
	}

	// see this post for explenations about the calculation: https://andorstrail.com/viewtopic.php?f=3&t=6661
	// if you change code here make sure to run the tests in CombatControllerTest.java
	public static float getAverageDamagePerHit(final Actor attacker, final Actor target) {
		final int numPossibleOutcomes =  attacker.getDamagePotential().max - attacker.getDamagePotential().current + 1;
		float avgNonCriticalDamage = 0;
		for (int n = 0; n < numPossibleOutcomes; n++) {
			avgNonCriticalDamage += max(0, (float) n + attacker.getDamagePotential().current - target.getDamageResistance()) / numPossibleOutcomes;
		}

		float avgCriticalDamage = 0;
		float effectiveCriticalChance = 0;
		if (hasCriticalAttack(attacker, target)) {
			effectiveCriticalChance = attacker.getEffectiveCriticalChance();
		}
		if (effectiveCriticalChance > 0) {
			for (int n = 0; n < numPossibleOutcomes; n++) {
				avgCriticalDamage += max(0, Math.floor((n + attacker.getDamagePotential().current) * attacker.getCriticalMultiplier()) - target.getDamageResistance()) / numPossibleOutcomes;
			}
		}

		float avgDamagePerSuccessfulStrike = (1 - effectiveCriticalChance / 100) * avgNonCriticalDamage + effectiveCriticalChance * avgCriticalDamage / 100;
		return (float)getAttackHitChance(attacker, target) * avgDamagePerSuccessfulStrike / 100;
	}
	private static float getAverageDamagePerTurn(Actor attacker, Actor target) {
		return getAverageDamagePerHit(attacker, target) * attacker.getAttacksPerTurn();
	}
	private static int getTurnsToKillTarget(Actor attacker, Actor target) {
		if (hasCriticalAttack(attacker, target)) {
			if (attacker.getDamagePotential().max * attacker.getCriticalMultiplier() <= target.getDamageResistance()) return 999;
		} else {
			if (attacker.getDamagePotential().max <= target.getDamageResistance()) return 999;
		}

		float averageDamagePerTurn = getAverageDamagePerTurn(attacker, target);
		if (averageDamagePerTurn <= 0) return 100;
		return (int) Math.ceil(target.getMaxHP() / averageDamagePerTurn);
	}
	public int getMonsterDifficulty(Monster monster) {
		// returns [0..100) . 100 == easy.
		int turnsToKillMonster = getTurnsToKillTarget(world.model.player, monster);
		if (turnsToKillMonster >= 999) return 0;
		int turnsToKillPlayer = getTurnsToKillTarget(monster, world.model.player);
		int result = 50 + (turnsToKillPlayer - turnsToKillMonster) * 2;
		if (result <= 1) return 1;
		if (result > 100) return 100;
		return result;
	}

	private AttackResult playerAttacks(Monster currentMonster) {
		AttackResult result = attack(world.model.player, currentMonster);
		return result;
	}

	private AttackResult monsterAttacks(Monster currentMonster) {
		AttackResult result = attack(currentMonster, world.model.player);
		return result;
	}


	private static final int n = 50;
	private static final int F = 40;
	private static final float two_divided_by_PI = (float) (2f / Math.PI);
	/**
	 * @implNote
	 * formula: 50 * (1 + (2 / pi) * atan((attackChance - blockChance - n) / F))
	 * <br/>
	 * n = {@value n}; F = {@value F}
	 * @return [0..100] . 100 == always hit.
	 */
	private static int getAttackHitChance(final Actor attacker, final Actor target) {
		final int c = attacker.getAttackChance() - target.getBlockChance();
		// (2/pi)*atan(..) will vary from -1 to +1 .
		return (int) (50 * (1 + two_divided_by_PI * (float)Math.atan((float)(c-n) / F)));
	}

	private AttackResult attack(final Actor attacker, final Actor target) {
		int hitChance = getAttackHitChance(attacker, target);
		if (!Constants.roll100(hitChance)) {
			applyAttackMissStatusEffects(attacker, target);
			return AttackResult.MISS;
		}

		int damage = Constants.rollValue(attacker.getDamagePotential());
		boolean isCriticalHit = false;
		if (hasCriticalAttack(attacker, target)) {
			isCriticalHit = Constants.roll100(attacker.getEffectiveCriticalChance());
			if (isCriticalHit) {
				damage *= attacker.getCriticalMultiplier();
			}
		}
		damage -= target.getDamageResistance();
		if (damage < 0) damage = 0;
		// The flat Claws bonus is applied exactly once on a successful hit,
		// after resistance, while consuming only that hit's saved charge.
		boolean chargedHit = attacker == world.model.player
				&& VampirismController.consumeCrimsonClawsHit(controllers, world);
		damage = VampirismController.applyCrimsonClawsHitBonus(damage, chargedHit);
		controllers.actorStatsController.removeActorHealth(target, damage);

		applyAttackHitStatusEffects(attacker, target);

		return new AttackResult(true, isCriticalHit, damage, target.isDead());
	}

	private void applyAttackHitStatusEffects(Actor attacker, Actor target) {
		ItemTraits_OnUse[] onHitEffects = attacker.getOnHitEffects();
		ItemTraits_OnHitReceived[] onHitReceivedEffects = target.getOnHitReceivedEffects();
		if (onHitEffects != null) {
			for (ItemTraits_OnUse e : onHitEffects) {
				controllers.actorStatsController.applyUseEffect(attacker, target, e);
			}
		}
		if (onHitReceivedEffects != null) {
			for (ItemTraits_OnHitReceived e : onHitReceivedEffects) {
				controllers.actorStatsController.applyHitReceivedEffect(target, attacker, e);
			}
		}
	}

	private void applyAttackMissStatusEffects(Actor attacker, Actor target) {
		ItemTraits_OnUse[] onMissEffects = attacker.getOnMissEffects();
		ItemTraits_OnHitReceived[] onMissReceivedEffects = target.getOnMissReceivedEffects();
		if (onMissEffects != null) {
			for (ItemTraits_OnUse e : onMissEffects) {
				controllers.actorStatsController.applyUseEffect(attacker, target, e);
			}
		}
		if (onMissReceivedEffects != null) {
			for (ItemTraits_OnHitReceived e : onMissReceivedEffects) {
				controllers.actorStatsController.applyHitReceivedEffect(target, attacker, e);
			}
		}
	}

	public void endOfCombatRound() {
		world.model.worldData.tickWorldTime();
		controllers.gameRoundController.resetRoundTimers();
		VampirismController.onPlayerRound(controllers, world);
		controllers.actorStatsController.applyConditionsToPlayer(world.model.player, false);
		controllers.actorStatsController.applyConditionsToMonsters(world.model.currentMaps.map, true);
	}

	public void monsterSteppedOnPlayer(Monster m) {
		setCombatSelection(m);
		enterCombat(BeginTurnAs.monsters);
	}

	public void startFlee() {
		// Flee pauses auto attacks without disabling the user's preference.
		autoAttackHandler.removeCallbacks(autoAttackStep);
		// Always cancel an unresolved quiz (including a card currently loading),
		// without grading it, spending AP, or starting another card.
		fleeingWithoutAnki = true;
		pendingManualFeedTarget = null;
		pendingVampireAbility = 0;
		ankiCombatSession.resetAll();
		ankiCombatSession.bypassForCurrentTurn = true;
		ankiQuizGateActive = false;
		quizAttackEndsTurn = false;
		setCombatSelection(null, null);
		combatActionListeners.onPlayerStartedFleeing();
	}
}
