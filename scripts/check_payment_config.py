import os
import paramiko

host = os.environ.get("MECT_VPS_HOST", "200.97.161.128")
client = paramiko.SSHClient()
client.load_system_host_keys()
known_hosts = os.environ.get("MECT_SSH_KNOWN_HOSTS")
if known_hosts:
    client.load_host_keys(known_hosts)
client.set_missing_host_key_policy(paramiko.RejectPolicy())
client.connect(host, username="root", timeout=30)

SAFE_QUERY = (
    "SELECT id, active_provider, cashfree_enabled, sbi_qr_enabled, general_fund_enabled, "
    "(cashfree_app_id IS NOT NULL AND cashfree_app_id <> '') AS cashfree_app_id_present, "
    "(cashfree_secret_key IS NOT NULL AND cashfree_secret_key <> '') AS cashfree_secret_present, "
    "(cashfree_webhook_secret IS NOT NULL AND cashfree_webhook_secret <> '') AS cashfree_webhook_secret_present, "
    "(razorpay_key_id IS NOT NULL AND razorpay_key_id <> '') AS razorpay_key_id_present, "
    "(razorpay_key_secret IS NOT NULL AND razorpay_key_secret <> '') AS razorpay_secret_present "
    "FROM payment_configurations;"
)

stdin, stdout, stderr = client.exec_command(
    f'docker exec mect-postgres-staging psql -U mect_staging_user -d mect_staging_db -c "{SAFE_QUERY}"'
)
print("STAGING PAYMENT_CONFIG (redacted):\n", stdout.read().decode())

stdin, stdout, stderr = client.exec_command(
    f'docker exec mect-postgres psql -U mect_user -d mect_db -c "{SAFE_QUERY}"'
)
print("PROD PAYMENT_CONFIG (redacted):\n", stdout.read().decode())

client.close()
