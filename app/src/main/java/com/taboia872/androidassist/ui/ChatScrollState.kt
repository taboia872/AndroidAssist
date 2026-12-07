package com.taboia872.androidassist.ui

import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.launch

/**
 * THE SCROLL OF THE CHAT — the rules every AI chat follows.
 *
 * The rules (the standard "stick to the bottom" behaviour of ChatGPT,
 * Claude, Perplexity and the open-source `use-stick-to-bottom`):
 *
 *  1. THE LIST FOLLOWS THE CONTENT while the user is at the end of the
 *     conversation: a new message and every streamed token keep the
 *     bottom in view.
 *  2. A SCROLL BY THE USER that leaves the end DETACHES the follow: the
 *     app never pulls the content back under the finger.
 *  3. COMING BACK TO THE END reattaches the follow (and the button that
 *     jumps to the end does the same).
 *  4. THE "GO TO THE END" BUTTON shows only when the conversation does
 *     NOT fit on the screen AND the user is not at the end — never on a
 *     short chat, never while the list is following the stream.
 *
 * HOW THE FOLLOW WORKS (why it is not a plain scrollToItem):
 *
 *  - A NEW ITEM (the user's message, the assistant's answer appearing)
 *    changes the item count -> the list goes to the end.
 *  - A GROWING ITEM (the answer streaming token by token) does NOT change
 *    the count: the LAST bubble just gets taller. The follow then scrolls
 *    by the DELTA of that growth, which keeps the bottom pinned without
 *    the jump a scrollToItem would cause.
 *
 * The user's own scroll is told apart from ours by the DRAG state: a
 * programmatic scroll does not set it, a finger does.
 */
class ChatScrollState internal constructor(
    /** The list itself. */
    val listState: LazyListState,
    /** The conversation does not fit on the screen. */
    val hasOverflow: Boolean,
    /** The end of the conversation is on the screen. */
    val atBottom: Boolean,
    /** The list follows the new content (the user's intent). */
    val following: Boolean,
    /** Scrolls to the end and reattaches the follow. */
    val scrollToEnd: () -> Unit
) {
    /**
     * The "go to the end" button.
     *
     * It appears only when there is content BELOW the screen (the chat is
     * full) and the user is not at the end (the list is not following).
     */
    val showJumpToEnd: Boolean get() = hasOverflow && !atBottom && !following
}

/** What the follow watches: the item count and the size of the last bubble. */
private data class FollowInfo(
    val total: Int,
    val lastContentSize: Int
)

/**
 * Creates the scroll rules of the chat.
 *
 * Put it next to the `LazyColumn` and use [ChatScrollState.showJumpToEnd]
 * for the floating button.
 */
@Composable
fun rememberChatScrollState(listState: LazyListState): ChatScrollState {
    val scope = rememberCoroutineScope()
    // The DRAG state of the list: the LazyListState publishes its own
    // interaction source, and the drag (the finger) is told apart from
    // the programmatic scroll (ours).
    val isDragged by listState.interactionSource.collectIsDraggedAsState()

    // The USER'S INTENT: follow the content or not. It starts true and
    // only the user changes it (a scroll that leaves the end detaches the
    // follow, coming back to the end reattaches it).
    var following by remember { mutableStateOf(true) }
    // The user touched the list: their scroll (and not ours) decides.
    var userScrolling by remember { mutableStateOf(false) }

    // Is the END of the conversation on the screen? The last item of the
    // list is the SENTINEL (the empty spacer at the bottom), so being at
    // the end means the sentinel is visible.
    val atBottom by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            val last = layout.visibleItemsInfo.lastOrNull() ?: return@derivedStateOf true
            last.index >= layout.totalItemsCount - 1 &&
                (last.offset + last.size) <= layout.viewportEndOffset + 8
        }
    }

    // Does the conversation OVERFLOW the screen? More items than fit.
    val hasOverflow by remember {
        derivedStateOf {
            val layout = listState.layoutInfo
            layout.totalItemsCount > layout.visibleItemsInfo.size
        }
    }

    // The user's touch: from the first drag on, the scroll is theirs.
    LaunchedEffect(listState) {
        snapshotFlow { isDragged }.collect { dragging ->
            if (dragging) userScrolling = true
        }
    }

    // The scroll SETTLED: if the user left the end, the follow stops;
    // if they came back to the end, it starts again.
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }.collect { scrolling ->
            if (!scrolling && userScrolling) {
                userScrolling = false
                following = atBottom
            }
        }
    }

    // THE FOLLOW: the content arrives (a new item) or grows (a streamed
    // token) and the list goes with it — while the user wants it.
    LaunchedEffect(listState) {
        var previousTotal = -1
        var previousSize = 0
        snapshotFlow {
            val layout = listState.layoutInfo
            // The sentinel is the LAST item; the bubble that grows is the
            // one before it.
            val sentinel = layout.totalItemsCount - 1
            val lastContent = layout.visibleItemsInfo
                .filter { it.index < sentinel }
                .maxByOrNull { it.index }
            FollowInfo(
                total = layout.totalItemsCount,
                lastContentSize = lastContent?.size ?: 0
            )
        }.collect { info ->
            if (info.total != previousTotal) {
                // A NEW ITEM appeared: go to the end.
                previousTotal = info.total
                previousSize = info.lastContentSize
                if (following && !userScrolling && info.total > 0) {
                    listState.scrollToItem(info.total - 1)
                }
            } else if (info.lastContentSize != previousSize) {
                // The LAST BUBBLE grew (the answer streaming): scroll by
                // the delta, so the bottom stays pinned without a jump.
                val delta = info.lastContentSize - previousSize
                previousSize = info.lastContentSize
                if (following && !userScrolling && delta > 0) {
                    listState.scrollBy(delta.toFloat())
                }
            }
        }
    }

    val scrollToEnd: () -> Unit = {
        following = true
        scope.launch {
            val total = listState.layoutInfo.totalItemsCount
            if (total > 0) listState.animateScrollToItem(total - 1)
        }
        Unit
    }

    return ChatScrollState(
        listState = listState,
        hasOverflow = hasOverflow,
        atBottom = atBottom,
        following = following,
        scrollToEnd = scrollToEnd
    )
}
