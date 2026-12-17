package com.jusiann.pawbook.view.today;

import android.content.Context;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.materialswitch.MaterialSwitch;
import com.jusiann.pawbook.R;
import com.jusiann.pawbook.model.Task;
import com.jusiann.pawbook.util.Animations;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

public class TaskAdapter extends RecyclerView.Adapter<TaskAdapter.TaskViewHolder> {
    private static final float DONE_ALPHA = 0.55f;
    private static final float INACTIVE_ALPHA = 0.4f;
    private static final Object PAYLOAD_STATE = new Object();
    private static final long FADE_MS = 200;

    private final List<Task> tasks = new ArrayList<>();
    private final Consumer<Task> onTaskClick;
    private final BiConsumer<Task, Boolean> onDoneChange;
    private final BiConsumer<Task, Boolean> onActiveChange;

    public TaskAdapter(Consumer<Task> onTaskClick, BiConsumer<Task, Boolean> onDoneChange,
                       BiConsumer<Task, Boolean> onActiveChange) {
        this.onTaskClick = onTaskClick;
        this.onDoneChange = onDoneChange;
        this.onActiveChange = onActiveChange;
    }

    public void setTasks(List<Task> newTasks) {
        if (sameTasks(newTasks)) {
            for (int i = 0; i < newTasks.size(); i++) {
                Task old = tasks.get(i);
                Task task = newTasks.get(i);
                tasks.set(i, task);
                if (task.hour != old.hour || task.minute != old.minute)
                    notifyItemChanged(i);
                else if (task.doneToday != old.doneToday || task.active != old.active)
                    notifyItemChanged(i, PAYLOAD_STATE);
            }
            return;
        }
        tasks.clear();
        tasks.addAll(newTasks);
        notifyDataSetChanged();
    }

    private boolean sameTasks(List<Task> newTasks) {
        if (newTasks.size() != tasks.size())
            return false;
        for (int i = 0; i < newTasks.size(); i++)
            if (newTasks.get(i).id != tasks.get(i).id)
                return false;
        return true;
    }

    @NonNull
    @Override
    public TaskViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false);
        return new TaskViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position) {
        Task task = tasks.get(position);
        Context context = holder.itemView.getContext();

        holder.ivTaskIcon.setImageResource(task.kind.iconRes);
        holder.tvTaskTitle.setText(task.getTitle(context));
        holder.tvTaskInfo.setText(context.getString(R.string.task_info, task.getTimeText()));
        showState(holder, task, false);

        holder.cbDone.setOnCheckedChangeListener(null);
        holder.cbDone.setChecked(task.doneToday);
        holder.cbDone.setOnCheckedChangeListener((button, checked) -> {
            Animations.pop(button);
            onDoneChange.accept(task, checked);
        });
        holder.swActive.setOnCheckedChangeListener(null);
        holder.swActive.setChecked(task.active);
        holder.swActive.setOnCheckedChangeListener((button, checked) -> onActiveChange.accept(task, checked));
        holder.itemView.setOnClickListener(e -> onTaskClick.accept(task));
    }

    @Override
    public void onBindViewHolder(@NonNull TaskViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (payloads.contains(PAYLOAD_STATE)) {
            Task task = tasks.get(position);
            showState(holder, task, true);
            holder.cbDone.setOnCheckedChangeListener(null);
            holder.cbDone.setChecked(task.doneToday);
            holder.cbDone.setOnCheckedChangeListener((button, checked) -> {
                Animations.pop(button);
                onDoneChange.accept(task, checked);
            });
            holder.swActive.setOnCheckedChangeListener(null);
            holder.swActive.setChecked(task.active);
            holder.swActive.setOnCheckedChangeListener((button, checked) -> onActiveChange.accept(task, checked));
            holder.itemView.setOnClickListener(e -> onTaskClick.accept(task));
        } else {
            super.onBindViewHolder(holder, position, payloads);
        }
    }

    private static void showState(TaskViewHolder holder, Task task, boolean animate) {
        boolean struck = task.active && task.doneToday;
        int flags = holder.tvTaskTitle.getPaintFlags();
        holder.tvTaskTitle.setPaintFlags(struck
                ? flags | Paint.STRIKE_THRU_TEXT_FLAG
                : flags & ~Paint.STRIKE_THRU_TEXT_FLAG);
        float alpha = !task.active ? INACTIVE_ALPHA : task.doneToday ? DONE_ALPHA : 1f;
        if (animate)
            holder.taskTexts.animate().alpha(alpha).setDuration(FADE_MS).start();
        else
            holder.taskTexts.setAlpha(alpha);
        holder.cbDone.setEnabled(task.active);
        holder.cbDone.setAlpha(task.active ? 1f : INACTIVE_ALPHA);
    }

    @Override
    public int getItemCount() {
        return tasks.size();
    }

    static class TaskViewHolder extends RecyclerView.ViewHolder {
        final CheckBox cbDone;
        final TextView tvTaskTitle;
        final TextView tvTaskInfo;
        final View taskTexts;
        final ImageView ivTaskIcon;
        final MaterialSwitch swActive;

        TaskViewHolder(View itemView) {
            super(itemView);
            cbDone = itemView.findViewById(R.id.cbDone);
            tvTaskTitle = itemView.findViewById(R.id.tvTaskTitle);
            tvTaskInfo = itemView.findViewById(R.id.tvTaskInfo);
            taskTexts = itemView.findViewById(R.id.taskTexts);
            ivTaskIcon = itemView.findViewById(R.id.ivTaskIcon);
            swActive = itemView.findViewById(R.id.swActive);
        }
    }
}
