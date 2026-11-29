# Dữ liệu mẫu cho báo cáo Bếp Việt

Chương trình seed bổ sung lịch sử đơn và dữ liệu vận hành vào cơ sở dữ liệu MySQL hoặc TiDB đã khởi tạo. Chương trình lấy mã bàn, sức chứa, tên món và đơn giá từ danh mục hiện có. Đơn mẫu thuộc tài khoản khách thử nghiệm truyền vào lệnh và có mã bắt đầu bằng `DEMO-REPORT-`.

| Dữ liệu | Màn hình có thể minh họa |
| --- | --- |
| 20 đơn tiền mặt hoàn tất qua bảy ngày thuộc nhiều tháng, với món và số lượng khác nhau | Doanh thu theo ngày, theo tháng, món bán chạy, lịch sử đơn và hóa đơn PDF |
| Một đơn ở mỗi trạng thái chờ xác nhận, đã xác nhận, đang nấu, đã phục vụ và đã hủy | Điều phối bếp, bộ lọc trạng thái và lịch sử đơn |
| Một bàn được giữ chỗ, ba bàn đang phục vụ | Quản trị bàn, sơ đồ bàn nhân viên và tra cứu bàn công khai |
| Đơn chờ xác nhận dùng phương thức VNPAY | Luồng thanh toán VNPAY Sandbox khi chạy trình diễn |

Doanh thu từ các đơn tiền mặt do chương trình tạo là doanh thu minh họa. Khi cần trình diễn kết quả VNPAY, dùng giao dịch Sandbox trên giao diện. Chương trình seed ghi dữ liệu trong một giao dịch, bỏ qua mã đơn mẫu đã tồn tại và không gửi email.

## Chạy trên môi trường trình diễn

Cần Java 17, Node.js hỗ trợ `--env-file`, tệp `.env` có cấu hình JDBC của môi trường trình diễn và MySQL Connector/J đã được Maven tải. Chạy từ thư mục gốc dự án trong PowerShell. Thay `khachhang` bằng tên tài khoản khách thử nghiệm đang hoạt động nếu môi trường dùng tài khoản khác.

```powershell
$connector = Get-ChildItem "$env:USERPROFILE/.m2/repository/com/mysql/mysql-connector-j" -Recurse -File -Filter 'mysql-connector-j-*.jar' |
    Where-Object Name -NotMatch 'sources|javadoc' |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1
if (-not $connector) { throw 'Chưa tìm thấy MySQL Connector/J. Hãy tải các phụ thuộc backend bằng Maven trước.' }

$runner = "const {spawnSync}=require('node:child_process');const [cp,...args]=process.argv.slice(1);const r=spawnSync('java',['-Dfile.encoding=UTF-8','-cp',cp,'scripts/SeedReportData.java',...args],{stdio:'inherit'});process.exit(r.status??1)"
node --env-file=.env -e $runner -- $connector.FullName khachhang
```

Kiểm tra kết quả xem trước, đặc biệt là số đơn và các bàn sẽ chuyển trạng thái. Sau đó chạy lệnh sau trên cơ sở dữ liệu trình diễn.

```powershell
node --env-file=.env -e $runner -- $connector.FullName khachhang --apply
```

Chạy lại lệnh xem trước để kiểm tra số đơn cần thêm về 0. Các bàn có đơn đang mở có thể được giải phóng qua luồng hoàn tất hoặc hủy đơn trong màn hình điều phối bếp.
