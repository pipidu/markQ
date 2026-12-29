package com.markq.core

import kotlinx.coroutines.runBlocking
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShareCodeTest {
    @Test
    fun roundTripUrlOnly() {
        val code = ShareCode.encode("https://dav.example.com/markq")
        assertTrue(code.startsWith(ShareCode.PREFIX))
        val payload = ShareCode.decode(code)
        assertEquals("https://dav.example.com/markq", payload.url)
        assertEquals("", payload.username)
        assertEquals("", payload.password)
    }

    @Test
    fun roundTripWithCredentials() {
        val code = ShareCode.encode("https://cloud.example/remote.php/dav/files/u/Q", "user", "s3cret")
        val payload = ShareCode.decode("  $code  ")
        assertEquals("https://cloud.example/remote.php/dav/files/u/Q", payload.url)
        assertEquals("user", payload.username)
        assertEquals("s3cret", payload.password)
    }

    @Test
    fun roundTripWithDirectory() {
        val code = ShareCode.encode(
            url = "https://dav.jianguoyun.com/dav/",
            username = "a@b.com",
            password = "app-pass",
            remoteDir = "MarkQ",
        )
        val payload = ShareCode.decode(code)
        assertEquals("https://dav.jianguoyun.com/dav/", payload.url)
        assertEquals("MarkQ", payload.remoteDir)
        assertEquals("a@b.com", payload.username)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnknownPrefix() {
        ShareCode.decode("ABC_not-a-code")
    }
}

class ShareCodeNicknameTest {
    @Test
    fun keepsExistingLocalNickname() {
        assertEquals("本机昵称", com.markq.core.ShareCodeNickname.keepExisting("本机昵称", "分享码昵称"))
        assertEquals("本机昵称", com.markq.core.ShareCodeNickname.keepExisting(" 本机昵称 ", ""))
    }

    @Test
    fun usesIncomingWhenLocalNicknameIsBlank() {
        assertEquals("新昵称", com.markq.core.ShareCodeNickname.keepExisting("", "新昵称"))
        assertEquals("新昵称", com.markq.core.ShareCodeNickname.keepExisting("  ", " 新昵称 "))
    }

    @Test
    fun blankIncomingDoesNotInventANickname() {
        assertEquals("", com.markq.core.ShareCodeNickname.keepExisting("", ""))
        assertEquals("", com.markq.core.ShareCodeNickname.keepExisting("  ", "  "))
    }

    @Test
    fun markqAndKcbNicknamesStayIndependent() {
        assertEquals("MarkQ昵称", com.markq.core.ShareCodeNickname.keepExisting("MarkQ昵称", "课表昵称"))
        assertEquals("课表昵称", com.markq.core.ShareCodeNickname.keepExisting("课表昵称", "MarkQ昵称"))
        assertEquals("MarkQ昵称", com.markq.core.ShareCodeNickname.keepExisting("MarkQ昵称", ""))
        assertEquals("课表昵称", com.markq.core.ShareCodeNickname.keepExisting("课表昵称", ""))
    }

    @Test
    fun migrationModeSkipsOccupancyCheck() {
        assertTrue(com.markq.core.ShareCodeNickname.skipOccupancyCheck(true))
        assertFalse(com.markq.core.ShareCodeNickname.skipOccupancyCheck(false))
    }

    @Test
    fun shareJoinKeepsLocalNicknameUntilMigrationMode() {
        assertEquals(
            "本机课表昵称",
            com.markq.core.ShareCodeNickname.nicknameForShareJoin("本机课表昵称", "远端已有昵称", false),
        )
        assertEquals(
            "新昵称",
            com.markq.core.ShareCodeNickname.nicknameForShareJoin("", "新昵称", false),
        )
        assertEquals(
            "远端已有昵称",
            com.markq.core.ShareCodeNickname.nicknameForShareJoin("本机课表昵称", "远端已有昵称", true),
        )
        assertEquals(
            "本机课表昵称",
            com.markq.core.ShareCodeNickname.nicknameForShareJoin("本机课表昵称", "  ", true),
        )
    }
}

class PeopleIndexTest {
    @Test
    fun keepsKcbAndMarkQPeopleSeparate() {
        val kcb = com.markq.core.PeopleIndex.kcbPeople(listOf("阿强", "阿强"))
        val markq = com.markq.core.PeopleIndex.markqPeople(
            markAuthors = listOf("阿强" to "shared", "小美" to "independent", "阿强" to "shared"),
            templateAuthors = listOf("小美"),
        )
        assertEquals(listOf("阿强"), kcb.map { it.nickname })
        assertEquals(true, kcb.single().kcbTimetable)
        assertEquals(0, kcb.single().sharedMarks)
        val qiang = markq.single { it.nickname == "阿强" }
        val mei = markq.single { it.nickname == "小美" }
        assertEquals(false, qiang.kcbTimetable)
        assertEquals(2, qiang.sharedMarks)
        assertEquals(1, mei.independentMarks)
        assertEquals(1, mei.templates)
        assertTrue(com.markq.core.PeopleIndex.matches("阿强", " 阿强 "))
    }
}

class MarkQLinkTest {
    @Test
    fun roundTripTemplateId() {
        val id = "550e8400-e29b-41d4-a716-446655440000"
        val uri = MarkQLink.templateUri(id)
        assertEquals("markq://template/$id", uri)
        assertEquals(id, MarkQLink.parseTemplateId(uri))
        assertEquals(id, MarkQLink.parseTemplateId("  $uri  "))
        assertEquals(id, MarkQLink.parseTemplateId("MARKQ://TEMPLATE/$id"))
        assertEquals(id, MarkQLink.parseTemplateId("$uri/"))
    }

    @Test
    fun rejectsInvalidLinks() {
        assertEquals(null, MarkQLink.parseTemplateId(null))
        assertEquals(null, MarkQLink.parseTemplateId(""))
        assertEquals(null, MarkQLink.parseTemplateId("https://example.com/template/a"))
        assertEquals(null, MarkQLink.parseTemplateId("markq://other/a"))
        assertEquals(null, MarkQLink.parseTemplateId("markq://template/"))
        assertEquals(null, MarkQLink.parseTemplateId("markq://template"))
        assertEquals(null, MarkQLink.parseTemplateId("mq1://template/a"))
    }

    @Test
    fun buildsHttpsTemplateUrlFromBase() {
        val id = "550e8400-e29b-41d4-a716-446655440000"
        assertEquals(
            "https://open.example/t/$id",
            MarkQLink.webTemplateUrl("https://open.example", id),
        )
        assertEquals(
            "https://open.example/t/$id",
            MarkQLink.webTemplateUrl("open.example/", id),
        )
        assertEquals(
            "https://open.example/t/$id",
            MarkQLink.webTemplateUrl("https://open.example/extra", id),
        )
        assertEquals(
            "https://open.example:8443/t/$id",
            MarkQLink.webTemplateUrl("https://open.example:8443/", id),
        )
        assertEquals(
            "${MarkQLink.DEFAULT_LINK_BASE}/t/$id",
            MarkQLink.webTemplateUrl("", id),
        )
        assertEquals(
            "${MarkQLink.DEFAULT_LINK_BASE}/t/$id",
            MarkQLink.webTemplateUrl("   ", id),
        )
        assertEquals("https://markq-openx.4o.pw", MarkQLink.DEFAULT_LINK_BASE)
        assertEquals("https://open.example", MarkQLink.normalizeLinkBase("https://open.example/"))
        assertEquals(
            "${MarkQLink.DEFAULT_LINK_BASE}/t/$id?camera=1",
            MarkQLink.webTemplateUrl("", id, MarkQLink.OpenMode.Camera),
        )
        assertEquals(
            "${MarkQLink.DEFAULT_LINK_BASE}/t/$id?save=1",
            MarkQLink.webTemplateUrl("", id, MarkQLink.OpenMode.Save),
        )
        assertEquals("markq://template/$id?camera=1", MarkQLink.templateUri(id, MarkQLink.OpenMode.Camera))
        assertEquals("markq://template/$id?save=1", MarkQLink.templateUri(id, MarkQLink.OpenMode.Save))
        assertEquals(MarkQLink.OpenMode.Edit, MarkQLink.parseOpenMode(MarkQLink.templateUri(id)))
        assertEquals(
            MarkQLink.OpenMode.Camera,
            MarkQLink.parseOpenMode(MarkQLink.templateUri(id, MarkQLink.OpenMode.Camera)),
        )
        assertEquals(
            MarkQLink.OpenMode.Save,
            MarkQLink.parseOpenMode(MarkQLink.templateUri(id, MarkQLink.OpenMode.Save)),
        )
        assertFalse(MarkQLink.parseOpenCamera(MarkQLink.templateUri(id)))
        assertTrue(MarkQLink.parseOpenCamera(MarkQLink.templateUri(id, MarkQLink.OpenMode.Camera)))
        assertTrue(MarkQLink.parseOpenCamera("${MarkQLink.DEFAULT_LINK_BASE}/t/$id?camera=1"))
        assertFalse(MarkQLink.parseOpenCamera("${MarkQLink.DEFAULT_LINK_BASE}/t/$id"))
        assertFalse(MarkQLink.parseOpenSave(MarkQLink.templateUri(id)))
        assertTrue(MarkQLink.parseOpenSave(MarkQLink.templateUri(id, MarkQLink.OpenMode.Save)))
        assertTrue(MarkQLink.parseOpenSave("${MarkQLink.DEFAULT_LINK_BASE}/t/$id?save=1"))
        assertFalse(MarkQLink.parseOpenSave("${MarkQLink.DEFAULT_LINK_BASE}/t/$id"))
        assertEquals(id, MarkQLink.parseTemplateId("markq://template/$id?camera=1"))
        assertEquals(id, MarkQLink.parseTemplateId("markq://template/$id?save=1"))
        assertEquals(
            MarkQLink.OpenMode.Camera,
            MarkQLink.parseOpenMode("markq://template/$id?save=1&camera=1"),
        )
        assertEquals(
            MarkQLink.OpenMode.Camera,
            MarkQLink.parseOpenMode("${MarkQLink.DEFAULT_LINK_BASE}/t/$id?camera=1&save=1"),
        )
        assertEquals(
            MarkQLink.OpenMode.Save,
            MarkQLink.parseOpenMode("${MarkQLink.DEFAULT_LINK_BASE}/t/$id?save=1"),
        )
    }
}

class NutstoreDavTest {
    @Test
    fun joinsDefaultFolder() {
        assertEquals(
            "https://dav.jianguoyun.com/dav/MarkQ/",
            NutstoreDav.collectionUrl(NutstoreDav.DEFAULT_SERVER, NutstoreDav.DEFAULT_DIR),
        )
    }

    @Test
    fun emptyDirKeepsServerRoot() {
        assertEquals(
            "https://dav.jianguoyun.com/dav/",
            NutstoreDav.collectionUrl(NutstoreDav.DEFAULT_SERVER, ""),
        )
    }
}

class EntryMergeTest {
    private fun base() = MarkEntry(
        id = "e1",
        occurredAt = java.time.Instant.parse("2026-01-01T10:00:00Z"),
        createdAt = java.time.Instant.parse("2026-01-01T10:00:00Z"),
        contentUpdatedAt = java.time.Instant.parse("2026-01-01T10:00:00Z"),
        statusUpdatedAt = java.time.Instant.parse("2026-01-01T10:00:00Z"),
        text = "buy milk",
        createdBy = "ann",
        updatedBy = "ann",
    )

    @Test
    fun mergesContentAndStatusIndependently() {
        val local = base().copy(
            text = "buy oat milk",
            contentUpdatedAt = java.time.Instant.parse("2026-01-01T12:00:00Z"),
            updatedBy = "ann",
        )
        val remote = base().copy(
            completed = true,
            completedBy = "bob",
            completedAt = java.time.Instant.parse("2026-01-01T11:00:00Z"),
            statusUpdatedAt = java.time.Instant.parse("2026-01-01T11:00:00Z"),
            updatedBy = "bob",
        )
        val merged = EntryMerge.merge(local, remote)
        assertEquals("buy oat milk", merged.text)
        assertTrue(merged.completed)
        assertEquals("bob", merged.completedBy)
        assertEquals("ann", merged.createdBy)
    }

    @Test
    fun missingScopeDefaultsToSharedAndTargetFollowsContent() {
        val local = base().copy(
            targetAt = java.time.Instant.parse("2026-01-02T10:00:00Z"),
            showTargetOnTimetable = true,
            scope = com.markq.core.MarkScope.INDEPENDENT,
            contentUpdatedAt = java.time.Instant.parse("2026-01-01T12:00:00Z"),
        )
        val remote = base()
        val merged = EntryMerge.merge(local, remote)
        assertEquals(java.time.Instant.parse("2026-01-02T10:00:00Z"), merged.targetAt)
        assertTrue(merged.showTargetOnTimetable)
        assertEquals(com.markq.core.MarkScope.INDEPENDENT, merged.scope)
        assertEquals(com.markq.core.MarkScope.SHARED, com.markq.core.MarkScope.normalize(null))
    }

    @Test
    fun colorFollowsContentTimestamp() {
        val local = base().copy(
            color = "#F6C945",
            contentUpdatedAt = java.time.Instant.parse("2026-01-01T12:00:00Z"),
        )
        val remote = base().copy(
            color = "#5B8DEF",
            contentUpdatedAt = java.time.Instant.parse("2026-01-01T11:00:00Z"),
        )
        assertEquals("#F6C945", EntryMerge.merge(local, remote).color)
    }

    @Test
    fun tagsFollowContentTimestamp() {
        val local = base().copy(
            tags = listOf("work"),
            contentUpdatedAt = java.time.Instant.parse("2026-01-01T12:00:00Z"),
        )
        val remote = base().copy(
            tags = listOf("home"),
            contentUpdatedAt = java.time.Instant.parse("2026-01-01T11:00:00Z"),
        )
        assertEquals(listOf("work"), EntryMerge.merge(local, remote).tags)
    }

    @Test
    fun newerDeleteWinsStatus() {
        val local = base().copy(
            completed = true,
            statusUpdatedAt = java.time.Instant.parse("2026-01-01T11:00:00Z"),
        )
        val remote = base().copy(
            deleted = true,
            deletedBy = "cam",
            deletedAt = java.time.Instant.parse("2026-01-01T12:00:00Z"),
            statusUpdatedAt = java.time.Instant.parse("2026-01-01T12:00:00Z"),
            updatedBy = "cam",
        )
        val merged = EntryMerge.merge(local, remote)
        assertTrue(merged.deleted)
        assertEquals("cam", merged.deletedBy)
        assertFalse(merged.completed)
    }

    @Test
    fun locationFollowsContentTimestamp() {
        val local = base().copy(
            latitude = 31.23,
            longitude = 121.47,
            placeName = "上海",
            contentUpdatedAt = java.time.Instant.parse("2026-01-01T12:00:00Z"),
        )
        val remote = base().copy(
            latitude = 39.90,
            longitude = 116.40,
            placeName = "北京",
            contentUpdatedAt = java.time.Instant.parse("2026-01-01T11:00:00Z"),
        )
        val merged = EntryMerge.merge(local, remote)
        assertEquals(31.23, merged.latitude)
        assertEquals(121.47, merged.longitude)
        assertEquals("上海", merged.placeName)
    }
}

class MarkLastModifiedTest {
    @Test
    fun laterClockWins() {
        val earlier = java.time.Instant.parse("2026-01-01T12:00:00Z")
        val later = java.time.Instant.parse("2026-01-01T13:00:00Z")
        assertEquals(later, MarkLastModified.at(contentUpdatedAt = earlier, statusUpdatedAt = later))
        assertEquals(later, MarkLastModified.at(contentUpdatedAt = later, statusUpdatedAt = earlier))
    }

    @Test
    fun equalClocksStayPut() {
        val t = java.time.Instant.parse("2026-01-01T10:00:00Z")
        assertEquals(t, MarkLastModified.at(t, t))
    }

    @Test
    fun epochMillisFollowTheLaterClock() {
        val earlier = java.time.Instant.parse("2026-01-01T11:00:00Z").toEpochMilli()
        val later = java.time.Instant.parse("2026-01-01T12:00:00Z").toEpochMilli()
        assertEquals(later, MarkLastModified.epochMs(contentUpdatedAtMs = earlier, statusUpdatedAtMs = later))
        assertEquals(later, MarkLastModified.epochMs(contentUpdatedAtMs = later, statusUpdatedAtMs = earlier))
    }
}

class SemVerTest {
    @Test
    fun detectsNewerRelease() {
        assertTrue(SemVer.isNewer("v1.0.1", "1.0.0"))
        assertFalse(SemVer.isNewer("1.0.0", "1.0.0"))
        assertFalse(SemVer.isNewer("1.0.0", "1.0.1"))
    }
}

class WebDavCursorTest {
    @Test
    fun skipsMatchingEtag() {
        val url = "https://example.com/entries/a.json".toHttpUrl()
        val remote = com.markq.data.remote.DavResource(
            href = "/entries/a.json",
            url = url,
            isCollection = false,
            etag = "abc",
            lastModified = "Wed, 16 Sep 2026 09:00:00 GMT",
        )
        assertFalse(com.markq.data.remote.WebDavClient.needsDownload("abc", null, remote))
        assertTrue(com.markq.data.remote.WebDavClient.needsDownload("old", null, remote))
    }

    @Test
    fun normalizesQuotedEtag() {
        assertEquals("abc", com.markq.data.remote.WebDavClient.normalizeEtag("W/\"abc\""))
        assertEquals("abc", com.markq.data.remote.WebDavClient.normalizeEtag("\"abc\""))
        assertEquals("8sKBsnMc5tH71U67xjQTCQ", com.markq.data.remote.WebDavClient.normalizeEtag("8sKBsnMc5tH71U67xjQTCQ"))
    }

    @Test
    fun nutstoreUnquotedEtagRetriesWithoutQuotes() {
        val client = com.markq.data.remote.WebDavClient
        val stored = "8sKBsnMc5tH71U67xjQTCQ"
        val quoted = client.quotedEtag(stored)
        assertEquals("\"$stored\"", quoted)
        assertEquals(stored, client.alternateIfMatch(quoted, stored))
        assertEquals(null, client.alternateIfMatch(quoted, "different-token"))
        assertEquals(null, client.alternateIfMatch(quoted, "\"$stored\""))
    }

    @Test
    fun gzipSuffixRetriesTheBareStrongTag() {
        val client = com.markq.data.remote.WebDavClient
        assertEquals("\"abc\"", client.alternateIfMatch("\"abc-gzip\"", "\"abc-gzip\""))
        assertEquals("\"abc\"", client.alternateIfMatch("\"abc-gzip\"", "W/\"abc-gzip\""))
        assertEquals("\"abc\"", client.alternateIfMatch("abc", "\"abc\""))
    }
}

class WebDavMkcolTest {
    private val nutstore = "https://dav.jianguoyun.com/dav/"

    @Test
    fun skipsDavRootAndCreatesSaveFolder() {
        val urls = com.markq.data.remote.WebDavClient.collectionsToMkcol(
            nutstore,
            "https://dav.jianguoyun.com/dav/MarkQ/".toHttpUrl(),
        )
        assertEquals(
            listOf(listOf("dav", "MarkQ")),
            urls.map { it.pathSegments.filter { segment -> segment.isNotEmpty() } },
        )
        assertTrue(urls.none { com.markq.data.remote.WebDavClient.shouldSkipMkcol(nutstore, it) })
    }

    @Test
    fun emptySaveDirDoesNotMkcolDavRoot() {
        val urls = com.markq.data.remote.WebDavClient.collectionsToMkcol(
            nutstore,
            "https://dav.jianguoyun.com/dav/".toHttpUrl(),
        )
        assertTrue(urls.isEmpty())
    }

    @Test
    fun nestedEntriesAfterSaveFolder() {
        val urls = com.markq.data.remote.WebDavClient.collectionsToMkcol(
            nutstore,
            "https://dav.jianguoyun.com/dav/MarkQ/entries/".toHttpUrl(),
        )
        assertEquals(
            listOf(
                listOf("dav", "MarkQ"),
                listOf("dav", "MarkQ", "entries"),
            ),
            urls.map { it.pathSegments.filter { segment -> segment.isNotEmpty() } },
        )
    }

    @Test
    fun skipsDavRootAndSlash() {
        assertTrue(
            com.markq.data.remote.WebDavClient.shouldSkipMkcol(
                nutstore,
                "https://dav.jianguoyun.com/dav/".toHttpUrl(),
            ),
        )
        assertTrue(
            com.markq.data.remote.WebDavClient.shouldSkipMkcol(
                nutstore,
                "https://dav.jianguoyun.com/".toHttpUrl(),
            ),
        )
        assertFalse(
            com.markq.data.remote.WebDavClient.shouldSkipMkcol(
                nutstore,
                "https://dav.jianguoyun.com/dav/MarkQ/".toHttpUrl(),
            ),
        )
        assertFalse(
            com.markq.data.remote.WebDavClient.shouldSkipMkcol(
                nutstore,
                "https://dav.jianguoyun.com/dav/MarkQ/entries/".toHttpUrl(),
            ),
        )
    }
}

class UpdateProgressTest {
    @Test
    fun computesPercentFromBytes() {
        val state = com.markq.data.UpdateUiState(
            downloading = true,
            downloadBytes = 25L,
            downloadTotal = 100L,
            downloadVersion = "1.0.3",
        )
        assertEquals(25, state.progressPercent)
        assertTrue(state.showUpdateDialog)
        assertEquals("1.0.3", state.versionLabel)
    }
}

class ApkFileTest {
    @Test
    fun acceptsZipMagic() {
        val file = java.io.File.createTempFile("markq", ".apk")
        file.writeBytes(byteArrayOf(0x50, 0x4B, 0x03, 0x04, 0x00))
        assertTrue(com.markq.data.UpdateChecker.isApkFile(file))
        file.delete()
    }

    @Test
    fun rejectsHtml() {
        val file = java.io.File.createTempFile("markq", ".apk")
        file.writeText("<html>not an apk</html>")
        assertFalse(com.markq.data.UpdateChecker.isApkFile(file))
        file.delete()
    }
}

class SyncErrorsTest {
    @Test
    fun hidesPreconditionFailed() {
        assertTrue(SyncErrors.isSilent("Precondition failed"))
        assertTrue(SyncErrors.isSilent("PUT /dav/MarkQ/entries/a.json failed (412)"))
        assertFalse(SyncErrors.isSilent("PUT /dav/MarkQ/entries/a.json failed (500)"))
        assertFalse(SyncErrors.isSilent(null as String?))
    }
}

class ByteFormatTest {
    @Test
    fun formatsSpeed() {
        assertEquals("500 B/s", ByteFormat.speed(500))
        assertEquals("12 KB/s", ByteFormat.speed(12_000))
        assertEquals("1.5 MB/s", ByteFormat.speed(1_500_000))
    }
}

class MarkColorTest {
    @Test
    fun parsesAndNormalizesHex() {
        assertEquals(0xFFF6C945L, MarkColor.parseArgb("#F6C945"))
        assertEquals("#5B8DEF", MarkColor.normalize("5b8def"))
        assertEquals(null, MarkColor.parseArgb("not-a-color"))
    }

    @Test
    fun lightVersusDarkInk() {
        assertTrue(MarkColor.isLight("#FFFFFF"))
        assertTrue(MarkColor.isLight(UiThemeDefaults.BACKGROUND))
        assertTrue(MarkColor.isLight("#F6C945"))
        assertFalse(MarkColor.isLight("#000000"))
        assertFalse(MarkColor.isLight(UiThemeDefaults.BAR))
        assertFalse(MarkColor.isLight("#0B6E4F"))
    }

    @Test
    fun themeDefaults() {
        assertEquals("#0B6E4F", UiThemeDefaults.BAR)
        assertEquals("#FFFFFF", UiThemeDefaults.BACKGROUND)
        assertEquals("#FFFFFF", UiThemeDefaults.FAB)
        assertEquals("#0B6E4F", UiThemeDefaults.CARD_BORDER)
    }
}

class MergedThemeDefaultTest {
    @Test
    fun defaultThemeIsGuangdaGreen() {
        assertEquals(0xFF1B7A4EL, cn.sysu.kcb.data.prefs.SettingsRepository.DEFAULT_THEME_COLOR)
        assertEquals(0xFF1B7A4EL, cn.sysu.kcb.domain.CourseColors.DEFAULT_THEME)
    }
}

class MarkScopeListsTest {
    @Test
    fun tagsAndPresenceStayInsideOneScope() {
        val rows = listOf(
            "work\u001Fhome" to com.markq.core.MarkScope.SHARED,
            "secret" to com.markq.core.MarkScope.INDEPENDENT,
            "home" to com.markq.core.MarkScope.SHARED,
        )
        assertEquals(
            listOf("home", "work"),
            com.markq.core.MarkScopeLists.tagsForScope(rows, com.markq.core.MarkScope.SHARED),
        )
        assertEquals(
            listOf("secret"),
            com.markq.core.MarkScopeLists.tagsForScope(rows, com.markq.core.MarkScope.INDEPENDENT),
        )
        assertTrue(com.markq.core.MarkScopeLists.hasScope(listOf("shared", "independent"), "shared"))
        assertFalse(com.markq.core.MarkScopeLists.hasScope(listOf("shared"), "independent"))
    }
}

class MarkPrivateDavTest {
    @Test
    fun privateDirStaysOutsideSharedFolder() {
        assertEquals("MarkQ-private", com.markq.core.MarkPrivateDav.resolvedDir("MarkQ", ""))
        assertEquals("MarkQ-private", com.markq.core.MarkPrivateDav.resolvedDir("MarkQ", "MarkQ"))
        assertEquals(
            "https://dav.jianguoyun.com/dav/MarkQ-private/",
            com.markq.core.MarkPrivateDav.collectionUrl(
                "https://dav.jianguoyun.com/dav/",
                "MarkQ",
                "",
                "MarkQ-private",
            ),
        )
        assertTrue(
            !com.markq.core.MarkPrivateDav.collectionUrl(
                "https://dav.jianguoyun.com/dav/",
                "MarkQ",
                "",
                "",
            ).contains("/MarkQ/"),
        )
    }
}

class MarkTagsTest {
    @Test
    fun normalizesAndDedupes() {
        assertEquals(
            listOf("Work", "home"),
            MarkTags.normalize(listOf(" Work ", "work", "home", "", "  ")),
        )
        assertEquals("Work\u001Fhome", MarkTags.encode(listOf("Work", "home")))
        assertEquals(listOf("Work", "home"), MarkTags.decode("Work\u001Fhome"))
        assertTrue(MarkTags.contains("Work\u001Fhome", "work"))
        assertFalse(MarkTags.contains("Work\u001Fhome", "other"))
    }
}

class ImageNamesTest {
    @Test
    fun webpFileNameKeepsBase() {
        assertEquals("photo.webp", ImageNames.webpFileName("photo.jpg"))
        assertEquals("photo.webp", ImageNames.webpFileName("photo"))
        assertEquals("image.webp", ImageNames.webpFileName("   "))
        assertEquals(60, ImageNames.WEBP_QUALITY)
        assertEquals("image/webp", ImageNames.WEBP_MIME)
    }
}

class TemplateMergeTest {
    private fun base() = MarkTemplate(
        id = "t1",
        name = "standup",
        text = "daily notes",
        color = "#5B8DEF",
        tags = listOf("work"),
        createdAt = java.time.Instant.parse("2026-01-01T10:00:00Z"),
        contentUpdatedAt = java.time.Instant.parse("2026-01-01T10:00:00Z"),
        statusUpdatedAt = java.time.Instant.parse("2026-01-01T10:00:00Z"),
        createdBy = "ann",
        updatedBy = "ann",
    )

    @Test
    fun contentFollowsNewerTimestamp() {
        val local = base().copy(
            text = "local text",
            tags = listOf("home"),
            contentUpdatedAt = java.time.Instant.parse("2026-01-01T12:00:00Z"),
        )
        val remote = base().copy(
            text = "remote text",
            tags = listOf("work"),
            contentUpdatedAt = java.time.Instant.parse("2026-01-01T11:00:00Z"),
        )
        val merged = TemplateMerge.merge(local, remote)
        assertEquals("local text", merged.text)
        assertEquals(listOf("home"), merged.tags)
        assertEquals("standup", merged.name)
    }

    @Test
    fun deleteFollowsStatusTimestamp() {
        val local = base().copy(
            text = "keep",
            contentUpdatedAt = java.time.Instant.parse("2026-01-01T12:00:00Z"),
        )
        val remote = base().copy(
            deleted = true,
            deletedBy = "bob",
            deletedAt = java.time.Instant.parse("2026-01-01T13:00:00Z"),
            statusUpdatedAt = java.time.Instant.parse("2026-01-01T13:00:00Z"),
            updatedBy = "bob",
        )
        val merged = TemplateMerge.merge(local, remote)
        assertTrue(merged.deleted)
        assertEquals("bob", merged.deletedBy)
        assertEquals("keep", merged.text)
    }
}

class MarkPlaceTest {
    @Test
    fun prefersReadableName() {
        assertEquals("上海", MarkPlace.format(31.2304, 121.4737, "上海"))
        assertEquals("31.23040, 121.47370", MarkPlace.format(31.2304, 121.4737, "  "))
        assertTrue(MarkPlace.hasFix(31.23, 121.47))
        assertFalse(MarkPlace.hasFix(null, 121.47))
        assertEquals(null, MarkPlace.formatOrNull(null, null, "上海"))
    }

    @Test
    fun mapUrisUseLatLngNotEncodedAddressQuery() {
        val amap = MarkPlace.amapRouteUri(31.2304, 121.4737, "上海")
        assertTrue(amap.startsWith("amapuri://route/plan/"))
        assertTrue(amap.contains("dlat=31.230400"))
        assertTrue(amap.contains("dlon=121.473700"))
        assertTrue(amap.contains("dev=1"))
        assertFalse(amap.contains("%25"))
        assertFalse(amap.contains("q="))
        val encodedOnce = MarkPlace.amapRouteUri(31.2304, 121.4737, "上海")
        assertTrue(encodedOnce.contains("dname=%E4%B8%8A%E6%B5%B7") || encodedOnce.contains("dname=上海"))

        val navi = MarkPlace.amapNaviUri(31.2304, 121.4737, "上海市黄浦区南京东路")
        assertTrue(navi.startsWith("androidamap://navi?"))
        assertTrue(navi.contains("lat=31.230400"))
        assertTrue(navi.contains("lon=121.473700"))

        val baidu = MarkPlace.baiduMarkerUri(31.2304, 121.4737, "上海")
        assertTrue(baidu.startsWith("baidumap://map/marker?"))
        assertTrue(baidu.contains("location=31.230400,121.473700"))
        assertTrue(baidu.contains("coord_type=wgs84"))
        assertTrue(baidu.contains("title=%E4%B8%8A%E6%B5%B7") || baidu.contains("title=上海"))
        assertFalse(baidu.contains("navi"))
        assertFalse(baidu.contains("query="))
        assertFalse(baidu.contains("%25"))
        assertEquals(
            "baidumap://map/geocoder?location=31.230400,121.473700&coord_type=wgs84&src=andr.markq.app",
            MarkPlace.baiduGeocoderUri(31.2304, 121.4737),
        )

        assertEquals("位置", MarkPlace.shortPoiName(null))
        assertEquals("位置", MarkPlace.shortPoiName("  "))
        assertEquals("East Nanjing Road", MarkPlace.shortPoiName("East Nanjing Road, Huangpu, Shanghai"))
    }

    @Test
    fun firstOpenShowsThePinAndKeepsLaterUrisAsFallback() {
        val amap = MarkPlace.amapUris(31.2304, 121.4737, "上海")
        assertTrue(amap[0].startsWith("androidamap://viewMap?"))
        assertTrue(amap[1].startsWith("amapuri://route/plan/"))
        assertTrue(amap[2].startsWith("androidamap://navi?"))
        val baidu = MarkPlace.baiduUris(31.2304, 121.4737, "上海")
        assertTrue(baidu[0].startsWith("baidumap://map/marker?"))
        assertTrue(baidu[1].startsWith("baidumap://map/geocoder?"))
        assertFalse(baidu[0].contains("navi"))
    }
}

class NominatimPlaceTest {
    @Test
    fun cacheKeyRoundsToFourDecimals() {
        assertEquals("31.2304,121.4737", NominatimPlace.cacheKey(31.23041, 121.47370))
        assertEquals(
            NominatimPlace.cacheKey(31.23040, 121.47371),
            NominatimPlace.cacheKey(31.23044, 121.47370),
        )
    }

    @Test
    fun prefersChineseComposedAddress() {
        val parts = NominatimAddressParts(
            road = "南京东路",
            suburb = "黄浦区",
            city = "上海市",
            state = "上海市",
        )
        assertEquals(
            "上海市黄浦区南京东路",
            NominatimPlace.format("East Nanjing Road, Huangpu, Shanghai, China", parts),
        )
    }

    @Test
    fun fallsBackToDisplayName() {
        assertEquals(
            " Trafalgar Square, London, UK ".trim(),
            NominatimPlace.format(" Trafalgar Square, London, UK ", NominatimAddressParts()),
        )
        assertEquals(
            "London",
            NominatimPlace.format(null, NominatimAddressParts(city = "London")),
        )
    }
}

class MarkListVisibilityTest {
    @Test
    fun completedOnlyInCompletedCategory() {
        assertFalse(MarkListVisibility.include(true, listOf("work"), MarkListFilter.All))
        assertTrue(MarkListVisibility.include(true, listOf("work"), MarkListFilter.Completed))
        assertFalse(MarkListVisibility.include(true, listOf("work"), MarkListFilter.Tag("work")))
        assertTrue(MarkListVisibility.include(false, listOf("work"), MarkListFilter.All))
        assertFalse(MarkListVisibility.include(false, listOf("work"), MarkListFilter.Completed))
        assertTrue(MarkListVisibility.include(false, listOf("work"), MarkListFilter.Tag("work")))
        assertFalse(MarkListVisibility.include(false, listOf("home"), MarkListFilter.Tag("work")))
    }

    @Test
    fun justCompletedStaysOnTheCurrentList() {
        assertTrue(
            MarkListVisibility.include(
                completed = true,
                tags = listOf("work"),
                filter = MarkListFilter.All,
                stayVisible = true,
            ),
        )
        assertTrue(
            MarkListVisibility.include(
                completed = true,
                tags = listOf("work"),
                filter = MarkListFilter.Tag("work"),
                stayVisible = true,
            ),
        )
        assertFalse(
            MarkListVisibility.include(
                completed = true,
                tags = listOf("home"),
                filter = MarkListFilter.Tag("work"),
                stayVisible = true,
            ),
        )
        assertFalse(
            MarkListVisibility.include(
                completed = true,
                tags = listOf("work"),
                filter = MarkListFilter.All,
                stayVisible = false,
            ),
        )
        assertTrue(
            MarkListVisibility.include(
                completed = true,
                tags = listOf("work"),
                filter = MarkListFilter.Completed,
            ),
        )
        assertFalse(
            MarkListVisibility.include(
                completed = false,
                tags = emptyList(),
                filter = MarkListFilter.Completed,
                stayVisible = true,
            ),
        )
    }
}

class DnsWireTest {
    @Test
    fun ipLiteralsDoNotNeedDns() {
        assertEquals("223.5.5.5", DnsWire.parseLiteral("223.5.5.5")?.hostAddress)
        assertEquals(null, DnsWire.parseLiteral("dav.jianguoyun.com"))
        assertEquals(null, DnsWire.parseLiteral("localhost"))
        assertTrue(DnsWire.isIpLiteral("8.8.8.8"))
        assertFalse(DnsWire.isIpLiteral("nominatim.openstreetmap.org"))
    }

    @Test
    fun parsesARecordFromCompressedAnswer() {
        val query = DnsWire.query(0x1234, "example.com", DnsWire.TYPE_A)
        val extra = byteArrayOf(
            0xC0.toByte(), 0x0C,
            0x00, 0x01,
            0x00, 0x01,
            0x00, 0x00, 0x00, 0x3C,
            0x00, 0x04,
            93, 184.toByte(), 216.toByte(), 34,
        )
        val msg = ByteArray(query.size + extra.size)
        System.arraycopy(query, 0, msg, 0, query.size)
        System.arraycopy(extra, 0, msg, query.size, extra.size)
        msg[2] = 0x81.toByte()
        msg[3] = 0x80.toByte()
        msg[6] = 0
        msg[7] = 1
        val parsed = DnsWire.parseAnswers(msg, "example.com")
        assertEquals("93.184.216.34", parsed.addresses.single().hostAddress)
        assertEquals(60, parsed.ttlSec)
    }

    @Test
    fun nxDomainYieldsNoAddresses() {
        val query = DnsWire.query(0x22, "missing.example", DnsWire.TYPE_A)
        query[2] = 0x81.toByte()
        query[3] = 0x83.toByte() // NXDOMAIN
        val parsed = DnsWire.parseAnswers(query, "missing.example")
        assertTrue(parsed.addresses.isEmpty())
    }
}

class FileSha256Test {
    @Test
    fun hashesFileBytes() {
        val file = java.io.File.createTempFile("markq", ".bin")
        file.writeBytes(byteArrayOf(1, 2, 3, 4))
        val hex = FileSha256.of(file)
        assertEquals(64, hex.length)
        assertEquals(FileSha256.of(byteArrayOf(1, 2, 3, 4)), hex)
        file.delete()
    }

    @Test
    fun parsesLabeledAndBareHex() {
        val hex = "a".repeat(64)
        assertEquals(hex, FileSha256.parsePublished("SHA256: $hex  MarkQ-1.0.18.apk"))
        assertEquals(hex, FileSha256.parsePublished("sha-256\n$hex\n"))
        assertEquals(hex, FileSha256.parsePublished("$hex  MarkQ-1.0.18.apk"))
        assertEquals(null, FileSha256.parsePublished("no hash here"))
        assertTrue(FileSha256.matches(hex.uppercase(), hex))
    }
}

class TombstoneGcTest {
    @Test
    fun expiresAfterThirtyDays() {
        val now = 1_800_000_000_000L
        assertFalse(TombstoneGc.isExpired(false, now - TombstoneGc.MAX_AGE_MS, now))
        assertFalse(TombstoneGc.isExpired(true, null, now))
        assertFalse(TombstoneGc.isExpired(true, now - TombstoneGc.MAX_AGE_MS + 1, now))
        assertTrue(TombstoneGc.isExpired(true, now - TombstoneGc.MAX_AGE_MS, now))
        assertTrue(TombstoneGc.isExpired(true, now - TombstoneGc.MAX_AGE_MS - 1, now))
    }
}

class MarkSearchTest {
    @Test
    fun matchesTextTagsAndAuthor() {
        assertTrue(MarkSearch.matches("milk", "buy milk", listOf("shop"), "ann"))
        assertTrue(MarkSearch.matches("work", "hello", listOf("Work"), "ann"))
        assertTrue(MarkSearch.matches("ann", "hello", emptyList(), "Ann"))
        assertTrue(MarkSearch.matches("bob", "hello", emptyList(), "ann", "Bob"))
        assertTrue(MarkSearch.matches("buy work", "buy milk", listOf("work"), "ann"))
        assertTrue(MarkSearch.matches("  ", "hello", emptyList(), "ann"))
        assertFalse(MarkSearch.matches("zzz", "hello", listOf("work"), "ann"))
        assertFalse(MarkSearch.matches("milk home", "buy milk", listOf("work"), "ann"))
    }
}

class GithubMirrorTest {
    @Test
    fun prefixesFullGithubHttpsUrl() {
        val src = "https://github.com/pipidu/markQ/releases/download/v1.0.21/MarkQ-1.0.21.apk"
        assertEquals(
            "https://gh.4o.pw/https://github.com/pipidu/markQ/releases/download/v1.0.21/MarkQ-1.0.21.apk",
            GithubMirror.rewrite(src, enabled = true),
        )
    }

    @Test
    fun prefixesApiGithubComForReleaseLookup() {
        val src = "https://api.github.com/repos/pipidu/markQ/releases/latest"
        assertEquals(
            "https://gh.4o.pw/https://api.github.com/repos/pipidu/markQ/releases/latest",
            GithubMirror.rewrite(src, enabled = true),
        )
    }

    @Test
    fun prefixesGithubusercontent() {
        val src = "https://objects.githubusercontent.com/github-production-release-asset-2e65be/file"
        assertEquals(
            "https://gh.4o.pw/$src",
            GithubMirror.rewrite(src, enabled = true),
        )
    }

    @Test
    fun leavesUrlUnchangedWhenDisabled() {
        val src = "https://github.com/pipidu/markQ/releases/download/v1.0.21/MarkQ-1.0.21.apk"
        assertEquals(src, GithubMirror.rewrite(src, enabled = false))
    }

    @Test
    fun doesNotDoublePrefix() {
        val already = "https://gh.4o.pw/https://github.com/pipidu/markQ/releases/download/v1.0.21/MarkQ-1.0.21.apk"
        assertEquals(already, GithubMirror.rewrite(already, enabled = true))
    }

    @Test
    fun rejectsNonGithubHosts() {
        val src = "https://example.com/MarkQ-1.0.21.apk"
        assertEquals(src, GithubMirror.rewrite(src, enabled = true))
    }

    @Test
    fun allowsGithubSubdomains() {
        assertTrue(GithubMirror.isAllowedHost("api.github.com"))
        assertTrue(GithubMirror.isAllowedHost("github.com"))
        assertTrue(GithubMirror.isAllowedHost("raw.githubusercontent.com"))
        assertFalse(GithubMirror.isAllowedHost("evil.com"))
        assertFalse(GithubMirror.isAllowedHost("notgithub.com"))
    }
}

class SyncConflictTest {
    @Test
    fun attachment412DoesNotReplayLocalBytesWithoutIfMatch() = runBlocking {
        val puts = mutableListOf<String?>()
        val failure = runCatching {
            ConditionalPut.run(
                initial = "local-bytes".toByteArray(),
                ifMatch = "etag-old",
                put = { _, match ->
                    puts += match
                    throw ConditionalPut.PreconditionFailed()
                },
                onConflict = { "local-bytes".toByteArray() to null },
            )
        }
        assertTrue(failure.exceptionOrNull() is ConditionalPut.PreconditionFailed)
        assertEquals(listOf("etag-old"), puts)
        assertTrue(puts.none { it == null })
    }

    @Test
    fun entry412RetriesMergedBodyWithRefreshedEtag() = runBlocking {
        val puts = mutableListOf<Pair<String, String?>>()
        var attempts = 0
        val etag = ConditionalPut.run(
            initial = "local-json".toByteArray(),
            ifMatch = "e1",
            put = { body, match ->
                puts += body.toString(Charsets.UTF_8) to match
                attempts++
                if (attempts == 1) throw ConditionalPut.PreconditionFailed()
                "e2"
            },
            onConflict = { "merged-json".toByteArray() to "e2" },
        )
        assertEquals("e2", etag)
        assertEquals("local-json" to "e1", puts[0])
        assertEquals("merged-json" to "e2", puts[1])
        assertTrue(puts.none { it.second == null })
    }

    @Test
    fun repeated412DoesNotForceWriteWithoutIfMatch() = runBlocking {
        val puts = mutableListOf<String?>()
        val failure = runCatching {
            ConditionalPut.run(
                initial = "local-json".toByteArray(),
                ifMatch = "e1",
                put = { _, match ->
                    puts += match
                    throw ConditionalPut.PreconditionFailed()
                },
                onConflict = { "merged-json".toByteArray() to "e-new" },
            )
        }
        assertTrue(failure.exceptionOrNull() is ConditionalPut.PreconditionFailed)
        assertEquals(SyncConflict.MAX_MERGED_PUTS + 1, puts.size)
        assertTrue(puts.all { it != null && it.isNotBlank() })
    }

    @Test
    fun differentAttachmentBytesForkInsteadOfOverwrite() {
        val clash = SyncConflict.resolveAttachment412(
            localSha256 = "local-hash",
            remoteSha256 = "remote-hash",
            remoteEtag = "etag-remote",
            remoteMissing = false,
            forkId = "fork-1",
        )
        assertTrue(clash is SyncConflict.AttachmentConflict.KeepRemoteAndForkLocal)
        assertEquals("fork-1", (clash as SyncConflict.AttachmentConflict.KeepRemoteAndForkLocal).forkId)

        val same = SyncConflict.resolveAttachment412(
            localSha256 = "abc",
            remoteSha256 = "ABC",
            remoteEtag = "etag-same",
            remoteMissing = false,
            forkId = "fork-1",
        )
        assertTrue(same is SyncConflict.AttachmentConflict.AdoptRemote)
        assertEquals("etag-same", (same as SyncConflict.AttachmentConflict.AdoptRemote).etag)

        val gone = SyncConflict.resolveAttachment412(
            localSha256 = "abc",
            remoteSha256 = null,
            remoteEtag = null,
            remoteMissing = true,
            forkId = "fork-1",
        )
        assertTrue(gone is SyncConflict.AttachmentConflict.UploadAsNew)
        assertFalse(SyncConflict.putWithoutMatchAllowed(remoteStillExists = true))
        assertTrue(SyncConflict.putWithoutMatchAllowed(remoteStillExists = false))
        assertTrue(SyncConflict.retryPut(null, 0) is SyncConflict.Retry.Unresolved)
        assertTrue(SyncConflict.retryPut("   ", 0) is SyncConflict.Retry.Unresolved)
    }

    @Test
    fun missingEtagDoesNotBlockTheFollowUpPut() {
        assertEquals("stored", SyncConflict.followUpIfMatch("stored", "live"))
        assertEquals("live", SyncConflict.followUpIfMatch("  ", "live"))
        assertEquals("live", SyncConflict.followUpIfMatch(null, " live "))
        assertEquals(null, SyncConflict.followUpIfMatch(null, null))
        assertEquals(null, SyncConflict.followUpIfMatch("", "   "))
    }

    @Test
    fun remoteFilesFollowMergedEntryNotPreMergeDeletedFlag() {
        assertEquals(
            SyncConflict.FileAction.UploadAttachments,
            SyncConflict.filesFollowMergedEntry(preMergeDeleted = true, mergedDeleted = false),
        )
        assertEquals(
            SyncConflict.FileAction.DeleteRemoteFiles,
            SyncConflict.filesFollowMergedEntry(preMergeDeleted = true, mergedDeleted = true),
        )
        assertEquals(
            SyncConflict.FileAction.DeleteRemoteFiles,
            SyncConflict.filesFollowMergedEntry(preMergeDeleted = false, mergedDeleted = true),
        )
        assertEquals(
            SyncConflict.FileAction.UploadAttachments,
            SyncConflict.filesFollowMergedEntry(preMergeDeleted = false, mergedDeleted = false),
        )
    }
}
