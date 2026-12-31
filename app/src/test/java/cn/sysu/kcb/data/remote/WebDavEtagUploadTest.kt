package cn.sysu.kcb.data.remote

import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

class WebDavEtagUploadTest {
    @Test
    fun uploadSendsIfMatchAndReportsConflictOn412() = runBlocking {
        val seen = mutableListOf<RecordedRequest>()
        MockWebServer().use { server ->
            var puts = 0
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    seen += request
                    return when (request.method) {
                        "MKCOL" -> MockResponse().setResponseCode(201)
                        "PUT" -> {
                            puts += 1
                            if (puts == 1) {
                                MockResponse().setResponseCode(201).addHeader("ETag", "etag-1")
                            } else {
                                MockResponse().setResponseCode(412).setBody("conflict")
                            }
                        }
                        "HEAD" -> MockResponse().setResponseCode(200).addHeader("ETag", "etag-remote")
                        else -> MockResponse().setResponseCode(405)
                    }
                }
            }
            val client = WebDavClient()
            val url = server.url("/dav/sysukcb/sysukcb.json").toString()
            client.upload(url, "user", "pass", """{"ok":true}""", ifMatch = "etag-1")
            val firstPut = seen.first { it.method == "PUT" }
            assertEquals("etag-1", firstPut.getHeader("If-Match"))
            try {
                client.upload(url, "user", "pass", """{"ok":false}""", ifMatch = "etag-1")
                fail("412 should surface as a conflict")
            } catch (e: WebDavConflictException) {
                assertEquals("云端有更新", e.message)
            }
        }
    }

    @Test
    fun forceUploadOmitsIfMatch() = runBlocking {
        val seen = mutableListOf<RecordedRequest>()
        MockWebServer().use { server ->
            server.dispatcher = object : Dispatcher() {
                override fun dispatch(request: RecordedRequest): MockResponse {
                    seen += request
                    return when (request.method) {
                        "MKCOL" -> MockResponse().setResponseCode(201)
                        "PUT" -> MockResponse().setResponseCode(201).addHeader("ETag", "\"next\"")
                        else -> MockResponse().setResponseCode(200)
                    }
                }
            }
            val client = WebDavClient()
            val url = server.url("/dav/sysukcb/sysukcb.json").toString()
            client.upload(url, "user", "pass", """{"ok":true}""", ifMatch = "stale", force = true)
            val put = seen.first { it.method == "PUT" }
            assertNull(put.getHeader("If-Match"))
        }
    }
}
