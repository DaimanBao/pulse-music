package com.example.service

import android.content.Intent
import android.os.Bundle
import android.util.Log
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.example.PulseMusicApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// MusicService là một dịch vụ hệ thống chạy ngầm (Background Service) kế thừa từ MediaSessionService của Media3.
// Nó chịu trách nhiệm quản lý trực tiếp vòng đời phát nhạc của trình chơi nhạc ExoPlayer, 
// cấu hình MediaSession kết nối trực tiếp với thanh thông báo hệ thống và màn hình khóa (LockScreen).
class MusicService : MediaSessionService() {
    private var exoPlayer: ExoPlayer? = null
    private var mediaSession: MediaSession? = null

    /**
     * Khởi tạo dịch vụ phát nhạc chạy ngầm.
     * Các tiến trình thiết lập cốt lõi:
     * 1. Cấu hình AudioAttributes: Đặt thuộc tính âm thanh sử dụng cho phát nhạc (USAGE_MEDIA) và loại dữ liệu âm nhạc (AUDIO_CONTENT_TYPE_MUSIC).
     * 2. Xây dựng thực thể ExoPlayer: Gán bộ AudioAttributes và kích hoạt tính năng tự phát hiện rút tai nghe hoặc tắt loa (Audio Becoming Noisy) 
     *    để tự động tạm dừng phát nhạc một cách mượt mà nhất.
     * 3. Thiết lập chế độ lặp phát mặc định (REPEAT_MODE_ALL) cho toàn bộ hàng chờ.
     * 4. Tạo MediaSession đồng nhất liên kết ExoPlayer làm nguồn phát.
     * 5. Lắng nghe các sự kiện trạng thái phát nhạc của ExoPlayer (Player.Listener):
     *    - Khi trạng thái chuyển sang STATE_READY: Trích xuất Id phiên âm thanh độc quyền (audioSessionId) trực tiếp từ trình chơi nhạc phần cứng.
     *    - Gửi mã Id này xuống Equalizer thông qua kho lưu trữ equalizerRepository để đồng bộ hóa hiệu ứng tăng trầm (Bass Boost) và cân bằng dải tần.
     */
    override fun onCreate() {
        super.onCreate()
        Log.d("MusicService", "Đang khởi tạo Dịch vụ phát nhạc chạy ngầm (Music Service)")

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        exoPlayer = ExoPlayer.Builder(this)
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build().apply {
                repeatMode = Player.REPEAT_MODE_ALL
            }

        exoPlayer?.let { player ->
            mediaSession = MediaSession.Builder(this, player).build()
            
            player.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_READY) {
                        try {
                            val audioSessionId = player.audioSessionId
                            if (audioSessionId != C.AUDIO_SESSION_ID_UNSET) {
                                val container = (application as PulseMusicApp).container
                                CoroutineScope(Dispatchers.IO).launch {
                                    container.equalizerRepository.initAudioSession(audioSessionId)
                                }
                            }
                        } catch (e: Exception) {
                            Log.e("MusicService", "Không thể liên kết và khởi động luồng phần cứng Equalizer", e)
                        }
                    }
                }
            })
        }
    }

    /**
     * Trả về phiên MediaSession hiện tại để gán quyền điều phối cho trình MediaController liên kết (phía Activity hay ViewModels).
     */
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? {
        return mediaSession
    }

    /**
     * Dọn dẹp và giải phóng tài nguyên khi dịch vụ bị hủy bỏ.
     * Các bước xử lý:
     * 1. Giải phóng trình phát nhạc ExoPlayer để tránh chiếm dụng phần cứng âm thanh và rò rỉ pin.
     * 2. Giải phóng MediaSession.
     * 3. Gọi hủy bỏ toàn bộ kết nối và dọn sạch các cài đặt bộ lọc âm thanh của bộ cân bằng EqualizerManager.
     */
    override fun onDestroy() {
        mediaSession?.let { session ->
            session.player.release()
            session.release()
        }
        val container = (application as PulseMusicApp).container
        CoroutineScope(Dispatchers.IO).launch {
            container.equalizerRepository.release()
        }
        exoPlayer = null
        mediaSession = null
        super.onDestroy()
        Log.d("MusicService", "Đã dừng dịch vụ phát nhạc nền, giải phóng sạch các tài nguyên liên kết")
    }
}
