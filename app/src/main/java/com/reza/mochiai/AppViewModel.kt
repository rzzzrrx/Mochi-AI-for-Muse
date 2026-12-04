package com.reza.mochiai

import android.app.Application
import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.reza.mochiai.data.accounts.AccountStore
import com.reza.mochiai.data.api.MissingApiKeyException
import com.reza.mochiai.data.api.personaForSpeciality
import com.reza.mochiai.data.db.ChatMessageEntity
import com.reza.mochiai.data.db.ChatRoomEntity
import com.reza.mochiai.data.db.CodingSessionEntity
import com.reza.mochiai.data.db.ConnectedAgentEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

enum class Tab { Chat, Studio, Code, Rooms }
enum class StudioMode { Single, Collab }
enum class StudioType { Picture, Audio }

data class ApiTestStatus(
    val success: Boolean,
    val message: String,
)

@OptIn(ExperimentalCoroutinesApi::class)
class AppViewModel(app: Application) : AndroidViewModel(app) {

    private val container = (app as MochiApp).container
    private val db = container.db
    private val backend = container.backend

    // ---------- global state ----------
    val agents: StateFlow<List<ConnectedAgentEntity>> =
        db.agentDao().allAgents()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val groupRooms: StateFlow<List<ChatRoomEntity>> =
        db.roomDao().groupRooms()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val darkTheme: StateFlow<Boolean> =
        container.settingsStore.darkTheme
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    val isKeystoreAvailable: Boolean
        get() = container.secureStore.isKeystoreAvailable

    var hasApiKey by mutableStateOf(container.secureStore.hasApiKey())
        private set

    var apiTestLoading by mutableStateOf(false)
        private set

    var apiTestStatus by mutableStateOf<ApiTestStatus?>(null)
        private set

    var currentTab by mutableStateOf(Tab.Chat)
        private set

    var showSettings by mutableStateOf(false)
        private set

    var editingAgent by mutableStateOf<ConnectedAgentEntity?>(null)
        private set

    fun selectTab(tab: Tab) {
        showSettings = false
        if (tab != Tab.Chat && openAgentId != null) {
            closeChat()
        }
        if (tab != Tab.Rooms && openRoomId != null) {
            closeRoom()
        }
        currentTab = tab
    }

    fun openSettings() {
        showSettings = true
    }

    fun closeSettings() {
        showSettings = false
    }

    fun toggleTheme() {
        viewModelScope.launch {
            container.settingsStore.setDarkTheme(!darkTheme.value)
        }
    }

    fun saveApiKey(key: String): Boolean {
        val saved = container.secureStore.setApiKey(key)
        hasApiKey = container.secureStore.hasApiKey()
        apiTestStatus = if (saved) null else ApiTestStatus(false, "Could not save key to Android Keystore.")
        return saved
    }

    fun clearApiKey() {
        container.secureStore.clearApiKey()
        hasApiKey = false
        apiTestStatus = null
    }

    fun testApiConnection() {
        if (apiTestLoading) return
        apiTestLoading = true
        apiTestStatus = null
        viewModelScope.launch {
            val result = backend.testConnection()
            apiTestStatus = result.fold(
                onSuccess = { ApiTestStatus(true, it) },
                onFailure = { ApiTestStatus(false, it.message ?: "Connection failed") },
            )
            apiTestLoading = false
        }
    }

    // ---------- accounts ----------
    fun firstFreeSlot(): Int? {
        val used = agents.value.map { AccountStore.slotForAccountId(it.accountId) }.toSet()
        return (0 until AccountStore.MAX_ACCOUNTS).firstOrNull { it !in used }
    }

    fun onAccountConnected(slot: Int) {
        val appContext = getApplication<Application>()
        if (!AccountStore.hasCookies(appContext, slot)) return
        val accountId = AccountStore.accountIdForSlot(slot)
        viewModelScope.launch {
            val existing = db.agentDao().agentById(accountId)
            if (existing == null) {
                db.agentDao().upsert(
                    ConnectedAgentEntity(
                        accountId = accountId,
                        displayName = AccountStore.defaultDisplayName(slot),
                        handle = "@muse-account-${slot + 1}",
                        speciality = "Planning",
                        avatarUrl = "",
                        encryptedTokenKey = "account_${slot}_cookies.json",
                        isConnected = true,
                    )
                )
            } else {
                db.agentDao().update(existing.copy(isConnected = true))
            }
        }
    }

    fun disconnectAgent(agent: ConnectedAgentEntity) {
        val appContext = getApplication<Application>()
        val slot = AccountStore.slotForAccountId(agent.accountId)
        AccountStore.clearStoredCookies(appContext, slot)
        AccountStore.clearLiveCookies {}
        if (openAgentId == agent.accountId) {
            closeChat()
        }
        studioSelected = studioSelected - agent.accountId
        roomInvited = roomInvited - agent.accountId
        viewModelScope.launch {
            db.agentDao().deleteById(agent.accountId)
            db.roomDao().deleteById(dmRoomId(agent.accountId))
            db.messageDao().deleteForRoom(dmRoomId(agent.accountId))
        }
    }

    fun startEditAgent(agent: ConnectedAgentEntity) {
        editingAgent = agent
    }

    fun cancelEditAgent() {
        editingAgent = null
    }

    fun saveEditedAgent(name: String, speciality: String) {
        val agent = editingAgent ?: return
        viewModelScope.launch {
            val updated = agent.copy(
                displayName = name.trim().ifBlank { agent.displayName },
                speciality = speciality.trim().ifBlank { agent.speciality },
            )
            db.agentDao().update(updated)
            val dmId = dmRoomId(agent.accountId)
            db.roomDao().roomById(dmId)?.let { room ->
                db.roomDao().upsert(room.copy(title = updated.displayName))
            }
            editingAgent = null
        }
    }

    // ---------- 1-on-1 chat ----------
    var openAgentId by mutableStateOf<String?>(null)
        private set

    val openChatMessages: StateFlow<List<ChatMessageEntity>> =
        snapshotFlow { openAgentId }
            .flatMapLatest { id ->
                if (id == null) flowOf(emptyList())
                else db.messageDao().messagesForRoom(dmRoomId(id))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var chatStreaming by mutableStateOf(false)
        private set

    var chatError by mutableStateOf<String?>(null)
        private set

    private var chatJob: Job? = null

    private fun dmRoomId(accountId: String) = "dm_$accountId"

    fun openChat(accountId: String) {
        if (openAgentId != accountId) {
            stopChat()
        }
        openAgentId = accountId
        chatError = null
        viewModelScope.launch {
            if (db.roomDao().roomById(dmRoomId(accountId)) == null) {
                val agent = db.agentDao().agentById(accountId) ?: return@launch
                db.roomDao().upsert(
                    ChatRoomEntity(
                        roomId = dmRoomId(accountId),
                        title = agent.displayName,
                        isGroupRoom = false,
                        participantIds = accountId,
                        updatedAt = System.currentTimeMillis(),
                    )
                )
            }
        }
    }

    fun closeChat() {
        stopChat()
        openAgentId = null
        chatError = null
    }

    fun stopChat() {
        chatJob?.cancel()
        chatJob = null
        chatStreaming = false
    }

    fun clearOpenChat() {
        val agentId = openAgentId ?: return
        stopChat()
        chatError = null
        viewModelScope.launch {
            db.messageDao().deleteForRoom(dmRoomId(agentId))
        }
    }

    fun sendChat(text: String) {
        val agentId = openAgentId ?: return
        val trimmed = text.trim()
        if (trimmed.isEmpty() || chatStreaming) return
        chatError = null
        chatStreaming = true
        chatJob = viewModelScope.launch {
            val agent = db.agentDao().agentById(agentId) ?: run {
                chatStreaming = false
                return@launch
            }
            val roomId = dmRoomId(agentId)
            val history = db.messageDao().recentMessages(roomId, 20).reversed()
            val now = System.currentTimeMillis()
            db.messageDao().insert(
                ChatMessageEntity(
                    messageId = UUID.randomUUID().toString(),
                    roomId = roomId,
                    senderId = "user",
                    content = trimmed,
                    timestamp = now,
                )
            )
            db.roomDao().upsert(
                ChatRoomEntity(roomId, agent.displayName, false, agentId, now)
            )
            val replyId = UUID.randomUUID().toString()
            val reply = ChatMessageEntity(
                messageId = replyId,
                roomId = roomId,
                senderId = agentId,
                content = "",
                timestamp = now + 1,
            )
            db.messageDao().insert(reply)
            val sb = StringBuilder()
            var lastFlush = 0L
            try {
                backend.chat(agent, history, trimmed).collect { chunk ->
                    sb.append(chunk)
                    val tick = SystemClock.elapsedRealtime()
                    if (tick - lastFlush >= DB_FLUSH_INTERVAL_MS) {
                        db.messageDao().update(reply.copy(content = sb.toString()))
                        lastFlush = tick
                    }
                }
                if (sb.isNotEmpty()) {
                    db.messageDao().update(reply.copy(content = sb.toString()))
                    db.roomDao().touchRoom(roomId, System.currentTimeMillis())
                } else {
                    db.messageDao().deleteById(replyId)
                    chatError = "No response received from agent."
                }
            } catch (e: CancellationException) {
                withContext(NonCancellable) {
                    if (sb.isNotEmpty()) {
                        db.messageDao().update(reply.copy(content = sb.toString()))
                    } else {
                        db.messageDao().deleteById(replyId)
                    }
                }
                throw e
            } catch (e: MissingApiKeyException) {
                db.messageDao().deleteById(replyId)
                chatError = "Add your Meta API key in Settings to enable replies."
            } catch (e: Exception) {
                if (sb.isNotEmpty()) {
                    db.messageDao().update(reply.copy(content = sb.toString()))
                } else {
                    db.messageDao().deleteById(replyId)
                }
                chatError = "Reply failed: ${e.message ?: "network error"}"
            } finally {
                chatStreaming = false
                chatJob = null
            }
        }
    }

    // ---------- studio ----------
    private var _studioMode by mutableStateOf(StudioMode.Single)
    val studioMode: StudioMode get() = _studioMode
    var studioSelected by mutableStateOf<Set<String>>(emptySet())
        private set
    private var _studioType by mutableStateOf(StudioType.Picture)
    val studioType: StudioType get() = _studioType
    private var _studioStyle by mutableStateOf("Pastel Gouache")
    val studioStyle: String get() = _studioStyle
    private var _studioPrompt by mutableStateOf(
        "Cozy sunlit Japanese bakery window with warm croissants and a sleeping ginger cat"
    )
    val studioPrompt: String get() = _studioPrompt
    var studioOutput by mutableStateOf<String?>(null)
        private set
    var studioOutputBy by mutableStateOf("")
        private set
    var studioError by mutableStateOf<String?>(null)
        private set
    var studioGenerating by mutableStateOf(false)
        private set

    private var studioJob: Job? = null

    val studioStyles = listOf("Pastel Gouache", "3D Clay", "Cinematic", "Anime", "Cozy Lo-Fi")

    fun setStudioMode(mode: StudioMode) {
        _studioMode = mode
        if (mode == StudioMode.Single && studioSelected.size > 1) {
            studioSelected = setOf(studioSelected.first())
        }
        if (mode == StudioMode.Collab && studioSelected.size < 2) {
            val firstTwo = agents.value.take(2).map { it.accountId }
            if (firstTwo.size == 2) studioSelected = firstTwo.toSet()
        }
    }

    fun toggleStudioAgent(accountId: String) {
        studioSelected = if (studioMode == StudioMode.Single) {
            setOf(accountId)
        } else {
            val next = studioSelected.toMutableSet()
            if (accountId in next) {
                if (next.size > 1) next.remove(accountId)
            } else {
                next.add(accountId)
            }
            next
        }
    }

    fun setStudioType(type: StudioType) { _studioType = type }
    fun setStudioStyle(style: String) { _studioStyle = style }
    fun setStudioPrompt(text: String) { _studioPrompt = text }

    fun stopStudio() {
        studioJob?.cancel()
        studioJob = null
        studioGenerating = false
    }

    /**
     * Honest generation: there is no image/audio rendering backend wired
     * up, so the selected agent(s) produce a real art-direction brief
     * (refined prompt, palette, composition / track plan) via the Meta API.
     * Each selected agent contributes one section in Collab mode.
     */
    fun generateStudio() {
        val selected = agents.value.filter { it.accountId in studioSelected }
        if (selected.isEmpty() || studioGenerating) return
        val prompt = studioPrompt.trim()
        if (prompt.isEmpty()) return
        studioGenerating = true
        studioError = null
        studioOutput = null
        studioOutputBy = selected.joinToString(" & ") { it.displayName }
        studioJob = viewModelScope.launch {
            val sb = StringBuilder()
            try {
                for (agent in selected) {
                    val kind = if (studioType == StudioType.Picture) "picture" else "audio track"
                    val ask = "Create a detailed $kind brief for this idea: \"$prompt\". " +
                        "Style: $studioStyle. " +
                        if (studioType == StudioType.Picture) {
                            "Reply with: 1) a refined visual prompt (one vivid paragraph), " +
                                "2) palette (3-5 hex colors), 3) composition notes (3 short bullets). " +
                                "No image is rendered — this is the art-direction brief."
                        } else {
                            "Reply with: 1) a track title, 2) BPM and key, " +
                                "3) instruments and mood (one line each), 4) a 4-part structure " +
                                "(intro / verse / chorus / outro, one line each). " +
                                "No audio is rendered — this is the production brief."
                        }
                    val section = StringBuilder()
                    backend.chat(agent, emptyList(), ask).collect { chunk ->
                        section.append(chunk)
                        studioOutput = buildStudioOutput(sb, agent, section)
                    }
                    sb.append("## ${agent.displayName}\n\n").append(section).append("\n\n")
                    studioOutput = sb.toString().trim()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: MissingApiKeyException) {
                studioError = "Add your Meta API key in Settings to generate briefs."
            } catch (e: Exception) {
                studioError = "Generation failed: ${e.message ?: "network error"}"
            } finally {
                studioGenerating = false
                studioJob = null
            }
        }
    }

    private fun buildStudioOutput(
        done: StringBuilder,
        agent: ConnectedAgentEntity,
        current: StringBuilder,
    ): String = (done.toString() + "## ${agent.displayName}\n\n" + current.toString()).trim()

    /** Save the brief as a message in the first selected agent's 1:1 room and open it. */
    fun sendStudioToChat() {
        if (studioGenerating) return
        val brief = studioOutput?.takeIf { it.isNotBlank() } ?: return
        val firstAgent = agents.value.firstOrNull { it.accountId in studioSelected }
            ?: agents.value.firstOrNull()
            ?: return
        viewModelScope.launch {
            val roomId = dmRoomId(firstAgent.accountId)
            val now = System.currentTimeMillis()
            db.roomDao().upsert(
                ChatRoomEntity(
                    roomId = roomId,
                    title = firstAgent.displayName,
                    isGroupRoom = false,
                    participantIds = firstAgent.accountId,
                    updatedAt = now,
                )
            )
            db.messageDao().insert(
                ChatMessageEntity(
                    messageId = UUID.randomUUID().toString(),
                    roomId = roomId,
                    senderId = "user",
                    content = "Studio brief (${studioType.name.lowercase()}, $studioStyle):\n\n$brief",
                    timestamp = now,
                )
            )
            currentTab = Tab.Chat
            openChat(firstAgent.accountId)
        }
    }

    // ---------- coding workspace ----------
    var codeSession by mutableStateOf<CodingSessionEntity?>(null)
        private set
    var codeRunning by mutableStateOf(false)
        private set
    var codeError by mutableStateOf<String?>(null)
        private set

    private var codeSaveJob: Job? = null
    private var codeJob: Job? = null

    init {
        viewModelScope.launch {
            codeSession = db.codingSessionDao().sessionById("main")
                ?: CodingSessionEntity(
                    sessionId = "main",
                    workspaceMode = "PLANNING_SINGLE",
                    topBox = "CODING",
                    planMarkdown = "1. Build a multi-agent avatar switcher\n" +
                        "2. Add light cream & modern dark theme toggle\n" +
                        "3. Connect prompt composer to coding output",
                    codeContent = "fun AgentAvatar(name: String) {\n" +
                        "    // Round avatar with a gentle float animation\n}",
                    consultNotes = "",
                ).also { db.codingSessionDao().upsert(it) }
        }
        // Keep studio & room selections synchronized with connected accounts.
        viewModelScope.launch {
            agents.collect { list ->
                val validIds = list.map { it.accountId }.toSet()
                val nextStudio = studioSelected.filterTo(mutableSetOf()) { it in validIds }
                if (nextStudio.isEmpty() && list.isNotEmpty()) {
                    nextStudio.add(list.first().accountId)
                }
                if (nextStudio != studioSelected) {
                    studioSelected = nextStudio
                }

                val nextInvited = roomInvited.filterTo(mutableSetOf()) { it in validIds }
                if (nextInvited.isEmpty() && list.isNotEmpty()) {
                    list.take(2).forEach { nextInvited.add(it.accountId) }
                }
                if (nextInvited != roomInvited) {
                    roomInvited = nextInvited
                }
            }
        }
    }

    private fun saveCodeSession(session: CodingSessionEntity, immediate: Boolean = false) {
        codeSession = session
        codeSaveJob?.cancel()
        codeSaveJob = viewModelScope.launch {
            if (!immediate) delay(350)
            db.codingSessionDao().upsert(session)
        }
    }

    fun setPlanMarkdown(text: String) {
        codeSession?.let { saveCodeSession(it.copy(planMarkdown = text)) }
    }

    fun setCodeContent(text: String) {
        codeSession?.let { saveCodeSession(it.copy(codeContent = text)) }
    }

    fun setConsultNotes(text: String) {
        codeSession?.let { saveCodeSession(it.copy(consultNotes = text)) }
    }

    fun clearConsultNotes() {
        codeSession?.let { saveCodeSession(it.copy(consultNotes = ""), immediate = true) }
    }

    fun switchToCoding() {
        codeSession?.let { saveCodeSession(it.copy(workspaceMode = "CODING_CONSULT_DUAL"), immediate = true) }
    }

    fun backToPlanning() {
        codeSession?.let { saveCodeSession(it.copy(workspaceMode = "PLANNING_SINGLE"), immediate = true) }
    }

    fun swapCodeBoxes() {
        codeSession?.let {
            val nextTop = if (it.topBox == "CODING") "CONSULTING" else "CODING"
            saveCodeSession(it.copy(topBox = nextTop), immediate = true)
        }
    }

    fun stopCode() {
        codeJob?.cancel()
        codeJob = null
        codeRunning = false
    }

    private fun codeAgent(): ConnectedAgentEntity? {
        val list = agents.value
        return list.firstOrNull { it.speciality == "Coding" } ?: list.firstOrNull()
    }

    /** "Run": the coding agent rewrites the code from the ask + current code. */
    fun runCode(ask: String) {
        val agent = codeAgent() ?: run {
            codeError = "Connect a Muse account first to run code with an agent."
            return
        }
        val session = codeSession ?: return
        if (codeRunning) return
        codeRunning = true
        codeError = null
        codeJob = viewModelScope.launch {
            val prompt = "Plan:\n${session.planMarkdown}\n\n" +
                "Current code:\n```\n${session.codeContent}\n```\n\n" +
                "Request: ${ask.ifBlank { "Improve this code." }}\n\n" +
                "Reply with the full updated code only, in a single code block if possible."
            val sb = StringBuilder()
            var lastFlush = 0L
            try {
                backend.chat(agent, emptyList(), prompt).collect { chunk ->
                    sb.append(chunk)
                    val tick = SystemClock.elapsedRealtime()
                    if (tick - lastFlush >= DB_FLUSH_INTERVAL_MS) {
                        codeSession?.let { cur ->
                            codeSession = cur.copy(codeContent = stripCodeFences(sb.toString()))
                        }
                        lastFlush = tick
                    }
                }
                if (sb.isNotBlank()) {
                    codeSession?.let { cur ->
                        saveCodeSession(cur.copy(codeContent = stripCodeFences(sb.toString())), immediate = true)
                    }
                }
            } catch (e: CancellationException) {
                if (sb.isNotBlank()) {
                    codeSession?.let { cur ->
                        val updated = cur.copy(codeContent = stripCodeFences(sb.toString()))
                        codeSession = updated
                        withContext(NonCancellable) { db.codingSessionDao().upsert(updated) }
                    }
                }
                throw e
            } catch (e: MissingApiKeyException) {
                codeError = "Add your Meta API key in Settings to run code."
            } catch (e: Exception) {
                codeError = "Run failed: ${e.message ?: "network error"}"
            } finally {
                codeRunning = false
                codeJob = null
            }
        }
    }

    /** "Consult": Q&A about the code, appended to the consult notes. */
    fun askConsult(question: String) {
        val agent = codeAgent() ?: run {
            codeError = "Connect a Muse account first to consult an agent."
            return
        }
        val session = codeSession ?: return
        val trimmed = question.trim()
        if (trimmed.isEmpty() || codeRunning) return
        codeRunning = true
        codeError = null
        val baseNotes = session.consultNotes
        codeJob = viewModelScope.launch {
            val prompt = "Code under review:\n```\n${session.codeContent}\n```\n\n" +
                "Plan:\n${session.planMarkdown}\n\nQuestion: $trimmed"
            val sb = StringBuilder()
            var lastFlush = 0L
            fun formattedNotes(): String = if (baseNotes.isBlank()) {
                "Q: $trimmed\nA: $sb"
            } else {
                "$baseNotes\n\nQ: $trimmed\nA: $sb"
            }
            try {
                backend.chat(agent, emptyList(), prompt).collect { chunk ->
                    sb.append(chunk)
                    val tick = SystemClock.elapsedRealtime()
                    if (tick - lastFlush >= DB_FLUSH_INTERVAL_MS) {
                        codeSession?.let { cur ->
                            codeSession = cur.copy(consultNotes = formattedNotes())
                        }
                        lastFlush = tick
                    }
                }
                if (sb.isNotBlank()) {
                    codeSession?.let { cur ->
                        saveCodeSession(cur.copy(consultNotes = formattedNotes()), immediate = true)
                    }
                }
            } catch (e: CancellationException) {
                if (sb.isNotBlank()) {
                    codeSession?.let { cur ->
                        val updated = cur.copy(consultNotes = formattedNotes())
                        codeSession = updated
                        withContext(NonCancellable) { db.codingSessionDao().upsert(updated) }
                    }
                }
                throw e
            } catch (e: MissingApiKeyException) {
                codeError = "Add your Meta API key in Settings to consult."
            } catch (e: Exception) {
                codeError = "Consult failed: ${e.message ?: "network error"}"
            } finally {
                codeRunning = false
                codeJob = null
            }
        }
    }

    private fun stripCodeFences(text: String): String {
        var out = text.trim()
        if (out.startsWith("```")) {
            out = out.removePrefix("```")
            val nl = out.indexOf('\n')
            if (nl >= 0) out = out.substring(nl + 1)
        }
        if (out.endsWith("```")) out = out.removeSuffix("```").trimEnd()
        return out
    }

    // ---------- group rooms ----------
    private var _roomTopic by mutableStateOf("Midnight Ramen & Sci-Fi")
    val roomTopic: String get() = _roomTopic
    var roomInvited by mutableStateOf<Set<String>>(emptySet())
        private set
    var openRoomId by mutableStateOf<String?>(null)
        private set

    val openRoom: StateFlow<ChatRoomEntity?> =
        combine(snapshotFlow { openRoomId }, groupRooms) { id, rooms ->
            if (id == null) null else rooms.firstOrNull { it.roomId == id }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val openRoomMessages: StateFlow<List<ChatMessageEntity>> =
        snapshotFlow { openRoomId }
            .flatMapLatest { id ->
                if (id == null) flowOf(emptyList())
                else db.messageDao().messagesForRoom(id)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    var discussionRunning by mutableStateOf(false)
        private set
    var roomError by mutableStateOf<String?>(null)
        private set

    private var discussionJob: Job? = null

    fun setRoomTopic(text: String) { _roomTopic = text }

    fun toggleRoomInvite(accountId: String) {
        val next = roomInvited.toMutableSet()
        if (accountId in next) {
            if (next.size > 1) next.remove(accountId)
        } else {
            next.add(accountId)
        }
        roomInvited = next
    }

    fun createRoom() {
        val invited = agents.value.filter { it.accountId in roomInvited }
        if (invited.isEmpty()) return
        val topic = roomTopic.trim().ifBlank { "Cozy Hangout" }
        val roomId = "room_${UUID.randomUUID()}"
        viewModelScope.launch {
            db.roomDao().upsert(
                ChatRoomEntity(
                    roomId = roomId,
                    title = topic,
                    isGroupRoom = true,
                    participantIds = invited.joinToString(",") { it.accountId },
                    updatedAt = System.currentTimeMillis(),
                )
            )
            openRoomId = roomId
            roomError = null
        }
    }

    fun openExistingRoom(roomId: String) {
        stopDiscussion()
        openRoomId = roomId
        roomError = null
    }

    fun deleteRoom(roomId: String) {
        if (openRoomId == roomId) {
            closeRoom()
        }
        viewModelScope.launch {
            db.roomDao().deleteById(roomId)
            db.messageDao().deleteForRoom(roomId)
        }
    }

    fun closeRoom() {
        stopDiscussion()
        openRoomId = null
        roomError = null
    }

    fun sendRoomMessage(text: String) {
        val roomId = openRoomId ?: return
        val trimmed = text.trim()
        if (trimmed.isEmpty() || discussionRunning) return
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            db.messageDao().insert(
                ChatMessageEntity(
                    messageId = UUID.randomUUID().toString(),
                    roomId = roomId,
                    senderId = "user",
                    content = trimmed,
                    timestamp = now,
                )
            )
            db.roomDao().touchRoom(roomId, now)
            startDiscussionRound(afterUserMessage = true)
        }
    }

    /** One round: every invited agent replies once, in order. */
    fun startDiscussionRound(afterUserMessage: Boolean = false) {
        val roomId = openRoomId ?: return
        if (discussionRunning) return
        discussionRunning = true
        roomError = null
        discussionJob = viewModelScope.launch {
            try {
                val room = db.roomDao().roomById(roomId) ?: return@launch
                val invited = room.participantIds.split(",")
                    .filter { it.isNotBlank() }
                    .mapNotNull { db.agentDao().agentById(it) }
                if (invited.isEmpty()) {
                    roomError = "None of this room's invited agents are connected anymore."
                    return@launch
                }
                for ((index, agent) in invited.withIndex()) {
                    val history = db.messageDao().recentMessages(roomId, 20).reversed()
                    // Avoid duplicating the user's message on the first agent's turn when it was just inserted.
                    val prompt = if (afterUserMessage && index == 0 && history.lastOrNull()?.senderId == "user") {
                        ""
                    } else if (history.isEmpty()) {
                        "Kick off the group discussion about \"${room.title}\" in character in 1-2 sentences."
                    } else {
                        "Continue the group discussion about \"${room.title}\". " +
                            "Reply to the conversation above in character, in 1-2 sentences."
                    }
                    val replyId = UUID.randomUUID().toString()
                    val reply = ChatMessageEntity(
                        messageId = replyId,
                        roomId = roomId,
                        senderId = agent.accountId,
                        content = "",
                        timestamp = System.currentTimeMillis(),
                    )
                    db.messageDao().insert(reply)
                    val sb = StringBuilder()
                    var lastFlush = 0L
                    val others = invited.filter { it.accountId != agent.accountId }
                        .joinToString(", ") { it.displayName }
                        .ifBlank { "the user" }
                    val persona = personaPromptForRoom(agent, room.title, others)
                    try {
                        backend.chatWithSystemPrompt(persona, history, prompt).collect { chunk ->
                            sb.append(chunk)
                            val tick = SystemClock.elapsedRealtime()
                            if (tick - lastFlush >= DB_FLUSH_INTERVAL_MS) {
                                db.messageDao().update(reply.copy(content = sb.toString()))
                                lastFlush = tick
                            }
                        }
                        if (sb.isNotEmpty()) {
                            db.messageDao().update(reply.copy(content = sb.toString()))
                            db.roomDao().touchRoom(roomId, System.currentTimeMillis())
                        } else {
                            db.messageDao().deleteById(replyId)
                        }
                    } catch (e: CancellationException) {
                        withContext(NonCancellable) {
                            if (sb.isNotEmpty()) {
                                db.messageDao().update(reply.copy(content = sb.toString()))
                            } else {
                                db.messageDao().deleteById(replyId)
                            }
                        }
                        throw e
                    } catch (e: Exception) {
                        if (sb.isNotEmpty()) {
                            db.messageDao().update(reply.copy(content = sb.toString()))
                        } else {
                            db.messageDao().deleteById(replyId)
                        }
                        throw e
                    }
                    if (index < invited.lastIndex) {
                        delay(500)
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: MissingApiKeyException) {
                roomError = "Add your Meta API key in Settings to let agents discuss."
            } catch (e: Exception) {
                roomError = "Discussion stopped: ${e.message ?: "network error"}"
            } finally {
                discussionRunning = false
                discussionJob = null
            }
        }
    }

    private fun personaPromptForRoom(
        agent: ConnectedAgentEntity,
        roomTitle: String,
        others: String,
    ): String {
        val base = personaForSpeciality(agent.displayName, agent.speciality)
        return "$base You are in a group chatroom titled \"$roomTitle\" with $others. " +
            "Reply to the conversation in character, in 1-2 sentences, and stay on topic."
    }

    fun stopDiscussion() {
        discussionJob?.cancel()
        discussionJob = null
        discussionRunning = false
    }

    companion object {
        private const val DB_FLUSH_INTERVAL_MS = 100L
    }
}
