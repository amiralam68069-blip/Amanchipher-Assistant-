package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class AssistantRepository(
    private val db: AppDatabase
) {
    private val chatDao = db.chatMessageDao()
    private val eventDao = db.activityEventDao()
    private val settingsDao = db.adminSettingsDao()

    val messages: Flow<List<ChatMessageEntity>> = chatDao.observeAll()
    val events: Flow<List<ActivityEventEntity>> = eventDao.observeAll()
    val adminSettings: Flow<AdminSettingsEntity> = settingsDao.observe().map { it ?: AdminSettingsEntity() }

    suspend fun getAdminSettings(): AdminSettingsEntity = withContext(Dispatchers.IO) {
        settingsDao.get() ?: AdminSettingsEntity().also { settingsDao.upsert(it) }
    }

    suspend fun saveAdminSettings(settings: AdminSettingsEntity) = withContext(Dispatchers.IO) {
        settingsDao.upsert(settings.copy(id = 1))
    }

    suspend fun addMessage(
        role: String,
        content: String,
        imagePath: String? = null,
        modelUsed: String? = null,
        isError: Boolean = false
    ): Long = withContext(Dispatchers.IO) {
        chatDao.insert(
            ChatMessageEntity(
                role = role,
                content = content,
                imagePath = imagePath,
                modelUsed = modelUsed,
                isError = isError
            )
        )
    }

    suspend fun updateMessage(id: Long, content: String, modelUsed: String?, isError: Boolean = false) =
        withContext(Dispatchers.IO) {
            chatDao.updateMessage(id, content, modelUsed, isError)
        }

    suspend fun getRecentMessages(limit: Int = 14): List<ChatMessageEntity> = withContext(Dispatchers.IO) {
        chatDao.getRecent(limit).reversed()
    }

    suspend fun clearChat() = withContext(Dispatchers.IO) {
        chatDao.clearAll()
    }

    suspend fun logEvent(
        category: String,
        title: String,
        detail: String,
        sourcePackage: String? = null
    ) = withContext(Dispatchers.IO) {
        eventDao.insert(
            ActivityEventEntity(
                category = category,
                title = title,
                detail = detail,
                sourcePackage = sourcePackage
            )
        )
    }

    suspend fun getRecentNotifications(limit: Int = 8): List<ActivityEventEntity> = withContext(Dispatchers.IO) {
        eventDao.getByCategory("NOTIFICATION").take(limit)
    }

    suspend fun clearEvents() = withContext(Dispatchers.IO) {
        eventDao.clearAll()
    }
}
