package com.xxxx.clinicbookingsystem.payment;

import com.xxxx.clinicbookingsystem.common.response.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PaymentAvailabilityController {
    private final boolean enabled;

    public PaymentAvailabilityController(@Value("${clinic.payment.sandbox-enabled:false}") boolean enabled) {
        this.enabled = enabled;
    }

    @GetMapping("/api/v1/patient/me/payment-availability")
    public ApiResponse<Boolean> availability() {
        return ApiResponse.success(enabled);
    }
}
