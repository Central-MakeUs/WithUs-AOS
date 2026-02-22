package org.withus.app.model

import com.google.gson.annotations.SerializedName

data class ArchiveResponse(
    val archiveList: List<ArchiveDateGroup>,
    val hasNext: Boolean,
    val nextCursor: String?
)

data class ArchiveDateGroup(
    val date: String, // "2026-01-28"
    val imageInfoList: List<UserAnswerInfo>,
)

// 2. 캘린더 월별 조회 모델
data class CalendarResponse(
    val year: Int,
    val month: Int,
    val days: List<CalendarDayInfo>
)

data class CalendarDayInfo(
    val date: String,
    val meImageThumbnailUrl: String?,
    val partnerImageThumbnailUrl: String?
)

data class QuestionArchiveResponse(
    val questionList: List<ArchiveQuestionItem>,
    val hasNext: Boolean,
    val nextCursor: String?
)

data class ArchiveQuestionItem(
    val coupleQuestionId: Long,
    val questionNumber: Long,
    val questionContent: String
)


data class QuestionDetailResponse(
    val coupleQuestionId: Long,
    val date: String,
    val questionNumber: Long,
    val questionContent: String,
    val myInfo: UserArchiveInfo?,
    val partnerInfo: UserArchiveInfo?,

    @SerializedName("archiveType")
    private val rawArchiveType: String? = null
) {
    // 2. 외부에서 접근할 때는 null이 아님을 보장
    val archiveType: String
        get() = rawArchiveType ?: "QUESTION" // 서버값이 null이면 "QUESTION" 반환
}

// 상세 페이지용 아이템 모델 (명세서의 "selected" 반영)
data class ArchiveDetailItem(
    val archiveType: String,
    val id: Long,
    val question: String?,
    val myInfo: UserArchiveInfo?,
    val partnerInfo: UserArchiveInfo?,
    val selected: Boolean,
)

data class UserArchiveInfo(
    val userId: Long,
    val name: String,
    val profileThumbnailImageUrl: String,
    val answerImageUrl: String?,
    val answeredAt: String?
)

data class ArchiveDetailResponse(
    val date: String,
    val archiveInfoList: List<ArchiveDetailItem>
)

data class ArchiveListResponse(
    val archiveList: List<ArchiveGroupItem>,
    val hasNext: Boolean,
    val nextCursor: String?
)

data class ArchiveGroupItem(
    val date: String,
    val imageInfoList: List<ArchiveUserAnswerInfo> // 여기에 실제 이미지 URL들이 들어있음
)

data class ArchiveUserAnswerInfo(
    val archiveType: String,
    val id: Long,
    val myImageUrl: String?,      // 로그상의 키값
    val partnerImageUrl: String?  // 로그상의 키값
)

// 단일 항목 및 Bulk 리스트 내부에서 사용할 아이템 모델
data class ArchiveItemRequest(
    val archiveType: String,
    val id: Long,
    val date: String
)

// 전체 삭제 요청 객체
data class BulkDeleteRequest(
    val items: List<ArchiveItemRequest>
)

// 전체 삭제 응답 객체
data class BulkDeleteResponse(
    val items: List<ArchiveItemRequest>
)
