package com.jusiann.pawbook.model;

import com.jusiann.pawbook.R;

/**
 * Olay türleri. Veritabanında İngilizce kod (VACCINE...) tutulur, ekranda çevrilmiş adı gösterilir.
 */
public enum EventType {

    VACCINE(R.string.event_type_vaccine, R.drawable.ic_event_vaccine),
    CHECKUP(R.string.event_type_checkup, R.drawable.ic_event_checkup),
    MEDICINE(R.string.event_type_medicine, R.drawable.ic_event_medicine),
    OTHER(R.string.event_type_other, R.drawable.ic_event_other);

    private final int labelRes;
    private final int iconRes;

    EventType(int labelRes, int iconRes) {
        this.labelRes = labelRes;
        this.iconRes = iconRes;
    }

    public int getLabelRes() {
        return labelRes;
    }

    public int getIconRes() {
        return iconRes;
    }

    /** Veritabanındaki kodu türe çevirir. Bilinmeyen kod gelirse "Diğer" kabul edilir. */
    public static EventType fromCode(String code) {
        try {
            return valueOf(code);
        } catch (IllegalArgumentException | NullPointerException e) {
            return OTHER;
        }
    }
}
