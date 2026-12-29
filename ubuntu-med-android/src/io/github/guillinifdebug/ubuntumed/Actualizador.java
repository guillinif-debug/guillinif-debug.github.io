package io.github.guillinifdebug.ubuntumed;

import android.app.PendingIntent;
import android.content.ActivityNotFoundException;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.PackageManager;
import android.net.ConnectivityManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.Log;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Arrays;

/**
 * Actualiza la app sin salir de ella: baja el APK publicado, comprueba que sea Ubuntu Med con la misma firma y se lo
 * da a Android para que lo instale. La pagina muestra cada fase (ver alApk en index.html).
 */
class Actualizador {
    static final String APK = "https://" + Principal.HOST + "/ubuntu-med-android/ubuntu-med.apk";
    static final String NADA = "", BAJA = "baja", LISTA = "lista", PONE = "pone", FALLA = "falla";
    static final int PERMISO = 3;
    static Actualizador uno;

    final Context c;
    final Handler hilo = new Handler(Looper.getMainLooper());
    volatile Principal pantalla;
    String url = APK, texto = "";
    volatile String fase = NADA;
    int numero, parte;

    static synchronized Actualizador de(Context c) {
        if (uno == null) uno = new Actualizador(c.getApplicationContext());
        return uno;
    }

    Actualizador(Context c) {
        this.c = c;
        // El que ya se instalo no hace falta
        if (archivo().exists() && archivo().lastModified() < propia().lastUpdateTime) archivo().delete();
    }

    File archivo() {
        return new File(c.getCacheDir(), "ubuntu-med.apk");
    }

    @SuppressWarnings("deprecation")
    PackageInfo propia() {
        try {
            return c.getPackageManager().getPackageInfo(c.getPackageName(), PackageManager.GET_SIGNATURES);
        } catch (PackageManager.NameNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    // ---------- fases ----------

    synchronized String estado() {
        try {
            return new JSONObject().put("f", fase).put("p", parte).put("t", texto).toString();
        } catch (JSONException e) {
            return "{\"f\":\"\"}";
        }
    }

    void cambia(String f, String t) {
        final String e;
        synchronized (this) {
            fase = f;
            texto = t;
            e = estado();
        }
        hilo.post(new Runnable() {
            @Override
            public void run() {
                if (pantalla != null && pantalla.web != null) pantalla.web.evaluateJavascript("window.alApk&&alApk(" + e + ")", null);
            }
        });
    }

    /** La pagina encontro la version n. Se baja sola con wifi; con datos moviles, solo si se toco el boton. */
    synchronized String pide(int n, boolean tocado) {
        if (fase.equals(BAJA) || fase.equals(PONE) || n <= propia().versionCode) return estado();
        numero = n;
        texto = "";
        parte = 0;
        if (sirve(archivo(), n) == null) fase = LISTA;
        else if (tocado || !conDatos()) {
            fase = BAJA;
            new Thread() {
                @Override
                public void run() {
                    trae();
                }
            }.start();
        } else fase = NADA;
        return estado();
    }

    boolean conDatos() {
        ConnectivityManager m = (ConnectivityManager) c.getSystemService(Context.CONNECTIVITY_SERVICE);
        return m == null || m.isActiveNetworkMetered();
    }

    // ---------- bajar ----------

    void trae() {
        File t = new File(c.getCacheDir(), "ubuntu-med.tmp");
        try {
            baja(t);
            String mal = sirve(t, numero);
            if (mal == null && !t.renameTo(archivo())) mal = "No hay espacio para guardar la versión nueva.";
            if (mal != null) cambia(FALLA, mal);
            else cambia(LISTA, "");
        } catch (IOException e) {
            cambia(FALLA, "Se cortó la descarga. Revisa la conexión.");
        } finally {
            t.delete();
        }
    }

    void baja(File t) throws IOException {
        HttpURLConnection h = (HttpURLConnection) new URL(url + "?v=" + numero).openConnection();
        h.setConnectTimeout(15000);
        h.setReadTimeout(30000);
        h.setUseCaches(false);
        h.setRequestProperty("Accept-Encoding", "identity");
        try {
            if (h.getResponseCode() != 200) throw new IOException("" + h.getResponseCode());
            int total = h.getContentLength(), van = 0;
            InputStream s = h.getInputStream();
            OutputStream o = new FileOutputStream(t);
            try {
                byte[] b = new byte[32768];
                for (int k; (k = s.read(b)) > 0; ) {
                    o.write(b, 0, k);
                    van += k;
                    int p = total > 0 ? (int) (100L * van / total) : 0;
                    if (p >= parte + 2) {
                        parte = p;
                        cambia(BAJA, "");
                    }
                }
            } finally {
                o.close();
            }
            if (total > 0 && van != total) throw new IOException("cortada");
        } finally {
            h.disconnect();
        }
    }

    /** null si el archivo es Ubuntu Med, version n o mas nueva y con la firma de siempre. Android repite la comprobacion al instalar. */
    @SuppressWarnings("deprecation")
    String sirve(File f, int n) {
        PackageInfo yo = propia(), x = f.exists() ? c.getPackageManager().getPackageArchiveInfo(f.getPath(), PackageManager.GET_SIGNATURES) : null;
        if (x == null) return "La descarga llegó dañada.";
        if (!yo.packageName.equals(x.packageName) || (x.signatures != null && !Arrays.equals(x.signatures, yo.signatures)))
            return "El archivo descargado no es de Ubuntu Med.";
        return x.versionCode < Math.max(n, yo.versionCode + 1) ? "La versión nueva todavía se está publicando. Prueba en unos minutos." : null;
    }

    // ---------- instalar ----------

    /** En el hilo principal. La primera vez Android manda a permitir que esta app instale; al volver, sigue sola. */
    void instala() {
        if (fase.equals(PONE) || pantalla == null) return;
        String mal = sirve(archivo(), 0);
        if (mal != null) {
            cambia(FALLA, mal);
        } else if (!c.getPackageManager().canRequestPackageInstalls()) {
            try {
                pantalla.startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + c.getPackageName())), PERMISO);
            } catch (ActivityNotFoundException e) {
                cambia(FALLA, "Este teléfono no deja que la app se instale sola.");
            }
        } else {
            cambia(PONE, "");
            new Thread() {
                @Override
                public void run() {
                    entrega();
                }
            }.start();
        }
    }

    void vuelve() {
        if (c.getPackageManager().canRequestPackageInstalls()) instala();
        else cambia(FALLA, "Falta el permiso para instalar. Activa «Permitir de esta fuente» y vuelve a la app.");
    }

    void entrega() {
        PackageInstaller i = c.getPackageManager().getPackageInstaller();
        int id = -1;
        try {
            for (PackageInstaller.SessionInfo v : i.getMySessions()) deja(i, v.getSessionId());
            PackageInstaller.SessionParams p = new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
            p.setAppPackageName(c.getPackageName());
            p.setSize(archivo().length());
            // Desde Android 12 una app puede actualizarse a si misma sin otra pregunta. Si el telefono quiere preguntar igual, avisa
            if (Build.VERSION.SDK_INT >= 31) p.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
            id = i.createSession(p);
            PackageInstaller.Session s = i.openSession(id);
            try {
                InputStream e = new FileInputStream(archivo());
                try {
                    OutputStream o = s.openWrite("ubuntu-med.apk", 0, archivo().length());
                    try {
                        Principal.copiar(e, o);
                        s.fsync(o);
                    } finally {
                        o.close();
                    }
                } finally {
                    e.close();
                }
                Intent r = new Intent(c, Resultado.class);
                s.commit(PendingIntent.getBroadcast(c, id, r, PendingIntent.FLAG_UPDATE_CURRENT
                    | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0)).getIntentSender());
            } finally {
                s.close();
            }
            // Al instalarse, Android cierra la app. Si un minuto despues sigue abierta y nadie contesto, se ofrece otra vez
            hilo.postDelayed(new Runnable() {
                @Override
                public void run() {
                    if (fase.equals(PONE)) cambia(LISTA, "");
                }
            }, 60000);
        } catch (IOException | RuntimeException e) {
            Log.w("UbuntuMed", e);
            deja(i, id);
            cambia(FALLA, "No se pudo preparar la instalación. Revisa que haya espacio libre.");
        }
    }

    static void deja(PackageInstaller i, int id) {
        try {
            if (id >= 0) i.abandonSession(id);
        } catch (RuntimeException e) {
            // Ya estaba cerrada
        }
    }

    /** Lo que contesta Android sobre la instalacion. */
    void llego(Intent i) {
        int q = i.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_SUCCESS);
        if (q == PackageInstaller.STATUS_SUCCESS) return;
        if (q == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent x = i.getParcelableExtra(Intent.EXTRA_INTENT);
            try {
                if (x == null) throw new ActivityNotFoundException();
                if (pantalla != null) pantalla.startActivity(x);
                else c.startActivity(x.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (ActivityNotFoundException | SecurityException e) {
                cambia(FALLA, "Este teléfono no pudo abrir su instalador.");
            }
            return;
        }
        if (q == PackageInstaller.STATUS_FAILURE_INVALID) archivo().delete();
        cambia(FALLA, porQue(q));
    }

    static String porQue(int q) {
        switch (q) {
            case PackageInstaller.STATUS_FAILURE_ABORTED: return "La instalación se canceló.";
            case PackageInstaller.STATUS_FAILURE_BLOCKED: return "El teléfono bloqueó la instalación. Si tienes activado el Modo puro, desactívalo en Ajustes, Sistema y actualizaciones.";
            case PackageInstaller.STATUS_FAILURE_STORAGE: return "No hay espacio libre para instalarla.";
            case PackageInstaller.STATUS_FAILURE_INVALID: return "La descarga llegó dañada.";
            default: return "Android no pudo instalarla.";
        }
    }

    public static class Resultado extends BroadcastReceiver {
        @Override
        public void onReceive(Context c, Intent i) {
            de(c).llego(i);
        }
    }
}
