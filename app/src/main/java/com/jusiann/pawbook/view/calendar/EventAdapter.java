package com.jusiann.pawbook.view.calendar;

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

import com.google.android.material.button.MaterialButton;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.util.Dates;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class EventAdapter extends RecyclerView.Adapter<EventAdapter.EventViewHolder> {
    private static final float DONE_ALPHA = 0.5f;

    private final List<Event> events = new ArrayList<>();
    private final Map<Long, String> petNames = new HashMap<>();
    private int warnDays;
    private final Consumer<Event> onEventClick;
    private final Consumer<Event> onCompleteClick;

    public EventAdapter(Consumer<Event> onEventClick, Consumer<Event> onCompleteClick) {
        this.onEventClick = onEventClick;
        this.onCompleteClick = onCompleteClick;
    }

    public void setEvents(List<Event> newEvents) {
        events.clear();
        events.addAll(newEvents);
        notifyDataSetChanged();
    }

    public void setPetNames(Map<Long, String> names) {
        petNames.clear();
        petNames.putAll(names);
        notifyDataSetChanged();
    }

    public void setWarnDays(int warnDays) {
        this.warnDays = warnDays;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public EventViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_event, parent, false);
        return new EventViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull EventViewHolder holder, int position) {
        Event event = events.get(position);
        Context context = holder.itemView.getContext();
        String petName = petNames.get(event.getPetId());

        holder.ivEventType.setImageResource(event.getType().getIconRes());
        holder.ivEventType.setImageTintList(
                ColorStateList.valueOf(ContextCompat.getColor(context, event.getState(warnDays).getColorRes())));
        holder.tvEventTitle.setText(petName == null
                ? event.getTitle()
                : context.getString(R.string.event_summary, petName, event.getTitle()));
        holder.tvEventInfo.setText(context.getString(R.string.event_summary,
                Dates.formatDateTime(context, event.getDateTime()), Dates.formatCountdown(context, event)));

        holder.itemView.setAlpha(event.isDone() ? DONE_ALPHA : 1f);
        holder.btnComplete.setVisibility(event.isDone() ? View.GONE : View.VISIBLE);
        holder.btnComplete.setEnabled(true);
        holder.btnComplete.setOnClickListener(e -> {
            e.setEnabled(false);
            onCompleteClick.accept(event);
        });
        holder.itemView.setOnClickListener(e -> onEventClick.accept(event));
    }

    @Override
    public int getItemCount() {
        return events.size();
    }

    static class EventViewHolder extends RecyclerView.ViewHolder {
        final ImageView ivEventType;
        final TextView tvEventTitle;
        final TextView tvEventInfo;
        final MaterialButton btnComplete;

        EventViewHolder(View itemView) {
            super(itemView);
            ivEventType = itemView.findViewById(R.id.ivEventType);
            tvEventTitle = itemView.findViewById(R.id.tvEventTitle);
            tvEventInfo = itemView.findViewById(R.id.tvEventInfo);
            btnComplete = itemView.findViewById(R.id.btnComplete);
        }
    }
}
