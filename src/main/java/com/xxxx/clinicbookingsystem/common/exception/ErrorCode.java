package com.xxxx.clinicbookingsystem.common.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

@Getter
public enum ErrorCode {
    UNCATEGORIZED_EXCEPTION(9999, "Lỗi hệ thống chưa xác định, vui lòng thử lại sau", HttpStatus.INTERNAL_SERVER_ERROR),

    INVALID_REQUEST(1001, "Dữ liệu yêu cầu không hợp lệ", HttpStatus.BAD_REQUEST),
    UNAUTHENTICATED(1002, "Phiên đăng nhập không hợp lệ hoặc đã hết hạn", HttpStatus.UNAUTHORIZED),
    ACCESS_DENIED(1003, "Bạn không có quyền thực hiện thao tác này", HttpStatus.FORBIDDEN),
    RESOURCE_CONFLICT(1004, "Dữ liệu đang xung đột, vui lòng tải lại và thử lại", HttpStatus.CONFLICT),
    ACCOUNT_NOT_FOUND(1101, "Không tìm thấy tài khoản người dùng", HttpStatus.NOT_FOUND),
    USERNAME_EXISTED(1102, "Tên đăng nhập đã tồn tại trong hệ thống", HttpStatus.BAD_REQUEST),
    EMAIL_EXISTED(1103, "Địa chỉ email đã được sử dụng", HttpStatus.BAD_REQUEST),
    ROLE_NOT_FOUND(1201, "Không tìm thấy vai trò hệ thống", HttpStatus.NOT_FOUND),
    INVALID_CREDENTIALS(1104, "Tên đăng nhập hoặc mật khẩu không đúng", HttpStatus.UNAUTHORIZED),
    ACCOUNT_INACTIVE(1105, "Tài khoản hiện đang bị khóa hoặc ngừng hoạt động", HttpStatus.FORBIDDEN),
    CANNOT_LOCK_SELF(1106, "Không thể tự khóa tài khoản của chính mình", HttpStatus.BAD_REQUEST),
    DOCTOR_NOT_FOUND(2001, "Không tìm thấy hồ sơ bác sĩ", HttpStatus.NOT_FOUND),
    PATIENT_NOT_FOUND(2002, "Không tìm thấy hồ sơ bệnh nhân", HttpStatus.NOT_FOUND),
    APPOINTMENT_NOT_FOUND(3001, "Không tìm thấy lịch hẹn khám", HttpStatus.NOT_FOUND),
    APPOINTMENT_DUPLICATED(3002, "Lịch hẹn khám bị trùng lặp", HttpStatus.BAD_REQUEST),
    SCHEDULE_NOT_AVAILABLE(3003, "Ca làm việc hiện không khả dụng", HttpStatus.BAD_REQUEST),
    SPECIALTY_NOT_FOUND(2003, "Không tìm thấy chuyên khoa", HttpStatus.NOT_FOUND),
    SPECIALTY_EXISTED(2004, "Tên chuyên khoa đã tồn tại", HttpStatus.CONFLICT),
    SPECIALTY_HAS_ACTIVE_DOCTORS(2005, "Không thể khóa chuyên khoa khi vẫn còn bác sĩ đang hoạt động", HttpStatus.CONFLICT),
    DOCTOR_HAS_PENDING_APPOINTMENTS(2006, "Bác sĩ vẫn còn lịch hẹn chưa xử lý", HttpStatus.CONFLICT),
    DOCTOR_NOT_AVAILABLE(2007, "Bác sĩ hiện không nhận lịch khám", HttpStatus.CONFLICT),
    SCHEDULE_OVERLAPPED(3004, "Khung giờ bị chồng lấn với ca làm việc đã có", HttpStatus.CONFLICT),
    INVALID_SCHEDULE_TIME(3005, "Thời gian ca làm việc không hợp lệ", HttpStatus.BAD_REQUEST),
    SLOT_NOT_FOUND(3006, "Không tìm thấy khung giờ khám", HttpStatus.NOT_FOUND),
    SLOT_ALREADY_BOOKED(3007, "Khung giờ khám này vừa có người đặt hoặc không còn trống", HttpStatus.CONFLICT),
    INVALID_APPOINTMENT_STATUS(3008, "Trạng thái lịch hẹn hoặc thời điểm thao tác không hợp lệ", HttpStatus.BAD_REQUEST),
    PATIENT_SCHEDULE_CONFLICT(3009, "Bạn đã có lịch khám khác trùng khoảng thời gian này", HttpStatus.CONFLICT),
    SCHEDULE_RESTORE_REQUIRED(3010, "Khung giờ này thuộc ca đã đóng, hãy khôi phục ca cũ trước", HttpStatus.CONFLICT),
    LEAVE_NOT_FOUND(3011, "Không tìm thấy đơn xin nghỉ phép", HttpStatus.NOT_FOUND),
    LEAVE_REVIEW_CONFLICT(3012, "Đơn nghỉ đã được xử lý hoặc đang có ca khám diễn ra, vui lòng tải lại", HttpStatus.CONFLICT),
    LEAVE_CANCELLATION_REQUIRED(3013, "Có lịch hẹn bị ảnh hưởng, cần xác nhận hủy trước khi duyệt nghỉ", HttpStatus.CONFLICT),
    WEEKLY_SCHEDULE_CONFLICT(3014, "Mẫu lịch tuần bị trùng giờ hoặc vượt quá 8 giờ mỗi ngày", HttpStatus.CONFLICT),
    RESCHEDULE_NOT_FOUND(3015, "Không tìm thấy đề xuất đổi giờ khám", HttpStatus.NOT_FOUND),
    RESCHEDULE_CLOSED(3016, "Đề xuất đổi giờ đã xử lý, hết hạn hoặc lịch gốc không còn phù hợp", HttpStatus.CONFLICT),
    RESCHEDULE_PENDING(3017, "Lịch hẹn này đang có một đề xuất đổi giờ chờ phản hồi", HttpStatus.CONFLICT),
    VISIT_REQUIRED(3018, "Bệnh nhân cần được tiếp nhận và bắt đầu khám trước khi lưu kết quả", HttpStatus.CONFLICT),
    VISIT_ALREADY_RECEIVED(3019, "Bệnh nhân đã được tiếp nhận, hãy xử lý lượt khám hoặc rút tiếp nhận trước", HttpStatus.CONFLICT),
    VISIT_TIME_INVALID(3020, "Chỉ tiếp nhận trong ngày khám, từ 30 phút trước đến 60 phút sau khi kết thúc ca hẹn", HttpStatus.BAD_REQUEST),
    DOCTOR_BUSY(3021, "Bác sĩ đang khám một bệnh nhân khác, hãy hoàn thành lượt đang khám trước", HttpStatus.CONFLICT),
    VISIT_NOT_WAITING(3022, "Lượt khám không còn ở trạng thái chờ, vui lòng tải lại hàng chờ", HttpStatus.CONFLICT),
    PATIENT_ACCOUNT_NOT_FOUND(4001, "Không tìm thấy hồ sơ bệnh nhân gắn với tài khoản này", HttpStatus.NOT_FOUND),
    MEDICAL_RECORD_NOT_FOUND(5001, "Chưa có kết quả khám cho lịch hẹn này", HttpStatus.NOT_FOUND),
    MEDICAL_RECORD_REQUIRED(5002, "Cần lưu kết quả khám bệnh để hoàn thành lịch hẹn", HttpStatus.CONFLICT),
    NOTIFICATION_NOT_FOUND(6001, "Không tìm thấy thông báo", HttpStatus.NOT_FOUND);

    private final int code;
    private final String message;
    private final HttpStatus httpStatus;

    ErrorCode(int code, String message, HttpStatus httpStatus) {
        this.code = code;
        this.message = message;
        this.httpStatus = httpStatus;
    }
}
