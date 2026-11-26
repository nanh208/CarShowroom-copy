package com.ares.shop.config;

import com.ares.shop.service.OrderCodes;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;

class OrderCodesTest {
    @Test void concurrentOrdersKeepBankCompatibleFormatAndUniqueCodes()throws Exception {
        Set<String> codes=ConcurrentHashMap.newKeySet();
        try(var pool=Executors.newFixedThreadPool(8)) {
            List<Callable<Void>> tasks=new ArrayList<>();
            for(int i=0;i<1000;i++)tasks.add(()->{String code=OrderCodes.next("TS",ignored->false);assertTrue(code.matches("TS\\d{14}"));assertTrue(codes.add(code));return null;});
            for(var future:pool.invokeAll(tasks))future.get();
        }
        assertEquals(1000,codes.size());
    }
    @Test void existingDatabaseCodesAreSkipped() {
        AtomicInteger probes=new AtomicInteger();
        String code=OrderCodes.next("AU",candidate->probes.incrementAndGet()<=3);
        assertTrue(code.matches("AU\\d{14}"));assertEquals(4,probes.get());
    }
}
