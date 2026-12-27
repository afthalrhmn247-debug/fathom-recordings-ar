# تسجيلاتي (Fathom)

تطبيق أندرويد صغير بالعربية (RTL) لعرض تسجيلات Fathom الخاصة بك.

## المزايا
- إدخال مفتاح Fathom API مرة واحدة عند أول تشغيل، ويُحفظ على الجهاز فقط (لا يوجد أي مفتاح داخل الكود).
- قائمة «تسجيلاتي» مع زر تحديث و«تحميل المزيد».
- لكل تسجيل: مشاهدة، تنزيل (مع اختيار صوت فقط أو فيديو عند توفرهما)، مشاركة، الملخص، التفريغ الكامل.
- شاشة عرض كبيرة للنص مع زرّي «نسخ النص» و«مشاركة النص».
- الإعدادات: تغيير المفتاح أو حذفه من الجهاز.

## طريقة المفتاح
fathom.video ← الإعدادات ← API Access ← Add ← Generate API Key.

## البناء
المستودع يحتوي `codemagic.yaml`؛ البناء عبر Codemagic (workflow: android-debug) ينتج APK للتنزيل.

## واجهة Fathom API المستخدمة
- `GET /meetings`
- `GET /recordings/{id}/summary`
- `GET /recordings/{id}/transcript`
- `POST /recordings/{id}/download`
- `GET /recordings/{id}/downloads/{download_id}`

القاعدة: `https://api.fathom.ai/external/v1` والترويسة `X-Api-Key`.
