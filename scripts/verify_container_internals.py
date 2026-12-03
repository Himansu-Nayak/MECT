import paramiko

ssh = paramiko.SSHClient()
ssh.set_missing_host_key_policy(paramiko.AutoAddPolicy())
ssh.connect('200.97.161.128', username='root')

def run_cmd(cmd):
    stdin, stdout, stderr = ssh.exec_command(cmd)
    return stdout.read().decode('utf-8', errors='replace').strip()

print('=== 1. Checking compiled page in mect-frontend ===')
cmd1 = 'docker exec mect-frontend grep -o "A Journey Built on Compassion" .next/server/app/page.html || true'
print('Story title in compiled app:', run_cmd(cmd1))

cmd2 = 'docker exec mect-frontend grep -o "Clause XVI Guarantee" .next/server/app/page.html || echo NOT_FOUND'
print('Clause XVI Guarantee in compiled app:', run_cmd(cmd2))

cmd3 = 'docker exec mect-frontend grep -o "MECT ARCHIVAL REGISTER" .next/server/app/page.html || echo NOT_FOUND'
print('Archival Register in compiled app:', run_cmd(cmd3))

cmd4 = 'docker exec mect-frontend grep -o "Physical Public Registry Notice" .next/server/app/page.html || echo NOT_FOUND'
print('Physical Public Registry Notice in compiled app:', run_cmd(cmd4))

cmd5 = 'docker exec mect-frontend grep -o "Registered Deed No. 40311302194" .next/server/app/page.html || echo NOT_FOUND'
print('Deed No under manifesto in compiled app:', run_cmd(cmd5))

print('\n=== 2. Checking /login and /register routes in mect-frontend ===')
print('login page.html exists in container:', run_cmd('docker exec mect-frontend test -f .next/server/app/login.html && echo YES || echo NO'))
print('register page.html exists in container:', run_cmd('docker exec mect-frontend test -f .next/server/app/register.html && echo YES || echo NO'))

print('\n=== 3. Checking image assets in container public/ ===')
print('mect-official-emblem.png size:', run_cmd('docker exec mect-frontend ls -lh public/images/mect-official-emblem.png'))
print('mect-sbi-upi-qr.png size:', run_cmd('docker exec mect-frontend ls -lh public/images/mect-sbi-upi-qr.png'))

print('\n=== 5. Checking curl on port 3001 ===')
print('Story in curl 3001:', run_cmd('curl -s http://127.0.0.1:3001 | grep -o "A Journey Built on Compassion" || echo NOT_FOUND'))
print('Clause XVI in curl 3001:', run_cmd('curl -s http://127.0.0.1:3001 | grep -o "Clause XVI Guarantee" || echo NOT_FOUND'))
print('Archival in curl 3001:', run_cmd('curl -s http://127.0.0.1:3001 | grep -o "MECT ARCHIVAL REGISTER" || echo NOT_FOUND'))

print('\n=== 6. Checking curl on public domain https://mect.org.in via Nginx ===')
print('Story in public domain:', run_cmd('curl -s https://mect.org.in | grep -o "A Journey Built on Compassion" || echo NOT_FOUND'))
print('Clause XVI in public domain:', run_cmd('curl -s https://mect.org.in | grep -o "Clause XVI Guarantee" || echo NOT_FOUND'))

ssh.close()
