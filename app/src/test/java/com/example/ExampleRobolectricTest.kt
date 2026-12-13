package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.ActionResult
import com.example.data.SessionStore
import com.example.data.TapCoinCatalog
import com.example.data.TapCoinDatabase
import com.example.data.TapCoinRepository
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
    private lateinit var db: TapCoinDatabase
    private lateinit var repo: TapCoinRepository

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, TapCoinDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = TapCoinRepository(db.tapCoinDao(), SessionStore(context))
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `read string from context`() {
        val appName = context.getString(R.string.app_name)
        assertEquals("TapCoin", appName)
    }

    @Test
    fun `signup with TC1005 credits both user and referrer 20 coins and generates refer code`() = runTest {
        repo.ensureSeeded()
        val referrerBefore = db.tapCoinDao().getUserByReferCode("TC1005")!!
        val res = repo.signUp("Riya Test", "riya@example.com", "pass123", "TC1005")
        assertTrue(res is ActionResult.Success)

        val newUser = db.tapCoinDao().getUserByEmail("riya@example.com")
        val referrerAfter = db.tapCoinDao().getUserByReferCode("TC1005")!!

        assertNotNull(newUser)
        assertEquals(20, newUser!!.coins)
        assertTrue(newUser.referCode.startsWith("TC"))
        assertEquals(referrerBefore.coins + 20, referrerAfter.coins)
        assertEquals(referrerBefore.totalReferrals + 1, referrerAfter.totalReferrals)
    }

    @Test
    fun `daily reward, ads, spin, tasks, and free reward redeem update local storage`() = runTest {
        repo.signUp("Karan Gamer", "karan@example.com", "secret", "")
        val email = "karan@example.com"

        assertTrue(repo.claimDailyReward(email) is ActionResult.Success)
        assertTrue(repo.watchAdReward(email, "Home Banner Ad") is ActionResult.Success)
        assertTrue(repo.watchAdReward(email, "Rewarded Ad") is ActionResult.Success)
        assertTrue(repo.watchAdReward(email, "Spin Ad", grantBonusSpin = true) is ActionResult.Success)
        assertTrue(repo.watchAdReward(email, "Task Ad") is ActionResult.Success)

        val spinPrep = repo.prepareSpin(email)
        assertEquals(null, spinPrep.error)
        assertTrue(repo.commitSpinWin(email, spinPrep.coinsWon) is ActionResult.Success)

        assertTrue(repo.progressOrCompleteTask(email, "daily_checkin") is ActionResult.Success)
        val user = db.tapCoinDao().getUserByEmail(email)!!
        assertTrue(user.coins >= 25 + 40 + spinPrep.coinsWon + 20)

        val firstReward = TapCoinCatalog.freeRewards.first()
        val redeemRes = repo.redeemFreeReward(email, firstReward)
        assertTrue(redeemRes is ActionResult.Success)

        val top10 = repo.top10Leaderboard.first()
        assertEquals(10, top10.size)
    }
}
