package com.ares.shop.payment;

import com.ares.shop.model.CustomerOrder;
import com.ares.shop.service.VnPayService;
import com.ares.shop.service.payment.PaymentProps;
import org.junit.jupiter.api.Test;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class VnPayChannelTest {
    final PaymentProps props = new PaymentProps();
    VnPayChannelTest() {
        props.vnpayEnabled=true; props.vnpayTmnCode="TESTMERCHANT"; props.vnpayHashSecret="test-signing-key";
        props.vnpayPayUrl="https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
        props.publicBaseUrl="https://backend.example.test";
    }
    CustomerOrder order() { CustomerOrder o=new CustomerOrder();o.code="TS2611190001";return o; }
    Map<String,String> query(String url) {
        Map<String,String> p=new HashMap<>();
        for(String pair:URI.create(url).getRawQuery().split("&")) {
            String[] kv=pair.split("=",2);
            p.put(URLDecoder.decode(kv[0],StandardCharsets.UTF_8),URLDecoder.decode(kv[1],StandardCharsets.UTF_8));
        }
        return p;
    }
    @Test void allChannelsAreIncludedInTheSignedProviderUrl() {
        VnPayService gateway=new VnPayService(props);
        for(String channel:List.of("","VNBANK","INTCARD","VNPAYQR")) {
            Map<String,String> p=query(gateway.createPaymentUrlForChannel(order(),480_000,"::1",channel));
            assertEquals("48000000",p.get("vnp_Amount"));
            assertEquals("https://backend.example.test/api/payment/vnpay/return",p.get("vnp_ReturnUrl"));
            assertEquals(channel.isEmpty()?null:channel,p.get("vnp_BankCode"));
            assertTrue(gateway.verify(p));
            p.put("vnp_BankCode","TAMPERED");assertFalse(gateway.verify(p));
        }
    }
    @Test void unsupportedChannelsAndInvalidAmountsCannotCreateARequest() {
        VnPayService gateway=new VnPayService(props);
        assertThrows(IllegalArgumentException.class,()->gateway.createPaymentUrlForChannel(order(),480_000,"127.0.0.1","FAKE"));
        assertThrows(IllegalArgumentException.class,()->gateway.createPaymentUrlForChannel(order(),0,"127.0.0.1","VNBANK"));
        assertThrows(IllegalArgumentException.class,()->gateway.createPaymentUrlForChannel(order(),Long.MAX_VALUE,"127.0.0.1","VNPAYQR"));
    }
    @Test void sandboxCanDisableDirectTransfersEvenWhenBankDetailsExist() {
        props.bankBin="970415";props.bankAccountNo="test-account";props.bankQrEnabled=true;
        assertTrue(props.bankConfigured());
        props.bankQrEnabled=false;
        assertFalse(props.bankConfigured());
        assertEquals("",props.vietQrUrl("TS2611190001",480_000));
    }
}
