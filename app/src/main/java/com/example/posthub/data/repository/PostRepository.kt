package com.example.posthub.data.repository

import com.example.posthub.data.local.PostDao
import com.example.posthub.data.local.PostEntity
import com.example.posthub.data.remote.PostApi
import kotlinx.coroutines.flow.Flow
import java.io.IOException

interface PostRepository {
    fun observePosts(): Flow<List<PostEntity>>
    fun observePostById(postId: Int): Flow<PostEntity?>
    suspend fun refreshPosts(force: Boolean = false): Result<Unit>
    suspend fun toggleFavorite(postId: Int, isFavorite: Boolean)
    suspend fun refreshSinglePost(postId: Int): Result<PostEntity>
}

class OfflinePostRepository(
    private val dao: PostDao,
    private val api: PostApi
) : PostRepository {

    companion object {
        private const val CACHE_TTL_MS = 5 * 60 * 1000L // 5 минут
    }

    override fun observePosts(): Flow<List<PostEntity>> = dao.observeAllPosts()

    override fun observePostById(postId: Int): Flow<PostEntity?> = dao.observePostById(postId)

    override suspend fun toggleFavorite(postId: Int, isFavorite: Boolean) {
        dao.updateFavorite(postId, isFavorite)
    }

    /**
     * Стратегия "сначала кэш, потом сеть":
     * 1. Проверяем, есть ли свежий кэш (если force = false и TTL не истёк — сеть не дёргаем).
     * 2. Если кэш пуст или устарел — идём в сеть.
     * 3. При успехе обновляем Room, сохраняя локальные флаги isFavorite.
     * 4. При ошибке возвращаем Result.Error (UI покажет Snackbar, если кэш есть).
     */
    override suspend fun refreshPosts(force: Boolean): Result<Unit> {
        val count = dao.getCount()
        val lastUpdate = dao.getLastUpdateTimestamp() ?: 0L
        val isCacheFresh = count > 0 && (System.currentTimeMillis() - lastUpdate) < CACHE_TTL_MS

        if (!force && isCacheFresh) {
            return Result.Success(Unit)
        }

        return try {
            val remotePosts = api.getPosts()
            val localPosts = remotePosts.map { dto ->
                val existingFavorite = dao.getPostById(dto.id)?.isFavorite ?: false
                PostEntity(
                    id = dto.id,
                    userId = dto.userId,
                    title = dto.title,
                    body = dto.body,
                    isFavorite = existingFavorite,
                    updatedAt = System.currentTimeMillis()
                )
            }
            dao.insertPosts(localPosts)
            Result.Success(Unit)
        } catch (e: IOException) {
            Result.Error("Нет подключения к интернету. Показаны кэшированные данные.", e)
        } catch (e: Exception) {
            Result.Error("Ошибка загрузки данных: ${e.localizedMessage}", e)
        }
    }

    override suspend fun refreshSinglePost(postId: Int): Result<PostEntity> {
        return try {
            val dto = api.getPostById(postId)
            val existing = dao.getPostById(postId)
            val entity = PostEntity(
                id = dto.id,
                userId = dto.userId,
                title = dto.title,
                body = dto.body,
                isFavorite = existing?.isFavorite ?: false,
                updatedAt = System.currentTimeMillis()
            )
            dao.insertPost(entity)
            Result.Success(entity)
        } catch (e: Exception) {
            val cached = dao.getPostById(postId)
            if (cached != null) {
                Result.Success(cached)
            } else {
                Result.Error("Не удалось загрузить пост: ${e.localizedMessage}", e)
            }
        }
    }
}