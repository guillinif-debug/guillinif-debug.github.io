import com.android.apksig.ApkSigner;
import com.android.apksig.ApkVerifier;

import java.io.File;
import java.io.FileInputStream;
import java.security.KeyStore;
import java.security.PrivateKey;
import java.security.cert.X509Certificate;
import java.util.Collections;

/** Uso: Firmar sin-firmar.apk firmado.apk llave.p12 (la clave de la llave va en la variable CLAVE). */
public class Firmar {
    public static void main(String[] a) throws Exception {
        char[] clave = System.getenv("CLAVE").toCharArray();
        KeyStore k = KeyStore.getInstance("PKCS12");
        try (FileInputStream s = new FileInputStream(a[2])) {
            k.load(s, clave);
        }
        String alias = k.aliases().nextElement();
        ApkSigner.SignerConfig f = new ApkSigner.SignerConfig.Builder("UBUNTUMED", (PrivateKey) k.getKey(alias, clave),
            Collections.singletonList((X509Certificate) k.getCertificate(alias))).build();
        // Firma v2: es la que exigen las apps con targetSdk 30 o mas, y alcanza desde Android 7
        new ApkSigner.Builder(Collections.singletonList(f)).setInputApk(new File(a[0])).setOutputApk(new File(a[1]))
            .setMinSdkVersion(26).setV1SigningEnabled(false).setV2SigningEnabled(true).build().sign();
        ApkVerifier.Result r = new ApkVerifier.Builder(new File(a[1])).setMinCheckedPlatformVersion(26).build().verify();
        if (!r.isVerified() || !r.isVerifiedUsingV2Scheme()) throw new Exception("La firma no verifica: " + r.getErrors());
        System.out.println("Firma verificada: " + r.getSignerCertificates().get(0).getSubjectX500Principal());
    }
}
