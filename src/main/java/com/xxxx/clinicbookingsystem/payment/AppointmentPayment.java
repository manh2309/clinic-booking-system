package com.xxxx.clinicbookingsystem.payment;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "appointment_payments")
@Getter
@NoArgsConstructor
public class AppointmentPayment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private Long appointmentId;
    private long amountVnd;
    private LocalDateTime createdAt;
    private LocalDateTime paidAt;
    private String providerTransaction;

    AppointmentPayment(Long appointmentId, long amountVnd, LocalDateTime createdAt) {
        this.appointmentId = appointmentId;
        this.amountVnd = amountVnd;
        this.createdAt = createdAt;
    }

    void confirm(String transaction, LocalDateTime confirmedAt) {
        this.providerTransaction = transaction;
        this.paidAt = confirmedAt;
    }

    void renew(long amountVnd, LocalDateTime renewedAt) {
        this.amountVnd = amountVnd;
        this.createdAt = renewedAt;
    }
}
