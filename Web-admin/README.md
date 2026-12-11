# Language App Web Admin

Giao diện quản trị tĩnh dùng API cùng tên miền. Khi triển khai, mở
`https://language-app.malaysiawest.cloudapp.azure.com/admin/` và đăng nhập
bằng tài khoản có `role = admin`.

## Chức năng

- Tổng quan: tài khoản, email xác minh, từ đã lưu, bộ thẻ, từ lưu theo ngày.
- Tài khoản: xem, thêm, sửa tên/quyền, xóa. Xóa tài khoản cũng xóa từ liên quan
  theo ràng buộc PostgreSQL. Không thể tự xóa hoặc tự bỏ quyền quản trị.
- Từ vựng: xem, thêm, sửa, xóa. Chỉ hiển thị tối đa 50 mục mỗi trang.

Các bảng mã xác minh và đặt lại mật khẩu không xuất hiện trên web admin.
Token đăng nhập chỉ nằm trong bộ nhớ phiên của tab trình duyệt.

## Triển khai

Sao chép ba file `index.html`, `styles.css`, `app.js` lên thư mục web tĩnh
và cấu hình Nginx phục vụ tại `/admin/`. API quản trị ở
`Back-end/routes/admin.js`. Chạy `Back-end/admin_permissions.sql` một lần
để cấp quyền xóa từ cho role ứng dụng.
