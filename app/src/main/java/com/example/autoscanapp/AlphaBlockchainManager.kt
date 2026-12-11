package com.example.autoscanapp

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.bouncycastle.jce.provider.BouncyCastleProvider
import org.web3j.abi.FunctionEncoder
import org.web3j.abi.FunctionReturnDecoder
import org.web3j.abi.TypeReference
import org.web3j.abi.datatypes.Address
import org.web3j.abi.datatypes.Function
import org.web3j.abi.datatypes.generated.Uint256
import org.web3j.crypto.Credentials
import org.web3j.crypto.Keys
import org.web3j.crypto.Sign
import org.web3j.protocol.Web3j
import org.web3j.protocol.core.DefaultBlockParameterName
import org.web3j.protocol.core.methods.request.Transaction
import org.web3j.protocol.http.HttpService
import org.web3j.tx.RawTransactionManager
import org.web3j.utils.Convert
import org.web3j.utils.Numeric
import java.math.BigDecimal
import java.math.BigInteger
import java.nio.ByteBuffer
import java.security.Security

data class UserWallet(
    val address: String,
    val privateKey: String
)

object AlphaBlockchainManager {

    private const val SEPOLIA_RPC_URL = "https://ethereum-sepolia-rpc.publicnode.com"
    private const val SEPOLIA_CHAIN_ID = 11155111L
    private const val PREFS_NAME = "autoscan_alpha_wallets"

    private val treasuryPrivateKey: String
        get() = BuildConfig.TREASURY_PRIVATE_KEY

    // Contrato ERC-20 AlphaToken desplegado en Sepolia
    var contractAddress: String = "0x3d9fecc3f7ceebf5e819b31f0b68b0488391766f"

    private var isBouncyCastleConfigured = false

    init {
        setupBouncyCastle()
    }

    @Synchronized
    private fun setupBouncyCastle() {
        if (isBouncyCastleConfigured) return
        val provider = Security.getProvider(BouncyCastleProvider.PROVIDER_NAME)
        if (provider != null && provider.javaClass != BouncyCastleProvider::class.java) {
            Security.removeProvider(BouncyCastleProvider.PROVIDER_NAME)
            Security.insertProviderAt(BouncyCastleProvider(), 1)
        } else if (provider == null) {
            Security.insertProviderAt(BouncyCastleProvider(), 1)
        }
        isBouncyCastleConfigured = true
    }

    private val web3j: Web3j by lazy {
        Web3j.build(HttpService(SEPOLIA_RPC_URL))
    }

    val treasuryAddress: String by lazy {
        setupBouncyCastle()
        Credentials.create(treasuryPrivateKey).address
    }

    fun getOrCreateUserWallet(context: Context, usuarioId: String): UserWallet {
        setupBouncyCastle()
        val keyPrefix = usuarioId.ifBlank { "default_user" }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val savedAddress = prefs.getString("${keyPrefix}_address", null)
        val savedPrivateKey = prefs.getString("${keyPrefix}_pk", null)

        if (!savedAddress.isNullOrBlank() &&
            !savedPrivateKey.isNullOrBlank() &&
            savedPrivateKey.removePrefix("0x").length == 64
        ) {
            return UserWallet(address = savedAddress, privateKey = savedPrivateKey)
        }

        return resetUserWallet(context, usuarioId)
    }

    fun resetUserWallet(context: Context, usuarioId: String): UserWallet {
        setupBouncyCastle()
        val keyPrefix = usuarioId.ifBlank { "default_user" }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val ecKeyPair = Keys.createEcKeyPair()
        val credentials = Credentials.create(ecKeyPair)
        val newWallet = UserWallet(
            address = credentials.address,
            privateKey = Numeric.toHexStringNoPrefixZeroPadded(ecKeyPair.privateKey, 64)
        )

        prefs.edit()
            .putString("${keyPrefix}_address", newWallet.address)
            .putString("${keyPrefix}_pk", newWallet.privateKey)
            .apply()

        return newWallet
    }

    suspend fun getAlphaBalance(walletAddress: String): Result<BigDecimal> = withContext(Dispatchers.IO) {
        try {
            if (contractAddress.isBlank()) {
                return@withContext Result.failure(Exception("No hay dirección de contrato configurada"))
            }

            val function = Function(
                "balanceOf",
                listOf(Address(walletAddress)),
                listOf(object : TypeReference<Uint256>() {})
            )
            val encodedFunction = FunctionEncoder.encode(function)

            val response = web3j.ethCall(
                Transaction.createEthCallTransaction(walletAddress, contractAddress, encodedFunction),
                DefaultBlockParameterName.LATEST
            ).send()

            if (response.hasError()) {
                return@withContext Result.failure(Exception("Error ethCall: ${response.error.message}"))
            }

            val rawHex = response.value
            if (rawHex.isNullOrBlank() || rawHex == "0x") {
                return@withContext Result.failure(
                    Exception("El contrato en $contractAddress devolvió vacío (0x).")
                )
            }

            val decoded = FunctionReturnDecoder.decode(rawHex, function.outputParameters)
            val rawBalance = (decoded.firstOrNull()?.value as? BigInteger) ?: BigInteger.ZERO
            val humanBalance = Convert.fromWei(BigDecimal(rawBalance), Convert.Unit.ETHER)

            Result.success(humanBalance)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Pago Gasless (0 SepoliaETH requeridos):
     * 1. Verifica saldo suficiente (en Sepolia o en el saldo local sincronizado).
     * 2. Firma criptográficamente (ECDSA personal_sign) la orden de compra con la wallet del usuario.
     * 3. Devuelve la firma hexadecimal (0x...) como comprobante verificable para Supabase.
     */
    suspend fun signGaslessPurchase(
        userWallet: UserWallet,
        piezaId: String,
        amountAlpha: Double,
        fallbackLocalBalance: Double = 0.0
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            setupBouncyCastle()
            if (userWallet.privateKey.isBlank()) {
                return@withContext Result.failure(Exception("Wallet de usuario no inicializada"))
            }

            val onChainBalance = getAlphaBalance(userWallet.address)
                .getOrNull()
                ?.toDouble() ?: 0.0
            val availableBalance = maxOf(onChainBalance, fallbackLocalBalance)

            if (availableBalance < amountAlpha) {
                return@withContext Result.failure(
                    Exception("Saldo insuficiente ($availableBalance ALPHA disponibles, se requieren $amountAlpha ALPHA)")
                )
            }

            val credentials = Credentials.create(userWallet.privateKey)
            val timestamp = System.currentTimeMillis()
            val payload = "AutoScanApp|Compra|pieza=$piezaId|precio=$amountAlpha ALPHA|buyer=${userWallet.address}|ts=$timestamp"

            val signatureData = Sign.signPrefixedMessage(payload.toByteArray(Charsets.UTF_8), credentials.ecKeyPair)
            val signatureBytes = ByteBuffer.allocate(65)
                .put(signatureData.r)
                .put(signatureData.s)
                .put(signatureData.v)
                .array()

            val signatureHex = Numeric.toHexString(signatureBytes)
            Result.success(signatureHex)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Mantiene compatibilidad con las llamadas existentes: ejecuta el pago gasless firmado.
     */
    suspend fun payFromUserToTreasury(
        userWallet: UserWallet,
        amountAlpha: Double,
        piezaId: String = "marketplace_item",
        fallbackLocalBalance: Double = 0.0
    ): Result<String> {
        return signGaslessPurchase(
            userWallet = userWallet,
            piezaId = piezaId,
            amountAlpha = amountAlpha,
            fallbackLocalBalance = fallbackLocalBalance
        )
    }

    /**
     * Ingreso (Faucet / Recarga): Tesorería -> Wallet del usuario
     */
    suspend fun depositToUser(userAddress: String, amountAlpha: Double): Result<String> {
        return transferAlpha(
            toAddress = userAddress,
            amountAlpha = BigDecimal.valueOf(amountAlpha),
            senderPrivateKey = treasuryPrivateKey
        )
    }

    suspend fun transferAlpha(
        toAddress: String,
        amountAlpha: BigDecimal,
        senderPrivateKey: String = treasuryPrivateKey
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            setupBouncyCastle()
            if (senderPrivateKey.isBlank()) {
                return@withContext Result.failure(Exception("Clave privada no configurada"))
            }
            val senderCredentials = Credentials.create(senderPrivateKey)
            val amountInWei = Convert.toWei(amountAlpha, Convert.Unit.ETHER).toBigInteger()

            val function = Function(
                "transfer",
                listOf(Address(toAddress), Uint256(amountInWei)),
                emptyList()
            )
            val encodedFunction = FunctionEncoder.encode(function)

            val networkGasPrice = web3j.ethGasPrice().send().gasPrice
            val boostedGasPrice = networkGasPrice.multiply(BigInteger.valueOf(13)).divide(BigInteger.TEN)

            val txManager = RawTransactionManager(web3j, senderCredentials, SEPOLIA_CHAIN_ID)
            val response = txManager.sendTransaction(
                boostedGasPrice,
                BigInteger.valueOf(150_000L),
                contractAddress,
                encodedFunction,
                BigInteger.ZERO
            )

            if (response.hasError()) {
                return@withContext Result.failure(Exception(response.error.message))
            }

            val txHash = response.transactionHash
            var receipt = web3j.ethGetTransactionReceipt(txHash).send().transactionReceipt
            var attempts = 0
            while (!receipt.isPresent && attempts < 35) {
                delay(2000)
                receipt = web3j.ethGetTransactionReceipt(txHash).send().transactionReceipt
                attempts++
            }

            val txReceipt = receipt.orElseThrow {
                Exception("Tiempo agotado esperando confirmación en Sepolia. Hash: $txHash")
            }

            if (!txReceipt.isStatusOK) {
                return@withContext Result.failure(
                    Exception("La transferencia fue revertida en la red (gas usado: ${txReceipt.gasUsed})")
                )
            }

            Result.success(txHash)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}