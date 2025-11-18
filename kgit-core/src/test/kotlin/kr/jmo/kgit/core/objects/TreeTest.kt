package kr.jmo.kgit.core.objects

import kr.jmo.kgit.core.Oid
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class TreeTest {
    private val testOid1 = Oid("a".repeat(40))
    private val testOid2 = Oid("b".repeat(40))
    private val testOid3 = Oid("c".repeat(40))

    @Test
    fun `create empty tree`() {
        val tree = Tree.empty()

        assertEquals(ObjectType.Tree, tree.type)
        assertTrue(tree.entries.isEmpty())
    }

    @Test
    fun `create tree with single entry`() {
        val entry = TreeEntry(FileMode.REGULAR_FILE, "file.txt", testOid1)
        val tree = Tree.from(entry)

        assertEquals(1, tree.entries.size)
        assertEquals(entry, tree.entries[0])
    }

    @Test
    fun `create tree with multiple entries`() {
        val entry1 = TreeEntry(FileMode.REGULAR_FILE, "a.txt", testOid1)
        val entry2 = TreeEntry(FileMode.REGULAR_FILE, "b.txt", testOid2)
        val entry3 = TreeEntry(FileMode.DIRECTORY, "dir", testOid3)

        val tree = Tree.from(entry1, entry2, entry3)

        assertEquals(3, tree.entries.size)
    }

    @Test
    fun `entries are automatically sorted`() {
        val entry1 = TreeEntry(FileMode.REGULAR_FILE, "z.txt", testOid1)
        val entry2 = TreeEntry(FileMode.REGULAR_FILE, "a.txt", testOid2)
        val entry3 = TreeEntry(FileMode.REGULAR_FILE, "m.txt", testOid3)

        val tree = Tree.from(entry1, entry2, entry3)

        assertEquals("a.txt", tree.entries[0].name)
        assertEquals("m.txt", tree.entries[1].name)
        assertEquals("z.txt", tree.entries[2].name)
    }

    @Test
    fun `directories sorted as if they have trailing slash`() {
        val fileEntry = TreeEntry(FileMode.REGULAR_FILE, "dir.txt", testOid1)
        val dirEntry = TreeEntry(FileMode.DIRECTORY, "dir", testOid2)

        val tree = Tree.from(fileEntry, dirEntry)

        assertEquals("dir.txt", tree.entries[0].name)
        assertEquals("dir", tree.entries[1].name)
    }

    @Test
    fun `reject duplicate entry names`() {
        val entry1 = TreeEntry(FileMode.REGULAR_FILE, "same.txt", testOid1)
        val entry2 = TreeEntry(FileMode.REGULAR_FILE, "same.txt", testOid2)

        assertFailsWith<IllegalArgumentException> {
            Tree.from(entry1, entry2)
        }
    }

    @Test
    fun `reject unsorted entries`() {
        val entry1 = TreeEntry(FileMode.REGULAR_FILE, "b.txt", testOid1)
        val entry2 = TreeEntry(FileMode.REGULAR_FILE, "a.txt", testOid2)

        assertFailsWith<IllegalArgumentException> {
            Tree(listOf(entry1, entry2))
        }
    }

    @Test
    fun `tree entry name validation`() {
        assertFailsWith<IllegalArgumentException> {
            TreeEntry(FileMode.REGULAR_FILE, "", testOid1)
        }

        assertFailsWith<IllegalArgumentException> {
            TreeEntry(FileMode.REGULAR_FILE, "has/slash", testOid1)
        }

        assertFailsWith<IllegalArgumentException> {
            TreeEntry(FileMode.REGULAR_FILE, "has\u0000null", testOid1)
        }
    }

    @Test
    fun `tree serialization format`() {
        val entry = TreeEntry(FileMode.REGULAR_FILE, "test.txt", testOid1)
        val tree = Tree.from(entry)

        val serialized = tree.serialize()
        val serializedString = String(serialized)

        assertTrue(serializedString.startsWith("tree "))
        assertTrue(serializedString.contains("\u0000"))
        assertTrue(serializedString.contains("100644 test.txt"))
    }

    @Test
    fun `tree entry comparison`() {
        val file1 = TreeEntry(FileMode.REGULAR_FILE, "a.txt", testOid1)
        val file2 = TreeEntry(FileMode.REGULAR_FILE, "b.txt", testOid2)
        val dir = TreeEntry(FileMode.DIRECTORY, "a", testOid3)

        assertTrue(file1 < dir)
        assertTrue(file1 < file2)
        assertTrue(dir < file2)
    }

    @Test
    fun `file mode types`() {
        assertEquals("100644", FileMode.REGULAR_FILE.octal)
        assertEquals("100755", FileMode.EXECUTABLE_FILE.octal)
        assertEquals("120000", FileMode.SYMBOLIC_LINK.octal)
        assertEquals("40000", FileMode.DIRECTORY.octal)

        assertTrue(FileMode.DIRECTORY.isDirectory)
        assertTrue(!FileMode.REGULAR_FILE.isDirectory)
    }

    @Test
    fun `file mode from octal`() {
        assertEquals(FileMode.REGULAR_FILE, FileMode.from("100644"))
        assertEquals(FileMode.EXECUTABLE_FILE, FileMode.from("100755"))
        assertEquals(FileMode.SYMBOLIC_LINK, FileMode.from("120000"))
        assertEquals(FileMode.DIRECTORY, FileMode.from("40000"))
        assertEquals(null, FileMode.from("invalid"))
    }
}
