package com.example.doingcheck.ui.edit;

import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.doingcheck.R;
import com.example.doingcheck.data.HabitRepository;
import com.example.doingcheck.model.Category;
import com.example.doingcheck.model.Habit;
import com.example.doingcheck.model.HabitReminder;
import com.example.doingcheck.model.HabitScheduleRule;
import com.example.doingcheck.reminder.ReminderScheduler;
import com.example.doingcheck.ui.BaseActivity;
import com.example.doingcheck.util.DateUtils;
import com.example.doingcheck.util.StreakCalculator;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipDrawable;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

/**
 * Add / Edit Habit Activity supporting:
 * - Period: DAILY (default), WEEKLY (weekdays), MONTHLY (day-of-month or nth-weekday)
 * - Target Time: 不定時 (default, NULL) vs 明確時間 (+30min grace)
 * - Multiple daily reminders (habit_reminders 1:N)
 * - Full rotation preservation via onSaveInstanceState (T08 C1 & C4-b)
 */
public class HabitEditActivity extends BaseActivity {

    public static final String EXTRA_HABIT_ID = "extra_habit_id";

    private static final String STATE_SINCE = "state_since";
    private static final String STATE_PERIOD_TYPE = "state_period_type";
    private static final String STATE_SCHEDULE_MODE = "state_schedule_mode";
    private static final String STATE_HAS_TARGET_TIME = "state_has_target_time";
    private static final String STATE_TARGET_HOUR = "state_target_hour";
    private static final String STATE_TARGET_MINUTE = "state_target_minute";
    private static final String STATE_WEEKDAYS = "state_weekdays";
    private static final String STATE_MONTH_DAYS = "state_month_days";
    private static final String STATE_NTH_INDEX = "state_nth_index";
    private static final String STATE_NTH_DOW_INDEX = "state_nth_dow_index";
    private static final String STATE_CATEGORIES = "state_categories";
    private static final String STATE_REMINDER_MINUTES = "state_reminder_minutes";

    private static final int[] NTH_VALUES = {1, 2, 3, 4, -1};

    private HabitRepository repository;
    private long editingHabitId = -1L;

    private TextView tvHeader;
    private TextInputEditText etName;
    private TextInputEditText etReason;
    private MaterialButton btnPickSince;

    private ChipGroup chipGroupPeriodType;
    private View cardWeekdaysContainer;
    private ChipGroup chipGroupWeekdays;
    private View cardMonthlyContainer;
    private RadioGroup rgMonthlyMode;
    private MaterialButton btnPickMonthDays;
    private LinearLayout layoutNthWeekday;
    private Spinner spinnerNthWeek;
    private Spinner spinnerNthDow;

    private RadioGroup rgTargetTimeMode;
    private MaterialButton btnPickTargetTime;

    private ChipGroup chipGroupCategories;
    private MaterialSwitch switchReminder;
    private LinearLayout layoutRemindersContainer;
    private ChipGroup chipGroupReminders;
    private MaterialSwitch switchPaused;

    private String selectedSinceDate = DateUtils.today();
    private String selectedPeriodType = Habit.PERIOD_DAILY;
    private String selectedScheduleMode = Habit.MODE_FIXED;
    private boolean hasTargetTime = false; // Default: 不定時
    private int targetHour = 8;
    private int targetMinute = 0;

    private final Set<Integer> selectedWeekdays = new HashSet<>();
    private final TreeSet<Integer> selectedMonthDays = new TreeSet<>();
    private int selectedNthIndex = 0;     // 1st
    private int selectedNthDowIndex = 5;  // Saturday
    private final Set<Long> selectedCategoryIds = new HashSet<>();
    private final List<HabitReminder> reminderSlots = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_habit_edit);

        repository = new HabitRepository(this);
        editingHabitId = getIntent().getLongExtra(EXTRA_HABIT_ID, -1L);

        bindViews();
        setupSpinners();

        findViewById(R.id.iv_edit_back).setOnClickListener(v -> finish());
        tvHeader.setText(editingHabitId > 0 ? R.string.edit_title_update : R.string.edit_title_add);

        if (savedInstanceState != null) {
            restoreState(savedInstanceState);
        } else if (editingHabitId > 0) {
            loadExistingHabit();
        } else {
            // Defaults: DAILY + 不定時, Mon-Fri pre-checked if switching to weekly, 1st for monthly, 09:00 reminder slot
            for (int d = 1; d <= 5; d++) selectedWeekdays.add(d);
            selectedMonthDays.add(1);
            reminderSlots.add(new HabitReminder(9, 0));
        }

        applySelectionToWidgets();
        setupWeekdayChips();
        setupCategoryChips();
        refreshReminderChips();
        updateDynamicVisibility();
        setupListeners();
    }

    private void bindViews() {
        tvHeader = findViewById(R.id.tv_edit_header);
        etName = findViewById(R.id.et_habit_name);
        etReason = findViewById(R.id.et_habit_reason);
        btnPickSince = findViewById(R.id.btn_pick_since_date);

        chipGroupPeriodType = findViewById(R.id.chip_group_period_type);
        cardWeekdaysContainer = findViewById(R.id.card_weekdays_container);
        chipGroupWeekdays = findViewById(R.id.chip_group_weekdays);
        cardMonthlyContainer = findViewById(R.id.card_monthly_container);
        rgMonthlyMode = findViewById(R.id.rg_monthly_mode);
        btnPickMonthDays = findViewById(R.id.btn_pick_month_days);
        layoutNthWeekday = findViewById(R.id.layout_nth_weekday);
        spinnerNthWeek = findViewById(R.id.spinner_nth_week);
        spinnerNthDow = findViewById(R.id.spinner_nth_dow);

        rgTargetTimeMode = findViewById(R.id.rg_target_time_mode);
        btnPickTargetTime = findViewById(R.id.btn_pick_target_time);

        chipGroupCategories = findViewById(R.id.chip_group_edit_categories);
        switchReminder = findViewById(R.id.switch_reminder);
        layoutRemindersContainer = findViewById(R.id.layout_reminders_container);
        chipGroupReminders = findViewById(R.id.chip_group_reminders);
        switchPaused = findViewById(R.id.switch_paused);
    }

    private void setupSpinners() {
        ArrayAdapter<String> nthAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item,
                getResources().getStringArray(R.array.nth_week_labels));
        nthAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerNthWeek.setAdapter(nthAdapter);

        ArrayAdapter<String> dowAdapter = new ArrayAdapter<>(
                this, android.R.layout.simple_spinner_item,
                getResources().getStringArray(R.array.weekday_full_labels));
        dowAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerNthDow.setAdapter(dowAdapter);
    }

    private void restoreState(Bundle state) {
        selectedSinceDate = state.getString(STATE_SINCE, DateUtils.today());
        selectedPeriodType = state.getString(STATE_PERIOD_TYPE, Habit.PERIOD_DAILY);
        selectedScheduleMode = state.getString(STATE_SCHEDULE_MODE, Habit.MODE_FIXED);
        hasTargetTime = state.getBoolean(STATE_HAS_TARGET_TIME, false);
        targetHour = state.getInt(STATE_TARGET_HOUR, 8);
        targetMinute = state.getInt(STATE_TARGET_MINUTE, 0);
        selectedNthIndex = state.getInt(STATE_NTH_INDEX, 0);
        selectedNthDowIndex = state.getInt(STATE_NTH_DOW_INDEX, 5);

        int[] wDays = state.getIntArray(STATE_WEEKDAYS);
        if (wDays != null) {
            for (int d : wDays) selectedWeekdays.add(d);
        }
        int[] mDays = state.getIntArray(STATE_MONTH_DAYS);
        if (mDays != null) {
            for (int d : mDays) selectedMonthDays.add(d);
        }
        long[] cats = state.getLongArray(STATE_CATEGORIES);
        if (cats != null) {
            for (long c : cats) selectedCategoryIds.add(c);
        }
        int[] remMins = state.getIntArray(STATE_REMINDER_MINUTES);
        reminderSlots.clear();
        if (remMins != null) {
            for (int m : remMins) {
                reminderSlots.add(new HabitReminder(m / 60, m % 60));
            }
        }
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
        selectedPeriodType = habit.getPeriodType();
        selectedScheduleMode = habit.getScheduleMode();
        hasTargetTime = habit.hasTargetTime();
        if (hasTargetTime) {
            targetHour = habit.getTargetHour();
            targetMinute = habit.getTargetMinute();
        }
        switchReminder.setChecked(habit.isReminderEnabled());
        switchPaused.setChecked(habit.isPaused());

        // Pre-seed sensible defaults for alternate modes
        for (int d = 1; d <= 5; d++) selectedWeekdays.add(d);
        selectedMonthDays.add(1);

        List<HabitScheduleRule> rules = habit.getScheduleRules();
        if (Habit.PERIOD_WEEKLY.equals(selectedPeriodType)) {
            selectedWeekdays.clear();
            for (HabitScheduleRule r : rules) {
                if (r.getDayValue() >= 1 && r.getDayValue() <= 7) {
                    selectedWeekdays.add(r.getDayValue());
                }
            }
        } else if (Habit.PERIOD_MONTHLY.equals(selectedPeriodType)) {
            if (Habit.MODE_NTH_WEEKDAY.equals(selectedScheduleMode)) {
                if (!rules.isEmpty()) {
                    HabitScheduleRule first = rules.get(0);
                    for (int i = 0; i < NTH_VALUES.length; i++) {
                        if (NTH_VALUES[i] == first.getWeekOrdinal()) selectedNthIndex = i;
                    }
                    if (first.getDayValue() >= 1 && first.getDayValue() <= 7) {
                        selectedNthDowIndex = first.getDayValue() - 1;
                    }
                }
            } else {
                selectedMonthDays.clear();
                for (HabitScheduleRule r : rules) {
                    if (r.getDayValue() >= 1 && r.getDayValue() <= 31) {
                        selectedMonthDays.add(r.getDayValue());
                    }
                }
            }
        }

        selectedCategoryIds.clear();
        for (Category c : habit.getCategories()) {
            selectedCategoryIds.add(c.getId());
        }

        reminderSlots.clear();
        if (habit.getReminders() != null && !habit.getReminders().isEmpty()) {
            reminderSlots.addAll(habit.getReminders());
        } else {
            reminderSlots.add(new HabitReminder(hasTargetTime ? targetHour : 9, hasTargetTime ? targetMinute : 0));
        }
    }

    private void applySelectionToWidgets() {
        btnPickSince.setText(selectedSinceDate);
        spinnerNthWeek.setSelection(selectedNthIndex);
        spinnerNthDow.setSelection(selectedNthDowIndex);
        updateMonthDaysButtonText();
        updateTargetTimeButtonText();

        if (Habit.PERIOD_WEEKLY.equals(selectedPeriodType)) {
            chipGroupPeriodType.check(R.id.chip_period_weekly);
        } else if (Habit.PERIOD_MONTHLY.equals(selectedPeriodType)) {
            chipGroupPeriodType.check(R.id.chip_period_monthly);
            rgMonthlyMode.check(Habit.MODE_NTH_WEEKDAY.equals(selectedScheduleMode)
                    ? R.id.rb_monthly_nth_weekday : R.id.rb_monthly_fixed);
        } else {
            chipGroupPeriodType.check(R.id.chip_period_daily);
        }

        rgTargetTimeMode.check(hasTargetTime ? R.id.rb_time_fixed : R.id.rb_time_anytime);
    }

    private void setupListeners() {
        chipGroupPeriodType.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) return;
            int id = checkedIds.get(0);
            if (id == R.id.chip_period_weekly) {
                selectedPeriodType = Habit.PERIOD_WEEKLY;
                selectedScheduleMode = Habit.MODE_FIXED;
            } else if (id == R.id.chip_period_monthly) {
                selectedPeriodType = Habit.PERIOD_MONTHLY;
                selectedScheduleMode = rgMonthlyMode.getCheckedRadioButtonId() == R.id.rb_monthly_nth_weekday
                        ? Habit.MODE_NTH_WEEKDAY : Habit.MODE_FIXED;
            } else {
                selectedPeriodType = Habit.PERIOD_DAILY;
                selectedScheduleMode = Habit.MODE_FIXED;
            }
            updateDynamicVisibility();
        });

        rgMonthlyMode.setOnCheckedChangeListener((group, checkedId) -> {
            if (Habit.PERIOD_MONTHLY.equals(selectedPeriodType)) {
                selectedScheduleMode = checkedId == R.id.rb_monthly_nth_weekday
                        ? Habit.MODE_NTH_WEEKDAY : Habit.MODE_FIXED;
                updateDynamicVisibility();
            }
        });

        rgTargetTimeMode.setOnCheckedChangeListener((group, checkedId) -> {
            hasTargetTime = checkedId == R.id.rb_time_fixed;
            if (hasTargetTime) {
                ensureTargetTimeInRemindersIfDefault();
            }
            updateDynamicVisibility();
        });

        switchReminder.setOnCheckedChangeListener((buttonView, isChecked) -> updateDynamicVisibility());

        btnPickSince.setOnClickListener(v -> showDatePicker());
        btnPickMonthDays.setOnClickListener(v -> showMonthDaysDialog());
        btnPickTargetTime.setOnClickListener(v -> showTargetTimePicker());
        findViewById(R.id.btn_add_reminder_time).setOnClickListener(v -> showAddReminderTimePicker());
        findViewById(R.id.btn_add_category).setOnClickListener(v -> showAddCategoryDialog());
        findViewById(R.id.btn_save_habit).setOnClickListener(v -> saveHabit());
        View saveBar = findViewById(R.id.layout_save_bar);
        final int basePad = (int) (12 * getResources().getDisplayMetrics().density);
        ViewCompat.setOnApplyWindowInsetsListener(saveBar, (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(basePad, basePad, basePad, basePad + bars.bottom);
            return insets;
        });
        ViewCompat.requestApplyInsets(saveBar);
    }

    private void ensureTargetTimeInRemindersIfDefault() {
        if (reminderSlots.isEmpty()) {
            reminderSlots.add(new HabitReminder(targetHour, targetMinute));
            refreshReminderChips();
        }
    }

    private void updateDynamicVisibility() {
        boolean isWeekly = Habit.PERIOD_WEEKLY.equals(selectedPeriodType);
        boolean isMonthly = Habit.PERIOD_MONTHLY.equals(selectedPeriodType);

        cardWeekdaysContainer.setVisibility(isWeekly ? View.VISIBLE : View.GONE);
        cardMonthlyContainer.setVisibility(isMonthly ? View.VISIBLE : View.GONE);
        btnPickMonthDays.setVisibility(isMonthly && Habit.MODE_FIXED.equals(selectedScheduleMode)
                ? View.VISIBLE : View.GONE);
        layoutNthWeekday.setVisibility(isMonthly && Habit.MODE_NTH_WEEKDAY.equals(selectedScheduleMode)
                ? View.VISIBLE : View.GONE);

        btnPickTargetTime.setVisibility(hasTargetTime ? View.VISIBLE : View.GONE);
        layoutRemindersContainer.setVisibility(switchReminder.isChecked() ? View.VISIBLE : View.GONE);
    }

    private Chip createFilterChip(String label, boolean checked) {
        Chip chip = new Chip(this);
        ChipDrawable drawable = ChipDrawable.createFromAttributes(
                this, null, 0, com.google.android.material.R.style.Widget_Material3_Chip_Filter);
        chip.setChipDrawable(drawable);
        chip.setText(label);
        chip.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
        chip.setCheckable(true);
        chip.setCheckedIconVisible(true);
        chip.setChecked(checked);
        return chip;
    }

    private void setupWeekdayChips() {
        chipGroupWeekdays.removeAllViews();
        String[] labels = getResources().getStringArray(R.array.weekday_short_labels);
        for (int i = 0; i < labels.length; i++) {
            final int isoDay = i + 1;
            Chip chip = createFilterChip("週" + labels[i], selectedWeekdays.contains(isoDay));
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
            Chip chip = createFilterChip(cat.getName(), selectedCategoryIds.contains(cat.getId()));
            chip.setOnCheckedChangeListener((buttonView, isChecked) -> {
                if (isChecked) selectedCategoryIds.add(cat.getId());
                else selectedCategoryIds.remove(cat.getId());
            });
            chipGroupCategories.addView(chip);
        }
    }

    private void refreshReminderChips() {
        Collections.sort(reminderSlots, Comparator
                .comparingInt(HabitReminder::getHour)
                .thenComparingInt(HabitReminder::getMinute));
        chipGroupReminders.removeAllViews();
        for (HabitReminder slot : reminderSlots) {
            Chip chip = new Chip(this);
            chip.setText(slot.getFormattedTime());
            chip.setTextColor(ContextCompat.getColor(this, R.color.text_primary));
            chip.setCloseIconVisible(true);
            chip.setOnCloseIconClickListener(v -> {
                reminderSlots.remove(slot);
                refreshReminderChips();
            });
            chipGroupReminders.addView(chip);
        }
    }

    private void updateMonthDaysButtonText() {
        if (selectedMonthDays.isEmpty()) {
            btnPickMonthDays.setText(R.string.edit_pick_month_days);
            return;
        }
        StringBuilder sb = new StringBuilder();
        for (Integer d : selectedMonthDays) {
            if (sb.length() > 0) sb.append("、");
            sb.append(d);
        }
        btnPickMonthDays.setText(getString(R.string.edit_month_days_selected, sb.toString()));
    }

    private void updateTargetTimeButtonText() {
        int deadlineTotal = Math.min(23 * 60 + 59, targetHour * 60 + targetMinute + StreakCalculator.GRACE_MINUTES);
        int dlHour = deadlineTotal / 60;
        int dlMin = deadlineTotal % 60;
        btnPickTargetTime.setText(getString(R.string.edit_target_time_value, targetHour, targetMinute, dlHour, dlMin));
    }

    private void showDatePicker() {
        int[] ymd = DateUtils.parse(selectedSinceDate);
        new DatePickerDialog(this, (view, year, month, dayOfMonth) -> {
            selectedSinceDate = DateUtils.format(year, month + 1, dayOfMonth);
            btnPickSince.setText(selectedSinceDate);
        }, ymd[0], ymd[1] - 1, ymd[2]).show();
    }

    private void showMonthDaysDialog() {
        String[] labels = new String[31];
        boolean[] checked = new boolean[31];
        for (int i = 0; i < 31; i++) {
            int day = i + 1;
            labels[i] = String.format(Locale.TRADITIONAL_CHINESE, "%d 號", day);
            checked[i] = selectedMonthDays.contains(day);
        }
        new AlertDialog.Builder(this)
                .setTitle(R.string.edit_pick_month_days)
                .setMultiChoiceItems(labels, checked, (dialog, which, isChecked) -> {
                    int day = which + 1;
                    if (isChecked) selectedMonthDays.add(day);
                    else selectedMonthDays.remove(day);
                })
                .setPositiveButton(R.string.confirm, (dialog, which) -> updateMonthDaysButtonText())
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showTargetTimePicker() {
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            targetHour = hourOfDay;
            targetMinute = minute;
            updateTargetTimeButtonText();
            // Auto-add target time to reminders if not already present and user only has default
            boolean exists = false;
            for (HabitReminder r : reminderSlots) {
                if (r.getHour() == hourOfDay && r.getMinute() == minute) {
                    exists = true;
                    break;
                }
            }
            if (!exists && editingHabitId <= 0 && reminderSlots.size() <= 1) {
                reminderSlots.clear();
                reminderSlots.add(new HabitReminder(hourOfDay, minute));
                refreshReminderChips();
            }
        }, targetHour, targetMinute, true).show();
    }

    private void showAddReminderTimePicker() {
        int initHour = hasTargetTime ? targetHour : 9;
        int initMin = hasTargetTime ? targetMinute : 0;
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            for (HabitReminder existing : reminderSlots) {
                if (existing.getHour() == hourOfDay && existing.getMinute() == minute) {
                    return;
                }
            }
            reminderSlots.add(new HabitReminder(hourOfDay, minute));
            refreshReminderChips();
        }, initHour, initMin, true).show();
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

        if (Habit.PERIOD_WEEKLY.equals(selectedPeriodType) && selectedWeekdays.isEmpty()) {
            Toast.makeText(this, R.string.edit_weekly_required, Toast.LENGTH_SHORT).show();
            return;
        }

        if (Habit.PERIOD_MONTHLY.equals(selectedPeriodType)
                && Habit.MODE_FIXED.equals(selectedScheduleMode)
                && selectedMonthDays.isEmpty()) {
            Toast.makeText(this, R.string.edit_monthly_days_required, Toast.LENGTH_SHORT).show();
            return;
        }

        boolean remEnabled = switchReminder.isChecked();
        if (remEnabled && reminderSlots.isEmpty()) {
            Toast.makeText(this, R.string.edit_reminder_required, Toast.LENGTH_SHORT).show();
            return;
        }

        Habit habit = new Habit();
        habit.setName(name);
        habit.setReason(etReason.getText() == null ? "" : etReason.getText().toString().trim());
        habit.setSinceDate(selectedSinceDate);
        habit.setPeriodType(selectedPeriodType);
        habit.setScheduleMode(Habit.PERIOD_MONTHLY.equals(selectedPeriodType) ? selectedScheduleMode : Habit.MODE_FIXED);
        if (hasTargetTime) {
            habit.setTargetTime(targetHour, targetMinute);
        } else {
            habit.clearTargetTime();
        }
        habit.setReminderEnabled(remEnabled);
        habit.setPaused(switchPaused.isChecked());

        List<HabitScheduleRule> rules = buildScheduleRules();
        List<Long> catIdList = new ArrayList<>(selectedCategoryIds);

        if (editingHabitId > 0) {
            List<HabitReminder> oldReminders = repository.getRemindersForHabit(editingHabitId);
            ReminderScheduler.cancelHabitReminders(this, editingHabitId, oldReminders);
            habit.setId(editingHabitId);
            repository.updateHabit(habit, catIdList, rules, reminderSlots);
        } else {
            long newId = repository.insertHabit(habit, catIdList, rules, reminderSlots);
            habit.setId(newId);
        }

        ReminderScheduler.scheduleHabitReminders(this, habit);
        Toast.makeText(this, R.string.toast_habit_saved, Toast.LENGTH_SHORT).show();
        setResult(RESULT_OK);
        finish();
    }

    private List<HabitScheduleRule> buildScheduleRules() {
        List<HabitScheduleRule> rules = new ArrayList<>();
        if (Habit.PERIOD_WEEKLY.equals(selectedPeriodType)) {
            for (int d = 1; d <= 7; d++) {
                if (selectedWeekdays.contains(d)) {
                    rules.add(new HabitScheduleRule(d, 0));
                }
            }
        } else if (Habit.PERIOD_MONTHLY.equals(selectedPeriodType)) {
            if (Habit.MODE_NTH_WEEKDAY.equals(selectedScheduleMode)) {
                int nthVal = NTH_VALUES[spinnerNthWeek.getSelectedItemPosition()];
                int dow = spinnerNthDow.getSelectedItemPosition() + 1;
                rules.add(new HabitScheduleRule(dow, nthVal));
            } else {
                for (Integer d : selectedMonthDays) {
                    rules.add(new HabitScheduleRule(d, 0));
                }
            }
        }
        return rules;
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SINCE, selectedSinceDate);
        outState.putString(STATE_PERIOD_TYPE, selectedPeriodType);
        outState.putString(STATE_SCHEDULE_MODE, selectedScheduleMode);
        outState.putBoolean(STATE_HAS_TARGET_TIME, hasTargetTime);
        outState.putInt(STATE_TARGET_HOUR, targetHour);
        outState.putInt(STATE_TARGET_MINUTE, targetMinute);
        outState.putInt(STATE_NTH_INDEX, spinnerNthWeek.getSelectedItemPosition());
        outState.putInt(STATE_NTH_DOW_INDEX, spinnerNthDow.getSelectedItemPosition());

        int[] wArr = new int[selectedWeekdays.size()];
        int idx = 0;
        for (Integer d : selectedWeekdays) wArr[idx++] = d;
        outState.putIntArray(STATE_WEEKDAYS, wArr);

        int[] mArr = new int[selectedMonthDays.size()];
        idx = 0;
        for (Integer d : selectedMonthDays) mArr[idx++] = d;
        outState.putIntArray(STATE_MONTH_DAYS, mArr);

        long[] cArr = new long[selectedCategoryIds.size()];
        idx = 0;
        for (Long c : selectedCategoryIds) cArr[idx++] = c;
        outState.putLongArray(STATE_CATEGORIES, cArr);

        int[] remArr = new int[reminderSlots.size()];
        for (int i = 0; i < reminderSlots.size(); i++) {
            HabitReminder r = reminderSlots.get(i);
            remArr[i] = r.getHour() * 60 + r.getMinute();
        }
        outState.putIntArray(STATE_REMINDER_MINUTES, remArr);
    }
}
