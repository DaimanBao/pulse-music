package com.example

import android.app.Application
import com.example.di.AppContainer
import com.google.firebase.FirebaseApp

// PulseMusicApp kế thừa từ Application, đóng vai trò là Lớp Ứng dụng Toàn cục (Application Class) duy nhất.
// Đây là lớp được khởi tạo đầu tiên ngay trước khi bất kỳ Activity hay Service nào được hệ điều hành sinh ra.
// Nó dùng để thiết lập cấu hình cơ sở và duy trì vùng sống của AppContainer (DI Container) chung cho mọi trang.
class PulseMusicApp : Application() {
    // Biến container khởi tạo muộn chứa Trình quản lý Phụ thuộc Thủ công toàn ứng dụng
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        // Khởi tạo AppContainer truyền Context ứng dụng làm tham số định dạng
        container = AppContainer(this)
        
        try {
            // Khởi động các cấu hình hệ thống Firebase phục vụ cho đăng nhập và sao lưu đám mây
            FirebaseApp.initializeApp(this)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
