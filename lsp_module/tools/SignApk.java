import com.android.apksig.ApkSigner;
import java.io.*;
import java.security.*;
import java.security.cert.X509Certificate;
import java.util.*;

public class SignApk {
    public static void main(String[] args) throws Exception {
        KeyStore ks = KeyStore.getInstance("JKS");
        try (FileInputStream fis = new FileInputStream(args[0])) {
            ks.load(fis, "android".toCharArray());
        }
        PrivateKey pk = (PrivateKey) ks.getKey("avr", "android".toCharArray());
        X509Certificate cert = (X509Certificate) ks.getCertificate("avr");
        ApkSigner.SignerConfig sc = new ApkSigner.SignerConfig.Builder("avr", pk, Collections.singletonList(cert)).build();
        new ApkSigner.Builder(Collections.singletonList(sc))
            .setInputApk(new File(args[1]))
            .setOutputApk(new File(args[2]))
            .setV1SigningEnabled(true)
            .setV2SigningEnabled(true)
            .setV3SigningEnabled(true)
            .build()
            .sign();
    }
}
