package kr.jmo.kgit.core.objects

import kr.jmo.kgit.core.Oid

interface GitObject {
    val type: ObjectType
    val oid: Oid

    fun serialize(): ByteArray
}
