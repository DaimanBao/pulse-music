package com.example.data.remote.audd

import android.util.Log
import com.example.domain.model.Song
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.*

// AudDClient là thành phần khách hàng lớp mạng (Network Client) kết nối với dịch vụ nhận dạng âm thanh AudD API 
// (tương tự Shazam) để phân tích một đoạn thu âm trực tiếp và tìm ra ngay tên bài hát cùng thông tin Album tương ứng.
class AudDClient(
    private val okHttpClient: OkHttpClient,
    private val apiToken: String
) {
    /**
     * Gửi các byte dữ liệu thu âm (audioBytes) lên máy chủ AudD để tiến hành nhận diện bài hát.
     * Các giai đoạn điều chuyển:
     * 1. Xác thực API Token: Nếu rỗng hoặc là từ khóa thử nghiệm mặc định, dừng gọi API để tránh lãng phí băng thông.
     * 2. Xác thực kích thước file ghi âm: Yêu cầu tối thiểu là 50KB để đảm bảo máy chủ đủ dữ liệu phân tích tần phổ sóng âm.
     * 3. Khởi dựng định dạng dữ liệu gửi đa phần (MultipartBody) bao gồm token, yêu cầu metadata của dịch vụ Spotify và tập tin giả định "audio.wav".
     * 4. Tạo gói tin yêu cầu HTTP POST và thực thi đồng bộ trong luồng IO (Dispatchers.IO).
     * 5. Nhận chuỗi JSON kết quả và chuyển tới hàm bóc tách thông tin parseAudDResponse.
     */
    suspend fun identify(audioBytes: ByteArray): Song? =
        withContext(Dispatchers.IO) {

            Log.d("AudDClient", "Độ dài mã Token: ${apiToken.length}")
            Log.d("AudDClient", "Mẫu Token đại diện: ${apiToken.take(8)}...")
            Log.d("AudDClient", "Kích thước tập tin âm thanh gửi đi: ${audioBytes.size} bytes")

            // Kiểm tra tính hợp lệ của token trước khi gọi
            if (apiToken.isBlank() || apiToken == "test") {
                Log.e("AudDClient", "❌ Mã token API không hợp lệ — đã hủy quá trình gửi yêu cầu")
                return@withContext null
            }

            // Đoạn âm thanh thu được quá ngắn không đủ cơ sở phân tích
            if (audioBytes.size < 50_000) {
                Log.e("AudDClient", "❌ Đoạn âm thanh quá ngắn: ${audioBytes.size} bytes")
                return@withContext null
            }

            val requestBody = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("api_token", apiToken)
                .addFormDataPart("return", "spotify")
                .addFormDataPart(
                    "file", "audio.wav",
                    audioBytes.toRequestBody("audio/wav".toMediaTypeOrNull())
                )
                .build()

            val request = Request.Builder()
                .url("https://api.audd.io/")
                .post(requestBody)
                .build()

            try {
                okHttpClient.newCall(request).execute().use { response ->
                    val body = response.body?.string()
                    Log.d("AudDClient", "Trạng thái HTTP: ${response.code}")
                    Log.d("AudDClient", "Phản hồi thô nhận được: $body")
                    if (!response.isSuccessful || body == null) return@withContext null
                    parseAudDResponse(body)
                }
            } catch (e: Exception) {
                Log.e("AudDClient", "Lỗi đường truyền mạng khi gọi API AudD: ${e.message}", e)
                null
            }
        }

    /**
     * Bóc tách và chuyển dịch dữ liệu JSON nhận dạng thô từ AudD API sang lớp thực thể Song đặc trưng của ứng dụng.
     * Quy trình bóc tách:
     * 1. Phân giải chuỗi JSON bằng bộ chuyển đổi mượn từ thư viện Moshi.
     * 2. Xác thực trạng thái phản hồi: Bắt buộc là "success" và có "result" hợp lệ. If result rỗng nghĩa là bài hát không có trong kho dữ liệu.
     * 3. Trích xuất: Tên bài hát (title), tên nghệ sĩ (artist_name), và tên Album.
     * 4. Đi tìm liên kết ảnh bìa Album độ phân giải gốc được đính kèm từ tích hợp cơ sở dữ liệu Spotify của AudD.
     * 5. Tạo và trả về thực thể Song hoàn chỉnh.
     */
    private fun parseAudDResponse(jsonString: String): Song? {
        return try {
            val json = moshi.adapter(Map::class.java).fromJson(jsonString) ?: return null
            if (json["status"] != "success") {
                Log.w("AudDClient", "Trạng thái báo về từ server không thành công: ${json["status"]}")
                return null
            }
            val result = json["result"] as? Map<*, *> ?: run {
                Log.w("AudDClient", "Khung kết quả trống — AudD không nhận diện được bài hát này")
                return null
            }

            val title  = result["title"]  as? String ?: return null
            val artist = result["artist"] as? String ?: "Unknown"
            val album  = result["album"]  as? String ?: ""

            // Tìm liên kết ảnh bìa có chất lượng cao từ Spotify tích hợp
            val spotify  = result["spotify"] as? Map<*, *>
            val images   = (spotify?.get("album") as? Map<*, *>)
                               ?.get("images") as? List<*>
            val coverUrl = (images?.firstOrNull() as? Map<*, *>)
                               ?.get("url") as? String

            Song(
                id          = "audd_${UUID.randomUUID()}",
                title       = title,
                artist      = artist,
                album       = album,
                duration    = 0L,
                filePath    = "",
                albumArtUri = coverUrl,
                isFavorite  = false,
                isVideo     = false
            )
        } catch (e: Exception) {
            Log.e("AudDClient", "Lỗi phân giải cấu trúc dữ liệu JSON nhận diện bài hát", e)
            null
        }
    }

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
}
