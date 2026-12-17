# VaultX — مقارنة المطلوب بما أُنجز (2026-12-17)

**منهج الفحص:** قراءة المواصفات (2576 سطراً) و`REMAINING_TASKS.txt` و`PROGRESS.md`، وفحص ثابت لجميع الملفات (8,389 سطر Kotlin، 106 ملف)، وترجمة وتشغيل الجزء النقي من الكود خارج Gradle.
**قيد البيئة:** لا يوجد Android SDK ولا وصول لمستودعات Maven، لذلك **لم يُبنَ التطبيق كاملاً ولم يُجرَّب على جهاز**.

## ما تم التحقق منه فعلياً
| البند | النتيجة |
|---|---|
| ترجمة (Kotlin 2.0.21) كود التشفير والنطاق والنسخ الاحتياطي و VaultService | ينجح بلا أخطاء |
| 45 اختبار وحدة (VaultCrypto، BackupCodec، AutoBackupKeyBundle، VaultService×2، DomainTest، ContrastAndUrl، RetentionAndTrash) | **كلها ناجحة** (باستخدام KDF سريع للاختبار وبديل org.json) |
| تطابق EN/AR (284 مفتاحاً + plurals) وكل `R.string` المستخدمة موجودة | سليم |
| الأيقونات المستخدمة كلها ضمن material-icons-core | سليم |
| لا صلاحيات في Manifest (لا INTERNET)، allowBackup=false، data_extraction_rules | مطابق للمواصفات 49 |
| لا `Log.*` / `println` في الكود | مطابق للمواصفات 50 |
| WorkManager: عمل دوري فريد (UPDATE)، قيود بطارية/تخزين، "تشغيل الآن" | مطابق لـ 15 |
| الحافظة: IS_SENSITIVE + مسح تلقائي؛ كلمة المرور المكشوفة لا تُعلن في TalkBack | مطابق لـ 41/48 |
| سيمات KDF: حدود صارمة قبل أي حساب (حماية من ملفات مُلغّمة) | مطابق لـ 10.2 |

## المقارنة مع المواصفات (Milestones 0–10)
| Milestone | في الكود | ملاحظة |
|---|---|---|
| 0 الأساس | ✅ | كان ناقصاً: Gradle wrapper + اعتماديات → **أُكمل الآن** |
| 1 الهوية واللغات | ✅ | تباين WCAG مُختبر |
| 2 الترحيب/الملف/كلمة المرور | ✅ | |
| 3 نواة التشفير | ✅ | Argon2id + AES-GCM + DEK مغلّف؛ اختبارات العبث تنجح |
| 4 الإنشاء/الفتح | ✅ | |
| 5 CRUD/ملاحظات/فئات/سلة | ✅ | |
| 6 المولّد ومركز الأمان | ✅ | |
| 7 النسخ والاستعادة | ✅ | SAF + retention |
| 8 النسخ الأسبوعي | ✅ | |
| 9 البصمة/القفل التلقائي | ✅ | BIOMETRIC_STRONG فقط |
| 10 التقوية والإصدار | ⚠️ جزئي | proguard + التوقيع **أُكملا**؛ بقي بناء release وقياس الحجم، ومعايرة Argon2 على أجهزة |

## ما أُنجز في هذه الجلسة (بدون المساس بالمنطق أو الواجهات)
1. توليد `gradlew` و`gradlew.bat` و`gradle-wrapper.jar` مع الإبقاء على `gradle-wrapper.properties` (Gradle 8.9).
2. إضافة `datastore-preferences 1.1.1` و`biometric 1.1.0` و`work-runtime-ktx 2.10.0` (كانت مستخدمة في الكود لكنها **غير معرّفة** — كانت ستفشل الترجمة).
3. إضافة اعتماديات اختبارات الأجهزة (`ui-test-junit4` عبر BOM، `ui-test-manifest`، `androidx.test` ext/runner) و`testInstrumentationRunner` (كان ناقصاً: `VaultXUiTest` لم يكن ليعمل).
4. توقيع الإصدار خارج مصدر الكود: `keystore.properties` (غير متتبَّع) أو متغيرات `VAULTX_*`؛ بدونهما يبقى البناء غير موقّع ولا يفشل. ملف مثال: `keystore.properties.example`.
5. قواعد ProGuard لـ argon2kt (JNI) + إخفاء أسماء المصدر.
6. توسيع `.gitignore`، وتحديث `REMAINING_TASKS.txt` و`PROGRESS.md`.

## المتبقي (يحتاج جهازك — لا يمكن إنجازه هنا)
1. `./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleDebug` وإصلاح أي خطأ ترجمة في طبقة Compose/Android (لم تُترجم هنا). اختبارا `SessionAutoLockControllerTest` و`StartupViewModelTest` لم أشغّلهما لغياب مكتبة coroutines-test.
2. `:app:assembleRelease` للتحقق من R8 وقياس الحجم (هدف المواصفات 47.5).
3. معايرة `KdfParams.DEFAULT` (64MiB/t=3/p=1 مؤقتة) على جهاز ضعيف/متوسط/قوي.
4. اختبارات الأجهزة وقائمة الإساءة الأمنية (فصل 52): TalkBack، تكبير الخط 200%، الطيّات، فقدان صلاحية SAF، موت العملية أثناء الإنشاء/النسخ.
5. ما بعد V1 فقط: Autofill وTOTP (مؤجلان عمداً حسب ADR 0005).

## ملاحظة
`local.properties` يشير لمسار SDK على Windows (`C:\\Users\\ZELBO\\...`) — اتركه كما هو على جهازك (وهو مُتجاهَل في git).
