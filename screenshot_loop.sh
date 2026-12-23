#!/usr/bin/env bash
set -uo pipefail

# ─── تنظیمات ─────────────────────────────────────────────
INTERVAL="${1:-10}"                      # فاصله به ثانیه (پیش‌فرض ۱۰)
OUT_DIR="${2:-${HOME}/tv-shots}"         # پوشه خروجی
MAX_SHOTS="${3:-0}"                      # ۰ = بی‌نهایت

mkdir -p "$OUT_DIR"

# ─── چک اتصال adb ───────────────────────────────────────
if ! adb get-state >/dev/null 2>&1; then
    echo "❌ دستگاه via adb وصل نیست. adb devices را چک کن."
    exit 1
fi

echo "📸 شروع: هر ${INTERVAL} ثانیه → ${OUT_DIR}"
echo "   برای توقف: Ctrl+C"
echo ""

count=0
while true; do
    count=$((count + 1))
    ts=$(date +"%Y%m%d-%H%M%S")
    file="${OUT_DIR}/shot-${ts}.png"

    # اسکرین‌شات روی دستگاه + pull به صورت pipe (بدون فایل موقت روی TV)
    if adb exec-out screencap -p > "$file" 2>/dev/null && [[ -s "$file" ]]; then
        size=$(du -h "$file" | cut -f1)
        echo "[$(date +%H:%M:%S)] ✓ #${count}  ${file}  (${size})"
    else
        echo "[$(date +%H:%M:%S)] ✗ #${count}  خطا در گرفتن اسکرین‌شات"
        rm -f "$file"
    fi

    if [[ "$MAX_SHOTS" -gt 0 && "$count" -ge "$MAX_SHOTS" ]]; then
        echo ""
        echo "✅ به سقف ${MAX_SHOTS} عکس رسیدیم. تمام."
        break
    fi

    sleep "$INTERVAL"
done
