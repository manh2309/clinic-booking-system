# Thống kê và thanh toán QR thử nghiệm

## Báo cáo quản trị

Chọn **Thống kê** trong menu admin. Khoảng ngày bao gồm hai đầu mút, tối đa 366 ngày. Lịch hẹn được tổng hợp theo ngày bắt đầu khám và trạng thái hiện tại. Doanh thu thử nghiệm dùng ngày thanh toán do VNPAY xác nhận. Các ngày không có dữ liệu không sinh dòng. Nút **Xuất Excel** tạo hai sheet theo cùng khoảng ngày.

## VNPAY sandbox

Mặc định nút thanh toán ẩn. Muốn thử với cổng thanh toán, cần mã merchant và khóa sandbox được VNPAY cấp, một backend HTTPS có thể truy cập từ VNPAY và frontend HTTPS. Thiết lập các biến môi trường trên backend thử nghiệm:

| Biến | Giá trị |
| --- | --- |
| CLINIC_PAYMENT_SANDBOX_ENABLED | true |
| CLINIC_PAYMENT_MERCHANT | Mã merchant sandbox |
| CLINIC_PAYMENT_SECRET | Khóa chữ ký sandbox |
| CLINIC_PAYMENT_RETURN_URL | URL HTTPS trang Lịch hẹn bệnh nhân trên Web |
| CLINIC_PAYMENT_FEE_VND | Phí thử nghiệm do máy chủ cấu hình, tối thiểu 5000 |

Đăng ký URL IPN của backend thử nghiệm với VNPAY: /api/v1/payments/vnpay/ipn. Bệnh nhân mở một lịch đã hoàn thành và bấm **Thanh toán QR thử nghiệm**. QR hiển thị trên trang sandbox của VNPAY. Khi quay về Web, có thể bấm lại để xem phản hồi đã xác nhận. Dùng ứng dụng và dữ liệu thử nghiệm theo hướng dẫn của VNPAY.

Mỗi lịch có một phiên thử và liên kết có hiệu lực 15 phút. Phiên hết hạn không tự cấp mã mới. Backend kiểm tra chữ ký, merchant, mã phiên, số tiền, trạng thái thành công và mã giao dịch. Web quay lại không cập nhật giao dịch; IPN có chữ ký mới ghi nhận. Số tiền trên báo cáo thuộc môi trường thử nghiệm. Hoàn tiền, phát hành phiên thay thế sau hết hạn và thu tiền thật nằm ngoài bản này.

Tài liệu nhà cung cấp: https://sandbox.vnpayment.vn/apis/docs/thanh-toan-pay/pay.html
