package org.apwlabs.krypton.root

object SecureSpace {
    private const val NAME = "Krypton Space"
    private const val PROFILE_FLAG = 0x1000
    private const val MANAGED_FLAG = 0x20
    private val existing = Regex("""UserInfo\{(\d+):$NAME:([0-9a-fA-F]+)""")
    private val created = Regex("""created user id (\d+)""")

    class Space(val id: Int, val profile: Boolean)

    sealed interface Outcome {
        data class Done(val message: String) : Outcome
        data class ProfileRefused(val reason: String) : Outcome
    }

    private suspend fun require(command: String): String {
        val result = Root.run(command)
        if (!result.ok) error(result.output.ifBlank { "The system refused that command" })
        return result.output
    }

    private suspend fun find(): Space? {
        val match = existing.find(require("pm list users")) ?: return null
        val flags = match.groupValues[2].toInt(16)
        return Space(
            match.groupValues[1].toInt(),
            flags and (MANAGED_FLAG or PROFILE_FLAG) != 0
        )
    }

    private fun idFrom(output: String) = created.find(output)?.groupValues?.get(1)?.toInt()

    private suspend fun createUser(): Int {
        val command = "pm create-user '$NAME'"
        var result = Root.run(command)
        if (idFrom(result.output) == null) {
            Root.run("setprop fw.max_users 8")
            result = Root.run(command)
        }
        return idFrom(result.output)
            ?: error(result.output.ifBlank { "This phone didn't allow a new user" })
    }

    private suspend fun prepare(space: Space, packageName: String) {
        require("am start-user ${space.id}")
        require("pm install-existing --user ${space.id} $packageName")
        Root.run("settings put --user ${space.id} secure user_setup_complete 1")
    }

    private suspend fun launch(space: Space, packageName: String) {
        val start = "am start --user ${space.id} -n $packageName/org.apwlabs.krypton.MainActivity"
        val output = if (space.profile) require(start) else {
            Root.run("settings put global user_switcher_enabled 1")
            require("am switch-user ${space.id} && sleep 3 && $start")
        }
        if (output.contains("Error:")) error(output)
    }

    suspend fun open(packageName: String, asSeparateUser: Boolean): Outcome = runCatching {
        var space = find()
        val fresh = space == null
        if (space == null) {
            space = if (asSeparateUser) Space(createUser(), false) else {
                val result = Root.run("pm create-user --profileOf 0 --managed '$NAME'")
                val id = idFrom(result.output)
                    ?: return@runCatching Outcome.ProfileRefused(result.output)
                Space(id, true)
            }
        }
        try {
            prepare(space, packageName)
        } catch (e: Exception) {
            if (fresh) Root.run("pm remove-user ${space.id}")
            throw e
        }
        launch(space, packageName)
        Outcome.Done(if (fresh) "Secure space created. It has its own empty vault." else "")
    }.getOrElse { Outcome.Done(it.message ?: "Couldn't open the secure space") }

    suspend fun lock(): String = runCatching {
        val space = find() ?: return@runCatching "There is no secure space yet"
        require("am stop-user -f ${space.id}")
        "Secure space locked"
    }.getOrElse { it.message ?: "Couldn't lock the secure space" }

    suspend fun delete(): String = runCatching {
        val space = find() ?: return@runCatching "There is no secure space yet"
        require("pm remove-user ${space.id}")
        "Secure space deleted"
    }.getOrElse { it.message ?: "Couldn't delete the secure space" }
}
