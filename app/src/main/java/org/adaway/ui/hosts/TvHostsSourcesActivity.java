package org.adaway.ui.hosts;

import static org.adaway.ui.Animations.removeView;
import static org.adaway.ui.Animations.showView;

import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import org.adaway.R;
import org.adaway.db.entity.HostsSource;
import org.adaway.helper.ThemeHelper;
import org.adaway.model.backup.BackupExporter;
import org.adaway.model.backup.BackupImporter;
import org.adaway.util.Clipboard;

import java.io.File;

public class TvHostsSourcesActivity extends AppCompatActivity {

    /**
     * The backup file name (in the app external files directory).
     */
    private static final String BACKUP_FILE_NAME = "adaway-backup.json";
    /**
     * The sources import file name (in the app external files directory).
     */
    private static final String SOURCES_FILE_NAME = "adaway-sources.txt";

    private HostsSourcesViewModel viewModel;
    private TvHostsSourcesAdapter adapter;
    private RecyclerView sourcesList;
    private TextView emptyTextView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ThemeHelper.applyTheme(this);
        setContentView(R.layout.tv_activity_hosts_sources);

        sourcesList = findViewById(R.id.sources_list);
        emptyTextView = findViewById(R.id.empty_text_view);
        Button addButton = findViewById(R.id.btn_add);
        Button backupButton = findViewById(R.id.btn_backup);
        Button restoreButton = findViewById(R.id.btn_restore);
        Button importButton = findViewById(R.id.btn_import);

        viewModel = new ViewModelProvider(this).get(HostsSourcesViewModel.class);

        adapter = new TvHostsSourcesAdapter(this, this::onSourceClicked);
        sourcesList.setLayoutManager(new LinearLayoutManager(this));
        sourcesList.setAdapter(adapter);

        viewModel.getHostsSources().observe(this, sources -> {
            if (sources.isEmpty()) {
                showView(emptyTextView);
            } else {
                removeView(emptyTextView);
            }
            adapter.submitList(sources);
        });

        addButton.setOnClickListener(v -> showAddDialog());
        backupButton.setOnClickListener(v -> showBackupDialog());
        restoreButton.setOnClickListener(v -> showRestoreDialog());
        importButton.setOnClickListener(v -> showImportSourcesDialog());
    }

    /**
     * Resolve a file in the app external files directory (falling back to the internal files
     * directory). Android TV has no document picker, so backups use fixed, well-known paths that
     * can be reached over adb or a network share.
     *
     * @param fileName The file name.
     * @return The resolved file.
     */
    private File externalFile(String fileName) {
        File dir = getExternalFilesDir(null);
        if (dir == null) {
            dir = getFilesDir();
        }
        return new File(dir, fileName);
    }

    private void showBackupDialog() {
        File backupFile = externalFile(BACKUP_FILE_NAME);
        String[] options = {
                getString(R.string.tv_channel_clipboard),
                getString(R.string.tv_channel_file, backupFile.getAbsolutePath())
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.tv_backup_to)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        BackupExporter.exportToClipboard(this);
                    } else {
                        BackupExporter.exportToFile(this, backupFile);
                    }
                })
                .setNegativeButton(R.string.button_cancel, null)
                .show();
    }

    private void showRestoreDialog() {
        File backupFile = externalFile(BACKUP_FILE_NAME);
        String[] options = {
                getString(R.string.tv_channel_clipboard),
                getString(R.string.tv_channel_file, backupFile.getAbsolutePath())
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.tv_restore_from)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        String text = Clipboard.pasteFromClipboard(this);
                        if (text.isEmpty()) {
                            Toast.makeText(this, R.string.tv_clipboard_empty, Toast.LENGTH_SHORT).show();
                        } else {
                            BackupImporter.importFromText(this, text);
                        }
                    } else {
                        BackupImporter.importFromFile(this, backupFile);
                    }
                })
                .setNegativeButton(R.string.button_cancel, null)
                .show();
    }

    private void showImportSourcesDialog() {
        File sourcesFile = externalFile(SOURCES_FILE_NAME);
        String[] options = {
                getString(R.string.tv_channel_clipboard),
                getString(R.string.tv_channel_file, sourcesFile.getAbsolutePath())
        };
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.tv_import_sources_from)
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        String text = Clipboard.pasteFromClipboard(this);
                        if (text.isEmpty()) {
                            Toast.makeText(this, R.string.tv_clipboard_empty, Toast.LENGTH_SHORT).show();
                        } else {
                            viewModel.importSourcesFromText(text);
                        }
                    } else {
                        viewModel.importSourcesFromFile(sourcesFile);
                    }
                })
                .setNegativeButton(R.string.button_cancel, null)
                .show();
    }

    private void onSourceClicked(HostsSource source) {
        String toggleLabel = source.isEnabled()
                ? getString(R.string.hosts_source_disabled).replace("d", "e")  // "Disable"
                : getString(R.string.status_enabled);  // "Enabled" -> use as "Enable"

        // Build simpler option labels
        String enableDisableOption = source.isEnabled() ? "Disable" : "Enable";

        String[] options = {
                enableDisableOption,
                getString(R.string.checkbox_list_context_edit),
                getString(R.string.checkbox_list_context_delete)
        };

        new MaterialAlertDialogBuilder(this)
                .setTitle(source.getLabel())
                .setItems(options, (dialog, which) -> {
                    switch (which) {
                        case 0:
                            viewModel.toggleSourceEnabled(source);
                            break;
                        case 1:
                            showEditDialog(source);
                            break;
                        case 2:
                            showDeleteConfirmation(source);
                            break;
                    }
                })
                .setNegativeButton(R.string.button_cancel, null)
                .show();
    }

    private void showAddDialog() {
        View dialogView = getLayoutInflater().inflate(R.layout.tv_dialog_add_source, null);
        EditText labelEdit = dialogView.findViewById(R.id.edit_source_label);
        EditText urlEdit = dialogView.findViewById(R.id.edit_source_url);
        wirePasteButton(dialogView, urlEdit);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.hosts_add_dialog_title)
                .setView(dialogView)
                .setPositiveButton(R.string.button_save, null)
                .setNegativeButton(R.string.button_cancel, null)
                .create();

        dialog.setOnShowListener(d -> {
            Button positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positiveButton.setOnClickListener(v -> {
                String label = labelEdit.getText().toString().trim();
                String url = urlEdit.getText().toString().trim();

                if (label.isEmpty()) {
                    labelEdit.setError(getString(R.string.source_edit_label_required));
                    return;
                }
                if (!HostsSource.isValidUrl(url)) {
                    urlEdit.setError(getString(R.string.source_edit_location_invalid));
                    return;
                }

                HostsSource source = new HostsSource();
                source.setLabel(label);
                source.setUrl(url);
                source.setEnabled(true);
                viewModel.addSource(source);
                dialog.dismiss();
            });
        });

        dialog.show();
    }

    private void showEditDialog(HostsSource source) {
        View dialogView = getLayoutInflater().inflate(R.layout.tv_dialog_add_source, null);
        EditText labelEdit = dialogView.findViewById(R.id.edit_source_label);
        EditText urlEdit = dialogView.findViewById(R.id.edit_source_url);

        wirePasteButton(dialogView, urlEdit);

        labelEdit.setText(source.getLabel());
        urlEdit.setText(source.getUrl());

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.hosts_edit_dialog_title)
                .setView(dialogView)
                .setPositiveButton(R.string.button_save, null)
                .setNegativeButton(R.string.button_cancel, null)
                .create();

        dialog.setOnShowListener(d -> {
            Button positiveButton = dialog.getButton(AlertDialog.BUTTON_POSITIVE);
            positiveButton.setOnClickListener(v -> {
                String label = labelEdit.getText().toString().trim();
                String url = urlEdit.getText().toString().trim();

                if (label.isEmpty()) {
                    labelEdit.setError(getString(R.string.source_edit_label_required));
                    return;
                }
                if (!HostsSource.isValidUrl(url)) {
                    urlEdit.setError(getString(R.string.source_edit_location_invalid));
                    return;
                }

                source.setLabel(label);
                source.setUrl(url);
                viewModel.updateSource(source);
                dialog.dismiss();
            });
        });

        dialog.show();
    }

    private void wirePasteButton(View dialogView, EditText urlEdit) {
        Button pasteButton = dialogView.findViewById(R.id.btn_paste_url);
        pasteButton.setOnClickListener(v -> {
            String text = Clipboard.pasteFromClipboard(this);
            if (text.isEmpty()) {
                Toast.makeText(this, R.string.tv_clipboard_empty, Toast.LENGTH_SHORT).show();
            } else {
                urlEdit.setText(text);
                urlEdit.setSelection(text.length());
            }
        });
    }

    private void showDeleteConfirmation(HostsSource source) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(source.getLabel())
                .setMessage(source.getUrl())
                .setPositiveButton(R.string.button_yes, (dialog, which) -> viewModel.deleteSource(source))
                .setNegativeButton(R.string.button_no, null)
                .show();
    }
}
