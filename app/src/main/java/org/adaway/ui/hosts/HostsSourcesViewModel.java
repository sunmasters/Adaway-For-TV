package org.adaway.ui.hosts;

import android.app.Application;
import android.net.Uri;
import android.widget.Toast;

// android.net.Uri is used by labelFromUrl(String)

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import org.adaway.R;
import org.adaway.db.AppDatabase;
import org.adaway.db.dao.HostsSourceDao;
import org.adaway.db.entity.HostsSource;
import org.adaway.util.AppExecutors;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.List;
import java.util.concurrent.Executor;

import timber.log.Timber;

/**
 * This class is an {@link AndroidViewModel} for the {@link HostsSourcesFragment}.
 *
 * @author Bruce BUJON (bruce.bujon(at)gmail(dot)com)
 */
public class HostsSourcesViewModel extends AndroidViewModel {
    private static final Executor EXECUTOR = AppExecutors.getInstance().diskIO();
    private static final Executor MAIN_THREAD_EXECUTOR = AppExecutors.getInstance().mainThread();
    private final HostsSourceDao hostsSourceDao;

    public HostsSourcesViewModel(@NonNull Application application) {
        super(application);
        this.hostsSourceDao = AppDatabase.getInstance(application).hostsSourceDao();
    }

    public LiveData<List<HostsSource>> getHostsSources() {
        return this.hostsSourceDao.loadAll();
    }

    public void toggleSourceEnabled(HostsSource source) {
        EXECUTOR.execute(() -> this.hostsSourceDao.toggleEnabled(source));
    }

    public void addSource(HostsSource source) {
        EXECUTOR.execute(() -> this.hostsSourceDao.insert(source));
    }

    public void updateSource(HostsSource source) {
        EXECUTOR.execute(() -> this.hostsSourceDao.update(source));
    }

    public void deleteSource(HostsSource source) {
        EXECUTOR.execute(() -> this.hostsSourceDao.delete(source));
    }

    /**
     * Import hosts sources from a plain text with one source URL per line (e.g. pasted from the
     * clipboard).
     *
     * @param text The text to parse source URLs from.
     */
    public void importSourcesFromText(String text) {
        EXECUTOR.execute(() -> importSources(new BufferedReader(new StringReader(text))));
    }

    /**
     * Import hosts sources from a plain text file with one source URL per line.
     *
     * @param file The text file to import.
     */
    public void importSourcesFromFile(File file) {
        EXECUTOR.execute(() -> {
            try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
                importSources(reader);
            } catch (IOException exception) {
                Timber.e(exception, "Failed to import hosts sources from file.");
                notifyImportResult(0);
            }
        });
    }

    /**
     * Read source URLs from a reader and insert them as hosts sources.
     * <p>
     * Blank lines and lines starting with {@code #} are ignored, as are lines that are not valid
     * source URLs. Existing sources (same URL) are left untouched. A toast reports how many valid
     * sources were found.
     *
     * @param reader The reader to read source URLs from (closed by the caller).
     */
    private void importSources(BufferedReader reader) {
        int imported = 0;
        try {
            String line;
            while ((line = reader.readLine()) != null) {
                String url = line.trim();
                if (url.isEmpty() || url.startsWith("#") || !HostsSource.isValidUrl(url)) {
                    continue;
                }
                HostsSource source = new HostsSource();
                source.setLabel(labelFromUrl(url));
                source.setUrl(url);
                source.setEnabled(true);
                this.hostsSourceDao.insert(source);
                imported++;
            }
        } catch (IOException exception) {
            Timber.e(exception, "Failed to read hosts sources.");
        }
        notifyImportResult(imported);
    }

    private void notifyImportResult(int count) {
        MAIN_THREAD_EXECUTOR.execute(() -> Toast.makeText(
                getApplication(),
                getApplication().getString(R.string.tv_import_sources_result, count),
                Toast.LENGTH_LONG
        ).show());
    }

    private static String labelFromUrl(String url) {
        Uri uri = Uri.parse(url);
        String host = uri.getHost();
        String lastSegment = uri.getLastPathSegment();
        if (host != null && lastSegment != null && !lastSegment.isEmpty()) {
            return host + "/" + lastSegment;
        }
        if (host != null && !host.isEmpty()) {
            return host;
        }
        return url;
    }
}
