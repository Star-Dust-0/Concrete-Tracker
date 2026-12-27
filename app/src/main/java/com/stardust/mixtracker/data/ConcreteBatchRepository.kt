package com.stardust.mixtracker.data

import kotlinx.coroutines.flow.Flow

class ConcreteBatchRepository(private val concreteBatchDao: ConcreteBatchDao) {
    val allBatches: Flow<List<ConcreteBatch>> = concreteBatchDao.getAllBatches()

    suspend fun getAllSnapshot(): List<ConcreteBatch> = concreteBatchDao.getAllBatchesSnapshot()

    suspend fun getById(id: Long): ConcreteBatch? = concreteBatchDao.getBatchById(id)

    suspend fun insert(batch: ConcreteBatch): Long = concreteBatchDao.insertBatch(batch)

    suspend fun update(batch: ConcreteBatch) = concreteBatchDao.updateBatch(batch)

    suspend fun delete(batch: ConcreteBatch) = concreteBatchDao.deleteBatch(batch)

    suspend fun deleteById(id: Long) = concreteBatchDao.deleteBatchById(id)
}
