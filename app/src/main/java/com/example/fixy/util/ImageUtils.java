package com.example.fixy.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Matrix;
import android.media.ExifInterface;
import android.net.Uri;
import android.widget.ImageView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class ImageUtils {

    private static final int TAILLE_MAX = 1024;

    // Copie la photo choisie dans le stockage privé de l'application,
    // redimensionnée et redressée. Renvoie le chemin, ou null en cas d'échec.
    public static String copierRedimensionner(Context ctx, Uri source, String sousDossier) {
        try {
            BitmapFactory.Options bornes = new BitmapFactory.Options();
            bornes.inJustDecodeBounds = true;
            try (InputStream in = ctx.getContentResolver().openInputStream(source)) {
                BitmapFactory.decodeStream(in, null, bornes);
            }

            int echantillon = 1;
            while (bornes.outWidth / echantillon > TAILLE_MAX
                    || bornes.outHeight / echantillon > TAILLE_MAX) {
                echantillon *= 2;
            }

            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = echantillon;
            Bitmap bmp;
            try (InputStream in = ctx.getContentResolver().openInputStream(source)) {
                bmp = BitmapFactory.decodeStream(in, null, opts);
            }
            if (bmp == null) return null;

            // Orientation EXIF (les photos de téléphone sont souvent pivotées)
            int rotation = 0;
            try (InputStream in = ctx.getContentResolver().openInputStream(source)) {
                ExifInterface exif = new ExifInterface(in);
                int o = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL);
                if (o == ExifInterface.ORIENTATION_ROTATE_90) rotation = 90;
                else if (o == ExifInterface.ORIENTATION_ROTATE_180) rotation = 180;
                else if (o == ExifInterface.ORIENTATION_ROTATE_270) rotation = 270;
            } catch (Exception ignore) { }

            if (rotation != 0) {
                Matrix m = new Matrix();
                m.postRotate(rotation);
                Bitmap pivote = Bitmap.createBitmap(bmp, 0, 0, bmp.getWidth(), bmp.getHeight(), m, true);
                bmp.recycle();
                bmp = pivote;
            }

            File dossier = new File(ctx.getFilesDir(), sousDossier);
            if (!dossier.exists()) dossier.mkdirs();
            File fichier = new File(dossier, "img_" + System.currentTimeMillis() + ".jpg");
            try (FileOutputStream out = new FileOutputStream(fichier)) {
                bmp.compress(Bitmap.CompressFormat.JPEG, 85, out);
            }
            bmp.recycle();
            return fichier.getAbsolutePath();
        } catch (Exception e) {
            return null;
        }
    }

    // echantillon : 1 = taille réelle, 4 = vignette (4 fois plus petite)
    public static void afficher(ImageView vue, String chemin, int echantillon) {
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = echantillon;
        Bitmap b = BitmapFactory.decodeFile(chemin, opts);
        if (b != null) vue.setImageBitmap(b);
    }
}