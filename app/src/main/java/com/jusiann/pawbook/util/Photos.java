package com.jusiann.pawbook.util;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.media.ExifInterface;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import android.util.Base64;
import android.widget.ImageView;

import androidx.core.content.FileProvider;

import java.io.ByteArrayOutputStream;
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
    private static final String MEMORY_DIR = "memories";
    private static final String PET_DIR = "pets";
    private static final String TEMP_PREFIX = "tmp-";
    private static final String AUTHORITY_SUFFIX = ".fileprovider";
    private static final int UPLOAD_PX = 800;
    private static final int UPLOAD_QUALITY = 70;
    private static final ExecutorService DECODER = Executors.newSingleThreadExecutor();
    private static final Handler MAIN = new Handler(Looper.getMainLooper());

    private Photos() {
    }

    private static File dir(Context context, String name) {
        File dir = new File(context.getFilesDir(), name);
        if (!dir.exists())
            dir.mkdirs();
        return dir;
    }

    // MEMORY PHOTOS
    public static File newMemoryFile(Context context) {
        return new File(dir(context, MEMORY_DIR), UUID.randomUUID() + ".jpg");
    }

    public static Uri uriFor(Context context, File file) {
        return FileProvider.getUriForFile(context, context.getPackageName() + AUTHORITY_SUFFIX, file);
    }

    public static File copyMemory(Context context, Uri source) throws IOException {
        File target = newMemoryFile(context);
        copyTo(context, source, target);
        return target;
    }

    // FILES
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

    // SUPABASE COPY
    // Supabase'e küçük bir kopya gider: uzun kenar en fazla 800 px, JPEG %70, base64 metin
    public static String toBase64(String path) throws IOException {
        Bitmap bitmap = load(path, UPLOAD_PX);
        if (bitmap == null)
            throw new IOException("Fotoğraf okunamadı");
        float scale = Math.min(1f, UPLOAD_PX / (float) Math.max(bitmap.getWidth(), bitmap.getHeight()));
        if (scale < 1f)
            bitmap = Bitmap.createScaledBitmap(bitmap, Math.round(bitmap.getWidth() * scale),
                    Math.round(bitmap.getHeight() * scale), true);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, UPLOAD_QUALITY, output);
        return Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP);
    }

    public static void writeBase64(String data, File target) throws IOException {
        try (OutputStream output = new FileOutputStream(target)) {
            output.write(Base64.decode(data, Base64.DEFAULT));
        }
    }

    public static void delete(String path) {
        if (path != null)
            new File(path).delete();
    }

    // PET PHOTOS
    // Dosya adı hayvanın id'si
    public static File petFile(Context context, long petId) {
        return new File(dir(context, PET_DIR), petId + ".jpg");
    }

    public static boolean hasPetPhoto(Context context, long petId) {
        return petFile(context, petId).exists();
    }

    public static File newPetTempFile(Context context) {
        return new File(dir(context, PET_DIR), TEMP_PREFIX + UUID.randomUUID() + ".jpg");
    }

    public static File importPetPhoto(Context context, Uri uri) throws IOException {
        File temp = newPetTempFile(context);
        copyTo(context, uri, temp);
        return temp;
    }

    public static void attachPetPhoto(Context context, File temp, long petId) {
        File target = petFile(context, petId);
        target.delete();
        temp.renameTo(target);
    }

    public static void removePetPhoto(Context context, long petId) {
        petFile(context, petId).delete();
    }

    public static Bitmap roundedPetThumb(Context context, long petId, int sizePx, float radiusPx) {
        File file = petFile(context, petId);
        if (!file.exists())
            return null;
        Bitmap source = load(file.getAbsolutePath(), sizePx);
        if (source == null)
            return null;
        float scale = sizePx / (float) Math.min(source.getWidth(), source.getHeight());
        Matrix matrix = new Matrix();
        matrix.setScale(scale, scale);
        matrix.postTranslate((sizePx - source.getWidth() * scale) / 2f, (sizePx - source.getHeight() * scale) / 2f);
        BitmapShader shader = new BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
        shader.setLocalMatrix(matrix);
        Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        paint.setShader(shader);
        Bitmap result = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888);
        new Canvas(result).drawRoundRect(new RectF(0, 0, sizePx, sizePx), radiusPx, radiusPx, paint);
        return result;
    }
}
