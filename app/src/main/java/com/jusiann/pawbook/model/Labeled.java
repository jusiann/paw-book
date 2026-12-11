package com.jusiann.pawbook.model;

import android.content.Context;

public interface Labeled {
    int getLabelRes();

    default String getLabel(Context context) {
        return context.getString(getLabelRes());
    }
}
