package com.gpl.rpg.AndorsTrail.view;

import android.app.AlertDialog;
import android.content.Context;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import com.gpl.rpg.AndorsTrail.R;
import com.gpl.rpg.AndorsTrail.context.WorldContext;
import com.gpl.rpg.AndorsTrail.controller.VampirismController;

/** Vampire mastery and unlock choices, hosted by the Vampire Skills form. */
public final class VampireSkillPanel extends LinearLayout {
    private final WorldContext world;
    private final TextView vampireMasteryText;
    private final RangeBar vampireMasteryProgressBar;
    private final TextView crimsonClawsDescription;
    private final TextView predatorSensesDescription;
    private final Button crimsonClawsUnlockButton;
    private final Button predatorSensesUnlockButton;

    public VampireSkillPanel(Context context, WorldContext world) {
        super(context);
        this.world = world;
        setOrientation(VERTICAL);
        View.inflate(context, R.layout.heroinfo_vampire_skill_panel, this);
		vampireMasteryText = findViewById(R.id.heroinfo_vampire_mastery_text);
		vampireMasteryProgressBar = findViewById(R.id.heroinfo_vampire_mastery_bar);
		vampireMasteryProgressBar.init(R.drawable.ui_progress_blood, R.string.vampire_mastery_xp_label);
		vampireMasteryProgressBar.setLargeLabel(true);
		crimsonClawsDescription = findViewById(R.id.heroinfo_vampire_crimson_description);
		predatorSensesDescription = findViewById(R.id.heroinfo_vampire_senses_description);
		crimsonClawsUnlockButton = findViewById(R.id.heroinfo_vampire_crimson_unlock);
		predatorSensesUnlockButton = findViewById(R.id.heroinfo_vampire_senses_unlock);
		crimsonClawsUnlockButton.setOnClickListener(clicked -> confirmVampireAbilityUnlock(
				VampirismController.ABILITY_CRIMSON_CLAWS, "Crimson Claws"));
		predatorSensesUnlockButton.setOnClickListener(clicked -> confirmVampireAbilityUnlock(
				VampirismController.ABILITY_PREDATORS_SENSES, "Predator's Senses"));
        refresh();
    }

	private void refresh() {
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
		if (!VampirismController.canUnlockAbility(world, ability) || getContext() == null) {
			refresh();
			return;
		}
		new AlertDialog.Builder(getContext())
				.setTitle("Unlock " + name + "?")
				.setMessage("Spend 1 Vampire Mastery point to permanently unlock " + name
						+ "?\\n\\nThe combat effect will be added in the next milestone. "
						+ "This purchase cannot be undone.")
				.setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
				.setPositiveButton("Unlock", (dialog, which) -> {
					if (VampirismController.unlockAbility(world, ability)) {
						world.model.combatLog.append("Unlocked vampire ability: " + name + ".");
					}
					refresh();
				})
				.show();
	}


}
