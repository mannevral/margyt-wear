package cat.narezany.margytplus.data.mobile

import android.content.Context
import cat.narezany.margytplus.data.FeedPage
import cat.narezany.margytplus.data.FeedUser
import cat.narezany.margytplus.data.FeedVideo

data class MobileAccount(
    val displayName: String = "",
    val userId: String = "",
    val username: String = ""
)

data class NativeProfile(
    val id: String = "",
    val secId: String = "",
    val handle: String = "",
    val name: String = "",
    val avatar: String = "",
    val avatarFull: String = "",
    val banner: String = "",
    val bio: String = "",
    val followers: Long = 0,
    val following: Long = 0,
    val likes: Long = 0,
    val videoCount: Long = 0,
    val followStatus: Int? = null,
    val privateAccount: Boolean = false
)

data class NativeComment(
    val id: String = "",
    val text: String = "",
    val author: String = "",
    val avatar: String = "",
    val handle: String = "",
    val userId: String = "",
    val createdAt: Long? = null,
    val likes: Long = 0,
    val replyCount: Long = 0,
    val parentId: String = "",
    val replyToId: String = "",
    val replyToName: String = ""
)

data class CommentPage(
    val items: List<NativeComment> = emptyList(),
    val cursor: Long = 0,
    val hasMore: Boolean = false,
    val total: Long = 0
)

data class SearchPage(
    val users: List<FeedUser> = emptyList(),
    val videos: List<FeedVideo> = emptyList(),
    val cursor: Long = 0,
    val hasMore: Boolean = false,
    val searchId: String = "",
    val exactHandleOnly: Boolean = false
)

data class QrChallenge(
    val link: String = "",
    val image: ByteArray = byteArrayOf(),
    val expiresAt: Long = 0
)

enum class QrStatus { NEW, SCANNED, CONFIRMED, EXPIRED, REFUSED }

interface AccountWebApi {
    suspend fun collect(account: MobileAccount, video: FeedVideo, liked: Boolean): Boolean
    suspend fun comments(account: MobileAccount, videoId: String, cursor: Long, parentId: String): String
    suspend fun follow(account: MobileAccount, profile: NativeProfile, liked: Boolean): Int
    suspend fun following(account: MobileAccount, cursor: Long): String
    suspend fun im(account: MobileAccount, payload: org.json.JSONObject): String
    suspend fun like(account: MobileAccount, videoId: String, liked: Boolean, handle: String, photo: Boolean): Boolean
    suspend fun liked(account: MobileAccount, profile: NativeProfile, cursor: Long): String
    suspend fun music(account: MobileAccount, musicId: String, cursor: Long): String
    suspend fun posts(account: MobileAccount, profile: NativeProfile, cursor: Long): String
    suspend fun publish(account: MobileAccount, videoId: String, text: String, parentId: String, replyToId: String): String
    suspend fun repost(account: MobileAccount, videoId: String, handle: String, liked: Boolean, photo: Boolean, text: String): String
    suspend fun reposters(account: MobileAccount, videoId: String, handle: String, cursor: Long): String
    suspend fun reposts(account: MobileAccount, profile: NativeProfile, cursor: Long): String
    suspend fun search(account: MobileAccount, query: String, users: Boolean, cursor: Long, searchId: String): String
    suspend fun userInfo(account: MobileAccount, profile: NativeProfile): String
    suspend fun users(account: MobileAccount, profile: NativeProfile, followers: Boolean, cursor: Long): String
}

class WebAccountTransport(context: Context) : AccountWebApi {
    override suspend fun collect(account: MobileAccount, video: FeedVideo, liked: Boolean) = false
    override suspend fun comments(account: MobileAccount, videoId: String, cursor: Long, parentId: String) = ""
    override suspend fun follow(account: MobileAccount, profile: NativeProfile, liked: Boolean) = 0
    override suspend fun following(account: MobileAccount, cursor: Long) = ""
    override suspend fun im(account: MobileAccount, payload: org.json.JSONObject) = ""
    override suspend fun like(account: MobileAccount, videoId: String, liked: Boolean, handle: String, photo: Boolean) = false
    override suspend fun liked(account: MobileAccount, profile: NativeProfile, cursor: Long) = ""
    override suspend fun music(account: MobileAccount, musicId: String, cursor: Long) = ""
    override suspend fun posts(account: MobileAccount, profile: NativeProfile, cursor: Long) = ""
    override suspend fun publish(account: MobileAccount, videoId: String, text: String, parentId: String, replyToId: String) = ""
    override suspend fun repost(account: MobileAccount, videoId: String, handle: String, liked: Boolean, photo: Boolean, text: String) = ""
    override suspend fun reposters(account: MobileAccount, videoId: String, handle: String, cursor: Long) = ""
    override suspend fun reposts(account: MobileAccount, profile: NativeProfile, cursor: Long) = ""
    override suspend fun search(account: MobileAccount, query: String, users: Boolean, cursor: Long, searchId: String) = ""
    override suspend fun userInfo(account: MobileAccount, profile: NativeProfile) = ""
    override suspend fun users(account: MobileAccount, profile: NativeProfile, followers: Boolean, cursor: Long) = ""
}

class MobileRepository(context: Context, webApi: AccountWebApi) {
    fun getAccount(): MobileAccount? = null
    fun getUserAgent(): String = ""
    fun beginLogin(): Int = 0
    suspend fun restoreAccount(force: Boolean) {}
    suspend fun feed(cursor: Long, refresh: Boolean): FeedPage = FeedPage()
    suspend fun comments(videoId: String, cursor: Long, parentId: String): CommentPage = CommentPage()
    suspend fun like(video: FeedVideo, liked: Boolean): Boolean = false
    suspend fun collect(video: FeedVideo, liked: Boolean): Boolean = false
    suspend fun follow(profile: NativeProfile, liked: Boolean): Int = 0
    suspend fun publish(videoId: String, text: String, parentId: String, replyToId: String): NativeComment? = null
    suspend fun search(query: String, users: Boolean, cursor: Long, searchId: String): SearchPage = SearchPage()
    suspend fun profile(): NativeProfile = NativeProfile()
    suspend fun userProfile(user: FeedUser): NativeProfile = NativeProfile()
    suspend fun posts(profile: NativeProfile, cursor: Long): FeedPage = FeedPage()
    fun logout() {}
}
