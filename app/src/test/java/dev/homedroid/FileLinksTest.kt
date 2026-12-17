package dev.homedroid

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

class FileLinksTest {
    @get:Rule val tmp = TemporaryFolder()

    @Test fun theJvmUsesJavaNio() {
        assertFalse(FileLinks.legacy)
        assertSame(FileLinks.Nio, FileLinks.ops)
    }

    @Test fun symlinksAreCreatedAndRead() {
        val target = tmp.newFile("target")
        val link = File(tmp.root, "link")
        FileLinks.Nio.symlink(target.path, link.path)
        assertEquals(target.path, FileLinks.Nio.readlink(link.path))
    }

    @Test(expected = IOException::class)
    fun readingAPlainFileAsALinkFails() {
        FileLinks.Nio.readlink(tmp.newFile("plain").path)
    }

    @Test fun permissionBitsRoundTripAsOctal() {
        val f = tmp.newFile("script")
        for (mode in listOf(0b111_101_101, 0b110_100_000, 0b100_000_000)) {
            FileLinks.Nio.chmod(f.path, mode)
            assertEquals(Integer.toOctalString(mode), Integer.toOctalString(FileLinks.Nio.mode(f.path)))
        }
    }

    @Test fun aMissingFileHasNoMode() {
        assertEquals(-1, FileLinks.Nio.mode(File(tmp.root, "missing").path))
    }

    @Test fun theModeOfALinkIsTheLinksOwn() {
        val target = tmp.newFile("t")
        FileLinks.Nio.chmod(target.path, 0b110_000_000)
        val link = File(tmp.root, "l")
        FileLinks.Nio.symlink(target.path, link.path)
        // NOFOLLOW_LINKS: a symlink reports its own bits (0777 on Linux), not its target's.
        assertEquals("777", Integer.toOctalString(FileLinks.Nio.mode(link.path)))
    }
}
