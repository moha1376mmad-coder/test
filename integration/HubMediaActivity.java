package me.aap.fermata.auto;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.MediaController;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

/** Original lightweight local-file and user-supplied stream player. No bundled streams or media. */
public final class HubMediaActivity extends Activity {
    static final String CHOOSE_MEDIA = "ir.autolink.action.CHOOSE_MEDIA";
    static final String STREAM_MEDIA = "ir.autolink.action.STREAM_MEDIA";
    private static final int PICK_MEDIA = 700;
    private static final int BG = Color.rgb(11,16,24);
    private static final int CYAN = Color.rgb(113,214,223);
    private static final int TEXT = Color.rgb(243,247,251);
    private VideoView player;
    private TextView status;
    private Uri selected;
    private int resumePosition = 0;
    private boolean userRequestedPlay = false;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(12), dp(8), dp(12), dp(8));
        root.setBackgroundColor(BG);
        root.setLayoutDirection(View.LAYOUT_DIRECTION_RTL);

        LinearLayout buttons = new LinearLayout(this);
        Button back = button("لانچر");
        back.setOnClickListener(v -> finish());
        Button file = button("انتخاب فایل");
        file.setOnClickListener(v -> chooseMedia());
        Button link = button("لینک پخش");
        link.setOnClickListener(v -> askStreamUrl());
        buttons.addView(back, new LinearLayout.LayoutParams(0, dp(48), 1));
        buttons.addView(file, new LinearLayout.LayoutParams(0, dp(48), 1));
        buttons.addView(link, new LinearLayout.LayoutParams(0, dp(48), 1));
        root.addView(buttons);

        status = new TextView(this);
        status.setTextColor(CYAN);
        status.setTextSize(14);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, dp(8), 0, dp(8));
        status.setText("یک فایل یا لینک مستقیم ویدیو/صدا انتخاب کن • فقط هنگام توقف");
        root.addView(status, new LinearLayout.LayoutParams(-1, -2));

        FrameLayout screen = new FrameLayout(this);
        screen.setBackgroundColor(Color.BLACK);
        player = new VideoView(this);
        FrameLayout.LayoutParams vp = new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER);
        screen.addView(player, vp);
        root.addView(screen, new LinearLayout.LayoutParams(-1, 0, 1));

        MediaController controls = new MediaController(this);
        controls.setAnchorView(player);
        player.setMediaController(controls);
        player.setOnPreparedListener(mp -> {
            status.setText("پخش آماده است");
            if (resumePosition > 0) { player.seekTo(resumePosition); resumePosition = 0; }
            if (userRequestedPlay) { player.start(); status.setText("در حال پخش"); }
            controls.show(3000);
        });
        player.setOnCompletionListener(mp -> { userRequestedPlay = false; status.setText("پخش پایان یافت"); });
        player.setOnErrorListener((mp, what, extra) -> {
            userRequestedPlay = false;
            status.setText("پخش این فایل یا لینک ممکن نیست؛ قالب یا اتصال را بررسی کن.");
            Toast.makeText(this, "خطای پخش رسانه", Toast.LENGTH_LONG).show();
            return true;
        });
        setContentView(root);

        if (state != null && state.getString("uri") != null) {
            selected = Uri.parse(state.getString("uri"));
            resumePosition = state.getInt("position", 0);
            prepare(selected, false);
        } else if (CHOOSE_MEDIA.equals(getIntent().getAction())) root.post(this::chooseMedia);
        else if (STREAM_MEDIA.equals(getIntent().getAction())) root.post(this::askStreamUrl);
    }

    private int dp(int p) { return Math.round(p * getResources().getDisplayMetrics().density); }
    private Button button(String title) {
        Button b = new Button(this);
        b.setText(title); b.setAllCaps(false); b.setTextColor(TEXT);
        return b;
    }

    static Uri validNetworkUri(String raw) {
        if (raw == null) return null;
        Uri u = Uri.parse(raw.trim());
        String scheme = u.getScheme();
        if (("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme))
                && u.getHost() != null && !u.getHost().isEmpty() && u.getUserInfo() == null) return u;
        return null;
    }

    private void chooseMedia() {
        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);
        i.setType("*/*");
        i.putExtra(Intent.EXTRA_MIME_TYPES, new String[]{"audio/*", "video/*"});
        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try { startActivityForResult(i, PICK_MEDIA); }
        catch (ActivityNotFoundException error) { status.setText("فایل‌منیجر گوشی در دسترس نیست"); }
    }

    private void askStreamUrl() {
        EditText input = new EditText(this);
        input.setSingleLine(true);
        input.setTextDirection(View.TEXT_DIRECTION_LTR);
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        input.setHint("https://");
        input.setText(getPreferences(MODE_PRIVATE).getString("last_stream", ""));
        new AlertDialog.Builder(this).setTitle("پخش مستقیم لینک")
                .setMessage("لینک مستقیم فایل رسانه یا استریم سازگار را وارد کن. هیچ کانال یا محتوای پیش‌فرضی اضافه نشده است.")
                .setView(input)
                .setNegativeButton("انصراف", null)
                .setPositiveButton("پخش", (d, w) -> {
                    Uri u = validNetworkUri(input.getText().toString());
                    if (u == null) { status.setText("نشانی معتبر HTTP یا HTTPS وارد کن"); return; }
                    getPreferences(MODE_PRIVATE).edit().putString("last_stream", u.toString()).apply();
                    prepare(u, true);
                }).show();
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == PICK_MEDIA && result == RESULT_OK && data != null && data.getData() != null) {
            Uri u = data.getData();
            if ("content".equals(u.getScheme())) prepare(u, true);
            else status.setText("فایل باید از فایل‌منیجر گوشی انتخاب شود");
        }
    }

    private void prepare(Uri u, boolean play) {
        selected = u;
        userRequestedPlay = play;
        status.setText("در حال آماده‌سازی رسانه…");
        try {
            player.stopPlayback();
            player.setVideoURI(u);
        } catch (RuntimeException e) {
            userRequestedPlay = false;
            status.setText("دسترسی به رسانه یا پخش آن ممکن نیست");
        }
    }

    @Override protected void onPause() {
        if (player != null && player.isPlaying()) player.pause();
        userRequestedPlay = false;
        super.onPause();
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        if (selected != null) out.putString("uri", selected.toString());
        if (player != null) out.putInt("position", player.getCurrentPosition());
    }
    @Override protected void onDestroy() {
        if (player != null) player.stopPlayback();
        super.onDestroy();
    }
}
