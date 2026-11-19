package com.gpl.rpg.AndorsTrail.view;

import android.content.Context;
import android.view.View;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import com.gpl.rpg.AndorsTrail.context.WorldContext;
import com.gpl.rpg.AndorsTrail.controller.VampirismController;
import com.gpl.rpg.AndorsTrail.model.actor.Player;

/** Extensible list of character forms that may own separate skill trees. */
public final class SkillFormRegistry {
    public interface Eligibility { boolean isAvailable(Player player); }
    public interface PanelFactory { View create(Context context, WorldContext world); }
    public static final class Form {
        public final String id, label;
        private final Eligibility eligibility;
        private final PanelFactory factory;
        public Form(String id, String label, Eligibility eligibility, PanelFactory factory) {
            this.id=id; this.label=label; this.eligibility=eligibility; this.factory=factory;
        }
        public boolean available(Player player) { return player != null && eligibility.isAvailable(player); }
        public View createPanel(Context ctx, WorldContext world) {
            return factory == null ? null : factory.create(ctx, world);
        }
    }
    private static final List<Form> FORMS = new ArrayList<>();
    static {
        register(new Form("human","Human",p->true,null));
        register(new Form("vampire","Vampire",VampirismController::isVampire,
                (ctx,w)->new VampireSkillPanel(ctx,w)));
        // Future forms register here: e.g. Werewolf with its own eligibility/panel.
    }
    private SkillFormRegistry() {}
    public static void register(Form form) {
        if (form == null || form.id == null || form.id.isEmpty()) throw new IllegalArgumentException("form");
        for(Form f:FORMS) if(f.id.equals(form.id)) throw new IllegalArgumentException("duplicate form");
        FORMS.add(form);
    }
    public static List<Form> availableForms(Player player) {
        ArrayList<Form> result=new ArrayList<>();
        for(Form f:FORMS) if(f.available(player)) result.add(f);
        return Collections.unmodifiableList(result);
    }
}
