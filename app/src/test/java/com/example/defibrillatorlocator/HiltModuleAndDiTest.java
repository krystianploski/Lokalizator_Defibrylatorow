package com.example.defibrillatorlocator;

import com.example.defibrillatorlocator.data.api.WarsawOpenDataApi;
import com.example.defibrillatorlocator.data.local.dao.AedDao;
import com.example.defibrillatorlocator.data.repository.DefibrillatorRepository;
import com.example.defibrillatorlocator.di.NetworkModule;
import com.example.defibrillatorlocator.ui.map.MainViewModel;
import com.google.gson.Gson;

import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.List;

import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.X509TrustManager;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Retrofit;

import static org.junit.Assert.*;

public class HiltModuleAndDiTest {

    private NetworkModule networkModule;

    @Before
    public void setUp() {
        networkModule = new NetworkModule();
    }

    @Test
    public void testNetworkModuleProvidesNonNullInstances() {
        HttpLoggingInterceptor loggingInterceptor = networkModule.provideLoggingInterceptor();
        assertNotNull(loggingInterceptor);

        Interceptor headersInterceptor = networkModule.provideHeadersInterceptor();
        assertNotNull(headersInterceptor);

        X509TrustManager trustManager = networkModule.provideTrustManager();
        assertNotNull(trustManager);

        SSLSocketFactory sslSocketFactory = networkModule.provideSSLSocketFactory(trustManager);
        assertNotNull(sslSocketFactory);

        OkHttpClient client = networkModule.provideOkHttpClient(headersInterceptor, loggingInterceptor, sslSocketFactory, trustManager);
        assertNotNull(client);
        assertEquals(12000, client.connectTimeoutMillis());
        assertEquals(18000, client.readTimeoutMillis());

        Gson gson = networkModule.provideGson();
        assertNotNull(gson);

        Retrofit retrofit = networkModule.provideRetrofit(client, gson);
        assertNotNull(retrofit);
        assertEquals("https://dane.um.warszawa.pl/", retrofit.baseUrl().toString());

        WarsawOpenDataApi api = networkModule.provideWarsawOpenDataApi(retrofit);
        assertNotNull(api);
    }

    @Test
    public void testRepositoryConstructorInjectionForTesting() {
        WarsawOpenDataApi fakeApi = token -> null;
        AedDao fakeDao = new StubAedDao();

        DefibrillatorRepository repository = new DefibrillatorRepository(fakeApi, fakeDao);
        assertNotNull(repository);
        assertFalse(repository.hasCachedData());
    }

    @Test
    public void testViewModelConstructorInjectionForTesting() {
        DefibrillatorRepository repository = new DefibrillatorRepository(null, null);
        MainViewModel viewModel = new MainViewModel(repository);

        assertNotNull(viewModel);
        assertNotNull(viewModel.getDefibrillatorsLiveData());
        assertNotNull(viewModel.getIsFavoritesFilterActiveLiveData());
    }

    private static class StubAedDao implements AedDao {
        @Override
        public List<com.example.defibrillatorlocator.data.local.entity.AedEntity> getAllAedsSync() {
            return Collections.emptyList();
        }

        @Override
        public androidx.lifecycle.LiveData<List<com.example.defibrillatorlocator.data.local.entity.AedEntity>> getAllAedsLiveData() {
            return null;
        }

        @Override
        public List<com.example.defibrillatorlocator.data.local.entity.AedEntity> getFavoriteAedsSync() {
            return Collections.emptyList();
        }

        @Override
        public androidx.lifecycle.LiveData<List<com.example.defibrillatorlocator.data.local.entity.AedEntity>> getFavoriteAedsLiveData() {
            return null;
        }

        @Override
        public List<String> getFavoriteIdsSync() {
            return Collections.emptyList();
        }

        @Override
        public com.example.defibrillatorlocator.data.local.entity.AedEntity getAedById(String id) {
            return null;
        }

        @Override
        public void insertAll(List<com.example.defibrillatorlocator.data.local.entity.AedEntity> aeds) {
        }

        @Override
        public void insert(com.example.defibrillatorlocator.data.local.entity.AedEntity aed) {
        }

        @Override
        public void update(com.example.defibrillatorlocator.data.local.entity.AedEntity aed) {
        }

        @Override
        public void updateFavoriteStatus(String id, boolean isFavorite) {
        }

        @Override
        public void deleteAll() {
        }
    }
}
