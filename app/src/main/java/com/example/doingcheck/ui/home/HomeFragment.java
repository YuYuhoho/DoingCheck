package com.example.doingcheck.ui.home;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.doingcheck.R;
import com.example.doingcheck.data.HabitRepository;
import com.example.doingcheck.model.CheckinStatus;
import com.example.doingcheck.model.Habit;
import com.example.doingcheck.model.HabitReminder;
import com.example.doingcheck.reminder.ReminderScheduler;
import com.example.doingcheck.ui.MainActivity;
import com.example.doingcheck.util.DateUtils;
import com.example.doingcheck.util.PrefsManager;
import com.example.doingcheck.util.StreakCalculator;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * HomeFragment: Account avatar & shortcut icons, 7-day calendar strip,
 * daily check-in (with on-time / late evaluation) / leave / edit / delete habit list,
 * and empty state guide (C4-a).
 */
public class HomeFragment extends Fragment implements MainActivity.Refreshable {

    private static final String STATE_SELECTED_DATE = "state_selected_date";

    private HabitRepository repository;
    private PrefsManager prefs;
    private String selectedDate = DateUtils.today();

    private View rootView;
    private ImageView ivAvatar;
    private TextView tvNickname;
    private TextView tvSelectedDateTitle;
    private RecyclerView rvWeekCalendar;
    private RecyclerView rvTodayHabits;
    private LinearLayout layoutEmptyState;
    private TextView tvEmptyTitle;
    private TextView tvEmptyDesc;
    private MaterialButton btnEmptyAdd;

    private WeekCalendarAdapter weekAdapter;
    private TodayHabitAdapter habitAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        rootView = view;
        repository = new HabitRepository(requireContext());
        prefs = new PrefsManager(requireContext());

        if (savedInstanceState != null) {
            selectedDate = savedInstanceState.getString(STATE_SELECTED_DATE, DateUtils.today());
        }

        ivAvatar = view.findViewById(R.id.iv_avatar);
        tvNickname = view.findViewById(R.id.tv_nickname);
        tvSelectedDateTitle = view.findViewById(R.id.tv_selected_date_title);
        rvWeekCalendar = view.findViewById(R.id.rv_week_calendar);
        rvTodayHabits = view.findViewById(R.id.rv_today_habits);
        layoutEmptyState = view.findViewById(R.id.layout_empty_state);
        tvEmptyTitle = view.findViewById(R.id.tv_empty_title);
        tvEmptyDesc = view.findViewById(R.id.tv_empty_desc);
        btnEmptyAdd = view.findViewById(R.id.btn_empty_add);

        View profileText = view.findViewById(R.id.layout_profile_text);
        View.OnClickListener profileClick = v -> showProfileDialog();
        ivAvatar.setOnClickListener(profileClick);
        profileText.setOnClickListener(profileClick);

        view.findViewById(R.id.iv_prev_week).setOnClickListener(v -> {
            selectedDate = DateUtils.addDays(selectedDate, -7);
            refreshData();
        });
        view.findViewById(R.id.iv_next_week).setOnClickListener(v -> {
            selectedDate = DateUtils.addDays(selectedDate, 7);
            refreshData();
        });
        view.findViewById(R.id.tv_back_today).setOnClickListener(v -> {
            selectedDate = DateUtils.today();
            refreshData();
        });

        weekAdapter = new WeekCalendarAdapter(dateStr -> {
            selectedDate = dateStr;
            refreshData();
        });
        rvWeekCalendar.setLayoutManager(new GridLayoutManager(requireContext(), 7));
        rvWeekCalendar.setAdapter(weekAdapter);

        habitAdapter = new TodayHabitAdapter(new TodayHabitAdapter.OnHabitActionListener() {
            @Override
            public void onCheckinClick(Habit habit) {
                handleCheckinToggle(habit);
            }

            @Override
            public void onLeaveClick(Habit habit) {
                handleLeaveToggle(habit);
            }

            @Override
            public void onEditClick(Habit habit) {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).openEditHabit(habit.getId());
                }
            }

            @Override
            public void onDeleteClick(Habit habit) {
                confirmDeleteHabit(habit);
            }

            @Override
            public void onCardClick(Habit habit) {
                if (getActivity() instanceof MainActivity) {
                    ((MainActivity) getActivity()).openHabitDetail(habit.getId());
                }
            }
        });
        rvTodayHabits.setLayoutManager(new LinearLayoutManager(requireContext()));
        rvTodayHabits.setAdapter(habitAdapter);

        FloatingActionButton fab = view.findViewById(R.id.fab_add_habit);
        fab.setOnClickListener(v -> openAddHabit());
        btnEmptyAdd.setOnClickListener(v -> openAddHabit());

        refreshProfileHeader();
        refreshData();
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshProfileHeader();
        refreshData();
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_DATE, selectedDate);
    }

    private void openAddHabit() {
        if (getActivity() instanceof MainActivity) {
            ((MainActivity) getActivity()).openAddHabit();
        }
    }

    private void refreshProfileHeader() {
        if (prefs == null) return;
        tvNickname.setText(prefs.getNickname());
        ivAvatar.setImageResource(prefs.getAvatarDrawableRes());
    }

    @Override
    public void refreshData() {
        if (!isAdded() || repository == null) return;

        tvSelectedDateTitle.setText(selectedDate + "（週" + DateUtils.getWeekdayLabelZh(selectedDate) + "）");

        List<String> weekDates = DateUtils.getWeekDates(selectedDate);
        Map<String, Boolean> doneMap = new HashMap<>();
        for (String d : weekDates) {
            doneMap.put(d, repository.getDoneCountOnDate(d) > 0);
        }
        weekAdapter.submitData(weekDates, selectedDate, doneMap);

        int totalHabits = repository.getHabitCount();
        List<Habit> habitsForDate = repository.getHabitsForDate(selectedDate);
        habitAdapter.submitList(habitsForDate);

        if (totalHabits == 0) {
            layoutEmptyState.setVisibility(View.VISIBLE);
            rvTodayHabits.setVisibility(View.GONE);
            tvEmptyTitle.setText(R.string.home_empty_title);
            tvEmptyDesc.setText(R.string.home_empty_desc);
            btnEmptyAdd.setVisibility(View.VISIBLE);
        } else if (habitsForDate.isEmpty()) {
            layoutEmptyState.setVisibility(View.VISIBLE);
            rvTodayHabits.setVisibility(View.GONE);
            tvEmptyTitle.setText(R.string.no_habits_on_date);
            tvEmptyDesc.setText(R.string.home_subtitle);
            btnEmptyAdd.setVisibility(View.GONE);
        } else {
            layoutEmptyState.setVisibility(View.GONE);
            rvTodayHabits.setVisibility(View.VISIBLE);
        }
    }

    private void handleCheckinToggle(Habit habit) {
        String today = DateUtils.today();
        int cmp = DateUtils.compare(selectedDate, today);
        if (cmp > 0) {
            new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.future_checkin_blocked_title)
                    .setMessage(getString(R.string.future_checkin_blocked_msg, selectedDate))
                    .setPositiveButton(R.string.confirm, null)
                    .show();
            return;
        }
        if (cmp < 0) {
            new AlertDialog.Builder(requireContext())
                    .setTitle(R.string.past_checkin_blocked_title)
                    .setMessage(getString(R.string.past_checkin_blocked_msg, selectedDate))
                    .setPositiveButton(R.string.confirm, null)
                    .show();
            return;
        }
        CheckinStatus current = habit.getStatusOnDate();
        if (current.isCompleted()) {
            repository.setCheckinStatus(habit.getId(), selectedDate, CheckinStatus.UNCHECKED);
            Toast.makeText(requireContext(),
                    getString(R.string.toast_unchecked, habit.getName()), Toast.LENGTH_SHORT).show();
        } else {
            CheckinStatus resolved = StreakCalculator.resolveCompletionStatus(
                    habit, selectedDate, today, DateUtils.currentHour(), DateUtils.currentMinute());
            repository.setCheckinStatus(habit.getId(), selectedDate, resolved);
            Habit updated = repository.getHabitById(habit.getId(), selectedDate);
            int streak = updated != null ? updated.getCurrentStreak() : 1;
            int toastRes = resolved == CheckinStatus.DONE_LATE
                    ? R.string.toast_checked_in_late : R.string.toast_checked_in;
            Toast.makeText(requireContext(),
                    getString(toastRes, habit.getName(), streak), Toast.LENGTH_SHORT).show();
        }
        refreshData();
    }

    private void handleLeaveToggle(Habit habit) {
        CheckinStatus current = habit.getStatusOnDate();
        if (current == CheckinStatus.LEAVE) {
            repository.setCheckinStatus(habit.getId(), selectedDate, CheckinStatus.UNCHECKED);
            Toast.makeText(requireContext(),
                    getString(R.string.toast_unchecked, habit.getName()), Toast.LENGTH_SHORT).show();
        } else {
            repository.setCheckinStatus(habit.getId(), selectedDate, CheckinStatus.LEAVE);
            Toast.makeText(requireContext(),
                    getString(R.string.toast_leaved, habit.getName()), Toast.LENGTH_SHORT).show();
        }
        refreshData();
    }

    private void confirmDeleteHabit(Habit habit) {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.delete_habit_title)
                .setMessage(getString(R.string.delete_habit_message, habit.getName()))
                .setPositiveButton(R.string.delete, (dialog, which) -> {
                    List<HabitReminder> reminders = repository.getRemindersForHabit(habit.getId());
                    ReminderScheduler.cancelHabitReminders(requireContext(), habit.getId(), reminders);
                    repository.deleteHabit(habit.getId());
                    refreshData();
                    Snackbar.make(rootView,
                            getString(R.string.snackbar_deleted, habit.getName()),
                            Snackbar.LENGTH_SHORT).show();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void showProfileDialog() {
        View dialogView = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_profile, null);
        EditText etNickname = dialogView.findViewById(R.id.et_profile_nickname);
        TextView tvTotal = dialogView.findViewById(R.id.tv_profile_total);
        ImageView av1 = dialogView.findViewById(R.id.iv_pick_avatar_1);
        ImageView av2 = dialogView.findViewById(R.id.iv_pick_avatar_2);
        ImageView av3 = dialogView.findViewById(R.id.iv_pick_avatar_3);

        etNickname.setText(prefs.getNickname());
        tvTotal.setText(getString(R.string.profile_total_checkins, repository.getTotalDoneCount()));

        final int[] chosenAvatar = {prefs.getAvatarIndex()};
        Runnable updateSelection = () -> {
            av1.setAlpha(chosenAvatar[0] == 0 ? 1.0f : 0.4f);
            av2.setAlpha(chosenAvatar[0] == 1 ? 1.0f : 0.4f);
            av3.setAlpha(chosenAvatar[0] == 2 ? 1.0f : 0.4f);
        };
        updateSelection.run();

        av1.setOnClickListener(v -> { chosenAvatar[0] = 0; updateSelection.run(); });
        av2.setOnClickListener(v -> { chosenAvatar[0] = 1; updateSelection.run(); });
        av3.setOnClickListener(v -> { chosenAvatar[0] = 2; updateSelection.run(); });

        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.profile_dialog_title)
                .setView(dialogView)
                .setPositiveButton(R.string.save, (dialog, which) -> {
                    String newName = etNickname.getText().toString().trim();
                    if (!newName.isEmpty()) {
                        prefs.setNickname(newName);
                    }
                    prefs.setAvatarIndex(chosenAvatar[0]);
                    refreshProfileHeader();
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }
}
