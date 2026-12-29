package com.example.data.remote

import com.example.data.model.ProviderType
import com.example.data.model.StbModel
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import java.net.URLDecoder
import kotlin.random.Random

data class RemoteSourcePayload(
    val name: String,
    val type: ProviderType,
    val url: String,
    val username: String = "",
    val password: String = "",
    val macAddress: String = "",
    val stbModel: StbModel = StbModel.MAG254,
    val epgUrl: String = "",
    val rawM3uContent: String = ""
)

sealed interface LanRemoteCommand {
    data class KeyPress(val key: String) : LanRemoteCommand
    data class SearchText(val query: String) : LanRemoteCommand
}

data class LanPortalState(
    val isRunning: Boolean = false,
    val portalUrl: String = "",
    val sessionPin: String = "",
    val statusText: String = "Starting…"
)

/**
 * Phone-to-TV Wi-Fi Companion Server:
 * - PIN-protected LAN web portal accessible by scanning a QR code on the TV.
 * - Tab 1: Add/Upload M3U, Xtream Codes, or Stalker MAG portals.
 * - Tab 2: Living-Room TV Remote Control Pad + Phone Keyboard for TV Global Search.
 * - Tab 3: 1-Tap JSON Backup Download & Upload Restore.
 */
class LanRemoteSetupServer(
    private val onSourceReceived: (RemoteSourcePayload) -> Unit,
    private val onRemoteCommand: (LanRemoteCommand) -> Unit = {},
    private val onExportBackupJson: () -> String = { "{}" },
    private val onRestoreBackupJson: (String) -> Pair<Boolean, String> = { false to "Restore unavailable" }
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile
    private var serverSocket: ServerSocket? = null
    private var acceptJob: Job? = null

    private val _state = MutableStateFlow(LanPortalState())
    val state: StateFlow<LanPortalState> = _state.asStateFlow()

    fun start(preferredPort: Int = 8765) {
        stop()
        val pin = Random.nextInt(1000, 10000).toString()
        acceptJob = scope.launch {
            runCatching {
                val socket = runCatching { ServerSocket(preferredPort) }.getOrElse { ServerSocket(0) }
                if (!isActive) {
                    runCatching { socket.close() }
                    return@runCatching
                }
                serverSocket = socket
                socket.use { activeSocket ->
                    val ip = detectLocalIpv4Address() ?: "127.0.0.1"
                    val url = "http://$ip:${activeSocket.localPort}/"
                    _state.value = LanPortalState(
                        isRunning = true,
                        portalUrl = url,
                        sessionPin = pin,
                        statusText = "Ready — scan QR for Setup, Remote & Backup"
                    )

                    while (isActive && !activeSocket.isClosed) {
                        val client = runCatching { activeSocket.accept() }.getOrNull() ?: break
                        launch {
                            handleClient(client, pin)
                        }
                    }
                }
            }.onFailure { err ->
                if (isActive) {
                    _state.value = LanPortalState(
                        isRunning = false,
                        statusText = "Portal error: ${err.message}"
                    )
                }
            }
        }
    }

    fun stop() {
        val socketToClose = serverSocket
        serverSocket = null
        runCatching { socketToClose?.close() }
        acceptJob?.cancel()
        acceptJob = null
        _state.value = LanPortalState(isRunning = false)
    }

    fun destroy() {
        stop()
        scope.cancel()
    }

    private fun handleClient(socket: Socket, expectedPin: String) {
        socket.use { s ->
            s.soTimeout = 15_000
            val input = BufferedInputStream(s.getInputStream())
            val output = s.getOutputStream()

            val headerBytes = readUntilHeaderEnd(input) ?: return
            val headerText = headerBytes.toString(Charsets.UTF_8)
            val lines = headerText.split("\r\n")
            val requestLine = lines.firstOrNull()?.split(" ") ?: return
            if (requestLine.size < 2) return
            val method = requestLine[0].uppercase()
            val fullTarget = requestLine[1]
            val path = fullTarget.substringBefore('?')
            val queryParams = parseQueryParams(fullTarget.substringAfter('?', ""))

            val headers = HashMap<String, String>()
            lines.drop(1).forEach { line ->
                val idx = line.indexOf(':')
                if (idx > 0) {
                    headers[line.substring(0, idx).trim().lowercase()] = line.substring(idx + 1).trim()
                }
            }

            when {
                method == "GET" && (path == "/" || path == "/index.html") -> {
                    writeHttpResponse(output, 200, "OK", "text/html; charset=utf-8", PORTAL_HTML)
                }

                method == "POST" && path == "/api/source" -> {
                    val json = readJsonBody(input, headers)
                    if (json == null) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Invalid JSON"}""")
                        return
                    }
                    if (json.optString("pin").trim() != expectedPin) {
                        writeHttpResponse(output, 403, "Forbidden", "application/json", """{"ok":false,"error":"Incorrect PIN"}""")
                        return
                    }

                    val type = runCatching { ProviderType.valueOf(optStringField(json, "type", "M3U").uppercase()) }
                        .getOrDefault(ProviderType.M3U)
                    val stb = runCatching { StbModel.valueOf(optStringField(json, "stbModel", "MAG254").uppercase()) }
                        .getOrDefault(StbModel.MAG254)
                    val payload = RemoteSourcePayload(
                        name = optStringField(json, "name").trim(),
                        type = type,
                        url = optStringField(json, "url").trim(),
                        username = optStringField(json, "username").trim(),
                        password = optStringField(json, "password").trim(),
                        macAddress = optStringField(json, "mac").trim(),
                        stbModel = stb,
                        epgUrl = optStringField(json, "epgUrl").trim(),
                        rawM3uContent = optStringField(json, "m3uContent")
                    )

                    if (payload.url.isBlank() && payload.rawM3uContent.isBlank()) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"URL or M3U file required"}""")
                        return
                    }

                    writeHttpResponse(output, 200, "OK", "application/json", """{"ok":true}""")
                    _state.value = _state.value.copy(statusText = "Received ${payload.name.ifBlank { payload.type.label }}")
                    onSourceReceived(payload)
                }

                method == "POST" && path == "/api/remote" -> {
                    val json = readJsonBody(input, headers)
                    if (json == null) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Invalid JSON"}""")
                        return
                    }
                    if (json.optString("pin").trim() != expectedPin) {
                        writeHttpResponse(output, 403, "Forbidden", "application/json", """{"ok":false,"error":"Incorrect PIN"}""")
                        return
                    }

                    val action = optStringField(json, "action").trim().lowercase()
                    when (action) {
                        "key" -> {
                            val key = optStringField(json, "key").trim().lowercase()
                            if (key.isBlank()) {
                                writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Missing key"}""")
                                return
                            }
                            writeHttpResponse(output, 200, "OK", "application/json", """{"ok":true,"key":"$key"}""")
                            _state.value = _state.value.copy(statusText = "Remote key: ${key.uppercase()}")
                            onRemoteCommand(LanRemoteCommand.KeyPress(key))
                        }

                        "search" -> {
                            val query = optStringField(json, "query").trim()
                            if (query.isBlank()) {
                                writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Missing search query"}""")
                                return
                            }
                            writeHttpResponse(output, 200, "OK", "application/json", """{"ok":true}""")
                            _state.value = _state.value.copy(statusText = "Searching TV: \"$query\"")
                            onRemoteCommand(LanRemoteCommand.SearchText(query))
                        }

                        else -> {
                            writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Unknown action"}""")
                        }
                    }
                }

                method == "GET" && path == "/api/backup" -> {
                    val pin = queryParams["pin"]?.trim() ?: headers["x-vortix-pin"]?.trim().orEmpty()
                    if (pin != expectedPin) {
                        writeHttpResponse(output, 403, "Forbidden", "application/json", """{"ok":false,"error":"Incorrect PIN"}""")
                        return
                    }
                    val backupJson = runCatching { onExportBackupJson() }.getOrElse { """{"error":"Export failed"}""" }
                    writeHttpResponse(
                        out = output,
                        code = 200,
                        reason = "OK",
                        contentType = "application/json; charset=utf-8",
                        body = backupJson,
                        extraHeaders = "Content-Disposition: attachment; filename=\"vortixtv-backup.vortix.json\"\r\n"
                    )
                    _state.value = _state.value.copy(statusText = "Backup exported to phone")
                }

                method == "POST" && path == "/api/restore" -> {
                    val json = readJsonBody(input, headers)
                    if (json == null) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Invalid JSON"}""")
                        return
                    }
                    if (json.optString("pin").trim() != expectedPin) {
                        writeHttpResponse(output, 403, "Forbidden", "application/json", """{"ok":false,"error":"Incorrect PIN"}""")
                        return
                    }
                    val backupJson = optStringField(json, "backupJson").trim()
                    if (backupJson.isBlank()) {
                        writeHttpResponse(output, 400, "Bad Request", "application/json", """{"ok":false,"error":"Backup JSON is empty"}""")
                        return
                    }
                    val (ok, msg) = runCatching { onRestoreBackupJson(backupJson) }
                        .getOrElse { false to (it.message ?: "Restore failed") }
                    val respObj = JSONObject().apply {
                        put("ok", ok)
                        put("message", msg)
                        if (!ok) put("error", msg)
                    }
                    writeHttpResponse(output, if (ok) 200 else 400, if (ok) "OK" else "Bad Request", "application/json", respObj.toString())
                    if (ok) {
                        _state.value = _state.value.copy(statusText = msg)
                    }
                }

                else -> {
                    writeHttpResponse(output, 404, "Not Found", "text/plain", "Not Found")
                }
            }
        }
    }

    private fun readJsonBody(input: BufferedInputStream, headers: Map<String, String>): JSONObject? {
        val contentLength = headers["content-length"]?.toIntOrNull()?.coerceIn(0, 12 * 1024 * 1024) ?: 0
        val bodyBytes = ByteArray(contentLength)
        var readTotal = 0
        while (readTotal < contentLength) {
            val n = input.read(bodyBytes, readTotal, contentLength - readTotal)
            if (n <= 0) break
            readTotal += n
        }
        val bodyStr = String(bodyBytes, 0, readTotal, Charsets.UTF_8)
        return runCatching { JSONObject(bodyStr) }.getOrNull()
    }

    private fun parseQueryParams(rawQuery: String): Map<String, String> {
        if (rawQuery.isBlank()) return emptyMap()
        val out = HashMap<String, String>()
        rawQuery.split('&').forEach { part ->
            val idx = part.indexOf('=')
            if (idx > 0) {
                val k = runCatching { URLDecoder.decode(part.substring(0, idx), "UTF-8") }.getOrDefault(part.substring(0, idx))
                val v = runCatching { URLDecoder.decode(part.substring(idx + 1), "UTF-8") }.getOrDefault(part.substring(idx + 1))
                out[k] = v
            }
        }
        return out
    }

    private fun optStringField(json: JSONObject, key: String, default: String = ""): String {
        val raw: Any? = json.opt(key)
        return when (raw) {
            null -> default
            is String -> raw
            is Number, is Boolean -> raw.toString()
            else -> default
        }
    }

    private fun readUntilHeaderEnd(input: BufferedInputStream): ByteArray? {
        val baos = ByteArrayOutputStream()
        var matched = 0
        val target = byteArrayOf(13, 10, 13, 10) // \r\n\r\n
        while (baos.size() < 32_768) {
            val b = input.read()
            if (b == -1) return null
            baos.write(b)
            matched = if (b.toByte() == target[matched]) matched + 1 else if (b.toByte() == target[0]) 1 else 0
            if (matched == 4) return baos.toByteArray()
        }
        return null
    }

    private fun writeHttpResponse(
        out: OutputStream,
        code: Int,
        reason: String,
        contentType: String,
        body: String,
        extraHeaders: String = ""
    ) {
        val bytes = body.toByteArray(Charsets.UTF_8)
        val headers = "HTTP/1.1 $code $reason\r\n" +
            "Content-Type: $contentType\r\n" +
            extraHeaders +
            "Content-Length: ${bytes.size}\r\n" +
            "Connection: close\r\n\r\n"
        out.write(headers.toByteArray(Charsets.US_ASCII))
        out.write(bytes)
        out.flush()
    }

    companion object {
        fun detectLocalIpv4Address(): String? {
            return runCatching {
                val candidates = ArrayList<String>()
                val ifaces = NetworkInterface.getNetworkInterfaces() ?: return null
                while (ifaces.hasMoreElements()) {
                    val iface = ifaces.nextElement()
                    if (!iface.isUp || iface.isLoopback || iface.isVirtual) continue
                    val addrs = iface.inetAddresses
                    while (addrs.hasMoreElements()) {
                        val addr = addrs.nextElement()
                        if (addr is Inet4Address && !addr.isLoopbackAddress) {
                            val host = addr.hostAddress ?: continue
                            candidates.add(host)
                        }
                    }
                }
                candidates.firstOrNull { it.startsWith("192.168.") || it.startsWith("10.") || it.startsWith("172.") }
                    ?: candidates.firstOrNull()
            }.getOrNull()
        }

        fun encodeQrMatrix(content: String, size: Int = 33): Array<BooleanArray> {
            val hints = mapOf(EncodeHintType.MARGIN to 1)
            val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, size, size, hints)
            return Array(bitMatrix.height) { y ->
                BooleanArray(bitMatrix.width) { x -> bitMatrix.get(x, y) }
            }
        }

        private const val PORTAL_HTML = """<!doctype html>
<html lang="en">
<head>
<meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1">
<title>VortixTV Companion</title>
<style>
  *{box-sizing:border-box;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif}
  body{margin:0;background:#06080D;color:#F6F8FC;padding:16px;display:flex;justify-content:center}
  .card{width:100%;max-width:460px;background:#0E1420;border:1px solid rgba(255,255,255,.12);border-radius:18px;padding:20px}
  h1{margin:0 0 12px;font-size:20px;letter-spacing:1.4px;display:flex;justify-content:space-between;align-items:center}
  .badge{font-size:11px;padding:3px 8px;border-radius:99px;background:rgba(59,130,246,.22);color:#93C5FD;letter-spacing:.6px}
  .main-tabs,.tabs{display:flex;gap:6px;margin-bottom:14px}
  .main-tab,.tab{flex:1;padding:10px 6px;border-radius:10px;border:1px solid rgba(255,255,255,.14);background:#151E30;color:#A0AEC0;font-weight:600;font-size:13px;cursor:pointer}
  .main-tab.active,.tab.active{background:#FFFFFF;color:#06080D;border-color:#FFFFFF}
  label{display:block;font-size:12px;color:#A0AEC0;margin:10px 0 4px}
  input,select{width:100%;padding:11px 12px;border-radius:10px;border:1px solid rgba(255,255,255,.15);background:#06080D;color:#FFF;font-size:15px}
  button.primary{width:100%;margin-top:14px;padding:12px;border-radius:10px;border:none;background:#FFFFFF;color:#06080D;font-weight:700;font-size:15px;cursor:pointer}
  button.secondary{width:100%;margin-top:10px;padding:11px;border-radius:10px;border:1px solid rgba(255,255,255,.2);background:#151E30;color:#FFF;font-weight:600;font-size:14px;cursor:pointer}
  .dpad{display:grid;grid-template-columns:repeat(3,1fr);gap:8px;margin:14px 0}
  .rbtn{padding:14px 8px;border-radius:12px;border:1px solid rgba(255,255,255,.14);background:#151E30;color:#FFF;font-weight:700;font-size:14px;cursor:pointer}
  .rbtn:active{background:#3B82F6}
  .rbtn.ok{background:#3B82F6;border-color:#60A5FA}
  .nav-grid{display:grid;grid-template-columns:repeat(3,1fr);gap:6px;margin-top:10px}
  .row{display:flex;gap:8px}
  .status{margin-top:12px;font-size:14px;min-height:20px}
  .hidden{display:none}
</style>
</head>
<body>
<div class="card">
  <h1>VORTIX TV <span class="badge">COMPANION</span></h1>
  <label>4-Digit TV PIN</label>
  <input id="pin" inputmode="numeric" maxlength="4" placeholder="Enter PIN shown on TV">

  <div class="main-tabs" style="margin-top:14px">
    <button type="button" class="main-tab active" onclick="setSection('source',this)">Add Source</button>
    <button type="button" class="main-tab" onclick="setSection('remote',this)">TV Remote</button>
    <button type="button" class="main-tab" onclick="setSection('backup',this)">Backup</button>
  </div>

  <!-- TAB 1: ADD SOURCE -->
  <div id="sec-source">
    <div class="tabs">
      <button type="button" class="tab active" onclick="setType('M3U',this)">M3U</button>
      <button type="button" class="tab" onclick="setType('XTREAM',this)">Xtream</button>
      <button type="button" class="tab" onclick="setType('STALKER',this)">Stalker</button>
    </div>
    <label>Name</label>
    <input id="name" placeholder="My IPTV">
    <label id="urlLabel">Playlist URL</label>
    <input id="url" placeholder="https://...">
    <div id="m3uFields">
      <label>Or Upload .m3u / .m3u8 File</label>
      <input id="file" type="file" accept=".m3u,.m3u8,text/plain">
      <label>EPG URL (Optional)</label>
      <input id="epgUrl" placeholder="https://.../guide.xml.gz">
    </div>
    <div id="xtreamFields" class="hidden">
      <label>Username</label><input id="username">
      <label>Password</label><input id="password" type="password">
    </div>
    <div id="stalkerFields" class="hidden">
      <label>MAC Address</label><input id="mac" value="00:1A:79:">
      <label>STB Model</label>
      <select id="stbModel"><option value="MAG254">MAG254</option><option value="MAG250">MAG250</option><option value="MAG322">MAG322</option></select>
    </div>
    <button class="primary" onclick="submitSource()">Send to TV</button>
  </div>

  <!-- TAB 2: TV REMOTE & KEYBOARD -->
  <div id="sec-remote" class="hidden">
    <label>Type &amp; Search on TV</label>
    <div class="row">
      <input id="tvSearch" placeholder="Channel, movie, series, or EPG show...">
      <button class="rbtn ok" style="width:92px" onclick="sendSearch()">Search</button>
    </div>
    <div class="nav-grid">
      <button class="rbtn" onclick="sendKey('home')">Home</button>
      <button class="rbtn" onclick="sendKey('live')">Live TV</button>
      <button class="rbtn" onclick="sendKey('search')">Search</button>
      <button class="rbtn" onclick="sendKey('movies')">Movies</button>
      <button class="rbtn" onclick="sendKey('series')">Series</button>
      <button class="rbtn" onclick="sendKey('settings')">Settings</button>
    </div>
    <div class="dpad">
      <button class="rbtn" onclick="sendKey('back')">Back</button>
      <button class="rbtn" onclick="sendKey('up')">▲</button>
      <button class="rbtn" onclick="sendKey('ch_up')">CH +</button>
      <button class="rbtn" onclick="sendKey('left')">◀</button>
      <button class="rbtn ok" onclick="sendKey('ok')">OK</button>
      <button class="rbtn" onclick="sendKey('right')">▶</button>
      <button class="rbtn" onclick="sendKey('playpause')">⏯</button>
      <button class="rbtn" onclick="sendKey('down')">▼</button>
      <button class="rbtn" onclick="sendKey('ch_down')">CH −</button>
    </div>
    <div class="row">
      <button class="secondary" style="margin-top:0" onclick="sendKey('info')">Telemetry Info</button>
      <button class="secondary" style="margin-top:0" onclick="sendKey('pip')">PiP Mode</button>
    </div>
  </div>

  <!-- TAB 3: BACKUP & RESTORE -->
  <div id="sec-backup" class="hidden">
    <label>Export TV Configuration</label>
    <button class="primary" onclick="downloadBackup()">Download Backup (.json)</button>
    <label style="margin-top:16px">Restore Backup JSON to TV</label>
    <input id="backupFile" type="file" accept=".json,application/json">
    <button class="secondary" onclick="uploadRestore()">Restore Backup to TV</button>
  </div>

  <div id="status" class="status"></div>
</div>
<script>
let currentType = 'M3U';
function setStatus(msg, ok) {
  const st = document.getElementById('status');
  st.style.color = ok === true ? '#10B981' : (ok === false ? '#EF4444' : '#93C5FD');
  st.textContent = msg;
}
function setSection(sec, btn) {
  document.querySelectorAll('.main-tab').forEach(b => b.classList.remove('active'));
  btn.classList.add('active');
  ['source','remote','backup'].forEach(id => {
    document.getElementById('sec-' + id).classList.toggle('hidden', id !== sec);
  });
}
function setType(t, btn) {
  currentType = t;
  document.querySelectorAll('.tab').forEach(b => b.classList.remove('active'));
  btn.classList.add('active');
  document.getElementById('m3uFields').classList.toggle('hidden', t !== 'M3U');
  document.getElementById('xtreamFields').classList.toggle('hidden', t !== 'XTREAM');
  document.getElementById('stalkerFields').classList.toggle('hidden', t !== 'STALKER');
  document.getElementById('urlLabel').textContent = t === 'M3U' ? 'Playlist URL' : (t === 'XTREAM' ? 'Server URL' : 'Portal URL');
}
async function submitSource() {
  setStatus('Sending...', null);
  let m3uContent = '';
  const f = document.getElementById('file').files[0];
  if (currentType === 'M3U' && f) m3uContent = await f.text();
  const payload = {
    pin: document.getElementById('pin').value.trim(),
    type: currentType,
    name: document.getElementById('name').value.trim(),
    url: document.getElementById('url').value.trim(),
    username: document.getElementById('username').value.trim(),
    password: document.getElementById('password').value.trim(),
    mac: document.getElementById('mac').value.trim(),
    stbModel: document.getElementById('stbModel').value,
    epgUrl: document.getElementById('epgUrl').value.trim(),
    m3uContent
  };
  try {
    const r = await fetch('/api/source', {method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(payload)});
    const j = await r.json();
    setStatus(j.ok ? 'Sent to TV. Syncing now.' : (j.error || 'Failed'), !!j.ok);
  } catch (e) { setStatus('Connection failed', false); }
}
async function sendKey(k) {
  const pin = document.getElementById('pin').value.trim();
  try {
    const r = await fetch('/api/remote', {method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({pin,action:'key',key:k})});
    const j = await r.json();
    setStatus(j.ok ? ('Sent: ' + k.toUpperCase()) : (j.error || 'Failed'), !!j.ok);
  } catch (e) { setStatus('Connection failed', false); }
}
async function sendSearch() {
  const pin = document.getElementById('pin').value.trim();
  const query = document.getElementById('tvSearch').value.trim();
  if (!query) return;
  try {
    const r = await fetch('/api/remote', {method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({pin,action:'search',query})});
    const j = await r.json();
    setStatus(j.ok ? ('Searching TV for "' + query + '"') : (j.error || 'Failed'), !!j.ok);
  } catch (e) { setStatus('Connection failed', false); }
}
function downloadBackup() {
  const pin = document.getElementById('pin').value.trim();
  if (!pin) { setStatus('Enter 4-digit TV PIN first', false); return; }
  window.location.href = '/api/backup?pin=' + encodeURIComponent(pin);
  setStatus('Downloading backup JSON...', true);
}
async function uploadRestore() {
  const pin = document.getElementById('pin').value.trim();
  const f = document.getElementById('backupFile').files[0];
  if (!f) { setStatus('Select a .json backup file first', false); return; }
  setStatus('Restoring backup on TV...', null);
  try {
    const backupJson = await f.text();
    const r = await fetch('/api/restore', {method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify({pin,backupJson})});
    const j = await r.json();
    setStatus(j.ok ? (j.message || 'Backup restored!') : (j.error || 'Restore failed'), !!j.ok);
  } catch (e) { setStatus('Connection failed', false); }
}
</script>
</body>
</html>"""
    }
}
