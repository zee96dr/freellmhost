export PATH=/data/data/com.termux/files/usr/bin:$PATH
cd "$HOME/freellmapi" 2>/dev/null || { echo "FreeLLMAPI is not installed. Run Setup first."; exit 1; }
if [ -f "$HOME/freellmapi.pid" ]; then kill "$(cat "$HOME/freellmapi.pid")" 2>/dev/null || true; sleep 1; fi
termux-wake-lock 2>/dev/null || true
set -a; [ -f .env ] && . ./.env; set +a
export NODE_ENV=production
export PORT="${PORT:-3001}"
export HOST="${APP_HOST:-127.0.0.1}"
export IMAGE_NORMALIZE=off
nohup node server/dist/index.js > "$HOME/freellmapi.log" 2>&1 &
echo $! > "$HOME/freellmapi.pid"
