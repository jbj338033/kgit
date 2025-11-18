package kr.jmo.kgit.core.objects

import kr.jmo.kgit.core.Oid
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class BlobTest {
    @Test
    fun `create blob from text`() {
        val blob = Blob.from("hello world")

        assertEquals(ObjectType.Blob, blob.type)
        assertTrue(blob.content.contentEquals("hello world".toByteArray()))
    }

    @Test
    fun `create blob from bytes`() {
        val bytes = byteArrayOf(1, 2, 3, 4, 5)
        val blob = Blob.from(bytes)

        assertEquals(ObjectType.Blob, blob.type)
        assertTrue(blob.content.contentEquals(bytes))
    }

    @Test
    fun `blob serialization includes header and content`() {
        val blob = Blob.from("test")
        val serialized = blob.serialize()

        val expected = "blob 4\u0000test".toByteArray()
        assertTrue(serialized.contentEquals(expected))
    }

    @Test
    fun `blob oid is computed from serialized form`() {
        val blob = Blob.from("what is up, doc?")

        val expectedOid = Oid.compute(blob.serialize())
        assertEquals(expectedOid, blob.oid)
    }

    @Test
    fun `empty blob is valid`() {
        val blob = Blob.from("")

        assertEquals(ObjectType.Blob, blob.type)
        assertTrue(blob.content.isEmpty())

        val serialized = blob.serialize()
        val expected = "blob 0\u0000".toByteArray()
        assertTrue(serialized.contentEquals(expected))
    }

    @Test
    fun `blob equality based on content`() {
        val blob1 = Blob.from("same content")
        val blob2 = Blob.from("same content")
        val blob3 = Blob.from("different content")

        assertEquals(blob1, blob2)
        assertEquals(blob1.hashCode(), blob2.hashCode())
        assertTrue(blob1 != blob3)
    }

    @Test
    fun `blob with binary content`() {
        val binaryData = ByteArray(256) { it.toByte() }
        val blob = Blob.from(binaryData)

        assertTrue(blob.content.contentEquals(binaryData))

        val serialized = blob.serialize()
        val headerEnd = serialized.indexOf(0.toByte())
        val extractedContent = serialized.copyOfRange(headerEnd + 1, serialized.size)

        assertTrue(extractedContent.contentEquals(binaryData))
    }
}
