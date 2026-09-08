package org.adaway.ui.prefs;

import static org.adaway.util.Constants.PREFS_NAME;

import android.content.SharedPreferences;
import android.os.Bundle;

import androidx.preference.PreferenceFragmentCompat;

import org.adaway.R;
import org.adaway.helper.ThemeHelper;

/**
 * This fragment is the settings screen for the Android TV user interface.
 * <p>
 * It reuses the same preference keys and shared preferences file as the mobile settings so both
 * user interfaces stay in sync.
 */
public class TvPrefsFragment extends PreferenceFragmentCompat
        implements SharedPreferences.OnSharedPreferenceChangeListener {

    @Override
    public void onCreatePreferences(Bundle savedInstanceState, String rootKey) {
        // Use the application shared preferences so changes are honored by the whole app
        getPreferenceManager().setSharedPreferencesName(PREFS_NAME);
        addPreferencesFromResource(R.xml.preferences_tv);
    }

    @Override
    public void onResume() {
        super.onResume();
        getPreferenceManager().getSharedPreferences()
                .registerOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onPause() {
        super.onPause();
        getPreferenceManager().getSharedPreferences()
                .unregisterOnSharedPreferenceChangeListener(this);
    }

    @Override
    public void onSharedPreferenceChanged(SharedPreferences sharedPreferences, String key) {
        if (getString(R.string.pref_dark_theme_mode_key).equals(key)) {
            // Applying the theme updates the default night mode and recreates the activities
            ThemeHelper.applyTheme(requireContext());
        }
    }
}
