package io.github.danielyatacoblas.fortin.core.data.db

import io.github.danielyatacoblas.fortin.core.model.AiEngine
import io.github.danielyatacoblas.fortin.core.model.AiRun
import io.github.danielyatacoblas.fortin.core.model.AiTask
import io.github.danielyatacoblas.fortin.core.model.AuditEvent
import io.github.danielyatacoblas.fortin.core.model.AuditType
import io.github.danielyatacoblas.fortin.core.model.AuthMethod
import io.github.danielyatacoblas.fortin.core.model.Budget
import io.github.danielyatacoblas.fortin.core.model.CategorizedBy
import io.github.danielyatacoblas.fortin.core.model.Category
import io.github.danielyatacoblas.fortin.core.model.KeySecurityLevel
import io.github.danielyatacoblas.fortin.core.model.MerchantRule
import io.github.danielyatacoblas.fortin.core.model.Money
import io.github.danielyatacoblas.fortin.core.model.MonthlySummary
import io.github.danielyatacoblas.fortin.core.model.SummaryEngine
import io.github.danielyatacoblas.fortin.core.model.Transaction
import io.github.danielyatacoblas.fortin.core.model.TransactionSource
import java.time.Instant
import java.time.YearMonth

internal fun TransactionEntity.toModel() = Transaction(
    id = id,
    accountId = accountId,
    amount = Money(amountMinor, currency),
    occurredAt = Instant.ofEpochMilli(occurredAt),
    merchant = merchant,
    note = note,
    categoryId = categoryId,
    source = enumValueOrDefault(source, TransactionSource.MANUAL),
    categorizedBy = enumValueOrDefault(categorizedBy, CategorizedBy.USER),
    confidence = confidence,
)

internal fun Transaction.toEntity() = TransactionEntity(
    id = id,
    accountId = accountId,
    amountMinor = amount.minor,
    currency = amount.currency,
    occurredAt = occurredAt.toEpochMilli(),
    merchant = merchant,
    note = note,
    categoryId = categoryId,
    source = source.name,
    categorizedBy = categorizedBy.name,
    confidence = confidence,
)

internal fun Category.toEntity() = CategoryEntity(id, name, icon, color, isSystem)

internal fun MerchantRuleEntity.toModel() = MerchantRule(id, pattern, categoryId, hits, learnedFromUser)

internal fun MerchantRule.toEntity() = MerchantRuleEntity(id, pattern, categoryId, hits, learnedFromUser)

internal fun BudgetEntity.toModel() = Budget(id, categoryId, YearMonth.parse(month), Money(limitMinor, currency))

internal fun Budget.toEntity() = BudgetEntity(id, categoryId, month.toString(), limit.minor, limit.currency)

internal fun MonthlySummaryEntity.toModel() = MonthlySummary(
    month = YearMonth.parse(month),
    text = text,
    generatedBy = enumValueOrDefault(generatedBy, SummaryEngine.TEMPLATE),
    latencyMs = latencyMs,
    createdAt = Instant.ofEpochMilli(createdAt),
)

internal fun MonthlySummary.toEntity() = MonthlySummaryEntity(
    month.toString(),
    text,
    generatedBy.name,
    latencyMs,
    createdAt.toEpochMilli(),
)

internal fun AuditEventEntity.toModel() = AuditEvent(
    id = id,
    type = enumValueOrDefault(type, AuditType.VAULT_UNLOCKED),
    at = Instant.ofEpochMilli(at),
    authMethod = enumValueOrDefault(authMethod, AuthMethod.UNKNOWN),
    keySecurityLevel = enumValueOrDefault(keySecurityLevel, KeySecurityLevel.UNKNOWN),
    signature = signature,
    signedPayload = signedPayload,
)

internal fun AuditEvent.toEntity() = AuditEventEntity(
    id = id,
    type = type.name,
    at = at.toEpochMilli(),
    authMethod = authMethod.name,
    keySecurityLevel = keySecurityLevel.name,
    signature = signature,
    signedPayload = signedPayload,
)

internal fun AiRunEntity.toModel() = AiRun(
    id = id,
    task = enumValueOrDefault(task, AiTask.CATEGORIZE),
    engine = enumValueOrDefault(engine, AiEngine.RULES),
    latencyMs = latencyMs,
    inputTokensApprox = inputTokensApprox,
    accepted = accepted,
    at = Instant.ofEpochMilli(at),
)

internal fun AiRun.toEntity() = AiRunEntity(
    id,
    task.name,
    engine.name,
    latencyMs,
    inputTokensApprox,
    accepted,
    at.toEpochMilli(),
)

internal inline fun <reified E : Enum<E>> enumValueOrDefault(name: String, default: E): E =
    enumValues<E>().firstOrNull { it.name == name } ?: default
