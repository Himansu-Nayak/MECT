package db.migration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.sql.Connection;
import java.sql.Statement;

public class V24__CollectionHardeningAndImmutability extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        Connection conn = context.getConnection();
        String dbProduct = conn.getMetaData().getDatabaseProductName();
        boolean isPostgres = dbProduct != null && dbProduct.toLowerCase().contains("postgresql");

        try (Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE SEQUENCE IF NOT EXISTS staff_code_seq START WITH 1 INCREMENT BY 1");
            stmt.execute("CREATE SEQUENCE IF NOT EXISTS project_code_seq START WITH 1 INCREMENT BY 1");

            if (isPostgres) {
                stmt.execute("CREATE UNIQUE INDEX IF NOT EXISTS uq_staff_qr_one_active_per_staff " +
                        "ON staff_qr_identities(staff_id) WHERE active = TRUE");
            }

            stmt.execute("ALTER TABLE cash_handover_items DROP CONSTRAINT IF EXISTS cash_handover_items_handover_id_fkey");
            stmt.execute("ALTER TABLE cash_handover_items ADD CONSTRAINT fk_cash_handover_items_handover " +
                    "FOREIGN KEY (handover_id) REFERENCES cash_handovers(id) ON DELETE RESTRICT");

            stmt.execute("ALTER TABLE financial_ledger_entries DROP CONSTRAINT IF EXISTS financial_ledger_entries_donation_id_fkey");
            stmt.execute("ALTER TABLE financial_ledger_entries ADD CONSTRAINT fk_ledger_donation " +
                    "FOREIGN KEY (donation_id) REFERENCES donations(id) ON DELETE RESTRICT");
        }
    }
}
