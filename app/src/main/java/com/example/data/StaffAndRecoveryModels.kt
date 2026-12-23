package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class PanelStaffMember(
    @DocumentId val userId: String = "",
    val email: String = "",
    val displayName: String = "",
    val username: String = "",
    val role: String = "STAFF_SUPPORT", // Strictly limited: inquiries + verify + analytics ONLY
    val canViewInquiries: Boolean = true,
    val canViewAnalytics: Boolean = true,
    val active: Boolean = true,
    val invitedBy: String = "",
    val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AccountRecoveryInquiry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userEmail: String = "",
    val displayName: String = "",
    val username: String = "",
    val inquiryType: String = "LOGIN_PROBLEM", // LOGIN_PROBLEM | DEACTIVATE | DELETE_REQUEST | REACTIVATE_REQUEST
    val details: String = "",
    val verificationProofNote: String = "",
    val status: String = "OPEN", // OPEN | IN_REVIEW | VERIFIED_FOR_FOUNDER | RESTORED | CLOSED
    val staffReply: String = "",
    val handledByStaffName: String = "",
    val founderNote: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
)

fun isInquiryEscalatedToFounder(inquiry: AccountRecoveryInquiry): Boolean =
    inquiry.status == "VERIFIED_FOR_FOUNDER" ||
        inquiry.inquiryType == "REACTIVATE_REQUEST" ||
        inquiry.inquiryType == "DELETE_REQUEST"
