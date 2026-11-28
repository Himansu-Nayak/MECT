import urllib.request
import ssl
import time

ctx = ssl.create_default_context()

urls = [
    'https://mect.org.in/',
    'https://mect.org.in/about',
    'https://mect.org.in/impact',
    'https://mect.org.in/statutory-disclosures',
    'https://mect.org.in/login',
    'https://mect.org.in/register',
    'https://mect.org.in/donate'
]

print("=== CACHE-BYPASSED HTTP HEADER & ROUTE AUDIT ===")
for url in urls:
    cache_bust_url = f"{url}?audit_ts={int(time.time()*1000)}"
    req = urllib.request.Request(
        cache_bust_url,
        headers={
            'User-Agent': 'Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36',
            'Cache-Control': 'no-cache, no-store, must-revalidate',
            'Pragma': 'no-cache',
            'Expires': '0'
        }
    )
    t0 = time.time()
    try:
        with urllib.request.urlopen(req, context=ctx, timeout=15) as res:
            elapsed = (time.time() - t0) * 1000
            print(f"\nURL: {url}")
            print(f"Status: {res.status} {res.reason} ({elapsed:.1f}ms)")
            print(f"Cache-Control: {res.headers.get('Cache-Control')}")
            print(f"ETag: {res.headers.get('ETag')}")
            print(f"Age: {res.headers.get('Age')}")
            print(f"Server: {res.headers.get('Server')}")
            print(f"Content-Type: {res.headers.get('Content-Type')}")
            print(f"X-Nextjs-Prerender: {res.headers.get('x-nextjs-prerender')}")
    except urllib.error.HTTPError as e:
        elapsed = (time.time() - t0) * 1000
        print(f"\nURL: {url}")
        print(f"Status: {e.code} {e.reason} ({elapsed:.1f}ms)")
    except Exception as ex:
        print(f"\nURL: {url} -> ERROR: {ex}")
