package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.DatabaseSeeder
import com.example.data.local.JsonCodec
import com.example.data.local.MessageStatus
import com.example.data.local.MessageType
import com.example.data.local.PreferencesManager
import com.example.data.local.RasaDatabase
import com.example.data.repository.AuthRepository
import com.example.data.repository.LoginOutcome
import com.example.data.repository.MessengerRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    private lateinit var context: Context
    private lateinit var db: RasaDatabase
    private lateinit var prefs: PreferencesManager
    private lateinit var authRepo: AuthRepository
    private lateinit var msgRepo: MessengerRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, RasaDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        prefs = PreferencesManager(context)
        authRepo = AuthRepository(db, prefs)
        msgRepo = MessengerRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun appName_isRasa() {
        assertEquals("رسا", context.getString(R.string.app_name))
    }

    @Test
    fun signUp_login_and_messaging_workEndToEnd() = runTest {
        DatabaseSeeder.seedIfEmpty(db)

        val prep = authRepo.prepareSignUp(
            fullName = "نیما رضایی",
            rawUsername = "nima_r",
            email = "nima@rasa.ir",
            phone = null,
            password = "secret123",
            confirmPassword = "secret123"
        )
        assertTrue(prep.isSuccess)
        val pending = prep.getOrThrow()

        val completed = authRepo.completeSignUp(pending, pending.verificationCode)
        assertTrue(completed.isSuccess)
        val nima = completed.getOrThrow()

        val loginResult = authRepo.login("nima_r", "secret123", rememberMe = true)
        assertTrue(loginResult is LoginOutcome.Success)

        val ali = db.userDao().getUserByUsername("ali_karimi")
        assertNotNull(ali)
        val chat = msgRepo.getOrCreatePrivateChat(nima.id, ali!!)

        // Offline queued message -> reconnect flush
        val queued = msgRepo.sendMessage(
            chatId = chat.id,
            sender = nima,
            text = "سلام علی، تست صف آفلاین",
            isOffline = true
        )
        assertEquals(MessageStatus.QUEUED.id, queued.status)

        val flushed = msgRepo.flushQueuedAndScheduledMessages(isOnline = true)
        assertTrue(flushed >= 1)
        val updatedMsg = db.messageDao().getMessageById(queued.id)
        assertEquals(MessageStatus.DELIVERED.id, updatedMsg?.status)

        // Reactions & Poll
        msgRepo.toggleReaction(updatedMsg!!, "🔥", nima.id)
        val reacted = db.messageDao().getMessageById(updatedMsg.id)!!
        assertEquals(listOf(nima.id), JsonCodec.parseReactions(reacted.reactionsJson)["🔥"])

        val poll = msgRepo.sendMessage(
            chatId = chat.id,
            sender = nima,
            text = "کدام زمان مناسب است؟",
            type = MessageType.POLL,
            pollQuestion = "کدام زمان مناسب است؟",
            pollOptions = listOf("صبح", "عصر"),
            isOffline = false
        )
        msgRepo.votePoll(poll, "opt_1", nima.id)
        val votedPoll = db.messageDao().getMessageById(poll.id)!!
        val opts = JsonCodec.parsePollOptions(votedPoll.pollOptionsJson)
        assertEquals(listOf(nima.id), opts.first().voterIds)

        // Friend request & accept
        msgRepo.sendFriendRequest(nima.id, ali.id)
        val relations = msgRepo.observeContactRelations(nima.id).first()
        assertEquals(1, relations.size)
    }
}
