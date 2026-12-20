package com.xxxx.clinicbookingsystem.payment;

import com.xxxx.clinicbookingsystem.appointment.repository.AppointmentRepository;
import com.xxxx.clinicbookingsystem.auth.security.CurrentAccount;
import com.xxxx.clinicbookingsystem.common.enums.AppointmentStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import com.xxxx.clinicbookingsystem.common.exception.AppException;
import com.xxxx.clinicbookingsystem.common.exception.ErrorCode;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;


import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.HexFormat;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Service
@ConditionalOnProperty(name = "clinic.payment.sandbox-enabled", havingValue = "true")
public class SandboxPaymentService {
    private static final String CHECKOUT = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
    private static final DateTimeFormatter VNP_DATE = DateTimeFormatter.ofPattern("uuuuMMddHHmmss");
    private static final int CHECKOUT_MINUTES = 15;

    private final AppointmentRepository appointments;
    private final AppointmentPaymentRepository payments;
    private final CurrentAccount current;
    private final Clock clock;
    private final String merchant;
    private final String secret;
    private final String returnUrl;
    private final long fee;

    public SandboxPaymentService(
            AppointmentRepository appointments, AppointmentPaymentRepository payments,
            CurrentAccount current, Clock clock,
            @Value("${clinic.payment.merchant:}") String merchant,
            @Value("${clinic.payment.secret:}") String secret,
            @Value("${clinic.payment.return-url:}") String returnUrl,
            @Value("${clinic.payment.fee-vnd:0}") long fee) {
        this.appointments = appointments;
        this.payments = payments;
        this.current = current;
        this.clock = clock;
        this.merchant = merchant;
        this.secret = secret;
        this.returnUrl = returnUrl;
        this.fee = fee;
        if (!merchant.matches("[A-Za-z0-9]{8}") || secret.isBlank()
                || !returnUrl.startsWith("https://") || fee < 5000 || fee > 999_999_999L) {
            throw new IllegalArgumentException("Cần cấu hình mã merchant thử nghiệm, khóa, URL HTTPS và phí hợp lệ.");
        }
    }

    public record Checkout(long amountVnd, String status, String checkoutUrl) {}

    @Transactional
    public Checkout checkout(long appointmentId, String clientAddress) {
        var appointment = appointments.lockById(appointmentId)
                .filter(value -> value.getPatient().getId().equals(current.id()))
                .orElseThrow(() -> new AppException(ErrorCode.APPOINTMENT_NOT_FOUND));
        if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
            throw new AppException(ErrorCode.INVALID_APPOINTMENT_STATUS);
        }
        var now = LocalDateTime.now(clock);
        var payment = payments.lockByAppointmentId(appointmentId).orElseGet(() ->
                payments.saveAndFlush(new AppointmentPayment(appointmentId, fee, now)));
        if (payment.getPaidAt() != null) {
            return new Checkout(payment.getAmountVnd(), "PAID", null);
        }
        var validUntil = payment.getCreatedAt().plusMinutes(CHECKOUT_MINUTES);
        if (!now.isBefore(validUntil)) {
            payment.renew(fee, now);
            payments.saveAndFlush(payment);
            validUntil = now.plusMinutes(CHECKOUT_MINUTES);
        }

        var params = new TreeMap<String, String>();
        params.put("vnp_Version", "2.1.0");
        params.put("vnp_Command", "pay");
        params.put("vnp_TmnCode", merchant);
        params.put("vnp_Amount", Long.toString(payment.getAmountVnd() * 100));
        params.put("vnp_CurrCode", "VND");
        params.put("vnp_BankCode", "VNPAYQR");
        params.put("vnp_TxnRef", payment.getId().toString());
        params.put("vnp_OrderInfo", "Phi kham lich " + appointmentId);
        params.put("vnp_OrderType", "other");
        params.put("vnp_Locale", "vn");
        params.put("vnp_ReturnUrl", returnUrl);
        params.put("vnp_IpAddr", normalizeIp(clientAddress));
        params.put("vnp_CreateDate", VNP_DATE.format(payment.getCreatedAt()));
        params.put("vnp_ExpireDate", VNP_DATE.format(validUntil));
        String query = encoded(params);
        return new Checkout(payment.getAmountVnd(), "PENDING", CHECKOUT + "?" + query + "&vnp_SecureHash=" + sign(query));
    }

    @Transactional
    public Checkout confirmSandbox(long appointmentId) {
        var appointment = appointments.lockById(appointmentId)
                .filter(value -> value.getPatient().getId().equals(current.id()))
                .orElseThrow(() -> new AppException(ErrorCode.APPOINTMENT_NOT_FOUND));
        if (appointment.getStatus() != AppointmentStatus.COMPLETED) {
            throw new AppException(ErrorCode.INVALID_APPOINTMENT_STATUS);
        }
        var payment = payments.lockByAppointmentId(appointmentId)
                .orElseThrow(() -> new AppException(ErrorCode.INVALID_REQUEST));
        if (payment.getPaidAt() != null) {
            return new Checkout(payment.getAmountVnd(), "PAID", null);
        }
        var now = LocalDateTime.now(clock);
        if (!now.isBefore(payment.getCreatedAt().plusMinutes(CHECKOUT_MINUTES))) {
            payment.renew(fee, now);
            payments.saveAndFlush(payment);
        }
        var ipn = new TreeMap<String, String>();
        ipn.put("vnp_Amount", Long.toString(payment.getAmountVnd() * 100));
        ipn.put("vnp_BankCode", "VNPAYQR");
        ipn.put("vnp_Command", "pay");
        ipn.put("vnp_CurrCode", "VND");
        ipn.put("vnp_OrderInfo", "Phi kham lich " + appointmentId);
        ipn.put("vnp_PayDate", VNP_DATE.format(now));
        ipn.put("vnp_ResponseCode", "00");
        ipn.put("vnp_TmnCode", merchant);
        ipn.put("vnp_TransactionNo", "98" + String.format("%08d", payment.getId() % 100_000_000L));
        ipn.put("vnp_TransactionStatus", "00");
        ipn.put("vnp_TxnRef", payment.getId().toString());
        ipn.put("vnp_SecureHash", sign(encoded(ipn)));
        String code = acknowledge(ipn);
        if (!"00".equals(code) && !"02".equals(code)) {
            throw new AppException(ErrorCode.INVALID_REQUEST);
        }
        return new Checkout(payment.getAmountVnd(), "PAID", null);
    }

    @Transactional
    public String acknowledge(Map<String, String> received) {
        var params = new TreeMap<>(received);
        String hash = params.remove("vnp_SecureHash");
        params.remove("vnp_SecureHashType");
        params.entrySet().removeIf(entry -> !entry.getKey().startsWith("vnp_") || entry.getValue().isBlank());
        if (hash == null || !MessageDigest.isEqual(sign(encoded(params)).getBytes(StandardCharsets.US_ASCII),
                hash.toLowerCase(java.util.Locale.ROOT).getBytes(StandardCharsets.US_ASCII))) {
            return "97";
        }
        if (!merchant.equals(params.get("vnp_TmnCode"))) return "97";

        String reference = params.getOrDefault("vnp_TxnRef", "");
        if (!reference.matches("[1-9][0-9]{0,17}")) return "01";
        var payment = payments.lockById(Long.parseLong(reference)).orElse(null);
        if (payment == null) return "01";
        if (!Long.toString(payment.getAmountVnd() * 100).equals(params.get("vnp_Amount"))) return "04";
        if (payment.getPaidAt() != null) return "02";
        if (!"00".equals(params.get("vnp_ResponseCode")) || !"00".equals(params.get("vnp_TransactionStatus"))) {
            return "00";
        }
        String transaction = params.getOrDefault("vnp_TransactionNo", "");
        if (!transaction.matches("[1-9][0-9]{0,14}")) return "99";
        try {
            payment.confirm(transaction, LocalDateTime.parse(params.getOrDefault("vnp_PayDate", ""), VNP_DATE));
        } catch (DateTimeParseException ex) {
            return "99";
        }
        return "00";
    }

    private static String normalizeIp(String clientAddress) {
        if (clientAddress == null || clientAddress.isBlank()) return "127.0.0.1";
        String ip = clientAddress.split(",")[0].trim();
        return ("0:0:0:0:0:0:0:1".equals(ip) || "::1".equals(ip)) ? "127.0.0.1" : ip;
    }

    private static String encoded(Map<String, String> params) {
        return params.entrySet().stream()
                .map(field -> URLEncoder.encode(field.getKey(), StandardCharsets.UTF_8) + "="
                        + URLEncoder.encode(field.getValue(), StandardCharsets.UTF_8))
                .collect(Collectors.joining("&"));
    }

    private String sign(String data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA512");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA512"));
            return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Không tạo được chữ ký thanh toán.", e);
        }
    }
}
