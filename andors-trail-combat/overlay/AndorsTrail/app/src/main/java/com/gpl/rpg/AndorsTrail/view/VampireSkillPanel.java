package com.gpl.rpg.AndorsTrail.view;

import android.content.Context;
import android.content.Intent;
import android.util.TypedValue;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.gpl.rpg.AndorsTrail.R;
import com.gpl.rpg.AndorsTrail.activity.VampireSkillInfoActivity;
import com.gpl.rpg.AndorsTrail.context.WorldContext;
import com.gpl.rpg.AndorsTrail.controller.VampirismController;

/** Same native skill-list rows as Human; Vampire progression itself lives in Overview. */
public final class VampireSkillPanel extends LinearLayout {
    private final WorldContext world;

    public VampireSkillPanel(Context context, WorldContext world) {
        super(context);
        this.world = world;
        setOrientation(VERTICAL);
        setBackgroundResource(android.R.color.transparent);
        addSkill(VampirismController.ABILITY_CRIMSON_CLAWS,
                "Crimson Claws", "Empowered melee attacks", R.drawable.ui_icon_vampire_claws);
        addSeparator();
        addSkill(VampirismController.ABILITY_PREDATORS_SENSES,
                "Predator's Senses", "Heightened combat awareness", R.drawable.ui_icon_vampire_senses);
    }

    private void addSkill(int ability, String name, String summary, int iconRes) {
        View entry = View.inflate(getContext(), R.layout.skill_listentry_view, null);
        ImageView icon = entry.findViewById(R.id.skillentry_icon);
        TextView title = entry.findViewById(R.id.skillentry_title);
        TextView description = entry.findViewById(R.id.skillentry_description);
        icon.setImageResource(iconRes);
        boolean unlocked = VampirismController.hasUnlockedAbility(world, ability);
        title.setText(unlocked ? name + " (1)" : name);
        description.setText(summary);
        // Match the native SkillListAdapter's highlighting policy:
        // when skill points remain, highlight skills eligible for a new level;
        // otherwise, highlight skills the player has already purchased.
        boolean enabled;
        if (VampirismController.getMasteryPoints(world) > 0) {
            enabled = VampirismController.canUnlockAbility(world, ability);
        } else {
            enabled = unlocked;
        }
        icon.setEnabled(enabled);
        title.setEnabled(enabled);
        description.setEnabled(enabled);
        // Locked entries remain tappable to explain requirements, as requested.
        entry.setClickable(true);
        entry.setOnClickListener(view -> {
            Intent intent = new Intent(getContext(), VampireSkillInfoActivity.class);
            intent.putExtra(VampireSkillInfoActivity.EXTRA_ABILITY, ability);
            getContext().startActivity(intent);
        });
        addView(entry, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
    }

    private void addSeparator() {
        View separator = new View(getContext());
        TypedValue attr = new TypedValue();
        if (getContext().getTheme().resolveAttribute(R.attr.ui_theme_listseparator_drawable, attr, true)) {
            if (attr.resourceId != 0) separator.setBackgroundResource(attr.resourceId);
            else separator.setBackgroundColor(attr.data);
        }
        addView(separator, new LayoutParams(LayoutParams.MATCH_PARENT,
                Math.max(1, (int) (getResources().getDisplayMetrics().density + 0.5f))));
    }
}
