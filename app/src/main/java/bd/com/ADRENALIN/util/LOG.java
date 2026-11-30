package bd.com.ADRENALIN.util;

import android.content.Context;
import android.provider.Settings;

import bd.com.ADRENALIN.BuildConfig;
import bd.com.ADRENALIN.network.ApiCallback;
import bd.com.ADRENALIN.network.RetrofitClient;
import bd.com.ADRENALIN.pojo.ResponseJson;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/**
 * Created by mahfuz on 7/5/17.
 */

public class LOG {

    private static boolean isDebugMode() {
        return BuildConfig.DEBUG;
    }

    // Release builds log nothing; String.valueOf because Log throws on a null message (e.getMessage() is often null)
    public static void i(String tag, String string) {
        if (isDebugMode()) android.util.Log.i(tag, String.valueOf(string));
    }

    public static void e(String tag, String string) {
        if (isDebugMode()) android.util.Log.e(tag, String.valueOf(string));
    }

    public static void d(String tag, String string) {
        if (isDebugMode()) android.util.Log.d(tag, String.valueOf(string));
    }

    public static void v(String tag, String string) {
        if (isDebugMode()) android.util.Log.v(tag, String.valueOf(string));
    }

    public static void w(String tag, String string) {
        if (isDebugMode()) android.util.Log.w(tag, String.valueOf(string));
    }
}