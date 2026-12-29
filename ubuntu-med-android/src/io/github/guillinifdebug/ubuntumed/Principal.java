package io.github.guillinifdebug.ubuntumed;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.DialogInterface;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInfo;
import android.content.res.Configuration;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.webkit.JavascriptInterface;
import android.webkit.RenderProcessGoneDetail;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.Charset;
import java.util.Collections;

/**
 * Ubuntu Med para Android. Muestra la misma pagina que se publica en la web, pero con sus archivos dentro del APK:
 * abre al instante y sin internet. Cuando hay conexion baja la pagina nueva y la usa en la siguiente apertura.
 */
public class Principal extends Activity {
    static final String HOST = "guillinif-debug.github.io", RAIZ = "/ubuntu-med/", INICIO = "https://" + HOST + RAIZ;
    static final Charset UTF8 = Charset.forName("UTF-8");
    static final int ELEGIR = 1, GUARDAR = 2, WEBVIEW_MINIMO = 123;
    static final long MEDIA_HORA = 30 * 60 * 1000L;

    FrameLayout marco;
    WebView web;
    ValueCallback<Uri[]> elegido;
    volatile boolean hayNueva, buscando;
    long buscadaA = -MEDIA_HORA, ocultaDesde;

    @Override
    protected void onCreate(Bundle guardado) {
        super.onCreate(guardado);
        marco = new FrameLayout(this);
        setContentView(marco);
        if (Build.VERSION.SDK_INT >= 30) {
            getWindow().setDecorFitsSystemWindows(false);
            getWindow().setNavigationBarContrastEnforced(false);
            marco.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener() {
                @Override
                public WindowInsets onApplyWindowInsets(View v, WindowInsets w) {
                    Insets i = w.getInsets(WindowInsets.Type.systemBars() | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                    v.setPadding(i.left, i.top, i.right, i.bottom);
                    return WindowInsets.CONSUMED;
                }
            });
        }
        try {
            abrir(guardado);
        } catch (RuntimeException e) {
            // Falta el visor web de Android o se esta actualizando en este momento
            pedirVisor("Ubuntu Med necesita «Android System WebView». Instálalo o actívalo desde Google Play y vuelve a abrir la app.");
            return;
        }
        PackageInfo visor = WebView.getCurrentWebViewPackage();
        if (visor != null && version(visor.versionName) < WEBVIEW_MINIMO) {
            pedirVisor("El visor web de tu teléfono es viejo y algunas pantallas pueden verse mal. Actualiza «Android System WebView» desde Google Play.");
        }
    }

    static int version(String v) {
        try {
            return Integer.parseInt(v.split("\\.")[0]);
        } catch (RuntimeException e) {
            return WEBVIEW_MINIMO;
        }
    }

    void pedirVisor(String texto) {
        new AlertDialog.Builder(this).setTitle(R.string.nombre).setMessage(texto)
            .setPositiveButton("Abrir Google Play", new DialogInterface.OnClickListener() {
                @Override
                public void onClick(DialogInterface d, int b) {
                    PackageInfo p = WebView.getCurrentWebViewPackage();
                    afuera(Uri.parse("https://play.google.com/store/apps/details?id=" + (p == null ? "com.google.android.webview" : p.packageName)));
                }
            }).setNegativeButton("Ahora no", null).show();
    }

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    void abrir(Bundle guardado) {
        web = new WebView(this);
        web.setBackgroundColor(Color.TRANSPARENT);
        WebSettings a = web.getSettings();
        a.setJavaScriptEnabled(true);
        a.setDomStorageEnabled(true);
        a.setAllowFileAccess(false);
        a.setTextZoom(Math.min(a.getTextZoom(), 130));
        WebView.setWebContentsDebuggingEnabled((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0);
        // El visor solo abre la pagina propia (ver shouldOverrideUrlLoading), asi que nadie mas alcanza este puente
        web.addJavascriptInterface(new Puente(), "UbuntuMedApp");
        web.setWebViewClient(new Cliente());
        web.setWebChromeClient(new Ventana());
        marco.addView(web, new FrameLayout.LayoutParams(-1, -1));
        if (guardado == null || web.restoreState(guardado) == null) web.loadUrl(INICIO);
    }

    @Override
    protected void onSaveInstanceState(Bundle b) {
        super.onSaveInstanceState(b);
        if (web != null) web.saveState(b);
    }

    @Override
    protected void onStart() {
        super.onStart();
        if (web == null) return;
        web.onResume();
        buscarNueva();
        if (hayNueva && ocultaDesde > 0 && SystemClock.elapsedRealtime() - ocultaDesde > MEDIA_HORA) {
            // Con un texto a medio escribir no se recarga: la version nueva espera a la proxima vez
            web.evaluateJavascript("!document.querySelector('main textarea')", new ValueCallback<String>() {
                @Override
                public void onReceiveValue(String libre) {
                    if ("true".equals(libre) && web != null) {
                        hayNueva = false;
                        web.reload();
                    }
                }
            });
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        ocultaDesde = SystemClock.elapsedRealtime();
        if (web != null) web.onPause();
    }

    @Override
    protected void onDestroy() {
        cerrar();
        super.onDestroy();
    }

    void cerrar() {
        if (web == null) return;
        marco.removeView(web);
        web.destroy();
        web = null;
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack();
        else super.onBackPressed();
    }

    @Override
    public void onConfigurationChanged(Configuration c) {
        super.onConfigurationChanged(c);
        if (Build.VERSION.SDK_INT >= 29) getTheme().rebase();
    }

    // ---------- archivos de la pagina ----------

    /** Lo que esta dentro del APK sale del APK; lo demas sigue a la red. */
    WebResourceResponse responder(Uri u, String metodo) {
        String p = u.getPath();
        if (!"GET".equals(metodo) || !esPropia(u) || p.contains("..")) return null;
        p = p.substring(RAIZ.length());
        try {
            if (p.isEmpty() || p.equals("index.html")) return respuesta("text/html", new ByteArrayInputStream(pagina()));
            return respuesta(tipo(p), getAssets().open("web/" + p));
        } catch (IOException e) {
            return null;
        }
    }

    static boolean esPropia(Uri u) {
        return "https".equals(u.getScheme()) && HOST.equals(u.getHost()) && u.getPath() != null && u.getPath().startsWith(RAIZ);
    }

    static WebResourceResponse respuesta(String tipo, InputStream s) {
        return new WebResourceResponse(tipo, tipo.startsWith("text/") || tipo.endsWith("json") ? "utf-8" : null, 200, "OK",
            Collections.singletonMap("Cache-Control", "no-store"), s);
    }

    static String tipo(String p) {
        String e = p.substring(p.lastIndexOf('.') + 1);
        switch (e) {
            case "js": return "text/javascript";
            case "json": return "application/json";
            case "webmanifest": return "application/manifest+json";
            case "woff2": return "font/woff2";
            case "png": return "image/png";
            default: return "text/plain";
        }
    }

    /** La pagina bajada, salvo que el APK sea mas nuevo, con el puente al principio. */
    byte[] pagina() throws IOException {
        File f = new File(getFilesDir(), "index.html");
        String h;
        if (f.exists() && f.lastModified() > instalada()) h = new String(leer(new FileInputStream(f)), UTF8);
        else h = new String(leer(getAssets().open("web/index.html")), UTF8);
        String puente = "<script>" + new String(leer(getAssets().open("puente.js")), UTF8) + "</script>";
        int i = h.indexOf("<head>") + 6;
        return (i < 6 ? puente + h : h.substring(0, i) + puente + h.substring(i)).getBytes(UTF8);
    }

    long instalada() {
        try {
            return getPackageManager().getPackageInfo(getPackageName(), 0).lastUpdateTime;
        } catch (Exception e) {
            return 0;
        }
    }

    static byte[] leer(InputStream s) throws IOException {
        try {
            ByteArrayOutputStream o = new ByteArrayOutputStream();
            copiar(s, o);
            return o.toByteArray();
        } finally {
            s.close();
        }
    }

    static void copiar(InputStream s, OutputStream o) throws IOException {
        byte[] b = new byte[65536];
        for (int n; (n = s.read(b)) > 0; ) o.write(b, 0, n);
    }

    void buscarNueva() {
        if (buscando || SystemClock.elapsedRealtime() - buscadaA < MEDIA_HORA) return;
        buscando = true;
        new Thread() {
            @Override
            public void run() {
                try {
                    if (bajar(INICIO)) hayNueva = true;
                    buscadaA = SystemClock.elapsedRealtime();
                } catch (IOException e) {
                    // Sin conexion: queda la que hay
                } finally {
                    buscando = false;
                }
            }
        }.start();
    }

    /** Guarda la pagina publicada si es distinta de la que se usa. Una respuesta cortada o ajena se descarta. */
    boolean bajar(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
        c.setConnectTimeout(15000);
        c.setReadTimeout(20000);
        c.setInstanceFollowRedirects(false);
        c.setUseCaches(false);
        try {
            if (c.getResponseCode() != 200) return false;
            byte[] n = leer(c.getInputStream());
            String h = new String(n, UTF8);
            if (!h.contains("<title>Ubuntu Med</title>") || !h.contains("const OFICIAL=") || !h.trim().endsWith("</html>")) return false;
            File f = new File(getFilesDir(), "index.html"), t = new File(getFilesDir(), "index.tmp");
            byte[] actual = f.exists() && f.lastModified() > instalada() ? leer(new FileInputStream(f)) : leer(getAssets().open("web/index.html"));
            if (java.util.Arrays.equals(actual, n)) return false;
            FileOutputStream o = new FileOutputStream(t);
            try {
                o.write(n);
            } finally {
                o.close();
            }
            return t.renameTo(f);
        } finally {
            c.disconnect();
        }
    }

    // ---------- fuera de la app ----------

    void afuera(Uri u) {
        String e = u.getScheme();
        if (!"https".equals(e) && !"http".equals(e) && !"mailto".equals(e)) return;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, u).addCategory(Intent.CATEGORY_BROWSABLE));
        } catch (ActivityNotFoundException x) {
            avisar("No hay una app para abrir ese enlace.");
        }
    }

    void avisar(final String t) {
        runOnUiThread(new Runnable() {
            @Override
            public void run() {
                Toast.makeText(getApplicationContext(), t, Toast.LENGTH_LONG).show();
            }
        });
    }

    File copia() {
        return new File(getCacheDir(), "copia.json");
    }

    @Override
    protected void onActivityResult(int pedido, int resultado, final Intent d) {
        if (pedido == ELEGIR && elegido != null) {
            Uri[] r = null;
            if (resultado == RESULT_OK && d != null) {
                ClipData c = d.getClipData();
                if (c != null) {
                    r = new Uri[c.getItemCount()];
                    for (int i = 0; i < r.length; i++) r[i] = c.getItemAt(i).getUri();
                } else if (d.getData() != null) r = new Uri[]{d.getData()};
            }
            elegido.onReceiveValue(r);
            elegido = null;
        } else if (pedido == GUARDAR) {
            if (resultado != RESULT_OK || d == null || d.getData() == null) {
                avisar("No se guardó la copia.");
                return;
            }
            new Thread() {
                @Override
                public void run() {
                    guardarEn(d.getData());
                }
            }.start();
        }
    }

    void guardarEn(Uri destino) {
        try {
            InputStream s = new FileInputStream(copia());
            try {
                OutputStream o = getContentResolver().openOutputStream(destino, "w");
                if (o == null) throw new IOException();
                try {
                    copiar(s, o);
                } finally {
                    o.close();
                }
            } finally {
                s.close();
            }
            copia().delete();
            avisar("Copia guardada.");
        } catch (Exception e) {
            avisar("No se pudo guardar la copia. Prueba en otra carpeta.");
        }
    }

    void barras(int rgb) {
        int c = 0xFF000000 | rgb;
        boolean claro = Color.luminance(c) > 0.4f;
        Window v = getWindow();
        marco.setBackgroundColor(c);
        v.setStatusBarColor(c);
        if (Build.VERSION.SDK_INT >= 27) v.setNavigationBarColor(c);
        if (Build.VERSION.SDK_INT >= 30) {
            int m = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS | WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS;
            WindowInsetsController w = v.getInsetsController();
            if (w != null) w.setSystemBarsAppearance(claro ? m : 0, m);
        } else {
            int m = View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | (Build.VERSION.SDK_INT >= 27 ? View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR : 0);
            v.getDecorView().setSystemUiVisibility(claro ? m : 0);
        }
    }

    /** Lo que la pagina puede pedirle a la app (ver puente.js). Llega en otro hilo. */
    class Puente {
        @JavascriptInterface
        public void guardar(final String nombre, String texto) {
            try {
                FileOutputStream o = new FileOutputStream(copia());
                try {
                    o.write(texto.getBytes(UTF8));
                } finally {
                    o.close();
                }
            } catch (IOException e) {
                avisar("No hay espacio para preparar la copia.");
                return;
            }
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    try {
                        startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                            .setType("application/json").putExtra(Intent.EXTRA_TITLE, nombre), GUARDAR);
                    } catch (ActivityNotFoundException e) {
                        avisar("Este teléfono no tiene un gestor de archivos para guardar la copia.");
                    }
                }
            });
        }

        @JavascriptInterface
        public void copiar(final String texto) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    ((ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Ubuntu Med", texto));
                }
            });
        }

        @JavascriptInterface
        public void color(final int rgb) {
            runOnUiThread(new Runnable() {
                @Override
                public void run() {
                    barras(rgb);
                }
            });
        }
    }

    class Cliente extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView w, WebResourceRequest r) {
            return responder(r.getUrl(), r.getMethod());
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView w, WebResourceRequest r) {
            if (esPropia(r.getUrl())) return false;
            afuera(r.getUrl());
            return true;
        }

        /** Android cerro el visor por falta de memoria: se vuelve a crear en vez de cerrar la app. */
        @Override
        public boolean onRenderProcessGone(WebView w, RenderProcessGoneDetail d) {
            cerrar();
            abrir(null);
            return true;
        }
    }

    class Ventana extends WebChromeClient {
        @Override
        public boolean onShowFileChooser(WebView w, ValueCallback<Uri[]> listo, FileChooserParams p) {
            if (elegido != null) elegido.onReceiveValue(null);
            elegido = listo;
            try {
                // Sin filtro: muchos gestores de archivos no reconocen .json ni .docx y los muestran apagados
                startActivityForResult(new Intent(Intent.ACTION_GET_CONTENT).addCategory(Intent.CATEGORY_OPENABLE).setType("*/*")
                    .putExtra(Intent.EXTRA_ALLOW_MULTIPLE, p.getMode() == FileChooserParams.MODE_OPEN_MULTIPLE), ELEGIR);
            } catch (ActivityNotFoundException e) {
                elegido = null;
                listo.onReceiveValue(null);
                avisar("Este teléfono no tiene un gestor de archivos.");
            }
            return true;
        }
    }
}
