package com.example.data.provider

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import com.example.domain.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// MediaStoreHelper cung cấp các công cụ tương tác trực tiếp với nhà cung cấp nội dung MediaStore của hệ điều hành,
// dùng để quét sạch và thu thập tất cả các bài hát âm thanh và video cục bộ có sẵn trên thẻ nhớ ngoài hoặc bộ nhớ điện thoại.
class MediaStoreHelper(private val context: Context) {
    
    /**
     * Thực hiện truy vấn bất đồng bộ lấy toàn bộ danh sách bài hát và video có trên máy điện thoại của bạn.
     * Các giai đoạn truy vấn chính:
     * 1. Xác định Uri vùng lưu trữ đa phương tiện ngoại (VOLUME_EXTERNAL / EXTERNAL_CONTENT_URI) tương ứng với từng phiên bản SDK Android.
     * 2. Chỉ định dải cột thông tin cần đọc (Projection) bao gồm: ID, Tiêu đề, Nghệ sĩ, Album, Thời lượng, Đường dẫn vật lý và ID Album.
     * 3. Sắp xếp danh mục bài hát theo thứ tự thời gian được thêm vào máy giảm dần (mới nhất xếp lên trên cùng).
     * 4. Gọi ContentResolver truy vấn và duyệt qua từng dòng kết quả bằng Cursor.
     * 5. Trích xuất thông tin, tái dựng Uri ảnh đại diện Album từ mã albumId, và nạp đối tượng vào danh sách trung gian.
     * 6. Thực hiện truy vấn tương tự với thư mục Video hệ thống cục bộ: Cho phép Pulse Music đọc và phát luồng âm thanh thu ra từ các video có sẵn của bạn.
     * 7. Thiết lập trạng thái isVideo = true tương ứng cho video và cuối cùng gộp chung trả về cho kho lưu trữ.
     */
    suspend fun queryLocalSongs(): List<Song> = withContext(Dispatchers.IO) {
        val songList = mutableListOf<Song>()
        
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.ALBUM_ID
        )

        val sortOrder = "${MediaStore.Audio.Media.DATE_ADDED} DESC"

        try {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
                val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val title = cursor.getString(titleColumn) ?: "Không tên"
                    val artist = cursor.getString(artistColumn) ?: "Nghệ sĩ ẩn danh"
                    val album = cursor.getString(albumColumn) ?: "Album chưa biết"
                    val duration = cursor.getLong(durationColumn)
                    val filePath = cursor.getString(dataColumn) ?: ""
                    val albumId = cursor.getLong(albumIdColumn)

                    val albumArtUri = ContentUris.withAppendedId(
                        Uri.parse("content://media/external/audio/albumart"),
                        albumId
                    ).toString()

                    songList.add(
                        Song(
                            id = id.toString(),
                            title = title,
                            artist = artist,
                            album = album,
                            duration = duration,
                            filePath = filePath,
                            albumArtUri = albumArtUri,
                            isFavorite = false,
                            isVideo = false
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        // Tích hợp thêm các tệp Video cục bộ để nghe nhạc từ Video
        val videoCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Video.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        }

        val videoProjection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.TITLE,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.DATA
        )

        try {
            context.contentResolver.query(
                videoCollection,
                videoProjection,
                null,
                null,
                null
            )?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.TITLE)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    val title = cursor.getString(titleColumn) ?: "Video local"
                    val duration = cursor.getLong(durationColumn)
                    val filePath = cursor.getString(dataColumn) ?: ""

                    songList.add(
                        Song(
                            id = "video_$id",
                            title = title,
                            artist = "Local Video",
                            album = "Video",
                            duration = duration,
                            filePath = filePath,
                            albumArtUri = null,
                            isFavorite = false,
                            isVideo = true
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        songList
    }
}
