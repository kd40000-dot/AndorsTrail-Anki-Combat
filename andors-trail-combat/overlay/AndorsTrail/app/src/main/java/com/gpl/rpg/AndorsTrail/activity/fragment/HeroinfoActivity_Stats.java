package com.gpl.rpg.AndorsTrail.activity.fragment;

import java.util.ArrayList;

import android.content.Intent;
import android.app.AlertDialog;
import android.content.res.Resources;
import android.os.Bundle;
import androidx.fragment.app.Fragment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.View.OnClickListener;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import com.gpl.rpg.AndorsTrail.AndorsTrailApplication;
import com.gpl.rpg.AndorsTrail.Dialogs;
import com.gpl.rpg.AndorsTrail.controller.VampirismController;
import com.gpl.rpg.AndorsTrail.R;
import com.gpl.rpg.AndorsTrail.context.WorldContext;
import com.gpl.rpg.AndorsTrail.model.GameStatistics;
import com.gpl.rpg.AndorsTrail.model.actor.Player;
import com.gpl.rpg.AndorsTrail.model.item.Inventory;
import com.gpl.rpg.AndorsTrail.model.item.ItemTraits_OnHitReceived;
import com.gpl.rpg.AndorsTrail.model.item.ItemTraits_OnUse;
import com.gpl.rpg.AndorsTrail.model.item.ItemType;
import com.gpl.rpg.AndorsTrail.view.ItemEffectsView;
import com.gpl.rpg.AndorsTrail.view.RangeBar;
import com.gpl.rpg.AndorsTrail.view.TraitsInfoView;

public final class HeroinfoActivity_Stats extends Fragment {

	private static final int INTENTREQUEST_LEVELUP = 6;

	private WorldContext world;
	private Player player;
	private GameStatistics statistics;

	private View view;
	private Button levelUpButton;
	private TextView heroinfo_title;
	private TextView heroinfo_reequip_cost;
	private TextView heroinfo_useitem_cost;
	private TextView heroinfo_mode;
	private TextView heroinfo_level;
	private TextView heroinfo_totalexperience;
	private TextView vampireMasteryText;
	private RangeBar vampireMasteryProgressBar;
	private View vampireMasterySection;
	private TextView crimsonClawsDescription;
	private TextView predatorSensesDescription;
	private Button crimsonClawsUnlockButton;
	private Button predatorSensesUnlockButton;
	private TextView basetraitsinfo_max_hp;
	private TextView basetraitsinfo_max_ap;
	private TextView heroinfo_base_reequip_cost;
	private TextView heroinfo_base_useitem_cost;
	private RangeBar rangebar_hp;
	private RangeBar rangebar_exp;
	private RangeBar rangebar_ap;
	private ItemEffectsView actorinfo_onhiteffects;
	private TableLayout heroinfo_basestats_table;
	private ViewGroup heroinfo_container;


	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		AndorsTrailApplication app = AndorsTrailApplication.getApplicationFromActivity(this.getActivity());
		if (!app.isInitialized()) return;
		this.world = app.getWorld();
		this.player = world.model.player;
		this.statistics = world.model.statistics;
	}

	@Override
	public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
		View v = inflater.inflate(R.layout.heroinfo_stats, container, false);
		view = v;

		AndorsTrailApplication app = AndorsTrailApplication.getApplicationFromActivity(this.getActivity());
		if (!app.isInitialized()) return v;
		
		heroinfo_title = (TextView) v.findViewById(R.id.heroinfo_title);
		if (heroinfo_title != null) {
			heroinfo_title.setText(player.getName());
			heroinfo_title.setCompoundDrawablesWithIntrinsicBounds(
					world.tileManager.getPlayerAppearanceDrawable(getResources(), player, true),
					null, null, null);
		}
		heroinfo_container = (ViewGroup) v.findViewById(R.id.heroinfo_container);
		heroinfo_reequip_cost = (TextView) v.findViewById(R.id.heroinfo_reequip_cost);
		heroinfo_useitem_cost = (TextView) v.findViewById(R.id.heroinfo_useitem_cost);
		basetraitsinfo_max_hp = (TextView) v.findViewById(R.id.basetraitsinfo_max_hp);
		basetraitsinfo_max_ap = (TextView) v.findViewById(R.id.basetraitsinfo_max_ap);
		heroinfo_base_reequip_cost = (TextView) v.findViewById(R.id.heroinfo_base_reequip_cost);
		heroinfo_base_useitem_cost = (TextView) v.findViewById(R.id.heroinfo_base_useitem_cost);
		heroinfo_mode = (TextView) v.findViewById(R.id.heroinfo_mode);
		heroinfo_level = (TextView) v.findViewById(R.id.heroinfo_level);
		heroinfo_totalexperience = (TextView) v.findViewById(R.id.heroinfo_totalexperience);
		vampireMasteryText = v.findViewById(R.id.heroinfo_vampire_mastery_text);
		vampireMasteryProgressBar = v.findViewById(R.id.heroinfo_vampire_mastery_bar);
		vampireMasteryProgressBar.init(R.drawable.ui_progress_blood, R.string.vampire_mastery_xp_label);
		vampireMasteryProgressBar.setLargeLabel(true);
		vampireMasterySection = v.findViewById(R.id.heroinfo_vampire_mastery_section);
		crimsonClawsDescription = v.findViewById(R.id.heroinfo_vampire_crimson_description);
		predatorSensesDescription = v.findViewById(R.id.heroinfo_vampire_senses_description);
		crimsonClawsUnlockButton = v.findViewById(R.id.heroinfo_vampire_crimson_unlock);
		predatorSensesUnlockButton = v.findViewById(R.id.heroinfo_vampire_senses_unlock);
		crimsonClawsUnlockButton.setOnClickListener(clicked -> confirmVampireAbilityUnlock(
				VampirismController.ABILITY_CRIMSON_CLAWS, "Crimson Claws"));
		predatorSensesUnlockButton.setOnClickListener(clicked -> confirmVampireAbilityUnlock(
				VampirismController.ABILITY_PREDATORS_SENSES, "Predator's Senses"));
		actorinfo_onhiteffects = (ItemEffectsView) v.findViewById(R.id.actorinfo_onhiteffects);
		heroinfo_basestats_table = (TableLayout) v.findViewById(R.id.heroinfo_basestats_table);

		rangebar_hp = (RangeBar) v.findViewById(R.id.heroinfo_healthbar);
		rangebar_hp.init(R.drawable.ui_progress_health, R.string.heroinfo_healthpoints);
		rangebar_hp.setLargeLabel(true);
		rangebar_exp = (RangeBar) v.findViewById(R.id.heroinfo_expbar);
		rangebar_exp.init(R.drawable.ui_progress_exp, R.string.heroinfo_experiencepoints);
		rangebar_exp.setLargeLabel(true);
		rangebar_ap = (RangeBar) v.findViewById(R.id.heroinfo_apbar);
		rangebar_ap.init(R.drawable.ui_progress_ap, R.string.heroinfo_actionpoints);
		rangebar_ap.setLargeLabel(true);

		levelUpButton = (Button) v.findViewById(R.id.heroinfo_levelup);
		levelUpButton.setOnClickListener(new OnClickListener() {
			@Override
			public void onClick(View arg0) {
				Intent intent = Dialogs.getIntentForLevelUp(getActivity());
				startActivityForResult(intent, INTENTREQUEST_LEVELUP);
				// We disable the button temporarily, so that there is no possibility
				// of clicking it again before the levelup activity has started.
				// See issue:
				// http://code.google.com/p/andors-trail/issues/detail?id=42
				levelUpButton.setEnabled(false);
			}
		});

		return v;
	}

	@Override
	public void onStart() {
		super.onStart();
		update();
	}

	@Override
	public void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		update();
	}

	private void update() {
		if (heroinfo_title != null) {
			heroinfo_title.setText(player.getName());
			heroinfo_title.setCompoundDrawablesWithIntrinsicBounds(
					world.tileManager.getPlayerAppearanceDrawable(getResources(), player, true),
					null, null, null);
		}
		updateTraits();
		updateLevelup();
		updateVampireMastery();
	}

	private void updateVampireMastery() {
		if (vampireMasterySection == null || vampireMasteryText == null) return;
		boolean vampire = VampirismController.isVampire(player);
		vampireMasterySection.setVisibility(vampire ? View.VISIBLE : View.GONE);
		if (!vampire) return;
		int rank = VampirismController.getMasteryRank(world);
		int xp = VampirismController.getMasteryXp(world);
		int next = VampirismController.getXpToNextMasteryRank(world);
		int rankStart = VampirismController.getXpForMasteryRank(rank);
		int points = VampirismController.getMasteryPoints(world);
		// Rank-relative progress: e.g. 120 total XP at Rank 2 = 20 / 150.
		// At maximum rank show a filled bar instead of dividing by zero.
		vampireMasteryProgressBar.update(next > 0 ? next - rankStart : 1,
				next > 0 ? Math.max(0, xp - rankStart) : 1);
		String progress = next > 0 ? xp + " / " + next + " XP to next rank"
				: xp + " XP · Maximum rank";
		vampireMasteryText.setText("Rank " + rank + " · "
				+ VampirismController.getMasteryRankName(rank)
				+ "\n" + progress + "\nMastery points: " + points
				+ "\nSpend mastery points to unlock vampire abilities below.");
		updateVampireAbilityRow(VampirismController.ABILITY_CRIMSON_CLAWS,
				crimsonClawsDescription, crimsonClawsUnlockButton);
		updateVampireAbilityRow(VampirismController.ABILITY_PREDATORS_SENSES,
				predatorSensesDescription, predatorSensesUnlockButton);
	}


	private void updateVampireAbilityRow(int ability, TextView description, Button button) {
		if (VampirismController.hasUnlockedAbility(world, ability)) {
			description.setText("Unlocked · Combat ability coming in the next milestone");
			button.setText("Unlocked");
			button.setEnabled(false);
		} else if (VampirismController.getMasteryRank(world) < VampirismController.ABILITY_MIN_RANK) {
			description.setText("Locked · Requires Vampire Rank 2 · 1 mastery point");
			button.setText("Rank 2");
			button.setEnabled(false);
		} else if (VampirismController.getMasteryPoints(world) < VampirismController.ABILITY_MASTERY_POINT_COST) {
			description.setText("Locked · Requires 1 mastery point");
			button.setText("No points");
			button.setEnabled(false);
		} else {
			description.setText("Available · Costs 1 mastery point · Combat effect coming next");
			button.setText("Unlock");
			button.setEnabled(true);
		}
	}

	private void confirmVampireAbilityUnlock(int ability, String name) {
		if (!VampirismController.canUnlockAbility(world, ability) || getActivity() == null) {
			updateVampireMastery();
			return;
		}
		new AlertDialog.Builder(getActivity())
				.setTitle("Unlock " + name + "?")
				.setMessage("Spend 1 Vampire Mastery point to permanently unlock " + name
						+ "?\\n\\nThe combat effect will be added in the next milestone. "
						+ "This purchase cannot be undone.")
				.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
				.setPositiveButton("Unlock", (dialog, which) -> {
					if (VampirismController.unlockAbility(world, ability)) {
						world.model.combatLog.append("Unlocked vampire ability: " + name + ".");
					}
					updateVampireMastery();
				})
				.show();
	}

	private void updateLevelup() {
		levelUpButton.setEnabled(player.canLevelup());
	}

	private void updateTraits() {
		final Resources res = getResources();
		String mode = "";
		if (statistics.hasUnlimitedLives() && statistics.hasUnlimitedSaves()) {
			mode = res.getString(R.string.heroinfo_unlimited_lives_and_saves);
		} else if (statistics.hasUnlimitedLives()) {
			mode = res.getString(R.string.heroinfo_unlimited_lives);
		} else if (statistics.getStartLives() == 1) {
			mode = res.getString(R.string.heroinfo_one_life);
		} else {
			mode = res.getString(R.string.heroinfo_limited_lives, statistics.getLivesLeft(), statistics.getStartLives());
		}

		heroinfo_mode.setText(mode);
		heroinfo_level.setText(res.getString(R.string.general_integer_value, player.getLevel()));
		heroinfo_totalexperience.setText(res.getString(R.string.general_integer_value, player.getTotalExperience()));
//		heroinfo_ap.update(player.getMaxAP() + "/" + player.getCurrentAP());
		heroinfo_reequip_cost.setText(res.getString(R.string.general_ap_value, player.getReequipCost()));
		heroinfo_useitem_cost.setText(res.getString(R.string.general_ap_value, player.getUseItemCost()));
		basetraitsinfo_max_hp.setText(res.getString(R.string.general_hp_value, player.baseTraits.maxHP));
		basetraitsinfo_max_ap.setText(res.getString(R.string.general_ap_value, player.baseTraits.maxAP));
		heroinfo_base_reequip_cost.setText(res.getString(R.string.general_ap_value, player.baseTraits.reequipCost));
		heroinfo_base_useitem_cost.setText(res.getString(R.string.general_ap_value, player.baseTraits.useItemCost));
		rangebar_hp.update(player.getMaxHP(), player.getCurrentHP());
		rangebar_exp.update(player.getMaxLevelExperience(), player.getCurrentLevelExperience());
		rangebar_ap.update(player.getMaxAP(), player.getCurrentAP());

		TraitsInfoView.update(heroinfo_container, player);
		TraitsInfoView.updateTraitsTable(
			heroinfo_basestats_table
			, player.baseTraits.moveCost
			, player.baseTraits.attackCost
			, player.baseTraits.attackChance
			, player.baseTraits.damagePotential
			, player.baseTraits.criticalSkill
			, player.baseTraits.criticalMultiplier
			, player.baseTraits.blockChance
			, player.baseTraits.damageResistance
			, false
		);

		ArrayList<ItemTraits_OnUse> effects_hit = new ArrayList<ItemTraits_OnUse>();
		ArrayList<ItemTraits_OnUse> effects_miss = new ArrayList<ItemTraits_OnUse>();
		ArrayList<ItemTraits_OnUse> effects_kill = new ArrayList<ItemTraits_OnUse>();
		ArrayList<ItemTraits_OnHitReceived> effects_hitReceived = new ArrayList<ItemTraits_OnHitReceived>();
		ArrayList<ItemTraits_OnHitReceived> effects_missReceived = new ArrayList<ItemTraits_OnHitReceived>();
		for (Inventory.WearSlot slot : Inventory.WearSlot.values()) {
			ItemType type = player.inventory.getItemTypeInWearSlot(slot);
			if (type == null) continue;
			if (type.effects_hit != null) effects_hit.add(type.effects_hit);
			if (type.effects_miss != null) effects_miss.add(type.effects_miss);
			if (type.effects_kill != null) effects_kill.add(type.effects_kill);
			if (type.effects_hitReceived != null) effects_hitReceived.add(type.effects_hitReceived);
			if (type.effects_missReceived != null) effects_missReceived.add(type.effects_missReceived);
		}
		if (effects_hit.isEmpty()) effects_hit = null;
		if (effects_miss.isEmpty()) effects_miss = null;
		if (effects_kill.isEmpty()) effects_kill = null;
		if (effects_hitReceived.isEmpty()) effects_hitReceived = null;
		if (effects_missReceived.isEmpty()) effects_missReceived = null;
		actorinfo_onhiteffects.update(null, null, effects_hit, effects_miss, effects_kill, effects_hitReceived,effects_missReceived, null, false);


		updateStatsTableRow(world.model.statistics.getNumberOfCompletedQuests(world), R.id.heroinfo_gamestats_quests, R.id.heroinfo_gamestats_quests_row);
		updateStatsTableRow(world.model.statistics.getNumberOfVisitedMaps(world), R.id.heroinfo_gamestats_visited_maps, R.id.heroinfo_gamestats_visited_maps_row);
		updateStatsTableRow(world.model.statistics.getDeaths(), R.id.heroinfo_gamestats_deaths, R.id.heroinfo_gamestats_deaths_row);
		updateStatsTableRow(world.model.statistics.getSpentGold(), R.id.heroinfo_gamestats_spent_gold, R.id.heroinfo_gamestats_spent_gold_row);
		updateStatsTableRow(world.model.statistics.getNumberOfUsedItems(), R.id.heroinfo_gamestats_num_used_items, R.id.heroinfo_gamestats_num_used_items_row);
		updateStatsTableRow(world.model.statistics.getNumberOfUsedBonemealPotions(), R.id.heroinfo_gamestats_bonemeals, R.id.heroinfo_gamestats_bonemeals_row);
		updateStatsTableRow(world.model.statistics.getNumberOfKilledMonsters(), R.id.heroinfo_gamestats_num_killed_monsters, R.id.heroinfo_gamestats_num_killed_monsters_row);
		updateStatsTableRow(world.model.statistics.getMostCommonlyUsedItem(world, res), R.id.heroinfo_gamestats_fav_item, R.id.heroinfo_gamestats_fav_item_row1, R.id.heroinfo_gamestats_fav_item_row2);
		updateStatsTableRow(world.model.statistics.getMostPowerfulKilledMonster(world), R.id.heroinfo_gamestats_top_boss, R.id.heroinfo_gamestats_top_boss_row1, R.id.heroinfo_gamestats_top_boss_row2);
		updateStatsTableRow(world.model.statistics.getTop5MostCommonlyKilledMonsters(world, res), R.id.heroinfo_gamestats_fav_monsters, R.id.heroinfo_gamestats_fav_monsters_row1, R.id.heroinfo_gamestats_fav_monsters_row2);
	}

	private void updateStatsTableRow(int value, int textView, int tableRow) {
		String s = (value > 0) ? getResources().getString(R.string.general_integer_value, value) : null;
		updateStatsTableRow(s, textView, tableRow, 0);
	}

	private void updateStatsTableRow(String value, int textView, int tableRow1, int tableRow2) {
		TextView tv = (TextView) view.findViewById(textView);
		TableRow tr1 = (TableRow) view.findViewById(tableRow1);
		TableRow tr2 = null;
		if (tableRow2 != 0) tr2 = (TableRow) view.findViewById(tableRow2);
		if (value != null) {
			tv.setText(value);
			tr1.setVisibility(View.VISIBLE);
			if (tr2 != null) tr2.setVisibility(View.VISIBLE);
		} else {
			tr1.setVisibility(View.GONE);
			if (tr2 != null) tr2.setVisibility(View.GONE);
		}
	}
}
