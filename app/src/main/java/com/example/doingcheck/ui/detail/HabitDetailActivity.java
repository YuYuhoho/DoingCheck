package com.example.doingcheck.ui.detail;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.doingcheck.R;
import com.example.doingcheck.data.HabitRepository;
import com.example.doingcheck.model.Category;
import com.example.doingcheck.model.CheckinStatus;
import com.example.doingcheck.model.Habit;
import com.example.doingcheck.model.HabitReminder;
import com.example.doingcheck.reminder.ReminderScheduler;
import com.example.doingcheck.ui.BaseActivity;
import com.example.doingcheck.ui.edit.HabitEditActivity;
import com.example.doingcheck.util.DateUtils;
import com.example.doingcheck.util.StreakCalculator;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Single Habit Detail Activity with Monthly Heatmap Calendar & Completion Rate (T08 C1 & B2).
 */
public class HabitDetailActivity extends BaseActivity {

    public static final String EXTRA_HABIT_ID = "extra_habit_id";
    private static final String STATE_YEAR = "state_year";
    private static final String STATE_MONTH = "state_month";

    private HabitRepository repository;
    private long habitId = -1L;
    private Habit currentHabit;
    private int displayYear;
    private int displayMonth; // 1..12

    private TextView tvName;
    private TextView tvReason;
    private ChipGroup chipGroupCategories;
    private TextView tvSince;
    private TextView tvPeriod;
    private TextView tvStreak;
    private TextView tvRate;
    private TextView tvMonthTitle;
    private CalendarGridAdapter calendarAdapter;

    private final ActivityResultLauncher<Intent> editLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    setResult(RESULT_OK);
                    loadHabitAndCalendar();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_habit_detail);

        repository = new HabitRepository(this);
        habitId = getIntent().getLongExtra(EXTRA_HABIT_ID, -1L);
        if (habitId <= 0) {
            finish();
            return;
        }

        int[] todayYmd = DateUtils.parse(DateUtils.today());
        if (savedInstanceState != null) {
            displayYear = savedInstanceState.getInt(STATE_YEAR, todayYmd[0]);
            displayMonth = savedInstanceState.getInt(STATE_MONTH, todayYmd[1]);
        } else {
            displayYear = todayYmd[0];
            displayMonth = todayYmd[1];
        }

        tvName = findViewById(R.id.tv_detail_name);
        tvReason = findViewById(R.id.tv_detail_reason);
        chipGroupCategories = findViewById(R.id.chip_group_detail_categories);
        tvSince = findViewById(R.id.tv_detail_since);
        tvPeriod = findViewById(R.id.tv_detail_period);
        tvStreak = findViewById(R.id.tv_detail_streak);
        tvRate = findViewById(R.id.tv_detail_rate);
        tvMonthTitle = findViewById(R.id.tv_month_title);

        findViewById(R.id.iv_detail_back).setOnClickListener(v -> finish());
        findViewById(R.id.iv_detail_edit).setOnClickListener(v -> {
            Intent intent = new Intent(this, HabitEditActivity.class);
            intent.putExtra(HabitEditActivity.EXTRA_HABIT_ID, habitId);
            editLauncher.launch(intent);
        });
        findViewById(R.id.iv_detail_delete).setOnClickListener(v -> confirmDelete());

        findViewById(R.id.iv_prev_month).setOnClickListener(v -> {
            displayMonth--;
            if (displayMonth < 1) {
                displayMonth = 12;
                displayYear--;
            }
            loadHabitAndCalendar();
        });
        findViewById(R.id.iv_next_month).setOnClickListener(v -> {
            displayMonth++;
            if (displayMonth > 12) {
                displayMonth = 1;
                displayYear++;
            }
            loadHabitAndCalendar();
        });

        RecyclerView rvCalendar = findViewById(R.id.rv_month_calendar);
        calendarAdapter = new CalendarGridAdapter(this::showDateActionDialog);
        rvCalendar.setLayoutManager(new GridLayoutManager(this, 7));
        rvCalendar.setAdapter(calendarAdapter);

        loadHabitAndCalendar();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_YEAR, displayYear);
        outState.putInt(STATE_MONTH, displayMonth);
    }

    private void loadHabitAndCalendar() {
        String today = DateUtils.today();
        currentHabit = repository.getHabitById(habitId, today);
        if (currentHabit == null) {
            finish();
            return;
        }

        tvName.setText(currentHabit.getName());
        tvReason.setText(currentHabit.getReason().isEmpty()
                ? getString(R.string.detail_reason_empty)
                : currentHabit.getReason());
        tvSince.setText(getString(R.string.detail_since, currentHabit.getSinceDate()));
        tvPeriod.setText(getString(R.string.detail_period, currentHabit.getPeriodSummary()));
        tvStreak.setText(getString(R.string.streak_format, currentHabit.getCurrentStreak()));

        chipGroupCategories.removeAllViews();
        for (Category cat : currentHabit.getCategories()) {
            Chip chip = new Chip(this);
            chip.setText(cat.getName());
            chip.setClickable(false);
            chipGroupCategories.addView(chip);
        }

        Map<String, CheckinStatus> records = repository.getRecordsMapForHabit(habitId);
        int rate = StreakCalculator.calculateMonthlyCompletionRate(
                currentHabit, records, displayYear, displayMonth, today);
        tvRate.setText(getString(R.string.detail_completion_rate, rate));
        tvMonthTitle.setText(DateUtils.formatMonthTitle(displayYear, displayMonth));

        List<CalendarGridAdapter.DayCell> cells = new ArrayList<>();
        int offset = DateUtils.getFirstDayOffsetMonBased(displayYear, displayMonth);
        for (int i = 0; i < offset; i++) {
            cells.add(new CalendarGridAdapter.DayCell(null, 0, false, false, CheckinStatus.UNCHECKED));
        }
        int daysInMonth = DateUtils.getDaysInMonth(displayYear, displayMonth);
        for (int day = 1; day <= daysInMonth; day++) {
            String dateStr = DateUtils.format(displayYear, displayMonth, day);
            boolean scheduled = StreakCalculator.isScheduledOn(currentHabit, dateStr);
            boolean isPast = DateUtils.compare(dateStr, today) < 0;
            CheckinStatus status = records.getOrDefault(dateStr, CheckinStatus.UNCHECKED);
            cells.add(new CalendarGridAdapter.DayCell(dateStr, day, scheduled, isPast, status));
        }
        calendarAdapter.submitCells(cells);
    }

    private void showDateActionDialog(CalendarGridAdapter.DayCell cell) {
        if (cell.dateStr == null || currentHabit == null) return;
        String[] options = {"標記已完成打卡", "標記請假（不中斷連續天數）", "清除紀錄（未完成）"};
        new AlertDialog.Builder(this)
                .setTitle(getString(R.string.detail_date_action_title, cell.dateStr))
                .setItems(options, (dialog, which) -> {
                    CheckinStatus newStatus = CheckinStatus.UNCHECKED;
                    if (which == 0) {
                        String today = DateUtils.today();
                        int cmp = DateUtils.compare(cell.dateStr, today);
                        if (cmp > 0) {
                            new AlertDialog.Builder(this)
                                    .setTitle(R.string.future_checkin_blocked_title)
                                    .setMessage(getString(R.string.future_checkin_blocked_msg, cell.dateStr))
                                    .setPositiveButton(R.string.confirm, null)
                                    .show();
                            return;
                        }
                        if (cmp < 0) {
                            new AlertDialog.Builder(this)
                                    .setTitle(R.string.past_checkin_blocked_title)
                                    .setMessage(getString(R.string.past_checkin_blocked_msg, cell.dateStr))
                                    .setPositiveButton(R.string.confirm, null)
                                    .show();
                            return;
                        }
                        newStatus = StreakCalculator.resolveCompletionStatus(
                                currentHabit, cell.dateStr, today,
                                DateUtils.currentHour(), DateUtils.currentMinute());
                    } else if (which == 1) {
                        newStatus = CheckinStatus.LEAVE;
                    }

                    repository.setCheckinStatus(habitId, cell.dateStr, newStatus);
                    setResult(RESULT_OK);
                    loadHabitAndCalendar();
                    Toast.makeText(this, "已更新 " + cell.dateStr + " 紀錄", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void confirmDelete() {
        if (currentHabit == null) return;
        new AlertDialog.Builder(this)
                .setTitle(R.string.delete_habit_title)
                .setMessage(getString(R.string.delete_habit_message, currentHabit.getName()))
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    List<HabitReminder> reminders = repository.getRemindersForHabit(habitId);
                    ReminderScheduler.cancelHabitReminders(this, habitId, reminders);
                    repository.deleteHabit(habitId);
                    setResult(RESULT_OK);
                    finish();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
