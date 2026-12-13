package com.example.doingcheck.ui.detail;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.doingcheck.R;
import com.example.doingcheck.model.CheckinStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * Monthly heatmap calendar grid adapter for HabitDetailActivity (T08 B2 & Chapter 108).
 * Colors: DONE (green), DONE_LATE (amber), LEAVE (blue),
 * past scheduled missed (red), today/future scheduled (light gray).
 */
public class CalendarGridAdapter extends RecyclerView.Adapter<CalendarGridAdapter.CellViewHolder> {

    public static class DayCell {
        public final String dateStr; // null for leading empty offset cells
        public final int dayNumber;
        public final boolean scheduled;
        public final boolean past;
        public final CheckinStatus status;

        public DayCell(String dateStr, int dayNumber, boolean scheduled, boolean past, CheckinStatus status) {
            this.dateStr = dateStr;
            this.dayNumber = dayNumber;
            this.scheduled = scheduled;
            this.past = past;
            this.status = status;
        }
    }

    public interface OnDayClickListener {
        void onDayClick(DayCell cell);
    }

    private List<DayCell> cells = new ArrayList<>();
    private final OnDayClickListener listener;

    public CalendarGridAdapter(OnDayClickListener listener) {
        this.listener = listener;
    }

    public void submitCells(List<DayCell> list) {
        this.cells = list == null ? new ArrayList<>() : list;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public CellViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_calendar_day, parent, false);
        return new CellViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull CellViewHolder holder, int position) {
        Context ctx = holder.itemView.getContext();
        DayCell cell = cells.get(position);

        if (cell.dateStr == null) {
            holder.tvDay.setText("");
            holder.tvDay.setBackgroundColor(Color.TRANSPARENT);
            holder.itemView.setOnClickListener(null);
            return;
        }

        holder.tvDay.setText(String.valueOf(cell.dayNumber));
        if (cell.status == CheckinStatus.DONE) {
            holder.tvDay.setBackgroundColor(ContextCompat.getColor(ctx, R.color.status_done));
            holder.tvDay.setTextColor(Color.WHITE);
        } else if (cell.status == CheckinStatus.DONE_LATE) {
            holder.tvDay.setBackgroundColor(ContextCompat.getColor(ctx, R.color.status_done_late));
            holder.tvDay.setTextColor(Color.WHITE);
        } else if (cell.status == CheckinStatus.LEAVE) {
            holder.tvDay.setBackgroundColor(ContextCompat.getColor(ctx, R.color.status_leave));
            holder.tvDay.setTextColor(Color.WHITE);
        } else if (cell.scheduled && cell.past) {
            holder.tvDay.setBackgroundColor(ContextCompat.getColor(ctx, R.color.status_danger));
            holder.tvDay.setTextColor(Color.WHITE);
        } else if (cell.scheduled) {
            holder.tvDay.setBackgroundColor(ContextCompat.getColor(ctx, R.color.status_missed_bg));
            holder.tvDay.setTextColor(ContextCompat.getColor(ctx, R.color.text_primary));
        } else {
            holder.tvDay.setBackgroundColor(Color.TRANSPARENT);
            holder.tvDay.setTextColor(ContextCompat.getColor(ctx, R.color.status_missed));
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onDayClick(cell);
            }
        });
    }

    @Override
    public int getItemCount() {
        return cells.size();
    }

    static class CellViewHolder extends RecyclerView.ViewHolder {
        final TextView tvDay;

        CellViewHolder(@NonNull View itemView) {
            super(itemView);
            tvDay = itemView.findViewById(R.id.tv_calendar_day);
        }
    }
}
