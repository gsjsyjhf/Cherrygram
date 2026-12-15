package uz.unnarsx.cherrygram.core.firebase.crashlytics;

import android.content.ContentResolver;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Build;
import android.provider.MediaStore;

import org.telegram.messenger.ApplicationLoader;

/** Meerogram: writes the crash trace to Download/meerogram_crash.txt (MediaStore, Android 11+ safe). */
public class MeeroCrashLog {

    public static void save(String text) {
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ContentValues cv = new ContentValues();
                cv.put(MediaStore.MediaColumns.DISPLAY_NAME, "meerogram_crash.txt");
                cv.put(MediaStore.MediaColumns.MIME_TYPE, "text/plain");
                cv.put(MediaStore.MediaColumns.RELATIVE_PATH, "Download");
                cv.put(MediaStore.MediaColumns.IS_PENDING, 1);
                ContentResolver cr = ApplicationLoader.applicationContext.getContentResolver();
                Uri uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, cv);
                if (uri != null) {
                    java.io.OutputStream os = cr.openOutputStream(uri);
                    if (os != null) {
                        os.write(text.getBytes("UTF-8"));
                        os.close();
                    }
                    cv.clear();
                    cv.put(MediaStore.MediaColumns.IS_PENDING, 0);
                    cr.update(uri, cv, null, null);
                    return;
                }
            }
            java.io.File f = new java.io.File(ApplicationLoader.applicationContext.getExternalFilesDir(null), "meerogram_crash.txt");
            java.io.FileWriter w = new java.io.FileWriter(f, false);
            w.write(text);
            w.close();
        } catch (Throwable ignored) {
        }
    }
}
