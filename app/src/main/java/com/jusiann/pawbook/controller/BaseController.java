package com.jusiann.pawbook.controller;

import android.os.Handler;
import android.os.Looper;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Controller'ların ortak tabanı: ağ ve veritabanı işlerini arka planda çalıştırır,
 * sonucu arayüz thread'ine taşır. Android arayüz thread'inde ağ isteğine izin vermez.
 */
public abstract class BaseController {

    private static final ExecutorService BACKGROUND = Executors.newFixedThreadPool(3);
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    protected void runInBackground(Runnable task) {
        BACKGROUND.execute(task);
    }

    protected void runOnMain(Runnable task) {
        MAIN.post(task);
    }
}
