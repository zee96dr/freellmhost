export PATH=/data/data/com.termux/files/usr/bin:$PATH
set -e
echo "=== FreeLLM Host: installing FreeLLMAPI into Termux ==="
yes | pkg update -y || true
pkg install -y nodejs-lts git python make clang binutils
export GYP_DEFINES="android_ndk_path=''"
export NODE_OPTIONS=--max-old-space-size=1536
cd "$HOME"
if [ -d freellmapi/.git ]; then
  cd freellmapi && git pull --ff-only
else
  git clone --depth 1 https://github.com/tashfeenahmed/freellmapi.git
  cd freellmapi
fi
npm ci || npm install
npm run build
if [ ! -f .env ]; then
  KEY="$(node -e "console.log(require('crypto').randomBytes(32).toString('hex'))")"
  printf "ENCRYPTION_KEY=%s\nPORT=3001\n" "$KEY" > .env
fi
echo
echo "=== SETUP DONE. Go back to FreeLLM Host and tap Start server. ==="
sleep 3
