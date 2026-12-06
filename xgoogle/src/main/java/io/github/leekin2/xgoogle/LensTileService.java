package io.github.leekin2.xgoogle;

import android.app.PendingIntent;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.util.Log;

/** Control center tile that opens Google Lens (QR codes included). */
public final class LensTileService extends TileService {
    @Override public void onStartListening() {
        Tile tile = getQsTile();
        if (tile == null) return;
        tile.setState(Tile.STATE_INACTIVE);
        tile.updateTile();
    }

    @Override public void onClick() {
        Intent lens = new Intent(Intent.ACTION_VIEW, Uri.parse("googleapp://lens"))
                .setPackage("com.google.android.googlequicksearchbox")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        unlockAndRun(() -> {
            try { launchAndCollapse(lens); }
            catch (Throwable failure) { Log.w("XGoogle", "Lens tile unavailable", failure); }
        });
    }

    @SuppressWarnings("deprecation")
    private void launchAndCollapse(Intent intent) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            PendingIntent pending = PendingIntent.getActivity(this, 0, intent,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            startActivityAndCollapse(pending);
        } else {
            startActivityAndCollapse(intent);
        }
    }
}
