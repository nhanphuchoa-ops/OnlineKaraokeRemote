# Online Karaoke Remote

Ứng dụng web ưu tiên điện thoại để tìm kiếm video YouTube và quản lý danh sách chờ.

## Chạy thử
Bật GitHub Pages cho nhánh `main`, thư mục `/(root)`, sau đó mở URL Pages. Trong ứng dụng, vào **Cài đặt** và nhập YouTube Data API v3 key để tìm kiếm.

## Tính năng
- Giao diện phone-first.
- Tìm video bằng YouTube Data API v3.
- Thêm, xóa và sắp xếp danh sách chờ.
- Chia sẻ danh sách chờ kèm liên kết YouTube qua chức năng chia sẻ của điện thoại hoặc sao chép.
- Xóa toàn bộ danh sách chờ với bước xác nhận.
- Khôi phục danh sách an toàn nếu dữ liệu trình duyệt bị lỗi.
- Lưu danh sách chờ trên trình duyệt.
- PWA cơ bản, cache giao diện ngoại tuyến.
- Mở video trong YouTube.

## Triển khai
GitHub Actions tự động xuất bản website từ nhánh `main`. Theo dõi tiến trình trong tab **Actions**; chỉ chia sẻ đường dẫn website sau khi bước **Deploy** hoàn tất thành công.

## Giới hạn kết nối YouTube TV
YouTube Data API v3 không cung cấp endpoint công khai để ứng dụng bên thứ ba điều khiển hàng chờ nội bộ của YouTube TV qua mã ghép nối. Trang `youtube.com/tv/activate` chỉ dùng kích hoạt tài khoản TV. Bản hiện tại không tuyên bố đã ghép nối hoặc tự động đưa video vào queue của TV. Có thể dùng Cast/ứng dụng YouTube chính thức nếu thiết bị hỗ trợ; tích hợp điều khiển sâu cần giao thức/API được Google hỗ trợ.

## Bảo mật
API key được lưu cục bộ trong trình duyệt. Khi triển khai công khai, hãy giới hạn key theo HTTP referrer và chỉ bật YouTube Data API v3 trong Google Cloud Console.
