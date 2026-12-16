export PATH=/data/data/com.termux/files/usr/bin:$PATH
if [ -f "$HOME/freellmapi.pid" ]; then kill "$(cat "$HOME/freellmapi.pid")" 2>/dev/null || true; rm -f "$HOME/freellmapi.pid"; fi
termux-wake-unlock 2>/dev/null || true
