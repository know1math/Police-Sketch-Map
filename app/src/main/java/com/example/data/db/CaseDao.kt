package com.example.data.db

import androidx.room.*
import com.example.data.model.Case
import kotlinx.coroutines.flow.Flow

@Dao
interface CaseDao {
    @Query("SELECT * FROM cases ORDER BY creationTimestamp DESC")
    fun getAllCasesReactive(): Flow<List<Case>>

    @Query("SELECT * FROM cases WHERE id = :id LIMIT 1")
    suspend fun getCaseById(id: Long): Case?

    @Query("SELECT * FROM cases WHERE id = :id LIMIT 1")
    fun getCaseByIdReactive(id: Long): Flow<Case?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCase(crimeCase: Case): Long

    @Update
    suspend fun updateCase(crimeCase: Case)

    @Delete
    suspend fun deleteCase(crimeCase: Case)

    @Query("""
        SELECT * FROM cases 
        WHERE (caseNumber LIKE '%' || :query || '%' 
        OR gdNumber LIKE '%' || :query || '%' 
        OR ioName LIKE '%' || :query || '%' 
        OR policeStation LIKE '%' || :query || '%')
        ORDER BY creationTimestamp DESC
    """)
    fun searchCases(query: String): Flow<List<Case>>
}
