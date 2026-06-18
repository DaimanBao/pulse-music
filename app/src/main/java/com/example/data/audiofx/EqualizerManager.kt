package com.example.data.audiofx

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.util.Log
import com.example.domain.model.EqualizerSettings

// EqualizerManager chịu trách nhiệm quản lý trực tiếp các hiệu ứng âm thanh phần cứng của hệ thống Android:
// Bộ cân bằng tần số (Equalizer), tăng cường âm trầm (BassBoost), và hiệu ứng âm thanh vòm ảo (Virtualizer) thông qua AudioSessionId của trình phát nhạc.
class EqualizerManager {
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var currentSessionId: Int? = null

    /**
     * Khởi tạo các bộ điều khiển hiệu ứng âm thanh phần cứng liên kết với một ID phiên âm thanh (audioSessionId) cụ thể.
     * Quy trình thực hiện chi tiết:
     * 1. Kiểm tra tính hợp lệ của audioSessionId. Nếu session cũ bằng session mới, bỏ qua bước khởi tạo lại.
     * 2. Giải phóng toàn bộ các tài nguyên phần cứng cũ đang chiếm dụng.
     * 3. Ghi nhận audioSessionId mới làm phiên hoạt động hiện tại.
     * 4. Tạo thực thể Equalizer mới, liên kết với session và đặt trạng thái kích hoạt theo cấu hình tùy chỉnh.
     * 5. Khởi tạo hiệu ứng tăng âm trầm BassBoost, kiểm tra xem phần cứng thiết bị có hỗ trợ hiệu ứng này hay không, nếu có thì áp dụng mức công suất (strength) phù hợp.
     * 6. Khởi tạo hiệu ứng tạo vòm ảo Virtualizer tương tự: kiểm tra tính năng hỗ trợ lực đẩy phần cứng và nạp mức công suất.
     * 7. Gọi hàm applyEqualizerSettings nhằm phân bổ các mức tần số dải âm cụ thể từ cấu hình cài đặt.
     */
    fun init(audioSessionId: Int, settings: EqualizerSettings) {
        if (audioSessionId == 0) return
        if (currentSessionId == audioSessionId) return
        release()
        currentSessionId = audioSessionId
        try {
            equalizer = Equalizer(0, audioSessionId).apply {
                enabled = settings.isEnabled
            }
            bassBoost = BassBoost(0, audioSessionId).apply {
                enabled = settings.isEnabled
                if (strengthSupported) {
                    setStrength(settings.bassBoostStrength.toShort())
                }
            }
            virtualizer = Virtualizer(0, audioSessionId).apply {
                enabled = settings.isEnabled
                if (strengthSupported) {
                    setStrength(settings.virtualizerStrength.toShort())
                }
            }
            applyEqualizerSettings(settings)
            Log.d("EqualizerManager", "Đã khởi tạo Equalizer với session ID: $audioSessionId")
        } catch (e: Exception) {
            Log.e("EqualizerManager", "Lỗi khởi tạo phần cứng Equalizer, đang sử dụng cấu hình mặc định chuẩn", e)
        }
    }

    /**
     * Áp dụng và cập nhật trực tiếp các tham số điều chỉnh âm thanh lên các mô-đun phần cứng đang hoạt động.
     * Tiến trình áp dụng:
     * 1. Đối với Equalizer: Bật/tắt theo cấu hình. Nếu đang ở trạng thái kích hoạt, lấy số lượng dải tần phần cứng hỗ trợ (numberOfBands)
     *    và tuần tự đặt mức độ khuếch đại (setBandLevel) cho từng dải tần số tương ứng từ dữ liệu settings.
     * 2. Đối với BassBoost: Đồng bộ lại trạng thái kích hoạt. Nếu được bật và phần cứng hỗ trợ, gán giá trị độ mạnh âm trầm mới.
     * 3. Đối với Virtualizer: Đồng bộ lại trạng thái kích hoạt. Nếu được kích hoạt và phần cứng hỗ trợ, cấu hình lực đẩy tạo vòm ảo.
     */
    fun applyEqualizerSettings(settings: EqualizerSettings) {
        try {
            equalizer?.apply {
                enabled = settings.isEnabled
                if (settings.isEnabled) {
                    val supportedBands = numberOfBands.toInt()
                    for (i in 0 until supportedBands) {
                        val level = settings.bandLevels.getOrNull(i) ?: 0
                        setBandLevel(i.toShort(), level.toShort())
                    }
                }
            }
            bassBoost?.apply {
                enabled = settings.isEnabled
                if (settings.isEnabled && strengthSupported) {
                    setStrength(settings.bassBoostStrength.toShort())
                }
            }
            virtualizer?.apply {
                enabled = settings.isEnabled
                if (settings.isEnabled && strengthSupported) {
                    setStrength(settings.virtualizerStrength.toShort())
                }
            }
        } catch (e: Exception) {
            Log.e("EqualizerManager", "Không thể áp dụng các thông số cài đặt bộ lọc âm thanh", e)
        }
    }

    /**
     * Giải phóng hoàn toàn các tài nguyên phần cứng điều khiển hiệu ứng âm thanh để tránh rò rỉ dung lượng bộ nhớ (Memory Leak).
     * Thực hiện:
     * 1. Gọi phương thức giải phóng hệ thống .release() cho equalizer, bassBoost, và virtualizer trong khối try-catch an toàn.
     * 2. Trong khối finally dọn dẹp các tham chiếu đối tượng về null và đặt lại phiên âm thanh hiện tại về rỗng.
     */
    fun release() {
        try {
            equalizer?.release()
            bassBoost?.release()
            virtualizer?.release()
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            equalizer = null
            bassBoost = null
            virtualizer = null
            currentSessionId = null
        }
    }
}
