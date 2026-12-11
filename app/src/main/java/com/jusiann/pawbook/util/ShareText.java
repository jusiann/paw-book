package com.jusiann.pawbook.util;

import android.content.Context;
import android.content.Intent;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.model.Event;
import com.jusiann.pawbook.model.Pet;

import java.util.List;

public final class ShareText {
    private static final int MAX_DONE_EVENTS = 5;

    private ShareText() {
    }

    public static String petSummary(Context context, Pet pet, List<Event> events) {
        StringBuilder text = new StringBuilder();
        text.append(context.getString(R.string.share_heading, pet.getName())).append('\n');
        text.append(context.getString(R.string.pet_summary, pet.getSpecies().getLabel(context),
                Dates.formatAge(context, pet.getBirthDate())));
        if (!pet.getBreed().isEmpty())
            text.append(" · ").append(pet.getBreed());
        text.append(" · ").append(context.getString(R.string.pet_weight_value, Forms.formatDecimal(pet.getWeight())));

        StringBuilder upcoming = new StringBuilder();
        StringBuilder done = new StringBuilder();
        int doneCount = 0;
        for (Event event : events) {
            String line = "- " + event.getTitle() + " (" + event.getType().getLabel(context) + "), "
                    + Dates.formatDateTime(context, event.getDateTime()) + '\n';
            if (!event.isDone())
                upcoming.append(line);
            else if (doneCount++ < MAX_DONE_EVENTS)
                done.append(line);
        }
        if (upcoming.length() > 0)
            text.append("\n\n").append(context.getString(R.string.share_upcoming)).append('\n').append(upcoming);
        if (done.length() > 0)
            text.append("\n").append(context.getString(R.string.share_done)).append('\n').append(done);
        if (!pet.getNote().isEmpty())
            text.append("\n").append(context.getString(R.string.hint_note)).append(": ").append(pet.getNote()).append('\n');
        text.append("\n").append(context.getString(R.string.share_footer));
        return text.toString();
    }

    public static Intent chooser(Context context, String text) {
        Intent send = new Intent(Intent.ACTION_SEND)
                .setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, text);
        return Intent.createChooser(send, context.getString(R.string.share_summary));
    }
}
