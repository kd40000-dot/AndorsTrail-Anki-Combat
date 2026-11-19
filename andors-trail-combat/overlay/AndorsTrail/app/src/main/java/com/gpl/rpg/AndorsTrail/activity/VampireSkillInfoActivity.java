package com.gpl.rpg.AndorsTrail.activity;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;

import com.gpl.rpg.AndorsTrail.AndorsTrailApplication;
import com.gpl.rpg.AndorsTrail.R;
import com.gpl.rpg.AndorsTrail.context.WorldContext;
import com.gpl.rpg.AndorsTrail.controller.VampirismController;
import com.gpl.rpg.AndorsTrail.util.ThemeHelper;

/**
 * Uses the original skill_info_view, the same dialog theme, and Level up / Close
 * actions as Human skills. A mastery unlock is a one-time purchase, not a buff.
 */
public final class VampireSkillInfoActivity extends AndorsTrailBaseActivity {
    public static final String EXTRA_ABILITY = "vampireAbility";
    private WorldContext world;
    private int ability;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        setTheme(ThemeHelper.getDialogTheme());
        super.onCreate(savedInstanceState);
        AndorsTrailApplication app = AndorsTrailApplication.getApplicationFromActivity(this);
        if (!app.isInitialized()) { finish(); return; }
        world = app.getWorld();
        ability = getIntent().getIntExtra(EXTRA_ABILITY, -1);
        if (!VampirismController.isVampire(world.model.player)
                || !VampirismController.isKnownVampireAbility(ability)) {
            finish();
            return;
        }
        initializeView(this, R.layout.skill_info_view, R.id.skillinfo_root);

        String name = ability == VampirismController.ABILITY_CRIMSON_CLAWS
                ? "Crimson Claws" : "Predator's Senses";
        int icon = ability == VampirismController.ABILITY_CRIMSON_CLAWS
                ? R.drawable.ui_icon_vampire_claws : R.drawable.ui_icon_vampire_senses;

        TextView title = findViewById(R.id.skillinfo_title);
        title.setText(name);
        title.setCompoundDrawablesWithIntrinsicBounds(icon, 0, 0, 0);

        boolean unlocked = VampirismController.hasUnlockedAbility(world, ability);
        TextView level = findViewById(R.id.skillinfo_currentlevel);
        level.setText("Level: " + (unlocked ? 1 : 0) + " / 1");

        TextView description = findViewById(R.id.skillinfo_longdescription);
        if (ability == VampirismController.ABILITY_CRIMSON_CLAWS) {
            description.setText("A supernatural melee technique that will let you spend "
                    + "Blood Power to empower your claws. Planned effect: spend 15 BP "
                    + "for three successful melee hits, each dealing +2 damage; "
                    + "misses will not consume charges.\n\n"
                    + "Once unlocked, activate this skill using the Powers menu during combat. "
                    + "Activation requires an Anki review and spends Blood Power only on success.");
        } else {
            description.setText("Heightened predatory awareness that will sharpen "
                    + "your attacks and defenses. Planned effect: spend 10 BP "
                    + "for +8 attack chance and +5 block chance for five combat rounds.\n\n"
                    + "Once unlocked, activate this skill using the Powers menu during combat. "
                    + "Activation requires an Anki review and spends Blood Power only on success.");
        }

        TextView requirement = findViewById(R.id.skillinfo_requirement);
        if (unlocked) {
            requirement.setText("Unlocked permanently. Activate through combat → Powers.");
        } else {
            requirement.setText("Requires Vampire Mastery Rank 2 and "
                    + "1 unspent Vampire Mastery point.\n"
                    + "Current rank: " + VampirismController.getMasteryRank(world)
                    + " · Available points: " + VampirismController.getMasteryPoints(world)
                    + "\nThe purchase is permanent and cannot be refunded.");
            requirement.setEnabled(!VampirismController.canUnlockAbility(world, ability));
        }

        Button close = findViewById(R.id.skillinfoinfo_close);
        close.setOnClickListener(v -> {
            setResult(RESULT_CANCELED);
            finish();
        });
        close.post(close::requestFocus);

        Button action = findViewById(R.id.skillinfoinfo_action);
        action.setEnabled(VampirismController.canUnlockAbility(world, ability));
        action.setOnClickListener(v -> confirmUnlock(name));
    }

    private void confirmUnlock(String name) {
        if (!VampirismController.canUnlockAbility(world, ability)) return;
        new AlertDialog.Builder(this)
                .setTitle("Unlock " + name + "?")
                .setMessage("Spend 1 Vampire Mastery point to permanently unlock "
                        + name + "?\n\nThe power becomes available from the combat Powers menu.")
                .setNegativeButton("Cancel", (dialog, which) -> dialog.dismiss())
                .setPositiveButton("Unlock", (dialog, which) -> {
                    if (VampirismController.unlockAbility(world, ability)) {
                        world.model.combatLog.append("Unlocked vampire ability: " + name + ".");
                        setResult(RESULT_OK);
                        finish();
                    }
                })
                .show();
    }
}
