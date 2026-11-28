import paramiko

ssh = paramiko.SSHClient()
ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
ssh.connect('200.97.161.128', username='root')

def run_cmd(cmd):
    stdin, stdout, stderr = ssh.exec_command(cmd)
    return stdout.read().decode('utf-8', errors='replace').strip()

print('=== 1. VPS Running Docker Containers ===')
print(run_cmd("docker ps --format 'table {{.Names}}\t{{.Image}}\t{{.Status}}\t{{.CreatedAt}}\t{{.Ports}}'"))

print('\n=== 2. VPS Git Provenance in /opt/mect-staging ===')
print('Branch:', run_cmd('cd /opt/mect-staging && git branch --show-current'))
print('Commit SHA:', run_cmd('cd /opt/mect-staging && git rev-parse HEAD'))
print('Log -3:', run_cmd('cd /opt/mect-staging && git log -3 --oneline'))
print('Git status:', run_cmd('cd /opt/mect-staging && git status --short'))

print('\n=== 3. Docker Images and Tags on VPS ===')
print(run_cmd("docker images --format 'table {{.Repository}}\t{{.Tag}}\t{{.ID}}\t{{.CreatedAt}}\t{{.Size}}' | head -n 20"))

print('\n=== 4. Backups in /opt/mect/backups ===')
print(run_cmd('ls -lh /opt/mect/backups'))

print('\n=== 5. Frontend Container Inspect ===')
print(run_cmd("docker inspect mect-frontend --format 'Image: {{.Image}} Created: {{.Created}} State: {{.State.Status}} RestartCount: {{.RestartCount}}'"))

print('\n=== 6. Backend Container Inspect ===')
print(run_cmd("docker inspect mect-backend --format 'Image: {{.Image}} Created: {{.Created}} State: {{.State.Status}} RestartCount: {{.RestartCount}}'"))

print('\n=== 7. Frontend Environment Variables (Filtered/Non-secret) ===')
env_lines = run_cmd("docker inspect mect-frontend --format '{{json .Config.Env}}'")
import json
try:
    envs = json.loads(env_lines)
    for e in envs:
        k = e.split('=')[0]
        if any(secret in k.lower() for secret in ['secret', 'key', 'pass', 'token']):
            print(f"{k}=[REDACTED]")
        else:
            print(e)
except Exception as ex:
    print('Could not parse env:', ex)

ssh.close()
