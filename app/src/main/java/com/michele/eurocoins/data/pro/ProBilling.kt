package com.michele.eurocoins.data.pro

import android.app.Activity
import android.content.Context
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams

import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.acknowledgePurchase
import com.android.billingclient.api.queryProductDetails
import com.android.billingclient.api.queryPurchasesAsync
import com.michele.eurocoins.BuildConfig
import com.michele.eurocoins.R
import com.michele.eurocoins.text.str
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlin.coroutines.resume

/**
 * Acquisto del Pro con Google Play Billing: un prodotto in-app non consumabile ([BuildConfig.PRO_PRODUCT_ID],
 * da creare con lo stesso ID in Play Console) che sblocca le funzioni in più (l'app non ha pubblicità). Il Play Store è l'unica fonte di
 * verità: qui si tiene solo una copia locale del risultato ([KEY_IS_PRO]) perché un utente Pro senza rete
 * non deve perdere le funzioni Pro, e la si riallinea a ogni avvio e a ogni ritorno nell'app ([refresh]).
 *
 * **Nessun server**: la verifica lato server delle ricevute non c'è. Per un acquisto di pochi euro che
 * sblocca funzioni che non ci costano niente (tutto è in locale) è un rischio accettato; se il Pro
 * sbloccasse funzioni con costi per noi (un server, un'API a pagamento) andrebbe rivisto.
 *
 * Non provato end-to-end: serve un'app in Play Console con il prodotto attivo e un tester di licenza.
 */
class ProBilling(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val connectMutex = Mutex()

    private var productDetails: ProductDetails? = null

    private val _state = MutableStateFlow(ProState(isPro = effectivePro(prefs.getBoolean(KEY_IS_PRO, false), debugMode())))

    val state: StateFlow<ProState> = _state.asStateFlow()

    private val client: BillingClient = BillingClient.newBuilder(appContext)
        .setListener { result, purchases -> onPurchasesUpdated(result, purchases) }
        .enablePendingPurchases(PendingPurchasesParams.newBuilder().enableOneTimeProducts().build())
        .enableAutoServiceReconnection()
        .build()

    /**
     * Debug: il selettore "Pro source" della sezione Developer (Play / Pro / Free, vedi [DebugProMode]); null nelle build
     * di release, dove conta solo Play. Senza scelta salvata vale la vecchia chiave `debug_pro` (interruttore "Simulate
     * Pro"): accesa = [DebugProMode.PRO], altrimenti [DebugProMode.PLAY].
     */
    fun debugMode(): DebugProMode? {
        if (!BuildConfig.DEBUG) return null
        val saved = prefs.getString(KEY_DEBUG_MODE, null)?.let { name -> DebugProMode.entries.firstOrNull { it.name == name } }
        return saved ?: if (prefs.getBoolean(KEY_DEBUG_PRO, false)) DebugProMode.PRO else DebugProMode.PLAY
    }

    /**
     * Debug: cambia la fonte del Pro e riallinea subito lo stato, quindi le funzioni Pro si sbloccano o si bloccano senza
     * riavviare. Non fa niente nelle build di release: `BuildConfig.DEBUG` è falso e R8 toglie il ramo.
     */
    fun setDebugMode(mode: DebugProMode) {
        if (!BuildConfig.DEBUG) return
        prefs.edit().putString(KEY_DEBUG_MODE, mode.name).remove(KEY_DEBUG_PRO).apply()
        _state.update { it.copy(isPro = effectivePro(prefs.getBoolean(KEY_IS_PRO, false), mode)) }
    }

    /** Riallinea prezzo e acquisti con Play: all'avvio, al ritorno nell'app e dal pulsante di ripristino. */
    fun refresh() {
        scope.launch { sync(userInitiated = false) }
    }

    /** "Restore purchase": stessa verifica, ma dice all'utente com'è andata. */
    fun restore() {
        scope.launch { sync(userInitiated = true) }
    }

    fun clearMessage() = _state.update { it.copy(message = null) }

    /**
     * Apre la schermata di acquisto di Play. Senza prodotto caricato (offline, app non in Play) spiega e basta. Un secondo
     * tocco mentre si è occupati non fa niente (il pulsante si spegne solo al disegno successivo).
     */
    fun purchase(activity: Activity) {
        if (!_state.value.canUnlock) return
        scope.launch {
            _state.update { it.copy(busy = true, message = null) }
            if (!connect()) return@launch fail(UNAVAILABLE)
            val details = productDetails ?: loadProductDetails() ?: return@launch fail(UNAVAILABLE)
            val params = BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(
                    listOf(BillingFlowParams.ProductDetailsParams.newBuilder().setProductDetails(details).build()),
                )
                .build()
            val result = client.launchBillingFlow(activity, params)
            when (result.responseCode) {
                BillingClient.BillingResponseCode.OK -> _state.update { it.copy(busy = false) }
                BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> sync(userInitiated = true)
                else -> {
                    // I dettagli del prodotto scadono: al prossimo tentativo si richiedono a Play, o fallirebbe sempre.
                    productDetails = null
                    fail(UNAVAILABLE)
                }
            }
        }
    }

    /** Una verifica silenziosa non tocca `busy`: potrebbe finire mentre un acquisto è in corso e riaccendere il pulsante. */
    private suspend fun sync(userInitiated: Boolean) {
        if (userInitiated) _state.update { it.copy(busy = true, message = null) }
        if (!connect()) {
            if (userInitiated) fail(UNAVAILABLE)
            return
        }
        if (productDetails == null) loadProductDetails()
        val result = client.queryPurchasesAsync(QueryPurchasesParams.newBuilder().setProductType(BillingClient.ProductType.INAPP).build())
        if (result.billingResult.responseCode != BillingClient.BillingResponseCode.OK) {
            // Verifica fallita: non è un "no", il valore salvato resta com'era.
            if (userInitiated) fail(UNAVAILABLE)
            return
        }
        val ownership = applyPurchases(result.purchasesList)
        if (userInitiated) {
            val message = when (ownership) {
                Ownership.OWNED -> str(R.string.pro_restored)
                Ownership.PENDING -> PENDING_MESSAGE
                Ownership.NONE -> str(R.string.pro_none)
            }
            _state.update { it.copy(busy = false, message = message) }
        }
    }

    private fun onPurchasesUpdated(result: BillingResult, purchases: List<Purchase>?) {
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> scope.launch {
                val ownership = applyPurchases(purchases.orEmpty())
                _state.update {
                    it.copy(
                        busy = false,
                        message = when (ownership) {
                            Ownership.OWNED -> str(R.string.pro_thanks)
                            Ownership.PENDING -> PENDING_MESSAGE
                            Ownership.NONE -> null
                        },
                    )
                }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> _state.update { it.copy(busy = false) }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> refresh()
            else -> _state.update { it.copy(busy = false, message = UNAVAILABLE) }
        }
    }

    /** Salva l'esito, conferma (acknowledge) gli acquisti completati — senza, Play li rimborsa dopo 3 giorni. */
    private suspend fun applyPurchases(purchases: List<Purchase>): Ownership {
        val productId = BuildConfig.PRO_PRODUCT_ID
        val snapshots = purchases.map {
            PurchaseSnapshot(
                productIds = it.products,
                purchased = it.purchaseState == Purchase.PurchaseState.PURCHASED,
                pending = it.purchaseState == Purchase.PurchaseState.PENDING,
            )
        }
        val ownership = resolveOwnership(snapshots, productId)
        purchases
            .filter { productId in it.products && it.purchaseState == Purchase.PurchaseState.PURCHASED && !it.isAcknowledged }
            .forEach { client.acknowledgePurchase(AcknowledgePurchaseParams.newBuilder().setPurchaseToken(it.purchaseToken).build()) }
        val pro = resolveCachedPro(previous = prefs.getBoolean(KEY_IS_PRO, false), ownership = ownership)
        prefs.edit().putBoolean(KEY_IS_PRO, pro).apply()
        _state.update { it.copy(isPro = effectivePro(pro, debugMode()), pending = ownership == Ownership.PENDING) }
        return ownership
    }

    private suspend fun loadProductDetails(): ProductDetails? {
        val params = QueryProductDetailsParams.newBuilder()
            .setProductList(
                listOf(
                    QueryProductDetailsParams.Product.newBuilder()
                        .setProductId(BuildConfig.PRO_PRODUCT_ID)
                        .setProductType(BillingClient.ProductType.INAPP)
                        .build(),
                ),
            )
            .build()
        val result = client.queryProductDetails(params)
        val details = result.productDetailsList?.firstOrNull()
            ?.takeIf { result.billingResult.responseCode == BillingClient.BillingResponseCode.OK }
        productDetails = details
        _state.update { it.copy(price = details?.oneTimePurchaseOfferDetails?.formattedPrice) }
        return details
    }

    private fun fail(message: String) {
        _state.update { it.copy(busy = false, message = message) }
    }

    /** Connessione al servizio Play, una alla volta; true se pronta. */
    private suspend fun connect(): Boolean = connectMutex.withLock {
        if (client.isReady) return true
        suspendCancellableCoroutine { continuation ->
            client.startConnection(object : BillingClientStateListener {
                override fun onBillingSetupFinished(result: BillingResult) {
                    if (continuation.isActive) continuation.resume(result.responseCode == BillingClient.BillingResponseCode.OK)
                }

                override fun onBillingServiceDisconnected() {
                    if (continuation.isActive) continuation.resume(false)
                }
            })
        }
    }

    private companion object {
        const val PREFS_NAME = "pro"
        const val KEY_IS_PRO = "is_pro"
        const val KEY_DEBUG_PRO = "debug_pro"
        const val KEY_DEBUG_MODE = "debug_pro_mode"
        val UNAVAILABLE: String get() = str(R.string.pro_unavailable)
    }
}
