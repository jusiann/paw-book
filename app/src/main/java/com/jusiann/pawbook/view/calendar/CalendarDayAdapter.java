package com.jusiann.pawbook.view.calendar;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.model.EventState;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class CalendarDayAdapter extends RecyclerView.Adapter<CalendarDayAdapter.DayViewHolder> {
    private final List<LocalDate> days = new ArrayList<>();
    private final Map<LocalDate, EventState> dayStates = new HashMap<>();
    private final Consumer<LocalDate> onDayClick;
    private LocalDate selected;

    public CalendarDayAdapter(Consumer<LocalDate> onDayClick) {
        this.onDayClick = onDayClick;
    }

    public void setMonth(List<LocalDate> monthDays, Map<LocalDate, EventState> states, LocalDate selectedDay) {
        days.clear();
        days.addAll(monthDays);
        dayStates.clear();
        dayStates.putAll(states);
        selected = selectedDay;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public DayViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_calendar_day, parent, false);
        return new DayViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull DayViewHolder holder, int position) {
        LocalDate day = days.get(position);
        if (day == null) {
            holder.itemView.setVisibility(View.INVISIBLE);
            holder.itemView.setOnClickListener(null);
            return;
        }
        holder.itemView.setVisibility(View.VISIBLE);
        holder.itemView.setSelected(day.equals(selected));
        holder.tvDay.setText(String.valueOf(day.getDayOfMonth()));
        holder.tvDay.setTextColor(ContextCompat.getColor(holder.itemView.getContext(),
                day.equals(LocalDate.now()) ? R.color.accent : R.color.ink));

        EventState state = dayStates.get(day);
        holder.dotEvent.setVisibility(state == null ? View.INVISIBLE : View.VISIBLE);
        if (state != null)
            holder.dotEvent.setBackgroundTintList(ColorStateList.valueOf(
                    ContextCompat.getColor(holder.itemView.getContext(), state.getColorRes())));
        holder.itemView.setOnClickListener(e -> onDayClick.accept(day));
    }

    @Override
    public int getItemCount() {
        return days.size();
    }

    static class DayViewHolder extends RecyclerView.ViewHolder {
        final TextView tvDay;
        final View dotEvent;

        DayViewHolder(View itemView) {
            super(itemView);
            tvDay = itemView.findViewById(R.id.tvDay);
            dotEvent = itemView.findViewById(R.id.dotEvent);
        }
    }
}
