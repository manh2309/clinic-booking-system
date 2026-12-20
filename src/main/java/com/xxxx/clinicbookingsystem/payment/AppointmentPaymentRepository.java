package com.xxxx.clinicbookingsystem.payment;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface AppointmentPaymentRepository extends JpaRepository<AppointmentPayment, Long> {
    Optional<AppointmentPayment> findByAppointmentId(Long appointmentId);

    List<AppointmentPayment> findByAppointmentIdIn(List<Long> appointmentIds);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from AppointmentPayment p where p.appointmentId = :appointmentId")
    Optional<AppointmentPayment> lockByAppointmentId(Long appointmentId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from AppointmentPayment p where p.id = :id")
    Optional<AppointmentPayment> lockById(Long id);

    interface DailyRevenue {
        LocalDate getDay();
        long getCount();
        long getAmount();
    }

    @Query("""
            select cast(p.paidAt as LocalDate) as day, count(p) as count, sum(p.amountVnd) as amount
            from AppointmentPayment p join Appointment a on a.id = p.appointmentId
            where p.paidAt >= :from and p.paidAt < :until
              and (:doctorId is null or a.doctor.id = :doctorId)
            group by cast(p.paidAt as LocalDate)
            order by cast(p.paidAt as LocalDate)
            """)
    List<DailyRevenue> dailyRevenue(LocalDateTime from, LocalDateTime until, Long doctorId);
}
