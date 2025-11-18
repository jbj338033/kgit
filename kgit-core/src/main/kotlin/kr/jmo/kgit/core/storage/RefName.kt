package kr.jmo.kgit.core.storage

@JvmInline
value class RefName(val fullName: String) {
    init {
        require(fullName.isNotBlank()) { "Ref name cannot be blank" }
        require(!fullName.startsWith('.')) { "Ref name cannot start with '.'" }
        require(!fullName.endsWith(".lock")) { "Ref name cannot end with '.lock'" }
        require(!fullName.contains("..")) { "Ref name cannot contain '..'" }
        require(!fullName.contains("@{")) { "Ref name cannot contain '@{'" }
        require(!fullName.contains(' ')) { "Ref name cannot contain spaces" }
        require(!fullName.contains('~')) { "Ref name cannot contain '~'" }
        require(!fullName.contains('^')) { "Ref name cannot contain '^'" }
        require(!fullName.contains(':')) { "Ref name cannot contain ':'" }
        require(!fullName.contains('?')) { "Ref name cannot contain '?'" }
        require(!fullName.contains('*')) { "Ref name cannot contain '*'" }
        require(!fullName.contains('[')) { "Ref name cannot contain '['" }
        require(!fullName.endsWith('/')) { "Ref name cannot end with '/'" }
        require(!fullName.endsWith('.')) { "Ref name cannot end with '.'" }
        require(!fullName.contains('\n')) { "Ref name cannot contain newlines" }
    }

    val shortName: String
        get() = when {
            fullName.startsWith("refs/heads/") -> fullName.removePrefix("refs/heads/")
            fullName.startsWith("refs/tags/") -> fullName.removePrefix("refs/tags/")
            fullName.startsWith("refs/remotes/") -> fullName.removePrefix("refs/remotes/")
            else -> fullName
        }

    val isBranch: Boolean get() = fullName.startsWith("refs/heads/")
    val isTag: Boolean get() = fullName.startsWith("refs/tags/")
    val isRemote: Boolean get() = fullName.startsWith("refs/remotes/")

    companion object {
        fun branch(name: String): RefName = RefName("refs/heads/$name")
        fun tag(name: String): RefName = RefName("refs/tags/$name")
        fun remote(remote: String, branch: String): RefName = RefName("refs/remotes/$remote/$branch")
    }
}
