package dev.projectreboot.pc;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.WindowInsets;
import dev.projectreboot.pc.data.Prefs;
import dev.projectreboot.pc.ui.Theme;
import dev.projectreboot.pc.ui.Ui;
import dev.projectreboot.pc.util.LocaleHelper;

public abstract class BaseActivity extends Activity {
    public Prefs prefs;
    public Theme theme;

    @Override
    protected void attachBaseContext(android.content.Context base) {
        super.attachBaseContext(LocaleHelper.wrap(base));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        theme = Theme.get(this, prefs);
        getWindow().setBackgroundDrawable(new android.graphics.drawable.ColorDrawable(theme.bg));
        getWindow().setStatusBarColor(Color.TRANSPARENT);
        getWindow().setNavigationBarColor(Color.TRANSPARENT);
        int flags = theme.dark ? 0
                : (View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        getWindow().getDecorView().setSystemUiVisibility(flags);
    }

    /** Adds status/navigation bar insets to the root view's base padding. */
    protected void applyInsets(View root) {
        final int pl = root.getPaddingLeft();
        final int pt = root.getPaddingTop();
        final int pr = root.getPaddingRight();
        final int pb = root.getPaddingBottom();
        root.setOnApplyWindowInsetsListener((v, insets) -> {
            v.setPadding(pl + insets.getSystemWindowInsetLeft(),
                    pt + insets.getSystemWindowInsetTop(),
                    pr + insets.getSystemWindowInsetRight(),
                    pb + insets.getSystemWindowInsetBottom());
            return insets;
        });
        root.requestApplyInsets();
    }

    protected void recreateWithTheme() {
        recreate();
    }

    protected int statusBarHeight() {
        int id = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return id > 0 ? getResources().getDimensionPixelSize(id) : Ui.dp(this, 24);
    }
}
