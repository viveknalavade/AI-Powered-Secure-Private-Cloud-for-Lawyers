package com.securelawyercloud.util;

import com.securelawyercloud.entity.*;
import org.hibernate.engine.spi.SharedSessionContractImplementor;
import org.hibernate.generator.BeforeExecutionGenerator;
import org.hibernate.generator.EventType;
import java.util.EnumSet;
import java.util.Locale;

/** Counter allocation and entity insertion share the SAME database transaction.
 * Row locks work across threads and application instances. Rolled-back allocations
 * can be reused; committed IDs are never reused, even after an entity is deleted.
 */
public class PrefixedIdGenerator implements BeforeExecutionGenerator {
    @Override
    public EnumSet<EventType> getEventTypes() {
        return EnumSet.of(EventType.INSERT);
    }

    @Override
    public Object generate(SharedSessionContractImplementor session, Object owner,
                           Object currentValue, EventType eventType) {
        if (!session.isTransactionInProgress()) {
            throw new IllegalStateException("ID allocation requires a database transaction");
        }
        String prefix;
        int width;
        if (owner instanceof User) { prefix = "UI_"; width = 3; }
        else if (owner instanceof Client) { prefix = "CI_"; width = 3; }
        else if (owner instanceof Lawyer) { prefix = "LI_"; width = 2; }
        else if (owner instanceof Admin) { prefix = "AI_"; width = 2; }
        else if (owner instanceof LawyerReview) { prefix = "RI_"; width = 3; }
        else if (owner instanceof LegalCase) { prefix = "CA_"; width = 3; }
        else if (owner instanceof CaseDocument) { prefix = "DI_"; width = 3; }
        else if (owner instanceof CaseSummary) { prefix = "CSI_"; width = 3; }
        else if (owner instanceof CaseHistory) { prefix = "CHI_"; width = 3; }
        else if (owner instanceof Meeting) { prefix = "MI_"; width = 3; }
        else if (owner instanceof Notification) { prefix = "NI_"; width = 3; }
        else if (owner instanceof AdminActivity) { prefix = "ADI_"; width = 3; }
        else { throw new IllegalArgumentException("No ID sequence configured for this entity"); }

        return session.doReturningWork(connection -> {
            long next;
            try (var statement = connection.prepareStatement(
                    "SELECT next_value FROM id_sequences WHERE prefix = ? FOR UPDATE")) {
                statement.setString(1, prefix);
                try (var rows = statement.executeQuery()) {
                    if (!rows.next()) { throw new IllegalStateException("Required ID sequence is missing"); }
                    next = rows.getLong(1);
                }
            }
            if (next < 1 || Long.toString(next).length() + prefix.length() > 12) {
                throw new IllegalStateException("ID sequence is exhausted or invalid");
            }
            try (var statement = connection.prepareStatement(
                    "UPDATE id_sequences SET next_value = ? WHERE prefix = ?")) {
                statement.setLong(1, next + 1);
                statement.setString(2, prefix);
                if (statement.executeUpdate() != 1) {
                    throw new IllegalStateException("ID sequence could not be updated");
                }
            }
            return prefix + String.format(Locale.ROOT, "%0" + width + "d", next);
        });
    }
}
