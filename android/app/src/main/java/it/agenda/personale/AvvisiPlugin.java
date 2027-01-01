package it.agenda.personale;

import android.app.AlarmManager;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import android.webkit.MimeTypeMap;
import androidx.core.content.FileProvider;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;
import java.io.File;

// Helps the user keep reminders working when the app is closed:
// battery optimisation, exact alarms and the notification settings page.
@CapacitorPlugin(name = "Avvisi")
public class AvvisiPlugin extends Plugin {

    @PluginMethod
    public void stato(PluginCall call) {
        Context c = getContext();
        JSObject r = new JSObject();
        boolean batt = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PowerManager pm = (PowerManager) c.getSystemService(Context.POWER_SERVICE);
            batt = pm != null && pm.isIgnoringBatteryOptimizations(c.getPackageName());
        }
        boolean exact = true;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
            exact = am != null && am.canScheduleExactAlarms();
        }
        r.put("batteria", batt);
        r.put("esatti", exact);
        r.put("marca", Build.MANUFACTURER);
        r.put("sdk", Build.VERSION.SDK_INT);
        call.resolve(r);
    }

    private void apri(PluginCall call, Intent i) {
        try {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            getContext().startActivity(i);
            call.resolve();
        } catch (Exception e) {
            try {
                Intent d = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getContext().getPackageName()));
                d.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                getContext().startActivity(d);
                call.resolve();
            } catch (Exception e2) {
                call.reject("impossibile aprire le impostazioni");
            }
        }
    }

    @PluginMethod
    public void batteria(PluginCall call) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) { call.resolve(); return; }
        apri(call, new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:" + getContext().getPackageName())));
    }

    @PluginMethod
    public void notifiche(PluginCall call) {
        Intent i;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            i = new Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS);
            i.putExtra(Settings.EXTRA_APP_PACKAGE, getContext().getPackageName());
        } else {
            i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getContext().getPackageName()));
        }
        apri(call, i);
    }

    @PluginMethod
    public void app(PluginCall call) {
        apri(call, new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getContext().getPackageName())));
    }

    // the home screen widget: the app sends the next appointments as JSON text
    @PluginMethod
    public void widget(PluginCall call) {
        String dati = call.getString("dati", "[]");
        try {
            AgendaWidget.salva(getContext(), dati);
            call.resolve();
        } catch (Exception e) {
            call.reject("widget non aggiornato");
        }
    }

    // opens an attached PDF or document with the phone's own viewer; only files the app saved in "allegati"
    @PluginMethod
    public void apriFile(PluginCall call) {
        try {
            Context c = getContext();
            String path = Uri.parse(call.getString("uri", "")).getPath();
            if (path == null) { call.reject("file non trovato"); return; }
            File f = new File(path).getCanonicalFile();
            File dir = new File(c.getFilesDir(), "allegati").getCanonicalFile();
            if (!f.getPath().startsWith(dir.getPath() + File.separator) || !f.isFile()) { call.reject("file non trovato"); return; }
            String n = f.getName();
            String mime = MimeTypeMap.getSingleton().getMimeTypeFromExtension(n.substring(n.lastIndexOf('.') + 1).toLowerCase());
            Intent i = new Intent(Intent.ACTION_VIEW);
            i.setDataAndType(FileProvider.getUriForFile(c, c.getPackageName() + ".fileprovider", f), mime != null ? mime : "*/*");
            i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
            c.startActivity(i);
            call.resolve();
        } catch (ActivityNotFoundException e) {
            call.reject("nessuna app per aprire il file");
        } catch (Exception e) {
            call.reject("file non aperto");
        }
    }
}
