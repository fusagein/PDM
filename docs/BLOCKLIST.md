# Ad blocking rules

`app/src/main/assets/blocklist.txt.gz` contains 87,679 domain rules, one per line.

## Source

Compiled from the [StevenBlack/hosts](https://github.com/StevenBlack/hosts) consolidated list
(MIT licence), which merges:

- [AdAway](https://adaway.org/) — default hosts
- [MVPS](https://winhelp2002.mvps.org/hosts.htm) — hpHosts/Steven Black additions
- [MalwareDomains](https://malware-filter.com/) — malware domains
- [Pgl.yoyo.org](https://pgl.yoyo.org/adservers/) — ad servers
- [SomeoneWhoCares](https://github.com/StevenBlack/hosts/tree/master/data/StevenBlack) — hostfile
- [Bigdargon](https://github.com/bigdargon/hostsVN) — Vietnamese ads
- [anudeepND](https://github.com/anudeepND/blacklist) — ad servers extras

## Build

```sh
curl -sL https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts -o hosts.txt
python3 - <<'PY'
import gzip
domains = set()
for line in open('hosts.txt', encoding='utf-8', errors='ignore'):
    line = line.split('#')[0].split()
    if len(line) < 2 or line[0] not in ('0.0.0.0', '127.0.0.1', '::1'):
        continue
    host = line[1].lower()
    if '.' in host and not host.endswith(('.local', '.lan')):
        domains.add(host)
with gzip.open('app/src/main/assets/blocklist.txt.gz', 'wb', compresslevel=9) as f:
    f.write('\n'.join(sorted(domains)).encode())
print(len(domains), 'rules')
PY
```

## Matching

`AdBlock.shouldBlock()` walks the host from the full name down to its parent domains, so an
entry for `doubleclick.net` also blocks `ads.g.doubleclick.net` without needing its own rule.
Requests are rejected in `WebViewClient.shouldInterceptRequest`, before any bytes are fetched.
