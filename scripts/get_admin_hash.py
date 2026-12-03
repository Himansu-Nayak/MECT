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

stdin, stdout, stderr = client.exec_command(
    'docker exec mect-postgres psql -U mect_user -d mect_db -t -c '
    '"SELECT (password_hash IS NOT NULL AND length(password_hash) > 0) FROM admin_users WHERE id=1;"'
)
present = stdout.read().decode().strip().lower() == "t"
print(f"PROD_ADMIN_HASH_PRESENT={str(present).lower()}")

client.close()
