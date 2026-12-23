package cat.narezany.margytplus.data

data class FeedVideo(
    val id: String = "",
    val description: String = "",
    val author: String = "",
    val authorHandle: String = "",
    val authorId: String = "",
    val authorSecId: String = "",
    val authorAvatar: String = "",
    val coverUrl: String = "",
    val playUrls: List<String> = emptyList(),
    val audioUrls: List<String> = emptyList(),
    val likes: Long = 0,
    val comments: Long = 0,
    val views: Long? = null,
    val liked: Boolean = false,
    val collected: Boolean = false,
    val repostCount: Long? = null,
    val createdAt: Long? = null
) {
    fun isPhotoPost(): Boolean = false
}

data class FeedPage(
    val items: List<FeedVideo> = emptyList(),
    val cursor: Long = 0,
    val hasMore: Boolean = false,
    val cached: Boolean = false,
    val previewOnly: Boolean = false
)

data class FeedUser(
    val id: String = "",
    val secId: String = "",
    val handle: String = "",
    val name: String = "",
    val avatar: String = ""
)

data class SearchPage(
    val users: List<FeedUser> = emptyList(),
    val videos: List<FeedVideo> = emptyList(),
    val cursor: Long = 0,
    val hasMore: Boolean = false,
    val searchId: String = "",
    val exactHandleOnly: Boolean = false
)

data class FeedPhoto(val urls: List<String> = emptyList(), val width: Int = 0, val height: Int = 0)
data class FeedMusic(val id: String = "", val title: String = "", val author: String = "", val cover: String = "")
data class FeedTag(val id: String = "", val name: String = "", val start: Int = 0, val end: Int = 0)
