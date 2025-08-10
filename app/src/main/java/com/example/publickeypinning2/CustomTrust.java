package com.example.publickeypinning2;

import android.util.Base64;
import java.security.MessageDigest;
import java.security.cert.X509Certificate;
import java.security.PublicKey;
import javax.net.ssl.X509TrustManager;
import java.security.cert.CertificateException;

public class CustomTrust {

    // Bu public key hash'ini https://ecc384.badssl.com için kendin çıkar.
    private static final String KNOWN_PUB_KEY_HASH = "Oj5LWt1SpS1jxaewVpKjyvQDYr7zr47B88H4qfHRZtw=";

    public static X509TrustManager getTrustManager() {
        return new X509TrustManager() {
            @Override
            public void checkClientTrusted(X509Certificate[] chain, String authType) {
                // Client doğrulama yapmıyoruz.
            }

            @Override
            public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
                try {
                    X509Certificate cert = chain[0];
                    PublicKey pubKey = cert.getPublicKey();

                    MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
                    byte[] pubKeyHash = sha256.digest(pubKey.getEncoded());
                    String base64Hash = Base64.encodeToString(pubKeyHash, Base64.NO_WRAP);

                    if (!KNOWN_PUB_KEY_HASH.equals(base64Hash)) {
                        throw new CertificateException("Public key hash eşleşmedi!");
                    }

                } catch (Exception e) {
                    throw new CertificateException("Public key doğrulaması başarısız!", e);
                }
            }

            @Override
            public X509Certificate[] getAcceptedIssuers() {
                return new X509Certificate[0];
            }
        };
    }
}
