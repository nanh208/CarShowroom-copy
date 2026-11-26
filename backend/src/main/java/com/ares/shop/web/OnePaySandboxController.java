package com.ares.shop.web;

import com.ares.shop.service.payment.OnePaySandboxService;
import com.ares.shop.service.payment.OnePaySandboxService.Channel;
import com.ares.shop.service.payment.OnePaySandboxService.Checkout;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/payment/onepay-sandbox")
public class OnePaySandboxController {
    private final OnePaySandboxService sandbox;

    public OnePaySandboxController(OnePaySandboxService sandbox) {
        this.sandbox = sandbox;
    }

    public record CreateRequest(long amount, Channel channel) {}

    @PostMapping
    public ResponseEntity<Checkout> create(@RequestBody CreateRequest request, HttpServletRequest client) {
        Checkout checkout = sandbox.create(Current.user().id, request.amount(), request.channel(), client.getRemoteAddr());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(checkout);
    }

    @GetMapping
    public ResponseEntity<Checkout> current(@RequestParam Channel channel,
                                            @RequestParam(defaultValue = "false") boolean refresh) {
        Checkout checkout = sandbox.current(Current.user().id, channel, refresh);
        if (checkout == null) return ResponseEntity.noContent().cacheControl(CacheControl.noStore()).build();
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(checkout);
    }
}
