package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class DatingViewModel(private val repository: DatingRepository) : ViewModel() {

    // Self Profile flow
    val localProfile: StateFlow<LocalUserProfile?> = repository.localProfile
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    // Swipable profiles flow
    val discoveryProfiles: StateFlow<List<DiscoveryProfile>> = repository.unswipedProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Matched profiles flow
    val matchedProfiles: StateFlow<List<DiscoveryProfile>> = repository.matchedProfiles
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Navigation and chat state
    private val _selectedTab = MutableStateFlow("discovery") // discovery, chat, profile, console
    val selectedTab: StateFlow<String> = _selectedTab.asStateFlow()

    private val _activeChatPartner = MutableStateFlow<DiscoveryProfile?>(null)
    val activeChatPartner: StateFlow<DiscoveryProfile?> = _activeChatPartner.asStateFlow()

    // Chats messages flow
    val activeChatMessages: StateFlow<List<ChatMessage>> = _activeChatPartner
        .flatMapLatest { partner ->
            if (partner != null) {
                repository.getChatsWithPartner(partner.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Verification Flow States
    private val _poseInstruction = MutableStateFlow("Tilt your head to the right and smile")
    val poseInstruction: StateFlow<String> = _poseInstruction.asStateFlow()

    private val _isVerifyingSelfie = MutableStateFlow(false)
    val isVerifyingSelfie: StateFlow<Boolean> = _isVerifyingSelfie.asStateFlow()

    private val _isScanningID = MutableStateFlow(false)
    val isScanningID: StateFlow<Boolean> = _isScanningID.asStateFlow()

    private val _isAuditingBio = MutableStateFlow(false)
    val isAuditingBio: StateFlow<Boolean> = _isAuditingBio.asStateFlow()

    private val _selfieResult = MutableStateFlow<SelfieVerificationResult?>(null)
    val selfieResult: StateFlow<SelfieVerificationResult?> = _selfieResult.asStateFlow()

    private val _idResult = MutableStateFlow<String?>(null)
    val idResult: StateFlow<String?> = _idResult.asStateFlow()

    private val _bioResult = MutableStateFlow<BioAuditResult?>(null)
    val bioResult: StateFlow<BioAuditResult?> = _bioResult.asStateFlow()

    init {
        viewModelScope.launch {
            // Seed defaults and load or insert self user profile
            repository.seedDefaultProfilesIfEmpty()
            repository.localProfile.firstOrNull()?.let {
                if (it == null) {
                    repository.saveLocalProfile(
                        LocalUserProfile(
                            name = "Alex Mercer",
                            age = 24,
                            bio = "Love outdoors and digital art. Curious about verified dating!"
                        )
                    )
                }
            } ?: repository.saveLocalProfile(
                LocalUserProfile(
                    name = "Alex Mercer",
                    age = 24,
                    bio = "Love outdoors and digital art. Curious about verified dating!"
                )
            )
        }
    }

    fun selectTab(tab: String) {
        _selectedTab.value = tab
        if (tab != "chat") {
            _activeChatPartner.value = null
        }
    }

    fun openChat(partner: DiscoveryProfile) {
        _activeChatPartner.value = partner
        _selectedTab.value = "chat"
    }

    fun closeChat() {
        _activeChatPartner.value = null
    }

    fun generateRandomPose() {
        val poses = listOf(
            "Wink with your left eye and smile",
            "Tilt your head left and give a peace sign ✌️",
            "Hold up 3 fingers and look at the camera",
            "Tilt your head right and look surprised 😲",
            "Give a friendly thumbs up near your cheek 👍"
        )
        _poseInstruction.value = poses.random()
    }

    // Capture user selfie check
    fun executeSelfieCheck(selfieBase64: String?) {
        viewModelScope.launch {
            _isVerifyingSelfie.value = true
            _selfieResult.value = null
            
            // Simulate camera shutter/scan buffer
            delay(2500)
            
            val result = GeminiService.verifySelfiePose(_poseInstruction.value, selfieBase64)
            _selfieResult.value = result
            
            if (result.isMatching) {
                val current = localProfile.value ?: LocalUserProfile()
                repository.saveLocalProfile(
                    current.copy(
                        selfieVerified = true,
                        selfiePoseChecked = _poseInstruction.value
                    )
                )
            }
            _isVerifyingSelfie.value = false
        }
    }

    // Scan ID check
    fun executeIDCheck(docType: String, idBase64: String?) {
        viewModelScope.launch {
            _isScanningID.value = true
            _idResult.value = null
            
            // Simulate document scanning laser and character recognition
            delay(3000)
            
            val result = GeminiService.verifyID(docType, idBase64)
            _idResult.value = result.feedback
            
            if (result.isValid) {
                val current = localProfile.value ?: LocalUserProfile()
                repository.saveLocalProfile(
                    current.copy(
                        idVerified = true,
                        idDocType = docType
                    )
                )
            }
            _isScanningID.value = false
        }
    }

    // Trigger AI Bio Audit
    fun executeBioAudit(name: String, age: Int, bioText: String) {
        viewModelScope.launch {
            _isAuditingBio.value = true
            _bioResult.value = null

            // Delay for realistic processing
            delay(2000)

            val audit = GeminiService.auditBio(name, age, bioText)
            _bioResult.value = audit

            val current = localProfile.value ?: LocalUserProfile()
            repository.saveLocalProfile(
                current.copy(
                    name = name,
                    age = age,
                    bio = bioText,
                    bioVerified = audit.isApproved,
                    bioTrustRating = audit.trustRating,
                    registrationCompleted = true
                )
            )
            _isAuditingBio.value = false
        }
    }

    fun swipe(profile: DiscoveryProfile, liked: Boolean) {
        viewModelScope.launch {
            repository.swipeProfile(profile, liked)
        }
    }

    fun sendChatMessage(text: String) {
        val partner = _activeChatPartner.value ?: return
        if (text.isBlank()) return

        viewModelScope.launch {
            // Save user message
            repository.sendMessage(
                senderId = "self",
                receiverId = partner.id,
                text = text
            )

            // Auto-reply delay (simulate typing)
            delay(2000)

            // Generate verified response
            val reply = repository.generateAutomaticResponse(partner.id, partner.name, text)
            repository.sendMessage(
                senderId = partner.id,
                receiverId = "self",
                text = reply
            )
        }
    }

    fun resetSelfVerification() {
        viewModelScope.launch {
            val current = localProfile.value ?: LocalUserProfile()
            repository.saveLocalProfile(
                current.copy(
                    selfieVerified = false,
                    idVerified = false,
                    bioVerified = false,
                    bioTrustRating = 0,
                    selfiePoseChecked = "",
                    idDocType = ""
                )
            )
            _selfieResult.value = null
            _idResult.value = null
            _bioResult.value = null
        }
    }

    fun activatePremium() {
        viewModelScope.launch {
            val current = localProfile.value ?: LocalUserProfile()
            repository.saveLocalProfile(
                current.copy(
                    premiumActive = true
                )
            )
        }
    }

    fun deactivatePremium() {
        viewModelScope.launch {
            val current = localProfile.value ?: LocalUserProfile()
            repository.saveLocalProfile(
                current.copy(
                    premiumActive = false
                )
            )
        }
    }
}

class DatingViewModelFactory(private val repository: DatingRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DatingViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DatingViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
