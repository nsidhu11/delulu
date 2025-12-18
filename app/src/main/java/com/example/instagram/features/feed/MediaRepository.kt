package com.example.instagram.features.feed

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import com.example.instagram.features.live.FAKE_USERS
import com.example.instagram.features.live.PROFILE_PICS
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID
import kotlin.math.abs
import kotlin.random.Random

// --- DATA MODELS ---

data class DeluluPost(
    val id: String = UUID.randomUUID().toString(),
    val username: String,
    val userAvatar: Int,
    val location: String,
    val caption: String,
    val likeCount: Int,
    val items: List<PostMediaItem>,
    val isReel: Boolean,
    val timestamp: Long
)

// FIX: Added width and height properties here
data class PostMediaItem(
    val uri: Uri,
    val isVideo: Boolean,
    val duration: Long,
    val width: Int,
    val height: Int,
    val timestamp: Long
)

data class Story(
    val id: String = UUID.randomUUID().toString(),
    val username: String,
    val userAvatar: Int,
    val mediaItem: PostMediaItem,
    val timestamp: Long
)

// --- FAKE DATA ---

val CAPTIONS = listOf(
    "Living for these moments ✨", "Core memory unlocked 🔓", "POV: You are here",
    "Current mood ☁️", "Do it for the plot", "About last night...",
    "Sunday kind of love", "Main character energy", "Just vibes",
    "Camera roll dump 📸", "10/10 would recommend", "Swipe for a surprise ➡️",
    "Life lately.", "Little moments, big memories.", "Out of office 🌴"
)

val LOCATIONS = listOf(
    "Los Angeles, CA", "New York City", "Hidden Hills", "Paris, France",
    "Bali, Indonesia", "Tokyo, Japan", "My Happy Place", "Somewhere on Earth",
    "London, UK", "Amalfi Coast"
)

// --- REPOSITORY ---

class MediaRepository(private val context: Context) {

    suspend fun getDeluluFeed(): Pair<List<DeluluPost>, List<Story>> = withContext(Dispatchers.IO) {
        val allMedia = queryMediaStore()

        val posts = mutableListOf<DeluluPost>()
        val stories = mutableListOf<Story>()

        // Time helpers
        val currentTime = System.currentTimeMillis()
        val oneDayMillis = 24 * 60 * 60 * 1000L

        var carouselBuffer = mutableListOf<PostMediaItem>()
        var lastTime = 0L

        allMedia.forEach { item ->
            val isRecent = (currentTime - item.timestamp) < oneDayMillis

            // 30% chance a "Today" photo becomes a Story
            if (isRecent && !item.isVideo && Random.nextFloat() < 0.3f) {
                stories.add(
                    Story(
                        username = FAKE_USERS.random(),
                        userAvatar = PROFILE_PICS.random(),
                        mediaItem = item,
                        timestamp = item.timestamp
                    )
                )
            } else {
                if (item.isVideo) {
                    if (carouselBuffer.isNotEmpty()) {
                        posts.add(createPost(carouselBuffer, lastTime))
                        carouselBuffer = mutableListOf()
                    }
                    posts.add(createPost(listOf(item), item.timestamp, isReel = true))
                } else {
                    if (carouselBuffer.isNotEmpty()) {
                        val timeDiff = abs(lastTime - item.timestamp)
                        if (timeDiff > 300_000 || carouselBuffer.size >= 10) {
                            posts.add(createPost(carouselBuffer, lastTime))
                            carouselBuffer = mutableListOf()
                        }
                    }
                    carouselBuffer.add(item)
                    lastTime = item.timestamp
                }
            }
        }

        if (carouselBuffer.isNotEmpty()) {
            posts.add(createPost(carouselBuffer, lastTime))
        }

        return@withContext Pair(posts, stories)
    }

    private fun createPost(items: List<PostMediaItem>, timestamp: Long, isReel: Boolean = false): DeluluPost {
        return DeluluPost(
            username = FAKE_USERS.random(),
            userAvatar = PROFILE_PICS.random(),
            location = if (Random.nextBoolean()) LOCATIONS.random() else "",
            caption = CAPTIONS.random(),
            likeCount = Random.nextInt(50, 50000),
            items = ArrayList(items),
            isReel = isReel,
            timestamp = timestamp
        )
    }

    private fun queryMediaStore(): List<PostMediaItem> {
        val items = mutableListOf<PostMediaItem>()

        // FIX: Using MediaColumns directly to avoid resolution errors
        val projection = arrayOf(
            MediaStore.Files.FileColumns._ID,
            MediaStore.Files.FileColumns.DATE_TAKEN,
            MediaStore.Files.FileColumns.MEDIA_TYPE,
            MediaStore.Files.FileColumns.DURATION,
            MediaStore.MediaColumns.WIDTH,  // Fixed constant
            MediaStore.MediaColumns.HEIGHT  // Fixed constant
        )

        val selection = "${MediaStore.Files.FileColumns.MEDIA_TYPE}=? OR ${MediaStore.Files.FileColumns.MEDIA_TYPE}=?"
        val selectionArgs = arrayOf(
            MediaStore.Files.FileColumns.MEDIA_TYPE_IMAGE.toString(),
            MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO.toString()
        )

        val sortOrder = "${MediaStore.Files.FileColumns.DATE_TAKEN} DESC"

        val query = context.contentResolver.query(
            MediaStore.Files.getContentUri("external"),
            projection,
            selection,
            selectionArgs,
            sortOrder
        )

        query?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns._ID)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DATE_TAKEN)
            val typeCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.MEDIA_TYPE)
            val durCol = cursor.getColumnIndexOrThrow(MediaStore.Files.FileColumns.DURATION)
            // FIX: Using MediaColumns here as well
            val widthCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.WIDTH)
            val heightCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.HEIGHT)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val type = cursor.getInt(typeCol)
                val dateTaken = cursor.getLong(dateCol)
                val duration = if (!cursor.isNull(durCol)) cursor.getLong(durCol) else 0L
                val width = if (!cursor.isNull(widthCol)) cursor.getInt(widthCol) else 0
                val height = if (!cursor.isNull(heightCol)) cursor.getInt(heightCol) else 0

                val isVideo = type == MediaStore.Files.FileColumns.MEDIA_TYPE_VIDEO

                val uri = ContentUris.withAppendedId(
                    if (isVideo) MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                    else MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    id
                )

                // Ensure valid dimensions
                val safeWidth = if (width > 0) width else 1080
                val safeHeight = if (height > 0) height else 1080

                items.add(PostMediaItem(uri, isVideo, duration, safeWidth, safeHeight, dateTaken))
            }
        }
        return items
    }
}