package com.example.solana

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.example.data.remote.SolanaRpcClient
import com.example.data.security.SecurityEnclaveManager
import com.example.domain.model.WalletSessionState
import com.example.util.Base58
import com.solana.mobilewalletadapter.clientlib.ActivityResultSender
import com.solana.mobilewalletadapter.clientlib.ConnectionIdentity
import com.solana.mobilewalletadapter.clientlib.MobileWalletAdapter
import com.solana.mobilewalletadapter.clientlib.Solana
import com.solana.mobilewalletadapter.clientlib.TransactionResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

private const val TAG = "SolanaWalletManager"

sealed interface WalletTxOutcome {
    data class Confirmed(val signatureBase58: String, val status: String) : WalletTxOutcome
    data class Rejected(val message: String) : WalletTxOutcome
    data class NoWalletInstalled(val message: String) : WalletTxOutcome
}

/**
 * Manages Solana Mobile Wallet Adapter (MWA 2.0) and Seeker Seed Vault sessions:
 * - Connects & authorizes installed Solana wallets (Seeker Seed Vault, Phantom, Solflare, Backpack)
 * - Persists encrypted MWA auth tokens & public key inside StrongBox KeyStore
 * - Verifies Seeker Genesis Token ownership & SOL balance via Solana Mainnet RPC
 * - Signs and dispatches serialized Jupiter VersionedTransactions via signAndSendTransactions
 */
class SolanaWalletManager(
    private val context: Context,
    private val securityEnclave: SecurityEnclaveManager,
    private val solanaRpcClient: SolanaRpcClient
) {
    private val walletAdapter = MobileWalletAdapter(
        connectionIdentity = ConnectionIdentity(
            identityUri = Uri.parse("https://connect.solanamobile.com"),
            iconUri = Uri.parse("favicon.ico"),
            identityName = "CoinGecko VoiceTrader"
        )
    ).apply {
        blockchain = Solana.Mainnet
    }

    private val _sessionState = MutableStateFlow(WalletSessionState())
    val sessionState: StateFlow<WalletSessionState> = _sessionState.asStateFlow()

    suspend fun restoreSavedSession() {
        val savedPubKey = securityEnclave.getSavedWalletAddress()
        val savedToken = securityEnclave.getSavedAuthToken()
        val savedLabel = securityEnclave.getSavedWalletLabel()
        if (!savedToken.isNullOrBlank()) {
            walletAdapter.authToken = savedToken
        }
        if (!savedPubKey.isNullOrBlank()) {
            _sessionState.update {
                it.copy(
                    isConnected = true,
                    publicKeyBase58 = savedPubKey,
                    shortAddress = formatShortAddress(savedPubKey),
                    walletLabel = savedLabel ?: "Seeker / MWA",
                    authTokenPresent = !savedToken.isNullOrBlank()
                )
            }
            refreshAccountMetrics(savedPubKey)
        }
    }

    fun hasInstalledMwaWallet(): Boolean {
        val mwaIntent = Intent("solana.intent.action.MWA")
        val matches = context.packageManager.queryIntentActivities(
            mwaIntent,
            PackageManager.MATCH_DEFAULT_ONLY
        )
        return matches.isNotEmpty()
    }

    /**
     * Initiates an MWA `transact` session to connect/authorize with the Seeker Seed Vault
     * or an installed MWA-compliant Solana wallet (Phantom, Solflare, etc.).
     */
    suspend fun connectWallet(sender: ActivityResultSender): Result<WalletSessionState> {
        _sessionState.update { it.copy(isConnecting = true) }
        return try {
            val savedToken = securityEnclave.getSavedAuthToken()
            if (!savedToken.isNullOrBlank()) {
                walletAdapter.authToken = savedToken
            }

            val result = walletAdapter.transact(sender) { authResult ->
                authResult
            }

            when (result) {
                is TransactionResult.Success -> {
                    val authResult = result.payload
                    val primaryAccount = authResult.accounts.firstOrNull()
                    val pubKeyBytes = primaryAccount?.publicKey
                        ?: return Result.failure(IllegalStateException("Wallet returned no Solana accounts."))
                    val pubKeyBase58 = Base58.encode(pubKeyBytes)
                    val label = primaryAccount.accountLabel ?: "Solana Mobile Wallet"
                    val newToken = authResult.authToken

                    walletAdapter.authToken = newToken
                    securityEnclave.saveWalletSession(newToken, pubKeyBase58, label)

                    val updated = WalletSessionState(
                        isConnected = true,
                        publicKeyBase58 = pubKeyBase58,
                        shortAddress = formatShortAddress(pubKeyBase58),
                        walletLabel = label,
                        isConnecting = false,
                        authTokenPresent = true
                    )
                    _sessionState.value = updated
                    refreshAccountMetrics(pubKeyBase58)
                    Result.success(_sessionState.value)
                }

                is TransactionResult.NoWalletFound -> {
                    _sessionState.update { it.copy(isConnecting = false) }
                    Result.failure(
                        IllegalStateException(
                            "No MWA wallet found. Install Phantom, Solflare, or open on Solana Seeker."
                        )
                    )
                }

                is TransactionResult.Failure -> {
                    _sessionState.update { it.copy(isConnecting = false) }
                    Result.failure(result.e)
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "MWA connectWallet error", e)
            _sessionState.update { it.copy(isConnecting = false) }
            Result.failure(e)
        }
    }

    /**
     * Requests the connected MWA wallet / Seed Vault to sign and broadcast a serialized
     * VersionedTransaction returned by Jupiter Aggregator.
     */
    suspend fun signAndSendSerializedTransaction(
        sender: ActivityResultSender,
        serializedTxBase64: String
    ): WalletTxOutcome {
        return try {
            val txBytes = Base64.decode(serializedTxBase64, Base64.DEFAULT)
            val savedToken = securityEnclave.getSavedAuthToken()
            if (!savedToken.isNullOrBlank()) {
                walletAdapter.authToken = savedToken
            }

            val result = walletAdapter.transact(sender) { authResult ->
                authResult.accounts.firstOrNull()?.let { account ->
                    val pubKey = Base58.encode(account.publicKey)
                    securityEnclave.saveWalletSession(
                        authResult.authToken,
                        pubKey,
                        account.accountLabel
                    )
                }
                signAndSendTransactions(arrayOf(txBytes))
            }

            when (result) {
                is TransactionResult.Success -> {
                    val sigBytes = result.payload.signatures.firstOrNull()
                        ?: return WalletTxOutcome.Rejected("Wallet did not return a transaction signature.")
                    val signatureBase58 = Base58.encode(sigBytes)
                    val status = solanaRpcClient.getSignatureConfirmationStatus(signatureBase58)
                    _sessionState.value.publicKeyBase58?.let { refreshAccountMetrics(it) }
                    WalletTxOutcome.Confirmed(signatureBase58, status)
                }

                is TransactionResult.NoWalletFound -> {
                    WalletTxOutcome.NoWalletInstalled(
                        "No Solana MWA wallet installed on this device."
                    )
                }

                is TransactionResult.Failure -> {
                    WalletTxOutcome.Rejected(result.e.localizedMessage ?: "Transaction rejected by wallet.")
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "MWA signAndSendSerializedTransaction failed", e)
            WalletTxOutcome.Rejected(e.localizedMessage ?: "Signing failed.")
        }
    }

    /**
     * Signs an arbitrary message payload (used for off-chain verification / NFC intent attestation).
     */
    suspend fun signMessage(
        sender: ActivityResultSender,
        messageBytes: ByteArray
    ): Result<ByteArray> {
        return try {
            val result = walletAdapter.transact(sender) { authResult ->
                val address = authResult.accounts.firstOrNull()?.publicKey
                    ?: throw IllegalStateException("No authorized account.")
                signMessagesDetached(arrayOf(messageBytes), arrayOf(address))
            }
            when (result) {
                is TransactionResult.Success -> {
                    val sig = result.payload.messages.firstOrNull()?.signatures?.firstOrNull()
                        ?: return Result.failure(IllegalStateException("Empty signature returned."))
                    Result.success(sig)
                }
                is TransactionResult.NoWalletFound -> {
                    Result.failure(IllegalStateException("No MWA wallet found on device."))
                }
                is TransactionResult.Failure -> Result.failure(result.e)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun disconnect(sender: ActivityResultSender? = null) {
        runCatching {
            if (sender != null && walletAdapter.authToken != null) {
                walletAdapter.disconnect(sender)
            }
        }
        walletAdapter.authToken = null
        securityEnclave.clearWalletSession()
        _sessionState.value = WalletSessionState()
    }

    suspend fun refreshAccountMetrics(publicKeyBase58: String) {
        val balance = solanaRpcClient.getSolBalance(publicKeyBase58)
        val hasGenesis = solanaRpcClient.checkGenesisTokenPresence(publicKeyBase58)
        val existingGuardrails = securityEnclave.guardrailsFlow
        _sessionState.update {
            it.copy(
                solBalance = balance,
                hasGenesisToken = hasGenesis
            )
        }
        if (hasGenesis) {
            // Update genesisVerified flag inside encrypted guardrails
            val current = securityEnclave.guardrailsFlow.first()
            if (!current.genesisVerified) {
                securityEnclave.saveGuardrails(current.copy(genesisVerified = true))
            }
        }
    }

    private fun formatShortAddress(addr: String): String {
        return if (addr.length > 10) "${addr.take(4)}...${addr.takeLast(4)}" else addr
    }
}
