package com.gpl.rpg.AndorsTrail.activity.fragment;

import java.util.ArrayList;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import androidx.fragment.app.Fragment;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.AdapterView.OnItemClickListener;
import android.widget.ListView;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.gpl.rpg.AndorsTrail.AndorsTrailApplication;
import com.gpl.rpg.AndorsTrail.Dialogs;
import com.gpl.rpg.AndorsTrail.R;
import com.gpl.rpg.AndorsTrail.context.ControllerContext;
import com.gpl.rpg.AndorsTrail.context.WorldContext;
import com.gpl.rpg.AndorsTrail.model.ability.SkillCollection;
import com.gpl.rpg.AndorsTrail.model.actor.Player;
import com.gpl.rpg.AndorsTrail.view.SkillListAdapter;
import com.gpl.rpg.AndorsTrail.view.SpinnerEmulator;
import com.gpl.rpg.AndorsTrail.view.SkillFormRegistry;
import java.util.List;
public final class HeroinfoActivity_Skills extends Fragment {

	private static final int INTENTREQUEST_SKILLINFO = 12;

	private WorldContext world;
	private ControllerContext controllers;
	private Player player;

	private TextView listskills_number_of_increases;
	ListView skillList;
	private ArrayList<SkillListAdapter> skillListCategoryViewsAdapters = new ArrayList<SkillListAdapter>();
	private LinearLayout formTabs;
	private LinearLayout skillFilters;
	private ScrollView formScroll;
	private FrameLayout formContent;
	private String selectedFormId = "human";
	private List<SkillFormRegistry.Form> forms;

	@Override
	public void onCreate(Bundle savedInstanceState) {
		super.onCreate(savedInstanceState);
		AndorsTrailApplication app = AndorsTrailApplication.getApplicationFromActivity(getActivity());
		if (!app.isInitialized()) return;
		this.world = app.getWorld();
		this.controllers = app.getControllerContext();
		this.player = world.model.player;
	}

	@Override
	public void onSaveInstanceState(Bundle state) {
		super.onSaveInstanceState(state);
		state.putString("selectedSkillForm", selectedFormId);
	}

	@Override
	public View onCreateView(LayoutInflater inflater, ViewGroup container, Bundle savedInstanceState) {
		View v = inflater.inflate(R.layout.heroinfo_skill_list, container, false);
		
		AndorsTrailApplication app = AndorsTrailApplication.getApplicationFromActivity(this.getActivity());
		if (!app.isInitialized()) return v;
		
		final Activity ctx = getActivity();
		if (savedInstanceState != null)
			selectedFormId = savedInstanceState.getString("selectedSkillForm", "human");
		formTabs = v.findViewById(R.id.skillList_form_tabs);
		skillFilters = v.findViewById(R.id.skillList_filters_spinners);
		formScroll = v.findViewById(R.id.skillList_form_scroll);
		formContent = v.findViewById(R.id.skillList_form_custom_content);

		new SpinnerEmulator(v,R.id.skillList_category_filters_button, R.array.skill_category_filters, R.string.heroinfo_skill_categories) {
			@Override
			public void setValue(int value) {
				world.model.uiSelections.selectedSkillCategory = value;
			}
			@Override
			public void selectionChanged(int value) {
				reloadShownCategory();
			}
			@Override
			public int getValue() {
				return world.model.uiSelections.selectedSkillCategory;
			}
		};
		new SpinnerEmulator(v,R.id.skillList_sort_filters_button, R.array.skill_sort_filters, R.string.heroinfo_skill_sort) {
			@Override
			public void setValue(int value) {
				world.model.uiSelections.selectedSkillSort = value;
			}
			@Override
			public void selectionChanged(int value) {
				reloadShownSort();
			}
			@Override
			public int getValue() {
				return world.model.uiSelections.selectedSkillSort;
			}
		};
		

		for(int i = 0; i< SkillCollection.SkillCategory.values().length; i++){
			// Creates a list of adapters for each category.
			// The adapter at position 0 has all items.
			// length + 1 in order to create an extra position for "all"
			skillListCategoryViewsAdapters.add(
					new SkillListAdapter(ctx, world.skills.getAllSkills(), player, i));
		}
		
		skillList = (ListView) v.findViewById(R.id.heroinfo_listskills_list);
		skillList.setAdapter(getCurrentCategoryAdapter());
		skillList.setOnItemClickListener(new OnItemClickListener() {
			@Override
			public void onItemClick(AdapterView<?> parent, View v, int position, long id) {
				Intent intent = Dialogs.getIntentForSkillInfo(ctx,
						getCurrentCategoryAdapter().getItem(position).id);
				startActivityForResult(intent, INTENTREQUEST_SKILLINFO);
			}
		});
		listskills_number_of_increases = (TextView) v.findViewById(R.id.heroinfo_listskills_number_of_increases);
		rebuildFormTabs();
		return v;
	}


	/** Builds the form row from the registered playable forms, not a fixed pair. */
	private void rebuildFormTabs() {
		forms = SkillFormRegistry.availableForms(player);
		boolean stillAvailable = false;
		for (SkillFormRegistry.Form form : forms)
			if (form.id.equals(selectedFormId)) stillAvailable = true;
		if (!stillAvailable) selectedFormId = "human";
		formTabs.removeAllViews();
		for (SkillFormRegistry.Form form : forms) {
			Button tab = new Button(getActivity());
			tab.setText(form.label);
			tab.setAllCaps(false);
			tab.setOnClickListener(view -> {
				selectedFormId = form.id;
				showSelectedForm();
			});
			formTabs.addView(tab, new LinearLayout.LayoutParams(
					LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
		}
		showSelectedForm();
	}

	private void showSelectedForm() {
		boolean human = "human".equals(selectedFormId);
		skillList.setVisibility(human ? View.VISIBLE : View.GONE);
		skillFilters.setVisibility(human ? View.VISIBLE : View.GONE);
		formScroll.setVisibility(human ? View.GONE : View.VISIBLE);
		formContent.removeAllViews();
		for (int i = 0; i < forms.size(); i++) {
			View tab = formTabs.getChildAt(i);
			boolean active = forms.get(i).id.equals(selectedFormId);
			tab.setSelected(active);
			tab.setAlpha(active ? 1f : 0.68f);
		}
		if (human) {
			updateSkillList();
		} else {
			listskills_number_of_increases.setVisibility(View.GONE);
			for (SkillFormRegistry.Form form : forms) {
				if (!form.id.equals(selectedFormId)) continue;
				View panel = form.createPanel(getActivity(), world);
				if (panel != null) formContent.addView(panel,
						new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT,
								FrameLayout.LayoutParams.WRAP_CONTENT));
				break;
			}
		}
	}

	private void reloadShownSort() {
		int v = world.model.uiSelections.selectedSkillSort;
		if(v==0) getCurrentCategoryAdapter().sortDefault();
		if(v==1) getCurrentCategoryAdapter().sortByName();
		if(v==2) getCurrentCategoryAdapter().sortByPoints();
		if(v==3) getCurrentCategoryAdapter().sortByUnlocked();

		updateSkillList();
	}

	private void reloadShownCategory() {
		skillList.setAdapter(getCurrentCategoryAdapter());
		updateSkillList();
	}
	private SkillListAdapter getCurrentCategoryAdapter(){
		return skillListCategoryViewsAdapters.get(
				world.model.uiSelections.selectedSkillCategory);
	}

	@Override
	public void onStart() {
		super.onStart();
		update();
	}

	@Override
	public void onResume() {
		super.onResume();
		// Refresh purchased Vampire skills when returning from their detail popup.
		if (formTabs != null && forms != null && !"human".equals(selectedFormId)) showSelectedForm();
	}

	@Override
	public void onActivityResult(int requestCode, int resultCode, Intent data) {
		super.onActivityResult(requestCode, resultCode, data);
		switch (requestCode) {
		case INTENTREQUEST_SKILLINFO:
			if (resultCode != Activity.RESULT_OK) break;

			SkillCollection.SkillID skillID = SkillCollection.SkillID.valueOf(data.getExtras().getString("skillID"));
			controllers.skillController.levelUpSkillManually(player, world.skills.getSkill(skillID));
			break;
		}
		update();
	}

	private void update() {
		if (formTabs != null) rebuildFormTabs();
		else updateSkillList();
	}

	private void updateSkillList() {
		if (!"human".equals(selectedFormId)) return;
		int numberOfSkillIncreases = player.getAvailableSkillIncreases();
		if (numberOfSkillIncreases > 0) {
			if (numberOfSkillIncreases == 1) {
				listskills_number_of_increases.setText(R.string.skill_number_of_increases_one);
			} else {
				listskills_number_of_increases.setText(getResources().getString(R.string.skill_number_of_increases_several, numberOfSkillIncreases));
			}
			listskills_number_of_increases.setVisibility(View.VISIBLE);
		} else {
			listskills_number_of_increases.setVisibility(View.GONE);
		}
		getCurrentCategoryAdapter().notifyDataSetInvalidated();
	}
}
