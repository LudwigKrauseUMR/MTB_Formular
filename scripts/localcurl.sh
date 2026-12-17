#!/usr/bin/env bash
# localcurl: curl that can only reach this machine (127.0.0.1).
# Every connection is redirected to 127.0.0.1 on the same port, whatever host the URL names,
# so a mistyped or foreign URL cannot leave the VM. Proxy settings and ~/.curlrc are ignored.
set -euo pipefail
for a in "$@"; do
  case "$a" in
    -K|--config|--config=*|-x|--proxy|--proxy=*|--preproxy*|--socks*|--connect-to|--connect-to=*|--resolve|--resolve=*|-q|--disable)
      echo "localcurl: option '$a' is not allowed" >&2; exit 2 ;;
  esac
done
exec curl -q --noproxy '*' --connect-to '::127.0.0.1:' "$@"
