package com.example.doingcheck.ui.edit;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.example.doingcheck.R;
import com.example.doingcheck.data.HabitRepository;
import com.example.doingcheck.model.Category;
import com.example.doingcheck.model.Habit;
import com.example.doingcheck.reminder.ReminderScheduler;
import com.example.doingcheck.ui.BaseActivity;
import com.example.doingcheck.util.DateUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Add / Edit Habit Activity with DatePickerDialog, TimePickerDialog, multi-category ChipGroup,
 * custom category AlertDialog, and full onSaveInstanceState rotation preservation (T08 C1 & C4-b).
 */
public class HabitEditActivity extends BaseActivity {

    public static final String EXTRA_HABIT_ID = "extra_habit_id";

    private static final String STATE_SINCE = "state_since";
    private static final String STATE_HOUR = "state_hour";
    private static final String STATE_MINUTE = "state_minute";
    private static final String STATE_WEEKDAYS = "state_weekdays";
    private static final String STATE_CATEGORIES = "state_categories";

    private HabitRepository repository;
    private long editingHabitId = -1L;

    private TextView tvHeader;
    private TextInputEditText etName;
    private TextInputEditText etReason;
    private MaterialButton btnPickSince;
    private RadioGroup rgPeriodType;
    private ChipGroup chipGroupWeekdays;
    private ChipGroup chipGroupCategories;
    private MaterialSwitch switchReminder;
    private MaterialButton btnPickReminderTime;
    private MaterialSwitch switchPaused;

    private String selectedSinceDate = DateUtils.today();
    private int reminderHour = 9;
    private int reminderMinute = 0;
    private final Set<Integer> selectedWeekdays = new HashSet<>();
    private final Set<Long> selectedCategoryIds = new HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_habit_edit);

        repository = new HabitRepository(this);
        editingHabitId = getIntent().getLongExtra(EXTRA_HABIT_ID, -1L);

        tvHeader = findViewById(R.id.tv_edit_header);
        etName = findViewById(R.id.et_habit_name);
        etReason = findViewById(R.id.et_habit_reason);
        btnPickSince = findViewById(R.id.btn_pick_since_date);
        rgPeriodType = findViewById(R.id.rg_period_type);
        chipGroupWeekdays = findViewById(R.id.chip_group_weekdays);
        chipGroupCategories = findViewById(R.id.chip_group_edit_categories);
        switchReminder = findViewById(R.id.switch_reminder);
        btnPickReminderTime = findViewById(R.id.btn_pick_reminder_time);
        switchPaused = findViewById(R.id.switch_paused);

        findViewById(R.id.iv_edit_back).setOnClickListener(v -> finish());

        if (editingHabitId > 0) {
            tvHeader.setText(R.string.edit_title_update);
        } else {
            tvHeader.setText(R.string.edit_title_add);
        }

        if (savedInstanceState != null) {
            selectedSinceDate = savedInstanceState.getString(STATE_SINCE, DateUtils.today());
            reminderHour = savedInstanceState.getInt(STATE_HOUR, 9);
            reminderMinute = savedInstanceState.getInt(STATE_MINUTE, 0);
            int[] days = savedInstanceState.getIntArray(STATE_WEEKDAYS);
            if (days != null) {
                for (int d : days) selectedWeekdays.add(d);
            }
            long[] cats = savedInstanceState.getLongArray(STATE_CATEGORIES);
            if (cats != null) {
                for (long c : cats) selectedCategoryIds.add(c);
            }
        } else if (editingHabitId > 0) {
            loadExistingHabit();
        } else {
            // Default Mon-Fri selected if user switches to weekly
            for (int d = 1; d <= 5; d++) selectedWeekdays.add(d);
        }

        setupWeekdayChips();
        setupCategoryChips();
        updateDateAndTimeButtons();

        rgPeriodType.setOnCheckedChangeListener((group, checkedId) -> {
            chipGroupWeekdays.setVisibility(checkedId == R.id.rb_period_weekly ? View.VISIBLE : View.GONE);
        });
        chipGroupWeekdays.setVisibility(
                rgPeriodType.getCheckedRadioButtonId() == R.id.rb_period_weekly ? View.VISIBLE : View.GONE);

        switchReminder.setOnCheckedChangeListener((buttonView, isChecked) -> {
            btnPickReminderTime.setVisibility(isChecked ? View.VISIBLE : View.GONE);
        });
        btnPickReminderTime.setVisibility(switchReminder.isChecked() ? View.VISIBLE : View.GONE);

        btnPickSince.setOnClickListener(v -> showDatePicker());
        btnPickReminderTime.setOnClickListener(v -> showTimePicker());
        findViewById(R.id.btn_add_category).setOnClickListener(v -> showAddCategoryDialog());
        findViewById(R.id.btn_save_habit).setOnClickListener(v -> saveHabit());
    }

    private void loadExistingHabit() {
        Habit habit = repository.getHabitById(editingHabitId, DateUtils.today());
        if (habit == null) {
            finish();
            return;
        }
        etName.setText(habit.getName());
        etReason.setText(habit.getReason());
        selectedSinceDate = habit.getSinceDate();
        reminderHour = habit.getReminderHour();
        reminderMinute = habit.getReminderMinute();
        switchReminder.setChecked(habit.isReminderEnabled());
        switchPaused.setChecked(habit.isPaused());

        if (Habit.PERIOD_WEEKLY.equals(habit.getPeriodType())) {
            rgPeriodType.check(R.id.rb_period_weekly);
            selectedWeekdays.clear();
            if (habit.getPeriodDays() != null && !habit.getPeriodDays().isEmpty()) {
                for (String p : habit.getPeriodDays().split(",")) {
                    try {
                        selectedWeekdays.add(Integer.parseInt(p.trim()));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        } else {
            rgPeriodType.check(R.id.rb_period_daily);
        }

        selectedCategoryIds.clear();
        for (Category c : habit.getCategories()) {
            selectedCategoryIds.add(c.getId());
        }
    }

    private void setupWeekdayChips() {
        chipGroupWeekdays.removeAllViews();
        String[] labels = getResources().getStringArray(R.array.weekday_short_labels);
        for (int i = 0; i < labels.length; i++) {
            final int isoDay = i + 1; // 1=Mon .. 7=Sun
            Chip chip = new Chip(this);
            chip.setText("週" + labels[i]);
            chip.setCheckable(true);
            chip.setChecked(selectedWeekdays.contains(isoDay));
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) selectedWeekdays.add(isoDay);
                else selectedWeekdays.remove(isoDay);
            });
            chipGroupWeekdays.addView(chip);
        }
    }

    private void setupCategoryChips() {
        chipGroupCategories.removeAllViews();
        List<Category> allCats = repository.getAllCategories();
        for (Category cat : allCats) {
            Chip chip = new Chip(this);
            chip.setText(cat.getName());
            chip.setCheckable(true);
            chip.setChecked(selectedCategoryIds.contains(cat.getId()));
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) selectedCategoryIds.add(cat.getId());
                else selectedCategoryIds.remove(cat.getId());
            });
            chipGroupCategories.addView(chip);
        }
    }

    private void updateDateAndTimeButtons() {
        btnPickSince.setText(selectedSinceDate);
        btnPickReminderTime.setText(getString(R.string.edit_reminder_time, reminderHour, reminderMinute));
    }

    private void showDatePicker() {
        int[] ymd = DateUtils.parse(selectedSinceDate);
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            selectedSinceDate = DateUtils.format(year, month + 1, dayOfMonth);
            updateDateAndTimeButtons();
        }, ymd[0], ymd[1] - 1, ymd[2]).show();
    }

    private void showTimePicker() {
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            reminderHour = hourOfDay;
            reminderMinute = minute;
            updateDateAndTimeButtons();
        }, reminderHour, reminderMinute, true).show();
    }

    private void showAddCategoryDialog() {
        EditText input = new EditText(this);
        input.setHint(R.string.add_category_hint);
        input.setSingleLine(true);
        int pad = (int) (20 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad / 2, pad, pad / 2);

        new AlertDialog.Builder(this)
                .setTitle(R.string.add_category_title)
                .setView(input)
                .setPositiveButton(R.string.add, (dialog, which) -> {
                    String name = input.getText().toString().trim();
                    if (!name.isEmpty()) {
                        long newId = repository.addCategory(name);
                        if (newId > 0) {
                            selectedCategoryIds.add(newId);
                            setupCategoryChips();
                        }
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void saveHabit() {
        String name = etName.getText() == null ? "" : etName.getText().toString().trim();
        if (name.isEmpty()) {
            etName.setError(getString(R.string.edit_name_required));
            return;
        }

        boolean isWeekly = rgPeriodType.getCheckedRadioButtonId() == R.id.rb_period_weekly;
        if (isWeekly && selectedWeekdays.isEmpty()) {
            Toast.makeText(this, R.string.edit_weekly_required, Toast.LENGTH_SHORT).show();
            return;
        }

        Habit habit = new Habit();
        habit.setName(name);
        habit.setReason(etReason.getText() == null ? "" : etReason.getText().toString().trim());
        habit.setSinceDate(selectedSinceDate);
        habit.setPeriodType(isWeekly ? Habit.PERIOD_WEEKLY : Habit.PERIOD_DAILY);
        if (isWeekly) {
            StringBuilder sb = new StringBuilder();
            for (int d = 1; d <= 7; d++) {
                if (selectedWeekdays.contains(d)) {
                    if (sb.length() > 0) sb.append(",");
                    sb.append(d);
                }
            }
            habit.setPeriodDays(sb.toString());
        } else {
            habit.setPeriodDays("");
        }
        habit.setReminderEnabled(switchReminder.isChecked());
        habit.setReminderHour(reminderHour);
        habit.setReminderMinute(reminderMinute);
        habit.setPaused(switchPaused.isChecked());

        List<Long> catIdList = new ArrayList<>(selectedCategoryIds);
        if (editingHabitId > 0) {
            habit.setId(editingHabitId);
            repository.updateHabit(habit, catIdList);
        } else {
            long newId = repository.insertHabit(habit, catIdList);
            habit.setId(newId);
        }

        ReminderScheduler.scheduleHabitReminder(this, habit);
        Toast.makeText(this, R.string.toast_habit_saved, Toast.LENGTH_SHORT).show();
        setResult(RESULT_OK);
        finish();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SINCE, selectedSinceDate);
        outState.putInt(STATE_HOUR, reminderHour);
        outState.putInt(STATE_MINUTE, reminderMinute);

        int[] daysArr = new int[selectedWeekdays.size()];
        int idx = 0;
        for (Integer d : selectedWeekdays) daysArr[idx++] = d;
        outState.putIntArray(STATE_WEEKDAYS, daysArr);

        long[] catsArr = new long[selectedCategoryIds.size()];
        idx = 0;
        for (Long c : selectedCategoryIds) catsArr[idx++] = c;
        outState.putLongArray(STATE_CATEGORIES, catsArr);
    }
}
