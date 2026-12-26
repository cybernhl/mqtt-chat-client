package chat.client

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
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
    var serverPub by remember { mutableStateOf("") }
    var roomName by remember { mutableStateOf("") }
    var memberId by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    val messages = remember { mutableStateListOf<String>() }
    val scope = rememberCoroutineScope()
    val crypto = remember { runCatching { platformClientCrypto() }.getOrNull() }
    val core = remember {
        runCatching {
            ClientCore(crypto!!, platformClientStore(dbPath),
                onMessage = { messages.add("${it.sender}: ${it.text}") },
                onRoomJoined = { _, name -> messages.add("已加入群組 $name") })
        }.getOrNull()
    }
    val session = remember {
        if (core != null && crypto != null)
            ClientSession(core, crypto, scope, onStatus = { status = it }) else null
    }
    MaterialTheme {
        Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("MQTT 聊天", style = MaterialTheme.typography.headlineSmall)
            Text("狀態：$status　user_id：${core?.userId ?: "（未註冊）"}")
            OutlinedTextField(serverPub, { serverPub = it }, label = { Text("server 公鑰（base64）") },
                modifier = Modifier.fillMaxWidth())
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
                            .onSuccess { messages.add("群組已建立 $it") }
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
                        }.onSuccess { messages.add("已加入成員 $memberId") }
                            .onFailure { status = "失敗：${it.message}" }
                    }
                }) { Text("加入") }
            }
            LazyColumn(Modifier.weight(1f)) { items(messages) { Text(it) } }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(text, { text = it }, label = { Text("訊息") }, modifier = Modifier.weight(1f))
                Button(onClick = {
                    if (text.isNotBlank()) {
                        runCatching {
                            session!!.sendText(session.currentRoomId!!, text,
                                chat.shared.nowSeconds())
                        }.onFailure { status = "失敗：${it.message}" }
                        messages.add("我: $text"); text = ""
                    }
                }) { Text("送出") }
            }
        }
    }
}
