package com.example.data.downloader

import android.content.Context
import android.util.Log
import com.example.domain.model.DownloadItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject

/**
 * Thay thế YoutubeStreamFetcher: tìm kiếm và lấy link tải nhạc hợp pháp
 * từ Jamendo (Creative Commons / Free Music Archive).
 *
 * Đăng ký client_id miễn phí tại: https://devportal.jamendo.com/
 */
// JamendoTrackFetcher chịu trách nhiệm tìm kiếm và lấy liên kết tải nhạc hợp pháp
// từ dịch vụ lưu trữ nhạc Jamendo (hỗ trợ Creative Commons / Free Music Archive).
class JamendoTrackFetcher(
    private val context: Context,
    private val okHttpClient: OkHttpClient,
    private val clientId: String // ID định danh ứng dụng lấy từ cổng nhà phát triển Jamendo
) {

    /**
     * Tìm kiếm danh sách bài hát từ hệ thống Jamendo theo từ khóa (tên bài hát / tên nghệ sĩ).
     * Quy trình tìm kiếm:
     * 1. Tiến hành mã hóa từ khóa tìm kiếm (URLEncoder) thành dạng chuỗi an toàn truyền qua URL.
     * 2. Xây dựng đường dẫn gọi API Jamendo tích hợp ClientID, định dạng JSON và yêu cầu tập tin âm thanh MP3 chất lượng cao.
     * 3. Gửi truy vấn mạng bằng OkHttpClient kèm theo thuộc tính giả lập trình duyệt (User-Agent) để tăng tính ổn định.
     * 4. Giải mã luồng dữ liệu JSON nhận được: Duyệt qua danh mục "results".
     * 5. Lọc bỏ các bài hát không được cấp quyền tải về máy (audiodownload_allowed == false).
     * 6. Trích xuất thông tin thiết yếu: Mã bài hát, tiêu đề, nghệ sĩ, đường dẫn ảnh bìa, và link nhạc chất lượng cao.
     * 7. Chuyển đổi thông tin thô thành thực thể DownloadItem với trạng thái chờ tải PENDING.
     */
    suspend fun searchTracks(query: String, limit: Int = 10): List<DownloadItem> =
        withContext(Dispatchers.IO) {
            val results = mutableListOf<DownloadItem>()
            try {
                val encodedQuery = java.net.URLEncoder.encode(query, "UTF-8")
                val apiUrl = "https://api.jamendo.com/v3.0/tracks/" +
                        "?client_id=$clientId" +
                        "&format=json" +
                        "&search=$encodedQuery" +
                        "&limit=$limit" +
                        "&include=musicinfo" +
                        "&audioformat=mp32"

                Log.d("JamendoTrackFetcher", "Đang tìm kiếm nhạc Jamendo: $apiUrl")

                val request = Request.Builder()
                    .url(apiUrl)
                    .addHeader("User-Agent", "Mozilla/5.0 (Android) AppleWebKit/537.36")
                    .build()

                okHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        Log.e("JamendoTrackFetcher", "Yêu cầu tìm kiếm thất bại, mã lỗi=${response.code}")
                        return@withContext results
                    }

                    val body = response.body?.string() ?: ""
                    val json = JSONObject(body)
                    val tracks = json.optJSONArray("results") ?: return@withContext results

                    for (i in 0 until tracks.length()) {
                        val track = tracks.getJSONObject(i)
                        val downloadAllowed = track.optBoolean("audiodownload_allowed", false)

                        // Chỉ cho phép tải nếu bài hát được tác giả cho phép tải công khai
                        if (!downloadAllowed) continue

                        val trackId = track.optString("id")
                        val name = track.optString("name", "Unknown Track")
                        val artist = track.optString("artist_name", "Unknown Artist")
                        val image = track.optString("image", "")
                        val audioDownloadUrl = track.optString("audiodownload", "")
                        val streamUrl = track.optString("audio", "")

                        if (audioDownloadUrl.isEmpty() && streamUrl.isEmpty()) continue

                        results.add(
                            DownloadItem(
                                id = trackId,
                                youtubeUrl = audioDownloadUrl.ifEmpty { streamUrl }, // Được sử dụng tương tự link tải nguồn
                                title = name,
                                artist = artist,
                                thumbnail = image,
                                fileType = "MP3",
                                status = "PENDING",
                                filePath = null,
                                progress = 0,
                                fileSize = 0L,
                                downloadedAt = System.currentTimeMillis()
                            )
                        )
                    }
                }
            } catch (e: Exception) {
                Log.e("JamendoTrackFetcher", "Gặp lỗi trong quá trình tìm kiếm bài hát: ${e.message}", e)
            }

            results
        }

    /**
     * Truy vấn thông tin chi tiết của một bài nhạc cụ thể trên hệ thống Jamendo bằng mã định danh (trackId).
     * Tiến trình xử lý:
     * 1. Khởi tạo truy vấn API Jamendo kèm id lọc trực tiếp.
     * 2. Phân tích kết quả JSON trả về dải danh sách kết quả đầu tiên.
     * 3. Thiết lập thông tin và trả về đối tượng DownloadItem đầy đủ thông số chờ tải.
     */
    suspend fun fetchTrackInfo(trackId: String): DownloadItem? = withContext(Dispatchers.IO) {
        try {
            val apiUrl = "https://api.jamendo.com/v3.0/tracks/" +
                    "?client_id=$clientId" +
                    "&format=json" +
                    "&id=$trackId" +
                    "&audioformat=mp32"

            val request = Request.Builder().url(apiUrl).build()

            okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext null

                val body = response.body?.string() ?: ""
                val json = JSONObject(body)
                val tracks = json.optJSONArray("results") ?: return@withContext null
                if (tracks.length() == 0) return@withContext null

                val track = tracks.getJSONObject(0)
                val name = track.optString("name", "Unknown Track")
                val artist = track.optString("artist_name", "Unknown Artist")
                val image = track.optString("image", "")
                val audioDownloadUrl = track.optString("audiodownload", "")
                val streamUrl = track.optString("audio", "")

                return@withContext DownloadItem(
                    id = trackId,
                    youtubeUrl = audioDownloadUrl.ifEmpty { streamUrl },
                    title = name,
                    artist = artist,
                    thumbnail = image,
                    fileType = "MP3",
                    status = "PENDING",
                    filePath = null,
                    progress = 0,
                    fileSize = 0L,
                    downloadedAt = System.currentTimeMillis()
                )
            }
        } catch (e: Exception) {
            Log.e("JamendoTrackFetcher", "Lỗi nạp thông tin chi tiết bài hát: ${e.message}", e)
            null
        }
    }

    /**
     * Xác minh và phân giải liên kết tải về trực tiếp từ đối tượng DownloadItem.
     * Do Jamendo cung cấp link trực tiếp từ API, ta chỉ cần kiểm tra tính khả dụng và trả về ngay.
     */
    suspend fun resolveDownloadUrl(item: DownloadItem): String? = withContext(Dispatchers.IO) {
        item.youtubeUrl.takeIf { it.isNotEmpty() }
    }
}
