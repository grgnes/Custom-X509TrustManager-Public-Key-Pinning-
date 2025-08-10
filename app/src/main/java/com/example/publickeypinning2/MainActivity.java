package com.example.publickeypinning2;

import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import okhttp3.*;

import javax.net.ssl.SSLContext;
import javax.net.ssl.X509TrustManager;
import java.io.IOException;
import java.security.SecureRandom;

public class MainActivity extends AppCompatActivity {

    private static final String HOST = "ecc384.badssl.com";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        try {
            X509TrustManager trustManager = CustomTrust.getTrustManager();
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, new X509TrustManager[]{trustManager}, new SecureRandom());

            OkHttpClient client = new OkHttpClient.Builder()
                    .sslSocketFactory(sslContext.getSocketFactory(), trustManager)
                    .build();

            Request request = new Request.Builder()
                    .url("https://" + HOST)
                    .build();

            client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    e.printStackTrace();
                }

                @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful()) {
                        String responseData = response.body().string();
                        System.out.println(responseData);
                    }
                }
            });

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
