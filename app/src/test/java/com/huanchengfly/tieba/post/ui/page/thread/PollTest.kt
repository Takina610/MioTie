package com.huanchengfly.tieba.post.ui.page.thread

import com.huanchengfly.tieba.post.api.models.protos.PollInfo
import com.huanchengfly.tieba.post.api.models.protos.PollOption
import org.junit.Assert.assertEquals
import org.junit.Test

class PollTest {
    @Test fun emptyOrInconsistentTotalsStayWithinBounds() {
        assertEquals(0f, pollFraction(0, 0), 0f)
        assertEquals(1f, pollFraction(3, 2), 0f)
        assertEquals(0.25f, pollFraction(1, 4), 0f)
    }

    @Test fun multipleChoicesCountAsOneVoter() {
        val poll = PollInfo(is_multi = 1, options = listOf(2, 4, 7).map { PollOption(id = it) })
        val result = poll.withVote("2,7")
        assertEquals(1L, result.total_num)
        assertEquals(2L, result.total_poll)
        assertEquals(listOf(1L, 0L, 1L), result.options.map { it.num })
        assertEquals(result, result.withVote("2,7"))
    }
}
