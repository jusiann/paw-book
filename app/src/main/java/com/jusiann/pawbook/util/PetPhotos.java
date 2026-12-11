package com.jusiann.pawbook.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.net.Uri;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

public final class PetPhotos {
    private static final String DIR = "pets";
    private static final String TEMP_PREFIX = "tmp-";

    private PetPhotos() {
    }

    private static File dir(Context context) {
        File dir = new File(context.getFilesDir(), DIR);
        if (!dir.exists())
            dir.mkdirs();
        return dir;
    }

    public static File file(Context context, long petId) {
        return new File(dir(context), petId + ".jpg");
    }

    public static boolean exists(Context context, long petId) {
        return file(context, petId).exists();
    }

    public static File newTempFile(Context context) {
        return new File(dir(context), TEMP_PREFIX + UUID.randomUUID() + ".jpg");
    }

    public static File importFrom(Context context, Uri uri) throws IOException {
        File temp = newTempFile(context);
        Photos.copyTo(context, uri, temp);
        return temp;
    }

    public static void attach(Context context, File temp, long petId) {
        File target = file(context, petId);
        target.delete();
        temp.renameTo(target);
    }

    public static void remove(Context context, long petId) {
        file(context, petId).delete();
    }

    public static void deleteAll(Context context) {
        File[] files = dir(context).listFiles();
        if (files != null)
            for (File file : files)
                file.delete();
    }

    public static Bitmap roundedThumb(Context context, long petId, int sizePx, float radiusPx) {
        File file = file(context, petId);
        if (!file.exists())
            return null;
        Bitmap source = Photos.load(file.getAbsolutePath(), sizePx);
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
