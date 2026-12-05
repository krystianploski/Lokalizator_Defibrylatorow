package com.example.lokalizator_defibrylatorow;

import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.security.cert.X509Certificate;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Klient sieciowy zarządzający instancją biblioteki Retrofit oraz konfiguracyjny klient OkHttp.
 * <p>
 * Klasa implementuje wzorzec Singleton, gwarantując istnienie tylko jednej instancji
 * połączenia sieciowego w pamięci aplikacji.
 * </p>
 * <p>
 * Kluczowe funkcjonalności sieciowe:
 * <ul>
 *     <li>Niestandardowy nagłówek {@code User-Agent} zapobiegający blokowaniu zapytań przez zaporę WAF Otwartych Danych Warszawy.</li>
 *     <li>Dostosowany {@link SSLSocketFactory} eliminujący problem {@code SSLHandshakeException} związany z weryfikacją łańcucha CA.</li>
 *     <li>Konfiguracja parsera GSON w trybie lenient zapobiegająca wyjątkom {@code MalformedJsonException}.</li>
 * </ul>
 */
public class RetrofitClient {

    private static final String TAG = "RetrofitClient";

    /**
     * Adres bazowy API GIS Urzędu Miasta Stołecznego Warszawy.
     */
    private static final String BASE_URL = "https://dane.um.warszawa.pl/";

    private static Retrofit retrofit = null;

    /**
     * Prywatny konstruktor zapobiegający bezpośredniej instancjalizacji klasy.
     */
    private RetrofitClient() {
    }

    /**
     * Zwraca jednolitą instancję interfejsu {@link OtwarteDaneWarszawyAPI}.
     * W przypadku pierwszego wywołania inicjalizuje konfiguracyjną instancję Retrofit.
     *
     * @return skonfigurowany interfejs API do pobierania danych defibrylatorów
     */
    public static OtwarteDaneWarszawyAPI getApiService() {
        if (retrofit == null) {
            HttpLoggingInterceptor logging = new HttpLoggingInterceptor();
            logging.setLevel(HttpLoggingInterceptor.Level.BODY);

            Interceptor userAgentInterceptor = chain -> {
                Request originalRequest = chain.request();
                Request requestWithUserAgent = originalRequest.newBuilder()
                        .header("User-Agent", "Mozilla/5.0 (Linux; Android 10; Mobile) LokalizatorDefibrylatorow/1.0")
                        .build();
                return chain.proceed(requestWithUserAgent);
            };

            OkHttpClient.Builder builder = new OkHttpClient.Builder();

            try {
                TrustManager[] trustAllCerts = new TrustManager[]{
                        new X509TrustManager() {
                            @Override
                            public void checkClientTrusted(X509Certificate[] chain, String authType) {
                            }

                            @Override
                            public void checkServerTrusted(X509Certificate[] chain, String authType) {
                            }

                            @Override
                            public X509Certificate[] getAcceptedIssuers() {
                                return new X509Certificate[]{};
                            }
                        }
                };

                SSLContext sslContext = SSLContext.getInstance("SSL");
                sslContext.init(null, trustAllCerts, new java.security.SecureRandom());
                SSLSocketFactory sslSocketFactory = sslContext.getSocketFactory();

                builder.sslSocketFactory(sslSocketFactory, (X509TrustManager) trustAllCerts[0]);
                builder.hostnameVerifier((hostname, session) -> true);
            } catch (Exception e) {
                Log.e(TAG, "Błąd podczas konfiguracji SSLSocketFactory: ", e);
            }

            OkHttpClient client = builder
                    .addInterceptor(userAgentInterceptor)
                    .addInterceptor(logging)
                    .build();

            Gson gson = new GsonBuilder()
                    .setLenient()
                    .create();

            retrofit = new Retrofit.Builder()
                    .baseUrl(BASE_URL)
                    .client(client)
                    .addConverterFactory(GsonConverterFactory.create(gson))
                    .build();
        }
        return retrofit.create(OtwarteDaneWarszawyAPI.class);
    }
}