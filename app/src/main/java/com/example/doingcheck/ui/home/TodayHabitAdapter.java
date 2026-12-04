package com.example.doingcheck.ui.home;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.doingcheck.R;
import com.example.doingcheck.model.Category;
import com.example.doingcheck.model.CheckinStatus;
import com.example.doingcheck.model.Habit;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for daily check-in habit cards on HomeFragment (Chapter 108).
 * Distinguishes DONE (on-time green), DONE_LATE (amber), and LEAVE (blue).
 */
public class TodayHabitAdapter extends RecyclerView.Adapter<TodayHabitAdapter.HabitViewHolder> {

    public interface OnHabitActionListener {
        void onCheckinClick(Habit habit);
        void onLeaveClick(Habit habit);
        void onEditClick(Habit habit);
        void onDeleteClick(Habit habit);
        void onCardClick(Habit habit);
    }

    private List<Habit> habits = new ArrayList<>();
    private final OnHabitActionListener listener;

    public TodayHabitAdapter(OnHabitActionListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Habit> list) {
        this.habits = list == null ? new ArrayList<>() : list;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public HabitViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_today_habit, parent, false);
        return new HabitViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull HabitViewHolder holder, int position) {
        Context ctx = holder.itemView.getContext();
        Habit habit = habits.get(position);

        holder.tvName.setText(habit.getName());
        holder.tvStreak.setText(ctx.getString(R.string.streak_format, habit.getCurrentStreak()));

        StringBuilder meta = new StringBuilder(habit.getPeriodSummary());
        if (!habit.getCategories().isEmpty()) {
            meta.append(" · ");
            for (int i = 0; i < habit.getCategories().size(); i++) {
                Category c = habit.getCategories().get(i);
                if (i > 0) meta.append(", ");
                meta.append(c.getName());
            }
        }
        holder.tvMeta.setText(meta.toString());

        CheckinStatus status = habit.getStatusOnDate();
        if (status == CheckinStatus.DONE) {
            holder.btnCheckin.setText(R.string.btn_checked);
            holder.btnCheckin.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.status_done)));
            holder.btnCheckin.setTextColor(ContextCompat.getColor(ctx, R.color.white));
        } else if (status == CheckinStatus.DONE_LATE) {
            holder.btnCheckin.setText(R.string.btn_checked_late);
            holder.btnCheckin.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.status_done_late)));
            holder.btnCheckin.setTextColor(ContextCompat.getColor(ctx, R.color.white));
        } else {
            holder.btnCheckin.setText(R.string.btn_checkin);
            holder.btnCheckin.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.brand_primary)));
            holder.btnCheckin.setTextColor(ContextCompat.getColor(ctx, R.color.white));
        }

        if (status == CheckinStatus.LEAVE) {
            holder.btnLeave.setText(R.string.btn_leaved);
            holder.btnLeave.setTextColor(ContextCompat.getColor(ctx, R.color.status_leave));
            holder.btnLeave.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.status_leave)));
        } else {
            holder.btnLeave.setText(R.string.btn_leave);
            holder.btnLeave.setTextColor(ContextCompat.getColor(ctx, R.color.text_secondary));
            holder.btnLeave.setStrokeColor(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.divider_color)));
        }

        holder.btnCheckin.setOnClickListener(v -> listener.onCheckinClick(habit));
        holder.btnLeave.setOnClickListener(v -> listener.onLeaveClick(habit));
        holder.ivEdit.setOnClickListener(v -> listener.onEditClick(habit));
        holder.ivDelete.setOnClickListener(v -> listener.onDeleteClick(habit));
        holder.itemView.setOnClickListener(v -> listener.onCardClick(habit));
    }

    @Override
    public int getItemCount() {
        return habits.size();
    }

    static class HabitViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvMeta;
        final TextView tvStreak;
        final MaterialButton btnCheckin;
        final MaterialButton btnLeave;
        final ImageView ivEdit;
        final ImageView ivDelete;

        HabitViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_habit_name);
            tvMeta = itemView.findViewById(R.id.tv_habit_meta);
            tvStreak = itemView.findViewById(R.id.tv_streak);
            btnCheckin = itemView.findViewById(R.id.btn_checkin);
            btnLeave = itemView.findViewById(R.id.btn_leave);
            ivEdit = itemView.findViewById(R.id.iv_edit_habit);
            ivDelete = itemView.findViewById(R.id.iv_delete_habit);
        }
    }
}
