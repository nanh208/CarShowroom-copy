package com.ares.shop.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Cache TTL ngắn trong bộ nhớ cho các API công khai (danh mục, sản phẩm, banner, cấu hình giao diện),
 * kiểm tra cache trước khi mở transaction DB để cache hit không tốn round-trip sang SQL Server từ xa.
 */
@Service
public class PublicCatalogCacheService {
    private record Entry(Object value, Instant expiresAt) {}

    private final boolean enabled;
    private final TransactionTemplate readTx;
    private final Map<String, Entry> store = new ConcurrentHashMap<>();

    public PublicCatalogCacheService(boolean enabled) {
        this(enabled, null);
    }

    @Autowired
    public PublicCatalogCacheService(@Value("${app.cache.public.enabled:true}") boolean enabled,
                                     @org.springframework.lang.Nullable PlatformTransactionManager transactions) {
        this.enabled = enabled;
        if (transactions != null) {
            this.readTx = new TransactionTemplate(transactions);
            this.readTx.setReadOnly(true);
        } else {
            this.readTx = null;
        }
    }

    @SuppressWarnings("unchecked")
    public <T> T getOrLoad(String key, Duration ttl, Supplier<T> loader) {
        if (!enabled || key == null) {
            return runReadOnly(loader);
        }
        Instant now = Instant.now();
        Entry current = store.get(key);
        if (current != null && !now.isAfter(current.expiresAt())) {
            return (T) current.value();
        }
        T loaded = runReadOnly(loader);
        if (store.size() > 500) {
            store.entrySet().removeIf(e -> now.isAfter(e.getValue().expiresAt()));
            if (store.size() > 500) store.clear();
        }
        store.put(key, new Entry(loaded, now.plus(ttl)));
        return loaded;
    }

    private <T> T runReadOnly(Supplier<T> loader) {
        if (readTx == null) return loader.get();
        return readTx.execute(status -> loader.get());
    }

    public void evictAll() {
        store.clear();
    }

    public void evictPrefix(String prefix) {
        if (prefix != null) {
            store.keySet().removeIf(k -> k.startsWith(prefix));
        }
    }
}
