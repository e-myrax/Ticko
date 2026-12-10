package com.example.solana

import android.util.Base64
import com.example.util.Base58
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

/**
 * Pure-Kotlin builder for unsigned Solana legacy SystemProgram::Transfer transactions
 * ready for signing & broadcasting via Mobile Wallet Adapter (`signAndSendTransactions`).
 */
object SolanaTransferBuilder {

    private val SYSTEM_PROGRAM_ID = ByteArray(32) // 11111111111111111111111111111111

    fun buildSolTransferBytes(
        senderBase58: String,
        recipientBase58: String,
        lamports: Long,
        recentBlockhashBase58: String
    ): ByteArray {
        require(lamports > 0L) { "Transfer amount must be greater than zero." }
        val senderKey = Base58.decode(senderBase58.trim())
        val recipientKey = Base58.decode(recipientBase58.trim())
        val blockhash = Base58.decode(recentBlockhashBase58.trim())

        require(senderKey.size == 32) { "Invalid sender Solana address." }
        require(recipientKey.size == 32) { "Invalid recipient Solana address." }
        require(blockhash.size == 32) { "Invalid Solana recent blockhash." }

        val sameAccount = senderKey.contentEquals(recipientKey)

        val messageOut = ByteArrayOutputStream()
        // Message Header: [numRequiredSignatures, numReadonlySignedAccounts, numReadonlyUnsignedAccounts]
        messageOut.write(1)
        messageOut.write(0)
        messageOut.write(1)

        // Account keys (compact-u16 length)
        if (sameAccount) {
            writeCompactU16(messageOut, 2)
            messageOut.write(senderKey)
            messageOut.write(SYSTEM_PROGRAM_ID)
        } else {
            writeCompactU16(messageOut, 3)
            messageOut.write(senderKey)
            messageOut.write(recipientKey)
            messageOut.write(SYSTEM_PROGRAM_ID)
        }

        // Recent blockhash (32 bytes)
        messageOut.write(blockhash)

        // Compiled instructions (compact-u16 length = 1)
        writeCompactU16(messageOut, 1)

        // Instruction 0: SystemProgram::Transfer
        val programIdIndex = if (sameAccount) 1 else 2
        messageOut.write(programIdIndex)

        // Account indices [from, to]
        writeCompactU16(messageOut, 2)
        messageOut.write(0)
        messageOut.write(if (sameAccount) 0 else 1)

        // Instruction data: u32 LE instruction index (2 = Transfer) + u64 LE lamports
        val dataBytes = ByteBuffer.allocate(12)
            .order(ByteOrder.LITTLE_ENDIAN)
            .putInt(2)
            .putLong(lamports)
            .array()
        writeCompactU16(messageOut, dataBytes.size)
        messageOut.write(dataBytes)

        val messageBytes = messageOut.toByteArray()

        // Full unsigned transaction: [compact-u16(1), 64-byte placeholder sig, messageBytes]
        val txOut = ByteArrayOutputStream()
        writeCompactU16(txOut, 1)
        txOut.write(ByteArray(64))
        txOut.write(messageBytes)
        return txOut.toByteArray()
    }

    fun buildSolTransferBase64(
        senderBase58: String,
        recipientBase58: String,
        lamports: Long,
        recentBlockhashBase58: String
    ): String {
        val bytes = buildSolTransferBytes(
            senderBase58 = senderBase58,
            recipientBase58 = recipientBase58,
            lamports = lamports,
            recentBlockhashBase58 = recentBlockhashBase58
        )
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun isValidSolanaPublicKey(address: String): Boolean {
        val cleaned = address.trim()
        if (cleaned.length !in 32..44) return false
        return runCatching { Base58.decode(cleaned).size == 32 }.getOrDefault(false)
    }

    private fun writeCompactU16(out: ByteArrayOutputStream, value: Int) {
        var rem = value
        while (true) {
            var elem = rem and 0x7F
            rem = rem ushr 7
            if (rem == 0) {
                out.write(elem)
                break
            } else {
                elem = elem or 0x80
                out.write(elem)
            }
        }
    }
}
