package com.ares.shop.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Predicate;

/** Reserve a unique numeric suffix while retaining the existing TS/AU + 14 digits format. */
public final class OrderCodes {
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("yyMMddHHmmss");
    private static final ConcurrentHashMap<String,AtomicLong> SEQUENCES=new ConcurrentHashMap<>();
    private OrderCodes() {}
    public static String next(String prefix,Predicate<String> exists) {
        if (!"TS".equals(prefix)&&!"AU".equals(prefix)) throw new IllegalArgumentException("Unsupported order prefix");
        var sequence=SEQUENCES.computeIfAbsent(prefix,key->new AtomicLong());
        while (true) {
            long current=Long.parseLong(TIME.format(LocalDateTime.now()))*100;
            long number=sequence.updateAndGet(previous->Math.max(current,previous+1));
            String code=prefix+String.format(java.util.Locale.ROOT,"%014d",number);
            if (!exists.test(code)) return code;
        }
    }
}
