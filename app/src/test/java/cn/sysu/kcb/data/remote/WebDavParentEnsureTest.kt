package cn.sysu.kcb.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WebDavParentEnsureTest {
    @Test
    fun nutstorePathSkipsDavRootAndCreatesSubfolder() {
        assertEquals(
            listOf("/dav/sysukcb/"),
            WebDavClient.webDavParentsToCreate(listOf("dav", "sysukcb", "sysukcb.json")),
        )
    }

    @Test
    fun knownParentsAreNotCreatedAgain() {
        assertEquals(
            emptyList<String>(),
            WebDavClient.webDavParentsToCreate(
                listOf("dav", "sysukcb", "sysukcb.json"),
                alreadyEnsured = setOf("/dav/sysukcb/"),
            ),
        )
        assertEquals(
            emptyList<String>(),
            WebDavClient.webDavParentsToCreate(
                listOf("dav", "sysukcb", "alice.json"),
                alreadyEnsured = setOf("/DAV/sysukcb/"),
            ),
        )
    }

    @Test
    fun deeperPathsCreateEachMissingFolder() {
        assertEquals(
            listOf("/dav/a/", "/dav/a/b/"),
            WebDavClient.webDavParentsToCreate(listOf("dav", "a", "b", "c.json")),
        )
        assertEquals(
            listOf("/dav/a/b/"),
            WebDavClient.webDavParentsToCreate(
                listOf("dav", "a", "b", "c.json"),
                alreadyEnsured = setOf("/dav/a/"),
            ),
        )
    }

    @Test
    fun rootFileAndShortPathsNeedNoParents() {
        assertTrue(WebDavClient.webDavParentsToCreate(listOf("sysukcb.json")).isEmpty())
        assertTrue(WebDavClient.webDavParentsToCreate(emptyList()).isEmpty())
        assertEquals(
            listOf("/sysukcb/"),
            WebDavClient.webDavParentsToCreate(listOf("sysukcb", "sysukcb.json")),
        )
    }

    @Test
    fun splitAndJoinKeepTheStoredFileUrl() {
        val nutstore = WebDavClient.splitDavLocation(WebDavClient.DEFAULT_NUTSTORE_FILE_URL)
        assertEquals("https://dav.jianguoyun.com/dav/", nutstore.address)
        assertEquals("sysukcb", nutstore.dir)
        assertEquals("sysukcb.json", nutstore.fileName)
        assertEquals(
            WebDavClient.DEFAULT_NUTSTORE_FILE_URL,
            WebDavClient.joinDavLocation(nutstore.address, nutstore.dir, nutstore.fileName),
        )
        val custom = "https://cloud.example.com/remote.php/dav/files/user/kcb/notes.json"
        val location = WebDavClient.splitDavLocation(custom)
        assertEquals("https://cloud.example.com/remote.php/dav/files/user/", location.address)
        assertEquals("kcb", location.dir)
        assertEquals("notes.json", location.fileName)
        assertEquals(custom, WebDavClient.joinDavLocation(location.address, location.dir, location.fileName))
    }
}
