package com.example.data.repository

import com.example.data.db.CaseDao
import com.example.data.model.Case
import kotlinx.coroutines.flow.Flow

class CaseRepository(private val caseDao: CaseDao) {
    val allCases: Flow<List<Case>> = caseDao.getAllCasesReactive()

    fun getCaseById(id: Long): Flow<Case?> = caseDao.getCaseByIdReactive(id)

    suspend fun getCaseDirectly(id: Long): Case? = caseDao.getCaseById(id)

    suspend fun insert(crimeCase: Case): Long = caseDao.insertCase(crimeCase)

    suspend fun update(crimeCase: Case) = caseDao.updateCase(crimeCase)

    suspend fun delete(crimeCase: Case) = caseDao.deleteCase(crimeCase)

    fun searchCases(query: String): Flow<List<Case>> = caseDao.searchCases(query)
}
