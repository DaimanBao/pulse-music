package com.example.data.downloader

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.util.Log
import com.example.domain.model.DownloadItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

// MusicDownloadManager chịu trách nhiệm quản lý trực tiếp luồng tải xuống các tập tin âm nhạc 
// thông qua dịch vụ DownloadManager có sẵn của hệ thống Android, hỗ trợ lưu trữ tệp tin an toàn và theo dõi tiến trình tải.
class MusicDownloadManager(private val context: Context) {
    private val downloadManager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    private val pathMap = java.util.concurrent.ConcurrentHashMap<Long, String>()

    /**
     * Xác định và tạo thư mục lưu trữ mục tiêu cho các tệp nhạc đã tải về trong kho dữ liệu chứa tệp của ứng dụng.
     * Thư mục đích sẽ nằm trong thư mục con "PulseMusic-Music" thuộc thư mục tệp ngoại của ứng dụng.
     */
    private fun getTargetDirectoryAndFile(fileName: String): java.io.File {
        val folderName = "PulseMusic-Music"
        val externalFilesDir = context.getExternalFilesDir(null) ?: context.filesDir
        val appMusicDir = java.io.File(externalFilesDir, folderName)
        if (!appMusicDir.exists()) {
            appMusicDir.mkdirs()
        }
        return java.io.File(appMusicDir, fileName)
    }

    /**
     * Bắt đầu một tiến trình tải xuống bài nhạc từ mạng internet bằng DownloadManager của hệ điều hành.
     * Tiến trình thực hiện:
     * 1. Phân tích chuỗi URL thành đối tượng Uri và tạo yêu cầu tải (DownloadManager.Request).
     * 2. Đặt tiêu đề hiển thị và mô tả tiến trình trên thanh thông báo hệ thống (Notification).
     * 3. Đặt cờ cho phép tải qua cả mạng di động thông thường lẫn chuyển vùng dữ liệu.
     * 4. Chuẩn hóa tên tập tin: Loại bỏ các ký tự đặc biệt khỏi tên bài hát để tránh lỗi ghi file trên Android.
     * 5. Định cấu hình đường dẫn thư mục đích và đẩy yêu cầu tải vào hàng đợi hệ thống (enqueue).
     * 6. Lưu trữ ánh xạ id tải với đường dẫn vật lý tuyệt đối của file để truy hồi sau khi hoàn tất.
     */
    fun startDownload(item: DownloadItem, streamUrl: String): Long {
        Log.d("MusicDownloadManager", "Đang yêu cầu tải bài hát: ${item.title} từ nguồn: $streamUrl")
        val uri = Uri.parse(streamUrl)
        val request = DownloadManager.Request(uri)
            .setTitle(item.title)
            .setDescription("Pulse Music đang tải ${item.artist}")
            .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
            .setAllowedOverMetered(true)
            .setAllowedOverRoaming(true)

        // Lọc sạch tên file bằng cách gạt bỏ các ký tự lạ
        val sanitizedTitle = item.title.replace(Regex("[^a-zA-Z0-9 ViệtViệt]"), "_").trim()
        val fileName = "PulseMusic_${sanitizedTitle}_${item.id}.mp3"
        
        val file = getTargetDirectoryAndFile(fileName)
        val folderName = "PulseMusic-Music"
        request.setDestinationInExternalFilesDir(context, null, "$folderName/$fileName")

        val downloadId = downloadManager.enqueue(request)
        pathMap[downloadId] = file.absolutePath
        return downloadId
    }

    /**
     * Lắng nghe và cập nhật liên tục tiến trình tải nhạc (dưới dạng %) dưới dạng một dòng dữ liệu bất đồng bộ (Flow).
     * Quy trình hoạt động:
     * 1. Chạy vòng lặp kiểm tra liên tục trong một phạm vi bất đồng bộ cho đến khi quá trình tải kết thúc.
     * 2. Lọc hàng đợi hệ thống theo ID tải chỉ định và thu nạp con trỏ dữ liệu (Cursor).
     * 3. Đọc dữ liệu số byte đã tải về (COLUMN_BYTES_DOWNLOADED_SO_FAR) và tổng số byte dữ liệu đích (COLUMN_TOTAL_SIZE_BYTES).
     * 4. Kiểm tra trạng thái tải:
     *    - Nếu STATUS_SUCCESSFUL: Gửi mốc hoàn thành 100% về UI và dừng vòng lặp.
     *    - Nếu STATUS_FAILED: Phát mã lỗi -1 để cảnh báo tiến trình thất bại và dừng theo dõi.
     *    - Các trạng thái khác: Tính toán tỷ lệ phần trăm toán học và emit giá trị cập nhật lên giao diện.
     * 5. Chờ dừng phát 1 giây trước khi tiếp tục truy vấn mốc dữ liệu mới.
     */
    fun getDownloadProgress(downloadId: Long): Flow<Int> = flow {
        var isDownloading = true
        while (isDownloading) {
            val query = DownloadManager.Query().setFilterById(downloadId)
            val cursor = downloadManager.query(query)
            if (cursor != null && cursor.moveToFirst()) {
                val bytesCol = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val totalCol = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                val statusCol = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)

                val bytesDownloaded = if (bytesCol >= 0) cursor.getInt(bytesCol) else 0
                val bytesTotal = if (totalCol >= 0) cursor.getInt(totalCol) else 0
                val status = if (statusCol >= 0) cursor.getInt(statusCol) else DownloadManager.STATUS_FAILED

                if (status == DownloadManager.STATUS_SUCCESSFUL) {
                    emit(100)
                    isDownloading = false
                } else if (status == DownloadManager.STATUS_FAILED) {
                    emit(-1)
                    isDownloading = false
                } else {
                    if (bytesTotal > 0) {
                        val progress = ((bytesDownloaded * 100L) / bytesTotal).toInt()
                        emit(progress)
                    } else {
                        emit(0)
                    }
                }
                cursor.close()
            } else {
                emit(0)
                isDownloading = false
            }
            if (isDownloading) {
                delay(1000)
            }
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Truy hồi đường dẫn lưu trữ vật lý tuyệt đối của file âm nhạc sau khi quá trình tải hoàn tất thành công.
     */
    fun getDownloadedFilePath(downloadId: Long): String? {
        val query = DownloadManager.Query().setFilterById(downloadId)
        val cursor = downloadManager.query(query)
        if (cursor != null && cursor.moveToFirst()) {
            val statusCol = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
            val status = if (statusCol >= 0) cursor.getInt(statusCol) else DownloadManager.STATUS_FAILED
            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                cursor.close()
                return pathMap.remove(downloadId) ?: getDownloadedFilePathFallback(downloadId)
            }
            cursor.close()
        }
        return null
    }

    /**
     * Cơ chế giải quyết dự phòng nhằm trích xuất đường dẫn gốc của tệp tải về từ URI cục bộ do Android cung cấp.
     */
    private fun getDownloadedFilePathFallback(downloadId: Long): String? {
        val query = DownloadManager.Query().setFilterById(downloadId)
        val cursor = downloadManager.query(query)
        if (cursor != null && cursor.moveToFirst()) {
            val statusCol = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
            val status = if (statusCol >= 0) cursor.getInt(statusCol) else DownloadManager.STATUS_FAILED
            if (status == DownloadManager.STATUS_SUCCESSFUL) {
                val uriCol = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
                val localUriStr = if (uriCol >= 0) cursor.getString(uriCol) else null
                cursor.close()
                return if (localUriStr != null) {
                    val parsed = Uri.parse(localUriStr)
                    if (parsed.scheme == "file") {
                        parsed.path
                    } else {
                        localUriStr
                    }
                } else {
                    null
                }
            }
            cursor.close()
        }
        return null
    }
}
