package io.github.guest01.aldotwidget.data

import io.github.guest01.aldotwidget.data.api.RealTimeResponse
import io.github.guest01.aldotwidget.data.api.UsageItemDto
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import java.time.Instant

/** 제공량과 사용량. 단위는 종류마다 다르다 (데이터 KB, 음성 초, 문자 건). */
@Serializable
data class Quota(val total: Long, val used: Long) {
    val remaining: Long get() = (total - used).coerceAtLeast(0)

    /** 남은 비율 0.0~1.0 */
    val remainingRatio: Float get() = if (total <= 0) 0f else remaining.toFloat() / total
}

/** 화면과 위젯이 그리는 데 필요한 값만 모은 사용량 스냅샷 */
@Serializable
data class UsageSnapshot(
    val phoneMasked: String?,
    val partnerName: String?,
    val planName: String?,
    val periodStart: String?,
    val periodEnd: String?,
    val remainDays: Int?,
    val data: Quota?,
    /**
     * 테더링(데이터 함께쓰기) 한도. 기본 데이터와 따로 관리되는 한도라 data에 더하지 않고 따로 보여 준다.
     * 요금제에 테더링 항목이 없거나 1.1.0 이전에 저장한 값이면 null (화면·위젯에서 그 줄을 그리지 않는다)
     */
    val tethering: Quota? = null,
    val voice: Quota?,
    val sms: Quota?,
    @Serializable(with = InstantAsEpochMillis::class)
    val fetchedAt: Instant,
)

fun RealTimeResponse.toSnapshot(line: Line, fetchedAt: Instant) = UsageSnapshot(
    phoneMasked = line.phoneMasked,
    partnerName = line.partnerName,
    planName = line.planName,
    periodStart = firstDay,
    periodEnd = lastDay,
    remainDays = remainDay,
    data = pureDataItems(useDataList).sumQuota()?.let { if (line.prepaid) it.bytesToKb() else it },
    tethering = tetheringDataItems(useDataList).sumQuota()?.let { if (line.prepaid) it.bytesToKb() else it },
    voice = useVoicList.sumQuota(),
    sms = useSmsList.sumQuota(),
    fetchedAt = fetchedAt,
)

/**
 * 남은 데이터에 더할 항목만 고른다.
 * - "QoS" 항목은 뺀다 (알닷 사이트도 합계에서 뺀다)
 * - 테더링·핫스팟·데이터 함께쓰기 항목은 뺀다. 대개 기본 데이터 안에서 쓸 수 있는 한도라, 더하면 같은 양을 두 번 센다.
 *   응답에 테더링을 가리는 필드가 없어서 이름으로 판단한다 (그 항목들은 tetheringDataItems로 따로 모은다)
 * - 단, 맨 앞(기본 제공) 항목은 이름이 "…(테더링 포함)"처럼 오더라도 빼지 않는다
 */
internal fun pureDataItems(items: List<UsageItemDto>?): List<UsageItemDto> =
    orderedDataItems(items).filterIndexed { index, item -> index == 0 || !item.isTethering() }

/**
 * 테더링(데이터 함께쓰기) 항목만 고른다. 기본 제공 항목(index 0)은 빼고, 이름에 테더링·핫스팟이 들어간 항목을 모은다.
 * 요금제에 이런 항목이 없으면 빈 목록 (테더링 잔량은 null이 되어 화면·위젯에 나오지 않는다).
 */
internal fun tetheringDataItems(items: List<UsageItemDto>?): List<UsageItemDto> =
    orderedDataItems(items).filterIndexed { index, item -> index > 0 && item.isTethering() }

/** 사이트가 늘어놓는 순서대로. QoS 항목은 남은 데이터에도 테더링에도 넣지 않는다 (알닷 사이트도 합계에서 뺀다) */
private fun orderedDataItems(items: List<UsageItemDto>?): List<UsageItemDto> =
    items.orEmpty()
        .filterNot { it.normalizedName() == "qos" }
        .sortedBy { it.order ?: Int.MAX_VALUE }

private val TETHERING_WORDS = listOf("테더링", "핫스팟", "함께쓰기")

private fun UsageItemDto.isTethering() = TETHERING_WORDS.any { it in normalizedName() }

private fun UsageItemDto.normalizedName() = itemName.orEmpty().filterNot { it.isWhitespace() }.lowercase()

/** 선불 회선은 데이터 값을 KB가 아니라 바이트로 보낸다 (알닷 사이트도 선불이면 1024를 곱하지 않는다) */
private fun Quota.bytesToKb() = Quota(total = total / 1024, used = used / 1024)

/**
 * 한 종류 안에 항목이 여러 개일 수 있다 (기본 제공 + 이월/추가 데이터 등). 숫자로 읽히는 항목만 합산한다.
 * 읽을 수 있는 항목이 하나도 없으면 null (화면에서 "정보 없음"으로 표시).
 */
private fun List<UsageItemDto>?.sumQuota(): Quota? {
    val parsed = this.orEmpty().mapNotNull { item ->
        val total = item.alloValue?.trim()?.toLongOrNull() ?: return@mapNotNull null
        val used = item.useValue?.trim()?.toLongOrNull() ?: 0L
        total to used
    }
    if (parsed.isEmpty()) return null
    return Quota(total = parsed.sumOf { it.first }, used = parsed.sumOf { it.second })
}

/** Instant를 JSON에 숫자(epoch 밀리초)로 저장한다. kotlinx.serialization은 java.time 타입을 기본 지원하지 않는다. */
object InstantAsEpochMillis : KSerializer<Instant> {
    override val descriptor = PrimitiveSerialDescriptor("InstantAsEpochMillis", PrimitiveKind.LONG)
    override fun serialize(encoder: Encoder, value: Instant) = encoder.encodeLong(value.toEpochMilli())
    override fun deserialize(decoder: Decoder): Instant = Instant.ofEpochMilli(decoder.decodeLong())
}
