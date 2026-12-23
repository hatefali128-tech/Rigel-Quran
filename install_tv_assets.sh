#!/usr/bin/env bash
set -euo pipefail

# ─── مسیرها ─────────────────────────────────────────────
DOWNLOADS="${HOME}/Downloads"
PROJECT_APP="/home/ali/a/Rigel-Quran/app"
RES_DIR="${PROJECT_APP}/src/main/res"

ICON_SRC="${DOWNLOADS}/RigelQuran.png"
POSTER_SRC="${DOWNLOADS}/PosterRigel.png"

# ─── تشخیص ImageMagick (۷ یا ۶) ─────────────────────────
if command -v magick >/dev/null 2>&1; then
    IM="magick"
    IDENTIFY="magick identify"
elif command -v convert >/dev/null 2>&1 && command -v identify >/dev/null 2>&1; then
    IM="convert"
    IDENTIFY="identify"
else
    echo "❌ ImageMagick نصب نیست. اجرا کن: sudo apt install imagemagick"
    exit 1
fi

echo "🔧 ImageMagick: $IM  |  identify: $IDENTIFY"

# ─── بررسی فایل‌ها ───────────────────────────────────────
[[ -f "$ICON_SRC" ]]   || { echo "❌ فایل آیکون پیدا نشد: $ICON_SRC"; exit 1; }
[[ -f "$POSTER_SRC" ]] || { echo "❌ فایل پوستر پیدا نشد: $POSTER_SRC"; exit 1; }

if [[ ! -d "$RES_DIR" ]]; then
    echo "⚠️ پوشه res پیدا نشد: $RES_DIR"
    echo "ساختار پروژه را بررسی کن. آیا مسیر درست است؟"
    exit 1
fi

# ─── ابعاد پوستر ─────────────────────────────────────────
PW=$($IDENTIFY -format "%w" "$POSTER_SRC")
PH=$($IDENTIFY -format "%h" "$POSTER_SRC")
echo "📐 پوستر: ${PW}×${PH}"

RATIO=$(awk "BEGIN { printf \"%.2f\", $PW / $PH }")
echo "📐 نسبت تصویر پوستر: $RATIO  (برای ۱۶:۹ باید ~۱.۷۸ باشد)"

if (( $(awk "BEGIN { print ($RATIO < 1.6) }") )); then
    echo "⚠️ پوستر ۱۶:۹ نیست! برای نمایش درست در بنر، بخش‌هایی از بالا/پایین بریده می‌شود."
fi

if (( PW < 640 )); then
    echo "⚠️ عرض پوستر کمتر از ۶۴۰px است؛ بنر xxxhdpi کمی مات می‌شود."
fi

# ─── آیکون (۵۱۲×۵۱۲ → mipmap) ───────────────────────────
echo ""
echo "🖼  ساخت آیکون‌ها..."
declare -A ICON_SIZES=( [mdpi]=48 [hdpi]=72 [xhdpi]=96 [xxhdpi]=144 [xxxhdpi]=192 )
for density in "${!ICON_SIZES[@]}"; do
    size=${ICON_SIZES[$density]}
    dir="${RES_DIR}/mipmap-${density}"
    mkdir -p "$dir"
    $IM "$ICON_SRC" -resize "${size}x${size}!" "${dir}/ic_launcher.png"
    echo "  ✓ mipmap-${density}/ic_launcher.png (${size}×${size})"
done

# ─── پوستر/بنر (→ drawable) ──────────────────────────────
echo ""
echo "🖼  ساخت بنرها..."
declare -A BANNER_SIZES=( [mdpi]="160x90" [hdpi]="240x135" [xhdpi]="320x180" [xxhdpi]="480x270" [xxxhdpi]="640x360" )
for density in "${!BANNER_SIZES[@]}"; do
    dims=${BANNER_SIZES[$density]}
    dir="${RES_DIR}/drawable-${density}"
    mkdir -p "$dir"
    $IM "$POSTER_SRC" -resize "${dims}^" -gravity center -extent "$dims" "${dir}/banner.png"
    echo "  ✓ drawable-${density}/banner.png (${dims})"
done

# ─── راهنما ─────────────────────────────────────────────
echo ""
echo "✅ تمام شد."
echo ""
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
echo "در AndroidManifest.xml داخل تگ <application> این دو خط را داشته باش:"
echo ""
echo '    android:icon="@mipmap/ic_launcher"'
echo '    android:banner="@drawable/banner"'
echo "━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━"
