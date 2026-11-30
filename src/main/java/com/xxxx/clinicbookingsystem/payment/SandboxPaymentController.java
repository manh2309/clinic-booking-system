package com.xxxx.clinicbookingsystem.payment;

import com.xxxx.clinicbookingsystem.common.response.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequiredArgsConstructor
@ConditionalOnProperty(name = "clinic.payment.sandbox-enabled", havingValue = "true")
public class SandboxPaymentController {
    private final SandboxPaymentService payments;

    @PostMapping("/api/v1/patient/me/appointments/{appointmentId}/checkout")
    public ApiResponse<SandboxPaymentService.Checkout> checkout(@PathVariable long appointmentId, HttpServletRequest request) {
        return ApiResponse.success(payments.checkout(appointmentId, request.getRemoteAddr()));
    }

    @GetMapping("/api/v1/payments/vnpay/ipn")
    public Map<String, String> ipn(@RequestParam Map<String, String> params) {
        String code = payments.acknowledge(params);
        return Map.of("RspCode", code, "Message", "00".equals(code) ? "Confirm Success" : "Rejected or already confirmed");
    }
}
