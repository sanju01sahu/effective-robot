package com.effective.robot.data

import com.jcraft.jsch.ChannelExec
import com.jcraft.jsch.JSch
import com.jcraft.jsch.Session
import com.jcraft.jsch.HostKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.Properties


data class SshConfig(
    val host: String,
    val port: Int,
    val username: String,
    val authType: String,
    val password: String,
    val privateKey: String,
    val passphrase: String,
    val knownHostsPath: String
)

data class SshResult(
    val stdout: String,
    val stderr: String,
    val exitCode: Int
)

class SshClient {
    fun scanHostKey(config: SshConfig): HostKey {
        val jsch = JSch()
        val session: Session = jsch.getSession(config.username, config.host, config.port)
        session.setConfig(Properties().apply { put("StrictHostKeyChecking", "no") })
        session.connect(15000)
        val hostKey = session.hostKey
        session.disconnect()
        return hostKey
    }

    suspend fun runCommand(config: SshConfig, command: String, stdin: String?): SshResult {
        return withContext(Dispatchers.IO) {
            val jsch = JSch()
            if (config.knownHostsPath.isNotBlank()) {
                jsch.setKnownHosts(config.knownHostsPath)
            }
            if (config.authType == "key" && config.privateKey.isNotBlank()) {
                val keyBytes = config.privateKey.toByteArray(StandardCharsets.UTF_8)
                val passBytes = if (config.passphrase.isBlank()) null else config.passphrase.toByteArray(StandardCharsets.UTF_8)
                jsch.addIdentity("embedded-key", keyBytes, null, passBytes)
            }

            val session: Session = jsch.getSession(config.username, config.host, config.port)
            if (config.authType == "password") {
                session.setPassword(config.password)
            }
            val configProps = Properties().apply {
                put("StrictHostKeyChecking", "yes")
                put("PreferredAuthentications", if (config.authType == "key") "publickey" else "password")
            }
            session.setConfig(configProps)
            session.connect(15000)

            val channel = session.openChannel("exec") as ChannelExec
            channel.setCommand(command)

            val stdout = ByteArrayOutputStream()
            val stderr = ByteArrayOutputStream()
            val outStream = channel.inputStream
            val errStream = channel.errStream

            channel.connect(15000)

            if (!stdin.isNullOrBlank()) {
                channel.outputStream.use { os ->
                    os.write(stdin.toByteArray(StandardCharsets.UTF_8))
                    os.flush()
                }
            }

            val outThread = Thread {
                outStream.copyTo(stdout)
            }
            val errThread = Thread {
                errStream.copyTo(stderr)
            }
            outThread.start()
            errThread.start()

            while (!channel.isClosed) {
                Thread.sleep(50)
            }
            outThread.join()
            errThread.join()

            val code = channel.exitStatus
            channel.disconnect()
            session.disconnect()

            SshResult(
                stdout = stdout.toString(StandardCharsets.UTF_8.name()).trimEnd(),
                stderr = stderr.toString(StandardCharsets.UTF_8.name()).trimEnd(),
                exitCode = code
            )
        }
    }
}
