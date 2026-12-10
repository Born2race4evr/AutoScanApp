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
import org.web3j.protocol.Web3j
import org.web3j.protocol.core.DefaultBlockParameterName
import org.web3j.protocol.core.methods.request.Transaction
import org.web3j.protocol.http.HttpService
import org.web3j.tx.RawTransactionManager
import org.web3j.tx.Transfer
import org.web3j.utils.Convert
import java.math.BigDecimal
import java.math.BigInteger
import java.security.Security

data class UserWallet(
    val address: String,
    val privateKey: String
)

object AlphaBlockchainManager {

    private const val SEPOLIA_RPC_URL = "https://ethereum-sepolia-rpc.publicnode.com"
    private const val SEPOLIA_CHAIN_ID = 11155111L
    private const val PREFS_NAME = "autoscan_alpha_wallets"

    // Wallet oficial de AutoScanApp (Tesorería / Tienda)
    private const val TREASURY_PRIVATE_KEY = "tu_clave_privada_aqui"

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
        Credentials.create(TREASURY_PRIVATE_KEY).address
    }

    /**
     * Obtiene la wallet Ethereum del usuario o la crea y guarda vinculada a su usuarioId.
     */
    fun getOrCreateUserWallet(context: Context, usuarioId: String): UserWallet {
        setupBouncyCastle()
        val keyPrefix = usuarioId.ifBlank { "default_user" }
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        val savedAddress = prefs.getString("${keyPrefix}_address", null)
        val savedPrivateKey = prefs.getString("${keyPrefix}_pk", null)

        if (!savedAddress.isNullOrBlank() && !savedPrivateKey.isNullOrBlank()) {
            return UserWallet(address = savedAddress, privateKey = savedPrivateKey)
        }

        val ecKeyPair = Keys.createEcKeyPair()
        val credentials = Credentials.create(ecKeyPair)
        val newWallet = UserWallet(
            address = credentials.address,
            privateKey = ecKeyPair.privateKey.toString(16)
        )

        prefs.edit()
            .putString("${keyPrefix}_address", newWallet.address)
            .putString("${keyPrefix}_pk", newWallet.privateKey)
            .apply()

        return newWallet
    }

    /**
     * Comprueba si la wallet del usuario tiene SepoliaETH suficiente para pagar gas.
     * Si no tiene, la tesorería le transfiere 0.005 SepoliaETH automáticamente.
     */
    private suspend fun ensureUserHasGas(userAddress: String) = withContext(Dispatchers.IO) {
        val ethBalanceWei = web3j.ethGetBalance(userAddress, DefaultBlockParameterName.LATEST)
            .send()
            .balance
        val minRequiredWei = Convert.toWei("0.002", Convert.Unit.ETHER).toBigInteger()

        if (ethBalanceWei < minRequiredWei) {
            val treasuryCredentials = Credentials.create(TREASURY_PRIVATE_KEY)
            val txManager = RawTransactionManager(web3j, treasuryCredentials, SEPOLIA_CHAIN_ID)
            val transfer = Transfer(web3j, txManager)
            transfer.sendFunds(
                userAddress,
                BigDecimal("0.005"),
                Convert.Unit.ETHER
            ).send()
        }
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
     * Ingreso (Faucet / Recarga): Tesorería -> Wallet del usuario
     */
    suspend fun depositToUser(userAddress: String, amountAlpha: Double): Result<String> {
        return transferAlpha(
            toAddress = userAddress,
            amountAlpha = BigDecimal.valueOf(amountAlpha),
            senderPrivateKey = TREASURY_PRIVATE_KEY,
            fundGasForSender = false
        )
    }

    /**
     * Pago o Retiro: Wallet del usuario -> Tesorería (Tienda AutoScanApp)
     */
    suspend fun payFromUserToTreasury(userWallet: UserWallet, amountAlpha: Double): Result<String> {
        return transferAlpha(
            toAddress = treasuryAddress,
            amountAlpha = BigDecimal.valueOf(amountAlpha),
            senderPrivateKey = userWallet.privateKey,
            fundGasForSender = true
        )
    }

    suspend fun transferAlpha(
        toAddress: String,
        amountAlpha: BigDecimal,
        senderPrivateKey: String = TREASURY_PRIVATE_KEY,
        fundGasForSender: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            setupBouncyCastle()
            val senderCredentials = Credentials.create(senderPrivateKey)

            if (fundGasForSender) {
                ensureUserHasGas(senderCredentials.address)
            }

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