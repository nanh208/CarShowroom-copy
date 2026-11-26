package com.ares.shop.web;

import com.ares.shop.service.payment.ZaloPaySandboxService;
import com.ares.shop.service.payment.ZaloPaySandboxService.Channel;
import com.ares.shop.service.payment.ZaloPaySandboxService.Checkout;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payment/zalopay-sandbox")
public class ZaloPaySandboxController {
    private final ZaloPaySandboxService sandbox;

    public ZaloPaySandboxController(ZaloPaySandboxService sandbox) { this.sandbox = sandbox; }

    public record CreateRequest(long amount, Channel channel) {}

    @PostMapping
    public ResponseEntity<Checkout> create(@RequestBody CreateRequest request) {
        Channel channel = request.channel() == null ? Channel.ALL : request.channel();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .body(sandbox.create(Current.user().id, request.amount(), channel));
    }

    @GetMapping
    public ResponseEntity<Checkout> current(@RequestParam(defaultValue = "ALL") Channel channel) {
        Checkout checkout = sandbox.current(Current.user().id, channel);
        if (checkout == null) return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(checkout);
    }
}
