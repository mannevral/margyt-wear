package cat.narezany.margytplus

import android.content.Context
import cat.narezany.margytplus.data.FeedVideo
import cat.narezany.margytplus.data.mobile.AccountWebApi
import cat.narezany.margytplus.data.mobile.MobileAccount
import cat.narezany.margytplus.data.mobile.NativeProfile

class WebAccountTransport(context: Context) : AccountWebApi {
    suspend fun ready(account: MobileAccount, page: String) {}
    fun close() {}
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
