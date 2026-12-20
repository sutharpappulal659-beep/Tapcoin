package com.example

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Message
import android.util.Base64
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.viewinterop.AndroidView
import androidx.credentials.CredentialManager
import com.example.data.TapCoinCloudRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutFromFirebaseAndCredentials
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.TapCoinTheme
import com.example.ui.utils.ShareUtils
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val databaseId = getString(R.string.firestore_database_id)
        val firestore = FirebaseFirestore.getInstance(databaseId)
        val repository = TapCoinCloudRepository(firestore = firestore, auth = Firebase.auth)

        setContent {
            TapCoinTheme {
                TapCoinRoot(repository = repository)
            }
        }
    }
}

@Composable
private fun TapCoinRoot(repository: TapCoinCloudRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = {
                currentUser = Firebase.auth.currentUser
            }
        )
    } else {
        key(user.uid) {
            TapCoinWebHost(
                currentUser = user,
                repository = repository,
                onSignOutGoogle = {
                    signOutFromFirebaseAndCredentials(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = {
                            currentUser = null
                        }
                    )
                }
            )
        }
    }
}

private class TapCoinShareBridge(
    private val context: Context,
    private val onSaveApk: () -> Unit,
    private val onShareApk: (Boolean) -> Unit
) {
    @JavascriptInterface
    fun shareWhatsApp(message: String) {
        ShareUtils.shareOnWhatsApp(context, message)
    }

    @JavascriptInterface
    fun shareTelegram(message: String) {
        ShareUtils.shareOnTelegram(context, message)
    }

    @JavascriptInterface
    fun shareGeneric(message: String) {
        ShareUtils.shareGeneric(context, message, "Share TapCoin App Link")
    }

    @JavascriptInterface
    fun saveApkToPhone() {
        onSaveApk()
    }

    @JavascriptInterface
    fun shareApkFile(preferWhatsApp: Boolean) {
        onShareApk(preferWhatsApp)
    }
}

private class TapCoinCloudBridge(
    private val webView: WebView,
    private val repository: TapCoinCloudRepository,
    private val scope: CoroutineScope,
    private val userEmail: String,
    private val onPickScreenshot: () -> Unit,
    private val onSignOutGoogle: () -> Unit
) {
    private val saveMutex = Mutex()
    private var playerListener: ListenerRegistration? = null
    private var tasksListener: ListenerRegistration? = null

    fun clearListeners() {
        playerListener?.remove()
        playerListener = null
        tasksListener?.remove()
        tasksListener = null
    }

    @JavascriptInterface
    fun getSignedInEmail(): String = userEmail

    @JavascriptInterface
    fun checkMobileAccount(mobile: String) {
        scope.launch {
            val result = repository.checkAndLoadOrCreateAccount(mobile)
            val json = JSONObject().apply {
                put("mobile", mobile)
                result.onSuccess { loaded ->
                    put("ok", true)
                    put("existsInCloud", loaded.existsInCloud)
                    put("account", loaded.account.toWebJson())
                }.onFailure { err ->
                    put("ok", false)
                    put("error", err.localizedMessage ?: "Cloud check failed")
                }
            }.toString()
            dispatchJs("window.__onCloudLoginResult(${JSONObject.quote(json)})")
        }
    }

    @JavascriptInterface
    fun startPlayerListener(mobile: String) {
        webView.post {
            clearListeners()
            playerListener = repository.observePlayerAccount(
                mobile = mobile,
                onUpdate = { account ->
                    val json = JSONObject().apply {
                        put("ok", true)
                        put("mobile", mobile)
                        put("account", account.toWebJson())
                    }.toString()
                    dispatchJs("window.__onCloudAccountSync(${JSONObject.quote(json)})")
                },
                onError = { /* handled via handleFirestoreError */ }
            )
        }
    }

    @JavascriptInterface
    fun stopPlayerListener() {
        webView.post {
            playerListener?.remove()
            playerListener = null
        }
    }

    @JavascriptInterface
    fun startTasksListener() {
        webView.post {
            tasksListener?.remove()
            tasksListener = repository.observeTasks(
                onUpdate = { list ->
                    val json = JSONObject().apply {
                        put("ok", true)
                        put("tasks", JSONArray(list.map { it.toWebJson() }))
                    }.toString()
                    dispatchJs("window.__onCloudTasksSync(${JSONObject.quote(json)})")
                },
                onError = { /* handled via handleFirestoreError */ }
            )
        }
    }

    @JavascriptInterface
    fun listCustomTasks() {
        scope.launch {
            val result = repository.listTasks()
            val json = JSONObject().apply {
                result.onSuccess { list ->
                    put("ok", true)
                    put("tasks", JSONArray(list.map { it.toWebJson() }))
                }.onFailure { err ->
                    put("ok", false)
                    put("error", err.localizedMessage ?: "Failed to load tasks")
                }
            }.toString()
            dispatchJs("window.__onCloudTasksSync(${JSONObject.quote(json)})")
        }
    }

    @JavascriptInterface
    fun createCustomTask(adminMobile: String, taskType: String, title: String, priceRupees: Long) {
        scope.launch {
            val result = repository.createCustomTask(adminMobile, taskType, title, priceRupees)
            val json = JSONObject().apply {
                result.onSuccess { task ->
                    put("ok", true)
                    put("task", task.toWebJson())
                }.onFailure { err ->
                    put("ok", false)
                    put("error", err.localizedMessage ?: "Failed to add task")
                }
            }.toString()
            dispatchJs("window.__onCloudCreateTaskResult(${JSONObject.quote(json)})")
        }
    }

    @JavascriptInterface
    fun deleteCustomTask(taskId: String) {
        scope.launch {
            val result = repository.deleteCustomTask(taskId)
            val json = JSONObject().apply {
                put("taskId", taskId)
                result.onSuccess {
                    put("ok", true)
                }.onFailure { err ->
                    put("ok", false)
                    put("error", err.localizedMessage ?: "Failed to remove task")
                }
            }.toString()
            dispatchJs("window.__onCloudDeleteTaskResult(${JSONObject.quote(json)})")
        }
    }

    @JavascriptInterface
    fun saveAccountState(mobile: String, stateJson: String) {
        scope.launch {
            saveMutex.withLock {
                val result = repository.saveAccountState(mobile, stateJson)
                val json = JSONObject().apply {
                    put("mobile", mobile)
                    result.onSuccess {
                        put("ok", true)
                    }.onFailure { err ->
                        put("ok", false)
                        put("error", err.localizedMessage ?: "Cloud save failed")
                    }
                }.toString()
                dispatchJs("window.__onCloudSaveResult(${JSONObject.quote(json)})")
            }
        }
    }

    @JavascriptInterface
    fun listAdminPlayers() {
        scope.launch {
            val result = repository.listPlayers()
            val json = JSONObject().apply {
                result.onSuccess { list ->
                    put("ok", true)
                    val arr = JSONArray()
                    list.forEach { acc -> arr.put(acc.toWebJson()) }
                    put("players", arr)
                }.onFailure { err ->
                    put("ok", false)
                    put("error", err.localizedMessage ?: "Failed to load players")
                }
            }.toString()
            dispatchJs("window.__onCloudAdminPlayers(${JSONObject.quote(json)})")
        }
    }

    @JavascriptInterface
    fun approveWithdrawRequest(ownerUid: String, playerId: String, requestId: Long) {
        scope.launch {
            val result = repository.approveWithdrawRequest(ownerUid, playerId, requestId)
            val json = JSONObject().apply {
                put("action", "approve")
                put("playerId", playerId)
                put("requestId", requestId)
                result.onSuccess {
                    put("ok", true)
                }.onFailure { err ->
                    put("ok", false)
                    put("error", err.localizedMessage ?: "Approve failed")
                }
            }.toString()
            dispatchJs("window.__onCloudApproveRejectResult(${JSONObject.quote(json)})")
        }
    }

    @JavascriptInterface
    fun rejectWithdrawRequest(ownerUid: String, playerId: String, requestId: Long) {
        scope.launch {
            val result = repository.rejectWithdrawRequest(ownerUid, playerId, requestId)
            val json = JSONObject().apply {
                put("action", "reject")
                put("playerId", playerId)
                put("requestId", requestId)
                result.onSuccess {
                    put("ok", true)
                }.onFailure { err ->
                    put("ok", false)
                    put("error", err.localizedMessage ?: "Reject failed")
                }
            }.toString()
            dispatchJs("window.__onCloudApproveRejectResult(${JSONObject.quote(json)})")
        }
    }

    @JavascriptInterface
    fun setPlayerBlocked(ownerUid: String, playerId: String, blocked: Boolean) {
        scope.launch {
            val result = repository.setPlayerBlocked(ownerUid, playerId, blocked)
            val json = JSONObject().apply {
                put("action", "block")
                put("playerId", playerId)
                put("blocked", blocked)
                result.onSuccess {
                    put("ok", true)
                }.onFailure { err ->
                    put("ok", false)
                    put("error", err.localizedMessage ?: "Failed to update block status")
                }
            }.toString()
            dispatchJs("window.__onCloudAdminActionResult(${JSONObject.quote(json)})")
        }
    }

    @JavascriptInterface
    fun deletePlayer(ownerUid: String, playerId: String) {
        scope.launch {
            val result = repository.deletePlayer(ownerUid, playerId)
            val json = JSONObject().apply {
                put("action", "delete")
                put("playerId", playerId)
                result.onSuccess {
                    put("ok", true)
                }.onFailure { err ->
                    put("ok", false)
                    put("error", err.localizedMessage ?: "Failed to delete player")
                }
            }.toString()
            dispatchJs("window.__onCloudAdminActionResult(${JSONObject.quote(json)})")
        }
    }

    @JavascriptInterface
    fun pickDownloadScreenshot() {
        webView.post {
            onPickScreenshot()
        }
    }

    @JavascriptInterface
    fun submitDownloadTask(mobile: String, userName: String, screenshotDataUrl: String) {
        scope.launch {
            val result = repository.submitDownloadTask(mobile, userName, screenshotDataUrl)
            val json = JSONObject().apply {
                result.onSuccess { sub ->
                    put("ok", true)
                    put("submission", sub.toWebJson())
                }.onFailure { err ->
                    put("ok", false)
                    put("error", err.localizedMessage ?: "Failed to submit screenshot")
                }
            }.toString()
            dispatchJs("window.__onCloudDownloadTaskSubmit(${JSONObject.quote(json)})")
        }
    }

    @JavascriptInterface
    fun submitTaskProof(
        mobile: String,
        userName: String,
        taskId: String,
        taskTitle: String,
        rewardCoins: Long,
        screenshotDataUrl: String
    ) {
        scope.launch {
            val result = repository.submitTaskProof(
                mobile = mobile,
                userName = userName,
                taskId = taskId,
                taskTitle = taskTitle,
                rewardCoins = rewardCoins,
                screenshotDataUrl = screenshotDataUrl
            )
            val json = JSONObject().apply {
                result.onSuccess { sub ->
                    put("ok", true)
                    put("submission", sub.toWebJson())
                }.onFailure { err ->
                    put("ok", false)
                    put("error", err.localizedMessage ?: "Failed to submit proof")
                }
            }.toString()
            dispatchJs("window.__onCloudDownloadTaskSubmit(${JSONObject.quote(json)})")
        }
    }

    @JavascriptInterface
    fun listPlayerDownloadTasks(mobile: String) {
        scope.launch {
            val result = repository.listPlayerDownloadTasks(mobile)
            val json = JSONObject().apply {
                result.onSuccess { list ->
                    put("ok", true)
                    put("submissions", JSONArray(list.map { it.toWebJson() }))
                }.onFailure { err ->
                    put("ok", false)
                    put("error", err.localizedMessage ?: "Failed to load task status")
                }
            }.toString()
            dispatchJs("window.__onCloudPlayerDownloadTasks(${JSONObject.quote(json)})")
        }
    }

    @JavascriptInterface
    fun listAdminDownloadTasks() {
        scope.launch {
            val result = repository.listAllDownloadTasks()
            val json = JSONObject().apply {
                result.onSuccess { list ->
                    put("ok", true)
                    put("submissions", JSONArray(list.map { it.toWebJson() }))
                }.onFailure { err ->
                    put("ok", false)
                    put("error", err.localizedMessage ?: "Failed to load download task submissions")
                }
            }.toString()
            dispatchJs("window.__onCloudAdminDownloadTasks(${JSONObject.quote(json)})")
        }
    }

    @JavascriptInterface
    fun approveDownloadTask(ownerUid: String, playerId: String, submissionId: String) {
        scope.launch {
            val result = repository.approveDownloadTask(ownerUid, playerId, submissionId)
            val json = JSONObject().apply {
                put("action", "approve")
                put("submissionId", submissionId)
                result.onSuccess {
                    put("ok", true)
                }.onFailure { err ->
                    put("ok", false)
                    put("error", err.localizedMessage ?: "Failed to approve task")
                }
            }.toString()
            dispatchJs("window.__onCloudDownloadTaskAction(${JSONObject.quote(json)})")
        }
    }

    @JavascriptInterface
    fun rejectDownloadTask(ownerUid: String, playerId: String, submissionId: String) {
        scope.launch {
            val result = repository.rejectDownloadTask(ownerUid, playerId, submissionId)
            val json = JSONObject().apply {
                put("action", "reject")
                put("submissionId", submissionId)
                result.onSuccess {
                    put("ok", true)
                }.onFailure { err ->
                    put("ok", false)
                    put("error", err.localizedMessage ?: "Failed to reject task")
                }
            }.toString()
            dispatchJs("window.__onCloudDownloadTaskAction(${JSONObject.quote(json)})")
        }
    }

    fun dispatchScreenshotPicked(payloadJson: String) {
        dispatchJs("window.__onScreenshotPicked(${JSONObject.quote(payloadJson)})")
    }

    @JavascriptInterface
    fun signOutGoogle() {
        webView.post {
            clearListeners()
            onSignOutGoogle()
        }
    }

    private fun dispatchJs(script: String) {
        webView.post {
            webView.evaluateJavascript(script, null)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
@Composable
fun TapCoinWebHost(
    currentUser: FirebaseUser,
    repository: TapCoinCloudRepository,
    onSignOutGoogle: () -> Unit,
    modifier: Modifier = Modifier
) {
    val appContext = LocalContext.current
    var webViewRef by remember { mutableStateOf<WebView?>(null) }
    var cloudBridgeRef by remember { mutableStateOf<TapCoinCloudBridge?>(null) }
    val bridgeScope = remember(currentUser.uid) {
        CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) {
            cloudBridgeRef?.dispatchScreenshotPicked(
                JSONObject().apply {
                    put("ok", false)
                    put("cancelled", true)
                }.toString()
            )
            return@rememberLauncherForActivityResult
        }
        bridgeScope.launch {
            val dataUrl = withContext(Dispatchers.IO) {
                encodeImageUriToDataUrl(appContext, uri)
            }
            val payload = JSONObject().apply {
                if (dataUrl != null) {
                    put("ok", true)
                    put("dataUrl", dataUrl)
                } else {
                    put("ok", false)
                    put("error", "Could not read selected screenshot")
                }
            }.toString()
            cloudBridgeRef?.dispatchScreenshotPicked(payload)
        }
    }

    val saveApkLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/vnd.android.package-archive")
    ) { uri ->
        val webView = webViewRef ?: return@rememberLauncherForActivityResult
        if (uri == null) {
            val cancelPayload = JSONObject().apply {
                put("action", "save")
                put("ok", false)
                put("cancelled", true)
            }.toString()
            webView.post {
                webView.evaluateJavascript(
                    "window.__onApkActionResult(${JSONObject.quote(cancelPayload)})",
                    null
                )
            }
            return@rememberLauncherForActivityResult
        }
        bridgeScope.launch {
            val ok = withContext(Dispatchers.IO) {
                ShareUtils.copyInstalledApkToUri(appContext, uri)
            }
            val payload = JSONObject().apply {
                put("action", "save")
                put("ok", ok)
                if (!ok) put("error", "APK फ़ाइल सेव नहीं हो पाई")
            }.toString()
            webView.post {
                webView.evaluateJavascript(
                    "window.__onApkActionResult(${JSONObject.quote(payload)})",
                    null
                )
            }
        }
    }

    DisposableEffect(currentUser.uid) {
        onDispose {
            cloudBridgeRef?.clearListeners()
            bridgeScope.cancel()
        }
    }

    BackHandler(enabled = webViewRef?.canGoBack() == true) {
        webViewRef?.goBack()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .testTag("tapcoin_webview"),
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    setBackgroundColor(ObsidianBg.toArgb())
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false

                    settings.apply {
                        javaScriptEnabled = true
                        domStorageEnabled = true
                        allowFileAccess = false
                        allowContentAccess = false
                        mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                        javaScriptCanOpenWindowsAutomatically = true
                        setSupportMultipleWindows(true)
                        setSupportZoom(false)
                        builtInZoomControls = false
                        displayZoomControls = false
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            isAlgorithmicDarkeningAllowed = false
                        }
                    }

                    CookieManager.getInstance().setAcceptCookie(true)
                    CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

                    val cloudBridge = TapCoinCloudBridge(
                        webView = this,
                        repository = repository,
                        scope = bridgeScope,
                        userEmail = currentUser.email ?: "Google User",
                        onPickScreenshot = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        onSignOutGoogle = onSignOutGoogle
                    )
                    cloudBridgeRef = cloudBridge

                    val hostWebView = this
                    addJavascriptInterface(
                        TapCoinShareBridge(
                            context = context,
                            onSaveApk = {
                                hostWebView.post {
                                    saveApkLauncher.launch("TapCoin-v1.0.apk")
                                }
                            },
                            onShareApk = { preferWhatsApp ->
                                bridgeScope.launch {
                                    val ok = withContext(Dispatchers.IO) {
                                        ShareUtils.shareApkFile(appContext, preferWhatsApp)
                                    }
                                    val payload = JSONObject().apply {
                                        put("action", "share")
                                        put("ok", ok)
                                        if (!ok) put("error", "APK शेयर नहीं हो पाई")
                                    }.toString()
                                    hostWebView.post {
                                        hostWebView.evaluateJavascript(
                                            "window.__onApkActionResult(${JSONObject.quote(payload)})",
                                            null
                                        )
                                    }
                                }
                            }
                        ),
                        "AndroidShare"
                    )
                    addJavascriptInterface(cloudBridge, "AndroidCloud")
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val url = request?.url ?: return false
                            val scheme = url.scheme?.lowercase() ?: return false
                            if (request.isForMainFrame && (scheme == "http" || scheme == "https")) {
                                openExternalUrl(context, url)
                                return true
                            }
                            return false
                        }
                    }
                    webViewChromeSetup(this, context)
                    loadUrl("file:///android_asset/index.html")
                    webViewRef = this
                }
            },
            onRelease = { webView ->
                cloudBridgeRef?.clearListeners()
                cloudBridgeRef = null
                webView.removeJavascriptInterface("AndroidShare")
                webView.removeJavascriptInterface("AndroidCloud")
                webView.destroy()
            }
        )
    }
}

private fun openExternalUrl(context: Context, uri: Uri) {
    runCatching {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}

private fun webViewChromeSetup(webView: WebView, context: Context) {
    webView.webChromeClient = object : WebChromeClient() {
        override fun onCreateWindow(
            view: WebView?,
            isDialog: Boolean,
            isUserGesture: Boolean,
            resultMsg: Message?
        ): Boolean {
            val transport = resultMsg?.obj as? WebView.WebViewTransport ?: return false
            val popupWebView = WebView(context).apply {
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(
                        popupView: WebView?,
                        request: WebResourceRequest?
                    ): Boolean {
                        val url = request?.url
                        if (url != null && (url.scheme == "http" || url.scheme == "https")) {
                            openExternalUrl(context, url)
                        }
                        popupView?.destroy()
                        return true
                    }
                }
            }
            transport.webView = popupWebView
            resultMsg.sendToTarget()
            return true
        }
    }
}

private fun encodeImageUriToDataUrl(context: Context, uri: Uri): String? {
    return runCatching {
        val boundsOptions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, boundsOptions)
        }
        val maxSide = 480
        var sampleSize = 1
        val w = boundsOptions.outWidth
        val h = boundsOptions.outHeight
        if (w > maxSide || h > maxSide) {
            while ((w / sampleSize) > maxSide * 2 || (h / sampleSize) > maxSide * 2) {
                sampleSize *= 2
            }
        }
        val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, decodeOptions)
        } ?: return null

        val scale = minOf(
            maxSide.toFloat() / decoded.width.coerceAtLeast(1),
            maxSide.toFloat() / decoded.height.coerceAtLeast(1),
            1f
        )
        val targetW = (decoded.width * scale).toInt().coerceAtLeast(1)
        val targetH = (decoded.height * scale).toInt().coerceAtLeast(1)
        val scaled = if (targetW != decoded.width || targetH != decoded.height) {
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val out = ByteArrayOutputStream()
        scaled.compress(Bitmap.CompressFormat.JPEG, 65, out)
        var bytes = out.toByteArray()
        if (bytes.size > 140_000) {
            out.reset()
            scaled.compress(Bitmap.CompressFormat.JPEG, 40, out)
            bytes = out.toByteArray()
        }
        scaled.recycle()

        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)
        "data:image/jpeg;base64,$encoded"
    }.getOrNull()
}
