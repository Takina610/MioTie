package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.api.models.protos.ThreadInfo
import com.huanchengfly.tieba.post.api.models.protos.collectionCount
import com.huanchengfly.tieba.post.api.models.protos.updateCollectStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class ThreadCollectionCountTest {
    @Test
    fun readsThreadTotalAndFallsBackToLegacyCount() {
        assertEquals(8, ThreadInfo(collectNum = 8, storecount = 2).collectionCount)
        assertEquals(2, ThreadInfo(storecount = 2).collectionCount)
    }

    @Test
    fun updatesOnlyWhenFavoriteStatusChanges() {
        val added = ThreadInfo(collectNum = 8).updateCollectStatus(1, 123L)
        assertEquals(9, added.collectionCount)
        assertEquals(9, added.updateCollectStatus(1, 123L).collectionCount)
        assertEquals(8, added.updateCollectStatus(0, 0L).collectionCount)
        assertEquals(0, ThreadInfo(collectStatus = 1).updateCollectStatus(0, 0L).collectionCount)
    }
}
