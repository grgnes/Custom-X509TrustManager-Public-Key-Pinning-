## Custom X509TrustManager ile Public Key Pinning

Bu örnekte, **public key pinning** işlemi, `CustomTrust` sınıfında tanımlanmış özel bir `X509TrustManager` kullanılarak gerçekleştirilir.  
Sunucunun sertifikasından alınan public key’in **SHA-256 hash değeri**, uygulama içinde önceden tanımlanan güvenilir hash ile karşılaştırılır.  
Eğer hash değerleri eşleşirse TLS bağlantısına izin verilir; eşleşmezse `CertificateException` fırlatılarak bağlantı engellenir.  
Bu yaklaşım, OkHttp’nin `CertificatePinner` sınıfı yerine tamamen özelleştirilmiş bir sertifika doğrulama mekanizması kullanarak, sertifika sahteciliği ve MITM saldırılarına karşı ek bir güvenlik katmanı sağlar.

MainActivivty koduna baktığımızda ilk olarak,

Public key pinning işlemini gerçekleştirecek şekilde özelleştirilmiş bir X509TrustManager nesnesini CustomTrust sınıfından alınarak trustManager değişkenine atanır.

```java
X509TrustManager trustManager = CustomTrust.getTrustManager();
```

TLS (Transport Layer Security) protokolünü kullanacak bir SSLContext örneği oluşturulur; bu nesne, güvenli bağlantılar oluşturmak için kullanılır.

```java
SSLContext sslContext = SSLContext.getInstance("TLS");
```

SSL/TLS bağlantılarında kullanılacak özel X509TrustManager ile SSLContext nesnesini başlatılır ve güvenli rasgele sayı üretimi için SecureRandom kullanılır.

```java
sslContext.init(null, new X509TrustManager[]{trustManager}, new SecureRandom());
```

OkHttpClient nesnesi, özel SSLContext ve X509TrustManagerkullanılarak oluşturulur; böylece uygulama sadece belirli public key’e sahip sunucularla güvenli bağlantı kurar.

```java
OkHttpClient client = new OkHttpClient.Builder()
                    .sslSocketFactory(sslContext.getSocketFactory(), trustManager)
                    .build();
```

Belirttiğimiz Hostname adresine bir HTTP isteği oluşturulur ve bu isteği gönderilmeye hazır hale getirilir.

```java
Request request = new Request.Builder()
                    .url(HOSTNAME)
                    .build();
```

İstek arka planda asenkron şekilde gönderilir; eğer istek başarısız olursa hatayı yakalar ve yazdırır.

```java
client.newCall(request).enqueue(new Callback() {
                @Override
                public void onFailure(Call call, IOException e) {
                    e.printStackTrace();
                }
```

Son olarakta sunucudan başarılı bir yanıt gelirse içeriği yazdırılır, aksi halde hata kodunu ekrana basar.

```java
               @Override
                public void onResponse(Call call, Response response) throws IOException {
                    if (response.isSuccessful()) {
                        System.out.println("Başarılı:\n" + response.body().string());
                    } else {
                        System.out.println("Hata kodu: " + response.code());
                    }
                }
            });
```

Pinning yapılacak CustomTrust classında ise,

- echo | openssl s_client -connect ecc384.badssl.com:443 | openssl x509 > ecc384.pem -> geçici sertifika alınır.
- openssl x509 -in ecc384.pem -pubkey -noout  | openssl pkey -pubin -outform der | openssl dgst -sha256 -binary | openssl enc -base64 -> geçici sertifakanın public key’nin hash'alınır.

Public key hash’İi değişkene atanır.

```java
private static final String PublicKey = "Oj5LWt1SpS1jxaewVpKjyvQDYr7zr47B88H4qfHRZtw=";
```

Yeni bir X509TrustManager (sertifika kontrolcüsü) tanımlıyor ve aşağıda 3 ana fonksiyonunu override edilir.

```java
Yeni bir X509TrustManager (sertifika kontrolcüsü) tanımlıyor ve aşağıda 3 ana fonksiyonunu override ediyor.
```

Bu sadece sunucuya bağlanırken değil, sunucuya istemci olarak bağlandığımız durumlar içindir. İstemci tarafında olduğumuzdan bu kısmı boş bırakılır.

```java
 public void checkClientTrusted(X509Certificate[] chain, String authType) {
                // Client doğrulama yapmıyoruz.
            }
```

Burada bağlantı kurulan sunucunun sertifikası kontrol edilir.

```java
public void checkServerTrusted(X509Certificate[] chain, String authType) throws CertificateException {
                try {
                    X509Certificate cert = chain[0];
                    PublicKey pubKey = cert.getPublicKey();

                    MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
                    byte[] pubKeyHash = sha256.digest(pubKey.getEncoded());
                    String base64Hash = Base64.encodeToString(pubKeyHash, Base64.NO_WRAP);

                    if (!PublicKey.equals(base64Hash)) {
                        throw new CertificateException("Public key hash eşleşmedi!");
                    }

                } catch (Exception e) {
                    throw new CertificateException("Public key doğrulaması başarısız!", e);
                }
            }
```

X509Certificate cert = chain[0]; → sunucudan gelen sertifika alınır ve cert değişkenine atanır.

PublicKey pubKey = cert.getPublicKey(); → sertifikanın public key’i çıkartılır.

MessageDigest sha256 = MessageDigest.getInstance("SHA-256");

byte[] pubKeyHash = sha256.digest(pubKey.getEncoded());

→ Public key’in sha256 hash’i hesaplanır.

String base64Hash = Base64.encodeToString(pubKeyHash, Base64.NO_WRAP); → Hesaplanan hash değer base64 formatına çevrilir.

Eğer bu hesaplanan base64 hash’i verdiğimiz PublicKey değerine eşit değilse, başarısız olur.