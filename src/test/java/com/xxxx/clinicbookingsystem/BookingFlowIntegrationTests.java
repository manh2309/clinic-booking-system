package com.xxxx.clinicbookingsystem;

import com.xxxx.clinicbookingsystem.account.entity.Account;
import com.xxxx.clinicbookingsystem.account.repository.AccountRepository;
import com.xxxx.clinicbookingsystem.appointment.dto.*;
import com.xxxx.clinicbookingsystem.appointment.service.AppointmentService;
import com.xxxx.clinicbookingsystem.appointment.repository.AppointmentRepository;
import com.xxxx.clinicbookingsystem.auth.security.CustomUserDetails;
import com.xxxx.clinicbookingsystem.common.enums.AppointmentStatus;
import com.xxxx.clinicbookingsystem.common.exception.*;
import com.xxxx.clinicbookingsystem.doctor.entity.Doctor;
import com.xxxx.clinicbookingsystem.doctor.repository.DoctorRepository;
import com.xxxx.clinicbookingsystem.role.entity.Role;
import com.xxxx.clinicbookingsystem.role.repository.RoleRepository;
import com.xxxx.clinicbookingsystem.schedule.dto.*;
import com.xxxx.clinicbookingsystem.schedule.service.ScheduleService;
import com.xxxx.clinicbookingsystem.schedule.entity.SlotStatus;
import com.xxxx.clinicbookingsystem.schedule.repository.ScheduleSlotRepository;
import com.xxxx.clinicbookingsystem.specialty.entity.Specialty;
import com.xxxx.clinicbookingsystem.specialty.repository.SpecialtyRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;

import java.time.LocalDateTime;
import java.util.concurrent.*;

import static org.assertj.core.api.Assertions.*;

@SpringBootTest(properties = { "clinic.payment.sandbox-enabled=true", "clinic.payment.merchant=TEST0001", "clinic.payment.secret=fixture-only-secret", "clinic.payment.return-url=https://example.test/appointments", "clinic.payment.fee-vnd=50000" })
@ActiveProfiles("test")
class BookingFlowIntegrationTests {
    @Autowired ScheduleService scheduleService;
    @Autowired AppointmentService appointmentService;
    @Autowired AccountRepository accountRepository;
    @Autowired RoleRepository roleRepository;
    @Autowired SpecialtyRepository specialtyRepository;
    @Autowired DoctorRepository doctorRepository;
    @Autowired AppointmentRepository appointmentRepository;
    @Autowired com.xxxx.clinicbookingsystem.appointment.controller.AdminAppointmentReportController reports;
    @Autowired ScheduleSlotRepository slotRepository;
    @Autowired com.xxxx.clinicbookingsystem.payment.SandboxPaymentService paymentService;

    @ParameterizedTest
    @CsvSource({
            "false, true, true",
            "true, false, true",
            "true, true, false",
            "true, true, true"
    })
    void bookingChecksDoctorAvailabilityAndPersistsOnlyOnSuccess(
            boolean doctorActive, boolean accountActive, boolean specialtyActive) throws java.io.IOException, java.security.GeneralSecurityException {
        String suffix = doctorActive + "_" + accountActive + "_" + specialtyActive;
        Account doctorAccount = account("availability_doctor_" + suffix,
                roleRepository.findByRoleName("DOCTOR").orElseThrow());
        Account patient = account("availability_patient_" + suffix,
                roleRepository.findByRoleName("PATIENT").orElseThrow());
        Specialty specialty = new Specialty();
        specialty.setName("Availability " + suffix);
        specialty = specialtyRepository.save(specialty);
        Doctor doctor = new Doctor();
        doctor.setAccount(doctorAccount);
        doctor.setSpecialty(specialty);
        doctor.setFullName("Doctor Availability");
        doctor = doctorRepository.save(doctor);

        try {
            authenticate(doctorAccount);
            LocalDateTime start = LocalDateTime.now().plusDays(3)
                    .withHour(9).withMinute(0).withSecond(0).withNano(0);
            Long slotId = scheduleService.create(new CreateScheduleRequest(start, start.plusMinutes(30)))
                    .slots().get(0).id();
            doctor.setActive(doctorActive);
            doctorRepository.saveAndFlush(doctor);
            doctorAccount.setIsActive(accountActive);
            accountRepository.saveAndFlush(doctorAccount);
            specialty.setActive(specialtyActive);
            specialtyRepository.saveAndFlush(specialty);

            authenticate(patient);
            long appointmentsBefore = appointmentRepository.count();
            if (doctorActive && accountActive && specialtyActive) {
                AppointmentResponse response = appointmentService.book(new CreateAppointmentRequest(slotId));
                assertThat(response.status()).isEqualTo(AppointmentStatus.PENDING);
                assertThat(appointmentRepository.count()).isEqualTo(appointmentsBefore + 1);
                assertThat(appointmentRepository.findById(response.id()).orElseThrow().getStatus())
                        .isEqualTo(AppointmentStatus.PENDING);
                assertThat(slotRepository.findById(slotId).orElseThrow().getStatus()).isEqualTo(SlotStatus.BOOKED);
                assertThatThrownBy(() -> reports.daily(start.toLocalDate(), start.toLocalDate(), null))
                        .isInstanceOf(org.springframework.security.access.AccessDeniedException.class);
                var adminRole = roleRepository.findByRoleName("ADMIN").orElseThrow();
                authenticate(account("availability_admin_" + suffix, adminRole));
                var day = start.toLocalDate();
                var summary = reports.daily(day, day, null).getData();
                assertThat(summary).anyMatch(row -> row.day().equals(day)
                        && row.status() == AppointmentStatus.PENDING && row.total() >= 1);
                assertThat(reports.daily(day, day, doctor.getId()).getData()).anyMatch(row -> row.day().equals(day)
                        && row.status() == AppointmentStatus.PENDING && row.total() == 1);
                assertThat(reports.daily(day, day, -1L).getData()).isEmpty();
                try (var workbook = new org.apache.poi.xssf.usermodel.XSSFWorkbook(
                        new java.io.ByteArrayInputStream(reports.export(day, day, doctor.getId()).getBody()))) {
                    var sheet = workbook.getSheetAt(0);
                    assertThat(sheet.getRow(0).getCell(0).getStringCellValue()).contains("BÁO CÁO THỐNG KÊ LỊCH HẸN");
                    assertThat(sheet.getRow(2).getCell(2).getStringCellValue()).isEqualTo("Mã bác sĩ");
                    assertThat(sheet.getRow(2).getCell(3).getNumericCellValue()).isEqualTo((double) doctor.getId());
                    assertThat(sheet.getLastRowNum()).isEqualTo(6);
                    assertThat(workbook.getSheet("Doanh thu thử nghiệm")).isNotNull();
                    var row = sheet.getRow(5);
                    assertThat(row.getCell(0).getStringCellValue()).isEqualTo(day.toString());
                    assertThat(row.getCell(1).getStringCellValue()).isEqualTo(AppointmentStatus.PENDING.name());
                    assertThat(row.getCell(2).getStringCellValue()).isEqualTo("Chờ xác nhận");
                    assertThat(row.getCell(3).getNumericCellValue()).isEqualTo(1.0);
                    assertThat(sheet.getRow(6).getCell(3).getCellFormula()).isEqualTo("SUM(D6:D6)");
                    assertThat(sheet.getRow(6).getCell(3).getNumericCellValue()).isEqualTo(1.0);
                }
                authenticate(patient);
                assertThatThrownBy(() -> paymentService.checkout(response.id(), "127.0.0.1"))
                        .isInstanceOf(AppException.class);
                var completed = appointmentRepository.findById(response.id()).orElseThrow();
                completed.setStatus(AppointmentStatus.COMPLETED);
                appointmentRepository.saveAndFlush(completed);
                assertThat(appointmentService.mine(0, 10).content().get(0).paid()).isFalse();
                var checkout = paymentService.checkout(response.id(), "0:0:0:0:0:0:0:1");
                assertThat(checkout.checkoutUrl()).startsWith("https://sandbox.vnpayment.vn/")
                        .contains("vnp_BankCode=VNPAYQR")
                        .contains("vnp_IpAddr=127.0.0.1");
                assertThat(paymentService.checkout(response.id(), "127.0.0.1").checkoutUrl())
                        .isEqualTo(checkout.checkoutUrl());
                var fields = new java.util.TreeMap<String, String>();
                fields.put("vnp_TmnCode", "TEST0001");
                fields.put("vnp_TxnRef", checkout.checkoutUrl().split("vnp_TxnRef=")[1].split("&")[0]);
                fields.put("vnp_Amount", "5000000");
                fields.put("vnp_ResponseCode", "00");
                fields.put("vnp_TransactionStatus", "00");
                fields.put("vnp_TransactionNo", "9374081");
                fields.put("vnp_PayDate", day.format(java.time.format.DateTimeFormatter.BASIC_ISO_DATE) + "094500");
                fields.put("vnp_SecureHash", "invalid");
                assertThat(paymentService.acknowledge(fields)).isEqualTo("97");
                assertThat(paymentService.confirmSandbox(response.id()).status()).isEqualTo("PAID");
                assertThat(paymentService.confirmSandbox(response.id()).status()).isEqualTo("PAID");
                assertThat(appointmentService.mine(0, 10).content().get(0).paid()).isTrue();
                assertThat(paymentService.checkout(response.id(), "127.0.0.1").status()).isEqualTo("PAID");
                authenticate(account("revenue_admin_" + suffix, adminRole));
                var paidDay = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
                assertThat(reports.revenue(paidDay, paidDay, doctor.getId()).getData()).anyMatch(row ->
                        row.day().equals(paidDay) && row.count() == 1 && row.amountVnd() == 50000);
                assertThat(reports.revenue(paidDay, paidDay, -1L).getData()).isEmpty();
            } else {
                assertThatThrownBy(() -> appointmentService.book(new CreateAppointmentRequest(slotId)))
                        .isInstanceOfSatisfying(AppException.class, error -> {
                            assertThat(error.getErrorCode()).isEqualTo(ErrorCode.DOCTOR_NOT_AVAILABLE);
                            assertThat(error.getErrorCode().getCode()).isEqualTo(2007);
                            assertThat(error.getErrorCode().getHttpStatus().value()).isEqualTo(409);
                        });
                assertThat(appointmentRepository.count()).isEqualTo(appointmentsBefore);
                assertThat(slotRepository.findById(slotId).orElseThrow().getStatus()).isEqualTo(SlotStatus.AVAILABLE);
            }
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    @Test
    void completeBookingFlowAndPreventDuplicateSlot() {
        Role doctorRole = roleRepository.findByRoleName("DOCTOR").orElseThrow();
        Role patientRole = roleRepository.findByRoleName("PATIENT").orElseThrow();
        Account doctorAccount = account("doctor_flow", doctorRole);
        Account patientOne = account("patient_one", patientRole);
        Account patientTwo = account("patient_two", patientRole);

        Specialty specialty = new Specialty();
        specialty.setName("Cardiology");
        specialty = specialtyRepository.save(specialty);
        Doctor doctor = new Doctor();
        doctor.setAccount(doctorAccount);
        doctor.setSpecialty(specialty);
        doctor.setFullName("Doctor Flow");
        doctor = doctorRepository.save(doctor);

        authenticate(doctorAccount);
        LocalDateTime start = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        ScheduleResponse schedule = scheduleService.create(new CreateScheduleRequest(start, start.plusHours(1)));
        assertThat(schedule.slots()).hasSize(2);
        assertThatThrownBy(() -> scheduleService.create(new CreateScheduleRequest(start.plusMinutes(30), start.plusHours(2))))
                .isInstanceOfSatisfying(AppException.class,
                        error -> assertThat(error.getErrorCode()).isEqualTo(ErrorCode.SCHEDULE_OVERLAPPED));

        Long slotId = schedule.slots().get(0).id();
        authenticate(patientOne);
        AppointmentResponse appointment = appointmentService.book(new CreateAppointmentRequest(slotId));
        assertThat(appointment.status()).isEqualTo(AppointmentStatus.PENDING);

        authenticate(patientTwo);
        assertThatThrownBy(() -> appointmentService.book(new CreateAppointmentRequest(slotId)))
                .isInstanceOfSatisfying(AppException.class,
                        error -> assertThat(error.getErrorCode()).isEqualTo(ErrorCode.SLOT_ALREADY_BOOKED));

        authenticate(doctorAccount);
        AppointmentResponse confirmed = appointmentService.updateStatus(appointment.id(),
                new UpdateAppointmentStatusRequest(AppointmentStatus.CONFIRMED));
        assertThat(confirmed.status()).isEqualTo(AppointmentStatus.CONFIRMED);

        authenticate(patientOne);
        assertThat(appointmentService.mine(0, 20).content()).extracting(AppointmentResponse::status)
                .containsExactly(AppointmentStatus.CONFIRMED);
        appointmentService.cancel(appointment.id());
        assertThat(scheduleService.availableSlots(doctor.getId(), start.toLocalDate()))
                .extracting(SlotResponse::id).contains(slotId);
        SecurityContextHolder.clearContext();
    }

    @Test
    void concurrentBookingAllowsExactlyOnePatient() throws Exception {
        Role doctorRole = roleRepository.findByRoleName("DOCTOR").orElseThrow();
        Role patientRole = roleRepository.findByRoleName("PATIENT").orElseThrow();
        Account doctorAccount = account("doctor_concurrent", doctorRole);
        Account first = account("concurrent_one", patientRole);
        Account second = account("concurrent_two", patientRole);
        Specialty specialty = new Specialty();
        specialty.setName("Neurology");
        specialty = specialtyRepository.save(specialty);
        Doctor doctor = new Doctor();
        doctor.setAccount(doctorAccount);
        doctor.setSpecialty(specialty);
        doctor.setFullName("Doctor Concurrent");
        doctorRepository.save(doctor);

        authenticate(doctorAccount);
        LocalDateTime start = LocalDateTime.now().plusDays(2).withHour(10).withMinute(0).withSecond(0).withNano(0);
        Long slotId = scheduleService.create(new CreateScheduleRequest(start, start.plusMinutes(30))).slots().get(0).id();

        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch startTogether = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<Boolean> firstResult = executor.submit(() -> tryBook(first, slotId, ready, startTogether));
            Future<Boolean> secondResult = executor.submit(() -> tryBook(second, slotId, ready, startTogether));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            startTogether.countDown();
            int successCount = (firstResult.get(5, TimeUnit.SECONDS) ? 1 : 0)
                    + (secondResult.get(5, TimeUnit.SECONDS) ? 1 : 0);
            assertThat(successCount).isEqualTo(1);
        } finally {
            executor.shutdownNow();
            SecurityContextHolder.clearContext();
        }
    }

    private boolean tryBook(Account account, Long slotId, CountDownLatch ready, CountDownLatch startTogether) throws InterruptedException {
        authenticate(account);
        ready.countDown();
        startTogether.await();
        try {
            appointmentService.book(new CreateAppointmentRequest(slotId));
            return true;
        } catch (AppException exception) {
            assertThat(exception.getErrorCode()).isEqualTo(ErrorCode.SLOT_ALREADY_BOOKED);
            return false;
        } finally {
            SecurityContextHolder.clearContext();
        }
    }

    private Account account(String username, Role role) {
        Account account = new Account();
        account.setUsername(username);
        account.setPassword("encoded-password");
        account.setEmail(username + "@example.com");
        account.setRole(role);
        account.setIsActive(true);
        return accountRepository.save(account);
    }

    private void authenticate(Account account) {
        CustomUserDetails principal = new CustomUserDetails(account);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
    }
}
