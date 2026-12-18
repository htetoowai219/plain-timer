package com.plainsuite.plaintimer.audio

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.playlist.PlaylistInfo
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import java.io.IOException
import java.util.concurrent.TimeUnit
import okhttp3.Request as OkHttpRequest

data class ResolvedAudioTrack(
    val title: String,
    val sourceUrl: String,
    val streamUrl: String?,
    val durationMs: Long,
)

data class ResolvedPlaylist(
    val title: String,
    val tracks: List<ResolvedAudioTrack>,
)

interface YouTubeStreamResolver {
    suspend fun loadPlaylistOrVideo(inputUrl: String): Result<ResolvedPlaylist>
    suspend fun resolvePlayableStreamUrl(track: ResolvedAudioTrack): Result<String>
}

class NewPipeYouTubeStreamResolver : YouTubeStreamResolver {

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    @Volatile
    private var initialized = false

    private fun ensureInitialized() {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    NewPipe.init(OkHttpNewPipeDownloader(okHttpClient))
                    initialized = true
                }
            }
        }
    }

    override suspend fun loadPlaylistOrVideo(inputUrl: String): Result<ResolvedPlaylist> =
        withContext(Dispatchers.IO) {
            runCatching {
                val url = inputUrl.trim()
                require(url.startsWith("http://") || url.startsWith("https://")) {
                    "Enter a valid http(s) YouTube or audio URL"
                }

                if (isDirectAudioUrl(url)) {
                    val fileName = url.substringAfterLast('/').substringBefore('?')
                        .ifBlank { "Direct Audio Stream" }
                    return@runCatching ResolvedPlaylist(
                        title = fileName,
                        tracks = listOf(
                            ResolvedAudioTrack(
                                title = fileName,
                                sourceUrl = url,
                                streamUrl = url,
                                durationMs = 0L,
                            ),
                        ),
                    )
                }

                ensureInitialized()
                val ytService = ServiceList.YouTube
                val isPlaylist = url.contains("list=", ignoreCase = true) ||
                    url.contains("/playlist", ignoreCase = true)

                if (isPlaylist) {
                    val playlistInfo = PlaylistInfo.getInfo(ytService, url)
                    val items: List<StreamInfoItem> = playlistInfo.relatedItems
                        .filterIsInstance<StreamInfoItem>()
                    check(items.isNotEmpty()) { "Playlist contains no playable items" }

                    val tracks = items.mapIndexed { idx, item ->
                        val resolvedUrl = if (idx == 0) {
                            extractBestAudioUrl(item.url)
                        } else {
                            null
                        }
                        ResolvedAudioTrack(
                            title = item.name.ifBlank { "Track ${idx + 1}" },
                            sourceUrl = item.url,
                            streamUrl = resolvedUrl,
                            durationMs = (item.duration.coerceAtLeast(0L)) * 1000L,
                        )
                    }
                    ResolvedPlaylist(
                        title = playlistInfo.name.ifBlank { "YouTube Playlist" },
                        tracks = tracks,
                    )
                } else {
                    val streamInfo = StreamInfo.getInfo(ytService, url)
                    val audioUrl = pickBestAudioUrl(streamInfo.audioStreams)
                        ?: throw IllegalStateException("No audio-only stream found for this video")
                    ResolvedPlaylist(
                        title = streamInfo.name.ifBlank { "YouTube Audio" },
                        tracks = listOf(
                            ResolvedAudioTrack(
                                title = streamInfo.name.ifBlank { "YouTube Audio" },
                                sourceUrl = url,
                                streamUrl = audioUrl,
                                durationMs = (streamInfo.duration.coerceAtLeast(0L)) * 1000L,
                            ),
                        ),
                    )
                }
            }
        }

    override suspend fun resolvePlayableStreamUrl(track: ResolvedAudioTrack): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                track.streamUrl ?: run {
                    ensureInitialized()
                    extractBestAudioUrl(track.sourceUrl)
                }
            }
        }

    private fun extractBestAudioUrl(videoUrl: String): String {
        val streamInfo = StreamInfo.getInfo(ServiceList.YouTube, videoUrl)
        return pickBestAudioUrl(streamInfo.audioStreams)
            ?: throw IllegalStateException("No audio-only stream available")
    }

    private fun pickBestAudioUrl(streams: List<AudioStream>): String? {
        val progressive = streams
            .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
            .sortedByDescending { it.averageBitrate.takeIf { b -> b > 0 } ?: it.bitrate }
        val chosen = progressive.firstOrNull()
            ?: streams.firstOrNull { it.isUrl && it.content.isNotBlank() }
        return chosen?.content?.takeIf { it.isNotBlank() }
    }

    private fun isDirectAudioUrl(url: String): Boolean {
        val clean = url.substringBefore('?').lowercase()
        return clean.endsWith(".mp3") ||
            clean.endsWith(".m4a") ||
            clean.endsWith(".ogg") ||
            clean.endsWith(".opus") ||
            clean.endsWith(".wav") ||
            clean.endsWith(".aac")
    }
}

private class OkHttpNewPipeDownloader(
    private val client: OkHttpClient,
) : Downloader() {

    @Throws(IOException::class, ReCaptchaException::class)
    override fun execute(request: Request): Response {
        val builder = OkHttpRequest.Builder()
            .url(request.url())
            .addHeader("User-Agent", USER_AGENT)

        request.headers().forEach { (key, values) ->
            if (!key.equals("User-Agent", ignoreCase = true)) {
                values.forEach { value -> builder.addHeader(key, value) }
            }
        }

        val method = request.httpMethod()
        val bodyBytes = request.dataToSend()
        when (method.uppercase()) {
            "GET" -> builder.get()
            "HEAD" -> builder.head()
            else -> builder.method(method, (bodyBytes ?: ByteArray(0)).toRequestBody(null))
        }

        client.newCall(builder.build()).execute().use { res ->
            if (res.code == 429) {
                throw ReCaptchaException("reCaptcha Challenge requested", request.url())
            }
            val bodyString = res.body?.string().orEmpty()
            return Response(
                res.code,
                res.message,
                res.headers.toMultimap(),
                bodyString,
                res.request.url.toString(),
            )
        }
    }

    companion object {
        private const val USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:128.0) Gecko/20100101 Firefox/128.0"
    }
}
