package com.jusiann.pawbook.view.today;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.ConcatAdapter;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.controller.TaskController;
import com.jusiann.pawbook.model.Task;
import com.jusiann.pawbook.util.AppDialog;
import com.jusiann.pawbook.util.AppToast;
import com.jusiann.pawbook.util.Animations;
import com.jusiann.pawbook.view.TabFragment;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.FormatStyle;
import java.util.List;

public class TodayFragment extends TabFragment {
    private TaskController taskController;

    private TodayHeaderAdapter headerAdapter;
    private TaskAdapter taskAdapter;
    private boolean checkAllDone;

    public TodayFragment() {
        super(R.layout.fragment_today);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        Context context = requireContext();
        taskController = new TaskController(context);

        RecyclerView rvToday = view.findViewById(R.id.rvToday);

        headerAdapter = new TodayHeaderAdapter();
        SectionAdapter taskSection = new SectionAdapter(R.drawable.ic_today, R.string.today_section_tasks);
        taskAdapter = new TaskAdapter(this::openTimePicker, this::setDone, this::setActive);
        rvToday.setLayoutManager(new LinearLayoutManager(context));
        rvToday.setAdapter(new ConcatAdapter(headerAdapter, taskSection, taskAdapter));

        Animations.revealOnce(this, rvToday);
    }

    @Override
    public void onResume() {
        super.onResume();
        headerAdapter.setDate(LocalDate.now().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL)
                .withLocale(getResources().getConfiguration().getLocales().get(0))));
        loadTasks();
    }

    // DATA
    private void loadTasks() {
        if (!isViewAlive())
            return;
        taskController.loadToday(this::showTasks, streak -> {
            if (isViewAlive())
                headerAdapter.setStreak(streak);
        });
    }

    private void showTasks(List<Task> tasks) {
        if (!isViewAlive())
            return;
        taskAdapter.setTasks(tasks);
        int active = 0;
        int done = 0;
        for (Task task : tasks) {
            if (!task.active)
                continue;
            active++;
            if (task.doneToday)
                done++;
        }
        headerAdapter.setProgress(done, active);
        if (checkAllDone && active > 0 && done == active)
            AppToast.show(requireContext(), R.drawable.ic_streak, R.string.toast_all_done);
        checkAllDone = false;
    }

    // TASK ACTIONS
    private void setDone(Task task, boolean done) {
        checkAllDone = done;
        taskController.setDoneToday(task, done, this::loadTasks);
    }

    private void openTimePicker(Task task) {
        AppDialog.pickTime(requireActivity(), task.kind.iconRes, task.getTitle(requireContext()),
                task.hour, task.minute,
                (hour, minute) -> taskController.setTime(task, hour, minute, this::loadTasks));
    }

    private void setActive(Task task, boolean active) {
        taskController.setActive(task, active, this::loadTasks);
    }

    static class SectionAdapter extends RecyclerView.Adapter<SectionAdapter.SectionViewHolder> {
        private final int iconRes;
        private final int titleRes;

        public SectionAdapter(int iconRes, int titleRes) {
            this.iconRes = iconRes;
            this.titleRes = titleRes;
        }

        @NonNull
        @Override
        public SectionViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_today_section, parent, false);
            return new SectionViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull SectionViewHolder holder, int position) {
            holder.ivSectionIcon.setImageResource(iconRes);
            holder.tvSectionTitle.setText(titleRes);
        }

        @Override
        public int getItemCount() {
            return 1;
        }

        static class SectionViewHolder extends RecyclerView.ViewHolder {
            final ImageView ivSectionIcon;
            final TextView tvSectionTitle;

            SectionViewHolder(View itemView) {
                super(itemView);
                ivSectionIcon = itemView.findViewById(R.id.ivSectionIcon);
                tvSectionTitle = itemView.findViewById(R.id.tvSectionTitle);
            }
        }
    }
}
