package com.jusiann.pawbook.view.calendar;

import android.content.Context;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.EventController;
import com.jusiann.pawbook.controller.PetController;
import com.jusiann.pawbook.data.AppSettings;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.EventState;
import com.jusiann.pawbook.model.Pet;
import com.jusiann.pawbook.util.AppToast;
import com.jusiann.pawbook.util.Dates;
import com.jusiann.pawbook.util.Animations;
import com.jusiann.pawbook.view.SegmentedSwitch;
import com.jusiann.pawbook.view.TabFragment;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.WeekFields;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

public class CalendarFragment extends TabFragment {
    private static final String STATE_MONTH = "month";
    private static final String STATE_SELECTED = "selected";
    private static final String STATE_LIST_MODE = "listMode";
    private static final String STATE_SHOW_DONE = "showDone";

    private static final int DAYS_IN_WEEK = 7;

    private View monthSection;
    private TextView tvMonth;
    private TextView tvEmpty;
    private LinearProgressIndicator piRefresh;
    private LinearLayout weekdayRow;
    private RecyclerView rvDays;
    private RecyclerView rvEvents;
    private SegmentedSwitch eventFilter;
    private MaterialButton btnToggleView;
    private MaterialButton btnPrevMonth;
    private MaterialButton btnNextMonth;

    private EventController eventController;
    private PetController petController;
    private AppSettings settings;
    private CalendarDayAdapter dayAdapter;
    private EventAdapter eventAdapter;

    private List<Event> events = new ArrayList<>();
    private YearMonth month = YearMonth.now();
    private LocalDate selected = LocalDate.now();
    private boolean listMode;
    private boolean showDone;
    private Locale locale;
    private DayOfWeek firstDayOfWeek;

    public CalendarFragment() {
        super(R.layout.fragment_calendar);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Context context = requireContext();
        eventController = new EventController(context);
        petController = new PetController(context);
        settings = new AppSettings(context);
        locale = getResources().getConfiguration().getLocales().get(0);
        firstDayOfWeek = WeekFields.of(locale).getFirstDayOfWeek();

        monthSection = view.findViewById(R.id.monthSection);
        tvMonth = view.findViewById(R.id.tvMonth);
        tvEmpty = view.findViewById(R.id.tvEmpty);
        weekdayRow = view.findViewById(R.id.weekdayRow);
        rvDays = view.findViewById(R.id.rvDays);
        rvEvents = view.findViewById(R.id.rvEvents);
        eventFilter = view.findViewById(R.id.eventFilter);
        btnToggleView = view.findViewById(R.id.btnToggleView);
        piRefresh = view.findViewById(R.id.piRefresh);
        btnPrevMonth = view.findViewById(R.id.btnPrevMonth);
        btnNextMonth = view.findViewById(R.id.btnNextMonth);

        btnPrevMonth.setOnClickListener(e -> showMonth(month.minusMonths(1)));
        btnNextMonth.setOnClickListener(e -> showMonth(month.plusMonths(1)));
        btnToggleView.setOnClickListener(e -> {
            listMode = !listMode;
            render();
        });
        eventFilter.setOnChanged(index -> {
            showDone = index == 1;
            render();
        });

        if (savedInstanceState != null) {
            month = YearMonth.parse(savedInstanceState.getString(STATE_MONTH));
            selected = LocalDate.parse(savedInstanceState.getString(STATE_SELECTED));
            listMode = savedInstanceState.getBoolean(STATE_LIST_MODE);
            showDone = savedInstanceState.getBoolean(STATE_SHOW_DONE);
        }

        dayAdapter = new CalendarDayAdapter(this::selectDay);
        rvDays.setLayoutManager(new GridLayoutManager(context, DAYS_IN_WEEK));
        rvDays.setAdapter(dayAdapter);

        eventAdapter = new EventAdapter(this::openEventForm, this::completeEvent);
        rvEvents.setLayoutManager(new LinearLayoutManager(context));
        rvEvents.setAdapter(eventAdapter);

        buildWeekdayRow();
        Animations.revealOnce(this, null, view.findViewById(R.id.tvTitle), monthSection, rvEvents);
    }

    @Override
    public void onResume() {
        super.onResume();
        eventAdapter.setWarnDays(settings.getWarnDays());
        loadEvents();
        petController.loadPets(this::showPetNames, messageRes -> {
        });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_MONTH, month.toString());
        outState.putString(STATE_SELECTED, selected.toString());
        outState.putBoolean(STATE_LIST_MODE, listMode);
        outState.putBoolean(STATE_SHOW_DONE, showDone);
    }

    // DATA
    private void hideRefresh() {
        if (isViewAlive())
            piRefresh.setVisibility(View.INVISIBLE);
    }

    private void loadEvents() {
        if (!isViewAlive())
            return;
        piRefresh.setVisibility(View.VISIBLE);
        eventController.loadEvents(loaded -> {
            if (!isViewAlive())
                return;
            events = loaded;
            render();
        }, messageRes -> {
            hideRefresh();
            showLoadError(messageRes, this::loadEvents);
        }, this::hideRefresh);
    }

    private void showPetNames(List<Pet> pets) {
        if (!isViewAlive())
            return;
        Map<Long, String> names = new HashMap<>();
        for (Pet pet : pets)
            names.put(pet.id, pet.name);
        eventAdapter.setPetNames(names);
    }

    // VIEW
    private void render() {
        monthSection.setVisibility(listMode ? View.GONE : View.VISIBLE);
        btnToggleView.setIconResource(listMode ? R.drawable.ic_calendar : R.drawable.ic_list);

        if (!listMode)
            renderMonth();
        eventFilter.setVisibility(listMode ? View.VISIBLE : View.GONE);
        List<Event> visible;
        if (listMode) {
            List<Event> active = Event.withStatus(events, false);
            List<Event> done = Event.withStatus(events, true);
            eventFilter.setLabels(getString(R.string.events_tab_active, active.size()),
                    getString(R.string.events_tab_done, done.size()));
            eventFilter.setSelectedIndex(showDone ? 1 : 0);
            visible = showDone ? done : active;
        } else {
            visible = new ArrayList<>();
            for (Event event : events)
                if (dayOf(event).equals(selected))
                    visible.add(event);
            visible.sort(Event.PENDING_FIRST);
        }
        eventAdapter.setEvents(visible);
        if (!listMode)
            tvEmpty.setText(R.string.calendar_day_empty);
        else if (events.isEmpty())
            tvEmpty.setText(R.string.calendar_empty);
        else
            tvEmpty.setText(showDone ? R.string.events_done_empty : R.string.events_active_empty);
        tvEmpty.setVisibility(visible.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void renderMonth() {
        String title = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", locale));
        title = title.substring(0, 1).toUpperCase(locale) + title.substring(1);
        tvMonth.setText(title);

        List<LocalDate> days = new ArrayList<>();
        int blanks = (month.atDay(1).getDayOfWeek().getValue() - firstDayOfWeek.getValue() + DAYS_IN_WEEK) % DAYS_IN_WEEK;
        for (int i = 0; i < blanks; i++)
            days.add(null);
        for (int day = 1; day <= month.lengthOfMonth(); day++)
            days.add(month.atDay(day));

        dayAdapter.setMonth(days, dayStates(), selected);
    }

    private Map<LocalDate, EventState> dayStates() {
        int warnDays = settings.getWarnDays();
        Map<LocalDate, EventState> states = new HashMap<>();
        for (Event event : events)
            states.merge(dayOf(event), event.getState(warnDays), EventState::moreUrgent);
        return states;
    }

    private static LocalDate dayOf(Event event) {
        return Dates.toLocal(event.dateTime).toLocalDate();
    }

    private void buildWeekdayRow() {
        for (int i = 0; i < DAYS_IN_WEEK; i++) {
            TextView label = new TextView(requireContext());
            label.setText(firstDayOfWeek.plus(i).getDisplayName(TextStyle.SHORT, locale));
            label.setTextAppearance(R.style.TextAppearance_PawBook_Caption);
            label.setGravity(Gravity.CENTER);
            weekdayRow.addView(label, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1));
        }
    }

    private void showMonth(YearMonth newMonth) {
        month = newMonth;
        render();
    }

    private void selectDay(LocalDate day) {
        selected = day;
        render();
    }

    // EVENT ACTIONS
    private void openEventForm(Event event) {
        startActivity(new Intent(requireContext(), EventFormActivity.class).putExtra("eventId", event.id));
    }

    private void completeEvent(Event event) {
        eventController.completeEvent(event, messageRes -> {
            if (!isViewAlive())
                return;
            AppToast.show(requireContext(), messageRes);
            loadEvents();
        }, this::showError);
    }

    static class CalendarDayAdapter extends RecyclerView.Adapter<CalendarDayAdapter.DayViewHolder> {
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
                        ContextCompat.getColor(holder.itemView.getContext(), state.colorRes)));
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
}
