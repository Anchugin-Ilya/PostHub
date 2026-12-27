package com.example.posthub.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PostDao {

    @Query("SELECT * FROM posts ORDER BY id ASC")
    fun observeAllPosts(): Flow<List<PostEntity>>

    @Query("SELECT * FROM posts WHERE id = :postId")
    fun observePostById(postId: Int): Flow<PostEntity?>

    @Query("SELECT * FROM posts WHERE id = :postId")
    suspend fun getPostById(postId: Int): PostEntity?

    @Query("SELECT MAX(updatedAt) FROM posts")
    suspend fun getLastUpdateTimestamp(): Long?

    @Query("SELECT COUNT(*) FROM posts")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPosts(posts: List<PostEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPost(post: PostEntity)

    @Query("UPDATE posts SET isFavorite = :isFavorite WHERE id = :postId")
    suspend fun updateFavorite(postId: Int, isFavorite: Boolean)

    @Query("DELETE FROM posts")
    suspend fun clearAll()
}