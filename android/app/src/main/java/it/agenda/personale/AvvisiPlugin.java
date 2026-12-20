package it.agenda.personale;

import android.app.AlarmManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Build;
import android.os.PowerManager;
import android.provider.Settings;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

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
}
