package pt.chamadafalsa;

import android.Manifest;
import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.telecom.TelecomManager;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

public class MainActivity extends Activity {

    private EditText callerInput;
    private EditText secondsInput;
    private TextView accountStatus;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("cfg", MODE_PRIVATE);
        try { CallAccount.register(this); } catch (Exception ignored) {}
        setContentView(buildUi());

        if (Build.VERSION.SDK_INT >= 33
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS,
                    Manifest.permission.READ_PHONE_STATE}, 1);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshStatus();
    }

    private View buildUi() {
        int pad = dp(20);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(pad, dp(36), pad, pad);

        TextView title = new TextView(this);
        title.setText(R.string.app_name);
        title.setTextSize(26);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        root.addView(label(getString(R.string.label_caller)));
        callerInput = new EditText(this);
        callerInput.setHint(R.string.hint_caller);
        callerInput.setSingleLine(true);
        callerInput.setText(prefs.getString("caller", ""));
        root.addView(callerInput);

        TextView tip = new TextView(this);
        tip.setText(R.string.tip_caller);
        tip.setTextSize(12);
        tip.setTextColor(Color.GRAY);
        root.addView(tip);

        root.addView(label(getString(R.string.label_seconds)));
        secondsInput = new EditText(this);
        secondsInput.setHint("10");
        secondsInput.setInputType(InputType.TYPE_CLASS_NUMBER);
        secondsInput.setText(prefs.getString("seconds", "10"));
        root.addView(secondsInput);

        Button start = new Button(this);
        start.setText(R.string.start);
        start.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startTimer(); }
        });
        root.addView(start, fullWidth(dp(16)));

        Button cancel = new Button(this);
        cancel.setText(R.string.cancel);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startService(new Intent(MainActivity.this, TimerService.class)
                        .setAction(TimerService.ACTION_CANCEL));
                toast(getString(R.string.cancelled));
            }
        });
        root.addView(cancel, fullWidth(dp(4)));

        TextView sep = label(getString(R.string.label_setup));
        root.addView(sep);

        accountStatus = new TextView(this);
        accountStatus.setTextSize(14);
        root.addView(accountStatus);

        Button enable = new Button(this);
        enable.setText(R.string.open_accounts);
        enable.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { openCallingAccounts(); }
        });
        root.addView(enable, fullWidth(dp(8)));

        Button appInfo = new Button(this);
        appInfo.setText(R.string.open_app_info);
        appInfo.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", getPackageName(), null)));
            }
        });
        root.addView(appInfo, fullWidth(dp(4)));

        TextView help = new TextView(this);
        help.setText(R.string.help);
        help.setTextSize(13);
        help.setPadding(0, dp(12), 0, 0);
        root.addView(help);

        ScrollView sv = new ScrollView(this);
        sv.addView(root);
        return sv;
    }

    private void startTimer() {
        String caller = callerInput.getText().toString().trim();
        if (caller.isEmpty()) {
            toast(getString(R.string.err_empty));
            return;
        }
        int secs;
        try {
            secs = Integer.parseInt(secondsInput.getText().toString().trim());
        } catch (NumberFormatException e) {
            secs = 0;
        }
        if (secs < 0) secs = 0;
        if (secs > 86400) secs = 86400;

        Boolean enabled = CallAccount.isEnabled(this);
        if (Boolean.FALSE.equals(enabled)) {
            toast(getString(R.string.err_account));
            openCallingAccounts();
            return;
        }

        prefs.edit().putString("caller", caller).putString("seconds", String.valueOf(secs)).apply();

        Intent i = new Intent(this, TimerService.class)
                .setAction(TimerService.ACTION_START)
                .putExtra(TimerService.EXTRA_CALLER, caller)
                .putExtra(TimerService.EXTRA_SECONDS, secs);
        startForegroundService(i);
        toast(getString(R.string.scheduled, secs));
        if (secs >= 3) moveTaskToBack(true);
    }

    private void openCallingAccounts() {
        try {
            startActivity(new Intent(TelecomManager.ACTION_CHANGE_PHONE_ACCOUNTS));
            return;
        } catch (ActivityNotFoundException | SecurityException ignored) {}
        try {
            Intent i = new Intent();
            i.setClassName("com.android.phone", "com.android.phone.settings.PhoneAccountSettingsActivity");
            startActivity(i);
            return;
        } catch (ActivityNotFoundException | SecurityException ignored) {}
        toast(getString(R.string.err_no_accounts_screen));
    }

    private void refreshStatus() {
        Boolean enabled = CallAccount.isEnabled(this);
        if (Boolean.TRUE.equals(enabled)) {
            accountStatus.setText(R.string.status_on);
            accountStatus.setTextColor(Color.rgb(0, 140, 60));
        } else if (Boolean.FALSE.equals(enabled)) {
            accountStatus.setText(R.string.status_off);
            accountStatus.setTextColor(Color.rgb(200, 30, 30));
        } else {
            accountStatus.setText(R.string.status_unknown);
            accountStatus.setTextColor(Color.DKGRAY);
        }
    }

    private TextView label(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(15);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(20), 0, dp(4));
        return t;
    }

    private LinearLayout.LayoutParams fullWidth(int top) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = top;
        lp.gravity = Gravity.CENTER_HORIZONTAL;
        return lp;
    }

    private int dp(int v) {
        return Math.round(v * getResources().getDisplayMetrics().density);
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }
}
