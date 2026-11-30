package bd.com.ADRENALIN.util;

import android.app.Activity;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.FrameLayout;

import androidx.core.graphics.Insets;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import bd.com.ADRENALIN.R;

/**
 * Since the app targets Android 16, Android 15 and later lay every screen out under the status bar and the
 * navigation bar and ignore the colours of the bars. {@link #fitScreen} puts the screens back between the
 * bars and paints the bars as before; earlier versions of Android do all of this by themselves.
 */
public final class SystemBars {

    private SystemBars() {
    }

    /**
     * Android 15+: the page ends where the status bar, the navigation bar and (unless the screen pans for it)
     * the keyboard begin, and strips in the colours of the theme stand in for the bars.
     */
    public static void fitScreen(Activity activity) {
        if (Build.VERSION.SDK_INT < 35) return;
        final Window window = activity.getWindow();
        ViewGroup decor = (ViewGroup) window.getDecorView();
        View content = decor.findViewById(android.R.id.content);
        if (content == null) return;
        ViewCompat.setOnApplyWindowInsetsListener(content, new OnApplyWindowInsetsListener() {
            @Override
            public WindowInsetsCompat onApplyWindowInsets(View v, WindowInsetsCompat insets) {
                Insets bars = insets.getInsets(BARS);
                int bottom = bars.bottom;
                int adjust = window.getAttributes().softInputMode & WindowManager.LayoutParams.SOFT_INPUT_MASK_ADJUST;
                if (adjust != WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN
                        && adjust != WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING) {
                    bottom = Math.max(bottom, insets.getInsets(WindowInsetsCompat.Type.ime()).bottom);
                }
                v.setPadding(bars.left, bars.top, bars.right, bottom);
                return WindowInsetsCompat.CONSUMED;
            }
        });
        addStrip(activity, decor, themeColor(activity, R.attr.colorPrimaryDark, Color.BLACK), true);
        addStrip(activity, decor, themeColor(activity, android.R.attr.navigationBarColor, Color.BLACK), false);
    }

    private static final int BARS = WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout();

    /** A strip as high as the status bar (top) or the navigation bar. */
    private static void addStrip(Activity activity, ViewGroup decor, int color, final boolean top) {
        View strip = new View(activity);
        strip.setBackgroundColor(color);
        strip.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        final FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, top ? Gravity.TOP : Gravity.BOTTOM);
        decor.addView(strip, params);
        ViewCompat.setOnApplyWindowInsetsListener(strip, new OnApplyWindowInsetsListener() {
            @Override
            public WindowInsetsCompat onApplyWindowInsets(View v, WindowInsetsCompat insets) {
                Insets bars = insets.getInsets(BARS);
                int height = top ? bars.top : bars.bottom;
                if (params.height != height) {
                    params.height = height;
                    v.setLayoutParams(params);
                }
                return insets;
            }
        });
    }

    private static int themeColor(Activity activity, int attr, int fallback) {
        TypedArray values = activity.getTheme().obtainStyledAttributes(new int[]{attr});
        try {
            return values.getColor(0, fallback);
        } finally {
            values.recycle();
        }
    }
}
