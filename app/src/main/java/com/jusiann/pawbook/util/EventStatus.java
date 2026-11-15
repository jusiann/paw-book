package com.jusiann.pawbook.util;

import android.content.Context;

import com.jusiann.pawbook.R;
import com.jusiann.pawbook.model.Event;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Bir olayın geri sayım durumu: rengi, yazısı ve çubuğun doluluğu.
 * Ana ekrandaki hayvan kartı, olay satırları ve takvim aynı kuralları kullanır.
 */
public final class EventStatus {

    // Olaya bu kadar gün kala renk sarıya döner (Sprint 4'te ayarlardan değiştirilebilecek)
    public static final int WARN_DAYS = 7;

    private EventStatus() {
    }

    /** Uzak olay mavi, eşik içindeki olay sarı, günü gelen ya da geciken olay kırmızı, tamamlanan olay soluk. */
    public static int colorRes(Event event) {
        if (event.isDone())
            return R.color.ink_hint;
        long days = Dates.daysUntil(event.getDateTime());
        if (days <= 0)
            return R.color.status_bad;
        if (days <= WARN_DAYS)
            return R.color.status_warn;
        return R.color.accent;
    }

    /** "5 gün kaldı", "Bugün", "2 gün gecikti" ya da "Tamamlandı". */
    public static String label(Context context, Event event) {
        if (event.isDone())
            return context.getString(R.string.event_done);
        int days = (int) Dates.daysUntil(event.getDateTime());
        if (days == 0)
            return context.getString(R.string.event_today);
        if (days < 0)
            return context.getResources().getQuantityString(R.plurals.event_days_late, -days, -days);
        return context.getResources().getQuantityString(R.plurals.event_days_left, days, days);
    }

    /**
     * Çubuğun doluluğu (0-100): olayın eklendiği andan olay zamanına doğru dolar.
     * Olay günü geldiğinde ve geciktiğinde çubuk tam doludur.
     */
    public static int progress(Event event) {
        long total = event.getDateTime() - event.getCreatedAt();
        long passed = System.currentTimeMillis() - event.getCreatedAt();
        if (Dates.daysUntil(event.getDateTime()) <= 0 || total <= 0 || passed >= total)
            return 100;
        // Yeni eklenen olayda da çubuğun ucu görünsün
        return (int) Math.max(4, passed * 100 / total);
    }

    /** Listeleme sırası: önce bekleyen olaylar (en yakın en üstte), sonra tamamlananlar (en yeni en üstte). */
    public static List<Event> pendingFirst(List<Event> events) {
        List<Event> sorted = new ArrayList<>(events);
        sorted.sort(Comparator.comparing(Event::isDone)
                .thenComparingLong(event -> event.isDone() ? -event.getDateTime() : event.getDateTime()));
        return sorted;
    }
}
