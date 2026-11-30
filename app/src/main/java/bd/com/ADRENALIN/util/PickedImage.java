package bd.com.ADRENALIN.util;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.webkit.MimeTypeMap;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * The picture of a comment. The system picker hands the chosen picture over without a storage permission,
 * but only as a content address: the upload works on a private copy in the app's cache. (The file path of
 * the gallery that the app used before can only be read with a permission Android 13+ no longer grants.)
 */
public final class PickedImage {

    private static final long KEEP_MILLIS = 24L * 60 * 60 * 1000;

    private PickedImage() {
    }

    /** Opens the system picker for one picture. */
    public static Intent pickIntent() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        return intent;
    }

    /** Copies the chosen picture into the app's cache and returns the copy. Copies older than a day are removed. */
    public static File copyToCache(Context context, Uri uri) throws IOException {
        File folder = new File(context.getCacheDir(), "uploads");
        if (!folder.isDirectory() && !folder.mkdirs()) throw new IOException("No folder for the picture");
        File[] old = folder.listFiles();
        if (old != null) {
            long now = System.currentTimeMillis();
            for (File f : old) {
                if (now - f.lastModified() > KEEP_MILLIS) f.delete();
            }
        }
        File file = new File(folder, "upload_" + System.currentTimeMillis() + "." + extension(context, uri));
        try (InputStream in = context.getContentResolver().openInputStream(uri);
             OutputStream out = new FileOutputStream(file)) {
            if (in == null) throw new IOException("The picture could not be read");
            byte[] buffer = new byte[16 * 1024];
            int read;
            while ((read = in.read(buffer)) > 0) out.write(buffer, 0, read);
        }
        return file;
    }

    private static String extension(Context context, Uri uri) {
        String type = context.getContentResolver().getType(uri);
        String extension = type == null ? null : MimeTypeMap.getSingleton().getExtensionFromMimeType(type);
        return extension == null ? "jpg" : extension;
    }
}
