package com.gpl.rpg.AndorsTrail.view;

import android.content.res.Resources;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;

import com.gpl.rpg.AndorsTrail.R;
import com.gpl.rpg.AndorsTrail.controller.VampirismController;
import com.gpl.rpg.AndorsTrail.resource.tiles.TileManager;

/** Shared exact crimson artwork for active status icons and character Overview. */
public final class VampireConditionIconHelper {
    private VampireConditionIconHelper() { }

    public static int getIconResource(String conditionId) {
        if (VampirismController.CONDITION_CRIMSON_CLAWS.equals(conditionId))
            return R.drawable.ui_icon_vampire_claws;
        if (VampirismController.CONDITION_PREDATOR_SENSES.equals(conditionId))
            return R.drawable.ui_icon_vampire_senses;
        return 0; // Other actor conditions keep their native sprites.
    }

    /** Render the skill vector at the same tile size used for normal conditions. */
    public static Bitmap createNativeTileBitmap(Resources res, TileManager tileManager, int iconRes) {
        int tileSize = Math.max(1, tileManager.tileSize);
        Bitmap icon = Bitmap.createBitmap(tileSize, tileSize, Bitmap.Config.ARGB_8888);
        Drawable vector = res.getDrawable(iconRes);
        vector.setBounds(0, 0, tileSize, tileSize);
        vector.draw(new Canvas(icon));
        return icon;
    }
}
