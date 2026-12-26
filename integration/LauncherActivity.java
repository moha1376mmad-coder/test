package me.aap.fermata.auto;

import androidx.appcompat.app.AppCompatActivity;
import android.content.res.Configuration;
import android.content.pm.ActivityInfo;
import android.view.WindowManager;
import me.aap.fermata.FermataApplication;
import me.aap.fermata.ui.activity.MainActivity;
import me.aap.fermata.ui.activity.MainActivityDelegate;

import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.net.Uri;
import android.app.AlertDialog;
import android.text.InputType;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.text.Collator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** AutoLink custom launcher for the GPL-3.0 Fermata projection engine, based on v2.0.3. */
public final class LauncherActivity extends AppCompatActivity {
    public static final String INTENT_EXTRA_MODE = "fermata.mirror.mode";
    private static LauncherActivity activeInstance;
    static LauncherActivity getActiveInstance() { return activeInstance; }
    private void setMirroringOrientation() {
        if (FermataApplication.get().getMirroringMode() != 0) {
            setRequestedOrientation(FermataApplication.get().isMirroringLandscape()
                    ? ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    : ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT);
        }
    }
    private static final int BG = Color.rgb(11, 16, 24);
    private static final int SURFACE = Color.rgb(22, 31, 44);
    private static final int EDGE = Color.rgb(43, 56, 73);
    private static final int TEXT = Color.rgb(243, 247, 251);
    private static final int MUTED = Color.rgb(167, 182, 199);
    private static final int CYAN = Color.rgb(113, 214, 223);

    private final List<AppEntry> installed = new ArrayList<>();
    private final List<AppEntry> visible = new ArrayList<>();
    private final Set<String> favorites = new HashSet<>();
    private SharedPreferences prefs;
    private GridView grid;
    private EditText search;
    private TextView count;
    private TextView empty;
    private Button allButton, favoriteButton;
    private AppAdapter adapter;
    private boolean favoritesOnly = false;

    private static final class AppEntry {
        final String title, id, packageName;
        final ComponentName component;
        final Drawable icon;
        AppEntry(String title, ComponentName component, Drawable icon) {
            this.title = title;
            this.component = component;
            this.id = component.flattenToString();
            this.packageName = component.getPackageName();
            this.icon = icon;
        }
    }

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (MainActivityDelegate.INTENT_ACTION_FINISH.equals(getIntent().getAction())) { finish(); return; }
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setMirroringOrientation();
        prefs = getSharedPreferences("launcher", MODE_PRIVATE);
        favorites.addAll(prefs.getStringSet("favorites", new HashSet<>()));
        favoritesOnly = state != null && state.getBoolean("favoritesOnly");
        buildUi();
        if (state != null) search.setText(state.getString("search", ""));
    }

    @Override public void onResume() {
        super.onResume();
        if (isFinishing() || search == null) return;
        activeInstance = this;
        setMirroringOrientation();
        loadApps();
        filterApps();
    }

    @Override protected void onPause() {
        if (activeInstance == this) activeInstance = null;
        super.onPause();
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (MainActivityDelegate.INTENT_ACTION_FINISH.equals(intent.getAction())) finish();
    }

    @Override public void onConfigurationChanged(Configuration cfg) {
        super.onConfigurationChanged(cfg);
        if (search == null || isFinishing()) return;
        String q = search.getText().toString();
        buildUi();
        search.setText(q);
        filterApps();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("favoritesOnly", favoritesOnly);
        out.putString("search", search == null ? "" : search.getText().toString());
    }

    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }

    private GradientDrawable panel(int fill, int stroke, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(fill);
        d.setCornerRadius(dp(radius));
        if (stroke != 0) d.setStroke(dp(1), stroke);
        return d;
    }

    private TextView label(String text, int size, int color, boolean bold) {
        TextView v = new TextView(this);
        v.setText(text); v.setTextColor(color); v.setTextSize(size);
        if (bold) v.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return v;
    }

    private Button pill(String text) {
        Button b = new Button(this);
        b.setAllCaps(false); b.setText(text); b.setTextSize(14);
        b.setMinHeight(dp(48)); b.setMinimumHeight(dp(48));
        b.setPadding(dp(14), dp(8), dp(14), dp(8));
        b.setTextColor(TEXT); b.setBackground(panel(SURFACE, EDGE, 13));
        return b;
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        root.setPadding(dp(18), dp(12), dp(18), dp(12)); root.setBackgroundColor(BG);

        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.setOrientation(LinearLayout.HORIZONTAL);
        TextView logo = label("AutoLink Hub", 23, TEXT, true);
        logo.setTextDirection(View.TEXT_DIRECTION_LTR);
        titleRow.addView(logo, new LinearLayout.LayoutParams(0, dp(48), 1));
        Button home = pill("راهنما");
        home.setOnClickListener(v -> new AlertDialog.Builder(this).setTitle("راهنمای اتصال")
                .setMessage("در زمان توقف خودرو، USB را وصل کن و AutoLink Mirror را در Android Auto باز کن. دسترسی ضبط صفحه باید با رضایت تو فعال شود؛ برای کنترل لمس نیز ممکن است دسترسی Accessibility لازم باشد. اگر برنامه در منوی Android Auto دیده نشد، سازگاری نسخه باید بررسی شود.")
                .setPositiveButton("متوجه شدم", null).show());
        titleRow.addView(home, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48)));
        Button stop = pill("توقف میرور");
        stop.setOnClickListener(v -> { MirrorDisplay.close(); finish(); });
        LinearLayout.LayoutParams stopLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, dp(48));
        stopLp.setMarginStart(dp(6));
        titleRow.addView(stop, stopLp);
        root.addView(titleRow);

        TextView status = label("داشبورد رسانه و برنامه‌ها • میرور داخلی • فقط هنگام توقف", 12, MUTED, false);
        status.setPadding(0, dp(6), 0, dp(14));
        root.addView(status);

        // Independent dashboard actions; do not reproduce OSHub's proprietary UI.
        String[] labels = {"پلیر کامل", "فایل ویدیو یا صدا", "پخش لینک", "مرور وب"};
        Runnable[] actions = {
            () -> openFullPlayer(),
            () -> openHubMedia(HubMediaActivity.CHOOSE_MEDIA),
            () -> openHubMedia(HubMediaActivity.STREAM_MEDIA),
            () -> showWebHub()
        };
        boolean wide = getResources().getConfiguration().screenWidthDp >= 620;
        int columns = wide ? 4 : 2;
        for (int start = 0; start < labels.length; start += columns) {
            LinearLayout quick = new LinearLayout(this);
            quick.setOrientation(LinearLayout.HORIZONTAL);
            for (int i = start; i < Math.min(start + columns, labels.length); i++) {
                Button b = pill(labels[i]);
                b.setContentDescription(labels[i]);
                final Runnable action = actions[i];
                b.setOnClickListener(v -> action.run());
                b.setTextColor(CYAN);
                LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(0, dp(48), 1);
                if (i > start) p.setMarginStart(dp(8));
                quick.addView(b, p);
            }
            LinearLayout.LayoutParams qp = new LinearLayout.LayoutParams(-1, dp(48));
            qp.bottomMargin = dp(8);
            root.addView(quick, qp);
        }

        LinearLayout filters = new LinearLayout(this);
        filters.setOrientation(LinearLayout.HORIZONTAL); filters.setGravity(Gravity.CENTER_VERTICAL);
        allButton = pill("همه"); favoriteButton = pill("علاقه‌مندی‌ها");
        allButton.setOnClickListener(v -> { favoritesOnly = false; filterApps(); });
        favoriteButton.setOnClickListener(v -> { favoritesOnly = true; filterApps(); });
        filters.addView(allButton, new LinearLayout.LayoutParams(0, dp(48), 1));
        LinearLayout.LayoutParams favParams = new LinearLayout.LayoutParams(0, dp(48), 1);
        favParams.setMarginStart(dp(8)); filters.addView(favoriteButton, favParams);
        search = new EditText(this);
        search.setSingleLine(); search.setTextColor(TEXT); search.setHintTextColor(MUTED);
        search.setHint("جستجوی برنامه..."); search.setTextSize(15);
        search.setPadding(dp(14), 0, dp(14), 0);
        search.setBackground(panel(SURFACE, EDGE, 13));
        if (getResources().getConfiguration().screenWidthDp >= 620) {
            LinearLayout controls = new LinearLayout(this);
            controls.setOrientation(LinearLayout.HORIZONTAL);
            controls.addView(filters, new LinearLayout.LayoutParams(0, dp(48), 1));
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, dp(48), 1);
            sp.setMarginStart(dp(10)); controls.addView(search, sp);
            root.addView(controls);
        } else {
            root.addView(filters);
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, dp(48));
            sp.topMargin = dp(10); root.addView(search, sp);
        }
        search.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            public void onTextChanged(CharSequence s, int start, int before, int count) { filterApps(); }
            public void afterTextChanged(Editable s) {}
        });

        count = label("", 13, CYAN, false); count.setPadding(dp(2), dp(10), dp(2), dp(5));
        root.addView(count);

        FrameLayout content = new FrameLayout(this);
        grid = new GridView(this);
        grid.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);
        grid.setNumColumns(GridView.AUTO_FIT); grid.setColumnWidth(dp(126));
        grid.setHorizontalSpacing(dp(9)); grid.setVerticalSpacing(dp(9));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH); grid.setClipToPadding(false);
        grid.setPadding(0, dp(2), 0, dp(10));
        grid.setSelector(android.R.color.transparent);
        content.addView(grid, new FrameLayout.LayoutParams(-1, -1));

        empty = label("برنامه‌ای پیدا نشد", 17, MUTED, false);
        empty.setGravity(Gravity.CENTER);
        content.addView(empty, new FrameLayout.LayoutParams(-1, -1));
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
        adapter = new AppAdapter(); grid.setAdapter(adapter);
        grid.setOnItemClickListener((parent, view, pos, id) -> launch(visible.get(pos)));
        grid.setOnItemLongClickListener((parent, view, pos, id) -> {
            AppEntry e = visible.get(pos);
            boolean added;
            if (favorites.contains(e.id)) { favorites.remove(e.id); added = false; }
            else { favorites.add(e.id); added = true; }
            prefs.edit().putStringSet("favorites", new HashSet<>(favorites)).apply();
            filterApps();
            Toast.makeText(this, added ? "به علاقه‌مندی‌ها اضافه شد" : "از علاقه‌مندی‌ها حذف شد", Toast.LENGTH_SHORT).show();
            return true;
        });

        TextView foot = label("لمس طولانی: افزودن یا حذف از علاقه‌مندی‌ها  •  فقط هنگام توقف خودرو", 12, MUTED, false);
        root.addView(foot);
        root.setFocusableInTouchMode(true);
        setContentView(root); root.requestFocus();
    }

    private void openFullPlayer() {
        try { startActivity(new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)); }
        catch (ActivityNotFoundException e) { Toast.makeText(this, "پلیر در دسترس نیست", Toast.LENGTH_SHORT).show(); }
    }

    private void openHubMedia(String action) {
        Intent intent = new Intent(this, HubMediaActivity.class).setAction(action);
        startActivity(intent);
    }

    private void showWebHub() {
        EditText url = new EditText(this);
        url.setSingleLine(true);
        url.setTextDirection(View.TEXT_DIRECTION_LTR);
        url.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        url.setHint("https://");
        url.setText(prefs.getString("last_web_url", "https://"));
        new AlertDialog.Builder(this).setTitle("مرور وب در حالت توقف")
                .setMessage("نشانی سایت دلخواه را وارد کن؛ در مرورگر گوشی باز می‌شود.")
                .setView(url)
                .setNegativeButton("انصراف", null)
                .setPositiveButton("باز کردن", (dialog, which) -> {
                    Uri uri = HubMediaActivity.validNetworkUri(url.getText().toString());
                    if (uri == null) {
                        Toast.makeText(this, "نشانی معتبر HTTP یا HTTPS وارد کن", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    prefs.edit().putString("last_web_url", uri.toString()).apply();
                    try { startActivity(new Intent(Intent.ACTION_VIEW, uri)); MirrorDisplay.disableAccelRotation(); }
                    catch (ActivityNotFoundException e) { Toast.makeText(this, "مرورگر روی گوشی پیدا نشد", Toast.LENGTH_SHORT).show(); }
                }).show();
    }

    private void loadApps() {
        PackageManager pm = getPackageManager();
        Intent main = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        installed.clear();
        Set<String> seen = new HashSet<>();
        for (ResolveInfo info : pm.queryIntentActivities(main, 0)) {
            if (info.activityInfo == null || getPackageName().equals(info.activityInfo.packageName)) continue;
            ComponentName component = new ComponentName(info.activityInfo.packageName, info.activityInfo.name);
            if (!seen.add(component.flattenToString())) continue;
            CharSequence title = info.loadLabel(pm);
            installed.add(new AppEntry(title == null ? component.getPackageName() : title.toString(),
                    component, info.loadIcon(pm)));
        }
        Collator collator = Collator.getInstance(Locale.getDefault());
        installed.sort((a, b) -> collator.compare(a.title, b.title));
    }

    private void filterApps() {
        if (adapter == null || search == null) return;
        String q = search.getText().toString().trim().toLowerCase(Locale.ROOT);
        visible.clear();
        for (AppEntry app : installed) {
            if (favoritesOnly && !favorites.contains(app.id)) continue;
            if (!q.isEmpty() && !app.title.toLowerCase(Locale.ROOT).contains(q) &&
                    !app.packageName.toLowerCase(Locale.ROOT).contains(q)) continue;
            visible.add(app);
        }
        count.setText(visible.size() + " برنامه");
        empty.setText(favoritesOnly && q.isEmpty() ? "برنامه دلخواهت را با لمس طولانی اضافه کن" : "برنامه‌ای پیدا نشد");
        empty.setVisibility(visible.isEmpty() ? View.VISIBLE : View.GONE);
        grid.setVisibility(visible.isEmpty() ? View.GONE : View.VISIBLE);
        allButton.setBackground(panel(favoritesOnly ? SURFACE : CYAN, favoritesOnly ? EDGE : 0, 13));
        favoriteButton.setBackground(panel(favoritesOnly ? CYAN : SURFACE, favoritesOnly ? 0 : EDGE, 13));
        allButton.setTextColor(favoritesOnly ? TEXT : BG);
        favoriteButton.setTextColor(favoritesOnly ? BG : TEXT);
        adapter.notifyDataSetChanged();
    }

    private void launch(AppEntry app) {
        InputMethodManager keyboard = getSystemService(InputMethodManager.class);
        if (keyboard != null) keyboard.hideSoftInputFromWindow(search.getWindowToken(), 0);
        Intent open = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
                .setComponent(app.component).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
        open.putExtra(INTENT_EXTRA_MODE, FermataApplication.get().getMirroringMode());
        try { startActivity(open); MirrorDisplay.disableAccelRotation(); }
        catch (ActivityNotFoundException | SecurityException error) {
            Toast.makeText(this, "باز کردن این برنامه امکان‌پذیر نیست", Toast.LENGTH_SHORT).show();
            loadApps(); filterApps();
        }
    }

    private final class AppAdapter extends BaseAdapter {
        public int getCount() { return visible.size(); }
        public Object getItem(int position) { return visible.get(position); }
        public long getItemId(int position) { return position; }

        @Override public View getView(int position, View reusable, ViewGroup parent) {
            AppEntry item = visible.get(position);
            boolean favorite = favorites.contains(item.id);
            FrameLayout tile = new FrameLayout(LauncherActivity.this);
            tile.setBackground(panel(SURFACE, favorite ? CYAN : EDGE, 15));
            tile.setLayoutParams(new android.widget.AbsListView.LayoutParams(-1, dp(114)));
            tile.setContentDescription(item.title + (favorite ? "، علاقه‌مندی" : ""));
            LinearLayout inside = new LinearLayout(LauncherActivity.this);
            inside.setOrientation(LinearLayout.VERTICAL); inside.setGravity(Gravity.CENTER);
            inside.setPadding(dp(6), dp(8), dp(6), dp(7));
            ImageView icon = new ImageView(LauncherActivity.this);
            icon.setImageDrawable(item.icon); icon.setScaleType(ImageView.ScaleType.FIT_CENTER);
            inside.addView(icon, new LinearLayout.LayoutParams(dp(44), dp(44)));
            TextView name = label(item.title, 13, TEXT, true);
            name.setGravity(Gravity.CENTER); name.setMaxLines(2);
            name.setEllipsize(android.text.TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
            lp.topMargin = dp(8); inside.addView(name, lp);
            tile.addView(inside, new FrameLayout.LayoutParams(-1, -1));
            if (favorite) {
                TextView star = label("★", 14, CYAN, true);
                FrameLayout.LayoutParams starParams = new FrameLayout.LayoutParams(dp(24), dp(24), Gravity.TOP | Gravity.END);
                star.setGravity(Gravity.CENTER); tile.addView(star, starParams);
            }
            return tile;
        }
    }
}
