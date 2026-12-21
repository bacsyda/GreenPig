# Green Pig
App Android (Kotlin + Jetpack Compose). Dữ liệu lưu trong máy (data.json + ảnh).

## Build và cập nhật online
Mỗi lần push lên nhánh main, GitHub Actions build APK và tạo một Release "build-N" kèm file app-debug.apk.
App tự hỏi Releases mới nhất khi mở; nếu số build mới hơn thì hiện hộp thoại tải và cài đặt.
Repo cần để public để app đọc được Releases. File app/debug.keystore dùng để ký cố định, giúp bản mới cài đè bản cũ.
