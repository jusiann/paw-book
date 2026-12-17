package com.jusiann.pawbook.model;

import com.jusiann.pawbook.R;

public enum EventType implements Labeled {
    VACCINE(R.string.event_type_vaccine, R.drawable.ic_event_vaccine),
    CHECKUP(R.string.event_type_checkup, R.drawable.ic_event_checkup),
    MEDICINE(R.string.event_type_medicine, R.drawable.ic_event_medicine),
    OTHER(R.string.event_type_other, R.drawable.ic_event_other);

    public final int labelRes;
    public final int iconRes;

    EventType(int labelRes, int iconRes) {
        this.labelRes = labelRes;
        this.iconRes = iconRes;
    }

    @Override
    public int getLabelRes() {
        return labelRes;
    }

    public static EventType fromCode(String code) {
        try {
            return valueOf(code);
        } catch (IllegalArgumentException | NullPointerException e) {
            return OTHER;
        }
    }
}
