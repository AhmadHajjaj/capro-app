#!/usr/bin/env bash
# تحميل ملفات قراءة النص العربي والإنجليزي (مرة وحدة)
# Ahmed A A Hajjaj
set -euo pipefail
cd "$(dirname "$0")/app/src/main/assets/tessdata"
for l in ara eng; do
  [ -f "$l.traineddata" ] || curl -fL -o "$l.traineddata" "https://raw.githubusercontent.com/tesseract-ocr/tessdata_fast/main/$l.traineddata"
done
echo "جاهز"
