package com.example.doingcheck.ui.home;

import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.doingcheck.R;
import com.example.doingcheck.util.DateUtils;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Adapter for the 7-day interactive calendar strip on HomeFragment (Chapter 108).
 */
public class WeekCalendarAdapter extends RecyclerView.Adapter<WeekCalendarAdapter.DayViewHolder> {

    public interface OnDateSelectedListener {
        void onDateSelected(String dateStr);
    }

    private List<String> weekDates = new ArrayList<>();
    private Map<String, Boolean> hasDoneMap = new HashMap<>();
    private String selectedDate = DateUtils.today();
    private final OnDateSelectedListener listener;

    public WeekCalendarAdapter(OnDateSelectedListener listener) {
        this.listener = listener;
    }

    public void submitData(List<String> dates, String selectedDate, Map<String, Boolean> hasDoneMap) {
        this.weekDates = dates;
        this.selectedDate = selectedDate;
        this.hasDoneMap = hasDoneMap;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_week_day, parent, false);
        return new DayViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DayViewHolder holder, int position) {
        String dateStr = weekDates.get(position);
        boolean isSelected = dateStr.equals(selectedDate);
        boolean isToday = dateStr.equals(DateUtils.today());
        boolean hasDone = Boolean.TRUE.equals(hasDoneMap.get(dateStr));

        holder.tvWeekday.setText(DateUtils.getWeekdayLabelZh(dateStr));
        holder.tvDayNumber.setText(DateUtils.getDayOfMonthString(dateStr));
        holder.viewDot.setVisibility(hasDone ? View.VISIBLE : View.INVISIBLE);

        if (isSelected) {
            holder.root.setBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.brand_primary));
            holder.tvWeekday.setTextColor(Color.WHITE);
            holder.tvDayNumber.setTextColor(Color.WHITE);
        } else if (isToday) {
            holder.root.setBackgroundColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.brand_primary_container));
            holder.tvWeekday.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.brand_primary));
            holder.tvDayNumber.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.brand_primary));
        } else {
            holder.root.setBackgroundResource(R.drawable.bg_calendar_day);
            holder.tvWeekday.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_secondary));
            holder.tvDayNumber.setTextColor(ContextCompat.getColor(holder.itemView.getContext(), R.color.text_primary));
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDateSelected(dateStr);
            }
        });
    }

    @Override
    public int getItemCount() {
        return weekDates.size();
    }

    static class DayViewHolder extends RecyclerView.ViewHolder {
        final LinearLayout root;
        final TextView tvWeekday;
        final TextView tvDayNumber;
        final View viewDot;

        DayViewHolder(@NonNull View itemView) {
            super(itemView);
            root = itemView.findViewById(R.id.layout_week_day_root);
            tvWeekday = itemView.findViewById(R.id.tv_weekday_label);
            tvDayNumber = itemView.findViewById(R.id.tv_day_number);
            viewDot = itemView.findViewById(R.id.view_done_dot);
        }
    }
}
