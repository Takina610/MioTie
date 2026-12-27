package com.huanchengfly.tieba.post.ui.page.main.explore.personalized

import com.huanchengfly.tieba.post.ui.page.main.explore.personalized.PersonalizedPartialChange.Dislike
import org.junit.Assert.assertEquals
import org.junit.Test

class PersonalizedDislikeTest {
    @Test
    fun hidesImmediatelyAndOnlyOnceOnSuccess() {
        val pending = Dislike.Start(7L).reduce(PersonalizedUiState())
        assertEquals(listOf(7L), pending.hiddenThreadIds)
        assertEquals(pending, Dislike.Success(7L).reduce(pending))
    }

    @Test
    fun failureRestoresOnlyTheAffectedPost() {
        val previous = Dislike.Success(3L).reduce(PersonalizedUiState())
        val pending = Dislike.Start(7L).reduce(previous)
        assertEquals(previous, Dislike.Failure(7L, Exception()).reduce(pending))
    }
}
