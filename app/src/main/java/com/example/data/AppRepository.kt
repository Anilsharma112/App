package com.example.data

import kotlinx.coroutines.flow.Flow

class AppRepository(private val appDao: AppDao) {
    val userProfile: Flow<UserProfile?> = appDao.getUserProfile()
    val allTransactions: Flow<List<TransactionRecord>> = appDao.getAllTransactions()
    val leaderboardPlayers: Flow<List<LeaderboardPlayer>> = appDao.getLeaderboard()
    val referrals: Flow<List<ReferralRecord>> = appDao.getAllReferrals()

    suspend fun getProfileDirect(): UserProfile? = appDao.getUserProfileDirect()

    suspend fun saveProfile(profile: UserProfile) {
        appDao.insertOrUpdateProfile(profile)
    }

    suspend fun insertTransaction(transaction: TransactionRecord) {
        appDao.insertTransaction(transaction)
    }

    suspend fun saveLeaderboardPlayers(players: List<LeaderboardPlayer>) {
        appDao.insertLeaderboardPlayers(players)
    }

    suspend fun insertReferral(referral: ReferralRecord) {
        appDao.insertReferral(referral)
    }
}
