package com.jusiann.pawbook.util;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;

import androidx.core.content.FileProvider;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@SuppressLint("ExifInterface")
public final class Photos {
    private static final String DIR = "memories";
    private static final String AUTHORITY_SUFFIX = ".fileprovider";
    private static final ExecutorService DECODER = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private Photos() {
    }

    private static File dir(Context context) {
        File dir = new File(context.getFilesDir(), DIR);
        if (!dir.exists())
            dir.mkdirs();
        return dir;
    }

    public static File newFile(Context context) {
        return new File(dir(context), UUID.randomUUID() + ".jpg");
    }

    public static Uri uriFor(Context context, File file) {
        return FileProvider.getUriForFile(context, context.getPackageName() + AUTHORITY_SUFFIX, file);
    }

    public static File copy(Context context, Uri source) throws IOException {
        File target = newFile(context);
        copyTo(context, source, target);
        return target;
    }

    public static void copyTo(Context context, Uri source, File target) throws IOException {
        try (InputStream input = context.getContentResolver().openInputStream(source);
             OutputStream output = new FileOutputStream(target)) {
            if (input == null)
                throw new IOException("Fotoğraf okunamadı");
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1)
                output.write(buffer, 0, read);
        }
    }

    public static Bitmap load(String path, int targetPx) {
        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(path, options);
        int sample = 1;
        while (options.outWidth / (sample * 2) >= targetPx && options.outHeight / (sample * 2) >= targetPx)
            sample *= 2;
        options.inJustDecodeBounds = false;
        options.inSampleSize = sample;
        Bitmap bitmap = BitmapFactory.decodeFile(path, options);
        return bitmap == null ? null : rotateByExif(path, bitmap);
    }

    private static Bitmap rotateByExif(String path, Bitmap bitmap) {
        int degrees;
        try {
            int orientation = new ExifInterface(path).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL);
            degrees = orientation == ExifInterface.ORIENTATION_ROTATE_90 ? 90
                    : orientation == ExifInterface.ORIENTATION_ROTATE_180 ? 180
                    : orientation == ExifInterface.ORIENTATION_ROTATE_270 ? 270 : 0;
        } catch (IOException e) {
            return bitmap;
        }
        if (degrees == 0)
            return bitmap;
        Matrix matrix = new Matrix();
        matrix.postRotate(degrees);
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(), matrix, true);
    }

    public static void loadInto(ImageView view, String path, int targetPx) {
        view.setTag(path);
        view.setImageDrawable(null);
        DECODER.execute(() -> {
            Bitmap bitmap = load(path, targetPx);
            MAIN.post(() -> {
                if (path.equals(view.getTag()))
                    view.setImageBitmap(bitmap);
            });
        });
    }

    public static void delete(String path) {
        if (path != null)
            new File(path).delete();
    }

    public static void deleteAll(Context context) {
        File[] files = dir(context).listFiles();
        if (files != null)
            for (File file : files)
                file.delete();
    }
}
