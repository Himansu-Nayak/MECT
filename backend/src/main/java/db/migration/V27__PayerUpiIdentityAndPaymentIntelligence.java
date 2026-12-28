package db.migration;

import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

import java.sql.Connection;
import java.sql.Statement;

public class V27__PayerUpiIdentityAndPaymentIntelligence extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        Connection conn = context.getConnection();
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE payments ADD COLUMN IF NOT EXISTS payer_upi_id VARCHAR(120)");
            stmt.execute("ALTER TABLE payments ADD COLUMN IF NOT EXISTS payment_method_type VARCHAR(60)");
            stmt.execute("ALTER TABLE payments ADD COLUMN IF NOT EXISTS upi_channel VARCHAR(40)");
            stmt.execute("ALTER TABLE payments ADD COLUMN IF NOT EXISTS gateway_payment_time TIMESTAMP WITH TIME ZONE");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_payments_payer_upi_id ON payments(payer_upi_id)");
        }
    }
}
