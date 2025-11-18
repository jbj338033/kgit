package kr.jmo.kgit.core.objects

sealed class ObjectType(val type: String) {
    data object Blob : ObjectType("blob")
    data object Tree : ObjectType("tree")
    data object Commit : ObjectType("commit")
    data object Tag : ObjectType("tag")

    companion object {
        fun fromString(type: String): ObjectType? = when (type) {
            "blob" -> Blob
            "tree" -> Tree
            "commit" -> Commit
            "tag" -> Tag
            else -> null
        }
    }
}
