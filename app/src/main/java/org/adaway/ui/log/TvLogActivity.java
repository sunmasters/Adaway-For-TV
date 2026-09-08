package org.adaway.ui.log;

import static org.adaway.ui.Animations.removeView;
import static org.adaway.ui.Animations.showView;
import static java.lang.Boolean.TRUE;

import android.os.Bundle;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.ArrayList;
import java.util.List;

import org.adaway.R;
import org.adaway.db.entity.ListType;
import org.adaway.helper.ThemeHelper;
import org.adaway.util.Clipboard;

public class TvLogActivity extends AppCompatActivity {

    private LogViewModel mViewModel;
    private TvLogAdapter adapter;
    private RecyclerView logList;
    private View emptyTextView;
    private Button refreshButton;
    private Button toggleRecordingButton;
    private Button clearButton;
    private View recordingDot;
    private TextView statTotal;
    private TextView statBlocked;
    private TextView statAllowed;

    private boolean vpnIsActive = false;
    private boolean vpnStatusInitialized = false;
    private boolean isRecordingLogs = false;

    private final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable updateRunnable = new Runnable() {
        @Override
        public void run() {
            if (mViewModel != null) {
                // The isRecordingLogs field is updated by the observer, so we use it directly here.
                if (isRecordingLogs) {
                    mViewModel.updateLogs();
                }
            }
            handler.postDelayed(this, 1000);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ThemeHelper.applyTheme(this);
        setContentView(R.layout.tv_activity_log);

        logList = findViewById(R.id.log_list);
        emptyTextView = findViewById(R.id.empty_text_view);
        refreshButton = findViewById(R.id.btn_refresh);
        toggleRecordingButton = findViewById(R.id.btn_toggle_recording);
        clearButton = findViewById(R.id.btn_clear);
        recordingDot = findViewById(R.id.iv_rec_dot);
        statTotal = findViewById(R.id.tv_stat_total);
        statBlocked = findViewById(R.id.tv_stat_blocked);
        statAllowed = findViewById(R.id.tv_stat_allowed);

        mViewModel = new ViewModelProvider(this).get(LogViewModel.class);

        adapter = new TvLogAdapter(this, this::onLogItemClicked);
        logList.setLayoutManager(new LinearLayoutManager(this));
        logList.setAdapter(adapter);

        mViewModel.getLogs().observe(this, logEntries -> {
            if (logEntries.isEmpty()) {
                showView(emptyTextView);
            } else {
                removeView(emptyTextView);
            }
            updateStats(logEntries);
            adapter.submitList(logEntries);
        });

        mViewModel.isRecording().observe(this, recording -> {
            isRecordingLogs = recording;
            // If VPN becomes inactive while recording, stop recording.
            if (vpnStatusInitialized && !vpnIsActive && isRecordingLogs) {
                mViewModel.toggleRecording(); // This will set isRecordingLogs to false
            }
            updateToggleRecordingButtonState();
            if (isRecordingLogs) {
                mViewModel.updateLogs();
            }
        });

        mViewModel.getVpnStatus().observe(this, vpnActive -> {
            vpnIsActive = vpnActive;
            vpnStatusInitialized = true;
            // If VPN becomes inactive while recording, stop recording.
            if (!vpnIsActive && isRecordingLogs) {
                mViewModel.toggleRecording(); // This will set isRecordingLogs to false
            }
            updateToggleRecordingButtonState();
        });

        refreshButton.setOnClickListener(v -> mViewModel.updateLogs());
        toggleRecordingButton.setOnClickListener(v -> mViewModel.toggleRecording());
        clearButton.setOnClickListener(v -> mViewModel.clearLogs());
    }

    private void updateToggleRecordingButtonState() {
        if (!vpnIsActive) {
            toggleRecordingButton.setEnabled(false);
            toggleRecordingButton.setText(getString(R.string.log_start_recording_vpn_inactive));
        } else {
            toggleRecordingButton.setEnabled(true);
            toggleRecordingButton.setText(isRecordingLogs ? getString(R.string.log_stop_recording) : getString(R.string.log_start_recording_button));
        }
        updateRecordingIndicator();
    }

    private void updateRecordingIndicator() {
        boolean recording = vpnIsActive && isRecordingLogs;
        if (recording) {
            if (recordingDot.getVisibility() != View.VISIBLE) {
                recordingDot.setVisibility(View.VISIBLE);
                AlphaAnimation pulse = new AlphaAnimation(1f, 0.2f);
                pulse.setDuration(600);
                pulse.setRepeatMode(Animation.REVERSE);
                pulse.setRepeatCount(Animation.INFINITE);
                recordingDot.startAnimation(pulse);
            }
        } else {
            recordingDot.clearAnimation();
            recordingDot.setVisibility(View.GONE);
        }
    }

    private void updateStats(List<LogEntry> logEntries) {
        int blocked = 0;
        int allowed = 0;
        for (LogEntry entry : logEntries) {
            ListType type = entry.getType();
            if (type == ListType.BLOCKED) {
                blocked++;
            } else if (type == ListType.ALLOWED) {
                allowed++;
            }
        }
        statTotal.setText(String.valueOf(logEntries.size()));
        statBlocked.setText(String.valueOf(blocked));
        statAllowed.setText(String.valueOf(allowed));
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        mViewModel.updateLogs();
        handler.postDelayed(updateRunnable, 1000);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(updateRunnable);
    }

    private void onLogItemClicked(LogEntry entry) {
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        builder.setTitle(entry.getHost());

        String[] options = {
            "Add to Allowed",
            "Add to Blocked",
            "Copy Hostname"
        };

        ListType type = entry.getType();

        // Adjust options based on current status
        if (type == ListType.ALLOWED) {
             options[0] = "Remove from Allowed";
        } else if (type == ListType.BLOCKED) {
             options[1] = "Remove from Blocked";
        }

        builder.setItems(options, (dialog, which) -> {
            switch (which) {
                case 0: // Allowed
                    if (type == ListType.ALLOWED) {
                        mViewModel.removeListItem(entry.getHost());
                    } else {
                        showWildcardDialog(entry.getHost(), ListType.ALLOWED);
                    }
                    break;
                case 1: // Blocked
                    if (type == ListType.BLOCKED) {
                         mViewModel.removeListItem(entry.getHost());
                    } else {
                        showWildcardDialog(entry.getHost(), ListType.BLOCKED);
                    }
                    break;
                case 2: // Copy
                    Clipboard.copyHostToClipboard(this, entry.getHost());
                    break;
            }
        });

        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    private void showWildcardDialog(String hostName, ListType type) {
        List<String> wildcardOptions = getWildcardOptions(hostName);
        if (wildcardOptions.isEmpty()) {
            mViewModel.addListItem(hostName, type, null);
            return;
        }
        String title = type == ListType.BLOCKED ? "Block hostname" : "Allow hostname";
        String[] items = new String[1 + wildcardOptions.size()];
        items[0] = hostName;
        for (int i = 0; i < wildcardOptions.size(); i++) {
            items[i + 1] = wildcardOptions.get(i);
        }
        new MaterialAlertDialogBuilder(this)
                .setTitle(title)
                .setItems(items, (dialog, which) -> {
                    mViewModel.addListItem(items[which], type, null);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private static List<String> getWildcardOptions(String hostname) {
        List<String> options = new ArrayList<>();
        int dotIndex = hostname.indexOf('.');
        while (dotIndex != -1) {
            String wildcard = "*" + hostname.substring(dotIndex);
            // Count dots - need at least 2 to prevent overly broad wildcards
            int dotCount = 0;
            for (int i = 0; i < wildcard.length(); i++) {
                if (wildcard.charAt(i) == '.') {
                    dotCount++;
                }
            }
            if (dotCount >= 2) {
                options.add(wildcard);
            }
            dotIndex = hostname.indexOf('.', dotIndex + 1);
        }
        return options;
    }
}
