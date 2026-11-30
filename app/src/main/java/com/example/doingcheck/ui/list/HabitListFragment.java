package com.example.doingcheck.ui.list;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.LinearLayout;
import android.widget.Spinner;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.doingcheck.R;
import com.example.doingcheck.data.HabitRepository;
import com.example.doingcheck.model.Category;
import com.example.doingcheck.model.Habit;
import com.example.doingcheck.ui.MainActivity;
import com.example.doingcheck.util.PrefsManager;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;

import java.util.List;

/**
 * HabitListFragment: Full habit list with category ChipGroup filter, Spinner sort (Chapter 206),
 * and paused toggle (T08 B3).
 */
public class HabitListFragment extends Fragment implements MainActivity.Refreshable {

    private HabitRepository repository;
    private PrefsManager prefs;

    private ChipGroup chipGroupFilter;
    private Spinner spinnerSort;
    private MaterialSwitch switchShowPaused;
    private RecyclerView rvHabitList;
    private LinearLayout layoutEmpty;

    private HabitListAdapter adapter;
    private long selectedCategoryId = -1L;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_habit_list, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        repository = new HabitRepository(requireContext());
        prefs = new PrefsManager(requireContext());

        chipGroupFilter = view.findViewById(R.id.chip_group_filter);
        spinnerSort = view.findViewById(R.id.spinner_sort);
        switchShowPaused = view.findViewById(R.id.switch_show_paused);
        rvHabitList = view.findViewById(R.id.rv_habit_list);
        layoutEmpty = view.findViewById(R.id.layout_list_empty);

        adapter = new HabitListAdapter(habit -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openHabitDetail(habit.getId());
            }
        });
        rvHabitList.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvHabitList.setAdapter(adapter);

        // Sort Spinner (Chapter 206: Spinner + Resources string-array)
        String[] sortOptions = getResources().getStringArray(R.array.sort_options);
        ArrayAdapter<String> spinnerAdapter = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_spinner_item, sortOptions);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSort.setAdapter(spinnerAdapter);
        spinnerSort.setSelection(prefs.getListSortOrder());
        spinnerSort.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                prefs.setListSortOrder(position);
                loadHabits();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        switchShowPaused.setChecked(prefs.isShowPausedHabits());
        switchShowPaused.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.setShowPausedHabits(isChecked);
            loadHabits();
        });

        View.OnClickListener addAction = v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).openAddHabit();
            }
        };
        view.findViewById(R.id.fab_list_add).setOnClickListener(addAction);
        view.findViewById(R.id.btn_list_empty_add).setOnClickListener(addAction);

        refreshData();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshData();
    }

    @Override
    public void refreshData() {
        if (!isAdded() || repository == null) return;
        buildCategoryChips();
        loadHabits();
    }

    private void buildCategoryChips() {
        chipGroupFilter.removeAllViews();

        Chip allChip = new Chip(requireContext());
        allChip.setText(R.string.all);
        allChip.setCheckable(true);
        allChip.setChecked(selectedCategoryId <= 0);
        allChip.setOnClickListener(v -> {
            selectedCategoryId = -1L;
            loadHabits();
        });
        chipGroupFilter.addView(allChip);

        List<Category> categories = repository.getAllCategories();
        for (Category cat : categories) {
            Chip chip = new Chip(requireContext());
            chip.setText(cat.getName());
            chip.setCheckable(true);
            chip.setChecked(cat.getId() == selectedCategoryId);
            chip.setOnClickListener(v -> {
                selectedCategoryId = cat.getId();
                loadHabits();
            });
            chipGroupFilter.addView(chip);
        }
    }

    private void loadHabits() {
        List<Habit> list = repository.getFilteredAndSortedHabits(
                selectedCategoryId,
                prefs.isShowPausedHabits(),
                prefs.getListSortOrder()
        );
        adapter.submitList(list);
        boolean isEmpty = list.isEmpty();
        layoutEmpty.setVisibility(isEmpty ? View.VISIBLE : View.GONE);
        rvHabitList.setVisibility(isEmpty ? View.GONE : View.VISIBLE);
    }
}
