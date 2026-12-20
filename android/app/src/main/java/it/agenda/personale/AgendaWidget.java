package it.agenda.personale;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Typeface;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.StyleSpan;
import android.widget.RemoteViews;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONObject;

// Home screen widget: the next appointments, saved by the app in "agenda_widget".
// The app refreshes it on every change; Android also refreshes it every 30 minutes,
// so "Oggi" and "Domani" stay right after midnight.
public class AgendaWidget extends AppWidgetProvider {

    static final String PREFS = "agenda_widget";

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        aggiorna(context);
    }

    static int minuti(String hm) {
        try {
            String[] p = hm.split(":");
            return Integer.parseInt(p[0]) * 60 + Integer.parseInt(p[1]);
        } catch (Exception e) {
            return -1;
        }
    }

    static void aggiorna(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        int[] ids = m.getAppWidgetIds(new ComponentName(c, AgendaWidget.class));
        if (ids == null || ids.length == 0) return;

        Locale it = Locale.ITALIAN;
        Calendar cal = Calendar.getInstance();
        SimpleDateFormat ymd = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        String oggi = ymd.format(cal.getTime());
        int ora = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE);
        Calendar dom = (Calendar) cal.clone();
        dom.add(Calendar.DAY_OF_MONTH, 1);
        String domani = ymd.format(dom.getTime());
        String titolo = new SimpleDateFormat("EEEE d MMMM", it).format(cal.getTime());
        titolo = titolo.substring(0, 1).toUpperCase(it) + titolo.substring(1);

        boolean scuro = (c.getResources().getConfiguration().uiMode & android.content.res.Configuration.UI_MODE_NIGHT_MASK) == android.content.res.Configuration.UI_MODE_NIGHT_YES;
        SpannableStringBuilder sb = new SpannableStringBuilder();
        String dati = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("dati", null);
        int n = 0;
        if (dati != null) {
            try {
                JSONArray a = new JSONArray(dati);
                String gruppo = "";
                for (int i = 0; i < a.length() && n < 6; i++) {
                    JSONObject o = a.getJSONObject(i);
                    String d = o.optString("d", "");
                    String h = o.optString("h", "");
                    String e = o.optString("e", "");
                    if (d.compareTo(oggi) < 0) continue;
                    if (d.equals(oggi) && !h.isEmpty()) {
                        int fine = !e.isEmpty() ? minuti(e) : minuti(h) + 60;
                        if (fine >= 0 && fine < ora) continue;
                    }
                    String g;
                    if (d.equals(oggi)) g = "Oggi";
                    else if (d.equals(domani)) g = "Domani";
                    else {
                        Date dd = ymd.parse(d);
                        g = new SimpleDateFormat("EEE d MMM", it).format(dd);
                        g = g.substring(0, 1).toUpperCase(it) + g.substring(1);
                    }
                    if (!g.equals(gruppo)) {
                        if (sb.length() > 0) sb.append("\n");
                        int s0 = sb.length();
                        sb.append(g.toUpperCase(it));
                        sb.setSpan(new StyleSpan(Typeface.BOLD), s0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        sb.setSpan(new ForegroundColorSpan(Color.parseColor(scuro ? "#A3A7C4" : "#5B5F7A")), s0, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                        gruppo = g;
                    }
                    sb.append("\n");
                    int s1 = sb.length();
                    sb.append(h.isEmpty() ? "•" : h);
                    int col;
                    try { col = Color.parseColor(o.optString(scuro ? "k" : "c", "#2F63D6")); } catch (Exception x) { col = Color.parseColor("#2F63D6"); }
                    sb.setSpan(new StyleSpan(Typeface.BOLD), s1, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    sb.setSpan(new ForegroundColorSpan(col), s1, sb.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
                    sb.append("  ").append(o.optString("s", ""));
                    n++;
                }
            } catch (Exception ex) {
                // bad data: show the empty message below
            }
        }
        if (n == 0) sb.append(dati == null ? "Apri l'app una volta per vedere qui i tuoi impegni." : "Nessun impegno in arrivo.");

        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.agenda_widget);
        v.setTextViewText(R.id.wtit, titolo);
        v.setTextViewText(R.id.wbody, sb);
        Intent open = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (open != null) {
            PendingIntent pi = PendingIntent.getActivity(c, 1, open, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
            v.setOnClickPendingIntent(R.id.wroot, pi);
        }
        m.updateAppWidget(ids, v);
    }

    static void salva(Context c, String dati) {
        SharedPreferences.Editor e = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit();
        e.putString("dati", dati);
        e.apply();
        aggiorna(c);
    }
}
