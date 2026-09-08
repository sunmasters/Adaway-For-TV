package org.adaway.util;

import static android.widget.Toast.LENGTH_SHORT;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.widget.Toast;

import org.adaway.R;

/**
 * This class manages the clipboard interactions.
 *
 * @author Bruce BUJON (bruce.bujon(at)gmail(dot)com)
 */
public final class Clipboard {
    private Clipboard() {

    }

    /**
     * Copy a host into the clipboard for the user.
     *
     * @param context The application context.
     * @param host    The host to copy to the clipboard
     */
    public static void copyHostToClipboard(Context context, String host) {
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clipData = ClipData.newPlainText("Host", host);
        clipboard.setPrimaryClip(clipData);
        Toast.makeText(
                context,
                context.getString(R.string.clipboard_host_copied),
                LENGTH_SHORT
        ).show();
    }

    /**
     * Copy an arbitrary text to the clipboard (without any user notification).
     *
     * @param context The application context.
     * @param text    The text to copy to the clipboard.
     */
    public static void copyToClipboard(Context context, String text) {
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) {
            return;
        }
        clipboard.setPrimaryClip(ClipData.newPlainText("AdAway", text));
    }

    /**
     * Get the current plain text content of the clipboard.
     * <p>
     * This is useful on devices (like Android TV) where the on-screen keyboard does not offer a
     * paste action: the user copies the text on another device (clipboard sharing) then pastes it
     * into a field with a dedicated button.
     *
     * @param context The application context.
     * @return The trimmed clipboard text, or an empty string if the clipboard is empty.
     */
    public static String pasteFromClipboard(Context context) {
        ClipboardManager clipboard = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null || !clipboard.hasPrimaryClip()) {
            return "";
        }
        ClipData clipData = clipboard.getPrimaryClip();
        if (clipData == null || clipData.getItemCount() == 0) {
            return "";
        }
        CharSequence text = clipData.getItemAt(0).coerceToText(context);
        return text == null ? "" : text.toString().trim();
    }
}
