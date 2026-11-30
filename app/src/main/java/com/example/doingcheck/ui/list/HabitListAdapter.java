package com.example.doingcheck.ui.list;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.doingcheck.R;
import com.example.doingcheck.model.Category;
import com.example.doingcheck.model.Habit;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapter for full habit list on HabitListFragment (Chapter 108).
 */
public class HabitListAdapter extends RecyclerView.Adapter<HabitListAdapter.ListViewHolder> {

    public interface OnHabitClickListener {
        void onHabitClick(Habit habit);
    }

    private List<Habit> habits = new ArrayList<>();
    private final OnHabitClickListener listener;

    public HabitListAdapter(OnHabitClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Habit> list) {
        this.habits = list == null ? new ArrayList<>() : list;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ListViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_habit_list, parent, false);
        return new ListViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ListViewHolder holder, int position) {
        Context ctx = holder.itemView.getContext();
        Habit habit = habits.get(position);

        holder.tvName.setText(habit.getName());
        holder.tvPausedBadge.setVisibility(habit.isPaused() ? View.VISIBLE : View.GONE);
        holder.tvStreak.setText(ctx.getString(R.string.streak_format, habit.getCurrentStreak()));

        StringBuilder sb = new StringBuilder(habit.getPeriodSummary());
        if (!habit.getCategories().isEmpty()) {
            sb.append(" · ");
            for (int i = 0; i < habit.getCategories().size(); i++) {
                Category c = habit.getCategories().get(i);
                if (i > 0) sb.append(", ");
                sb.append(c.getName());
            }
        }
        holder.tvPeriodCategories.setText(sb.toString());

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onHabitClick(habit);
            }
        });
    }

    @Override
    public int getItemCount() {
        return habits.size();
    }

    static class ListViewHolder extends RecyclerView.ViewHolder {
        final TextView tvName;
        final TextView tvPausedBadge;
        final TextView tvStreak;
        final TextView tvPeriodCategories;

        ListViewHolder(@NonNull View itemView) {
            super(itemView);
            tvName = itemView.findViewById(R.id.tv_list_habit_name);
            tvPausedBadge = itemView.findViewById(R.id.tv_paused_badge);
            tvStreak = itemView.findViewById(R.id.tv_list_streak);
            tvPeriodCategories = itemView.findViewById(R.id.tv_list_period_categories);
        }
    }
}
