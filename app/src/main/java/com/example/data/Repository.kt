package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull
import kotlin.random.Random

class DatingRepository(private val dao: DatingDao) {

    val localProfile: Flow<LocalUserProfile?> = dao.getLocalProfile()
    val unswipedProfiles: Flow<List<DiscoveryProfile>> = dao.getUnswipedProfiles()
    val matchedProfiles: Flow<List<DiscoveryProfile>> = dao.getMatchedProfiles()

    suspend fun saveLocalProfile(profile: LocalUserProfile) {
        dao.insertLocalProfile(profile)
    }

    suspend fun getChatsWithPartner(partnerId: String): Flow<List<ChatMessage>> {
        return dao.getChatsWithPartner("self", partnerId)
    }

    suspend fun sendMessage(senderId: String, receiverId: String, text: String, isSystem: Boolean = false, warningLevel: String = "None") {
        val msg = ChatMessage(
            senderId = senderId,
            receiverId = receiverId,
            text = text,
            isSystemMessage = isSystem,
            warningLevel = warningLevel
        )
        dao.insertMessage(msg)
    }

    suspend fun swipeProfile(profile: DiscoveryProfile, liked: Boolean): Boolean {
        // If liked, let's simulate a match (e.g., 75% chance)
        val matched = liked && (Random.nextDouble() < 0.75)
        val updated = profile.copy(swiped = true, liked = liked, matched = matched)
        dao.updateDiscoveryProfile(updated)

        if (matched) {
            // Insert a system-guided matching message
            sendMessage(
                senderId = "system",
                receiverId = profile.id,
                text = "🛡️ You matched in VeriDate Safe Space! Both of you have completed 100% biometric and ID scanning checks. Your connection is fully protected.",
                isSystem = true,
                warningLevel = "Safe"
            )
            // Insert initial greeting from the matched user
            sendMessage(
                senderId = profile.id,
                receiverId = "self",
                text = "Hey! I saw you are also fully verified. It's so refreshing to know I am chatting with a real person. How is your day going? 😊"
            )
        }
        return matched
    }

    suspend fun generateAutomaticResponse(partnerId: String, partnerName: String, userMessage: String): String {
        // Simple response simulation tailored to the verification theme
        val responseText = when {
            userMessage.contains("hi", ignoreCase = true) || userMessage.contains("hello", ignoreCase = true) -> {
                "Hi there! Glad we connected here. It's awesome that VeriDate requires live facial checks. Makes me feel so much safer!"
            }
            userMessage.contains("verify", ignoreCase = true) || userMessage.contains("safe", ignoreCase = true) -> {
                "Honestly, I love the verification. I got catfished once on other apps, so the 3-step live scan is the only reason I am here."
            }
            userMessage.contains("meet", ignoreCase = true) || userMessage.contains("date", ignoreCase = true) -> {
                "I'd love to meet up sometime soon in a public spot! Since we are both fully ID-verified, I feel completely comfortable with it."
            }
            userMessage.contains("what do you do", ignoreCase = true) || userMessage.contains("job", ignoreCase = true) || userMessage.contains("work", ignoreCase = true) -> {
                "I was talking about that in my AI bio audit too! I work in my field because I love it, what about you?"
            }
            else -> {
                "That's so interesting! I really appreciate chatting with someone verified. What kind of things do you usually look for on here?"
            }
        }
        return responseText
    }

    suspend fun seedDefaultProfilesIfEmpty() {
        if (dao.getProfilesCount() == 0) {
            val defaults = listOf(
                DiscoveryProfile(
                    id = "clara_25",
                    name = "Clara",
                    age = 25,
                    bio = "Pianist and matcha tea lover. Music is my passion. Looking for an authentic connection. Yes, my 100% verified shield is real!",
                    imageResName = "img_profile_female_1",
                    selfieVerified = true,
                    idVerified = true,
                    bioVerified = true,
                    selfieMatchPct = 99.4,
                    idMatchPct = 100.0,
                    bioScanStatus = "AI Approved (Bot Free)",
                    distanceKm = 3,
                    matched = false,
                    swiped = false,
                    liked = false
                ),
                DiscoveryProfile(
                    id = "ethan_27",
                    name = "Ethan",
                    age = 27,
                    bio = "Architect and rock climber. I build structures that last and look for connections built on absolute trust. Let's grab some coffee!",
                    imageResName = "img_profile_male_1",
                    selfieVerified = true,
                    idVerified = true,
                    bioVerified = true,
                    selfieMatchPct = 98.7,
                    idMatchPct = 99.6,
                    bioScanStatus = "AI Approved (Clean)",
                    distanceKm = 5,
                    matched = false,
                    swiped = false,
                    liked = false
                ),
                DiscoveryProfile(
                    id = "sophia_24",
                    name = "Sophia",
                    age = 24,
                    bio = "UX designer and plant parent. I appreciate good interface designs and honest conversations. Fully scanned and ready for real conversations.",
                    imageResName = "img_profile_female_1",
                    selfieVerified = true,
                    idVerified = true,
                    bioVerified = true,
                    selfieMatchPct = 99.1,
                    idMatchPct = 98.8,
                    bioScanStatus = "AI Approved (Real)",
                    distanceKm = 9,
                    matched = false,
                    swiped = false,
                    liked = false
                ),
                DiscoveryProfile(
                    id = "marcus_29",
                    name = "Marcus",
                    age = 29,
                    bio = "Chef and travel vlogger. Seeking my co-pilot for street food adventures. Trust is key, which is why I did the full live-pose scan!",
                    imageResName = "img_profile_male_1",
                    selfieVerified = true,
                    idVerified = true,
                    bioVerified = true,
                    selfieMatchPct = 98.2,
                    idMatchPct = 99.3,
                    bioScanStatus = "AI Approved (Clean)",
                    distanceKm = 14,
                    matched = false,
                    swiped = false,
                    liked = false
                )
            )
            dao.insertDiscoveryProfiles(defaults)
        }
    }
}
