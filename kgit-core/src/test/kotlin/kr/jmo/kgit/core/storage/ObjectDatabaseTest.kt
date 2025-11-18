package kr.jmo.kgit.core.storage

import kr.jmo.kgit.core.Oid
import kr.jmo.kgit.core.objects.*
import java.nio.file.Files
import java.nio.file.Path
import kotlin.io.path.*
import kotlin.test.*

class ObjectDatabaseTest {
    private lateinit var tempDir: Path
    private lateinit var gitDir: GitDirectory
    private lateinit var odb: ObjectDatabase

    @BeforeTest
    fun setup() {
        tempDir = Files.createTempDirectory("kgit-test")
        gitDir = GitDirectory(tempDir)
        gitDir.initialize()
        odb = ObjectDatabase(gitDir)
    }

    @AfterTest
    fun cleanup() {
        tempDir.toFile().deleteRecursively()
    }

    @Test
    fun `write blob object`() {
        val blob = Blob.from("hello world")
        val oid = odb.write(blob)

        assertEquals(blob.oid, oid)
        assertTrue(odb.exists(oid))
    }

    @Test
    fun `read blob object`() {
        val original = Blob.from("test content")
        val oid = odb.write(original)

        val result = odb.read(oid)
        assertTrue(result.isSuccess)

        val loaded = result.getOrThrow()
        assertTrue(loaded is Blob)
        assertEquals(original, loaded)
    }

    @Test
    fun `write and read empty blob`() {
        val blob = Blob.from("")
        val oid = odb.write(blob)

        val loaded = odb.read(oid).getOrThrow() as Blob
        assertEquals(blob, loaded)
    }

    @Test
    fun `write and read binary blob`() {
        val binaryData = ByteArray(256) { it.toByte() }
        val blob = Blob.from(binaryData)
        val oid = odb.write(blob)

        val loaded = odb.read(oid).getOrThrow() as Blob
        assertTrue(loaded.content.contentEquals(binaryData))
    }

    @Test
    fun `write tree object`() {
        val entry1 = TreeEntry(FileMode.REGULAR_FILE, "file.txt", Oid("a".repeat(40)))
        val entry2 = TreeEntry(FileMode.DIRECTORY, "dir", Oid("b".repeat(40)))
        val tree = Tree.from(entry1, entry2)

        val oid = odb.write(tree)
        assertEquals(tree.oid, oid)
        assertTrue(odb.exists(oid))
    }

    @Test
    fun `read tree object`() {
        val entry1 = TreeEntry(FileMode.REGULAR_FILE, "a.txt", Oid("a".repeat(40)))
        val entry2 = TreeEntry(FileMode.EXECUTABLE_FILE, "script.sh", Oid("b".repeat(40)))
        val entry3 = TreeEntry(FileMode.DIRECTORY, "subdir", Oid("c".repeat(40)))

        val original = Tree.from(entry1, entry2, entry3)
        val oid = odb.write(original)

        val loaded = odb.read(oid).getOrThrow() as Tree
        assertEquals(original.entries.size, loaded.entries.size)
        assertEquals(original.entries[0], loaded.entries[0])
        assertEquals(original.entries[1], loaded.entries[1])
        assertEquals(original.entries[2], loaded.entries[2])
    }

    @Test
    fun `read empty tree`() {
        val tree = Tree.empty()
        val oid = odb.write(tree)

        val loaded = odb.read(oid).getOrThrow() as Tree
        assertTrue(loaded.entries.isEmpty())
    }

    @Test
    fun `write same object twice returns same oid`() {
        val blob = Blob.from("duplicate test")
        val oid1 = odb.write(blob)
        val oid2 = odb.write(blob)

        assertEquals(oid1, oid2)
    }

    @Test
    fun `exists returns false for non-existent object`() {
        val nonExistentOid = Oid("f".repeat(40))
        assertFalse(odb.exists(nonExistentOid))
    }

    @Test
    fun `read non-existent object returns failure`() {
        val nonExistentOid = Oid("e".repeat(40))
        val result = odb.read(nonExistentOid)

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is ObjectNotFoundException)
    }

    @Test
    fun `write creates correct directory structure`() {
        val blob = Blob.from("test")
        val oid = odb.write(blob)

        val objectPath = gitDir.getObjectPath(oid.sha)
        assertTrue(objectPath.exists())
        assertTrue(objectPath.parent.exists())

        val dirName = oid.sha.substring(0, 2)
        val fileName = oid.sha.substring(2)
        assertEquals(dirName, objectPath.parent.name)
        assertEquals(fileName, objectPath.name)
    }

    @Test
    fun `compressed object can be decompressed`() {
        val longText = "compression test ".repeat(100)
        val blob = Blob.from(longText)
        val oid = odb.write(blob)

        val objectPath = gitDir.getObjectPath(oid.sha)
        val compressedSize = objectPath.fileSize()
        val originalSize = blob.serialize().size.toLong()

        assertTrue(compressedSize < originalSize, "Compressed size should be smaller")
    }

    @Test
    fun `tree with various file modes`() {
        val entries = listOf(
            TreeEntry(FileMode.REGULAR_FILE, "regular.txt", Oid("a".repeat(40))),
            TreeEntry(FileMode.EXECUTABLE_FILE, "exec.sh", Oid("b".repeat(40))),
            TreeEntry(FileMode.SYMBOLIC_LINK, "link", Oid("c".repeat(40))),
            TreeEntry(FileMode.DIRECTORY, "dir", Oid("d".repeat(40)))
        )

        val tree = Tree.from(entries)
        val oid = odb.write(tree)

        val loaded = odb.read(oid).getOrThrow() as Tree
        assertEquals(4, loaded.entries.size)

        val regularEntry = loaded.entries.find { it.name == "regular.txt" }
        assertNotNull(regularEntry)
        assertEquals(FileMode.REGULAR_FILE, regularEntry.mode)

        val execEntry = loaded.entries.find { it.name == "exec.sh" }
        assertNotNull(execEntry)
        assertEquals(FileMode.EXECUTABLE_FILE, execEntry.mode)

        val linkEntry = loaded.entries.find { it.name == "link" }
        assertNotNull(linkEntry)
        assertEquals(FileMode.SYMBOLIC_LINK, linkEntry.mode)

        val dirEntry = loaded.entries.find { it.name == "dir" }
        assertNotNull(dirEntry)
        assertEquals(FileMode.DIRECTORY, dirEntry.mode)
    }
}
