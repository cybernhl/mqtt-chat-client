package chat.client

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import chat.shared.ClientCore
import chat.shared.ClientSession
import chat.shared.platformClientCrypto
import chat.shared.platformClientStore
import kotlinx.coroutines.launch

/** Android client (mqtt client2/3/4...) CMP UI. Protocol logic in shared
 *  ClientCore; transport/JSON wiring next step (same flow as web core.js). */
@Composable
fun App(dbPath: String = "chat-client.db") {
    var status by remember { mutableStateOf("未連線") }
    var nickname by remember { mutableStateOf("") }
    var invite by remember { mutableStateOf("") }
    var serverPub by remember { mutableStateOf("dkI/bTI2zMKhFPhIuDP8R+zODlrwKHJVX9BkKzuNuvw=") }
    var roomName by remember { mutableStateOf("") }
    var memberId by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf<Triple<Boolean, String, String>>() } // mine, who, text
    var searchQ by remember { mutableStateOf("") }
    val results = remember { mutableStateListOf<Pair<String, String>>() }
    var currentLabel by remember { mutableStateOf("（無）") }
    val scope = rememberCoroutineScope()
    val crypto = remember { runCatching { platformClientCrypto() }.getOrNull() }
    var coreRef: ClientCore? = null
    val core = remember {
        runCatching {
            ClientCore(crypto!!, platformClientStore(dbPath),
                onMessage = { m -> messages.add(Triple(false, coreRef?.nicknameOf(m.sender) ?: m.sender, m.text)) },
                onRoomJoined = { roomId, name -> currentLabel = if (name.isEmpty()) "一對一 ($roomId)" else "$name ($roomId)" })
        }.getOrNull().also { coreRef = it }
    }
    val session = remember {
        if (core != null && crypto != null)
            ClientSession(core, crypto, scope, namespace = "mqtt-chat-test/", onStatus = { status = it }) else null
    }
    MaterialTheme {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("MQTT 聊天", style = MaterialTheme.typography.headlineSmall)
            Text("狀態：$status　user_id：${core?.userId ?: "（未註冊）"}")
            var showAdvanced by remember { mutableStateOf(false) }
            TextButton(onClick = { showAdvanced = !showAdvanced }) {
                Text(if (showAdvanced) "隱藏進階設定" else "進階設定")
            }
            if (showAdvanced) {
                OutlinedTextField(serverPub, { serverPub = it }, label = { Text("server 公鑰（base64）") },
                    modifier = Modifier.fillMaxWidth())
                Text("init broker：broker.emqx.io:8883　namespace：mqtt-chat-test/",
                    style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(nickname, { nickname = it }, label = { Text("暱稱") }, modifier = Modifier.weight(1f))
                OutlinedTextField(invite, { invite = it }, label = { Text("邀請碼") }, modifier = Modifier.weight(1f))
            }
            Button(onClick = {
                scope.launch {
                    runCatching {
                        session!!.connectAndAuth("broker.emqx.io", 8883, serverPub, nickname, invite)
                    }.onFailure { status = "失敗：${it.message}" }
                }
            }) { Text("連線＋註冊/登入") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(roomName, { roomName = it }, label = { Text("新群組名稱") }, modifier = Modifier.weight(1f))
                Button(onClick = {
                    scope.launch {
                        runCatching { session!!.createRoom(roomName) }
                            .onSuccess { currentLabel = "$roomName ($it)" }
                            .onFailure { status = "失敗：${it.message}" }
                    }
                }) { Text("建群組") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(memberId, { memberId = it }, label = { Text("加入成員 user_id") }, modifier = Modifier.weight(1f))
                Button(onClick = {
                    scope.launch {
                        runCatching {
                            session!!.addMember(session.currentRoomId!!, memberId, roomName)
                        }.onSuccess { status = "已加入成員 $memberId" }
                            .onFailure { status = "失敗：${it.message}" }
                    }
                }) { Text("加入") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(searchQ, { searchQ = it }, label = { Text("搜尋使用者（暱稱或 user_id）") },
                    modifier = Modifier.weight(1f))
                Button(onClick = {
                    scope.launch {
                        runCatching { session!!.searchUsers(searchQ) }
                            .onSuccess { results.clear(); results.addAll(it) }
                            .onFailure { status = "失敗：${it.message}" }
                    }
                }) { Text("搜尋") }
            }
            results.forEach { (uid, nick) ->
                OutlinedButton(onClick = {
                    scope.launch {
                        runCatching { session!!.openDm(uid) }
                            .onSuccess { currentLabel = "$nick ($it)"; messages.clear() }
                            .onFailure { status = "失敗：${it.message}" }
                    }
                }, modifier = Modifier.fillMaxWidth()) { Text("$nick  $uid") }
            }
            Text("目前對話：$currentLabel")
            LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(messages) { (mine, who, text) ->
                    Row(Modifier.fillMaxWidth(),
                        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start) {
                        Column(
                            Modifier.background(
                                if (mine) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                                RoundedCornerShape(14.dp)).padding(10.dp)) {
                            if (!mine && who.isNotEmpty()) Text(who, style = MaterialTheme.typography.labelSmall)
                            Text(text)
                        }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(text, { text = it }, label = { Text("訊息") }, modifier = Modifier.weight(1f))
                Button(onClick = {
                    if (text.isNotBlank()) {
                        runCatching {
                            session!!.sendText(session.currentRoomId!!, text,
                                chat.shared.nowSeconds())
                        }.onFailure { status = "失敗：${it.message}" }
                        messages.add(Triple(true, "", text)); text = ""
                    }
                }) { Text("送出") }
            }
        }
    }
}
