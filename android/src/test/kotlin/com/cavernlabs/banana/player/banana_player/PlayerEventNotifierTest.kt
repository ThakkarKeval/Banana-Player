package com.cavernlabs.banana.player.banana_player

import io.flutter.plugin.common.BinaryMessenger
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import org.mockito.ArgumentMatchers.any
import org.mockito.ArgumentMatchers.anyString
import org.mockito.Mockito.doAnswer
import org.mockito.Mockito.mock
import java.nio.ByteBuffer
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
internal class PlayerEventNotifierTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private fun createRecordingFlutterApi(): Pair<BananaPlayerFlutterApi, MutableList<Pair<String, List<*>>>> {
        val sentMessages = mutableListOf<Pair<String, List<*>>>()
        val messenger = mock(BinaryMessenger::class.java)
        doAnswer { invocation ->
            val channel = invocation.getArgument<String>(0)
            val buffer = invocation.getArgument<ByteBuffer?>(1)
            val callback = invocation.getArgument<BinaryMessenger.BinaryReply?>(2)
            buffer?.rewind()
            val args = BananaPlayerFlutterApi.codec.decodeMessage(buffer) as List<*>
            sentMessages.add(channel to args)
            val reply = BananaPlayerFlutterApi.codec.encodeMessage(listOf<Any?>(null))
            reply?.rewind()
            callback?.reply(reply)
            null
        }.`when`(messenger).send(anyString(), any(), any())

        return BananaPlayerFlutterApi(messenger) to sentMessages
    }

    @Test
    fun notifyPlaybackStateSendsEventToFlutterApi() {
        val (flutterApi, sentMessages) = createRecordingFlutterApi()
        val notifier = DefaultPlayerEventNotifier(
            textureId = 42L,
            flutterApi = flutterApi,
            scope = testScope
        )

        notifier.notifyPlaybackState(PlaybackState.READY)
        testScope.advanceUntilIdle()

        assertEquals(1, sentMessages.size)
        assertEquals(
            "dev.flutter.pigeon.banana_player.BananaPlayerFlutterApi.onPlaybackStateChanged",
            sentMessages[0].first
        )
        assertEquals(listOf<Any?>(42L, PlaybackState.READY), sentMessages[0].second)
    }

    @Test
    fun notifyPositionThrottlesRedundantUpdatesWhenNotForced() {
        val (flutterApi, sentMessages) = createRecordingFlutterApi()
        val notifier = DefaultPlayerEventNotifier(
            textureId = 42L,
            flutterApi = flutterApi,
            scope = testScope,
            minPositionDeltaMs = 100L
        )

        // First call sends
        notifier.notifyPosition(positionMs = 1000L, durationMs = 10_000L, bufferedPositionMs = 2000L, force = false)
        testScope.advanceUntilIdle()
        assertEquals(1, sentMessages.size)
        assertEquals(listOf(42L, 1000L, 10_000L, 2000L), sentMessages[0].second)

        // Second call with delta < 100ms should be throttled
        notifier.notifyPosition(positionMs = 1050L, durationMs = 10_000L, bufferedPositionMs = 2000L, force = false)
        testScope.advanceUntilIdle()
        assertEquals(1, sentMessages.size)

        // Third call with delta >= 100ms should send
        notifier.notifyPosition(positionMs = 1150L, durationMs = 10_000L, bufferedPositionMs = 2000L, force = false)
        testScope.advanceUntilIdle()
        assertEquals(2, sentMessages.size)
        assertEquals(listOf(42L, 1150L, 10_000L, 2000L), sentMessages[1].second)
    }

    @Test
    fun notifyPositionAlwaysSendsWhenForced() {
        val (flutterApi, sentMessages) = createRecordingFlutterApi()
        val notifier = DefaultPlayerEventNotifier(
            textureId = 42L,
            flutterApi = flutterApi,
            scope = testScope,
            minPositionDeltaMs = 500L
        )

        notifier.notifyPosition(positionMs = 1000L, durationMs = 10_000L, bufferedPositionMs = 2000L, force = true)
        notifier.notifyPosition(positionMs = 1010L, durationMs = 10_000L, bufferedPositionMs = 2000L, force = true)
        testScope.advanceUntilIdle()

        assertEquals(2, sentMessages.size)
        assertEquals(listOf(42L, 1000L, 10_000L, 2000L), sentMessages[0].second)
        assertEquals(listOf(42L, 1010L, 10_000L, 2000L), sentMessages[1].second)
    }

    @Test
    fun notifyErrorSendsFormattedErrorToFlutterApi() {
        val (flutterApi, sentMessages) = createRecordingFlutterApi()
        val notifier = DefaultPlayerEventNotifier(
            textureId = 42L,
            flutterApi = flutterApi,
            scope = testScope
        )

        notifier.notifyError("ERROR_CODE_IO_NETWORK_CONNECTION_FAILED", "Connection timeout")
        testScope.advanceUntilIdle()

        assertEquals(1, sentMessages.size)
        assertEquals(
            "dev.flutter.pigeon.banana_player.BananaPlayerFlutterApi.onError",
            sentMessages[0].first
        )
        assertEquals(
            listOf<Any?>(42L, "ERROR_CODE_IO_NETWORK_CONNECTION_FAILED", "Connection timeout"),
            sentMessages[0].second
        )
    }

    @Test
    fun notifySubtitleTextSendsTextToFlutterApi() {
        val (flutterApi, sentMessages) = createRecordingFlutterApi()
        val notifier = DefaultPlayerEventNotifier(
            textureId = 42L,
            flutterApi = flutterApi,
            scope = testScope
        )

        notifier.notifySubtitleText("Hello World")
        testScope.advanceUntilIdle()

        assertEquals(1, sentMessages.size)
        assertEquals(
            "dev.flutter.pigeon.banana_player.BananaPlayerFlutterApi.onSubtitleTextChanged",
            sentMessages[0].first
        )
        assertEquals(listOf<Any?>(42L, "Hello World"), sentMessages[0].second)
    }
}
